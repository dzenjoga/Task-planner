package com.example.taskplanner.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.taskplanner.data.SubTask
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskItem
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.data.TaskRepository
import com.example.taskplanner.notifications.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val POMODORO_DEFAULT_SECONDS = 30 * 60
private const val POMODORO_ALARM_KEY = "pomodoro_focus_timer"

private enum class TaskFilter(val label: String) {
    ALL("Все"),
    TODAY("Сегодня"),
    ACTIVE("Активные"),
    DONE("Готово")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskPlannerApp() {
    val context = LocalContext.current
    val repository = remember { TaskRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotificationPermission() {
        NotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var tasks by remember { mutableStateOf(repository.loadTasks()) }
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var expandedTaskIds by remember { mutableStateOf(setOf<String>()) }

    // 30-minute Pomodoro state
    var timerTaskId by remember { mutableStateOf<String?>(null) }
    var timerTaskTitle by remember { mutableStateOf("") }
    var timerTotalSeconds by remember { mutableIntStateOf(POMODORO_DEFAULT_SECONDS) }
    var timerRemainingSeconds by remember { mutableIntStateOf(POMODORO_DEFAULT_SECONDS) }
    var timerRunning by remember { mutableStateOf(false) }

    fun updateTasks(newList: List<TaskItem>) {
        tasks = newList
        repository.saveTasks(newList)
    }

    fun startPomodoroFor(task: TaskItem) {
        ensureNotificationPermission()
        if (timerTaskId == task.id) {
            timerRunning = !timerRunning
            if (timerRunning) {
                NotificationHelper.scheduleAlarm(
                    context = context,
                    taskId = POMODORO_ALARM_KEY,
                    title = "Таймер завершён",
                    body = "30 минут по задаче «${task.title}» закончились",
                    triggerAtMillis = System.currentTimeMillis() + timerRemainingSeconds * 1000L
                )
            } else {
                NotificationHelper.cancelAlarm(context, POMODORO_ALARM_KEY)
            }
        } else {
            timerTaskId = task.id
            timerTaskTitle = task.title
            timerTotalSeconds = POMODORO_DEFAULT_SECONDS
            timerRemainingSeconds = POMODORO_DEFAULT_SECONDS
            timerRunning = true
            NotificationHelper.scheduleAlarm(
                context = context,
                taskId = POMODORO_ALARM_KEY,
                title = "Таймер завершён",
                body = "30 минут по задаче «${task.title}» закончились",
                triggerAtMillis = System.currentTimeMillis() + POMODORO_DEFAULT_SECONDS * 1000L
            )
        }
    }

    fun stopPomodoro() {
        timerRunning = false
        timerTaskId = null
        timerTaskTitle = ""
        timerRemainingSeconds = POMODORO_DEFAULT_SECONDS
        timerTotalSeconds = POMODORO_DEFAULT_SECONDS
        NotificationHelper.cancelAlarm(context, POMODORO_ALARM_KEY)
    }

    LaunchedEffect(timerRunning, timerTaskId) {
        while (timerRunning && timerTaskId != null && timerRemainingSeconds > 0) {
            delay(1000L)
            if (timerRunning) {
                timerRemainingSeconds -= 1
                if (timerRemainingSeconds <= 0) {
                    val finishedTitle = timerTaskTitle
                    timerRunning = false
                    NotificationHelper.cancelAlarm(context, POMODORO_ALARM_KEY)
                    NotificationHelper.showNotification(
                        context = context,
                        id = 2001,
                        title = "Помодоро завершён!",
                        body = "Фокус-сессия по задаче «$finishedTitle» закончена"
                    )
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Время вышло: «$finishedTitle»",
                            duration = SnackbarDuration.Long
                        )
                    }
                    timerTaskId = null
                    timerRemainingSeconds = POMODORO_DEFAULT_SECONDS
                }
            }
        }
    }

    val todayKey = remember { TaskRepository.dateKeyWithOffset(0) }
    val totalCount = tasks.size
    val doneCount = tasks.count { it.isDone }
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    val visibleTasks = remember(tasks, selectedFilter, searchQuery, todayKey) {
        val q = searchQuery.trim().lowercase()
        tasks
            .filter { task ->
                when (selectedFilter) {
                    TaskFilter.ALL -> true
                    TaskFilter.TODAY -> task.dueDateKey == todayKey
                    TaskFilter.ACTIVE -> !task.isDone
                    TaskFilter.DONE -> task.isDone
                }
            }
            .filter { task ->
                q.isEmpty() ||
                    task.title.lowercase().contains(q) ||
                    task.note.lowercase().contains(q) ||
                    task.category.label.lowercase().contains(q) ||
                    task.subTasks.any { it.title.lowercase().contains(q) }
            }
            .sortedWith(
                compareBy<TaskItem> { it.isDone }
                    .thenBy { it.priority.sortOrder }
                    .thenBy { if (it.dueDateKey.isBlank()) "9999-99-99" else it.dueDateKey }
                    .thenByDescending { it.createdAt }
            )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Планировщик", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (totalCount == 0) "Пока нет задач"
                            else "Выполнено $doneCount из $totalCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Поиск"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить задачу")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    placeholder = { Text("Поиск по задачам, подзадачам или категориям") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            AnimatedVisibility(visible = timerTaskId != null) {
                PomodoroBanner(
                    taskTitle = timerTaskTitle,
                    remainingSeconds = timerRemainingSeconds,
                    totalSeconds = timerTotalSeconds,
                    isRunning = timerRunning,
                    onTogglePause = {
                        val active = tasks.firstOrNull { it.id == timerTaskId }
                        if (active != null) startPomodoroFor(active)
                    },
                    onAddFiveMinutes = {
                        timerRemainingSeconds += 5 * 60
                        timerTotalSeconds += 5 * 60
                        if (timerRunning) {
                            NotificationHelper.scheduleAlarm(
                                context = context,
                                taskId = POMODORO_ALARM_KEY,
                                title = "Таймер завершён",
                                body = "Фокус-сессия по задаче «$timerTaskTitle» закончена",
                                triggerAtMillis = System.currentTimeMillis() + timerRemainingSeconds * 1000L
                            )
                        }
                    },
                    onStop = { stopPomodoro() }
                )
            }

            if (totalCount > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Прогресс дня",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (visibleTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "Ничего не найдено"
                        else "В этом списке пока пусто.\nНажмите «+», чтобы добавить задачу.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleTasks, key = { it.id }) { task ->
                        val isExpanded = expandedTaskIds.contains(task.id)
                        val isTimerActive = timerTaskId == task.id
                        TaskCard(
                            task = task,
                            isExpanded = isExpanded,
                            isTimerActive = isTimerActive,
                            timerRunning = isTimerActive && timerRunning,
                            timerRemainingSeconds = if (isTimerActive) timerRemainingSeconds else POMODORO_DEFAULT_SECONDS,
                            onToggle = {
                                val nextDone = !task.isDone
                                if (nextDone) NotificationHelper.cancelAlarm(context, task.id)
                                updateTasks(
                                    tasks.map {
                                        if (it.id == task.id) it.copy(isDone = nextDone) else it
                                    }
                                )
                            },
                            onToggleExpand = {
                                expandedTaskIds = if (isExpanded) expandedTaskIds - task.id
                                else expandedTaskIds + task.id
                            },
                            onToggleSubTask = { subId ->
                                updateTasks(
                                    tasks.map { item ->
                                        if (item.id == task.id) {
                                            item.copy(
                                                subTasks = item.subTasks.map { sub ->
                                                    if (sub.id == subId) sub.copy(isDone = !sub.isDone) else sub
                                                }
                                            )
                                        } else item
                                    }
                                )
                            },
                            onTimerClick = { startPomodoroFor(task) },
                            onClick = {
                                editingTask = task
                                showEditor = true
                            },
                            onDelete = {
                                val deleted = task
                                NotificationHelper.cancelAlarm(context, task.id)
                                if (timerTaskId == task.id) stopPomodoro()
                                updateTasks(tasks.filterNot { it.id == task.id })
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Задача удалена",
                                        actionLabel = "Вернуть",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        updateTasks(tasks + deleted)
                                        val rem = deleted.reminderAtMillis
                                        if (rem != null && rem > System.currentTimeMillis()) {
                                            NotificationHelper.scheduleAlarm(
                                                context,
                                                deleted.id,
                                                "Напоминание о задаче",
                                                deleted.title,
                                                rem
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            initial = editingTask,
            onDismiss = { showEditor = false },
            onSave = { title, note, priority, category, dueDateKey, reminderAtMillis, subTasks ->
                val cleanTitle = title.trim()
                if (cleanTitle.isNotEmpty()) {
                    if (reminderAtMillis != null && reminderAtMillis > System.currentTimeMillis()) {
                        ensureNotificationPermission()
                    }
                    val current = editingTask
                    val savedTask = if (current == null) {
                        TaskItem(
                            title = cleanTitle,
                            note = note.trim(),
                            priority = priority,
                            category = category,
                            dueDateKey = dueDateKey,
                            reminderAtMillis = reminderAtMillis,
                            subTasks = subTasks
                        )
                    } else {
                        current.copy(
                            title = cleanTitle,
                            note = note.trim(),
                            priority = priority,
                            category = category,
                            dueDateKey = dueDateKey,
                            reminderAtMillis = reminderAtMillis,
                            subTasks = subTasks
                        )
                    }
                    val updated = if (current == null) {
                        tasks + savedTask
                    } else {
                        tasks.map { if (it.id == current.id) savedTask else it }
                    }
                    updateTasks(updated)
                    if (savedTask.reminderAtMillis != null && !savedTask.isDone) {
                        NotificationHelper.scheduleAlarm(
                            context = context,
                            taskId = savedTask.id,
                            title = "Напоминание о задаче",
                            body = savedTask.title,
                            triggerAtMillis = savedTask.reminderAtMillis
                        )
                    } else {
                        NotificationHelper.cancelAlarm(context, savedTask.id)
                    }
                }
                showEditor = false
            }
        )
    }
}

private fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
private fun PomodoroBanner(
    taskTitle: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onStop: () -> Unit
) {
    val ratio = if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRunning) "Фокус (Помодоро)" else "Пауза",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = taskTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatTimer(remainingSeconds),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onAddFiveMinutes) {
                    Text("+5 мин")
                }
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isRunning) "Пауза" else "Продолжить"
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Остановить"
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskItem,
    isExpanded: Boolean,
    isTimerActive: Boolean,
    timerRunning: Boolean,
    timerRemainingSeconds: Int,
    onToggle: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleSubTask: (String) -> Unit,
    onTimerClick: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (task.priority) {
        TaskPriority.HIGH -> Color(0xFFDC2626)
        TaskPriority.MEDIUM -> Color(0xFFD97706)
        TaskPriority.LOW -> Color(0xFF16A34A)
    }
    val subDone = task.subTasks.count { it.isDone }
    val subTotal = task.subTasks.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (task.isDone) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = "Отметить выполненной",
                        tint = if (task.isDone) MaterialTheme.colorScheme.primary else priorityColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagPill(text = task.category.label)
                        TagPill(text = task.priority.label, dotColor = priorityColor)
                        if (task.dueDateKey.isNotBlank()) {
                            TagPill(text = TaskRepository.formatDueLabel(task.dueDateKey))
                        }
                        if (task.reminderAtMillis != null && task.reminderAtMillis > 0L) {
                            TagPill(
                                text = TaskRepository.formatReminderLabel(task.reminderAtMillis),
                                showBell = true
                            )
                        }
                        if (subTotal > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable(onClick = onToggleExpand)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Подзадачи $subDone/$subTotal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Показать подзадачи",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        if (isTimerActive) {
                            TagPill(
                                text = "${if (timerRunning) "⏱" else "⏸"} ${formatTimer(timerRemainingSeconds)}"
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onTimerClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isTimerActive) Icons.Filled.Timer else Icons.Outlined.Timer,
                        contentDescription = "Таймер 30 минут",
                        tint = if (isTimerActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded && subTotal > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 38.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    task.subTasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleSubTask(sub.id) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (sub.isDone) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (sub.isDone) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (sub.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    dotColor: Color? = null,
    showBell: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            if (showBell) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TaskEditorDialog(
    initial: TaskItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskPriority, TaskCategory, String, Long?, List<SubTask>) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var priority by remember(initial) { mutableStateOf(initial?.priority ?: TaskPriority.MEDIUM) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: TaskCategory.PERSONAL) }
    var dueDateKey by remember(initial) { mutableStateOf(initial?.dueDateKey ?: TaskRepository.dateKeyWithOffset(0)) }
    var reminderAtMillis by remember(initial) { mutableStateOf(initial?.reminderAtMillis) }
    var subTasks by remember(initial) { mutableStateOf(initial?.subTasks.orEmpty()) }
    var newSubTaskTitle by remember { mutableStateOf("") }

    val dueOptions = remember {
        listOf(
            "Сегодня" to TaskRepository.dateKeyWithOffset(0),
            "Завтра" to TaskRepository.dateKeyWithOffset(1),
            "+3 дня" to TaskRepository.dateKeyWithOffset(3),
            "Без срока" to ""
        )
    }

    val reminderOptions = remember {
        val now = System.currentTimeMillis()
        listOf(
            "Без" to null,
            "+1 ч" to (now + 60L * 60L * 1000L),
            "+3 ч" to (now + 3L * 60L * 60L * 1000L),
            "Завтра 9:00" to TaskRepository.tomorrowAtNineMillis()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Новая задача" else "Редактировать задачу")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка (необязательно)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Приоритет", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                Text("Категория", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label) }
                        )
                    }
                }
                Text("Срок", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dueOptions.forEach { (label, key) ->
                        FilterChip(
                            selected = dueDateKey == key,
                            onClick = { dueDateKey = key },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Напоминание (уведомление)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reminderOptions.forEach { (label, millis) ->
                        FilterChip(
                            selected = reminderAtMillis == millis,
                            onClick = { reminderAtMillis = millis },
                            label = { Text(label) }
                        )
                    }
                }
                if (reminderAtMillis != null) {
                    Text(
                        text = "Уведомление: ${TaskRepository.formatReminderLabel(reminderAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text("Подзадачи", style = MaterialTheme.typography.labelMedium)
                subTasks.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "• ${sub.title}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { subTasks = subTasks.filterNot { it.id == sub.id } },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Убрать подзадачу",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newSubTaskTitle,
                        onValueChange = { newSubTaskTitle = it },
                        placeholder = { Text("Добавить подзадачу") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = newSubTaskTitle.trim()
                            if (clean.isNotEmpty()) {
                                subTasks = subTasks + SubTask(title = clean)
                                newSubTaskTitle = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить подзадачу")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalSubTasks = if (newSubTaskTitle.trim().isNotEmpty()) {
                        subTasks + SubTask(title = newSubTaskTitle.trim())
                    } else subTasks
                    onSave(title, note, priority, category, dueDateKey, reminderAtMillis, finalSubTasks)
                },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
