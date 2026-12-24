package com.kalos.app.core.database.dao

import androidx.room.*
import com.kalos.app.core.database.entity.BodyWeightEntity
import com.kalos.app.core.database.entity.WorkoutLogEntity
import com.kalos.app.core.database.entity.WorkoutLogExEntity
import com.kalos.app.core.database.entity.WorkoutLogSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_log ORDER BY startedAt DESC")
    fun getAll(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_log WHERE date = :date")
    fun getForDate(date: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT DISTINCT date FROM workout_log ORDER BY date DESC LIMIT 60")
    fun getTrainedDates(): Flow<List<String>>

    @Query("SELECT * FROM workout_log WHERE id = :id")
    suspend fun getById(id: Long): WorkoutLogEntity?

    // ABORT: caller always passes id=0 (autoincrement). A non-zero id implies a programming
    // error — REPLACE would silently CASCADE-delete every exercise + set of the conflicting log.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(log: WorkoutLogEntity): Long

    @Update
    suspend fun updateLog(log: WorkoutLogEntity)

    @Delete
    suspend fun deleteLog(log: WorkoutLogEntity)

    // Log exercises
    @Query("SELECT * FROM workout_log_exercise WHERE logId = :logId ORDER BY orderIndex ASC")
    fun getExercisesForLog(logId: Long): Flow<List<WorkoutLogExEntity>>

    @Query("SELECT * FROM workout_log_exercise WHERE logId = :logId ORDER BY orderIndex ASC")
    suspend fun getExercisesForLogOnce(logId: Long): List<WorkoutLogExEntity>

    // Batched loads for log lists (callers chunk ids below SQLite's 999-variable limit).
    @Query("SELECT * FROM workout_log_exercise WHERE logId IN (:logIds) ORDER BY orderIndex ASC")
    suspend fun getExercisesForLogs(logIds: List<Long>): List<WorkoutLogExEntity>

    @Query("""
        SELECT s.* FROM workout_log_set s JOIN workout_log_exercise e ON s.logExerciseId = e.id
        WHERE e.logId IN (:logIds) ORDER BY s.setNumber ASC
    """)
    suspend fun getSetsForLogs(logIds: List<Long>): List<WorkoutLogSetEntity>

    // ABORT: caller passes id=0. REPLACE here would CASCADE-delete every set of the conflicting row.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLogExercise(ex: WorkoutLogExEntity): Long

    // Sets
    @Query("SELECT * FROM workout_log_set WHERE logExerciseId = :logExerciseId ORDER BY setNumber ASC")
    fun getSetsForExercise(logExerciseId: Long): Flow<List<WorkoutLogSetEntity>>

    @Query("SELECT * FROM workout_log_set WHERE logExerciseId = :logExerciseId ORDER BY setNumber ASC")
    suspend fun getSetsForExerciseOnce(logExerciseId: Long): List<WorkoutLogSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(set: WorkoutLogSetEntity): Long

    @Delete
    suspend fun deleteSet(set: WorkoutLogSetEntity)

    // Personal records: max weight per exercise
    @Query("""
        SELECT wls.weightKg
        FROM workout_log_set wls
        JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
        WHERE wle.exerciseId = :exerciseId AND wls.isCompleted = 1
        ORDER BY wls.weightKg DESC
        LIMIT 1
    """)
    suspend fun getMaxWeight(exerciseId: Long): Float?

    data class MaxWeightRow(val exerciseId: Long, val maxWeight: Float)

    // Batch version of [getMaxWeight] — eliminates N+1 when computing PRs for a whole log.
    @Query("""
        SELECT wle.exerciseId AS exerciseId, MAX(wls.weightKg) AS maxWeight
        FROM workout_log_set wls
        JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
        WHERE wle.exerciseId IN (:exerciseIds) AND wls.isCompleted = 1
        GROUP BY wle.exerciseId
    """)
    suspend fun getMaxWeights(exerciseIds: List<Long>): List<MaxWeightRow>

    // Top completed weight of the most recent (by startedAt) finished session that
    // contains this exercise. Used as an in-session memory aid ("dernière séance").
    // Null if the exercise has no completed weighted set in history.
    @Query("""
        SELECT MAX(wls.weightKg)
        FROM workout_log_set wls
        JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
        WHERE wle.exerciseId = :exerciseId
          AND wls.isCompleted = 1
          AND wls.weightKg > 0
          AND wle.logId = (
            SELECT wl.id FROM workout_log wl
            JOIN workout_log_exercise wle2 ON wle2.logId = wl.id
            JOIN workout_log_set wls2 ON wls2.logExerciseId = wle2.id
            WHERE wle2.exerciseId = :exerciseId AND wls2.isCompleted = 1 AND wls2.weightKg > 0
            ORDER BY wl.startedAt DESC
            LIMIT 1
          )
    """)
    suspend fun getLastSessionTopWeight(exerciseId: Long): Float?

    data class LastSessionSetRow(val setNumber: Int, val reps: Int, val weightKg: Float, val durationSecs: Int)

    // All completed sets of the most recent finished session containing this exercise,
    // ordered by set number. Same "most recent session" subquery as getLastSessionTopWeight
    // so the detail line stays consistent with the "Dernière séance" top-weight figure.
    // In-session memory aid: what reps × weight were done last time.
    @Query("""
        SELECT wls.setNumber AS setNumber, wls.reps AS reps, wls.weightKg AS weightKg, wls.durationSecs AS durationSecs
        FROM workout_log_set wls
        JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
        WHERE wle.exerciseId = :exerciseId
          AND wls.isCompleted = 1
          AND wls.weightKg > 0
          AND wle.logId = (
            SELECT wl.id FROM workout_log wl
            JOIN workout_log_exercise wle2 ON wle2.logId = wl.id
            JOIN workout_log_set wls2 ON wls2.logExerciseId = wle2.id
            WHERE wle2.exerciseId = :exerciseId AND wls2.isCompleted = 1 AND wls2.weightKg > 0
            ORDER BY wl.startedAt DESC
            LIMIT 1
          )
        ORDER BY wls.setNumber ASC
    """)
    suspend fun getLastSessionSets(exerciseId: Long): List<LastSessionSetRow>

    // Best weight per rep count (records by reps)
    data class RepRecordRow(val reps: Int, val weightKg: Float)

    @Query("""
        SELECT wls.reps AS reps, MAX(wls.weightKg) AS weightKg
        FROM workout_log_set wls
        JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
        WHERE wle.exerciseId = :exerciseId AND wls.isCompleted = 1 AND wls.weightKg > 0 AND wls.reps > 0
        GROUP BY wls.reps
    """)
    suspend fun getRepRecords(exerciseId: Long): List<RepRecordRow>

    // Exercise progression
    data class ExerciseProgressionRow(val date: String, val maxWeight: Float)

    // The latest :limit sessions, returned oldest first for the chart.
    @Query("""
        SELECT date, maxWeight FROM (
            SELECT wl.date AS date, MAX(wls.weightKg) AS maxWeight, wl.startedAt AS startedAt
            FROM workout_log_set wls
            JOIN workout_log_exercise wle ON wls.logExerciseId = wle.id
            JOIN workout_log wl ON wle.logId = wl.id
            WHERE wle.exerciseId = :exerciseId
              AND wls.isCompleted = 1
              AND wls.weightKg > 0
            GROUP BY wl.id
            ORDER BY wl.date DESC, wl.startedAt DESC
            LIMIT :limit
        )
        ORDER BY date ASC, startedAt ASC
    """)
    suspend fun getExerciseProgression(exerciseId: Long, limit: Int = 20): List<ExerciseProgressionRow>

    // Body weight
    @Insert
    suspend fun insertBodyWeight(entry: BodyWeightEntity)

    @Query("UPDATE body_weight SET weightKg = :weightKg WHERE date = :date")
    suspend fun updateBodyWeightForDate(date: String, weightKg: Float): Int

    @Query("SELECT * FROM body_weight ORDER BY date DESC LIMIT 60")
    fun getBodyWeightHistory(): Flow<List<BodyWeightEntity>>

    @Query("SELECT * FROM body_weight WHERE date = :date LIMIT 1")
    suspend fun getBodyWeightForDate(date: String): BodyWeightEntity?
}
