package com.kalos.app.feature.workout.active

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalos.app.core.data.ActiveWorkoutStore
import com.kalos.app.core.data.ExerciseDraft
import com.kalos.app.core.data.SetDraft
import com.kalos.app.core.data.WorkoutDraft
import com.kalos.app.core.domain.model.*
import com.kalos.app.core.domain.repository.WorkoutRepository
import com.kalos.app.core.notification.RestAlarm
import com.kalos.app.core.ui.util.parseDurationToSecs
import com.kalos.app.core.ui.util.parseAmountInput
import com.kalos.app.core.ui.util.toDecimalInput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import com.kalos.app.R
import androidx.annotation.StringRes
import android.util.Log

data class SetInput(
    val reps: String = "",
    val weight: String = "",
    val duration: String = "",  // "mm:ss" — empty for REPS_WEIGHT exercises
    val isCompleted: Boolean = false,
) {
    /** Faux pour « 82,,5 » : une telle charge ne doit être ni validée ni enregistrée à 0. */
    val isReadable: Boolean get() = weight.parseAmountInput() != null
}

data class ExerciseProgress(
    val templateExercise: TemplateExercise,
    val sets: List<SetInput>,
    val status: ExerciseStatus = ExerciseStatus.PLANNED,
    val originalExerciseName: String = "",
    val originalTemplateExercise: TemplateExercise? = null, // in-memory only, not persisted to draft
    val originalSets: List<SetInput> = emptyList(),         // in-memory only
) {
    /** Le statut sans « passé », retrouvé même après une reprise : un exercice ajouté n'a pas d'id de modèle. */
    val statusUnlessSkipped: ExerciseStatus get() = when {
        originalExerciseName.isNotBlank() -> ExerciseStatus.REPLACED
        templateExercise.id == 0L -> ExerciseStatus.ADDED
        else -> ExerciseStatus.PLANNED
    }
}

/** Séries de départ d'un exercice. Les bornes protègent des modèles enregistrés avant la 4.4.2 (−1 série). */
private fun freshSets(te: TemplateExercise): List<SetInput> = List(te.defaultSets.coerceIn(TEMPLATE_SETS)) {
    SetInput(
        reps = if (te.exercise.trackingMode == ExerciseTrackingMode.REPS_WEIGHT) te.defaultReps.toString() else "",
        weight = if (te.defaultWeightKg > 0f) te.defaultWeightKg.toDecimalInput() else "",
    )
}

/** N'enregistre que ce que l'écran montre pour ce mode : pas de répétitions pour un exercice en durée. */
private fun SetInput.toWorkoutSet(number: Int, mode: ExerciseTrackingMode) = WorkoutSet(
    id = 0, logExerciseId = 0,  // logExerciseId assigned inside the transaction
    setNumber = number,
    reps = if (mode == ExerciseTrackingMode.REPS_WEIGHT) reps.toIntOrNull() ?: 0 else 0,
    weightKg = if (mode == ExerciseTrackingMode.DURATION) 0f else weight.parseAmountInput() ?: 0f,
    durationSecs = if (mode == ExerciseTrackingMode.REPS_WEIGHT) 0 else parseDurationToSecs(duration) ?: 0,
    isCompleted = isCompleted,
)

data class ActiveWorkoutUiState(
    val templateName: String = "",
    val exercises: List<ExerciseProgress> = emptyList(),
    val currentExIndex: Int = 0,
    val elapsedSecs: Int = 0,
    val restSecsLeft: Int = 0,
    /** Durée totale du repos en cours (pour le cadran qui se vide). */
    val restTotalSecs: Int = 0,
    val isResting: Boolean = false,
    /** Repos allés à leur terme (pas ceux passés) : chaque hausse déclenche le moment « repos terminé ». */
    val restCompletions: Int = 0,
    val isSaving: Boolean = false,
    val savedLogId: Long? = null,
    val isLoading: Boolean = true,
    val resumeAvailable: Boolean = false,
    val resumeStartedAt: Long = 0L,
    val resumeIsStale: Boolean = false,
    val exercisePickerExIndex: Int = -1,  // -1=closed, ADD_EXERCISE_SENTINEL=add, else=replace
    val exercisePickerMuscle: String = "",
    val confirmReplaceExIndex: Int = -1,
    val confirmReplaceExercise: Exercise? = null,
    @StringRes val errorMessage: Int? = null,
    // Historical load reference per exercise id (PR + last session), loaded lazily.
    val exerciseReferences: Map<Long, ExerciseReference> = emptyMap(),
)

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val store: ActiveWorkoutStore,
    private val restAlarm: RestAlarm,
) : ViewModel() {

    companion object {
        const val ADD_EXERCISE_SENTINEL = Int.MAX_VALUE

        // Idle gaps longer than this are excluded from the recorded session duration
        // on resume; shorter gaps count as in-session rest.
        const val IDLE_GAP_THRESHOLD_MS = 5 * 60 * 1000L

        private const val DRAFT_HEARTBEAT_SECS = 30

        /** Le décompte se relit toutes les 500 ms : au-delà, il était figé pendant que le repos finissait. */
        private const val REST_END_WINDOW_MS = 1_500L

        /** Equal for two states that do not need a new draft save. */
        internal fun draftSaveKey(s: ActiveWorkoutUiState) =
            s.copy(elapsedSecs = s.elapsedSecs / DRAFT_HEARTBEAT_SECS, restSecsLeft = 0)
    }

    private val _state = MutableStateFlow(ActiveWorkoutUiState())
    val state: StateFlow<ActiveWorkoutUiState> = _state

    private var timerJob: Job? = null
    private var restJob: Job? = null
    private var requestedTemplateId: Long = -2L  // celle de l'écran ouvert
    private var loadedTemplateId: Long = -2L     // celle de la séance en cours, autre si l'on reprend un brouillon
    private var workoutStartTime: Long = 0L      // décalé à la reprise, pour ne pas compter la pause
    private var realStartTime: Long = 0L         // jamais décalé : c'est lui qui date la séance
    private var restStartedAt: Long = 0L
    private var restDurationSecs: Int = 0
    private val restEndAt: Long get() = restStartedAt + restDurationSecs * 1000L
    private var isVisible = true

    init {
        viewModelScope.launch {
            _state
                .filter(::isOpen)
                // Timers tick every 0.5–1 s and are rebuilt from timestamps on resume: drop them so
                // only real edits trigger a save, plus a 30 s heartbeat that keeps lastSavedAt fresh
                // for the idle-gap rule (5 min threshold).
                .map(::draftSaveKey)
                .distinctUntilChanged()
                .debounce(400)
                // Relu ici : « Terminer » a pu effacer le brouillon pendant les 400 ms d'attente.
                .collect { if (isOpen(_state.value)) persistDraft(_state.value) }
        }
        // Load the historical reference (PR + last session) for every exercise present,
        // re-running when the exercise set changes (handles add / replace mid-session).
        viewModelScope.launch {
            _state
                .map { s -> s.exercises.map { it.templateExercise.exercise.id }.toSet() }
                .distinctUntilChanged()
                .collect { ids ->
                    val missing = ids - _state.value.exerciseReferences.keys
                    if (missing.isEmpty()) return@collect
                    val loaded = missing.mapNotNull { id ->
                        workoutRepository.getExerciseReference(id)?.let { id to it }
                    }.toMap()
                    if (loaded.isNotEmpty()) {
                        _state.update { it.copy(exerciseReferences = it.exerciseReferences + loaded) }
                    }
                }
        }
    }

    private fun isOpen(s: ActiveWorkoutUiState) =
        !s.isLoading && !s.isSaving && s.savedLogId == null && !s.resumeAvailable

    fun loadTemplate(id: Long) {
        if (requestedTemplateId == id) return
        requestedTemplateId = id
        viewModelScope.launch {
            val draft = store.load()
            if (draft == null) {
                startFresh(id)
                return@launch
            }
            // Le brouillon d'une autre séance est proposé aussi : jamais effacé sans demander.
            // Staleness is measured from the last activity (auto-save), not the
            // session start — a draft resumed then re-paused ages from its last touch.
            val reference = if (draft.lastSavedAt > 0) draft.lastSavedAt else draft.startedAt
            _state.update {
                it.copy(
                    templateName = draft.templateName,
                    resumeAvailable = true,
                    resumeStartedAt = draft.realStart,
                    resumeIsStale = System.currentTimeMillis() - reference > ActiveWorkoutStore.EXPIRY_MS,
                    isLoading = false,
                )
            }
        }
    }

    fun resumeDraft() {
        val draft = store.load() ?: return
        loadedTemplateId = draft.templateId
        realStartTime = draft.realStart
        // Exclude the idle gap (time between the last auto-save and now) from the
        // session duration: a séance paused 19h must not be recorded as a 19h séance.
        // Short gaps (< 5 min — process death mid-workout, quick app switch) still count
        // as legitimate rest time. Legacy drafts (lastSavedAt == 0) keep the old behavior.
        val now = System.currentTimeMillis()
        val idleGap = if (draft.lastSavedAt > 0) now - draft.lastSavedAt else 0L
        workoutStartTime = if (idleGap > IDLE_GAP_THRESHOLD_MS) {
            draft.startedAt + idleGap
        } else {
            draft.startedAt
        }
        val exercises = draft.exercises.map { ed ->
            ExerciseProgress(
                templateExercise = TemplateExercise(
                    id = ed.templateExId,
                    templateId = loadedTemplateId,
                    exercise = Exercise(
                        id = ed.exerciseId,
                        name = ed.exerciseName,
                        primaryMuscle = ed.exercisePrimaryMuscle,
                        trackingMode = ExerciseTrackingMode.entries.find { it.name == ed.trackingMode }
                            ?: ExerciseTrackingMode.REPS_WEIGHT,
                    ),
                    orderIndex = ed.orderIndex,
                    defaultSets = ed.defaultSets,
                    defaultReps = ed.defaultReps,
                    defaultWeightKg = ed.defaultWeightKg,
                    restSeconds = ed.restSeconds,
                    notes = ed.notes,
                ),
                sets = ed.sets.map { SetInput(reps = it.reps, weight = it.weight, duration = it.duration, isCompleted = it.isCompleted) },
                status = runCatching { ExerciseStatus.valueOf(ed.status) }.getOrDefault(ExerciseStatus.PLANNED),
                originalExerciseName = ed.originalExerciseName,
                // originalTemplateExercise and originalSets not restored — undo unavailable after kill
            )
        }
        _state.update {
            it.copy(
                templateName = draft.templateName,
                exercises = exercises,
                currentExIndex = draft.currentExIndex,
                resumeAvailable = false,
                isLoading = false,
            )
        }
        if (draft.restStartedAt != null) {
            val elapsed = ((System.currentTimeMillis() - draft.restStartedAt) / 1000).toInt()
            val left = (draft.restDurationSecs - elapsed).coerceAtLeast(0)
            if (left > 0) {
                restStartedAt = draft.restStartedAt
                restDurationSecs = draft.restDurationSecs
                _state.update { it.copy(isResting = true, restSecsLeft = left, restTotalSecs = draft.restDurationSecs) }
                launchRestLoop()
            }
        }
        startTimer()
    }

    fun discardDraftAndStart() {
        store.clear()
        viewModelScope.launch {
            _state.update { it.copy(resumeAvailable = false, isLoading = true) }
            startFresh(requestedTemplateId)
        }
    }

    private suspend fun startFresh(id: Long) {
        loadedTemplateId = id
        workoutStartTime = System.currentTimeMillis()
        realStartTime = workoutStartTime
        if (id > 0) {
            val template = workoutRepository.getTemplate(id)
            if (template != null) {
                val exercises = template.exercises.map { ExerciseProgress(templateExercise = it, sets = freshSets(it)) }
                _state.update { it.copy(templateName = template.name, exercises = exercises, isLoading = false) }
            } else {
                _state.update { it.copy(templateName = "", isLoading = false) }
            }
        } else {
            _state.update { it.copy(templateName = "", isLoading = false) }
        }
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val elapsed = ((System.currentTimeMillis() - workoutStartTime) / 1000).toInt()
                _state.update { it.copy(elapsedSecs = elapsed) }
            }
        }
    }

    fun startRest(seconds: Int = 90) {
        restJob?.cancel()
        restStartedAt = System.currentTimeMillis()
        restDurationSecs = seconds
        _state.update { it.copy(isResting = true, restSecsLeft = seconds, restTotalSecs = seconds) }
        launchRestLoop()
    }

    /** Écran quitté ou téléphone verrouillé pendant un repos : une alarme prend le relais du décompte. */
    fun onVisibilityChange(visible: Boolean) {
        isVisible = visible
        if (visible) restAlarm.cancel() else if (_state.value.isResting) restAlarm.schedule(restEndAt)
    }

    private fun launchRestLoop() {
        restJob?.cancel()
        restJob = viewModelScope.launch {
            while (true) {
                delay(500)
                val elapsed = ((System.currentTimeMillis() - restStartedAt) / 1000).toInt()
                val left = (restDurationSecs - elapsed).coerceAtLeast(0)
                // Fini hors de l'écran : l'alarme l'a dit à l'heure, rien à rejouer au retour.
                val witnessed = left == 0 && isVisible && System.currentTimeMillis() - restEndAt < REST_END_WINDOW_MS
                _state.update {
                    it.copy(
                        restSecsLeft = left,
                        isResting = left > 0,
                        restCompletions = if (witnessed) it.restCompletions + 1 else it.restCompletions,
                    )
                }
                if (left == 0) break
            }
        }
    }

    fun skipRest() {
        restJob?.cancel()
        _state.update { it.copy(isResting = false, restSecsLeft = 0) }
    }

    // ── Exercise management ──────────────────────────────────────────────────

    fun skipExercise(exIndex: Int) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ep = exercises.getOrNull(exIndex) ?: return@update s
            exercises[exIndex] = ep.copy(status = ExerciseStatus.SKIPPED)
            val nextIndex = if (exIndex < exercises.size - 1) exIndex + 1 else exIndex
            s.copy(exercises = exercises, currentExIndex = nextIndex)
        }
    }

    fun undoSkip(exIndex: Int) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ep = exercises.getOrNull(exIndex) ?: return@update s
            exercises[exIndex] = ep.copy(
                status = ep.statusUnlessSkipped,
                sets = ep.sets.ifEmpty { freshSets(ep.templateExercise) },  // brouillon d'avant la 4.4.2
            )
            s.copy(exercises = exercises)
        }
    }

    fun openReplacePicker(exIndex: Int) {
        val muscle = _state.value.exercises.getOrNull(exIndex)
            ?.templateExercise?.exercise?.primaryMuscle ?: ""
        _state.update { it.copy(exercisePickerExIndex = exIndex, exercisePickerMuscle = muscle) }
    }

    fun openAddPicker() {
        _state.update { it.copy(exercisePickerExIndex = ADD_EXERCISE_SENTINEL, exercisePickerMuscle = "") }
    }

    fun dismissPicker() {
        _state.update { it.copy(exercisePickerExIndex = -1, exercisePickerMuscle = "") }
    }

    fun onExercisePicked(exercise: Exercise) {
        val s = _state.value
        val exIndex = s.exercisePickerExIndex
        _state.update { it.copy(exercisePickerExIndex = -1, exercisePickerMuscle = "") }

        if (exIndex == ADD_EXERCISE_SENTINEL) {
            confirmAddExercise(exercise)
            return
        }

        val ep = s.exercises.getOrNull(exIndex) ?: return
        val hasData = ep.sets.any { it.reps.isNotBlank() || it.weight.isNotBlank() || it.isCompleted }
        if (hasData) {
            _state.update { it.copy(confirmReplaceExIndex = exIndex, confirmReplaceExercise = exercise) }
        } else {
            doReplaceExercise(exIndex, exercise)
        }
    }

    fun confirmReplace() {
        val s = _state.value
        val exIndex = s.confirmReplaceExIndex
        val exercise = s.confirmReplaceExercise ?: return
        _state.update { it.copy(confirmReplaceExIndex = -1, confirmReplaceExercise = null) }
        doReplaceExercise(exIndex, exercise)
    }

    fun cancelReplace() {
        _state.update { it.copy(confirmReplaceExIndex = -1, confirmReplaceExercise = null) }
    }

    private fun doReplaceExercise(exIndex: Int, newExercise: Exercise) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ep = exercises.getOrNull(exIndex) ?: return@update s
            val newTe = ep.templateExercise.copy(exercise = newExercise, defaultWeightKg = 0f)
            exercises[exIndex] = ExerciseProgress(
                templateExercise = newTe,
                sets = freshSets(newTe),
                status = ExerciseStatus.REPLACED,
                originalExerciseName = ep.originalExerciseName.ifBlank { ep.templateExercise.exercise.name },
                originalTemplateExercise = ep.originalTemplateExercise ?: ep.templateExercise,
                originalSets = ep.originalSets.ifEmpty { ep.sets },
            )
            s.copy(exercises = exercises)
        }
    }

    fun undoReplace(exIndex: Int) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ep = exercises.getOrNull(exIndex) ?: return@update s
            val origTe = ep.originalTemplateExercise ?: return@update s
            val original = ExerciseProgress(templateExercise = origTe, sets = ep.originalSets)
            exercises[exIndex] = original.copy(status = original.statusUnlessSkipped)
            s.copy(exercises = exercises)
        }
    }

    private fun confirmAddExercise(exercise: Exercise) {
        _state.update { s ->
            val newTe = TemplateExercise(
                id = 0,
                templateId = loadedTemplateId,
                exercise = exercise,
                orderIndex = s.exercises.size,
                defaultSets = 3,
                defaultReps = 10,
                defaultWeightKg = 0f,
                restSeconds = 90,
                notes = "",
            )
            val newEp = ExerciseProgress(
                templateExercise = newTe,
                sets = freshSets(newTe),
                status = ExerciseStatus.ADDED,
            )
            // Don't change currentExIndex here: ScrollableTabRow's SubcomposeLayout measures
            // tabPositions from the previous frame's tabs. Jumping the index in the same update
            // causes tabPositions[newIndex] to be called before the new tab has been laid out,
            // triggering IndexOutOfBoundsException. Navigation to the new tab happens via
            // LaunchedEffect in the Screen, after the first render with the updated tab list.
            s.copy(exercises = s.exercises + newEp)
        }
    }

    // ── Set editing ──────────────────────────────────────────────────────────

    fun onRepsChange(exIndex: Int, setIndex: Int, value: String) =
        updateSet(exIndex, setIndex) { it.copy(reps = value.filter { c -> c.isDigit() }) }

    fun onWeightChange(exIndex: Int, setIndex: Int, value: String) =
        updateSet(exIndex, setIndex) { it.copy(weight = value) }

    fun onDurationChange(exIndex: Int, setIndex: Int, value: String) =
        updateSet(exIndex, setIndex) { it.copy(duration = value) }

    /** Vrai si la série vient d'être validée ; une charge illisible est refusée avec un message. */
    fun toggleSetCompleted(exIndex: Int, setIndex: Int): Boolean {
        val set = _state.value.exercises.getOrNull(exIndex)?.sets?.getOrNull(setIndex) ?: return false
        if (!set.isCompleted && !set.isReadable) {
            _state.update { it.copy(errorMessage = R.string.error_set_unreadable) }
            return false
        }
        updateSet(exIndex, setIndex) { it.copy(isCompleted = !set.isCompleted) }
        if (!set.isCompleted) {
            val restSecs = _state.value.exercises[exIndex].templateExercise.restSeconds
            startRest(if (restSecs > 0) restSecs else 90)
        }
        return !set.isCompleted
    }

    private fun updateSet(exIndex: Int, setIndex: Int, transform: (SetInput) -> SetInput) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ex = exercises.getOrNull(exIndex) ?: return@update s
            val sets = ex.sets.toMutableList()
            if (setIndex !in sets.indices) return@update s
            sets[setIndex] = transform(sets[setIndex])
            exercises[exIndex] = ex.copy(sets = sets)
            s.copy(exercises = exercises)
        }
    }

    fun addSet(exIndex: Int) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ex = exercises.getOrNull(exIndex) ?: return@update s
            val last = ex.sets.lastOrNull() ?: SetInput()
            exercises[exIndex] = ex.copy(sets = ex.sets + last.copy(isCompleted = false))
            s.copy(exercises = exercises)
        }
    }

    fun removeSet(exIndex: Int, setIndex: Int) {
        _state.update { s ->
            val exercises = s.exercises.toMutableList()
            val ex = exercises.getOrNull(exIndex) ?: return@update s
            if (ex.sets.size <= 1) return@update s
            exercises[exIndex] = ex.copy(sets = ex.sets.toMutableList().also { it.removeAt(setIndex) })
            s.copy(exercises = exercises)
        }
    }

    fun selectExercise(index: Int) = _state.update { it.copy(currentExIndex = index) }

    // ── Finish ───────────────────────────────────────────────────────────────

    fun finish() {
        val s = _state.value
        val unreadable = s.exercises.indexOfFirst { ep -> ep.sets.any { it.isCompleted && !it.isReadable } }
        if (unreadable >= 0) {
            _state.update { it.copy(currentExIndex = unreadable, errorMessage = R.string.error_set_unreadable) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                val logExercises = s.exercises.mapIndexed { i, ep ->
                    val mode = ep.templateExercise.exercise.trackingMode
                    LogExercise(
                        id = 0, logId = 0,
                        exercise = ep.templateExercise.exercise,
                        orderIndex = i,
                        sets = ep.sets.mapIndexed { setIdx, si -> si.toWorkoutSet(setIdx + 1, mode) },
                        // Un exercice passé n'enregistre aucune série : celui qui en a de validées n'est pas « passé ».
                        status = if (ep.sets.any { it.isCompleted }) ep.statusUnlessSkipped else ep.status,
                        replacedExerciseName = ep.originalExerciseName,
                    )
                }
                workoutRepository.completeWorkout(
                    log = WorkoutLog(
                        id = 0,
                        templateId = if (loadedTemplateId > 0) loadedTemplateId else null,
                        templateName = s.templateName,
                        date = Instant.ofEpochMilli(realStartTime).atZone(ZoneId.systemDefault()).toLocalDate().toString(),
                        startedAt = realStartTime,
                        exercises = logExercises,
                    ),
                    durationSecs = (System.currentTimeMillis() - workoutStartTime) / 1000,
                )
            }
                .onSuccess { logId ->
                    timerJob?.cancel()
                    restJob?.cancel()
                    // Only clear the draft after a confirmed write.
                    store.clear()
                    _state.update { it.copy(isSaving = false, savedLogId = logId, isResting = false) }
                }
                .onFailure { e ->
                    Log.w("Kalos", "Operation failed", e)
                    // Draft kept so the user can retry without losing input.
                    _state.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = R.string.error_workout_save_failed,
                        )
                    }
                }
        }
    }

    fun onErrorShown() = _state.update { it.copy(errorMessage = null) }

    // ── Draft persistence ────────────────────────────────────────────────────

    private fun persistDraft(s: ActiveWorkoutUiState) {
        if (loadedTemplateId == -2L || s.exercises.isEmpty()) return
        val exercises = s.exercises.map { ep ->
            ExerciseDraft(
                exerciseId = ep.templateExercise.exercise.id,
                exerciseName = ep.templateExercise.exercise.name,
                exercisePrimaryMuscle = ep.templateExercise.exercise.primaryMuscle,
                templateExId = ep.templateExercise.id,
                orderIndex = ep.templateExercise.orderIndex,
                defaultSets = ep.templateExercise.defaultSets,
                defaultReps = ep.templateExercise.defaultReps,
                defaultWeightKg = ep.templateExercise.defaultWeightKg,
                restSeconds = ep.templateExercise.restSeconds,
                notes = ep.templateExercise.notes,
                sets = ep.sets.map { SetDraft(reps = it.reps, weight = it.weight, duration = it.duration, isCompleted = it.isCompleted) },
                status = ep.status.name,
                originalExerciseName = ep.originalExerciseName,
                trackingMode = ep.templateExercise.exercise.trackingMode.name,
            )
        }
        store.save(
            WorkoutDraft(
                templateId = loadedTemplateId,
                templateName = s.templateName,
                startedAt = workoutStartTime,
                realStartedAt = realStartTime,
                lastSavedAt = System.currentTimeMillis(),
                currentExIndex = s.currentExIndex,
                restStartedAt = if (s.isResting) restStartedAt else null,
                restDurationSecs = if (s.isResting) restDurationSecs else 0,
                exercises = exercises,
            )
        )
    }

    override fun onCleared() {
        if (isOpen(_state.value)) persistDraft(_state.value)  // la dernière saisie, avant ses 400 ms d'attente
        timerJob?.cancel()
        restJob?.cancel()
    }
}
