package com.example.taskplanner

import com.example.taskplanner.ai.GeminiActionParser
import com.example.taskplanner.ai.GeminiActionType
import com.example.taskplanner.ai.GeminiPromptBuilder
import com.example.taskplanner.ai.GeminiTaskAction
import com.example.taskplanner.ai.GeminiTaskExecutor
import com.example.taskplanner.data.AppLanguage
import com.example.taskplanner.data.AppSettings
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskItem
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiAssistantTest {

    @Test
    fun parseInteractionResponseHandlesThoughtAndModelOutputSteps() {
        val raw = """
            {
              "id": "int_123",
              "status": "completed",
              "steps": [
                {
                  "type": "thought",
                  "summary": [{"type": "text", "text": "thinking..."}]
                },
                {
                  "type": "model_output",
                  "content": [
                    {
                      "type": "text",
                      "text": "{\"reply\":\"Добавил задачу\",\"actions\":[{\"type\":\"create_task\",\"title\":\"купить молоко\",\"priority\":\"HIGH\",\"category\":\"PERSONAL\",\"dueDateKey\":\"2027-01-02\",\"reminderMinutesFromNow\":60,\"subTasks\":[\"обезжиренное\"]}]}"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = GeminiActionParser.parseInteractionResponse(raw)
        assertEquals("int_123", result.interactionId)
        assertEquals("Добавил задачу", result.reply)
        assertEquals(1, result.actions.size)
        val action = result.actions.first()
        assertEquals(GeminiActionType.CREATE_TASK, action.type)
        assertEquals("купить молоко", action.title)
        assertEquals("HIGH", action.priority)
        assertEquals("2027-01-02", action.dueDateKey)
        assertEquals(60, action.reminderMinutesFromNow)
        assertEquals(listOf("обезжиренное"), action.subTasks)
    }

    @Test
    fun parseBotPayloadHandlesCodeFencesAndInvalidJsonGracefully() {
        val fenced = """
            ```json
            {"reply":"Готово","actions":[{"type":"create_category","categoryName":"спорт"}]}
            ```
        """.trimIndent()
        val parsed = GeminiActionParser.parseBotPayload(fenced, "int_1")
        assertEquals("Готово", parsed.reply)
        assertEquals(1, parsed.actions.size)
        assertEquals(GeminiActionType.CREATE_CATEGORY, parsed.actions.first().type)

        val plain = GeminiActionParser.parseBotPayload("Просто текстовый ответ", "int_2")
        assertEquals("Просто текстовый ответ", plain.reply)
        assertTrue(plain.actions.isEmpty())
    }

    @Test
    fun extractErrorMessageReadsNestedApiError() {
        val errJson = """{"error":{"code":400,"message":"API key not valid."}}"""
        assertEquals(
            "HTTP 400: API key not valid.",
            GeminiActionParser.extractErrorMessage(errJson, 400)
        )
        assertEquals("HTTP 500", GeminiActionParser.extractErrorMessage("not json", 500))
    }

    @Test
    fun executorAppliesCreateCompleteUpdateDeleteAndCategoryActions() {
        val settings = AppSettings()
        val strings = stringsFor(AppLanguage.RU)
        val existing = listOf(
            TaskItem(id = "t1", title = "Позвонить врачу", priority = TaskPriority.MEDIUM, category = TaskCategory.PERSONAL),
            TaskItem(id = "t2", title = "Старый черновик", priority = TaskPriority.LOW, category = TaskCategory.IDEAS)
        )
        val now = 1_700_000_000_000L

        val actions = listOf(
            GeminiTaskAction(
                type = GeminiActionType.CREATE_TASK,
                title = "купить кофе",
                priority = "HIGH",
                customCategoryName = "покупки",
                dueDateKey = "2027-01-02",
                reminderMinutesFromNow = 30,
                subTasks = listOf("в зёрнах")
            ),
            GeminiTaskAction(type = GeminiActionType.COMPLETE_TASK, taskId = "t1"),
            GeminiTaskAction(type = GeminiActionType.DELETE_TASK, taskId = "t2"),
            GeminiTaskAction(type = GeminiActionType.CREATE_CATEGORY, categoryName = "спорт"),
            GeminiTaskAction(type = GeminiActionType.DELETE_TASK, taskId = "missing_id")
        )

        val exec = GeminiTaskExecutor.applyActions(
            tasks = existing,
            customCategories = emptyList(),
            actions = actions,
            settings = settings,
            strings = strings,
            nowMillis = now
        )

        assertTrue(exec.hasChanges)
        assertEquals(2, exec.updatedTasks.size) // t1 + new coffee task (t2 deleted)
        val t1 = exec.updatedTasks.first { it.id == "t1" }
        assertTrue(t1.isDone)
        assertFalse(exec.updatedTasks.any { it.id == "t2" })

        val created = exec.updatedTasks.first { it.title == "Купить кофе" }
        assertEquals(TaskPriority.HIGH, created.priority)
        assertEquals("Покупки", created.customCategoryName)
        assertEquals("2027-01-02", created.dueDateKey)
        assertNotNull(created.reminderAtMillis)
        assertEquals(now + 30 * 60_000L, created.reminderAtMillis)
        assertEquals("В зёрнах", created.subTasks.first().title)

        assertEquals(listOf("Покупки", "Спорт"), exec.updatedCustomCategories)
        assertEquals(listOf("t1", "t2"), exec.cancelledAlarmTaskIds)
        assertEquals(1, exec.tasksToSchedule.size)
        assertEquals(4, exec.summaries.size)
    }

    @Test
    fun requestBuilderIncludesSchemaAndOptionalPreviousInteractionId() {
        val body = GeminiPromptBuilder.buildInteractionRequestJson(
            model = "gemini-helium",
            systemInstruction = "sys",
            userInput = "hi",
            previousInteractionId = "int_prev"
        )
        assertTrue(body.contains("\"model\":\"gemini-helium\""))
        assertTrue(body.contains("\"previous_interaction_id\":\"int_prev\""))
        assertTrue(body.contains("\"mime_type\":\"application/json\""))
        assertTrue(body.contains("\"create_task\""))
    }
}
