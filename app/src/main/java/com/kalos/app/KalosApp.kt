package com.kalos.app

import android.app.Application
import com.kalos.app.core.data.seed.DatabaseSeeder
import com.kalos.app.core.notification.IntelligentReminderScheduler
import com.kalos.app.core.notification.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class KalosApp : Application() {

    @Inject lateinit var seeder: DatabaseSeeder
    @Inject lateinit var smartReminderScheduler: IntelligentReminderScheduler
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        scope.launch { seeder.seedIfEmpty() }
        // Safety net: restart a reminder chain that was broken. Android may have woken the app
        // precisely to run one of them, so a live chain is left alone.
        scope.launch {
            smartReminderScheduler.ensureScheduled()
            reminderScheduler.ensureScheduled()
        }
    }
}
