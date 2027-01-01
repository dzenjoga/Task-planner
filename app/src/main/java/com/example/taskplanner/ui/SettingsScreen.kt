package com.example.taskplanner.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.taskplanner.ai.GeminiApiClient
import com.example.taskplanner.data.AppLanguage
import kotlinx.coroutines.launch
import com.example.taskplanner.data.AppSettings
import com.example.taskplanner.data.NotificationSound
import com.example.taskplanner.data.SettingsRepository
import com.example.taskplanner.data.TaskCategory
import com.example.taskplanner.data.TaskPriority
import com.example.taskplanner.data.ThemeMode
import com.example.taskplanner.i18n.AppStrings
import com.example.taskplanner.notifications.NotificationHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    strings: AppStrings,
    completedCount: Int,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSettingsChange: (AppSettings) -> Unit,
    onTestNotification: () -> Unit,
    onAddCategory: (String) -> Boolean,
    onRemoveCategory: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onResetSettings: () -> Unit
) {
    val context = LocalContext.current
    var confirmClearDialog by remember { mutableStateOf(false) }
    var newCategoryText by remember { mutableStateOf("") }
    var categoryError by remember { mutableStateOf<String?>(null) }
    var showApiKey by remember { mutableStateOf(false) }
    var testingGemini by remember { mutableStateOf(false) }
    var geminiTestStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val scope = rememberCoroutineScope()

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                }.getOrNull().orEmpty().ifBlank { strings.pickCustomSound }
                onSettingsChange(
                    settings.copy(
                        notificationSound = NotificationSound.CUSTOM,
                        notificationSoundUri = uri.toString(),
                        notificationSoundLabel = title
                    )
                )
                NotificationHelper.previewSound(context, NotificationSound.CUSTOM, uri.toString())
            } else {
                onSettingsChange(
                    settings.copy(
                        notificationSound = NotificationSound.SILENT,
                        notificationSoundUri = "",
                        notificationSoundLabel = ""
                    )
                )
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.settingsTitle, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backContentDescription
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsCard(
                icon = Icons.Default.Language,
                title = strings.sectionLanguage
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSettingsChange(settings.copy(language = lang)) },
                            label = {
                                Text(
                                    text = lang.nativeLabel,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            SettingsCard(
                icon = Icons.Default.Palette,
                title = strings.sectionAppearance
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSettingsChange(settings.copy(themeMode = mode)) },
                            label = {
                                Text(
                                    text = strings.themeLabel(mode),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            SettingsCard(
                icon = Icons.Default.Timer,
                title = strings.sectionPomodoro
            ) {
                Text(
                    text = strings.pomodoroDurationHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsRepository.ALLOWED_POMODORO_MINUTES.forEach { mins ->
                        FilterChip(
                            selected = settings.pomodoroMinutes == mins,
                            onClick = { onSettingsChange(settings.copy(pomodoroMinutes = mins)) },
                            label = {
                                Text(
                                    text = strings.minutesShort(mins),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            SettingsCard(
                icon = Icons.Default.Notifications,
                title = strings.sectionNotifications
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.enableReminders,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = strings.enableRemindersSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onSettingsChange(settings.copy(notificationsEnabled = enabled))
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.notificationSoundLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val soundChoices = listOf(
                        NotificationSound.DEFAULT to strings.soundDefault,
                        NotificationSound.ALARM to strings.soundAlarm,
                        NotificationSound.RINGTONE to strings.soundRingtone,
                        NotificationSound.SILENT to strings.soundSilent
                    )
                    soundChoices.forEach { (sound, label) ->
                        FilterChip(
                            selected = settings.notificationSound == sound,
                            onClick = {
                                onSettingsChange(settings.copy(notificationSound = sound))
                                NotificationHelper.previewSound(context, sound)
                            },
                            label = {
                                Text(text = label, maxLines = 1, softWrap = false)
                            }
                        )
                    }
                    if (settings.notificationSound == NotificationSound.CUSTOM && settings.notificationSoundLabel.isNotBlank()) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                NotificationHelper.previewSound(
                                    context,
                                    NotificationSound.CUSTOM,
                                    settings.notificationSoundUri
                                )
                            },
                            label = {
                                Text(
                                    text = settings.notificationSoundLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            val existing = NotificationHelper.resolveSoundUri(
                                settings.notificationSound,
                                settings.notificationSoundUri
                            )
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                        }
                        ringtonePickerLauncher.launch(intent)
                    },
                    enabled = settings.notificationsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(imageVector = Icons.Default.MusicNote, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.pickCustomSound,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onTestNotification,
                    enabled = settings.notificationsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = strings.testNotification,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }

            SettingsCard(
                icon = Icons.Default.Tune,
                title = strings.sectionDefaults
            ) {
                Text(
                    text = strings.defaultPriorityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = settings.defaultPriority == priority,
                            onClick = { onSettingsChange(settings.copy(defaultPriority = priority)) },
                            label = {
                                Text(
                                    text = strings.priorityLabel(priority),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.defaultCategoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { category ->
                        FilterChip(
                            selected = settings.defaultCustomCategory.isBlank() && settings.defaultCategory == category,
                            onClick = {
                                onSettingsChange(
                                    settings.copy(
                                        defaultCategory = category,
                                        defaultCustomCategory = ""
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = strings.categoryLabel(category),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                    settings.customCategories.forEach { customName ->
                        FilterChip(
                            selected = settings.defaultCustomCategory.equals(customName, ignoreCase = true),
                            onClick = {
                                onSettingsChange(
                                    settings.copy(defaultCustomCategory = customName)
                                )
                            },
                            label = {
                                Text(
                                    text = customName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.showProgressCardLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = strings.showProgressCardSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.showProgressCard,
                        onCheckedChange = { show ->
                            onSettingsChange(settings.copy(showProgressCard = show))
                        }
                    )
                }
            }

            SettingsCard(
                icon = Icons.AutoMirrored.Filled.Label,
                title = strings.sectionCategories
            ) {
                Text(
                    text = strings.builtInCategoriesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = strings.categoryLabel(cat),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (settings.customCategories.isEmpty()) {
                    Text(
                        text = strings.customCategoriesEmptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.customCategories.forEach { customName ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = customName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onRemoveCategory(customName) }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.removeCategoryContentDescription,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryText,
                        onValueChange = {
                            newCategoryText = it
                            categoryError = null
                        },
                        placeholder = { Text(strings.newCategoryPlaceholder) },
                        singleLine = true,
                        isError = categoryError != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = {
                            val clean = newCategoryText.trim()
                            if (clean.isNotEmpty()) {
                                if (onAddCategory(clean)) {
                                    newCategoryText = ""
                                    categoryError = null
                                } else {
                                    categoryError = strings.categoryExistsError
                                }
                            }
                        },
                        enabled = newCategoryText.trim().isNotEmpty(),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = strings.addCategoryContentDescription
                        )
                    }
                }
                if (categoryError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = categoryError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            SettingsCard(
                icon = Icons.Default.AutoAwesome,
                title = strings.sectionAiAssistant
            ) {
                Text(
                    text = if (settings.geminiApiKey.isNotBlank()) strings.aiKeyConfiguredBadge
                    else strings.aiKeyMissingHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.geminiApiKey.isNotBlank()) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = settings.geminiApiKey,
                    onValueChange = { nextKey ->
                        onSettingsChange(settings.copy(geminiApiKey = nextKey.trim()))
                        geminiTestStatus = null
                    },
                    label = { Text(strings.aiApiKeyLabel) },
                    placeholder = { Text(strings.aiApiKeyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (settings.geminiApiKey.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onSettingsChange(settings.copy(geminiApiKey = ""))
                                        geminiTestStatus = null
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.aiClearKeyContentDescription
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    contentDescription = if (showApiKey) strings.aiHideKeyContentDescription
                                    else strings.aiShowKeyContentDescription
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.aiApiKeyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.aiModelLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsRepository.ALLOWED_GEMINI_MODELS.forEach { modelId ->
                        FilterChip(
                            selected = settings.geminiModel == modelId,
                            onClick = {
                                onSettingsChange(settings.copy(geminiModel = modelId))
                                geminiTestStatus = null
                            },
                            label = {
                                Text(
                                    text = modelId,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        testingGemini = true
                        geminiTestStatus = null
                        val key = settings.geminiApiKey
                        val model = settings.geminiModel
                        scope.launch {
                            val result = GeminiApiClient.testConnection(key, model)
                            testingGemini = false
                            geminiTestStatus = result.fold(
                                onSuccess = { info -> true to strings.aiTestSuccess(info) },
                                onFailure = { err -> false to strings.aiTestFailed(err.message ?: "error") }
                            )
                        }
                    },
                    enabled = settings.geminiApiKey.isNotBlank() && !testingGemini,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (testingGemini) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.aiTestingConnection)
                    } else {
                        Text(
                            text = strings.aiTestConnection,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
                geminiTestStatus?.let { (ok, message) ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }

            SettingsCard(
                icon = Icons.Default.DeleteSweep,
                title = strings.sectionData
            ) {
                OutlinedButton(
                    onClick = { confirmClearDialog = true },
                    enabled = completedCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (completedCount > 0) "${strings.clearCompleted} ($completedCount)"
                        else strings.noCompletedTasks,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResetSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.resetSettings,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }

            Text(
                text = strings.versionLabel("1.6.0"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            )
        }
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            title = { Text(strings.clearCompletedConfirmTitle) },
            text = { Text(strings.clearCompletedConfirmBody(completedCount)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearDialog = false
                        onClearCompleted()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(strings.clearCompletedAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}
