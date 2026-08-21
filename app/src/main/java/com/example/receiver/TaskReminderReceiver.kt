package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.NotificationEntity
import com.example.data.TaskEntity
import com.example.data.TaskFlowDatabase
import com.example.ui.AlarmAlertActivity
import com.example.ui.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "TaskReminderReceiver"
        const val CHANNEL_ID = "taskflow_reminders_channel"
        const val CHANNEL_NAME = "Task & Event Reminders"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d(TAG, "onReceive action: $action")

        val taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID, -1)
        val userId = intent.getIntExtra(AlarmScheduler.EXTRA_USER_ID, 1)

        when (action) {
            AlarmScheduler.ACTION_TASK_REMINDER -> {
                handleTaskReminder(context, intent, taskId, userId)
            }
            AlarmScheduler.ACTION_TASK_DONE -> {
                handleTaskDone(context, taskId, userId)
            }
            AlarmScheduler.ACTION_TASK_SNOOZE -> {
                handleTaskSnooze(context, taskId, userId)
            }
        }
    }

    private fun handleTaskReminder(context: Context, intent: Intent, taskId: Int, userId: Int) {
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Task Reminder"
        val description = intent.getStringExtra(AlarmScheduler.EXTRA_DESCRIPTION) ?: ""
        val category = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY) ?: "General"
        val priority = intent.getStringExtra(AlarmScheduler.EXTRA_PRIORITY) ?: "High"
        val reminderTime = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_TIME) ?: ""
        val dueDate = intent.getStringExtra(AlarmScheduler.EXTRA_DUE_DATE) ?: ""
        val alertTone = intent.getStringExtra(AlarmScheduler.EXTRA_ALERT_TONE) ?: "Default"
        val alertVibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALERT_VIBRATE, true)
        val alertSilence = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALERT_SILENCE, false)

        val displayTime = if (reminderTime.isNotBlank()) DateTimeUtils.formatTimeToAmPm(reminderTime) else ""
        val contentBody = if (description.isNotBlank()) {
            "[$category • $priority] $description"
        } else {
            "[$category • $priority] Scheduled for $displayTime"
        }

        // 1. Wake up the device screen even if offline / locked / screen off
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val wakeLock = powerManager?.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "taskflow:alarm_wake_screen"
            )
            wakeLock?.acquire(15 * 1000L) // 15 seconds
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring wake lock", e)
        }

        // 2. Log notification in local Room Database so user sees it in-app even offline
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(context)
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        userId = userId,
                        message = "Reminder: \"$title\" ($displayTime) is due now!"
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error inserting notification entity into DB", e)
            }
        }

        // 3. Play loud alarm sound on STREAM_ALARM with looping until dismissed
        if (!alertSilence) {
            AlarmSoundPlayer.playAlarm(
                context = context,
                alertTone = alertTone,
                vibrate = alertVibrate,
                silence = alertSilence
            )
        }

        // 4. Post high-priority Heads-up + Fullscreen Intent Pop-up Notification
        postSystemNotification(
            context = context,
            taskId = taskId,
            userId = userId,
            title = "⏰ $title",
            contentBody = contentBody,
            category = category,
            priority = priority,
            reminderTime = reminderTime,
            dueDate = dueDate,
            alertTone = alertTone,
            alertSilence = alertSilence
        )

        // 5. Also launch AlarmAlertActivity directly so the popup appears on screen
        try {
            val popupIntent = Intent(context, AlarmAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
                putExtra(AlarmScheduler.EXTRA_USER_ID, userId)
                putExtra(AlarmScheduler.EXTRA_TITLE, title)
                putExtra(AlarmScheduler.EXTRA_DESCRIPTION, description)
                putExtra(AlarmScheduler.EXTRA_CATEGORY, category)
                putExtra(AlarmScheduler.EXTRA_PRIORITY, priority)
                putExtra(AlarmScheduler.EXTRA_REMINDER_TIME, reminderTime)
                putExtra(AlarmScheduler.EXTRA_DUE_DATE, dueDate)
            }
            context.startActivity(popupIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not directly start AlarmAlertActivity", e)
        }
    }

    private fun postSystemNotification(
        context: Context,
        taskId: Int,
        userId: Int,
        title: String,
        contentBody: String,
        category: String,
        priority: String,
        reminderTime: String,
        dueDate: String,
        alertTone: String,
        alertSilence: Boolean
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val audioUri = when (alertTone.lowercase()) {
            "classic" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            "digital" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            "gentle" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        // Create high-importance notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High priority task schedule and reminder alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 400, 800, 400, 800)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                if (!alertSilence && audioUri != null) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                    setSound(audioUri, audioAttributes)
                } else if (alertSilence) {
                    setSound(null, null)
                }
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Fullscreen Pop-up Alert Intent
        val popupIntent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(AlarmScheduler.EXTRA_USER_ID, userId)
            putExtra(AlarmScheduler.EXTRA_TITLE, title.removePrefix("⏰ "))
            putExtra(AlarmScheduler.EXTRA_DESCRIPTION, contentBody)
            putExtra(AlarmScheduler.EXTRA_CATEGORY, category)
            putExtra(AlarmScheduler.EXTRA_PRIORITY, priority)
            putExtra(AlarmScheduler.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmScheduler.EXTRA_DUE_DATE, dueDate)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            taskId + 500000,
            popupIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Main Tap Intent: Open MainActivity
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_TASK_ID", taskId)
            putExtra("EXTRA_IS_ALARM_EVENT", true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            taskId,
            openAppIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Action 1: "Mark Done" directly from notification
        val doneIntent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_TASK_DONE
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(AlarmScheduler.EXTRA_USER_ID, userId)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            taskId + 100000,
            doneIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Action 2: "Snooze 10m"
        val snoozeIntent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_TASK_SNOOZE
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(AlarmScheduler.EXTRA_USER_ID, userId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            taskId + 200000,
            snoozeIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(contentBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentBody))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .addAction(android.R.drawable.checkbox_on_background, "Mark Done", donePendingIntent)
            .addAction(android.R.drawable.ic_menu_recent_history, "Snooze 10m", snoozePendingIntent)

        if (!alertSilence && audioUri != null) {
            builder.setSound(audioUri)
        }

        val notifId = if (taskId > 0) taskId else System.currentTimeMillis().toInt()
        notificationManager.notify(notifId, builder.build())
    }

    private fun handleTaskDone(context: Context, taskId: Int, userId: Int) {
        AlarmSoundPlayer.stopAlarm(context)
        if (taskId <= 0) return
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(context)
                db.taskDao().updateTaskStatus(taskId, 1) // status 1 = Completed
                val task = db.taskDao().getTaskById(taskId)
                val taskTitle = task?.title ?: "Task"
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        userId = userId,
                        message = "Completed: \"$taskTitle\"! Great job."
                    )
                )
                AlarmScheduler.cancelTaskReminder(context, taskId)
                Log.d(TAG, "Marked task $taskId as completed from notification action.")
            } catch (e: Exception) {
                Log.e(TAG, "Error marking task $taskId as done", e)
            }
        }
    }

    private fun handleTaskSnooze(context: Context, taskId: Int, userId: Int) {
        AlarmSoundPlayer.stopAlarm(context)
        if (taskId <= 0) return
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(context)
                val task = db.taskDao().getTaskById(taskId)
                if (task != null) {
                    val newTriggerMillis = System.currentTimeMillis() + (10 * 60 * 1000L)
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = newTriggerMillis }
                    val newDueDate = String.format(
                        java.util.Locale.US,
                        "%04d-%02d-%02d",
                        cal.get(java.util.Calendar.YEAR),
                        cal.get(java.util.Calendar.MONTH) + 1,
                        cal.get(java.util.Calendar.DAY_OF_MONTH)
                    )
                    val newTimeStr = String.format(
                        java.util.Locale.US,
                        "%02d:%02d",
                        cal.get(java.util.Calendar.HOUR_OF_DAY),
                        cal.get(java.util.Calendar.MINUTE)
                    )
                    val updatedTask = task.copy(
                        dueDate = newDueDate,
                        reminderTime = newTimeStr,
                        status = 0
                    )
                    db.taskDao().updateTask(updatedTask)
                    AlarmScheduler.scheduleTaskReminder(context, updatedTask)

                    val displayNewTime = DateTimeUtils.formatTimeToAmPm(newTimeStr)
                    db.notificationDao().insertNotification(
                        NotificationEntity(
                            userId = userId,
                            message = "Snoozed \"${task.title}\" for 10 mins (until $displayNewTime)."
                        )
                    )
                    Log.d(TAG, "Snoozed task $taskId to $newDueDate $newTimeStr")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error snoozing task $taskId", e)
            }
        }
    }
}
