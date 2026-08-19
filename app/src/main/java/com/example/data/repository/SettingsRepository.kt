package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AccentColorChoice(val displayName: String, val hexPrimary: Long, val hexSecondary: Long) {
    VIOLET("Quantum Violet", 0xFF6750A4, 0xFF7D5260),
    INDIGO("Electric Indigo", 0xFF4F46E5, 0xFF4338CA),
    CYAN("Sapphire Cyan", 0xFF0284C7, 0xFF0369A1),
    EMERALD("Emerald Glow", 0xFF059669, 0xFF047857),
    CORAL("Sunset Coral", 0xFFEA580C, 0xFFC2410C),
    ROSE("Vibrant Rose", 0xFFE11D48, 0xFFBE123C)
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentColor: AccentColorChoice = AccentColorChoice.VIOLET,
    val defaultReminderDaysBefore: Int = 7,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val isDefaultReminderEnabled: Boolean = true,
    val hasCompletedTutorial: Boolean = false
)

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("birthday_ai_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val themeStr = prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        val theme = try { AppThemeMode.valueOf(themeStr) } catch (e: Exception) { AppThemeMode.SYSTEM }

        val accentStr = prefs.getString("accent_color", AccentColorChoice.VIOLET.name) ?: AccentColorChoice.VIOLET.name
        val accent = try { AccentColorChoice.valueOf(accentStr) } catch (e: Exception) { AccentColorChoice.VIOLET }

        val days = prefs.getInt("default_reminder_days", 7)
        val hour = prefs.getInt("default_reminder_hour", 9)
        val minute = prefs.getInt("default_reminder_minute", 0)
        val enabled = prefs.getBoolean("default_reminder_enabled", true)
        val tutorial = prefs.getBoolean("has_completed_tutorial", false)

        return AppSettings(
            themeMode = theme,
            accentColor = accent,
            defaultReminderDaysBefore = days,
            defaultReminderHour = hour,
            defaultReminderMinute = minute,
            isDefaultReminderEnabled = enabled,
            hasCompletedTutorial = tutorial
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setAccentColor(accent: AccentColorChoice) {
        prefs.edit().putString("accent_color", accent.name).apply()
        _settings.value = _settings.value.copy(accentColor = accent)
    }

    fun setDefaultReminderDays(days: Int) {
        prefs.edit().putInt("default_reminder_days", days).apply()
        _settings.value = _settings.value.copy(defaultReminderDaysBefore = days)
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        prefs.edit().putInt("default_reminder_hour", hour).putInt("default_reminder_minute", minute).apply()
        _settings.value = _settings.value.copy(defaultReminderHour = hour, defaultReminderMinute = minute)
    }

    fun setDefaultReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("default_reminder_enabled", enabled).apply()
        _settings.value = _settings.value.copy(isDefaultReminderEnabled = enabled)
    }

    fun setTutorialCompleted(completed: Boolean) {
        prefs.edit().putBoolean("has_completed_tutorial", completed).apply()
        _settings.value = _settings.value.copy(hasCompletedTutorial = completed)
    }
}
