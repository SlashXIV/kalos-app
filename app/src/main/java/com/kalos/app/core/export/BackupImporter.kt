package com.kalos.app.core.export

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.kalos.app.core.data.DietaryPreferencesStore
import com.kalos.app.core.data.OnlineLookupStore
import com.kalos.app.core.data.ThemePreferenceStore
import com.kalos.app.core.data.util.normalizeForSearch
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.dao.ExerciseDao
import com.kalos.app.core.database.dao.FoodDao
import com.kalos.app.core.database.dao.ImportDao
import com.kalos.app.core.database.entity.*
import com.kalos.app.core.domain.model.DietaryFilter
import com.kalos.app.core.domain.repository.WaterRepository
import com.kalos.app.core.notification.IntelligentReminderScheduler
import com.kalos.app.core.notification.ReminderScheduler
import com.kalos.app.core.ui.theme.AppearanceSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupImporter @Inject constructor(
    private val database: KalosDatabase,
    private val importDao: ImportDao,
    private val foodDao: FoodDao,
    private val exerciseDao: ExerciseDao,
    private val dietaryPrefsStore: DietaryPreferencesStore,
    private val waterRepository: WaterRepository,
    private val themeStore: ThemePreferenceStore,
    private val onlineLookupStore: OnlineLookupStore,
    private val reminderScheduler: ReminderScheduler,
    private val smartReminderScheduler: IntelligentReminderScheduler,
    @ApplicationContext private val context: Context,
) {
    companion object {
        private const val SUPPORTED_EXPORT_VERSION = 1
    }

    // ignoreUnknownKeys: tolerate fields added in a newer version
    // coerceInputValues: tolerate null sent on non-null fields with defaults
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Reads and validates the backup file without writing anything.
     * Call this first; on success pass the result to [import].
     */
    fun readAndValidate(uri: Uri): Result<KalosBackup> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: error("Impossible de lire le fichier")

        val backup = runCatching { json.decodeFromString<KalosBackup>(raw) }
            .getOrElse { throw IllegalArgumentException("ce fichier n'est pas une sauvegarde Kalos, ou il est abîmé", it) }

        require(backup.exportVersion == SUPPORTED_EXPORT_VERSION) {
            "Version du format non supportée (reçu : v${backup.exportVersion}, supporté : v$SUPPORTED_EXPORT_VERSION)"
        }
        require(backup.exportedAt.isNotBlank()) { "Champ exportedAt manquant ou vide" }

        backup
    }

    /**
     * Imports a validated backup atomically.
     *
     * Sequence:
     *   1. Validate FK references against the backup contents AND current seed data.
     *      Any orphan reference aborts the import BEFORE any data is touched.
     *   2. Inside a single Room transaction: clear user data, then re-insert.
     *      If any step throws, the transaction rolls back and the previous data
     *      is preserved.
     *   3. Only then restore the settings (SharedPreferences), which cannot be rolled back.
     *
     * Seed rows (foods with isCustom=false, exercises) are never touched, except their
     * "recent" and "favorite" marks.
     *
     * ID remapping: every entity with an auto-generated PK is inserted with id=0
     * so Room assigns a new ID. A map of old→new IDs is propagated to child rows.
     */
    suspend fun import(backup: KalosBackup): Result<Unit> = runCatching {
        val resolveExercise = exerciseResolver(backup)

        // ── 1. Validate references before touching anything ──────────────────
        validateReferences(backup, resolveExercise)

        // ── 2. Transactional clear + insert (rollback on any failure) ────────
        val programIdMap = database.withTransaction {
            clearAndInsert(backup, resolveExercise)
        }

        // ── 3. Settings, once the data is committed ──────────────────────────
        restoreSettings(backup, programIdMap)
    }

    /**
     * Walks every FK reference in the backup and ensures the target exists
     * either in the backup itself or in the current seed data. Throws on
     * the first orphan found, with a human-readable French message.
     */
    /**
     * Maps a backup exercise id to this device's id. Seed exercise ids depend on install
     * history (new seeds are appended by later versions), so they are matched by seedId;
     * ids without a seedId (older backups) are kept as-is.
     */
    private suspend fun exerciseResolver(backup: KalosBackup): (Long) -> Long {
        val idBySeedId = exerciseDao.getAllOnce()
            .mapNotNull { e -> e.seedId?.let { it to e.id } }
            .toMap()
        return { oldId -> backup.exerciseSeedIds[oldId]?.let { idBySeedId[it] } ?: oldId }
    }

    private suspend fun validateReferences(backup: KalosBackup, resolveExercise: (Long) -> Long) {
        // Custom foods present in the backup (will be remapped at insert).
        val backupFoodIds = backup.customFoods.map { it.id }.toSet()

        // Seed foods currently in the DB (their IDs are assumed stable across builds).
        val seedFoodIds = foodDao.getAll().first()
            .filter { !it.isCustom }
            .map { it.id }
            .toSet()

        val validFoodIds = backupFoodIds + seedFoodIds

        val orphanFoodIds = (
            backup.mealEntries.asSequence().flatMap { it.items.asSequence() }.map { it.foodId } +
                backup.mealTemplates.asSequence().flatMap { it.items.asSequence() }.map { it.foodId }
            )
            .filter { it !in validFoodIds }
            .toSet()

        if (orphanFoodIds.isNotEmpty()) {
            val sample = orphanFoodIds.take(5).joinToString()
            val suffix = if (orphanFoodIds.size > 5) " (+${orphanFoodIds.size - 5} autres)" else ""
            error("Aliments introuvables référencés dans les repas ou favoris : $sample$suffix")
        }

        // Templates present in the backup.
        val backupTemplateIds = backup.workoutTemplates.map { it.id }.toSet()

        // program_workout.templateId is NOT NULL → orphan is a hard fail.
        val orphanProgramTemplateIds = backup.trainingPrograms
            .asSequence()
            .flatMap { it.workouts.asSequence() }
            .map { it.templateId }
            .filter { it !in backupTemplateIds }
            .toSet()

        if (orphanProgramTemplateIds.isNotEmpty()) {
            val sample = orphanProgramTemplateIds.take(5).joinToString()
            error("Programmes référencent des séances introuvables : $sample")
        }

        // workout_template_exercise.exerciseId is a RESTRICT FK → fail early with a clear message
        // instead of a constraint error mid-transaction.
        val existingExerciseIds = exerciseDao.getAllOnce().map { it.id }.toSet()
        val orphanExerciseIds = backup.workoutTemplates.asSequence()
            .flatMap { it.exercises.asSequence() }
            .map { resolveExercise(it.exerciseId) }
            .filter { it !in existingExerciseIds }
            .toSet()
        if (orphanExerciseIds.isNotEmpty()) {
            error("Séances référençant des exercices introuvables : ${orphanExerciseIds.take(5).joinToString()}")
        }

        // workout_log.templateId is nullable → we don't fail, we'll just null it
        // out at insert time. No check needed here.
    }

    private fun restoreSettings(backup: KalosBackup, programIdMap: Map<Long, Long>) {
        val restoredFilters = backup.dietaryFilters
            .mapNotNull { runCatching { DietaryFilter.valueOf(it) }.getOrNull() }
            .toSet()
        DietaryFilter.entries.forEach { filter ->
            dietaryPrefsStore.setFilter(filter, filter in restoredFilters)
        }
        waterRepository.setGoalMl(backup.waterGoalMl)

        backup.onlineLookup?.let(onlineLookupStore::setEnabled)
        backup.appearance?.let {
            themeStore.restore(AppearanceSettings(it.paletteId, it.brightness, it.motion, it.vibrations))
        }
        backup.reminders?.let {
            // Hours outside 0..23 would crash the scheduler at every app start.
            reminderScheduler.setNotifHour(it.programHour.coerceIn(0, 23))
            smartReminderScheduler.setNutritionEnabled(it.nutrition)
            smartReminderScheduler.setWorkoutEnabled(it.workout)
            smartReminderScheduler.setHydrationEnabled(it.hydration)
            smartReminderScheduler.setInactivityDays(it.inactivityDays)
            smartReminderScheduler.setHour(it.smartHour.coerceIn(0, 23))
            smartReminderScheduler.setEnabled(it.smartEnabled)
        }
        // Reminders are stored per program id, and every program just got a new one. Backups older
        // than v4.4.1 carry no reminder: take the one this device holds under the old id.
        backup.trainingPrograms.forEach { prog ->
            val reminder = prog.reminder ?: reminderScheduler.backupOf(prog.id)
            if (reminder == ProgramReminderBackup()) return@forEach
            val newId = programIdMap.getValue(prog.id)
            reminderScheduler.setProgramDayOf(newId, reminder.dayOf)
            reminderScheduler.setProgramDayBefore(newId, reminder.dayBefore)
            reminderScheduler.setProgramEnabled(newId, reminder.enabled)
        }
    }

    /** Returns the program ids, old → new. */
    private suspend fun clearAndInsert(backup: KalosBackup, resolveExercise: (Long) -> Long): Map<Long, Long> {
        // ── Clear user data in FK-safe order ─────────────────────────────────
        importDao.clearMealEntries()        // cascades → meal_entry_item
        importDao.clearWorkoutLogs()        // cascades → workout_log_exercise → workout_log_set
        importDao.clearPrograms()           // cascades → program_workout
        importDao.clearWorkoutTemplates()   // cascades → workout_template_exercise
        importDao.clearMealTemplates()      // cascades → meal_template_item (before custom foods)
        importDao.clearCustomFoods()        // safe: no meal_entry_item nor meal_template_item refs left
        importDao.clearWaterIntake()
        importDao.clearBodyWeight()

        // ── Profile & nutrition goal ─────────────────────────────────────────
        backup.profile?.let { p ->
            importDao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    name = p.name, age = p.age, sex = p.sex,
                    heightCm = p.heightCm, weightKg = p.weightKg,
                    targetWeightKg = p.targetWeightKg, activityLevel = p.activityLevel,
                    goal = p.goal, createdAt = p.createdAt,
                    onboardingCompleted = p.onboardingCompleted,
                )
            )
        }
        backup.nutritionGoal?.let { g ->
            importDao.upsertGoal(
                NutritionGoalEntity(
                    id = 1,
                    kcal = g.kcal, proteinG = g.proteinG, carbsG = g.carbsG,
                    fatG = g.fatG, isCustom = g.isCustom, updatedAt = g.updatedAt,
                )
            )
        }

        // ── Marks on catalog rows (the rows themselves are never touched) ────
        backup.recentFoods?.let { recents ->
            importDao.clearCatalogRecents()
            recents.forEach { (id, lastUsedAt) -> foodDao.updateLastUsed(id, lastUsedAt) }
        }
        backup.favoriteExerciseIds?.let { ids ->
            importDao.clearFavoriteExercises()
            ids.forEach { exerciseDao.setFavorite(resolveExercise(it), true) }
        }

        // ── Custom foods — build old_id → new_id map ─────────────────────────
        val foodIdMap = mutableMapOf<Long, Long>()
        backup.customFoods.forEach { f ->
            val newId = importDao.insertFood(
                FoodEntity(
                    id = 0,
                    name = f.name, nameNormalized = f.name.normalizeForSearch(),
                    brand = f.brand, category = f.category,
                    kcalPer100g = f.kcalPer100g, proteinPer100g = f.proteinPer100g,
                    carbsPer100g = f.carbsPer100g, fatPer100g = f.fatPer100g,
                    fiberPer100g = f.fiberPer100g, sugarPer100g = f.sugarPer100g,
                    defaultServingG = f.defaultServingG,
                    servingUnit = f.servingUnit, isFavorite = f.isFavorite,
                    lastUsedAt = f.lastUsedAt, barcode = f.barcode,
                    isCustom = true, tags = f.tags, isArchived = f.isArchived,
                )
            )
            foodIdMap[f.id] = newId
        }

        // ── Meal entries ─────────────────────────────────────────────────────
        // Backups made before v4.1.0 may hold several slots for the same (date, mealType):
        // merge them, the table now enforces one slot per meal per day.
        val entryIdBySlot = mutableMapOf<Pair<String, String>, Long>()
        // A meal without a readable date shows nowhere and used to crash the history.
        backup.mealEntries.filter { runCatching { LocalDate.parse(it.date) }.isSuccess }.forEach { entry ->
            val newEntryId = entryIdBySlot.getOrPut(entry.date to entry.mealType) {
                importDao.insertMealEntry(MealEntryEntity(id = 0, date = entry.date, mealType = entry.mealType))
            }
            entry.items.forEach { item ->
                // Remap custom food IDs; seed food IDs are passed through.
                val resolvedFoodId = foodIdMap[item.foodId] ?: item.foodId
                importDao.insertMealItem(
                    MealEntryItemEntity(
                        id = 0, mealEntryId = newEntryId, foodId = resolvedFoodId,
                        amountG = item.amountG, kcal = item.kcal,
                        proteinG = item.proteinG, carbsG = item.carbsG, fatG = item.fatG,
                    )
                )
            }
        }

        // ── Water intake & body weight ───────────────────────────────────────
        backup.waterIntake.forEach { w ->
            importDao.insertWaterIntake(WaterIntakeEntity(date = w.date, totalMl = w.totalMl))
        }
        backup.bodyWeight.forEach { bw ->
            importDao.insertBodyWeight(
                BodyWeightEntity(id = 0, date = bw.date, weightKg = bw.weightKg, note = bw.note)
            )
        }

        // ── Meal templates (favourites) — remap custom food ids like meal items ──
        backup.mealTemplates.forEach { t ->
            val newTemplateId = importDao.insertMealTemplate(
                MealTemplateEntity(id = 0, name = t.name, createdAt = t.createdAt)
            )
            t.items.forEach { item ->
                val resolvedFoodId = foodIdMap[item.foodId] ?: item.foodId
                importDao.insertMealTemplateItem(
                    MealTemplateItemEntity(
                        id = 0, templateId = newTemplateId,
                        foodId = resolvedFoodId, amountG = item.amountG,
                    )
                )
            }
        }

        // ── Workout templates — build old_id → new_id map ────────────────────
        val templateIdMap = mutableMapOf<Long, Long>()
        backup.workoutTemplates.forEach { t ->
            val newTemplateId = importDao.insertWorkoutTemplate(
                WorkoutTemplateEntity(
                    id = 0, name = t.name, description = t.description,
                    estimatedDurationMin = t.estimatedDurationMin,
                    createdAt = t.createdAt, updatedAt = t.createdAt,
                )
            )
            templateIdMap[t.id] = newTemplateId
            t.exercises.forEach { ex ->
                importDao.insertTemplateExercise(
                    WorkoutTemplateExEntity(
                        id = 0, templateId = newTemplateId, exerciseId = resolveExercise(ex.exerciseId),
                        orderIndex = ex.orderIndex, defaultSets = ex.defaultSets,
                        defaultReps = ex.defaultReps, defaultWeightKg = ex.defaultWeightKg,
                        restSeconds = ex.restSeconds, notes = ex.notes,
                    )
                )
            }
        }

        // ── Workout logs ─────────────────────────────────────────────────────
        backup.workoutLogs.forEach { log ->
            // log.templateId is nullable: if it points to a missing template,
            // null it out gracefully rather than carrying a dead reference.
            val resolvedTemplateId = log.templateId?.let { templateIdMap[it] }
            val newLogId = importDao.insertWorkoutLog(
                WorkoutLogEntity(
                    id = 0,
                    templateId = resolvedTemplateId,
                    templateName = log.templateName, date = log.date,
                    startedAt = log.startedAt, finishedAt = log.finishedAt,
                    durationSecs = log.durationSecs, notes = log.notes,
                    totalVolumeKg = log.totalVolumeKg,
                    activityType = log.activityType, energyKcal = log.energyKcal,
                )
            )
            log.exercises.forEach { ex ->
                val newLogExId = importDao.insertLogExercise(
                    WorkoutLogExEntity(
                        id = 0, logId = newLogId, exerciseId = resolveExercise(ex.exerciseId),
                        exerciseName = ex.exerciseName, orderIndex = ex.orderIndex,
                        status = ex.status, replacedExerciseName = ex.replacedExerciseName,
                    )
                )
                ex.sets.forEach { s ->
                    importDao.insertLogSet(
                        WorkoutLogSetEntity(
                            id = 0, logExerciseId = newLogExId, setNumber = s.setNumber,
                            reps = s.reps, weightKg = s.weightKg, durationSecs = s.durationSecs,
                            isCompleted = s.isCompleted, rpe = s.rpe,
                        )
                    )
                }
            }
        }

        // ── Training programs ────────────────────────────────────────────────
        // Un seul programme actif, comme l'impose activate() : un fichier modifié à la main
        // ou ancien peut en marquer plusieurs, le premier l'emporte.
        val activeProgramId = backup.trainingPrograms.firstOrNull { it.isActive }?.id
        val programIdMap = mutableMapOf<Long, Long>()
        backup.trainingPrograms.forEach { prog ->
            val newProgId = importDao.insertProgram(
                TrainingProgramEntity(
                    id = 0, name = prog.name, description = prog.description,
                    durationWeeks = prog.durationWeeks, daysPerWeek = prog.daysPerWeek,
                    isActive = prog.id == activeProgramId, isCustom = prog.isCustom, createdAt = prog.createdAt,
                )
            )
            programIdMap[prog.id] = newProgId
            prog.workouts.forEach { w ->
                // Validation guaranteed templateId is in templateIdMap.
                val resolvedTemplateId = templateIdMap.getValue(w.templateId)
                importDao.insertProgramWorkout(
                    ProgramWorkoutEntity(
                        id = 0, programId = newProgId, templateId = resolvedTemplateId,
                        dayOfWeek = w.dayOfWeek, weekNumber = w.weekNumber,
                    )
                )
            }
        }
        return programIdMap
    }
}
