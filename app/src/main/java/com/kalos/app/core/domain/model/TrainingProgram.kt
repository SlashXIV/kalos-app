package com.kalos.app.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class TrainingProgram(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val durationWeeks: Int = 4,
    val daysPerWeek: Int = 3,
    val isActive: Boolean = false,
    val isCustom: Boolean = false,
    val workouts: List<ProgramWorkout> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
) {
    /** The session planned on [dayOfWeek] (1 = Monday … 7 = Sunday); programs repeat weekly. */
    fun workoutOn(dayOfWeek: Int): ProgramWorkout? = workouts.firstOrNull { it.dayOfWeek == dayOfWeek }
}

@Serializable
data class ProgramWorkout(
    val id: Long = 0,
    val programId: Long,
    val template: WorkoutTemplate?,
    val dayOfWeek: Int,   // 1=Mon .. 7=Sun
    val weekNumber: Int = 1,
)
