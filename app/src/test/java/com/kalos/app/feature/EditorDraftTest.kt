package com.kalos.app.feature

import androidx.lifecycle.SavedStateHandle
import com.kalos.app.FakeFoods
import com.kalos.app.FakeMealTemplates
import com.kalos.app.FakePrograms
import com.kalos.app.FakeUsers
import com.kalos.app.FakeWorkouts
import com.kalos.app.MainRule
import com.kalos.app.NoExercises
import com.kalos.app.bench
import com.kalos.app.core.data.remote.ScannedFoodHolder
import com.kalos.app.core.domain.model.NutritionGoal
import com.kalos.app.core.domain.model.ProgramWorkout
import com.kalos.app.core.domain.model.TrainingProgram
import com.kalos.app.core.domain.model.UserProfile
import com.kalos.app.core.domain.model.WorkoutLog
import com.kalos.app.core.domain.model.WorkoutTemplate
import com.kalos.app.core.domain.usecase.CalculateBmrUseCase
import com.kalos.app.core.domain.usecase.CalculateMacroGoalsUseCase
import com.kalos.app.core.domain.usecase.CalculateTdeeUseCase
import com.kalos.app.core.domain.usecase.EstimateActivityEnergyUseCase
import com.kalos.app.feature.nutrition.custom.CustomFoodViewModel
import com.kalos.app.feature.nutrition.templates.MealTemplateEditorViewModel
import com.kalos.app.feature.profile.EditGoalsViewModel
import com.kalos.app.feature.profile.EditProfileViewModel
import com.kalos.app.feature.workout.LogActivityViewModel
import com.kalos.app.feature.workout.builder.WorkoutBuilderViewModel
import com.kalos.app.feature.workout.program.ProgramEditorViewModel
import com.kalos.app.food
import com.kalos.app.template
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/**
 * Les six éditeurs : rien à demander si rien n'a changé, une saisie protégée sinon, et rendue quand
 * Android a fermé l'app (même SavedStateHandle, ViewModel neuf).
 */
class EditorDraftTest {

    @get:Rule val rule = MainRule()

    private val tdee = CalculateTdeeUseCase(CalculateBmrUseCase())
    private val macros = CalculateMacroGoalsUseCase(tdee)
    private val profile = UserProfile(name = "Essai", age = 31, heightCm = 178.5f, weightKg = 82.5f, targetWeightKg = 78.5f)
    private val fullBody = template(1, bench)
    private val program = TrainingProgram(id = 1, name = "Force", workouts = listOf(ProgramWorkout(programId = 1, template = fullBody, dayOfWeek = 1)))

    /** Ouvre, vérifie que rien n'a changé, modifie, puis rouvre comme après une fermeture par Android. */
    private fun <VM : androidx.lifecycle.ViewModel, S> check(
        handle: SavedStateHandle, open: (SavedStateHandle) -> VM, state: (VM) -> S, hasChanges: (VM, S) -> Boolean, edit: (VM) -> Unit, content: (S) -> Any?,
    ) {
        val vm = rule.keep(open(handle))
        assertFalse("rien n'a changé à l'ouverture", hasChanges(vm, state(vm)))
        val before = content(state(vm))
        edit(vm)
        assertTrue("la saisie est repérée", hasChanges(vm, state(vm)))
        val typed = content(state(vm))

        val reopened = rule.keep(open(handle))
        assertEquals("saisie rendue", typed, content(state(reopened)))
        assertTrue("toujours pas enregistrée", hasChanges(reopened, state(reopened)))
        assertTrue("témoin", before != typed)
    }

    @Test
    fun workout() = check(
        SavedStateHandle(mapOf("templateId" to 1L)), { WorkoutBuilderViewModel(FakeWorkouts(fullBody), NoExercises, FakePrograms(program), it) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) },
        { vm -> vm.onNameChange("Full body bis"); vm.updateExerciseParams(0, 5, 5); vm.onDaySelected(3) },
        { s -> listOf(s.name, s.exercises.map { it.defaultSets to it.exercise.name }, s.selectedDayOfWeek, s.availablePrograms.size) },
    )

    @Test
    fun program() = check(
        SavedStateHandle(mapOf("programId" to 1L)), { ProgramEditorViewModel(it, FakePrograms(program), FakeWorkouts(fullBody)) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) },
        { vm -> vm.setDurationWeeks(12); vm.assign(2, fullBody); vm.assign(1, null) },
        { s -> listOf(s.durationWeeks, s.assignments.mapValues { it.value?.name }, s.templates.size) },
    )

    @Test
    fun favouriteMeal() = check(
        SavedStateHandle(), { MealTemplateEditorViewModel(FakeMealTemplates(), FakeFoods(food("Riz", id = 2)), it) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) },
        { vm -> vm.onNameChange("Bol"); vm.addFood(2); vm.onAmountChange(0, 30.5f) },
        { s -> listOf(s.name, s.items.map { it.food.name to it.amountG }) },
    )

    @Test
    fun customFood() = check(
        SavedStateHandle(mapOf("foodId" to 1L)), { CustomFoodViewModel(FakeFoods(food("Barre")), ScannedFoodHolder(), it) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) },
        { vm -> vm.onNameChange("Barre maison"); vm.onKcalChange("250,5") },
        { s -> listOf(s.name, s.kcal, s.isEditing) },
    )

    @Test
    fun profile() = check(
        SavedStateHandle(), { EditProfileViewModel(it, FakeUsers(profile), macros) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) }, { vm -> vm.onWeightChange("80,2") }, { s -> s.weightKg },
    )

    @Test
    fun goals() = check(
        SavedStateHandle(), { EditGoalsViewModel(it, FakeUsers(profile, NutritionGoal()), macros, tdee, CalculateBmrUseCase()) },
        { it.state.value }, { vm, s -> vm.hasChanges(s) }, { vm -> vm.onProteinChange("180") }, { s -> s.protein },
    )

    @Test
    fun undoingAnEditLeavesNothingToProtect() {
        val vm = rule.keep(EditProfileViewModel(SavedStateHandle(), FakeUsers(profile), macros))
        vm.onWeightChange("80")
        vm.onWeightChange("82,5")

        assertFalse(vm.hasChanges(vm.state.value))
    }

    // ── Base qui échoue : un message, pas un plantage ────────────────────────

    private class FullDisk(vararg t: WorkoutTemplate) : FakeWorkouts(*t) {
        override suspend fun saveTemplate(template: WorkoutTemplate): Long = throw IOException("disque plein")
        override suspend fun completeWorkout(log: WorkoutLog, durationSecs: Long): Long = throw IOException("disque plein")
    }

    @Test
    fun aFailedSaveIsSaidAndKeepsTheInput() {
        val workout = rule.keep(WorkoutBuilderViewModel(FullDisk(fullBody), NoExercises, FakePrograms(), SavedStateHandle(mapOf("templateId" to 1L))))
        workout.onNameChange("Full body bis")
        workout.save()
        assertEquals(true to "Full body bis", workout.state.value.let { it.saveFailed to it.name })
        assertNull(workout.state.value.savedId)

        val programs = object : FakePrograms(program) {
            override suspend fun save(program: TrainingProgram): Long = throw IOException("disque plein")
        }
        val editor = rule.keep(ProgramEditorViewModel(SavedStateHandle(mapOf("programId" to 1L)), programs, FakeWorkouts(fullBody)))
        editor.save()
        assertEquals(true to false, editor.state.value.let { it.saveFailed to it.isSaved })

        val activity = rule.keep(LogActivityViewModel(FullDisk(), FakeUsers(), EstimateActivityEnergyUseCase()))
        activity.logActivity("Yoga", null, 3600, "2026-12-24", "")
        assertEquals(false, activity.saved.value)
    }
}
