package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SkyPulseApp
import com.example.domain.model.AlarmItem
import java.util.Calendar
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(EXTRA_ALARM_ID) ?: "alarm"
        val label = intent.getStringExtra(EXTRA_ALARM_LABEL) ?: "SkyPulse Alarm"
        val timeText = intent.getStringExtra(EXTRA_ALARM_TIME) ?: ""
        val sound = intent.getBooleanExtra(EXTRA_ALARM_SOUND, true)

        val app = context.applicationContext as? SkyPulseApp ?: return
        app.container.notificationHelper.dispatchAlarmOrTimerNotification(
            id = alarmId.hashCode(),
            title = "⏰ $label",
            body = if (timeText.isNotBlank()) "Scheduled alarm ($timeText)" else "Scheduled alarm ringing",
            playSound = sound
        )
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_ALARM_LABEL = "alarm_label"
        const val EXTRA_ALARM_TIME = "alarm_time"
        const val EXTRA_ALARM_SOUND = "alarm_sound"
    }
}

object AlarmScheduler {

    fun nextTriggerMillis(hour: Int, minute: Int, nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMs) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleAlarm(context: Context, alarm: AlarmItem) {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return
        }
        val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, alarm.label.ifBlank { "SkyPulse Alarm" })
            putExtra(AlarmReceiver.EXTRA_ALARM_TIME, String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute))
            putExtra(AlarmReceiver.EXTRA_ALARM_SOUND, alarm.soundEnabled)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = nextTriggerMillis(alarm.hour, alarm.minute)
        runCatching {
            mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun cancelAlarm(context: Context, alarmId: String) {
        val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            mgr.cancel(pi)
        }
    }
}
