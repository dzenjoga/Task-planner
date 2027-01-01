package com.example.taskplanner.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.taskplanner.ai.GeminiApiClient
import com.example.taskplanner.ai.GeminiChatMessage
import com.example.taskplanner.ai.GeminiPromptBuilder
import com.example.taskplanner.ai.GeminiTaskExecutor
import com.example.taskplanner.data.AppSettings
import com.example.taskplanner.data.SubTask
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskItem
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.data.TaskRepository
import com.example.taskplanner.i18n.AppStrings
import com.example.taskplanner.i18n.stringsFor
import com.example.taskplanner.notifications.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val POMODORO_ALARM_KEY = "pomodoro_focus_timer"

private enum class TaskFilter {
    ALL,
    TODAY,
    ACTIVE,
    DONE,
    HIGH_PRIORITY;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAll
        TODAY -> strings.filterToday
        ACTIVE -> strings.filterActive
        DONE -> strings.filterDone
        HIGH_PRIORITY -> strings.filterHighPriority
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskPlannerApp(
    settings: AppSettings = AppSettings(),
    onSettingsChange: (AppSettings) -> Unit = {},
    onResetSettings: () -> AppSettings = { AppSettings() }
) {
    val context = LocalContext.current
    val repository = remember { TaskRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val defaultPomodoroSeconds = settings.pomodoroMinutes * 60

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotificationPermission(currentSettings: AppSettings = settings) {
        NotificationHelper.ensureChannel(
            context = context,
            channelName = strings.notificationChannelName,
            channelDescription = strings.notificationChannelDescription,
            sound = currentSettings.notificationSound,
            customSoundUri = currentSettings.notificationSoundUri
        )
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
    var selectedFilters by remember { mutableStateOf(setOf<TaskFilter>()) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var prefillTitle by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var aiMessages by remember { mutableStateOf<List<GeminiChatMessage>>(emptyList()) }
    var aiLoading by remember { mutableStateOf(false) }
    var aiLastInteractionId by remember { mutableStateOf<String?>(null) }
    var aiUndoSnapshot by remember { mutableStateOf<Pair<List<TaskItem>, List<String>>?>(null) }
    var expandedTaskIds by remember { mutableStateOf(setOf<String>()) }

    val voiceTaskLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                val capitalized = spoken.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                }
                editingTask = null
                prefillTitle = capitalized
                showEditor = true
            }
        }
    }

    fun launchVoiceInput() {
        val localeTag = when (settings.language.code) {
            "en" -> "en-US"
            "es" -> "es-ES"
            else -> "ru-RU"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceInputPrompt)
        }
        runCatching {
            voiceTaskLauncher.launch(intent)
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = strings.voiceInputUnavailable,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    fun toggleFilter(filter: TaskFilter) {
        selectedFilters = when (filter) {
            TaskFilter.ALL -> emptySet()
            TaskFilter.ACTIVE -> if (TaskFilter.ACTIVE in selectedFilters) {
                selectedFilters - TaskFilter.ACTIVE
            } else {
                (selectedFilters - TaskFilter.DONE) + TaskFilter.ACTIVE
            }
            TaskFilter.DONE -> if (TaskFilter.DONE in selectedFilters) {
                selectedFilters - TaskFilter.DONE
            } else {
                (selectedFilters - TaskFilter.ACTIVE) + TaskFilter.DONE
            }
            else -> if (filter in selectedFilters) {
                selectedFilters - filter
            } else {
                selectedFilters + filter
            }
        }
    }

    // Pomodoro state
    var timerTaskId by remember { mutableStateOf<String?>(null) }
    var timerTaskTitle by remember { mutableStateOf("") }
    var timerTotalSeconds by remember { mutableIntStateOf(defaultPomodoroSeconds) }
    var timerRemainingSeconds by remember { mutableIntStateOf(defaultPomodoroSeconds) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(defaultPomodoroSeconds) {
        if (timerTaskId == null && !timerRunning) {
            timerTotalSeconds = defaultPomodoroSeconds
            timerRemainingSeconds = defaultPomodoroSeconds
        }
    }

    LaunchedEffect(settings.language, settings.notificationSound, settings.notificationSoundUri) {
        NotificationHelper.ensureChannel(
            context = context,
            channelName = strings.notificationChannelName,
            channelDescription = strings.notificationChannelDescription,
            sound = settings.notificationSound,
            customSoundUri = settings.notificationSoundUri
        )
    }

    fun updateTasks(newList: List<TaskItem>) {
        tasks = newList
        repository.saveTasks(newList)
    }

    fun moveTask(taskId: String, delta: Int, groupTasks: List<TaskItem>) {
        val currentIdx = groupTasks.indexOfFirst { it.id == taskId }
        val targetIdx = currentIdx + delta
        if (currentIdx == -1 || targetIdx !in groupTasks.indices) return
        val mutableGroup = groupTasks.toMutableList()
        val moved = mutableGroup.removeAt(currentIdx)
        mutableGroup.add(targetIdx, moved)
        val sortedAll = tasks.sortedWith(
            compareBy<TaskItem> { it.isDone }
                .thenBy { it.sortOrder }
                .thenByDescending { it.createdAt }
        )
        val groupIds = groupTasks.map { it.id }.toSet()
        val orderMap = mutableMapOf<String, Int>()
        var groupCursor = 0
        sortedAll.forEachIndexed { idx, item ->
            if (item.id in groupIds) {
                orderMap[mutableGroup[groupCursor].id] = idx
                groupCursor += 1
            } else {
                orderMap[item.id] = idx
            }
        }
        updateTasks(tasks.map { it.copy(sortOrder = orderMap[it.id] ?: it.sortOrder) })
    }

    fun categoryExists(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return true
        val builtInMatch = TaskCategory.entries.any {
            it.label.equals(clean, ignoreCase = true) ||
                strings.categoryLabel(it).equals(clean, ignoreCase = true)
        }
        val customMatch = settings.customCategories.any { it.equals(clean, ignoreCase = true) }
        return builtInMatch || customMatch
    }

    fun addCustomCategory(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty() || categoryExists(clean)) return false
        onSettingsChange(settings.copy(customCategories = settings.customCategories + clean))
        return true
    }

    fun removeCustomCategory(name: String) {
        val nextCategories = settings.customCategories.filterNot { it.equals(name, ignoreCase = true) }
        val nextDefaultCustom = if (settings.defaultCustomCategory.equals(name, ignoreCase = true)) {
            ""
        } else {
            settings.defaultCustomCategory
        }
        onSettingsChange(
            settings.copy(
                customCategories = nextCategories,
                defaultCustomCategory = nextDefaultCustom
            )
        )
        val hasAffected = tasks.any { it.customCategoryName.equals(name, ignoreCase = true) }
        if (hasAffected) {
            updateTasks(
                tasks.map { task ->
                    if (task.customCategoryName.equals(name, ignoreCase = true)) {
                        task.copy(customCategoryName = "", category = TaskCategory.PERSONAL)
                    } else {
                        task
                    }
                }
            )
        }
    }

    fun syncAllAlarms(currentSettings: AppSettings, currentStrings: AppStrings, currentTasks: List<TaskItem>) {
        val now = System.currentTimeMillis()
        if (!currentSettings.notificationsEnabled) {
            currentTasks.forEach { NotificationHelper.cancelAlarm(context, it.id) }
            NotificationHelper.cancelAlarm(context, POMODORO_ALARM_KEY)
        } else {
            ensureNotificationPermission(currentSettings)
            currentTasks.forEach { task ->
                val rem = task.reminderAtMillis
                if (!task.isDone && rem != null && rem > now) {
                    NotificationHelper.scheduleAlarm(
                        context = context,
                        taskId = task.id,
                        title = currentStrings.reminderNotificationTitle,
                        body = task.title,
                        triggerAtMillis = rem,
                        sound = currentSettings.notificationSound,
                        customSoundUri = currentSettings.notificationSoundUri
                    )
                }
            }
            if (timerRunning && timerTaskId != null && timerRemainingSeconds > 0) {
                NotificationHelper.scheduleAlarm(
                    context = context,
                    taskId = POMODORO_ALARM_KEY,
                    title = currentStrings.timerFinishedTitle,
                    body = currentStrings.timerFinishedBody(currentSettings.pomodoroMinutes, timerTaskTitle),
                    triggerAtMillis = now + timerRemainingSeconds * 1000L,
                    sound = currentSettings.notificationSound,
                    customSoundUri = currentSettings.notificationSoundUri
                )
            }
        }
    }

    fun startPomodoroFor(task: TaskItem) {
        if (task.isDone) return
        if (settings.notificationsEnabled) {
            ensureNotificationPermission()
        }
        if (timerTaskId == task.id) {
            timerRunning = !timerRunning
            if (timerRunning && settings.notificationsEnabled) {
                NotificationHelper.scheduleAlarm(
                    context = context,
                    taskId = POMODORO_ALARM_KEY,
                    title = strings.timerFinishedTitle,
                    body = strings.timerFinishedBody(settings.pomodoroMinutes, task.title),
                    triggerAtMillis = System.currentTimeMillis() + timerRemainingSeconds * 1000L,
                    sound = settings.notificationSound,
                    customSoundUri = settings.notificationSoundUri
                )
            } else {
                NotificationHelper.cancelAlarm(context, POMODORO_ALARM_KEY)
            }
        } else {
            timerTaskId = task.id
            timerTaskTitle = task.title
            timerTotalSeconds = defaultPomodoroSeconds
            timerRemainingSeconds = defaultPomodoroSeconds
            timerRunning = true
            if (settings.notificationsEnabled) {
                NotificationHelper.scheduleAlarm(
                    context = context,
                    taskId = POMODORO_ALARM_KEY,
                    title = strings.timerFinishedTitle,
                    body = strings.timerFinishedBody(settings.pomodoroMinutes, task.title),
                    triggerAtMillis = System.currentTimeMillis() + defaultPomodoroSeconds * 1000L,
                    sound = settings.notificationSound,
                    customSoundUri = settings.notificationSoundUri
                )
            }
        }
    }

    fun stopPomodoro() {
        timerRunning = false
        timerTaskId = null
        timerTaskTitle = ""
        timerRemainingSeconds = defaultPomodoroSeconds
        timerTotalSeconds = defaultPomodoroSeconds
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
                    if (settings.notificationsEnabled) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = 2001,
                            title = strings.pomodoroDoneTitle,
                            body = strings.pomodoroDoneBody(finishedTitle),
                            sound = settings.notificationSound,
                            customSoundUri = settings.notificationSoundUri
                        )
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = strings.timeIsUp(finishedTitle),
                            duration = SnackbarDuration.Long
                        )
                    }
                    timerTaskId = null
                    timerRemainingSeconds = defaultPomodoroSeconds
                }
            }
        }
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    if (showSettings) {
        val completedCount = tasks.count { it.isDone }
        SettingsScreen(
            settings = settings,
            strings = strings,
            completedCount = completedCount,
            snackbarHostState = snackbarHostState,
            onBack = { showSettings = false },
            onSettingsChange = { updated ->
                val alarmRelevantChanged =
                    updated.notificationsEnabled != settings.notificationsEnabled ||
                        updated.notificationSound != settings.notificationSound ||
                        updated.notificationSoundUri != settings.notificationSoundUri
                onSettingsChange(updated)
                if (alarmRelevantChanged) {
                    syncAllAlarms(updated, stringsFor(updated.language), tasks)
                }
            },
            onTestNotification = {
                ensureNotificationPermission()
                NotificationHelper.showNotification(
                    context = context,
                    id = 3001,
                    title = strings.testNotificationTitle,
                    body = strings.testNotificationBody,
                    sound = settings.notificationSound,
                    customSoundUri = settings.notificationSoundUri
                )
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = strings.testNotificationSent,
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onAddCategory = { addCustomCategory(it) },
            onRemoveCategory = { removeCustomCategory(it) },
            onClearCompleted = {
                val removed = tasks.filter { it.isDone }
                if (removed.isNotEmpty()) {
                    removed.forEach {
                        NotificationHelper.cancelAlarm(context, it.id)
                        if (timerTaskId == it.id) stopPomodoro()
                    }
                    updateTasks(tasks.filterNot { it.isDone })
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = strings.clearedCompletedSnackbar(removed.size),
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            },
            onResetSettings = {
                val defaults = onResetSettings()
                syncAllAlarms(defaults, stringsFor(defaults.language), tasks)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = stringsFor(defaults.language).settingsResetDone,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        )
        return
    }

    val todayKey = remember { TaskRepository.dateKeyWithOffset(0) }
    val totalCount = tasks.size
    val doneCount = tasks.count { it.isDone }
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    val visibleTasks = remember(tasks, selectedFilters, searchQuery, todayKey, strings) {
        val q = searchQuery.trim().lowercase()
        tasks
            .filter { task ->
                (TaskFilter.TODAY !in selectedFilters || task.dueDateKey == todayKey) &&
                    (TaskFilter.ACTIVE !in selectedFilters || !task.isDone) &&
                    (TaskFilter.DONE !in selectedFilters || task.isDone) &&
                    (TaskFilter.HIGH_PRIORITY !in selectedFilters || task.priority == TaskPriority.HIGH)
            }
            .filter { task ->
                q.isEmpty() ||
                    task.title.lowercase().contains(q) ||
                    task.note.lowercase().contains(q) ||
                    task.category.label.lowercase().contains(q) ||
                    strings.categoryLabel(task.category).lowercase().contains(q) ||
                    task.customCategoryName.lowercase().contains(q) ||
                    task.subTasks.any { it.title.lowercase().contains(q) }
            }
            .sortedWith(
                compareBy<TaskItem> { it.isDone }
                    .thenBy { it.sortOrder }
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
                        Text(strings.appTitle, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (totalCount == 0) strings.noTasksYet
                            else strings.completedSummary(doneCount, totalCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAiAssistant = true }) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = strings.aiOpenContentDescription,
                            tint = if (settings.geminiApiKey.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = strings.searchContentDescription
                        )
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.settingsContentDescription
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = { launchVoiceInput() },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = strings.voiceInputContentDescription
                    )
                }
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        prefillTitle = ""
                        showEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addTaskContentDescription)
                }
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
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            AnimatedVisibility(visible = timerTaskId != null) {
                PomodoroBanner(
                    strings = strings,
                    taskTitle = timerTaskTitle,
                    remainingSeconds = timerRemainingSeconds,
                    totalSeconds = timerTotalSeconds,
                    isRunning = timerRunning,
                    onTogglePause = {
                        val active = tasks.firstOrNull { it.id == timerTaskId }
                        if (active != null) startPomodoroFor(active)
                    },
                    onMinusFiveMinutes = {
                        val nextRem = (timerRemainingSeconds - 5 * 60).coerceAtLeast(60)
                        timerRemainingSeconds = nextRem
                        timerTotalSeconds = (timerTotalSeconds - 5 * 60).coerceAtLeast(nextRem)
                        if (timerRunning && settings.notificationsEnabled) {
                            NotificationHelper.scheduleAlarm(
                                context = context,
                                taskId = POMODORO_ALARM_KEY,
                                title = strings.timerFinishedTitle,
                                body = strings.pomodoroDoneBody(timerTaskTitle),
                                triggerAtMillis = System.currentTimeMillis() + timerRemainingSeconds * 1000L,
                                sound = settings.notificationSound,
                                customSoundUri = settings.notificationSoundUri
                            )
                        }
                    },
                    onAddFiveMinutes = {
                        timerRemainingSeconds += 5 * 60
                        timerTotalSeconds += 5 * 60
                        if (timerRunning && settings.notificationsEnabled) {
                            NotificationHelper.scheduleAlarm(
                                context = context,
                                taskId = POMODORO_ALARM_KEY,
                                title = strings.timerFinishedTitle,
                                body = strings.pomodoroDoneBody(timerTaskTitle),
                                triggerAtMillis = System.currentTimeMillis() + timerRemainingSeconds * 1000L,
                                sound = settings.notificationSound,
                                customSoundUri = settings.notificationSoundUri
                            )
                        }
                    },
                    onStop = { stopPomodoro() }
                )
            }

            if (totalCount > 0 && settings.showProgressCard) {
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
                                text = strings.progressTitle,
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

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskFilter.entries.forEach { filter ->
                    val isSelected = if (filter == TaskFilter.ALL) {
                        selectedFilters.isEmpty()
                    } else {
                        filter in selectedFilters
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { toggleFilter(filter) },
                        label = {
                            Text(
                                text = filter.label(strings),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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
                        text = if (searchQuery.isNotBlank()) strings.emptySearch
                        else strings.emptyList,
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
                    val activeVisible = visibleTasks.filterNot { it.isDone }
                    val doneVisible = visibleTasks.filter { it.isDone }
                    items(visibleTasks, key = { it.id }) { task ->
                        val isExpanded = expandedTaskIds.contains(task.id)
                        val isTimerActive = timerTaskId == task.id
                        val group = if (task.isDone) doneVisible else activeVisible
                        val idxInGroup = group.indexOfFirst { it.id == task.id }
                        val canMoveUp = idxInGroup > 0
                        val canMoveDown = idxInGroup in 0 until group.lastIndex
                        TaskCard(
                            task = task,
                            strings = strings,
                            isExpanded = isExpanded,
                            isTimerActive = isTimerActive,
                            timerRunning = isTimerActive && timerRunning,
                            timerRemainingSeconds = if (isTimerActive) timerRemainingSeconds else defaultPomodoroSeconds,
                            canMoveUp = canMoveUp,
                            canMoveDown = canMoveDown,
                            onMoveUp = { moveTask(task.id, -1, group) },
                            onMoveDown = { moveTask(task.id, +1, group) },
                            onToggle = {
                                val nextDone = !task.isDone
                                if (nextDone) {
                                    NotificationHelper.cancelAlarm(context, task.id)
                                    if (timerTaskId == task.id) stopPomodoro()
                                }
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
                                        message = strings.taskDeleted,
                                        actionLabel = strings.undo,
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        updateTasks(tasks + deleted)
                                        val rem = deleted.reminderAtMillis
                                        if (settings.notificationsEnabled && rem != null && rem > System.currentTimeMillis()) {
                                            NotificationHelper.scheduleAlarm(
                                                context,
                                                deleted.id,
                                                strings.reminderNotificationTitle,
                                                deleted.title,
                                                rem,
                                                settings.notificationSound,
                                                settings.notificationSoundUri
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
            initialTitleOverride = prefillTitle,
            strings = strings,
            languageCode = settings.language.code,
            customCategories = settings.customCategories,
            defaultPriority = settings.defaultPriority,
            defaultCategory = settings.defaultCategory,
            defaultCustomCategory = settings.defaultCustomCategory,
            notificationsEnabled = settings.notificationsEnabled,
            onCreateCategory = { addCustomCategory(it) },
            onDismiss = {
                prefillTitle = ""
                showEditor = false
            },
            onSave = { title, note, priority, category, customCategoryName, dueDateKey, reminderAtMillis, subTasks ->
                val cleanTitle = title.trim()
                if (cleanTitle.isNotEmpty()) {
                    if (settings.notificationsEnabled && reminderAtMillis != null && reminderAtMillis > System.currentTimeMillis()) {
                        ensureNotificationPermission()
                    }
                    val current = editingTask
                    val savedTask = if (current == null) {
                        val nextOrder = (tasks.minOfOrNull { it.sortOrder } ?: 0) - 1
                        TaskItem(
                            title = cleanTitle,
                            note = note.trim(),
                            priority = priority,
                            category = category,
                            customCategoryName = customCategoryName,
                            dueDateKey = dueDateKey,
                            reminderAtMillis = reminderAtMillis,
                            subTasks = subTasks,
                            sortOrder = nextOrder
                        )
                    } else {
                        current.copy(
                            title = cleanTitle,
                            note = note.trim(),
                            priority = priority,
                            category = category,
                            customCategoryName = customCategoryName,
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
                    if (settings.notificationsEnabled && savedTask.reminderAtMillis != null && !savedTask.isDone) {
                        NotificationHelper.scheduleAlarm(
                            context = context,
                            taskId = savedTask.id,
                            title = strings.reminderNotificationTitle,
                            body = savedTask.title,
                            triggerAtMillis = savedTask.reminderAtMillis,
                            sound = settings.notificationSound,
                            customSoundUri = settings.notificationSoundUri
                        )
                    } else {
                        NotificationHelper.cancelAlarm(context, savedTask.id)
                    }
                }
                showEditor = false
            }
        )
    }

    if (showAiAssistant) {
        AiAssistantDialog(
            strings = strings,
            languageCode = settings.language.code,
            model = settings.geminiModel,
            hasApiKey = settings.geminiApiKey.isNotBlank(),
            messages = aiMessages,
            isLoading = aiLoading,
            canUndo = aiUndoSnapshot != null && !aiLoading,
            onSendMessage = { rawMessage ->
                val clean = rawMessage.trim()
                if (clean.isEmpty() || aiLoading || settings.geminiApiKey.isBlank()) return@AiAssistantDialog
                aiMessages = aiMessages + GeminiChatMessage(isUser = true, text = clean)
                aiLoading = true
                val tasksSnapshot = tasks
                val categoriesSnapshot = settings.customCategories
                val settingsSnapshot = settings
                val stringsSnapshot = strings
                val prevId = aiLastInteractionId

                val now = Date()
                val dateKey = TaskRepository.dateKeyWithOffset(0)
                val timeText = SimpleDateFormat("HH:mm", Locale.US).format(now)
                val dayOfWeek = SimpleDateFormat("EEEE", Locale.ENGLISH).format(now)
                val systemPrompt = GeminiPromptBuilder.buildSystemInstruction(
                    languageCode = settingsSnapshot.language.code,
                    currentDateKey = dateKey,
                    currentTimeText = timeText,
                    dayOfWeek = dayOfWeek
                )
                val userPayload = GeminiPromptBuilder.buildUserPayload(
                    userMessage = clean,
                    tasks = tasksSnapshot,
                    customCategories = categoriesSnapshot,
                    defaultPriority = settingsSnapshot.defaultPriority,
                    defaultCategory = settingsSnapshot.defaultCategory,
                    defaultCustomCategory = settingsSnapshot.defaultCustomCategory
                )

                scope.launch {
                    val result = GeminiApiClient.sendMessage(
                        apiKey = settingsSnapshot.geminiApiKey,
                        model = settingsSnapshot.geminiModel,
                        systemInstruction = systemPrompt,
                        userInput = userPayload,
                        previousInteractionId = prevId
                    )
                    aiLoading = false
                    result.fold(
                        onSuccess = { botResult ->
                            aiLastInteractionId = botResult.interactionId ?: aiLastInteractionId
                            val exec = GeminiTaskExecutor.applyActions(
                                tasks = tasks,
                                customCategories = settings.customCategories,
                                actions = botResult.actions,
                                settings = settings,
                                strings = stringsSnapshot
                            )
                            if (exec.hasChanges) {
                                aiUndoSnapshot = tasks to settings.customCategories
                                exec.cancelledAlarmTaskIds.forEach { taskId ->
                                    NotificationHelper.cancelAlarm(context, taskId)
                                    if (timerTaskId == taskId) stopPomodoro()
                                }
                                if (exec.updatedCustomCategories != settings.customCategories) {
                                    onSettingsChange(settings.copy(customCategories = exec.updatedCustomCategories))
                                }
                                updateTasks(exec.updatedTasks)
                                if (settings.notificationsEnabled && exec.tasksToSchedule.isNotEmpty()) {
                                    ensureNotificationPermission()
                                    exec.tasksToSchedule.forEach { t ->
                                        val rem = t.reminderAtMillis
                                        if (rem != null && !t.isDone) {
                                            NotificationHelper.scheduleAlarm(
                                                context = context,
                                                taskId = t.id,
                                                title = stringsSnapshot.reminderNotificationTitle,
                                                body = t.title,
                                                triggerAtMillis = rem,
                                                sound = settings.notificationSound,
                                                customSoundUri = settings.notificationSoundUri
                                            )
                                        }
                                    }
                                }
                            }
                            aiMessages = aiMessages + GeminiChatMessage(
                                isUser = false,
                                text = botResult.reply,
                                actionSummaries = exec.summaries
                            )
                        },
                        onFailure = { err ->
                            aiMessages = aiMessages + GeminiChatMessage(
                                isUser = false,
                                text = "${stringsSnapshot.aiErrorPrefix}${err.message ?: "error"}",
                                isError = true
                            )
                        }
                    )
                }
            },
            onNewChat = {
                aiMessages = emptyList()
                aiLastInteractionId = null
                aiUndoSnapshot = null
            },
            onUndoLastChange = {
                val snap = aiUndoSnapshot ?: return@AiAssistantDialog
                updateTasks(snap.first)
                if (snap.second != settings.customCategories) {
                    onSettingsChange(settings.copy(customCategories = snap.second))
                }
                syncAllAlarms(settings, strings, snap.first)
                aiUndoSnapshot = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = strings.aiUndoDone,
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onOpenSettings = {
                showAiAssistant = false
                showSettings = true
            },
            onDismiss = { showAiAssistant = false }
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
    strings: AppStrings,
    taskTitle: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onMinusFiveMinutes: () -> Unit,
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
                        text = if (isRunning) strings.pomodoroFocus else strings.pomodoroPaused,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = taskTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTimer(remainingSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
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
                TextButton(
                    onClick = onMinusFiveMinutes,
                    enabled = remainingSeconds > 60
                ) {
                    Text(strings.minusFiveMinutes)
                }
                TextButton(onClick = onAddFiveMinutes) {
                    Text(strings.addFiveMinutes)
                }
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isRunning) strings.pause else strings.resume
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = strings.stop
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    task: TaskItem,
    strings: AppStrings,
    isExpanded: Boolean,
    isTimerActive: Boolean,
    timerRunning: Boolean,
    timerRemainingSeconds: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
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
                        contentDescription = strings.markDoneContentDescription,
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
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TagPill(
                            text = if (task.customCategoryName.isNotBlank()) task.customCategoryName
                            else strings.categoryLabel(task.category)
                        )
                        TagPill(text = strings.priorityLabel(task.priority), dotColor = priorityColor)
                        if (task.dueDateKey.isNotBlank()) {
                            TagPill(text = strings.formatDueLabel(task.dueDateKey))
                        }
                        if (task.reminderAtMillis != null && task.reminderAtMillis > 0L) {
                            TagPill(
                                text = strings.formatReminderLabel(task.reminderAtMillis),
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
                                        text = strings.subtasksBadge(subDone, subTotal),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = strings.showSubtasksContentDescription,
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
                if (!task.isDone) {
                    IconButton(
                        onClick = onTimerClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isTimerActive) Icons.Filled.Timer else Icons.Outlined.Timer,
                            contentDescription = strings.timerContentDescription,
                            tint = if (isTimerActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = strings.deleteContentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (canMoveUp || canMoveDown) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = strings.moveUpContentDescription,
                            modifier = Modifier.size(16.dp),
                            tint = if (canMoveUp) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = strings.moveDownContentDescription,
                            modifier = Modifier.size(16.dp),
                            tint = if (canMoveDown) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        )
                    }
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initial: TaskItem?,
    initialTitleOverride: String = "",
    strings: AppStrings,
    languageCode: String = "ru",
    customCategories: List<String>,
    defaultPriority: TaskPriority,
    defaultCategory: TaskCategory,
    defaultCustomCategory: String,
    notificationsEnabled: Boolean,
    onCreateCategory: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskPriority, TaskCategory, String, String, Long?, List<SubTask>) -> Unit
) {
    val context = LocalContext.current
    var title by remember(initial, initialTitleOverride) {
        mutableStateOf(
            if (initial == null && initialTitleOverride.isNotBlank()) initialTitleOverride
            else initial?.title.orEmpty()
        )
    }
    val titleVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                title = spoken.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                }
            }
        }
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var priority by remember(initial, defaultPriority) {
        mutableStateOf(initial?.priority ?: defaultPriority)
    }
    var category by remember(initial, defaultCategory) {
        mutableStateOf(initial?.category ?: defaultCategory)
    }
    var customCategoryName by remember(initial, defaultCustomCategory) {
        mutableStateOf(initial?.customCategoryName ?: defaultCustomCategory)
    }
    var showNewCategoryInput by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryError by remember { mutableStateOf<String?>(null) }
    var dueDateKey by remember(initial) {
        mutableStateOf(initial?.dueDateKey ?: TaskRepository.dateKeyWithOffset(0))
    }
    var reminderAtMillis by remember(initial) { mutableStateOf(initial?.reminderAtMillis) }
    var subTasks by remember(initial) { mutableStateOf(initial?.subTasks.orEmpty()) }
    var newSubTaskTitle by remember { mutableStateOf("") }

    val dueOptions = remember(strings) {
        listOf(
            strings.dueToday to TaskRepository.dateKeyWithOffset(0),
            strings.dueTomorrow to TaskRepository.dateKeyWithOffset(1),
            strings.duePlusThreeDays to TaskRepository.dateKeyWithOffset(3),
            strings.dueNone to ""
        )
    }

    val reminderOptions = remember(strings) {
        val now = System.currentTimeMillis()
        listOf(
            strings.reminderNone to null,
            strings.reminderPlus1h to (now + 60L * 60L * 1000L),
            strings.reminderPlus3h to (now + 3L * 60L * 60L * 1000L),
            strings.reminderTomorrow9 to TaskRepository.tomorrowAtNineMillis()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        title = {
            Text(if (initial == null) strings.newTaskTitle else strings.editTaskTitle)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val localeTag = when (languageCode) {
                                    "en" -> "en-US"
                                    "es" -> "es-ES"
                                    else -> "ru-RU"
                                }
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceInputPrompt)
                                }
                                runCatching { titleVoiceLauncher.launch(intent) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = strings.voiceInputContentDescription
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.noteLabel) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.priorityLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = {
                                Text(
                                    text = strings.priorityLabel(p),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                Text(strings.categoryLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { c ->
                        FilterChip(
                            selected = customCategoryName.isBlank() && category == c,
                            onClick = {
                                category = c
                                customCategoryName = ""
                            },
                            label = {
                                Text(
                                    text = strings.categoryLabel(c),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                    customCategories.forEach { customName ->
                        FilterChip(
                            selected = customCategoryName.equals(customName, ignoreCase = true),
                            onClick = { customCategoryName = customName },
                            label = {
                                Text(
                                    text = customName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            showNewCategoryInput = !showNewCategoryInput
                            newCategoryError = null
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (showNewCategoryInput) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = strings.addCategoryContentDescription
                        )
                    }
                }
                AnimatedVisibility(visible = showNewCategoryInput) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newCategoryName,
                                onValueChange = {
                                    newCategoryName = it
                                    newCategoryError = null
                                },
                                placeholder = { Text(strings.newCategoryPlaceholder) },
                                singleLine = true,
                                isError = newCategoryError != null,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val clean = newCategoryName.trim()
                                    if (clean.isNotEmpty()) {
                                        if (onCreateCategory(clean)) {
                                            customCategoryName = clean
                                            newCategoryName = ""
                                            newCategoryError = null
                                            showNewCategoryInput = false
                                        } else {
                                            newCategoryError = strings.categoryExistsError
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = strings.addCategoryContentDescription
                                )
                            }
                        }
                        if (newCategoryError != null) {
                            Text(
                                text = newCategoryError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                Text(strings.dueLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dueOptions.forEach { (label, key) ->
                        FilterChip(
                            selected = dueDateKey == key,
                            onClick = { dueDateKey = key },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                Text(strings.reminderLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reminderOptions.forEach { (label, millis) ->
                        FilterChip(
                            selected = reminderAtMillis == millis,
                            onClick = { reminderAtMillis = millis },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                if (reminderAtMillis != null) {
                    Text(
                        text = if (notificationsEnabled) {
                            "${strings.reminderPrefix}: ${strings.formatReminderLabel(reminderAtMillis)}"
                        } else {
                            strings.notificationsDisabledHint
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (notificationsEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }

                Text(strings.subtasksLabel, style = MaterialTheme.typography.labelMedium)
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
                                contentDescription = strings.removeSubtaskContentDescription,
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
                        placeholder = { Text(strings.addSubtaskPlaceholder) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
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
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = strings.addSubtaskContentDescription
                        )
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
                    onSave(title, note, priority, category, customCategoryName, dueDateKey, reminderAtMillis, finalSubTasks)
                },
                enabled = title.trim().isNotEmpty()
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
