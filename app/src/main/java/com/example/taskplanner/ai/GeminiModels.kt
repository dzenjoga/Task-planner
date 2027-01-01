package com.example.taskplanner.ai

import com.example.taskplanner.data.AppSettings
import com.example.taskplanner.data.SubTask
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskItem
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.i18n.AppStrings
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class GeminiActionType(val wireName: String) {
    CREATE_TASK("create_task"),
    COMPLETE_TASK("complete_task"),
    UNCOMPLETE_TASK("uncomplete_task"),
    UPDATE_TASK("update_task"),
    DELETE_TASK("delete_task"),
    CREATE_CATEGORY("create_category");

    companion object {
        fun fromWireName(value: String?): GeminiActionType? =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) }
    }
}

data class GeminiTaskAction(
    val type: GeminiActionType,
    val taskId: String = "",
    val title: String = "",
    val note: String = "",
    val priority: String = "",
    val category: String = "",
    val customCategoryName: String = "",
    val dueDateKey: String = "",
    val reminderMinutesFromNow: Int? = null,
    val subTasks: List<String> = emptyList(),
    val categoryName: String = ""
)

data class GeminiBotResult(
    val reply: String,
    val actions: List<GeminiTaskAction>,
    val interactionId: String? = null
)

data class GeminiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val actionSummaries: List<String> = emptyList(),
    val isError: Boolean = false
)

data class GeminiExecutionResult(
    val updatedTasks: List<TaskItem>,
    val updatedCustomCategories: List<String>,
    val tasksToSchedule: List<TaskItem>,
    val cancelledAlarmTaskIds: List<String>,
    val summaries: List<String>
) {
    val hasChanges: Boolean get() = summaries.isNotEmpty()
}

object GeminiPromptBuilder {

    fun buildSystemInstruction(
        languageCode: String,
        currentDateKey: String,
        currentTimeText: String,
        dayOfWeek: String
    ): String {
        val replyLang = when (languageCode) {
            "en" -> "English"
            "es" -> "Spanish"
            else -> "Russian"
        }
        return buildString {
            appendLine("You are the built-in AI assistant inside the GTD Android task planner app.")
            appendLine("Current local date: $currentDateKey ($dayOfWeek), time: $currentTimeText.")
            appendLine("Always reply concisely in $replyLang.")
            appendLine("Use the JSON response schema strictly: return `reply` (short helpful text) and `actions` (array of task/category mutations, empty if the user only asked a question).")
            appendLine("Supported action types:")
            appendLine("- create_task: requires title. Optional note, priority (HIGH/MEDIUM/LOW), category (WORK/PERSONAL/STUDY/IDEAS), customCategoryName, dueDateKey (YYYY-MM-DD or empty), reminderMinutesFromNow (positive int or omit), subTasks (array of strings).")
            appendLine("- complete_task: requires taskId (from the snapshot below).")
            appendLine("- uncomplete_task: requires taskId.")
            appendLine("- update_task: requires taskId and only fields to change.")
            appendLine("- delete_task: requires taskId.")
            appendLine("- create_category: requires categoryName.")
            appendLine("Never invent fake taskIds. When creating tasks with no explicit priority or category, leave them empty or match the user's defaults.")
        }
    }

    fun buildUserPayload(
        userMessage: String,
        tasks: List<TaskItem>,
        customCategories: List<String>,
        defaultPriority: TaskPriority,
        defaultCategory: TaskCategory,
        defaultCustomCategory: String
    ): String {
        val tasksArr = JSONArray()
        tasks.take(60).forEach { t ->
            tasksArr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("isDone", t.isDone)
                    .put("priority", t.priority.name)
                    .put("category", if (t.customCategoryName.isNotBlank()) t.customCategoryName else t.category.name)
                    .put("dueDateKey", t.dueDateKey)
                    .put("subTasksCount", t.subTasks.size)
            )
        }
        val categoriesArr = JSONArray()
        TaskCategory.entries.forEach { categoriesArr.put(it.name) }
        customCategories.forEach { categoriesArr.put(it) }

        val context = JSONObject()
            .put("availableCategories", categoriesArr)
            .put("defaultPriority", defaultPriority.name)
            .put(
                "defaultCategory",
                if (defaultCustomCategory.isNotBlank()) defaultCustomCategory else defaultCategory.name
            )
            .put("tasks", tasksArr)
            .put("userMessage", userMessage.trim())
        return context.toString()
    }

    fun buildInteractionRequestJson(
        model: String,
        systemInstruction: String,
        userInput: String,
        previousInteractionId: String? = null
    ): String {
        val actionProperties = JSONObject()
            .put(
                "type",
                JSONObject()
                    .put("type", "string")
                    .put(
                        "enum",
                        JSONArray(GeminiActionType.entries.map { it.wireName })
                    )
            )
            .put("taskId", JSONObject().put("type", "string"))
            .put("title", JSONObject().put("type", "string"))
            .put("note", JSONObject().put("type", "string"))
            .put(
                "priority",
                JSONObject()
                    .put("type", "string")
                    .put("enum", JSONArray(listOf("HIGH", "MEDIUM", "LOW", "")))
            )
            .put(
                "category",
                JSONObject()
                    .put("type", "string")
                    .put("enum", JSONArray(listOf("WORK", "PERSONAL", "STUDY", "IDEAS", "")))
            )
            .put("customCategoryName", JSONObject().put("type", "string"))
            .put("dueDateKey", JSONObject().put("type", "string"))
            .put("reminderMinutesFromNow", JSONObject().put("type", "integer"))
            .put(
                "subTasks",
                JSONObject()
                    .put("type", "array")
                    .put("items", JSONObject().put("type", "string"))
            )
            .put("categoryName", JSONObject().put("type", "string"))

        val schema = JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("reply", JSONObject().put("type", "string"))
                    .put(
                        "actions",
                        JSONObject()
                            .put("type", "array")
                            .put(
                                "items",
                                JSONObject()
                                    .put("type", "object")
                                    .put("properties", actionProperties)
                                    .put("required", JSONArray(listOf("type")))
                            )
                    )
            )
            .put("required", JSONArray(listOf("reply", "actions")))

        val body = JSONObject()
            .put("model", model)
            .put("system_instruction", systemInstruction)
            .put("input", userInput)
            .put("store", true)
            .put(
                "response_format",
                JSONObject()
                    .put("type", "text")
                    .put("mime_type", "application/json")
                    .put("schema", schema)
            )

        if (!previousInteractionId.isNullOrBlank()) {
            body.put("previous_interaction_id", previousInteractionId)
        }
        return body.toString()
    }
}

object GeminiActionParser {

    fun parseInteractionResponse(rawBody: String): GeminiBotResult {
        val root = JSONObject(rawBody)
        val interactionId = root.optString("id").takeIf { it.isNotBlank() }
        val steps = root.optJSONArray("steps") ?: JSONArray()

        val textParts = mutableListOf<String>()
        for (i in steps.length() - 1 downTo 0) {
            val step = steps.optJSONObject(i) ?: continue
            val stepType = step.optString("type")
            if (stepType == "model_output") {
                val content = step.optJSONArray("content") ?: continue
                val stepTexts = mutableListOf<String>()
                for (j in 0 until content.length()) {
                    val item = content.optJSONObject(j) ?: continue
                    if (item.optString("type") == "text") {
                        val t = item.optString("text")
                        if (t.isNotEmpty()) stepTexts.add(t)
                    }
                }
                if (stepTexts.isNotEmpty()) {
                    textParts.addAll(0, stepTexts)
                }
            } else if (textParts.isNotEmpty()) {
                break
            }
        }

        val combinedText = textParts.joinToString("\n").trim()
        return parseBotPayload(combinedText, interactionId)
    }

    fun parseBotPayload(rawText: String, interactionId: String? = null): GeminiBotResult {
        val cleaned = stripCodeFence(rawText.trim())
        if (cleaned.isEmpty()) {
            return GeminiBotResult(reply = "", actions = emptyList(), interactionId = interactionId)
        }

        return runCatching {
            val obj = JSONObject(cleaned)
            val reply = obj.optString("reply").trim()
            val arr = obj.optJSONArray("actions") ?: JSONArray()
            val actions = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val type = GeminiActionType.fromWireName(item.optString("type")) ?: continue
                    val reminderVal = if (item.has("reminderMinutesFromNow") && !item.isNull("reminderMinutesFromNow")) {
                        item.optInt("reminderMinutesFromNow", 0).takeIf { it > 0 }
                    } else null
                    val subArr = item.optJSONArray("subTasks")
                    val subList = buildList {
                        if (subArr != null) {
                            for (j in 0 until subArr.length()) {
                                val st = subArr.optString(j).trim()
                                if (st.isNotEmpty()) add(st)
                            }
                        }
                    }
                    add(
                        GeminiTaskAction(
                            type = type,
                            taskId = item.optString("taskId").trim(),
                            title = item.optString("title").trim(),
                            note = item.optString("note").trim(),
                            priority = item.optString("priority").trim(),
                            category = item.optString("category").trim(),
                            customCategoryName = item.optString("customCategoryName").trim(),
                            dueDateKey = item.optString("dueDateKey").trim(),
                            reminderMinutesFromNow = reminderVal,
                            subTasks = subList,
                            categoryName = item.optString("categoryName").trim()
                        )
                    )
                }
            }
            GeminiBotResult(
                reply = reply.ifBlank { if (actions.isNotEmpty()) "OK" else cleaned },
                actions = actions,
                interactionId = interactionId
            )
        }.getOrElse {
            GeminiBotResult(
                reply = cleaned,
                actions = emptyList(),
                interactionId = interactionId
            )
        }
    }

    fun extractErrorMessage(rawErrorBody: String, statusCode: Int): String {
        val parsed = runCatching {
            val root = JSONObject(rawErrorBody)
            root.optJSONObject("error")?.optString("message")?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: root.optString("message").trim().takeIf { it.isNotEmpty() }
        }.getOrNull()
        return if (!parsed.isNullOrBlank()) {
            "HTTP $statusCode: $parsed"
        } else {
            "HTTP $statusCode"
        }
    }

    private fun stripCodeFence(text: String): String {
        var s = text
        if (s.startsWith("```")) {
            val firstNewline = s.indexOf('\n')
            if (firstNewline != -1) {
                s = s.substring(firstNewline + 1)
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.length - 3)
            }
        }
        return s.trim()
    }
}

object GeminiTaskExecutor {

    private val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun capitalizeFirst(text: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return clean
        return clean.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
    }

    fun applyActions(
        tasks: List<TaskItem>,
        customCategories: List<String>,
        actions: List<GeminiTaskAction>,
        settings: AppSettings,
        strings: AppStrings,
        nowMillis: Long = System.currentTimeMillis()
    ): GeminiExecutionResult {
        var currentTasks = tasks
        var currentCategories = customCategories
        val toSchedule = mutableListOf<TaskItem>()
        val toCancel = mutableListOf<String>()
        val summaries = mutableListOf<String>()

        fun builtInCategoryExists(name: String): Boolean =
            TaskCategory.entries.any {
                it.name.equals(name, ignoreCase = true) ||
                    it.label.equals(name, ignoreCase = true) ||
                    strings.categoryLabel(it).equals(name, ignoreCase = true)
            }

        fun ensureCustomCategory(rawName: String): String {
            val clean = capitalizeFirst(rawName)
            if (clean.isEmpty() || builtInCategoryExists(clean)) return ""
            val existing = currentCategories.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (existing != null) return existing
            currentCategories = currentCategories + clean
            return clean
        }

        fun resolveTask(taskId: String, titleHint: String): TaskItem? {
            if (taskId.isNotBlank()) {
                val exact = currentTasks.firstOrNull { it.id == taskId }
                if (exact != null) return exact
            }
            if (titleHint.isNotBlank()) {
                val needle = titleHint.trim().lowercase()
                val matches = currentTasks.filter { it.title.lowercase().contains(needle) }
                if (matches.size == 1) return matches.first()
            }
            return null
        }

        fun sanitizeDueDate(raw: String): String =
            if (raw.isEmpty() || DATE_KEY_REGEX.matches(raw)) raw else ""

        actions.forEach { action ->
            when (action.type) {
                GeminiActionType.CREATE_CATEGORY -> {
                    val clean = capitalizeFirst(action.categoryName.ifBlank { action.title })
                    if (clean.isNotEmpty() && !builtInCategoryExists(clean) &&
                        currentCategories.none { it.equals(clean, ignoreCase = true) }
                    ) {
                        currentCategories = currentCategories + clean
                        summaries.add(strings.aiActionCreatedCategory(clean))
                    }
                }

                GeminiActionType.CREATE_TASK -> {
                    val title = capitalizeFirst(action.title)
                    if (title.isEmpty()) return@forEach

                    val priority = TaskPriority.entries.firstOrNull {
                        it.name.equals(action.priority, ignoreCase = true)
                    } ?: settings.defaultPriority

                    val matchedBuiltIn = TaskCategory.entries.firstOrNull {
                        it.name.equals(action.category, ignoreCase = true)
                    }
                    val customCat = when {
                        action.customCategoryName.isNotBlank() -> ensureCustomCategory(action.customCategoryName)
                        matchedBuiltIn == null && settings.defaultCustomCategory.isNotBlank() -> settings.defaultCustomCategory
                        else -> ""
                    }
                    val resolvedCategory = matchedBuiltIn ?: settings.defaultCategory
                    val reminderMillis = action.reminderMinutesFromNow
                        ?.takeIf { it > 0 }
                        ?.let { nowMillis + it * 60_000L }

                    val nextOrder = (currentTasks.minOfOrNull { it.sortOrder } ?: 0) - 1
                    val newTask = TaskItem(
                        title = title,
                        note = action.note.trim(),
                        priority = priority,
                        category = resolvedCategory,
                        customCategoryName = customCat,
                        dueDateKey = sanitizeDueDate(action.dueDateKey),
                        reminderAtMillis = reminderMillis,
                        subTasks = action.subTasks.map { SubTask(title = capitalizeFirst(it)) },
                        createdAt = nowMillis,
                        sortOrder = nextOrder
                    )
                    currentTasks = currentTasks + newTask
                    if (reminderMillis != null) {
                        toSchedule.add(newTask)
                    }
                    summaries.add(strings.aiActionCreatedTask(newTask.title))
                }

                GeminiActionType.COMPLETE_TASK -> {
                    val target = resolveTask(action.taskId, action.title) ?: return@forEach
                    if (!target.isDone) {
                        currentTasks = currentTasks.map {
                            if (it.id == target.id) it.copy(isDone = true) else it
                        }
                        toCancel.add(target.id)
                        summaries.add(strings.aiActionCompletedTask(target.title))
                    }
                }

                GeminiActionType.UNCOMPLETE_TASK -> {
                    val target = resolveTask(action.taskId, action.title) ?: return@forEach
                    if (target.isDone) {
                        val updated = target.copy(isDone = false)
                        currentTasks = currentTasks.map {
                            if (it.id == target.id) updated else it
                        }
                        if (updated.reminderAtMillis != null && updated.reminderAtMillis > nowMillis) {
                            toSchedule.add(updated)
                        }
                        summaries.add(strings.aiActionReopenedTask(target.title))
                    }
                }

                GeminiActionType.UPDATE_TASK -> {
                    val target = resolveTask(action.taskId, action.title) ?: return@forEach
                    val newTitle = if (action.title.isNotBlank()) capitalizeFirst(action.title) else target.title
                    val newNote = if (action.note.isNotBlank()) action.note.trim() else target.note
                    val newPriority = TaskPriority.entries.firstOrNull {
                        it.name.equals(action.priority, ignoreCase = true)
                    } ?: target.priority
                    val newCategory = TaskCategory.entries.firstOrNull {
                        it.name.equals(action.category, ignoreCase = true)
                    } ?: target.category
                    val newCustomCat = when {
                        action.customCategoryName.isNotBlank() -> ensureCustomCategory(action.customCategoryName)
                        action.category.isNotBlank() -> ""
                        else -> target.customCategoryName
                    }
                    val newDue = if (action.dueDateKey.isNotBlank()) {
                        sanitizeDueDate(action.dueDateKey)
                    } else target.dueDateKey
                    val newReminder = action.reminderMinutesFromNow
                        ?.takeIf { it > 0 }
                        ?.let { nowMillis + it * 60_000L }
                        ?: target.reminderAtMillis
                    val newSubTasks = if (action.subTasks.isNotEmpty()) {
                        target.subTasks + action.subTasks.map { SubTask(title = capitalizeFirst(it)) }
                    } else target.subTasks

                    val updated = target.copy(
                        title = newTitle,
                        note = newNote,
                        priority = newPriority,
                        category = newCategory,
                        customCategoryName = newCustomCat,
                        dueDateKey = newDue,
                        reminderAtMillis = newReminder,
                        subTasks = newSubTasks
                    )
                    currentTasks = currentTasks.map { if (it.id == target.id) updated else it }
                    if (updated.reminderAtMillis != null && !updated.isDone && updated.reminderAtMillis > nowMillis) {
                        toSchedule.add(updated)
                    }
                    summaries.add(strings.aiActionUpdatedTask(updated.title))
                }

                GeminiActionType.DELETE_TASK -> {
                    val target = resolveTask(action.taskId, action.title) ?: return@forEach
                    currentTasks = currentTasks.filterNot { it.id == target.id }
                    toCancel.add(target.id)
                    summaries.add(strings.aiActionDeletedTask(target.title))
                }
            }
        }

        return GeminiExecutionResult(
            updatedTasks = currentTasks,
            updatedCustomCategories = currentCategories,
            tasksToSchedule = toSchedule,
            cancelledAlarmTaskIds = toCancel,
            summaries = summaries
        )
    }
}
