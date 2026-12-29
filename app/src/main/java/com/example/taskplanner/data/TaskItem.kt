package com.example.taskplanner.data

import java.util.UUID

enum class TaskPriority(val label: String, val sortOrder: Int) {
    HIGH("Высокий", 0),
    MEDIUM("Средний", 1),
    LOW("Низкий", 2)
}

enum class TaskCategory(val label: String) {
    WORK("Работа"),
    PERSONAL("Личное"),
    STUDY("Учёба"),
    IDEAS("Идеи")
}

data class SubTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false
)

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val customCategoryName: String = "",
    val dueDateKey: String = "", // yyyy-MM-dd or empty
    val reminderAtMillis: Long? = null,
    val subTasks: List<SubTask> = emptyList(),
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)
