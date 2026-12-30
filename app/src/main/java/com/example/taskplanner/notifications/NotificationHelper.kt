package com.example.taskplanner.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.taskplanner.MainActivity
import com.example.taskplanner.data.NotificationSound

object NotificationHelper {
    const val CHANNEL_ID = "task_planner_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"

    fun resolveSoundUri(sound: NotificationSound, customUri: String = ""): Uri? = when (sound) {
        NotificationSound.DEFAULT -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        NotificationSound.ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        NotificationSound.RINGTONE -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        NotificationSound.SILENT -> null
        NotificationSound.CUSTOM -> customUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun channelIdFor(sound: NotificationSound, customUri: String = ""): String = when (sound) {
        NotificationSound.DEFAULT -> "${CHANNEL_ID}_default"
        NotificationSound.ALARM -> "${CHANNEL_ID}_alarm"
        NotificationSound.RINGTONE -> "${CHANNEL_ID}_ringtone"
        NotificationSound.SILENT -> "${CHANNEL_ID}_silent"
        NotificationSound.CUSTOM -> {
            val hash = if (customUri.isBlank()) "default" else customUri.hashCode().toUInt().toString(16)
            "${CHANNEL_ID}_custom_$hash"
        }
    }

    fun ensureChannel(
        context: Context,
        channelName: String = "Напоминания и таймер",
        channelDescription: String = "Уведомления о задачах и завершении таймера Помодоро",
        sound: NotificationSound = NotificationSound.DEFAULT,
        customSoundUri: String = ""
    ): String {
        val channelId = channelIdFor(sound, customSoundUri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = resolveSoundUri(sound, customSoundUri)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(
                    if (sound == NotificationSound.ALARM) AudioAttributes.USAGE_ALARM
                    else AudioAttributes.USAGE_NOTIFICATION
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDescription
                setSound(soundUri, if (soundUri != null) audioAttrs else null)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
        return channelId
    }

    fun previewSound(context: Context, sound: NotificationSound, customSoundUri: String = "") {
        val uri = resolveSoundUri(sound, customSoundUri) ?: return
        runCatching {
            RingtoneManager.getRingtone(context, uri)?.play()
        }
    }

    fun showNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        sound: NotificationSound = NotificationSound.DEFAULT,
        customSoundUri: String = "",
        explicitChannelId: String? = null
    ) {
        val channelId = explicitChannelId ?: ensureChannel(
            context = context,
            sound = sound,
            customSoundUri = customSoundUri
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingTap = PendingIntent.getActivity(
            context,
            id,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingTap)

        if (sound == NotificationSound.SILENT && explicitChannelId == null) {
            builder.setSilent(true)
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && explicitChannelId == null) {
            builder.setSound(resolveSoundUri(sound, customSoundUri))
        }

        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    fun scheduleAlarm(
        context: Context,
        taskId: String,
        title: String,
        body: String,
        triggerAtMillis: Long,
        sound: NotificationSound = NotificationSound.DEFAULT,
        customSoundUri: String = ""
    ) {
        val channelId = ensureChannel(
            context = context,
            sound = sound,
            customSoundUri = customSoundUri
        )
        cancelAlarm(context, taskId)
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val reqCode = taskId.hashCode()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
            putExtra(EXTRA_CHANNEL_ID, channelId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
    }

    fun cancelAlarm(context: Context, taskId: String) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pending)
    }

    fun clearAllNotifications(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Напоминание"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Пора вернуться к задаче"
        val id = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, 1001)
        val channelId = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL_ID)
        NotificationHelper.showNotification(
            context = context,
            id = id,
            title = title,
            body = body,
            explicitChannelId = channelId
        )
    }
}
