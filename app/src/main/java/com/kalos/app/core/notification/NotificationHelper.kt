package com.kalos.app.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.kalos.app.MainActivity
import com.kalos.app.R
import com.kalos.app.core.data.ThemePreferenceStore

object NotificationHelper {

    const val CHANNEL_ID = "kalos_workout_reminders"

    const val SMART_CHANNEL_ID = "kalos_smart_reminders"

    private const val REST_CHANNEL_ID = "kalos_rest_end"
    internal const val NOTIF_REST_END = 3001

    /** Intent extra read by MainActivity to deep-link a notification tap to a screen. */
    const val EXTRA_DESTINATION = "kalos_destination"
    const val DEST_NUTRITION = "nutrition"
    const val DEST_WORKOUT = "workout"
    const val DEST_WATER = "water"

    /** PendingIntent that opens the app on [destination] (or home when null). */
    private fun contentIntent(context: Context, notifId: Int, destination: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (destination != null) putExtra(EXTRA_DESTINATION, destination)
        }
        return PendingIntent.getActivity(
            context,
            notifId, // unique per notification type so extras don't collide
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.me_notif_training),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.me_notif_channel_workout_desc)
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    fun createSmartChannel(context: Context) {
        val channel = NotificationChannel(
            SMART_CHANNEL_ID,
            context.getString(R.string.me_notif_smart),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.me_notif_channel_smart_desc)
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    fun postWorkoutReminder(context: Context, title: String, text: String, notifId: Int) =
        post(context, notifId, DEST_WORKOUT, CHANNEL_ID, title, text)

    fun postSmartReminder(context: Context, title: String, text: String, notifId: Int, destination: String? = null) =
        post(context, notifId, destination, SMART_CHANNEL_ID, title, text)

    /** Fin du repos, écran de séance quitté. Vibre, sauf si le réglage « Vibrations » de Kalos est coupé. */
    fun postRestEnd(context: Context, exercise: String) {
        val channel = NotificationChannel(REST_CHANNEL_ID, context.getString(R.string.notif_rest_channel), NotificationManager.IMPORTANCE_HIGH).apply {
            description = context.getString(R.string.notif_rest_channel_desc)
            vibrationPattern = longArrayOf(0, 300, 200, 300)
            setSound(null, null)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val vibrations = ThemePreferenceStore.read(context.getSharedPreferences(ThemePreferenceStore.PREFS, Context.MODE_PRIVATE)).vibrations
        // Sans destination : l'app revient telle quelle, sur la séance.
        post(context, NOTIF_REST_END, destination = null, REST_CHANNEL_ID, context.getString(R.string.moment_rest_done), exercise) {
            setSilent(!vibrations)
        }
    }

    fun cancelRestEnd(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(NOTIF_REST_END)

    private fun post(
        context: Context,
        notifId: Int,
        destination: String?,
        channelId: String,
        title: String,
        text: String,
        options: NotificationCompat.Builder.() -> Unit = {},
    ) {
        if (!hasPermission(context)) return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context, notifId, destination))
            .apply(options)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(notifId, notification)
    }

    private fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w("NotificationHelper", "POST_NOTIFICATIONS refusée — notification non affichée")
            }
            return granted
        }
        return true
    }
}
