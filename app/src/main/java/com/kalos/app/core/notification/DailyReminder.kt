package com.kalos.app.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Attente jusqu'au prochain passage de [hour] heures. En millisecondes : arrondie à la minute, elle
 * faisait partir le rappel un peu trop tôt, puis une seconde fois à l'heure juste.
 */
internal fun millisUntilHour(hour: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
    val today = now.toLocalDate().atTime(hour, 0).atZone(now.zone)
    val next = if (now.isBefore(today)) today else now.toLocalDate().plusDays(1).atTime(hour, 0).atZone(now.zone)
    return Duration.between(now, next).toMillis()
}

/**
 * Programme une exécution unique au prochain passage de l'heure ; le worker enchaîne lui-même le
 * lendemain. Une tâche périodique, elle, dérive et ignore les changements d'heure.
 *
 * [policy] : REPLACE quand un réglage change, KEEP au lancement de l'app (c'est peut-être ce rappel
 * qui l'a réveillée : le remplacer l'annulerait), APPEND_OR_REPLACE depuis le worker en cours.
 */
internal inline fun <reified W : ListenableWorker> enqueueDaily(context: Context, name: String, hour: Int, policy: ExistingWorkPolicy) {
    val request = OneTimeWorkRequestBuilder<W>()
        .setInitialDelay(millisUntilHour(hour), TimeUnit.MILLISECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(name, policy, request)
}
