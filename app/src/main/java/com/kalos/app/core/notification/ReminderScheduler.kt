package com.kalos.app.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Rappels des séances de programme : réglages par programme, une seule heure d'envoi. */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val prefs by lazy { context.getSharedPreferences("kalos_prefs", Context.MODE_PRIVATE) }

    fun isProgramEnabled(id: Long) = prefs.getBoolean("reminder_${id}_enabled", false)
    fun isProgramDayOf(id: Long) = prefs.getBoolean("reminder_${id}_day_of", true)
    fun isProgramDayBefore(id: Long) = prefs.getBoolean("reminder_${id}_day_before", false)
    fun getNotifHour(): Int = prefs.getInt("notif_hour", 8)
    fun setNotifHour(hour: Int) { prefs.edit().putInt("notif_hour", hour).apply(); schedule() }

    fun setProgramEnabled(id: Long, v: Boolean) {
        prefs.edit().putBoolean("reminder_${id}_enabled", v).apply()
        schedule()
    }

    fun setProgramDayOf(id: Long, v: Boolean) = prefs.edit().putBoolean("reminder_${id}_day_of", v).apply()

    fun setProgramDayBefore(id: Long, v: Boolean) = prefs.edit().putBoolean("reminder_${id}_day_before", v).apply()

    /** Reprogramme à l'heure choisie, ou arrête tout si aucun programme n'a de rappel. */
    fun schedule() = enqueue(ExistingWorkPolicy.REPLACE)

    /** Au lancement de l'app : relance la chaîne si elle s'est rompue, sans toucher à celle qui tourne. */
    fun ensureScheduled() {
        // Avant la 4.4.4, une tâche périodique tenait ce rôle, à une heure qui dérivait.
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
        enqueue(ExistingWorkPolicy.KEEP)
    }

    /** Depuis le worker en cours, pour le lendemain. */
    fun chainNext() = enqueue(ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueue(policy: ExistingWorkPolicy) {
        val anyReminder = prefs.all.any { (key, value) -> key.startsWith("reminder_") && key.endsWith("_enabled") && value == true }
        if (!anyReminder) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            return
        }
        NotificationHelper.createChannel(context)
        enqueueDaily<WorkoutReminderWorker>(context, WORK_NAME, getNotifHour(), policy)
    }

    internal companion object {
        const val WORK_NAME = "kalos_program_reminder"
        const val LEGACY_WORK_NAME = "kalos_workout_reminder"
    }
}
