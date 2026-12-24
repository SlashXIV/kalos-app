package com.kalos.app.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IntelligentReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val prefs by lazy { context.getSharedPreferences("kalos_smart_reminders", Context.MODE_PRIVATE) }

    fun isEnabled(): Boolean = prefs.getBoolean("enabled", false)
    fun isNutritionEnabled(): Boolean = prefs.getBoolean("nutrition", true)
    fun isWorkoutEnabled(): Boolean = prefs.getBoolean("workout", true)
    fun isHydrationEnabled(): Boolean = prefs.getBoolean("hydration", false)
    fun getInactivityDays(): Int = prefs.getInt("inactivity_days", 3)
    fun getHour(): Int = prefs.getInt("hour", 20)

    fun setEnabled(v: Boolean) {
        prefs.edit().putBoolean("enabled", v).apply()
        if (v) schedule() else cancel()
    }

    fun setNutritionEnabled(v: Boolean) { prefs.edit().putBoolean("nutrition", v).apply() }
    fun setWorkoutEnabled(v: Boolean) { prefs.edit().putBoolean("workout", v).apply() }
    fun setHydrationEnabled(v: Boolean) { prefs.edit().putBoolean("hydration", v).apply() }
    fun setInactivityDays(days: Int) { prefs.edit().putInt("inactivity_days", days).apply() }

    fun setHour(hour: Int) {
        prefs.edit().putInt("hour", hour).apply()
        if (isEnabled()) schedule()
    }

    fun schedule() = enqueue(ExistingWorkPolicy.REPLACE)

    /** At app start: restarts a broken chain, never touches a live one (see [enqueueDaily]). */
    fun ensureScheduled() { if (isEnabled()) enqueue(ExistingWorkPolicy.KEEP) }

    /** From the running worker, for the next day. */
    fun chainNext() = enqueue(ExistingWorkPolicy.APPEND_OR_REPLACE)

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun enqueue(policy: ExistingWorkPolicy) {
        NotificationHelper.createSmartChannel(context)
        enqueueDaily<IntelligentReminderWorker>(context, WORK_NAME, getHour(), policy)
    }

    internal companion object {
        const val WORK_NAME = "kalos_smart_reminder"
    }
}
