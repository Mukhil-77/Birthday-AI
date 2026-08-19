package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Entity(tableName = "birthdays")
data class Birthday(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val birthMonth: Int, // 1 to 12
    val birthDay: Int,   // 1 to 31
    val birthYear: Int? = null, // e.g. 1995, or null if unknown
    val relationship: String = "", // e.g. "Friend", "Family", "Colleague", "Partner"
    val notes: String = "",
    val isReminderEnabled: Boolean = true,
    val reminderDaysBefore: Int = 7, // 7 days default
    val reminderTimeHour: Int = 9,   // 9 AM default
    val reminderTimeMinute: Int = 0,
    val isDeleted: Boolean = false,  // Recycle bin status
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Formatted birthday string, e.g. "May 12, 1995" or "May 12"
     */
    fun formattedDate(): String {
        val monthName = try {
            Month.of(birthMonth.coerceIn(1, 12)).getDisplayName(TextStyle.SHORT, Locale.getDefault())
        } catch (e: Exception) {
            "Month $birthMonth"
        }
        return if (birthYear != null && birthYear > 0) {
            "$monthName $birthDay, $birthYear"
        } else {
            "$monthName $birthDay"
        }
    }

    /**
     * Calculate days until next birthday from today.
     */
    fun daysUntilBirthday(today: LocalDate = LocalDate.now()): Long {
        val currentYear = today.year
        val validMonth = birthMonth.coerceIn(1, 12)
        val maxDayForMonth = when (validMonth) {
            2 -> if (java.time.Year.isLeap(currentYear.toLong())) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        val validDay = birthDay.coerceIn(1, maxDayForMonth)

        var nextBirthday = try {
            LocalDate.of(currentYear, validMonth, validDay)
        } catch (e: Exception) {
            LocalDate.of(currentYear, validMonth, 1)
        }

        if (nextBirthday.isBefore(today)) {
            val nextYear = currentYear + 1
            val maxDayNextYear = when (validMonth) {
                2 -> if (java.time.Year.isLeap(nextYear.toLong())) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }
            nextBirthday = LocalDate.of(nextYear, validMonth, birthDay.coerceIn(1, maxDayNextYear))
        }

        return ChronoUnit.DAYS.between(today, nextBirthday)
    }

    /**
     * Calculates the age the person is turning on their next birthday (if birthYear is known).
     */
    fun turningAge(today: LocalDate = LocalDate.now()): Int? {
        if (birthYear == null || birthYear <= 0) return null
        val days = daysUntilBirthday(today)
        val nextBirthdayYear = if (days == 0L) {
            today.year
        } else {
            val validMonth = birthMonth.coerceIn(1, 12)
            val thisYearBday = LocalDate.of(today.year, validMonth, birthDay.coerceIn(1, 28))
            if (thisYearBday.isBefore(today)) today.year + 1 else today.year
        }
        return (nextBirthdayYear - birthYear).coerceAtLeast(0)
    }

    /**
     * True if the birthday is today.
     */
    fun isToday(today: LocalDate = LocalDate.now()): Boolean {
        return birthMonth == today.monthValue && birthDay == today.dayOfMonth
    }
}
