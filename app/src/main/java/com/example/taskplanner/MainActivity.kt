package com.example.taskplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.taskplanner.data.SettingsRepository
import com.example.taskplanner.data.ThemeMode
import com.example.taskplanner.notifications.NotificationHelper
import com.example.taskplanner.ui.TaskPlannerApp
import com.example.taskplanner.ui.theme.TaskPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsRepository = remember { SettingsRepository(applicationContext) }
            var settings by remember { mutableStateOf(settingsRepository.loadSettings()) }
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            TaskPlannerTheme(darkTheme = darkTheme) {
                TaskPlannerApp(
                    settings = settings,
                    onSettingsChange = { updated ->
                        settings = updated
                        settingsRepository.saveSettings(updated)
                    },
                    onResetSettings = {
                        val defaults = settingsRepository.resetSettings()
                        settings = defaults
                        defaults
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        NotificationHelper.clearAllNotifications(this)
    }
}
