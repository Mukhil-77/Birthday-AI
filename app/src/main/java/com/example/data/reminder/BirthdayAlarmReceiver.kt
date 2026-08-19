package com.example.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class BirthdayAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val birthdayId = intent.getLongExtra("birthday_id", -1L)
        val notificationManager = BirthdayNotificationManager(context)

        CoroutineScope(Dispatchers.IO).launch {
            val database = AppDatabase.getDatabase(context)
            if (birthdayId > 0) {
                val birthday = database.birthdayDao().getBirthdayById(birthdayId)
                if (birthday != null && !birthday.isDeleted && birthday.isReminderEnabled) {
                    val daysUntil = birthday.daysUntilBirthday(LocalDate.now())
                    if (daysUntil <= birthday.reminderDaysBefore) {
                        notificationManager.showBirthdayNotification(birthday, daysUntil)
                    }
                }
            }
        }
    }
}
