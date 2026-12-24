package com.kalos.app.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kalos.app.core.domain.repository.ProgramRepository
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import com.kalos.app.R

class WorkoutReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun programRepository(): ProgramRepository
    }

    override suspend fun doWork(): Result {
        // Le lendemain d'abord : un échec plus bas ne rompt pas la chaîne.
        val settings = ReminderScheduler(applicationContext)
        settings.chainNext()

        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java,
        )
        val program = entryPoint.programRepository().getActive().first() ?: return Result.success()
        if (program.workouts.isEmpty()) return Result.success()

        if (!settings.isProgramEnabled(program.id)) return Result.success()

        val today = LocalDate.now()
        val todayDow = today.dayOfWeek.value
        val tomorrowDow = today.plusDays(1).dayOfWeek.value

        if (settings.isProgramDayOf(program.id)) {
            program.workoutOn(todayDow)?.let { pw ->
                val name = pw.template?.name ?: applicationContext.getString(R.string.notif_program_unnamed)
                NotificationHelper.postWorkoutReminder(
                    applicationContext,
                    applicationContext.getString(R.string.notif_program_today),
                    applicationContext.getString(R.string.notif_program_body, name, program.name),
                    notifId = NOTIF_ID_TODAY,
                )
            }
        }

        if (settings.isProgramDayBefore(program.id)) {
            program.workoutOn(tomorrowDow)?.let { pw ->
                val name = pw.template?.name ?: applicationContext.getString(R.string.notif_program_unnamed)
                NotificationHelper.postWorkoutReminder(
                    applicationContext,
                    applicationContext.getString(R.string.notif_program_tomorrow),
                    applicationContext.getString(R.string.notif_program_body, name, program.name),
                    notifId = NOTIF_ID_TOMORROW,
                )
            }
        }

        return Result.success()
    }

    companion object {
        private const val NOTIF_ID_TODAY = 1001
        private const val NOTIF_ID_TOMORROW = 1002
    }
}
