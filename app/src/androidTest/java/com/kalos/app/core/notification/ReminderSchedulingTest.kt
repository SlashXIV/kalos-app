package com.kalos.app.core.notification

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.kalos.app.core.data.ActiveWorkoutStore
import com.kalos.app.core.data.ExerciseDraft
import com.kalos.app.core.data.WorkoutDraft
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/** La vraie file de WorkManager et les vraies notifications, sans attendre l'heure. */
@RunWith(AndroidJUnit4::class)
class ReminderSchedulingTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val work = WorkManager.getInstance(context)
    private val programs = ReminderScheduler(context)
    private val smart = IntelligentReminderScheduler(context)
    private val store = ActiveWorkoutStore(context)
    private val prefs: List<SharedPreferences> = listOf("kalos_prefs", "kalos_smart_reminders", "kalos_active_workout")
        .map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }

    @Before
    @After
    fun clean() {
        prefs.forEach { it.edit().clear().commit() }
        listOf(ReminderScheduler.WORK_NAME, ReminderScheduler.LEGACY_WORK_NAME, IntelligentReminderScheduler.WORK_NAME)
            .forEach { work.cancelUniqueWork(it).result.get() }
        NotificationHelper.cancelRestEnd(context)
    }

    private fun pending(name: String): List<WorkInfo> =
        work.getWorkInfosForUniqueWork(name).get().filter { it.state == WorkInfo.State.ENQUEUED }

    private fun WorkInfo.hour(): LocalTime =
        Instant.ofEpochMilli(nextScheduleTimeMillis).atZone(ZoneId.systemDefault()).toLocalTime().plusSeconds(30).truncatedTo(ChronoUnit.MINUTES)

    @Test
    fun startingTheAppKeepsTheReminderThatMayHaveWokenIt() {
        smart.setEnabled(true)
        programs.setProgramEnabled(1, true)
        val before = listOf(IntelligentReminderScheduler.WORK_NAME, ReminderScheduler.WORK_NAME).map { pending(it).single().id }

        smart.ensureScheduled()
        programs.ensureScheduled()

        assertEquals(before, listOf(IntelligentReminderScheduler.WORK_NAME, ReminderScheduler.WORK_NAME).map { pending(it).single().id })
    }

    @Test
    fun theProgramReminderFollowsEveryChangeOfHour() {
        programs.setProgramEnabled(1, true)
        assertEquals(LocalTime.of(8, 0), pending(ReminderScheduler.WORK_NAME).single().hour())

        listOf(18, 6, 21).forEach { hour ->
            programs.setNotifHour(hour)
            assertEquals(LocalTime.of(hour, 0), pending(ReminderScheduler.WORK_NAME).single().hour())
        }
    }

    @Test
    fun theOldPeriodicReminderIsReplacedAtTheFirstStart() {
        work.enqueueUniquePeriodicWork(ReminderScheduler.LEGACY_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<WorkoutReminderWorker>(1, TimeUnit.DAYS).setInitialDelay(3, TimeUnit.HOURS).build()).result.get()
        programs.prefs.edit().putBoolean("reminder_1_enabled", true).commit()

        programs.ensureScheduled()

        assertEquals(1, pending(ReminderScheduler.WORK_NAME).size)
        assertEquals(0, pending(ReminderScheduler.LEGACY_WORK_NAME).size)
    }

    @Test
    fun nothingRunsWithoutAReminder() {
        programs.setNotifHour(9)
        assertEquals("aucun programme n'a de rappel", 0, pending(ReminderScheduler.WORK_NAME).size)
        programs.setProgramEnabled(1, true)
        programs.setProgramEnabled(1, false)
        smart.ensureScheduled()

        assertEquals(0, pending(ReminderScheduler.WORK_NAME).size + pending(IntelligentReminderScheduler.WORK_NAME).size)
    }

    // ── Fin du repos ─────────────────────────────────────────────────────────

    private fun draft(restStartedAt: Long?) = WorkoutDraft(
        templateId = 1, templateName = "Full body", startedAt = 1, restStartedAt = restStartedAt, restDurationSecs = 90,
        exercises = listOf(ExerciseDraft(1, "Développé couché", "Pectoraux", 1, 0, 3, 8, 60f, 90, "", sets = emptyList())),
    )

    private fun restNotifications() = context.getSystemService(NotificationManager::class.java).activeNotifications
        .filter { it.id == NotificationHelper.NOTIF_REST_END }
        .map { it.notification.extras.getString("android.title") to it.notification.extras.getString("android.text") }

    private fun waitForRestNotification(): Boolean {
        // Android repousse à 5 s toute alarme plus proche.
        repeat(100) { if (restNotifications().isNotEmpty()) return true; Thread.sleep(100) }
        return false
    }

    private fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @Test
    fun theRestAlarmRingsAndGoesAwayOnReturn() {
        allowNotifications()
        store.save(draft(restStartedAt = System.currentTimeMillis()))
        val alarm = RestAlarm(context)

        alarm.schedule(System.currentTimeMillis() + 1_000)
        assertTrue("notification attendue", waitForRestNotification())
        assertEquals(listOf("Repos terminé" to "Développé couché"), restNotifications())

        alarm.cancel()
        Thread.sleep(300)
        assertEquals(emptyList<Any>(), restNotifications())
    }

    @Test
    fun anAbandonedWorkoutStaysSilent() {
        allowNotifications()
        val receiver = RestEndReceiver()
        store.save(draft(restStartedAt = null))
        receiver.onReceive(context, Intent())
        store.clear()
        receiver.onReceive(context, Intent())
        Thread.sleep(500)

        assertEquals(emptyList<Any>(), restNotifications())
    }
}
