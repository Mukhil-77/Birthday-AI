package com.example.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.Birthday

class BirthdayNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "birthday_reminders_channel"
        const val CHANNEL_NAME = "Birthday AI Reminders"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for upcoming and today's birthdays"
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showBirthdayNotification(birthday: Birthday, daysUntil: Long) {
        val title = if (daysUntil == 0L) {
            "🎉 Today is ${birthday.name}'s Birthday!"
        } else {
            "🎂 ${birthday.name}'s Birthday is in $daysUntil days!"
        }

        val turning = birthday.turningAge()
        val text = when {
            daysUntil == 0L && turning != null -> "${birthday.name} turns $turning today! Don't forget to send wishes."
            daysUntil == 0L -> "Wish ${birthday.name} a happy birthday today!"
            turning != null -> "${birthday.name} will be turning $turning on ${birthday.formattedDate()}."
            else -> "${birthday.name}'s birthday is coming up on ${birthday.formattedDate()}."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            birthday.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(birthday.id.toInt(), notification)
    }
}
