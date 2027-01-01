package com.example.taskplanner

import com.example.taskplanner.data.AppLanguage
import com.example.taskplanner.data.AppSettings
import com.example.taskplanner.data.NotificationSound
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskItem
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.data.ThemeMode
import com.example.taskplanner.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppValidationTest {

    @Test
    fun allLanguagesHaveNonBlankStringsAndValidFormatters() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertEquals(lang.code, s.languageCode)
            assertTrue("appTitle blank for $lang", s.appTitle.isNotBlank())
            assertTrue("settingsTitle blank for $lang", s.settingsTitle.isNotBlank())
            assertTrue("sectionCategories blank for $lang", s.sectionCategories.isNotBlank())
            assertTrue(s.completedSummary(2, 5).contains("2"))
            assertTrue(s.completedSummary(2, 5).contains("5"))
            assertTrue(s.subtasksBadge(1, 3).contains("1/3"))
            assertTrue(s.minutesShort(25).contains("25"))
            assertTrue(s.minusFiveMinutes.contains("5"))
            assertTrue(s.addFiveMinutes.contains("5"))
            assertTrue(s.moveUpContentDescription.isNotBlank())
            assertTrue(s.moveDownContentDescription.isNotBlank())
            assertTrue(s.filterHighPriority.isNotBlank())
            assertTrue("filterHighPriority too long for S22: ${s.filterHighPriority}", s.filterHighPriority.length <= 10)
            assertTrue(s.voiceInputContentDescription.isNotBlank())
            assertTrue(s.voiceInputPrompt.isNotBlank())
            assertTrue(s.voiceInputUnavailable.isNotBlank())
            assertTrue(s.notificationSoundLabel.isNotBlank())
            assertTrue(s.soundDefault.isNotBlank())
            assertTrue(s.soundAlarm.isNotBlank())
            assertTrue(s.soundRingtone.isNotBlank())
            assertTrue(s.soundSilent.isNotBlank())
            assertTrue(s.pickCustomSound.isNotBlank())
            assertTrue(s.timerFinishedBody(30, "Test").contains("30"))
            assertTrue(s.timerFinishedBody(30, "Test").contains("Test"))
            assertTrue(s.pomodoroDoneBody("Focus").contains("Focus"))
            assertTrue(s.timeIsUp("Sprint").contains("Sprint"))
            assertTrue(s.clearCompletedConfirmBody(4).contains("4"))
            assertTrue(s.clearedCompletedSnackbar(4).contains("4"))
            assertTrue(s.versionLabel("1.6.0").contains("1.6.0"))
            assertTrue(s.aiAssistantTitle.isNotBlank())
            assertTrue(s.sectionAiAssistant.isNotBlank())
            assertTrue(s.aiQuickPlanToday.isNotBlank())
            assertTrue(s.aiQuickCreateThree.isNotBlank())
            assertTrue(s.aiQuickUrgent.isNotBlank())
            assertTrue(s.aiActionCreatedTask("Test").contains("Test"))
            assertTrue(s.aiActionCompletedTask("Test").contains("Test"))
            assertTrue(s.aiActionReopenedTask("Test").contains("Test"))
            assertTrue(s.aiActionUpdatedTask("Test").contains("Test"))
            assertTrue(s.aiActionDeletedTask("Test").contains("Test"))
            assertTrue(s.aiActionCreatedCategory("Sport").contains("Sport"))
            assertTrue(s.aiTestSuccess("gemini-helium").contains("gemini-helium"))
            assertTrue(s.aiTestFailed("401").contains("401"))
            TaskPriority.entries.forEach { p ->
                assertTrue(s.priorityLabel(p).isNotBlank())
            }
            TaskCategory.entries.forEach { c ->
                assertTrue(s.categoryLabel(c).isNotBlank())
            }
            ThemeMode.entries.forEach { m ->
                assertTrue(s.themeLabel(m).isNotBlank())
            }
        }
    }

    @Test
    fun languageFromCodeFallsBackToRussian() {
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ES, AppLanguage.fromCode("ES"))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode(null))
    }

    @Test
    fun customCategoryTaskDefaultsAreBackwardsCompatible() {
        val legacyTask = TaskItem(title = "Legacy")
        assertEquals("", legacyTask.customCategoryName)
        assertEquals(TaskCategory.PERSONAL, legacyTask.category)

        val customTask = TaskItem(
            title = "Workout",
            category = TaskCategory.PERSONAL,
            customCategoryName = "Спорт"
        )
        assertEquals("Спорт", customTask.customCategoryName)
        assertEquals(0, legacyTask.sortOrder)
    }

    @Test
    fun defaultSettingsStayStableForInPlaceUpgrade() {
        val settings = AppSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(AppLanguage.RU, settings.language)
        assertEquals(30, settings.pomodoroMinutes)
        assertTrue(settings.notificationsEnabled)
        assertEquals(NotificationSound.DEFAULT, settings.notificationSound)
        assertTrue(settings.showProgressCard)
        assertEquals("", settings.defaultCustomCategory)
        assertTrue(settings.customCategories.isEmpty())
        assertFalse(settings.customCategories.contains("Work"))
        assertEquals("", settings.geminiApiKey)
        assertEquals("gemini-helium", settings.geminiModel)
    }
}
