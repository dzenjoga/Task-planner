package com.example.taskplanner.data

import android.content.Context
import org.json.JSONArray

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class NotificationSound {
    DEFAULT,
    ALARM,
    RINGTONE,
    SILENT,
    CUSTOM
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
    val notificationSound: NotificationSound = NotificationSound.DEFAULT,
    val notificationSoundUri: String = "",
    val notificationSoundLabel: String = "",
    val showProgressCard: Boolean = true,
    val defaultPriority: TaskPriority = TaskPriority.MEDIUM,
    val defaultCategory: TaskCategory = TaskCategory.PERSONAL,
    val defaultCustomCategory: String = "",
    val customCategories: List<String> = emptyList(),
    val geminiApiKey: String = "",
    val geminiModel: String = SettingsRepository.DEFAULT_GEMINI_MODEL
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.RU.code)
        val pomoMinutes = prefs.getInt(KEY_POMODORO_MINUTES, 30)
        val notifications = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        val soundName = prefs.getString(KEY_NOTIFICATION_SOUND, NotificationSound.DEFAULT.name)
        val soundUri = prefs.getString(KEY_NOTIFICATION_SOUND_URI, "").orEmpty()
        val soundLabel = prefs.getString(KEY_NOTIFICATION_SOUND_LABEL, "").orEmpty()
        val showProgress = prefs.getBoolean(KEY_SHOW_PROGRESS, true)
        val priorityName = prefs.getString(KEY_DEFAULT_PRIORITY, TaskPriority.MEDIUM.name)
        val categoryName = prefs.getString(KEY_DEFAULT_CATEGORY, TaskCategory.PERSONAL.name)
        val defaultCustom = prefs.getString(KEY_DEFAULT_CUSTOM_CATEGORY, "").orEmpty()
        val geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty()
        val geminiModelRaw = prefs.getString(KEY_GEMINI_MODEL, DEFAULT_GEMINI_MODEL).orEmpty()
        val resolvedGeminiModel = geminiModelRaw.takeIf { it in ALLOWED_GEMINI_MODELS }
            ?: DEFAULT_GEMINI_MODEL
        val rawCustomList = prefs.getString(KEY_CUSTOM_CATEGORIES, null)
        val customList = if (rawCustomList.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = JSONArray(rawCustomList)
                buildList {
                    for (i in 0 until arr.length()) {
                        val name = arr.optString(i).trim()
                        if (name.isNotEmpty()) add(name)
                    }
                }.distinctBy { it.lowercase() }
            }.getOrElse { emptyList() }
        }

        val resolvedDefaultCustom = if (
            defaultCustom.isNotBlank() &&
            customList.any { it.equals(defaultCustom, ignoreCase = true) }
        ) {
            customList.first { it.equals(defaultCustom, ignoreCase = true) }
        } else {
            ""
        }

        return AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM,
            language = AppLanguage.fromCode(langCode),
            pomodoroMinutes = pomoMinutes.takeIf { it in ALLOWED_POMODORO_MINUTES } ?: 30,
            notificationsEnabled = notifications,
            notificationSound = NotificationSound.entries.firstOrNull { it.name == soundName }
                ?: NotificationSound.DEFAULT,
            notificationSoundUri = soundUri,
            notificationSoundLabel = soundLabel,
            showProgressCard = showProgress,
            defaultPriority = TaskPriority.entries.firstOrNull { it.name == priorityName }
                ?: TaskPriority.MEDIUM,
            defaultCategory = TaskCategory.entries.firstOrNull { it.name == categoryName }
                ?: TaskCategory.PERSONAL,
            defaultCustomCategory = resolvedDefaultCustom,
            customCategories = customList,
            geminiApiKey = geminiApiKey,
            geminiModel = resolvedGeminiModel
        )
    }

    fun saveSettings(settings: AppSettings) {
        val arr = JSONArray()
        settings.customCategories
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .forEach { arr.put(it) }

        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putInt(KEY_POMODORO_MINUTES, settings.pomodoroMinutes)
            .putBoolean(KEY_NOTIFICATIONS, settings.notificationsEnabled)
            .putString(KEY_NOTIFICATION_SOUND, settings.notificationSound.name)
            .putString(KEY_NOTIFICATION_SOUND_URI, settings.notificationSoundUri)
            .putString(KEY_NOTIFICATION_SOUND_LABEL, settings.notificationSoundLabel)
            .putBoolean(KEY_SHOW_PROGRESS, settings.showProgressCard)
            .putString(KEY_DEFAULT_PRIORITY, settings.defaultPriority.name)
            .putString(KEY_DEFAULT_CATEGORY, settings.defaultCategory.name)
            .putString(KEY_DEFAULT_CUSTOM_CATEGORY, settings.defaultCustomCategory)
            .putString(KEY_CUSTOM_CATEGORIES, arr.toString())
            .putString(KEY_GEMINI_API_KEY, settings.geminiApiKey.trim())
            .putString(KEY_GEMINI_MODEL, settings.geminiModel)
            .apply()
    }

    fun resetSettings(): AppSettings {
        val currentKey = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty()
        val defaults = AppSettings(geminiApiKey = currentKey)
        saveSettings(defaults)
        return defaults
    }

    companion object {
        private const val PREFS_NAME = "task_planner_prefs"
        private const val KEY_THEME = "settings_theme"
        private const val KEY_LANGUAGE = "settings_language"
        private const val KEY_POMODORO_MINUTES = "settings_pomodoro_minutes"
        private const val KEY_NOTIFICATIONS = "settings_notifications_enabled"
        private const val KEY_NOTIFICATION_SOUND = "settings_notification_sound"
        private const val KEY_NOTIFICATION_SOUND_URI = "settings_notification_sound_uri"
        private const val KEY_NOTIFICATION_SOUND_LABEL = "settings_notification_sound_label"
        private const val KEY_SHOW_PROGRESS = "settings_show_progress"
        private const val KEY_DEFAULT_PRIORITY = "settings_default_priority"
        private const val KEY_DEFAULT_CATEGORY = "settings_default_category"
        private const val KEY_DEFAULT_CUSTOM_CATEGORY = "settings_default_custom_category"
        private const val KEY_CUSTOM_CATEGORIES = "settings_custom_categories"
        private const val KEY_GEMINI_API_KEY = "settings_gemini_api_key"
        private const val KEY_GEMINI_MODEL = "settings_gemini_model"

        val ALLOWED_POMODORO_MINUTES = listOf(15, 25, 30, 45, 60)
        const val DEFAULT_GEMINI_MODEL = "gemini-helium"
        val ALLOWED_GEMINI_MODELS = listOf(
            "gemini-helium",
            "gemini-3.5-flash-lite",
            "gemini-4-neon"
        )
    }
}
