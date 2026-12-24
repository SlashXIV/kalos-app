package com.kalos.app.feature.workout.program

import androidx.lifecycle.SavedStateHandle
import com.kalos.app.FakeMeals
import com.kalos.app.FakeContext
import com.kalos.app.FakeMealTemplates
import com.kalos.app.FakePrograms
import com.kalos.app.FakeUsers
import com.kalos.app.FakeWater
import com.kalos.app.FakeWorkouts
import com.kalos.app.MainRule
import com.kalos.app.bench
import com.kalos.app.core.data.MomentsStore
import com.kalos.app.core.domain.model.ActivityType
import com.kalos.app.core.domain.model.Exercise
import com.kalos.app.core.domain.model.ProgramWorkout
import com.kalos.app.core.domain.model.TrainingProgram
import com.kalos.app.core.domain.model.WorkoutLog
import com.kalos.app.core.domain.repository.ExerciseRepository
import com.kalos.app.feature.nutrition.NutritionViewModel
import com.kalos.app.feature.workout.builder.WorkoutBuilderViewModel
import com.kalos.app.template
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Modifier une séance ou un programme ne touche que ce que l'écran montre. */
class ProgramEditingTest {

    @get:Rule val rule = MainRule()

    private object NoExercises : ExerciseRepository {
        override fun filter(query: String, muscle: String, type: String, equipment: String, onlyFavorites: Boolean): Flow<List<Exercise>> = flowOf(emptyList())
        override suspend fun setFavorite(id: Long, isFavorite: Boolean) = Unit
        override fun getAll(): Flow<List<Exercise>> = flowOf(emptyList())
        override suspend fun getById(id: Long): Exercise? = null
        override suspend fun getMuscleGroups(): List<String> = emptyList()
        override suspend fun getEquipmentTypes(): List<String> = emptyList()
        override suspend fun save(exercise: Exercise) = 0L
        override suspend fun delete(exercise: Exercise) = Unit
        override suspend fun count() = 0
    }

    private val fullBody = template(1, bench)

    private fun program(id: Long, vararg days: Int, isActive: Boolean = false) = TrainingProgram(
        id = id, name = "Programme $id", daysPerWeek = days.size, isActive = isActive, isCustom = true, createdAt = 1_000,
        workouts = days.map { ProgramWorkout(programId = id, template = fullBody, dayOfWeek = it) },
    )

    private fun builder(programs: FakePrograms) =
        rule.keep(WorkoutBuilderViewModel(FakeWorkouts(fullBody), NoExercises, programs)).also { it.loadTemplate(1) }

    @Test
    fun renamingAWorkoutKeepsItsThreeDays() {
        val programs = FakePrograms(program(1, 1, 3, 5, isActive = true))
        builder(programs).run { onNameChange("Full body bis"); save() }

        assertEquals(listOf(1, 3, 5), programs.days(1, 1))
    }

    @Test
    fun movingAWorkoutOnlyMovesTheDayShown() {
        val programs = FakePrograms(program(1, 1, 3, 5))
        val vm = builder(programs)
        assertEquals("jours annoncés comme inchangés", listOf(3, 5), vm.state.value.otherDays)
        vm.onDaySelected(2)
        vm.save()

        assertEquals(listOf(2, 3, 5), programs.days(1, 1))
    }

    @Test
    fun changingProgramRemovesTheWorkoutFromTheOldOne() {
        val programs = FakePrograms(program(1, 2), program(2))
        builder(programs).run { onProgramSelected(2); onDaySelected(4); save() }

        assertEquals(listOf(emptyList(), listOf(4)), listOf(programs.days(1, 1), programs.days(2, 1)))
    }

    @Test
    fun touchingTheSameProgramAgainKeepsItsDay() {
        val programs = FakePrograms(program(1, 2))
        builder(programs).run { onProgramSelected(1); save() }

        assertEquals(listOf(2), programs.days(1, 1))
    }

    @Test
    fun aProgramWithoutADayCannotBeSaved() {
        val programs = FakePrograms(program(1, 2), program(2))
        val vm = builder(programs)
        vm.onProgramSelected(2)
        assertFalse(vm.state.value.canSave)
        vm.save()

        assertEquals("ancien lien gardé", listOf(2), programs.days(1, 1))
    }

    @Test
    fun choosingNoProgramRemovesTheWorkoutFromIt() {
        val programs = FakePrograms(program(1, 1, 3))
        builder(programs).run { onProgramSelected(null); save() }

        assertEquals(emptyList<Int>(), programs.days(1, 1))
    }

    @Test
    fun setsAreBounded() {
        val vm = builder(FakePrograms())
        val bounded = listOf(-1, 0, 5, 999).map { vm.updateExerciseParams(0, it, 8); vm.state.value.exercises[0].defaultSets }

        assertEquals(listOf(1, 1, 5, 20), bounded)
    }

    @Test
    fun editingTheActiveProgramKeepsItActiveAndItsCreationDate() {
        val programs = FakePrograms(program(1, 1, 3, 5, isActive = true))
        val vm = rule.keep(ProgramEditorViewModel(SavedStateHandle(mapOf("programId" to 1L)), programs, FakeWorkouts(fullBody)))
        vm.setName("Force 2")
        vm.save()

        val saved = programs.saved.single()
        assertEquals(Triple("Force 2", true, 1_000L), Triple(saved.name, saved.isActive, saved.createdAt))
    }

    @Test
    fun onlyThePlannedWorkoutMarksTheDayAsDone() {
        val today = LocalDate.now()
        fun doneAfter(log: WorkoutLog): Boolean? {
            val planned = TrainingProgram(id = 1, name = "Force", isActive = true,
                workouts = listOf(ProgramWorkout(programId = 1, template = fullBody, dayOfWeek = today.dayOfWeek.value)))
            val vm = rule.keep(NutritionViewModel(SavedStateHandle(), FakeMeals(), FakeUsers(), FakeWater(), FakeMealTemplates(), FakePrograms(planned),
                FakeWorkouts().apply { logs = listOf(log) }, MomentsStore(FakeContext())))
            rule.collect(vm.todayWorkout)
            rule.advance(1_000)
            return vm.todayWorkout.value?.done
        }

        assertEquals(false, doneAfter(WorkoutLog(date = today.toString(), startedAt = 0, activityType = ActivityType.YOGA)))
        assertEquals(true, doneAfter(WorkoutLog(date = today.toString(), startedAt = 0, templateId = 1)))
    }
}
