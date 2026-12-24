package com.kalos.app.core.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.dao.WaterIntakeDao
import com.kalos.app.core.database.entity.WaterIntakeEntity
import com.kalos.app.core.domain.repository.WaterRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import com.kalos.app.core.domain.model.NutritionGoal

class WaterRepositoryImpl @Inject constructor(
    private val database: KalosDatabase,
    private val dao: WaterIntakeDao,
    @ApplicationContext context: Context,
) : WaterRepository {

    private val prefs = context.getSharedPreferences("water_prefs", Context.MODE_PRIVATE)
    private val goalMl = MutableStateFlow(prefs.getInt("goal_ml", NutritionGoal.DEFAULT_WATER_ML))

    override fun observeWaterForDate(date: String): Flow<Int> =
        dao.observeForDate(date).map { it ?: 0 }

    override fun observeGoalMl(): StateFlow<Int> = goalMl

    override suspend fun addWater(amountMl: Int, date: String) {
        if (amountMl == 0) return
        database.withTransaction {
            if (amountMl > 0) dao.insertIfAbsent(WaterIntakeEntity(date = date, totalMl = 0))
            dao.adjust(date, amountMl)
        }
    }

    override fun setGoalMl(goalMl: Int) {
        prefs.edit().putInt("goal_ml", goalMl).apply()
        this.goalMl.value = goalMl
    }
}
