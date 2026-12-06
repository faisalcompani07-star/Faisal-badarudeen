package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object AlarmScheduler {

    fun scheduleTaskAlarm(
        context: Context,
        taskId: String,
        dateStr: String,
        timeStr: String,
        taskText: String
    ) {
        if (timeStr.isBlank() || !timeStr.contains(":")) return
        val dateParts = dateStr.split("-")
        val timeParts = timeStr.split(":")
        if (dateParts.size != 3 || timeParts.size != 2) return

        val year = dateParts[0].toIntOrNull() ?: return
        val month = (dateParts[1].toIntOrNull() ?: return) - 1
        val day = dateParts[2].toIntOrNull() ?: return
        val hour = timeParts[0].toIntOrNull() ?: return
        val minute = timeParts[1].toIntOrNull() ?: return

        val cal = Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, taskText, timeStr)
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Fallback gracefully if alarm scheduling restricted
        }
    }

    fun cancelTaskAlarm(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, "", "")
        alarmManager.cancel(pendingIntent)
    }

    private fun buildPendingIntent(
        context: Context,
        taskId: String,
        taskText: String,
        timeStr: String
    ): PendingIntent {
        val reqCode = taskId.hashCode()
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra(TaskAlarmReceiver.EXTRA_TITLE, "⏰ Task Reminder ($timeStr)")
            putExtra(TaskAlarmReceiver.EXTRA_MESSAGE, taskText.ifBlank { "Scheduled task due now" })
            putExtra(TaskAlarmReceiver.EXTRA_NOTIFICATION_ID, reqCode)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
