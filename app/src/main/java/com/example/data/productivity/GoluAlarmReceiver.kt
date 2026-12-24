package com.example.data.productivity

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R

object GoluNotificationHelper {
    const val CHANNEL_ID = "golu_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_ID = "extra_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "NOVA AI Reminders & Timers",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Local on-device reminders, bills, and focus timers"
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showNotification(context: Context, id: Int, title: String, message: String) {
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(id, notification) }
    }

    fun scheduleReminder(
        context: Context,
        requestId: Int,
        triggerAtMillis: Long,
        title: String,
        message: String
    ): Result<String> = runCatching {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: error("AlarmManager unavailable")
        val intent = Intent(context, GoluAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ID, requestId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            "Scheduled (inexact alarm — exact permission not granted)"
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            "Reminder scheduled"
        }
    }
}

class GoluAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(GoluNotificationHelper.EXTRA_ID, (System.currentTimeMillis() and 0xFFFF).toInt())
        val title = intent.getStringExtra(GoluNotificationHelper.EXTRA_TITLE) ?: "NOVA AI Reminder"
        val message = intent.getStringExtra(GoluNotificationHelper.EXTRA_MESSAGE) ?: "Scheduled reminder triggered."
        GoluNotificationHelper.showNotification(context, id, title, message)
    }
}
