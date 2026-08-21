package com.example.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.TaskEntity
import com.example.data.TaskFlowDatabase
import com.example.ui.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AlarmScheduler {
    private const val TAG = "AlarmScheduler"

    const val ACTION_TASK_REMINDER = "com.example.taskflow.ACTION_TASK_REMINDER"
    const val ACTION_TASK_DONE = "com.example.taskflow.ACTION_TASK_DONE"
    const val ACTION_TASK_SNOOZE = "com.example.taskflow.ACTION_TASK_SNOOZE"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_USER_ID = "extra_user_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_DESCRIPTION = "extra_description"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_PRIORITY = "extra_priority"
    const val EXTRA_REMINDER_TIME = "extra_reminder_time"
    const val EXTRA_DUE_DATE = "extra_due_date"
    const val EXTRA_ALERT_TONE = "extra_alert_tone"
    const val EXTRA_ALERT_VIBRATE = "extra_alert_vibrate"
    const val EXTRA_ALERT_SILENCE = "extra_alert_silence"

    /**
     * Schedules an exact system alarm that fires whether the app is running,
     * in the background, or completely closed/offline.
     */
    fun scheduleTaskReminder(context: Context, task: TaskEntity) {
        if (task.status != 0) {
            cancelTaskReminder(context, task.id)
            return
        }

        val triggerMillis = DateTimeUtils.parseTaskDateTime(task.dueDate, task.reminderTime)
        if (triggerMillis == null) {
            Log.w(TAG, "Cannot parse date/time for task ${task.id}: date='${task.dueDate}', time='${task.reminderTime}'")
            return
        }

        val now = System.currentTimeMillis()
        // If the task is more than 5 minutes in the past, don't schedule an old alarm
        if (triggerMillis < now - 5 * 60 * 1000L) {
            Log.d(TAG, "Task ${task.id} is in the past ($triggerMillis < $now), skipping alarm schedule")
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager service unavailable")
            return
        }

        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_USER_ID, task.userId)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_DESCRIPTION, task.description)
            putExtra(EXTRA_CATEGORY, task.category)
            putExtra(EXTRA_PRIORITY, task.priority)
            putExtra(EXTRA_REMINDER_TIME, task.reminderTime)
            putExtra(EXTRA_DUE_DATE, task.dueDate)
            putExtra(EXTRA_ALERT_TONE, task.alertTone)
            putExtra(EXTRA_ALERT_VIBRATE, task.alertVibrate)
            putExtra(EXTRA_ALERT_SILENCE, task.alertSilence)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id,
            intent,
            flags
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerMillis, pendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
            Log.d(TAG, "Successfully scheduled offline alarm clock for task ${task.id} at $triggerMillis (due: ${task.dueDate} ${task.reminderTime})")
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException scheduling alarm clock, falling back to setAndAllowWhileIdle", e)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                }
            } catch (e2: Exception) {
                Log.e(TAG, "Failed fallback alarm scheduling", e2)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling alarm for task ${task.id}", e)
        }
    }

    /**
     * Cancels an existing scheduled alarm for the task ID.
     */
    fun cancelTaskReminder(context: Context, taskId: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, TaskReminderReceiver::class.java).apply {
                action = ACTION_TASK_REMINDER
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_NO_CREATE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                taskId,
                intent,
                flags
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
                Log.d(TAG, "Canceled alarm for task $taskId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error canceling alarm for task $taskId", e)
        }
    }

    /**
     * Reschedules all pending tasks from local Room Database.
     * Ensures reminders persist across phone reboot and app kills without internet connection.
     */
    fun rescheduleAllPendingTasks(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(context)
                val pendingTasks = db.taskDao().getAllPendingTasks()
                val now = System.currentTimeMillis()
                var scheduledCount = 0
                for (task in pendingTasks) {
                    val triggerMillis = DateTimeUtils.parseTaskDateTime(task.dueDate, task.reminderTime)
                    if (triggerMillis != null && triggerMillis >= now) {
                        scheduleTaskReminder(context, task)
                        scheduledCount++
                    }
                }
                Log.d(TAG, "Rescheduled $scheduledCount pending tasks from offline Room DB.")
            } catch (e: Exception) {
                Log.e(TAG, "Error rescheduling pending tasks", e)
            }
        }
    }
}
