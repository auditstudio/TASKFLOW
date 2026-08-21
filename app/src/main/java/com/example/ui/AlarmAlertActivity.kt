package com.example.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.data.NotificationEntity
import com.example.data.TaskEntity
import com.example.data.TaskFlowDatabase
import com.example.receiver.AlarmScheduler
import com.example.receiver.AlarmSoundPlayer
import com.example.receiver.TaskReminderReceiver
import com.example.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AlarmAlertActivity : ComponentActivity() {

    private var taskId: Int = -1
    private var userId: Int = 1
    private var titleText: String = "Task Reminder"
    private var descriptionText: String = ""
    private var categoryText: String = "General"
    private var priorityText: String = "High"
    private var reminderTimeText: String = ""
    private var dueDateText: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure activity wakes up the screen and displays over the lockscreen
        turnScreenOnAndShowWhenLocked()

        taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID, -1)
        userId = intent.getIntExtra(AlarmScheduler.EXTRA_USER_ID, 1)
        titleText = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Task Reminder"
        descriptionText = intent.getStringExtra(AlarmScheduler.EXTRA_DESCRIPTION) ?: ""
        categoryText = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY) ?: "General"
        priorityText = intent.getStringExtra(AlarmScheduler.EXTRA_PRIORITY) ?: "High"
        reminderTimeText = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_TIME) ?: ""
        dueDateText = intent.getStringExtra(AlarmScheduler.EXTRA_DUE_DATE) ?: ""

        setContent {
            MyApplicationTheme {
                AlarmPopupScreen(
                    title = titleText,
                    description = descriptionText,
                    category = categoryText,
                    priority = priorityText,
                    reminderTime = reminderTimeText,
                    dueDate = dueDateText,
                    onMarkDone = {
                        handleMarkDone()
                    },
                    onSnooze = {
                        handleSnooze()
                    },
                    onDismiss = {
                        handleDismiss()
                    },
                    onOpenApp = {
                        handleOpenApp()
                    }
                )
            }
        }
    }

    private fun turnScreenOnAndShowWhenLocked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun handleMarkDone() {
        AlarmSoundPlayer.stopAlarm(this)
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        if (taskId > 0) notifManager?.cancel(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(applicationContext)
                if (taskId > 0) {
                    db.taskDao().updateTaskStatus(taskId, 1)
                }
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        userId = userId,
                        message = "Completed: \"$titleText\"! Great job."
                    )
                )
                AlarmScheduler.cancelTaskReminder(applicationContext, taskId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        finish()
    }

    private fun handleSnooze() {
        AlarmSoundPlayer.stopAlarm(this)
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        if (taskId > 0) notifManager?.cancel(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(applicationContext)
                val task = if (taskId > 0) db.taskDao().getTaskById(taskId) else null
                if (task != null) {
                    val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 10) }
                    val newDueDate = String.format(
                        Locale.US,
                        "%04d-%02d-%02d",
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                    val newTimeStr = String.format(
                        Locale.US,
                        "%02d:%02d",
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE)
                    )
                    val updated = task.copy(
                        dueDate = newDueDate,
                        reminderTime = newTimeStr,
                        status = 0
                    )
                    db.taskDao().updateTask(updated)
                    AlarmScheduler.scheduleTaskReminder(applicationContext, updated)
                    db.notificationDao().insertNotification(
                        NotificationEntity(
                            userId = userId,
                            message = "Snoozed \"$titleText\" for 10 mins (until ${DateTimeUtils.formatTimeToAmPm(newTimeStr)})."
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        finish()
    }

    private fun handleDismiss() {
        AlarmSoundPlayer.stopAlarm(this)
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        if (taskId > 0) notifManager?.cancel(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getDatabase(applicationContext)
                if (taskId > 0) {
                    db.taskDao().updateTaskStatus(taskId, 2) // Attended / Overdue
                }
                AlarmScheduler.cancelTaskReminder(applicationContext, taskId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        finish()
    }

    private fun handleOpenApp() {
        AlarmSoundPlayer.stopAlarm(this)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_TASK_ID", taskId)
            putExtra("EXTRA_IS_ALARM_EVENT", true)
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        AlarmSoundPlayer.stopAlarm(this)
    }
}

@Composable
fun AlarmPopupScreen(
    title: String,
    description: String,
    category: String,
    priority: String,
    reminderTime: String,
    dueDate: String,
    onMarkDone: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val displayTime = if (reminderTime.isNotBlank()) DateTimeUtils.formatTimeToAmPm(reminderTime) else "Now"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E293B),
                        Color(0xFF0F172A)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pulsing Alarm Icon Badge
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFEF4444), Color(0xFFF97316))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = "Ringing Alarm",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "OFFLINE ALARM RINGING",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFF87171)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Badges Row
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFF3B82F6).copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = category,
                            color = Color(0xFF93C5FD),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = when (priority.lowercase()) {
                            "high" -> Color(0xFFEF4444).copy(alpha = 0.25f)
                            "medium" -> Color(0xFFF59E0B).copy(alpha = 0.25f)
                            else -> Color(0xFF10B981).copy(alpha = 0.25f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "$priority Priority",
                            color = when (priority.lowercase()) {
                                "high" -> Color(0xFFFCA5A5)
                                "medium" -> Color(0xFFFCD34D)
                                else -> Color(0xFF6EE7B7)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = Color(0xFF64748B).copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = displayTime,
                            color = Color(0xFFE2E8F0),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Big Primary Action: MARK AS DONE
                Button(
                    onClick = onMarkDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Complete Task",
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Mark As Done",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Secondary Action Row: Snooze & Dismiss
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF59E0B).copy(alpha = 0.15f),
                            contentColor = Color(0xFFFBBF24)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFF59E0B))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Snooze,
                            contentDescription = "Snooze",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Snooze 10m", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF334155),
                            contentColor = Color(0xFFCBD5E1)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dismiss", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom link to Open TaskFlow
                TextButton(
                    onClick = onOpenApp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Open in TaskFlow App →",
                        color = Color(0xFF60A5FA),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}
