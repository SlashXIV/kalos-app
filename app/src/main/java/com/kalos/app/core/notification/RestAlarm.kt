package com.kalos.app.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kalos.app.core.data.ActiveWorkoutStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Annonce la fin du repos quand l'écran de séance n'est plus visible (téléphone en poche, autre
 * app) : le décompte de l'écran y est figé, une alarme exacte non.
 */
@Singleton
open class RestAlarm @Inject constructor(@ApplicationContext private val context: Context) {

    private val alarms by lazy { context.getSystemService(AlarmManager::class.java) }

    open fun schedule(endAtMillis: Long) {
        // Refusable sur Android 12 seulement : une alarme approchée vaut mieux qu'aucune.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pending())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pending())
        }
    }

    /** De retour sur la séance : ni alarme à venir, ni notification à balayer. */
    open fun cancel() {
        alarms.cancel(pending())
        NotificationHelper.cancelRestEnd(context)
    }

    private fun pending() = PendingIntent.getBroadcast(
        context, 0, Intent(context, RestEndReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class RestEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Séance terminée ou abandonnée entre-temps : plus de repos dans le brouillon, rien à dire.
        val draft = ActiveWorkoutStore(context).load()?.takeIf { it.restStartedAt != null } ?: return
        NotificationHelper.postRestEnd(context, draft.exercises.getOrNull(draft.currentExIndex)?.exerciseName ?: draft.templateName)
    }
}
