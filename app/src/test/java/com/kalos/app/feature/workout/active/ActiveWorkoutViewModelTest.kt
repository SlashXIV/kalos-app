package com.kalos.app.feature.workout.active

import com.kalos.app.FakeContext
import com.kalos.app.FakeWorkouts
import com.kalos.app.MainRule
import com.kalos.app.bench
import com.kalos.app.core.data.ActiveWorkoutStore
import com.kalos.app.core.data.ExerciseDraft
import com.kalos.app.core.data.SetDraft
import com.kalos.app.core.data.WorkoutDraft
import com.kalos.app.core.domain.model.ExerciseStatus
import com.kalos.app.core.domain.model.WorkoutLog
import com.kalos.app.core.notification.RestAlarm
import com.kalos.app.farmer
import com.kalos.app.plank
import com.kalos.app.template
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** La séance de bout en bout : repository simulé, vrai brouillon, horloge virtuelle pour les attentes. */
class ActiveWorkoutViewModelTest {

    @get:Rule val rule = MainRule()
    private val store = ActiveWorkoutStore(FakeContext())

    private val alarm = object : RestAlarm(FakeContext()) {
        var endAt: Long? = null
        override fun schedule(endAtMillis: Long) { endAt = endAtMillis }
        override fun cancel() { endAt = null }
    }

    private fun started(repo: FakeWorkouts, templateId: Long = 1) =
        rule.keep(ActiveWorkoutViewModel(repo, store, alarm)).also { it.loadTemplate(templateId); rule.advance(1_000) }

    private fun draft(templateId: Long, startedAt: Long, lastSavedAt: Long) = WorkoutDraft(
        templateId = templateId, templateName = "Séance $templateId", startedAt = startedAt, lastSavedAt = lastSavedAt,
        exercises = listOf(ExerciseDraft(1, "Développé couché", "Pectoraux", 1, 0, 3, 8, 60f, 90, "",
            sets = listOf(SetDraft("8", "60", isCompleted = true)))),
    )

    private fun millis(day: LocalDate, hour: Int) = day.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val oneMinuteAgo get() = System.currentTimeMillis() - 60_000

    // ── Brouillon d'une autre séance ─────────────────────────────────────────

    @Test
    fun startingAnotherWorkoutAsksBeforeErasingTheDraft() {
        store.save(draft(templateId = 1, startedAt = oneMinuteAgo, lastSavedAt = System.currentTimeMillis()))

        val vm = started(FakeWorkouts(template(1, bench), template(2, bench)), templateId = 2)

        assertEquals("Séance 1", vm.state.value.templateName)
        assertTrue(vm.state.value.resumeAvailable)
        assertEquals("brouillon intact tant que rien n'est choisi", 1L, store.load()?.templateId)
    }

    @Test
    fun resumingTheOtherWorkoutSavesItUnderItsOwnTemplate() {
        store.save(draft(templateId = 1, startedAt = oneMinuteAgo, lastSavedAt = System.currentTimeMillis()))
        val repo = FakeWorkouts(template(1, bench), template(2, bench))
        val vm = started(repo, templateId = 2)
        vm.resumeDraft()
        vm.loadTemplate(2)          // l'écran se recompose (rotation) : la séance reprise reste ouverte
        assertFalse(vm.state.value.resumeAvailable)
        vm.finish()

        assertEquals(1L to "Séance 1", repo.completed.single().let { it.templateId to it.templateName })
    }

    @Test
    fun startingOverOpensTheRequestedWorkout() {
        store.save(draft(templateId = 1, startedAt = oneMinuteAgo, lastSavedAt = System.currentTimeMillis()))
        val repo = FakeWorkouts(template(1, bench), template(2, bench))
        val vm = started(repo, templateId = 2)
        vm.discardDraftAndStart()
        vm.finish()

        assertEquals(2L, repo.completed.single().templateId)
    }

    @Test
    fun draftIsNotWrittenBackAfterFinishing() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.toggleSetCompleted(0, 0)
        rule.advance(100)           // « Terminer » moins de 400 ms après la dernière saisie
        vm.finish()
        rule.advance(1_000)

        assertNull(store.load())
    }

    @Test
    fun lastInputIsKeptWhenLeavingAtOnce() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.onRepsChange(0, 0, "12")
        rule.advance(100)
        rule.close()                // retour immédiat : ViewModel détruit

        assertEquals("12", store.load()?.exercises?.get(0)?.sets?.get(0)?.reps)
    }

    // ── Date et durée ────────────────────────────────────────────────────────

    @Test
    fun workoutFinishedAfterMidnightKeepsTheDayItStarted() {
        val yesterday = LocalDate.now().minusDays(1)
        store.save(draft(1, startedAt = millis(yesterday, 23), lastSavedAt = System.currentTimeMillis()))
        val repo = FakeWorkouts(template(1, bench))
        started(repo).run { resumeDraft(); finish() }

        val log = repo.completed.single()
        assertEquals(yesterday, Instant.ofEpochMilli(log.startedAt).atZone(ZoneId.systemDefault()).toLocalDate())
        assertEquals(yesterday.toString(), log.date)
    }

    @Test
    fun workoutResumedTwiceTheNextDayKeepsItsDateAndExcludesThePause() {
        val yesterday = LocalDate.now().minusDays(1)
        store.save(draft(1, startedAt = millis(yesterday, 18), lastSavedAt = millis(yesterday, 19)))
        val repo = FakeWorkouts(template(1, bench))
        started(repo).resumeDraft()
        rule.advance(1_000)         // le brouillon réécrit porte un début décalé
        rule.close()
        started(repo).run { resumeDraft(); finish() }

        assertEquals(yesterday.toString(), repo.completed.single().date)
        assertEquals("une heure de séance, pas la nuit", 3600.0, repo.durations.single().toDouble(), 5.0)
    }

    @Test
    fun clockKeepsRunningAfterAFailedSave() {
        val repo = object : FakeWorkouts(template(1, bench)) {
            override suspend fun completeWorkout(log: WorkoutLog, durationSecs: Long): Long = throw IOException("disque plein")
        }
        val vm = started(repo)
        vm.finish()
        assertTrue(vm.state.value.errorMessage != null)
        Thread.sleep(1_100)         // horloge réelle …
        rule.advance(1_000)         // … et top du chronomètre

        assertTrue("chronomètre figé à ${vm.state.value.elapsedSecs} s", vm.state.value.elapsedSecs >= 1)
    }

    // ── Fin du repos ─────────────────────────────────────────────────────────

    /** Attend [ms] en vrai (le repos se mesure à l'horloge), puis laisse le décompte se relire. */
    private fun pass(ms: Long) { Thread.sleep(ms); rule.advance(1_000) }

    @Test
    fun restEndIsPlayedOnceOnScreenWithoutAnAlarm() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.startRest(1)
        pass(1_050)

        assertEquals(1, vm.state.value.restCompletions)
        assertNull(alarm.endAt)
    }

    @Test
    fun leavingTheScreenDuringARestHandsItToTheAlarm() {
        val vm = started(FakeWorkouts(template(1, bench)))
        val before = System.currentTimeMillis()
        vm.startRest(1)
        vm.onVisibilityChange(false)
        assertEquals("à la fin du repos, à la seconde", before + 1_000.0, alarm.endAt!!.toDouble(), 100.0)
        pass(1_050)

        assertEquals("l'alarme l'a dit : rien à rejouer au retour", 0, vm.state.value.restCompletions)
        vm.onVisibilityChange(true)
        assertNull(alarm.endAt)
        assertFalse(vm.state.value.isResting)
    }

    @Test
    fun aRestEndedWhileTheAppWasFrozenIsNotReplayedOnReturn() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.startRest(1)
        vm.onVisibilityChange(false)
        Thread.sleep(2_600)         // téléphone en poche, décompte figé
        vm.onVisibilityChange(true)
        rule.advance(1_000)

        assertEquals(0, vm.state.value.restCompletions)
    }

    @Test
    fun noAlarmOutsideARest() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.onVisibilityChange(false)
        assertNull("aucun repos en cours", alarm.endAt)
        vm.onVisibilityChange(true)
        vm.toggleSetCompleted(0, 0)
        vm.finish()
        vm.onVisibilityChange(false)

        assertNull("séance terminée pendant un repos", alarm.endAt)
    }

    // ── « Passer » ───────────────────────────────────────────────────────────

    @Test
    fun undoingASkipGivesTheValidatedSetsBack() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.onRepsChange(0, 0, "12")
        vm.onWeightChange(0, 0, "62,5")
        vm.toggleSetCompleted(0, 0)
        val before = vm.state.value.exercises[0]

        vm.skipExercise(0)
        vm.undoSkip(0)

        assertEquals(before, vm.state.value.exercises[0])
    }

    @Test
    fun undoingASkipKeepsAnAddedExerciseAdded() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.openAddPicker()
        vm.onExercisePicked(plank)
        vm.skipExercise(1)
        vm.undoSkip(1)

        assertEquals(ExerciseStatus.ADDED, vm.state.value.exercises[1].status)
    }

    @Test
    fun skippedExerciseWithValidatedSetsIsRecorded() {
        val repo = FakeWorkouts(template(1, bench, plank))
        val vm = started(repo)
        vm.toggleSetCompleted(0, 0)
        vm.skipExercise(0)
        vm.skipExercise(1)
        vm.finish()

        assertEquals(
            listOf(ExerciseStatus.PLANNED, ExerciseStatus.SKIPPED),
            repo.completed.single().exercises.map { it.status },
        )
    }

    // ── Ce qui est saisi est ce qui est enregistré ───────────────────────────

    @Test
    fun weightedWalkRecordsNoRepetition() {
        val repo = FakeWorkouts(template(1, farmer, reps = 10, weight = 40f))
        val vm = started(repo)
        vm.onDurationChange(0, 0, "1:00")
        vm.toggleSetCompleted(0, 0)
        vm.finish()

        val exercise = repo.completed.single().exercises.single()
        assertEquals(0, exercise.sets[0].reps)
        assertEquals(60, exercise.sets[0].durationSecs)
        assertEquals(0f, exercise.totalVolume)
    }

    @Test
    fun repetitionsLeftInAnOldDraftAreNotRecorded() {
        store.save(draft(1, oneMinuteAgo, System.currentTimeMillis()).let { d ->
            d.copy(exercises = d.exercises.map { it.copy(trackingMode = "DURATION_WEIGHT") })
        })
        val repo = FakeWorkouts(template(1, farmer))
        started(repo).run { resumeDraft(); finish() }

        assertEquals(0, repo.completed.single().exercises.single().sets[0].reps)
    }

    @Test
    fun unreadableWeightCannotBeValidated() {
        val vm = started(FakeWorkouts(template(1, bench)))
        vm.onWeightChange(0, 0, "82,,5")

        assertFalse(vm.toggleSetCompleted(0, 0))
        assertFalse(vm.state.value.exercises[0].sets[0].isCompleted)
        assertTrue(vm.state.value.errorMessage != null)
    }

    @Test
    fun weightMadeUnreadableAfterValidationStopsTheSave() {
        val repo = FakeWorkouts(template(1, plank, bench))
        val vm = started(repo)
        vm.toggleSetCompleted(1, 0)
        vm.onWeightChange(1, 0, "82,,5")
        vm.finish()

        assertEquals(emptyList<WorkoutLog>(), repo.completed)
        assertEquals("l'exercice à corriger est montré", 1, vm.state.value.currentExIndex)
    }

    @Test
    fun templateSavedWithANegativeNumberOfSetsStillOpens() {
        val broken = template(1, bench).let { t -> t.copy(exercises = t.exercises.map { it.copy(defaultSets = -1) }) }

        assertEquals(1, started(FakeWorkouts(broken)).state.value.exercises[0].sets.size)
    }
}
