package com.example.taskplanner.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TaskRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadTasks(): List<TaskItem> {
        val raw = prefs.getString(KEY_TASKS, null)
        if (raw.isNullOrBlank()) {
            val defaults = sampleTasks()
            saveTasks(defaults)
            return defaults
        }
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val subArray = obj.optJSONArray("subTasks")
                    val subTasks = buildList {
                        if (subArray != null) {
                            for (j in 0 until subArray.length()) {
                                val sObj = subArray.getJSONObject(j)
                                add(
                                    SubTask(
                                        id = sObj.optString("id"),
                                        title = sObj.optString("title"),
                                        isDone = sObj.optBoolean("isDone", false)
                                    )
                                )
                            }
                        }
                    }
                    val reminderVal = obj.optLong("reminderAtMillis", -1L)
                    add(
                        TaskItem(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            note = obj.optString("note"),
                            priority = TaskPriority.entries.firstOrNull {
                                it.name == obj.optString("priority")
                            } ?: TaskPriority.MEDIUM,
                            category = TaskCategory.entries.firstOrNull {
                                it.name == obj.optString("category")
                            } ?: TaskCategory.PERSONAL,
                            customCategoryName = obj.optString("customCategoryName"),
                            dueDateKey = obj.optString("dueDateKey"),
                            reminderAtMillis = if (reminderVal > 0L) reminderVal else null,
                            subTasks = subTasks,
                            isDone = obj.optBoolean("isDone", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveTasks(tasks: List<TaskItem>) {
        val array = JSONArray()
        tasks.forEach { task ->
            val subArray = JSONArray()
            task.subTasks.forEach { sub ->
                subArray.put(
                    JSONObject()
                        .put("id", sub.id)
                        .put("title", sub.title)
                        .put("isDone", sub.isDone)
                )
            }
            val obj = JSONObject()
                .put("id", task.id)
                .put("title", task.title)
                .put("note", task.note)
                .put("priority", task.priority.name)
                .put("category", task.category.name)
                .put("customCategoryName", task.customCategoryName)
                .put("dueDateKey", task.dueDateKey)
                .put("reminderAtMillis", task.reminderAtMillis ?: -1L)
                .put("subTasks", subArray)
                .put("isDone", task.isDone)
                .put("createdAt", task.createdAt)
                .put("sortOrder", task.sortOrder)
            array.put(obj)
        }
        prefs.edit().putString(KEY_TASKS, array.toString()).apply()
    }

    private fun sampleTasks(): List<TaskItem> {
        val today = dateKeyWithOffset(0)
        val tomorrow = dateKeyWithOffset(1)
        return listOf(
            TaskItem(
                title = "Разобрать приоритеты на день",
                note = "Нажмите на значок часов, чтобы сфокусироваться на 30 минут",
                priority = TaskPriority.HIGH,
                category = TaskCategory.WORK,
                dueDateKey = today,
                subTasks = listOf(
                    SubTask(title = "Проверить календарь", isDone = true),
                    SubTask(title = "Выбрать 3 главные задачи", isDone = false),
                    SubTask(title = "Запланировать первый спринт", isDone = false)
                )
            ),
            TaskItem(
                title = "Добавить свои первые задачи",
                note = "Нажмите «+», можно добавить подзадачи и напоминание",
                priority = TaskPriority.MEDIUM,
                category = TaskCategory.IDEAS,
                dueDateKey = tomorrow
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "task_planner_prefs"
        private const val KEY_TASKS = "tasks_json"

        fun dateKeyWithOffset(days: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, days)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(cal.time)
        }

        fun tomorrowAtNineMillis(): Long {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun formatDueLabel(key: String): String {
            if (key.isBlank()) return "Без срока"
            return when (key) {
                dateKeyWithOffset(0) -> "Сегодня"
                dateKeyWithOffset(1) -> "Завтра"
                else -> runCatching {
                    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val out = SimpleDateFormat("d MMM", Locale("ru"))
                    val parsed = parser.parse(key)
                    if (parsed != null) out.format(parsed) else key
                }.getOrDefault(key)
            }
        }

        fun formatReminderLabel(millis: Long?): String {
            if (millis == null || millis <= 0L) return ""
            return runCatching {
                val sdf = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))
                sdf.format(Date(millis))
            }.getOrDefault("")
        }
    }
}
