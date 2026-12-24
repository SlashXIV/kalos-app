package com.kalos.app.core.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface WaterRepository {
    fun observeWaterForDate(date: String): Flow<Int>
    fun observeGoalMl(): StateFlow<Int>
    suspend fun addWater(amountMl: Int, date: String)
    fun setGoalMl(goalMl: Int)
}
