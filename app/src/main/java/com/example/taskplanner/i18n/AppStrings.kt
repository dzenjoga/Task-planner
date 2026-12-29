package com.example.taskplanner.i18n

import com.example.taskplanner.data.AppLanguage
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.data.TaskRepository
import com.example.taskplanner.data.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppStrings(
    val languageCode: String,
    val appTitle: String,
    val noTasksYet: String,
    val completedFormat: String, // e.g. "Выполнено %d из %d"
    val searchContentDescription: String,
    val settingsContentDescription: String,
    val addTaskContentDescription: String,
    val searchPlaceholder: String,
    val progressTitle: String,
    val filterAll: String,
    val filterToday: String,
    val filterActive: String,
    val filterDone: String,
    val emptySearch: String,
    val emptyList: String,
    val priorityHigh: String,
    val priorityMedium: String,
    val priorityLow: String,
    val categoryWork: String,
    val categoryPersonal: String,
    val categoryStudy: String,
    val categoryIdeas: String,
    val dueToday: String,
    val dueTomorrow: String,
    val duePlusThreeDays: String,
    val dueNone: String,
    val reminderNone: String,
    val reminderPlus1h: String,
    val reminderPlus3h: String,
    val reminderTomorrow9: String,
    val reminderPrefix: String,
    val subtasksBadgeFormat: String, // e.g. "Подзадачи %d/%d"
    val markDoneContentDescription: String,
    val showSubtasksContentDescription: String,
    val timerContentDescription: String,
    val deleteContentDescription: String,
    val taskDeleted: String,
    val undo: String,
    val pomodoroFocus: String,
    val pomodoroPaused: String,
    val addFiveMinutes: String,
    val minusFiveMinutes: String,
    val pause: String,
    val resume: String,
    val stop: String,
    val timerFinishedTitle: String,
    val timerFinishedBodyFormat: String, // e.g. "%d мин по задаче «%s» закончились"
    val pomodoroDoneTitle: String,
    val pomodoroDoneBodyFormat: String, // e.g. "Фокус-сессия по задаче «%s» закончена"
    val timeIsUpFormat: String, // e.g. "Время вышло: «%s»"
    val reminderNotificationTitle: String,
    val notificationChannelName: String,
    val notificationChannelDescription: String,
    val newTaskTitle: String,
    val editTaskTitle: String,
    val titleLabel: String,
    val noteLabel: String,
    val priorityLabel: String,
    val categoryLabel: String,
    val dueLabel: String,
    val reminderLabel: String,
    val subtasksLabel: String,
    val addSubtaskPlaceholder: String,
    val addSubtaskContentDescription: String,
    val removeSubtaskContentDescription: String,
    val save: String,
    val cancel: String,
    // Settings screen
    val settingsTitle: String,
    val backContentDescription: String,
    val sectionLanguage: String,
    val sectionAppearance: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val sectionPomodoro: String,
    val pomodoroDurationHint: String,
    val minutesShortFormat: String, // e.g. "%d мин"
    val sectionNotifications: String,
    val enableReminders: String,
    val enableRemindersSubtitle: String,
    val testNotification: String,
    val testNotificationTitle: String,
    val testNotificationBody: String,
    val testNotificationSent: String,
    val notificationsDisabledHint: String,
    val sectionDefaults: String,
    val defaultPriorityLabel: String,
    val defaultCategoryLabel: String,
    val showProgressCardLabel: String,
    val showProgressCardSubtitle: String,
    val sectionData: String,
    val clearCompleted: String,
    val clearCompletedConfirmTitle: String,
    val clearCompletedConfirmBodyFormat: String, // e.g. "Удалить выполненные задачи (%d шт.)?"
    val clearCompletedAction: String,
    val clearedCompletedSnackbarFormat: String, // e.g. "Удалено выполненных задач: %d"
    val noCompletedTasks: String,
    val resetSettings: String,
    val settingsResetDone: String,
    val versionLabelFormat: String, // e.g. "Версия %s"
    // Custom categories
    val sectionCategories: String,
    val newCategoryPlaceholder: String,
    val addCategoryContentDescription: String,
    val removeCategoryContentDescription: String,
    val builtInCategoriesHint: String,
    val customCategoriesEmptyHint: String,
    val categoryExistsError: String,
    val moveUpContentDescription: String,
    val moveDownContentDescription: String,
    val notificationSoundLabel: String,
    val soundDefault: String,
    val soundAlarm: String,
    val soundRingtone: String,
    val soundSilent: String,
    val pickCustomSound: String
) {
    private val locale: Locale
        get() = Locale(languageCode)

    fun completedSummary(done: Int, total: Int): String =
        completedFormat.format(locale, done, total)

    fun subtasksBadge(done: Int, total: Int): String =
        subtasksBadgeFormat.format(locale, done, total)

    fun minutesShort(minutes: Int): String =
        minutesShortFormat.format(locale, minutes)

    fun priorityLabel(priority: TaskPriority): String = when (priority) {
        TaskPriority.HIGH -> priorityHigh
        TaskPriority.MEDIUM -> priorityMedium
        TaskPriority.LOW -> priorityLow
    }

    fun categoryLabel(category: TaskCategory): String = when (category) {
        TaskCategory.WORK -> categoryWork
        TaskCategory.PERSONAL -> categoryPersonal
        TaskCategory.STUDY -> categoryStudy
        TaskCategory.IDEAS -> categoryIdeas
    }

    fun themeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> themeSystem
        ThemeMode.LIGHT -> themeLight
        ThemeMode.DARK -> themeDark
    }

    fun timerFinishedBody(minutes: Int, title: String): String =
        timerFinishedBodyFormat.format(locale, minutes, title)

    fun pomodoroDoneBody(title: String): String =
        pomodoroDoneBodyFormat.format(locale, title)

    fun timeIsUp(title: String): String =
        timeIsUpFormat.format(locale, title)

    fun clearCompletedConfirmBody(count: Int): String =
        clearCompletedConfirmBodyFormat.format(locale, count)

    fun clearedCompletedSnackbar(count: Int): String =
        clearedCompletedSnackbarFormat.format(locale, count)

    fun versionLabel(version: String): String =
        versionLabelFormat.format(locale, version)

    fun formatDueLabel(key: String): String {
        if (key.isBlank()) return dueNone
        return when (key) {
            TaskRepository.dateKeyWithOffset(0) -> dueToday
            TaskRepository.dateKeyWithOffset(1) -> dueTomorrow
            else -> runCatching {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val out = SimpleDateFormat("d MMM", locale)
                val parsed = parser.parse(key)
                if (parsed != null) out.format(parsed) else key
            }.getOrDefault(key)
        }
    }

    fun formatReminderLabel(millis: Long?): String {
        if (millis == null || millis <= 0L) return ""
        return runCatching {
            val sdf = SimpleDateFormat("d MMM, HH:mm", locale)
            sdf.format(Date(millis))
        }.getOrDefault("")
    }
}

private val RuStrings = AppStrings(
    languageCode = "ru",
    appTitle = "GTD",
    noTasksYet = "Пока нет задач",
    completedFormat = "Выполнено %d из %d",
    searchContentDescription = "Поиск",
    settingsContentDescription = "Настройки",
    addTaskContentDescription = "Добавить задачу",
    searchPlaceholder = "Поиск по задачам, подзадачам или категориям",
    progressTitle = "Прогресс дня",
    filterAll = "Все",
    filterToday = "Сегодня",
    filterActive = "Активные",
    filterDone = "Готово",
    emptySearch = "Ничего не найдено",
    emptyList = "В этом списке пока пусто.\nНажмите «+», чтобы добавить задачу.",
    priorityHigh = "Высокий",
    priorityMedium = "Средний",
    priorityLow = "Низкий",
    categoryWork = "Работа",
    categoryPersonal = "Личное",
    categoryStudy = "Учёба",
    categoryIdeas = "Идеи",
    dueToday = "Сегодня",
    dueTomorrow = "Завтра",
    duePlusThreeDays = "+3 дня",
    dueNone = "Без срока",
    reminderNone = "Без",
    reminderPlus1h = "+1 ч",
    reminderPlus3h = "+3 ч",
    reminderTomorrow9 = "Завтра 9:00",
    reminderPrefix = "Уведомление",
    subtasksBadgeFormat = "Подзадачи %d/%d",
    markDoneContentDescription = "Отметить выполненной",
    showSubtasksContentDescription = "Показать подзадачи",
    timerContentDescription = "Запустить таймер Помодоро",
    deleteContentDescription = "Удалить",
    taskDeleted = "Задача удалена",
    undo = "Вернуть",
    pomodoroFocus = "Фокус (Помодоро)",
    pomodoroPaused = "Пауза",
    addFiveMinutes = "+5 мин",
    minusFiveMinutes = "-5 мин",
    pause = "Пауза",
    resume = "Продолжить",
    stop = "Остановить",
    timerFinishedTitle = "Таймер завершён",
    timerFinishedBodyFormat = "%d мин по задаче «%s» закончились",
    pomodoroDoneTitle = "Помодоро завершён!",
    pomodoroDoneBodyFormat = "Фокус-сессия по задаче «%s» закончена",
    timeIsUpFormat = "Время вышло: «%s»",
    reminderNotificationTitle = "Напоминание о задаче",
    notificationChannelName = "Напоминания и таймер",
    notificationChannelDescription = "Уведомления о задачах и завершении таймера Помодоро",
    newTaskTitle = "Новая задача",
    editTaskTitle = "Редактировать задачу",
    titleLabel = "Название",
    noteLabel = "Заметка (необязательно)",
    priorityLabel = "Приоритет",
    categoryLabel = "Категория",
    dueLabel = "Срок",
    reminderLabel = "Напоминание (уведомление)",
    subtasksLabel = "Подзадачи",
    addSubtaskPlaceholder = "Добавить подзадачу",
    addSubtaskContentDescription = "Добавить подзадачу",
    removeSubtaskContentDescription = "Убрать подзадачу",
    save = "Сохранить",
    cancel = "Отмена",
    settingsTitle = "Настройки",
    backContentDescription = "Назад",
    sectionLanguage = "Язык",
    sectionAppearance = "Тема оформления",
    themeSystem = "Системная",
    themeLight = "Светлая",
    themeDark = "Тёмная",
    sectionPomodoro = "Таймер Помодоро",
    pomodoroDurationHint = "Длительность фокус-сессии по умолчанию",
    minutesShortFormat = "%d мин",
    sectionNotifications = "Уведомления",
    enableReminders = "Напоминания и уведомления",
    enableRemindersSubtitle = "Получать сигналы о сроках задач и таймере",
    testNotification = "Проверить уведомление",
    testNotificationTitle = "Проверка уведомлений",
    testNotificationBody = "Напоминания планировщика работают корректно!",
    testNotificationSent = "Тестовое уведомление отправлено",
    notificationsDisabledHint = "Уведомления отключены в настройках",
    sectionDefaults = "Задачи по умолчанию",
    defaultPriorityLabel = "Приоритет новых задач",
    defaultCategoryLabel = "Категория новых задач",
    showProgressCardLabel = "Показывать «Прогресс дня»",
    showProgressCardSubtitle = "Карточка с процентом выполнения на главном экране",
    sectionData = "Данные",
    clearCompleted = "Очистить выполненные задачи",
    clearCompletedConfirmTitle = "Очистить выполненные?",
    clearCompletedConfirmBodyFormat = "Будут удалены выполненные задачи (%d шт.).",
    clearCompletedAction = "Удалить",
    clearedCompletedSnackbarFormat = "Удалено выполненных задач: %d",
    noCompletedTasks = "Выполненных задач нет",
    resetSettings = "Сбросить настройки",
    settingsResetDone = "Настройки сброшены",
    versionLabelFormat = "Версия %s",
    sectionCategories = "Категории",
    newCategoryPlaceholder = "Новая категория",
    addCategoryContentDescription = "Добавить категорию",
    removeCategoryContentDescription = "Удалить категорию",
    builtInCategoriesHint = "Встроенные категории переводятся автоматически вместе с языком приложения.",
    customCategoriesEmptyHint = "Своих категорий пока нет — добавьте первую ниже.",
    categoryExistsError = "Такая категория уже существует",
    moveUpContentDescription = "Поднять задачу выше",
    moveDownContentDescription = "Опустить задачу ниже",
    notificationSoundLabel = "Звук уведомления",
    soundDefault = "Обычный",
    soundAlarm = "Будильник",
    soundRingtone = "Мелодия",
    soundSilent = "Без звука",
    pickCustomSound = "Выбрать звук на телефоне"
)

private val EnStrings = AppStrings(
    languageCode = "en",
    appTitle = "GTD",
    noTasksYet = "No tasks yet",
    completedFormat = "%d of %d completed",
    searchContentDescription = "Search",
    settingsContentDescription = "Settings",
    addTaskContentDescription = "Add task",
    searchPlaceholder = "Search tasks, subtasks, or categories",
    progressTitle = "Daily progress",
    filterAll = "All",
    filterToday = "Today",
    filterActive = "Active",
    filterDone = "Done",
    emptySearch = "Nothing found",
    emptyList = "This list is empty.\nTap \"+\" to add a task.",
    priorityHigh = "High",
    priorityMedium = "Medium",
    priorityLow = "Low",
    categoryWork = "Work",
    categoryPersonal = "Personal",
    categoryStudy = "Study",
    categoryIdeas = "Ideas",
    dueToday = "Today",
    dueTomorrow = "Tomorrow",
    duePlusThreeDays = "+3 days",
    dueNone = "No due date",
    reminderNone = "None",
    reminderPlus1h = "+1 h",
    reminderPlus3h = "+3 h",
    reminderTomorrow9 = "Tomorrow 9:00",
    reminderPrefix = "Reminder",
    subtasksBadgeFormat = "Subtasks %d/%d",
    markDoneContentDescription = "Mark as done",
    showSubtasksContentDescription = "Show subtasks",
    timerContentDescription = "Start Pomodoro timer",
    deleteContentDescription = "Delete",
    taskDeleted = "Task deleted",
    undo = "Undo",
    pomodoroFocus = "Focus (Pomodoro)",
    pomodoroPaused = "Paused",
    addFiveMinutes = "+5 min",
    minusFiveMinutes = "-5 min",
    pause = "Pause",
    resume = "Resume",
    stop = "Stop",
    timerFinishedTitle = "Timer finished",
    timerFinishedBodyFormat = "%d min on \"%s\" ended",
    pomodoroDoneTitle = "Pomodoro complete!",
    pomodoroDoneBodyFormat = "Focus session for \"%s\" finished",
    timeIsUpFormat = "Time is up: \"%s\"",
    reminderNotificationTitle = "Task reminder",
    notificationChannelName = "Reminders & Timer",
    notificationChannelDescription = "Notifications for task reminders and Pomodoro timer",
    newTaskTitle = "New task",
    editTaskTitle = "Edit task",
    titleLabel = "Title",
    noteLabel = "Note (optional)",
    priorityLabel = "Priority",
    categoryLabel = "Category",
    dueLabel = "Due date",
    reminderLabel = "Reminder (notification)",
    subtasksLabel = "Subtasks",
    addSubtaskPlaceholder = "Add subtask",
    addSubtaskContentDescription = "Add subtask",
    removeSubtaskContentDescription = "Remove subtask",
    save = "Save",
    cancel = "Cancel",
    settingsTitle = "Settings",
    backContentDescription = "Back",
    sectionLanguage = "Language",
    sectionAppearance = "Appearance",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    sectionPomodoro = "Pomodoro timer",
    pomodoroDurationHint = "Default focus session duration",
    minutesShortFormat = "%d min",
    sectionNotifications = "Notifications",
    enableReminders = "Reminders & notifications",
    enableRemindersSubtitle = "Receive alerts for due tasks and timers",
    testNotification = "Send test notification",
    testNotificationTitle = "Notification test",
    testNotificationBody = "Task Planner notifications are working!",
    testNotificationSent = "Test notification sent",
    notificationsDisabledHint = "Notifications are disabled in settings",
    sectionDefaults = "Task defaults",
    defaultPriorityLabel = "Default priority",
    defaultCategoryLabel = "Default category",
    showProgressCardLabel = "Show \"Daily progress\"",
    showProgressCardSubtitle = "Completion percentage card on the home screen",
    sectionData = "Data",
    clearCompleted = "Clear completed tasks",
    clearCompletedConfirmTitle = "Clear completed?",
    clearCompletedConfirmBodyFormat = "This will delete %d completed task(s).",
    clearCompletedAction = "Delete",
    clearedCompletedSnackbarFormat = "Deleted completed tasks: %d",
    noCompletedTasks = "No completed tasks",
    resetSettings = "Reset settings",
    settingsResetDone = "Settings reset to defaults",
    versionLabelFormat = "Version %s",
    sectionCategories = "Categories",
    newCategoryPlaceholder = "New category",
    addCategoryContentDescription = "Add category",
    removeCategoryContentDescription = "Remove category",
    builtInCategoriesHint = "Built-in categories translate automatically when you switch language.",
    customCategoriesEmptyHint = "No custom categories yet — add your first one below.",
    categoryExistsError = "This category already exists",
    moveUpContentDescription = "Move task up",
    moveDownContentDescription = "Move task down",
    notificationSoundLabel = "Notification sound",
    soundDefault = "Default",
    soundAlarm = "Alarm",
    soundRingtone = "Ringtone",
    soundSilent = "Silent",
    pickCustomSound = "Choose phone sound"
)

private val EsStrings = AppStrings(
    languageCode = "es",
    appTitle = "GTD",
    noTasksYet = "Aún no hay tareas",
    completedFormat = "%d de %d completadas",
    searchContentDescription = "Buscar",
    settingsContentDescription = "Ajustes",
    addTaskContentDescription = "Añadir tarea",
    searchPlaceholder = "Buscar tareas, subtareas o categorías",
    progressTitle = "Progreso del día",
    filterAll = "Todas",
    filterToday = "Hoy",
    filterActive = "Activas",
    filterDone = "Listas",
    emptySearch = "No se encontró nada",
    emptyList = "Esta lista está vacía.\nPulsa «+» para añadir una tarea.",
    priorityHigh = "Alta",
    priorityMedium = "Media",
    priorityLow = "Baja",
    categoryWork = "Trabajo",
    categoryPersonal = "Personal",
    categoryStudy = "Estudio",
    categoryIdeas = "Ideas",
    dueToday = "Hoy",
    dueTomorrow = "Mañana",
    duePlusThreeDays = "+3 días",
    dueNone = "Sin fecha",
    reminderNone = "Sin",
    reminderPlus1h = "+1 h",
    reminderPlus3h = "+3 h",
    reminderTomorrow9 = "Mañana 9:00",
    reminderPrefix = "Recordatorio",
    subtasksBadgeFormat = "Subtareas %d/%d",
    markDoneContentDescription = "Marcar como completada",
    showSubtasksContentDescription = "Mostrar subtareas",
    timerContentDescription = "Iniciar temporizador Pomodoro",
    deleteContentDescription = "Eliminar",
    taskDeleted = "Tarea eliminada",
    undo = "Deshacer",
    pomodoroFocus = "Enfoque (Pomodoro)",
    pomodoroPaused = "Pausa",
    addFiveMinutes = "+5 min",
    minusFiveMinutes = "-5 min",
    pause = "Pausa",
    resume = "Reanudar",
    stop = "Detener",
    timerFinishedTitle = "Temporizador finalizado",
    timerFinishedBodyFormat = "%d min en «%s» terminaron",
    pomodoroDoneTitle = "¡Pomodoro completado!",
    pomodoroDoneBodyFormat = "La sesión de enfoque en «%s» ha terminado",
    timeIsUpFormat = "Se acabó el tiempo: «%s»",
    reminderNotificationTitle = "Recordatorio de tarea",
    notificationChannelName = "Recordatorios y temporizador",
    notificationChannelDescription = "Notificaciones de tareas y temporizador Pomodoro",
    newTaskTitle = "Nueva tarea",
    editTaskTitle = "Editar tarea",
    titleLabel = "Título",
    noteLabel = "Nota (opcional)",
    priorityLabel = "Prioridad",
    categoryLabel = "Categoría",
    dueLabel = "Fecha límite",
    reminderLabel = "Recordatorio (notificación)",
    subtasksLabel = "Subtareas",
    addSubtaskPlaceholder = "Añadir subtarea",
    addSubtaskContentDescription = "Añadir subtarea",
    removeSubtaskContentDescription = "Quitar subtarea",
    save = "Guardar",
    cancel = "Cancelar",
    settingsTitle = "Ajustes",
    backContentDescription = "Atrás",
    sectionLanguage = "Idioma",
    sectionAppearance = "Tema",
    themeSystem = "Sistema",
    themeLight = "Claro",
    themeDark = "Oscuro",
    sectionPomodoro = "Temporizador Pomodoro",
    pomodoroDurationHint = "Duración predeterminada de la sesión",
    minutesShortFormat = "%d min",
    sectionNotifications = "Notificaciones",
    enableReminders = "Recordatorios y notificaciones",
    enableRemindersSubtitle = "Recibir avisos de tareas y temporizador",
    testNotification = "Probar notificación",
    testNotificationTitle = "Prueba de notificación",
    testNotificationBody = "¡Las notificaciones del planificador funcionan!",
    testNotificationSent = "Notificación de prueba enviada",
    notificationsDisabledHint = "Las notificaciones están desactivadas",
    sectionDefaults = "Valores predeterminados",
    defaultPriorityLabel = "Prioridad por defecto",
    defaultCategoryLabel = "Categoría por defecto",
    showProgressCardLabel = "Mostrar «Progreso del día»",
    showProgressCardSubtitle = "Tarjeta con el porcentaje en la pantalla principal",
    sectionData = "Datos",
    clearCompleted = "Borrar tareas completadas",
    clearCompletedConfirmTitle = "¿Borrar completadas?",
    clearCompletedConfirmBodyFormat = "Se eliminarán %d tarea(s) completada(s).",
    clearCompletedAction = "Eliminar",
    clearedCompletedSnackbarFormat = "Tareas completadas eliminadas: %d",
    noCompletedTasks = "No hay tareas completadas",
    resetSettings = "Restablecer ajustes",
    settingsResetDone = "Ajustes restablecidos",
    versionLabelFormat = "Versión %s",
    sectionCategories = "Categorías",
    newCategoryPlaceholder = "Nueva categoría",
    addCategoryContentDescription = "Añadir categoría",
    removeCategoryContentDescription = "Eliminar categoría",
    builtInCategoriesHint = "Las categorías integradas se traducen automáticamente al cambiar de idioma.",
    customCategoriesEmptyHint = "Aún no hay categorías propias: añade la primera abajo.",
    categoryExistsError = "Esta categoría ya existe",
    moveUpContentDescription = "Subir tarea",
    moveDownContentDescription = "Bajar tarea",
    notificationSoundLabel = "Sonido de notificación",
    soundDefault = "Normal",
    soundAlarm = "Alarma",
    soundRingtone = "Tono",
    soundSilent = "Silencio",
    pickCustomSound = "Elegir sonido del teléfono"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.RU -> RuStrings
    AppLanguage.EN -> EnStrings
    AppLanguage.ES -> EsStrings
}
