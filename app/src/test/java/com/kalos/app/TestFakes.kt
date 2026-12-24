package com.kalos.app

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.kalos.app.core.domain.model.*
import com.kalos.app.core.domain.repository.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Main de test, horloge virtuelle pour les délais, et ViewModels fermés à la fin (chronomètres sans fin). */
@OptIn(ExperimentalCoroutinesApi::class)
class MainRule : TestWatcher() {
    val scheduler = TestCoroutineScheduler()
    private val dispatcher = UnconfinedTestDispatcher(scheduler)
    private var store = ViewModelStore()

    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) { close(); Dispatchers.resetMain() }

    @Suppress("RestrictedApi")
    fun <T : ViewModel> keep(vm: T): T = vm.also { store.put(it.toString(), it) }

    /** Comme quitter l'écran pour de bon : onCleared puis annulation des coroutines. */
    fun close() = store.clear()

    fun advance(ms: Long) { scheduler.advanceTimeBy(ms); scheduler.runCurrent() }

    /** Tous les états vus par l'écran, dans l'ordre. */
    fun <T> collect(flow: Flow<T>, into: MutableList<T> = mutableListOf()): Pair<Job, MutableList<T>> =
        CoroutineScope(dispatcher).launch { flow.collect { into += it } } to into
}

class FakePrefs : SharedPreferences, SharedPreferences.Editor {
    private val values = mutableMapOf<String, Any?>()
    override fun getAll(): MutableMap<String, *> = values
    override fun getString(key: String, defValue: String?) = values[key] as String? ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: MutableSet<String>?) = values[key] as MutableSet<String>? ?: defValues
    override fun getInt(key: String, defValue: Int) = values[key] as Int? ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key] as Long? ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key] as Float? ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as Boolean? ?: defValue
    override fun contains(key: String) = key in values
    override fun edit(): SharedPreferences.Editor = this
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun putString(key: String, value: String?) = apply { values[key] = value }
    override fun putStringSet(key: String, v: MutableSet<String>?) = apply { values[key] = v }
    override fun putInt(key: String, value: Int) = apply { values[key] = value }
    override fun putLong(key: String, value: Long) = apply { values[key] = value }
    override fun putFloat(key: String, value: Float) = apply { values[key] = value }
    override fun putBoolean(key: String, value: Boolean) = apply { values[key] = value }
    override fun remove(key: String) = apply { values.remove(key) }
    override fun clear() = apply { values.clear() }
    override fun commit() = true
    override fun apply() = Unit
}

class FakeContext : ContextWrapper(null) {
    private val files = mutableMapOf<String, FakePrefs>()
    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences = files.getOrPut(name) { FakePrefs() }
    override fun getApplicationContext(): Context = this
}

open class FakeWorkouts(vararg val templates: WorkoutTemplate) : WorkoutRepository {
    val completed = mutableListOf<WorkoutLog>()
    val durations = mutableListOf<Long>()
    var logs: List<WorkoutLog> = emptyList()
    override fun getTemplates(): Flow<List<WorkoutTemplate>> = flowOf(templates.toList())
    override suspend fun getTemplate(id: Long) = templates.find { it.id == id }
    override suspend fun saveTemplate(template: WorkoutTemplate) = template.id
    override suspend fun deleteTemplate(template: WorkoutTemplate) = Unit
    override fun getLogs(): Flow<List<WorkoutLog>> = flowOf(logs)
    override fun getLogsForDate(date: String): Flow<List<WorkoutLog>> = flowOf(logs.filter { it.date == date })
    override fun getTrainedDates(): Flow<List<String>> = flowOf(logs.map { it.date }.distinct())
    override suspend fun getLog(id: Long) = logs.find { it.id == id }
    override suspend fun startLog(log: WorkoutLog) = 1L
    override suspend fun finishLog(logId: Long, durationSecs: Long, totalVolume: Float) = Unit
    override suspend fun upsertSet(logId: Long, exerciseId: Long, set: WorkoutSet) = 1L
    override suspend fun getMaxWeight(exerciseId: Long): Float? = null
    override suspend fun getMaxWeightsForExercises(exerciseIds: List<Long>): Map<Long, Float?> = emptyMap()
    override suspend fun getExerciseReference(exerciseId: Long): ExerciseReference? = null
    override suspend fun completeWorkout(log: WorkoutLog, durationSecs: Long): Long {
        completed += log; durations += durationSecs
        return completed.size.toLong()
    }
    override suspend fun editSet(logId: Long, exerciseId: Long, set: WorkoutSet): WorkoutLog? = null
    override suspend fun getExerciseProgression(exerciseId: Long): List<Pair<String, Float>> = emptyList()
    override suspend fun getRepRecords(exerciseId: Long): List<RepRecord> = emptyList()
    override suspend fun logBodyWeight(date: String, weightKg: Float) = Unit
    override fun getBodyWeightHistory(): Flow<List<Pair<String, Float>>> = flowOf(emptyList())
}

/** Mêmes règles que ProgramRepositoryImpl (mêmes suppressions avant l'ajout d'un lien). */
open class FakePrograms(vararg initial: TrainingProgram) : ProgramRepository {
    val programs = MutableStateFlow(initial.toList())
    val saved = mutableListOf<TrainingProgram>()
    fun days(programId: Long, templateId: Long) =
        programs.value.first { it.id == programId }.workouts.filter { it.template?.id == templateId }.map { it.dayOfWeek }.sorted()

    private fun edit(programId: Long, change: (List<ProgramWorkout>) -> List<ProgramWorkout>) =
        programs.update { all -> all.map { if (it.id == programId) it.copy(workouts = change(it.workouts)) else it } }

    override fun getAll(): Flow<List<TrainingProgram>> = programs
    override fun getActive(): Flow<TrainingProgram?> = programs.map { all -> all.firstOrNull { it.isActive } }
    override suspend fun getById(id: Long) = programs.value.find { it.id == id }
    override suspend fun save(program: TrainingProgram): Long { saved += program; return program.id }
    override suspend fun delete(program: TrainingProgram) = Unit
    override suspend fun activate(id: Long) = Unit
    override suspend fun linkTemplate(templateId: Long, programId: Long, dayOfWeek: Int, from: ProgramWorkout?) {
        from?.let { edit(it.programId) { w -> w.filterNot { l -> l.dayOfWeek == it.dayOfWeek && l.template?.id == templateId } } }
        edit(programId) { w ->
            w.filter { it.dayOfWeek != dayOfWeek } +
                ProgramWorkout(programId = programId, template = WorkoutTemplate(id = templateId, name = "t$templateId"), dayOfWeek = dayOfWeek)
        }
    }
    override suspend fun unlinkTemplate(templateId: Long, programId: Long) =
        edit(programId) { w -> w.filter { it.template?.id != templateId } }
    override suspend fun getLinksForTemplate(templateId: Long) =
        programs.value.flatMap { it.workouts }.filter { it.template?.id == templateId }
}

open class FakeUsers(var profile: UserProfile? = null, goal: NutritionGoal? = null) : UserRepository {
    val goalFlow = MutableStateFlow(goal)
    val savedProfiles = mutableListOf<UserProfile>()
    override fun observeProfile(): Flow<UserProfile?> = flowOf(profile)
    override suspend fun getProfile() = profile
    override suspend fun saveProfile(profile: UserProfile) { savedProfiles += profile; this.profile = profile }
    override fun observeGoal(): Flow<NutritionGoal?> = goalFlow
    override suspend fun getGoal() = goalFlow.value
    override suspend fun saveGoal(goal: NutritionGoal) { goalFlow.value = goal }
}

open class FakeMeals(val days: List<DailyTotals> = emptyList()) : MealRepository {
    val entryDates = mutableListOf<String>()
    val added = mutableListOf<MealItem>()
    override fun getMealsForDate(date: String): Flow<List<MealEntry>> = flowOf(emptyList())
    override suspend fun getOrCreateMealEntry(date: String, mealType: MealType): Long { entryDates += date; return entryDates.size.toLong() }
    override suspend fun addItemToMeal(mealEntryId: Long, item: MealItem) { added += item }
    override suspend fun removeItem(itemId: Long) = Unit
    override suspend fun restoreItem(item: MealItem) = Unit
    override fun getDailySummaries(startDate: String, endDate: String): Flow<List<DailyTotals>> =
        flowOf(days.filter { it.date in startDate..endDate })
    override fun getLoggedDates(): Flow<List<String>> = flowOf(days.map { it.date })
    override suspend fun getEarliestMealDate() = days.minOfOrNull { it.date }
    override suspend fun getLatestMealDate() = days.maxOfOrNull { it.date }
}

open class FakeFoods(private vararg val foods: Food) : FoodRepository {
    val saved = mutableListOf<Food>()
    override fun search(query: String, category: String, onlyCustom: Boolean): Flow<List<Food>> =
        flowOf(foods.filter { query.lowercase() in it.name.lowercase() })
    override fun getDistinctCategories(): Flow<List<String>> = flowOf(emptyList())
    override fun getFavorites(): Flow<List<Food>> = flowOf(emptyList())
    override fun getRecent(): Flow<List<Food>> = flowOf(emptyList())
    override fun getAll(): Flow<List<Food>> = flowOf(foods.toList())
    override fun getCustomFoods(): Flow<List<Food>> = flowOf(foods.toList())
    override suspend fun getById(id: Long) = foods.find { it.id == id }
    override suspend fun save(food: Food): Long { saved += food; return 1 }
    override suspend fun delete(food: Food) = Unit
    override suspend fun archiveOrDelete(id: Long) = Unit
    override suspend fun findDuplicate(name: String): Food? = null
    override suspend fun findByBarcode(barcode: String) = foods.find { it.barcode == barcode }
    override suspend fun setFavorite(id: Long, isFavorite: Boolean) = Unit
    override suspend fun markUsed(id: Long) = Unit
    override suspend fun count() = foods.size
}

class FakeMealTemplates : MealTemplateRepository {
    override fun getTemplates(): Flow<List<MealTemplate>> = flowOf(emptyList())
    override suspend fun getTemplate(id: Long): MealTemplate? = null
    override suspend fun saveTemplate(id: Long, name: String, items: List<Pair<Long, Float>>) = 1L
    override suspend fun deleteTemplate(id: Long) = Unit
    override suspend fun applyToMeal(templateId: Long, date: String, mealType: MealType) = Unit
}

class FakeWater(goal: Int = 2000) : WaterRepository {
    private val goal = MutableStateFlow(goal)
    override fun observeWaterForDate(date: String): Flow<Int> = flowOf(0)
    override fun observeGoalMl() = goal
    override suspend fun addWater(amountMl: Int, date: String) = Unit
    override fun setGoalMl(goalMl: Int) { goal.value = goalMl }
}

fun food(name: String, category: String = "Divers", kcal: Float = 100f, serving: Float = 100f, unit: String = "g",
         tags: List<String> = emptyList(), barcode: String? = null, id: Long = 1) = Food(
    id = id, name = name, category = category, kcalPer100g = kcal, proteinPer100g = 0f, carbsPer100g = 0f, fatPer100g = 0f,
    defaultServingG = serving, servingUnit = unit, tags = tags, barcode = barcode,
)

fun template(id: Long, vararg exercises: Exercise, reps: Int = 8, weight: Float = 60f) = WorkoutTemplate(
    id = id, name = "Séance $id",
    exercises = exercises.mapIndexed { i, ex ->
        TemplateExercise(id = i + 1L, templateId = id, exercise = ex, orderIndex = i, defaultSets = 3, defaultReps = reps, defaultWeightKg = weight)
    },
)

val bench = Exercise(id = 1, name = "Développé couché", primaryMuscle = "Pectoraux")
val farmer = Exercise(id = 121, name = "Farmer's walk", primaryMuscle = "Avant-bras", trackingMode = ExerciseTrackingMode.DURATION_WEIGHT)
val plank = Exercise(id = 52, name = "Planche", primaryMuscle = "Abdominaux", trackingMode = ExerciseTrackingMode.DURATION)
