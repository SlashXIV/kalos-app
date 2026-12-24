package com.kalos.app.feature.workout.builder

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import com.kalos.app.core.ui.util.EditorDraft
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalos.app.core.domain.model.Exercise
import com.kalos.app.core.domain.model.ProgramWorkout
import com.kalos.app.core.domain.model.TEMPLATE_SETS
import com.kalos.app.core.domain.model.TemplateExercise
import com.kalos.app.core.domain.model.TrainingProgram
import com.kalos.app.core.domain.model.WorkoutTemplate
import com.kalos.app.core.domain.repository.ExerciseRepository
import com.kalos.app.core.domain.repository.ProgramRepository
import com.kalos.app.core.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@Serializable
data class BuilderUiState(
    val name: String = "",
    val description: String = "",
    val estimatedDuration: String = "60",
    val exercises: List<TemplateExercise> = emptyList(),
    @Transient val isSaving: Boolean = false,
    @Transient val saveFailed: Boolean = false,
    @Transient val savedId: Long? = null,
    @Transient val availablePrograms: List<TrainingProgram> = emptyList(),
    val selectedProgramId: Long? = null,
    val selectedDayOfWeek: Int? = null,
    /** The day being edited, as stored. */
    val originalLink: ProgramWorkout? = null,
    /** The template's other days in that same program: shown, never changed from here. */
    val otherDays: List<Int> = emptyList(),
) {
    val isDayMissing: Boolean get() = selectedProgramId != null && selectedDayOfWeek == null
    val canSave: Boolean get() = name.isNotBlank() && !isDayMissing && !isSaving
}

@HiltViewModel
class WorkoutBuilderViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(BuilderUiState())
    val state: StateFlow<BuilderUiState> = _state
    private val editingTemplateId: Long = savedStateHandle["templateId"] ?: -1L
    private val draft = EditorDraft(savedStateHandle, BuilderUiState.serializer()) {
        listOf(it.name, it.description, it.exercises, it.selectedProgramId, it.selectedDayOfWeek)
    }

    fun hasChanges(state: BuilderUiState) = draft.hasChanges(state)

    init {
        viewModelScope.launch {
            programRepository.getAll().collect { programs ->
                _state.update { it.copy(availablePrograms = programs) }
            }
        }
        viewModelScope.launch {
            if (editingTemplateId > 0) load(editingTemplateId)
            _state.update { draft.start(it).copy(availablePrograms = it.availablePrograms) }
            _state.collect(draft::save)
        }
    }

    private suspend fun load(id: Long) {
        workoutRepository.getTemplate(id)?.let { t ->
            _state.update {
                it.copy(
                    name = t.name,
                    description = t.description,
                    estimatedDuration = t.estimatedDurationMin.toString(),
                    exercises = t.exercises,
                )
            }
        }
        val links = programRepository.getLinksForTemplate(id)
        val first = links.firstOrNull()
        if (first != null) {
            _state.update {
                it.copy(
                    selectedProgramId = first.programId,
                    selectedDayOfWeek = first.dayOfWeek,
                    originalLink = first,
                    otherDays = (links - first).filter { l -> l.programId == first.programId }.map { l -> l.dayOfWeek }.sorted(),
                )
            }
        }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v) }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v) }
    fun onDurationChange(v: String) = _state.update { it.copy(estimatedDuration = v) }

    fun onProgramSelected(programId: Long?) {
        // Le même programme touché à nouveau garde son jour.
        _state.update { if (it.selectedProgramId == programId) it else it.copy(selectedProgramId = programId, selectedDayOfWeek = null) }
    }

    fun onDaySelected(day: Int?) {
        _state.update { it.copy(selectedDayOfWeek = day) }
    }

    fun addExercise(exercise: Exercise) {
        _state.update { state ->
            val newEx = TemplateExercise(
                templateId = editingTemplateId,
                exercise = exercise,
                orderIndex = state.exercises.size,
            )
            state.copy(exercises = state.exercises + newEx)
        }
    }

    fun addExerciseById(id: Long) {
        viewModelScope.launch {
            exerciseRepository.getById(id)?.let { addExercise(it) }
        }
    }

    fun removeExercise(index: Int) {
        _state.update { state ->
            state.copy(exercises = state.exercises.toMutableList().also { it.removeAt(index) })
        }
    }

    /** Swaps the exercise at [index] with its neighbor ([delta] = -1 up, +1 down).
     *  Order is persisted on save via orderIndex = list position. */
    fun moveExercise(index: Int, delta: Int) {
        _state.update { state ->
            val target = index + delta
            if (index !in state.exercises.indices || target !in state.exercises.indices) return@update state
            val list = state.exercises.toMutableList()
            list[index] = list[target].also { list[target] = list[index] }
            state.copy(exercises = list)
        }
    }

    fun updateExerciseParams(index: Int, sets: Int, reps: Int) {
        _state.update { state ->
            state.copy(exercises = state.exercises.mapIndexed { i, te ->
                if (i == index) te.copy(defaultSets = sets.coerceIn(TEMPLATE_SETS), defaultReps = reps.coerceIn(1, 999)) else te
            })
        }
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            runCatching { store(s) }
                .onSuccess { id -> _state.update { it.copy(isSaving = false, savedId = id) } }
                .onFailure { e ->
                    Log.w("Kalos", "Workout not saved", e)
                    _state.update { it.copy(isSaving = false, saveFailed = true) }
                }
        }
    }

    fun onSaveFailedShown() = _state.update { it.copy(saveFailed = false) }

    private suspend fun store(s: BuilderUiState): Long {
        val id = workoutRepository.saveTemplate(
            WorkoutTemplate(
                id = if (editingTemplateId > 0) editingTemplateId else 0,
                name = s.name.trim(),
                description = s.description.trim(),
                estimatedDurationMin = s.estimatedDuration.toIntOrNull() ?: 60,
                exercises = s.exercises,
            )
        )
        val link = s.originalLink
        val newProgramId = s.selectedProgramId
        val newDay = s.selectedDayOfWeek
        when {
            newProgramId == link?.programId && newDay == link?.dayOfWeek -> Unit  // rien à déplacer
            newProgramId != null && newDay != null -> programRepository.linkTemplate(id, newProgramId, newDay, from = link)
            link != null -> programRepository.unlinkTemplate(id, link.programId)
        }
        return id
    }
}
