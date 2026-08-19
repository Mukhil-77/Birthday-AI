package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.repository.AccentColorChoice
import com.example.data.repository.AppSettings
import com.example.data.repository.AppThemeMode
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    val settings: StateFlow<AppSettings> = repository.settings

    fun setThemeMode(mode: AppThemeMode) {
        repository.setThemeMode(mode)
    }

    fun setAccentColor(accent: AccentColorChoice) {
        repository.setAccentColor(accent)
    }

    fun setDefaultReminderDays(days: Int) {
        repository.setDefaultReminderDays(days)
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        repository.setDefaultReminderTime(hour, minute)
    }

    fun setDefaultReminderEnabled(enabled: Boolean) {
        repository.setDefaultReminderEnabled(enabled)
    }

    fun setTutorialCompleted(completed: Boolean) {
        repository.setTutorialCompleted(completed)
    }
}
