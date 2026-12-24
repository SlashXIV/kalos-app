package com.kalos.app.feature.workout.history

import com.kalos.app.bench
import com.kalos.app.core.domain.model.Exercise
import com.kalos.app.core.domain.model.LogExercise
import com.kalos.app.core.domain.model.WorkoutLog
import com.kalos.app.core.domain.model.WorkoutSet
import com.kalos.app.farmer
import com.kalos.app.plank
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutClipboardTest {
    @Test
    fun timedExercisesShowTheirDurationNotRepetitions() {
        fun done(exercise: Exercise, reps: Int, kg: Float, secs: Int) = LogExercise(
            logId = 1, exercise = exercise, orderIndex = 0,
            sets = listOf(WorkoutSet(logExerciseId = 1, setNumber = 1, reps = reps, weightKg = kg, durationSecs = secs, isCompleted = true)),
        )
        // Les répétitions fantômes des versions passées sont encore en base : elles ne sortent plus.
        val log = WorkoutLog(date = "2026-12-20", startedAt = 0, templateName = "Full body",
            exercises = listOf(done(bench, 8, 61.25f, 0), done(farmer, 8, 40f, 130), done(plank, 10, 0f, 60)))

        val lines = buildWorkoutClipboard(listOf(log)).lines().takeLast(3).map { it.trim().replace(Regex(" {2,}"), " | ") }
        assertEquals(
            listOf("Développé couché | 1 × 8 @ 61,25 kg", "Farmer's walk | 1 × 2:10 @ 40 kg", "Planche | 1 × 1:00"),
            lines,
        )
    }
}
