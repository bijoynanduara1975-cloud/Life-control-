package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lifeControlDataStore: DataStore<Preferences> by preferencesDataStore(name = "lifecontrol_prefs")

data class AppPreferences(
    val isDarkMode: Boolean = true,
    val morningReminderEnabled: Boolean = true,
    val morningHour: Int = 6,
    val morningMinute: Int = 30,
    val studyReminderEnabled: Boolean = true,
    val studyHour: Int = 15,
    val studyMinute: Int = 30,
    val streakReminderEnabled: Boolean = true,
    val streakHour: Int = 20,
    val streakMinute: Int = 0,
    val nightReminderEnabled: Boolean = true,
    val nightHour: Int = 21,
    val nightMinute: Int = 45,
    val pomodoroAlertsEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val MORNING_REMINDER = booleanPreferencesKey("morning_reminder")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val STUDY_REMINDER = booleanPreferencesKey("study_reminder")
        val STUDY_HOUR = intPreferencesKey("study_hour")
        val STUDY_MINUTE = intPreferencesKey("study_minute")
        val STREAK_REMINDER = booleanPreferencesKey("streak_reminder")
        val STREAK_HOUR = intPreferencesKey("streak_hour")
        val STREAK_MINUTE = intPreferencesKey("streak_minute")
        val NIGHT_REMINDER = booleanPreferencesKey("night_reminder")
        val NIGHT_HOUR = intPreferencesKey("night_hour")
        val NIGHT_MINUTE = intPreferencesKey("night_minute")
        val POMODORO_ALERTS = booleanPreferencesKey("pomodoro_alerts")
    }

    val preferences: Flow<AppPreferences> = context.lifeControlDataStore.data.map { prefs ->
        AppPreferences(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            morningReminderEnabled = prefs[Keys.MORNING_REMINDER] ?: true,
            morningHour = prefs[Keys.MORNING_HOUR] ?: 6,
            morningMinute = prefs[Keys.MORNING_MINUTE] ?: 30,
            studyReminderEnabled = prefs[Keys.STUDY_REMINDER] ?: true,
            studyHour = prefs[Keys.STUDY_HOUR] ?: 15,
            studyMinute = prefs[Keys.STUDY_MINUTE] ?: 30,
            streakReminderEnabled = prefs[Keys.STREAK_REMINDER] ?: true,
            streakHour = prefs[Keys.STREAK_HOUR] ?: 20,
            streakMinute = prefs[Keys.STREAK_MINUTE] ?: 0,
            nightReminderEnabled = prefs[Keys.NIGHT_REMINDER] ?: true,
            nightHour = prefs[Keys.NIGHT_HOUR] ?: 21,
            nightMinute = prefs[Keys.NIGHT_MINUTE] ?: 45,
            pomodoroAlertsEnabled = prefs[Keys.POMODORO_ALERTS] ?: true
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.IS_DARK_MODE] = enabled }
    }

    suspend fun setMorningReminder(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.MORNING_REMINDER] = enabled }
    }

    suspend fun setMorningTime(hour: Int, minute: Int) {
        context.lifeControlDataStore.edit {
            it[Keys.MORNING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.MORNING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setStudyReminder(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.STUDY_REMINDER] = enabled }
    }

    suspend fun setStudyTime(hour: Int, minute: Int) {
        context.lifeControlDataStore.edit {
            it[Keys.STUDY_HOUR] = hour.coerceIn(0, 23)
            it[Keys.STUDY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setStreakReminder(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.STREAK_REMINDER] = enabled }
    }

    suspend fun setNightReminder(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.NIGHT_REMINDER] = enabled }
    }

    suspend fun setNightTime(hour: Int, minute: Int) {
        context.lifeControlDataStore.edit {
            it[Keys.NIGHT_HOUR] = hour.coerceIn(0, 23)
            it[Keys.NIGHT_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setPomodoroAlerts(enabled: Boolean) {
        context.lifeControlDataStore.edit { it[Keys.POMODORO_ALERTS] = enabled }
    }
}
