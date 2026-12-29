package com.example.taskplanner.data

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    RU("ru", "Русский"),
    EN("en", "English"),
    ES("es", "Español");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RU
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.RU,
    val pomodoroMinutes: Int = 30,
    val notificationsEnabled: Boolean = true,
    val showProgressCard: Boolean = true,
    val defaultPriority: TaskPriority = TaskPriority.MEDIUM,
    val defaultCategory: TaskCategory = TaskCategory.PERSONAL
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.RU.code)
        val pomoMinutes = prefs.getInt(KEY_POMODORO_MINUTES, 30)
        val notifications = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        val showProgress = prefs.getBoolean(KEY_SHOW_PROGRESS, true)
        val priorityName = prefs.getString(KEY_DEFAULT_PRIORITY, TaskPriority.MEDIUM.name)
        val categoryName = prefs.getString(KEY_DEFAULT_CATEGORY, TaskCategory.PERSONAL.name)

        return AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM,
            language = AppLanguage.fromCode(langCode),
            pomodoroMinutes = pomoMinutes.takeIf { it in ALLOWED_POMODORO_MINUTES } ?: 30,
            notificationsEnabled = notifications,
            showProgressCard = showProgress,
            defaultPriority = TaskPriority.entries.firstOrNull { it.name == priorityName }
                ?: TaskPriority.MEDIUM,
            defaultCategory = TaskCategory.entries.firstOrNull { it.name == categoryName }
                ?: TaskCategory.PERSONAL
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putInt(KEY_POMODORO_MINUTES, settings.pomodoroMinutes)
            .putBoolean(KEY_NOTIFICATIONS, settings.notificationsEnabled)
            .putBoolean(KEY_SHOW_PROGRESS, settings.showProgressCard)
            .putString(KEY_DEFAULT_PRIORITY, settings.defaultPriority.name)
            .putString(KEY_DEFAULT_CATEGORY, settings.defaultCategory.name)
            .apply()
    }

    fun resetSettings(): AppSettings {
        val defaults = AppSettings()
        saveSettings(defaults)
        return defaults
    }

    companion object {
        private const val PREFS_NAME = "task_planner_prefs"
        private const val KEY_THEME = "settings_theme"
        private const val KEY_LANGUAGE = "settings_language"
        private const val KEY_POMODORO_MINUTES = "settings_pomodoro_minutes"
        private const val KEY_NOTIFICATIONS = "settings_notifications_enabled"
        private const val KEY_SHOW_PROGRESS = "settings_show_progress"
        private const val KEY_DEFAULT_PRIORITY = "settings_default_priority"
        private const val KEY_DEFAULT_CATEGORY = "settings_default_category"

        val ALLOWED_POMODORO_MINUTES = listOf(15, 25, 30, 45, 60)
    }
}
