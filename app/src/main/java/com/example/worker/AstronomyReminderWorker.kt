package com.example.worker

import android.content.Context
import androidx.work.*
import com.example.SkyPulseApp
import com.example.data.local.AstronomyReminderEntity
import com.example.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class AstronomyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SkyPulseApp ?: return Result.failure()
        val container = app.container
        return try {
            val prefs = container.preferencesManager.preferencesFlow.first()
            if (!prefs.notificationSettings.enabled || !prefs.notificationSettings.astronomyRemindersEnabled) {
                return Result.success()
            }
            val enabledReminders = container.weatherRepository.getEnabledAstronomyRemindersOnce()
            checkAndDispatchReminders(enabledReminders, container.notificationHelper)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "skypulse_astronomy_reminders"

        suspend fun checkAndDispatchReminders(
            reminders: List<AstronomyReminderEntity>,
            notificationHelper: NotificationHelper,
            nowEpochMs: Long = System.currentTimeMillis()
        ) {
            val oneHourMs = 60L * 60L * 1000L
            val twentyFourHoursMs = 24L * oneHourMs
            reminders.filter { it.enabled && it.eventEpochMs > nowEpochMs - oneHourMs }.forEach { rem ->
                val diff = rem.eventEpochMs - nowEpochMs
                when {
                    diff in 0L..oneHourMs -> {
                        notificationHelper.dispatchAstronomyReminderNotification(
                            eventId = rem.eventId,
                            title = "Sky Event Starting Soon: ${rem.eventTitle}",
                            body = "Peak viewing window begins in under 1 hour. Look up toward a dark horizon!",
                            dedupeKey = "astro_1h_${rem.eventId}"
                        )
                    }
                    diff in (oneHourMs + 1)..twentyFourHoursMs -> {
                        val hoursLeft = (diff / oneHourMs).coerceAtLeast(1)
                        notificationHelper.dispatchAstronomyReminderNotification(
                            eventId = rem.eventId,
                            title = "Astronomy Reminder (${hoursLeft}h): ${rem.eventTitle}",
                            body = "Special celestial event within 24 hours. Check SkyPulse Astronomy for visibility & moon glare.",
                            dedupeKey = "astro_24h_${rem.eventId}"
                        )
                    }
                }
            }
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AstronomyReminderWorker>(12, TimeUnit.HOURS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
