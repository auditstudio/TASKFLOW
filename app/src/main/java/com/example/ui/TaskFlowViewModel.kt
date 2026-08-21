package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.delay
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GeminiSuggestor
import com.example.data.NotificationEntity
import com.example.data.TaskEntity
import com.example.data.TaskFlowDatabase
import com.example.data.TaskFlowRepository
import com.example.data.UserEntity
import com.example.receiver.AlarmScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TaskFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskFlowRepository
    private val geminiSuggestor = GeminiSuggestor()

    private val prefs = application.getSharedPreferences("taskflow_prefs", android.content.Context.MODE_PRIVATE)

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    init {
        val database = TaskFlowDatabase.getDatabase(application)
        repository = TaskFlowRepository(database)
        _isPremium.value = prefs.getBoolean("is_premium", false)

        viewModelScope.launch {
            var user = repository.getUserById(1)
            if (user == null) {
                val defaultUser = UserEntity(
                    id = 1,
                    fullname = "Alex Johnson",
                    email = "alex@taskflow.app",
                    password = "",
                    profilePhoto = "avatar_1"
                )
                repository.insertUser(defaultUser)
                user = defaultUser
            }
            _currentUser.value = user
            observeUserData(user.id)

            // Clean up any previously auto-seeded template tasks so the user starts with a completely clean list
            val existingTasks = repository.getTasksOnce(user.id)
            val sampleTitles = setOf(
                "Complete Product Design Review",
                "Gym & Cardio Session",
                "Buy Weekly Groceries"
            )
            for (task in existingTasks) {
                if (sampleTitles.contains(task.title)) {
                    AlarmScheduler.cancelTaskReminder(application, task.id)
                    repository.deleteTask(task.id)
                }
            }

            // Ensure all remaining user offline alarms are scheduled with system AlarmManager
            AlarmScheduler.rescheduleAllPendingTasks(application)
        }

        startEventScheduler()

        viewModelScope.launch {
            repository.getAllAdCampaigns().first().let { list ->
                if (list.isEmpty()) {
                    repository.insertAdCampaign(
                        com.example.data.AdCampaignEntity(
                            advertiserName = "CloudSpace Inc.",
                            title = "Secure Cloud Backup 2TB",
                            description = "Get 2TB high-speed secure cloud storage for only $1.99/mo. Sign up today!",
                            type = "Card",
                            targetUrl = "https://cloudspace.io",
                            imageUrl = "tech",
                            status = "Approved",
                            isPaid = true,
                            startDate = "2026-06-10",
                            endDate = "2026-10-10",
                            budget = 500.0
                        )
                    )
                    repository.insertAdCampaign(
                        com.example.data.AdCampaignEntity(
                            advertiserName = "HabitGym Studio",
                            title = "Build Better Habits Fast",
                            description = "Gamify your productivity routine with HabitGym, the science-backed task companion app.",
                            type = "Featured",
                            targetUrl = "https://habitgym.co",
                            imageUrl = "health",
                            status = "Approved",
                            isPaid = true,
                            startDate = "2026-06-10",
                            endDate = "2026-09-10",
                            budget = 350.0
                        )
                    )
                    repository.insertAdCampaign(
                        com.example.data.AdCampaignEntity(
                            advertiserName = "Fintech Hub",
                            title = "The Smarter Way to Invest",
                            description = "Automate your daily savings into safe high-yield indexes. Zero hidden fees.",
                            type = "Banner",
                            targetUrl = "https://fintechhub.com",
                            imageUrl = "finance",
                            status = "Approved",
                            isPaid = true,
                            startDate = "2026-06-10",
                            endDate = "2026-08-10",
                            budget = 600.0
                        )
                    )
                }
            }
        }
    }

    val allCampaigns: StateFlow<List<com.example.data.AdCampaignEntity>> = repository.getAllAdCampaigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCampaigns: StateFlow<List<com.example.data.AdCampaignEntity>> = repository.getActiveAdCampaigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPremium(enabled: Boolean) {
        _isPremium.value = enabled
        prefs.edit().putBoolean("is_premium", enabled).apply()
        if (enabled) {
            addNotification("Premium Unlocked! Enjoy an ad-free experience and advanced features.")
        }
    }

    // Advertiser & Admin operations
    fun createAdCampaign(
        advertiserName: String,
        title: String,
        description: String,
        type: String,
        targetUrl: String,
        imageUrl: String,
        budget: Double,
        isPaid: Boolean = true,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val campaign = com.example.data.AdCampaignEntity(
                advertiserName = advertiserName,
                title = title,
                description = description,
                type = type,
                targetUrl = targetUrl,
                imageUrl = imageUrl,
                status = "Pending", // Admin review workflow
                isPaid = isPaid,
                startDate = "2026-06-10",
                endDate = "2026-12-31",
                budget = budget
            )
            repository.insertAdCampaign(campaign)
            addNotification("New Sponsored Ad Campaign '$title' submitted successfully! Awaiting Admin review.")
            onSuccess()
        }
    }

    fun updateAdCampaignStatus(campaign: com.example.data.AdCampaignEntity, status: String) {
        viewModelScope.launch {
            val updated = campaign.copy(status = status)
            repository.updateAdCampaign(updated)
            addNotification("Campaign status updated: Ad '${campaign.title}' is now $status.")
        }
    }

    fun trackCampaignView(campaignId: Int) {
        viewModelScope.launch {
            repository.incrementAdViews(campaignId)
        }
    }

    fun trackCampaignClick(campaignId: Int) {
        viewModelScope.launch {
            repository.incrementAdClicks(campaignId)
        }
    }

    // ==========================================
    // 1. Settings state (App level preferences)
    // ==========================================
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _language = MutableStateFlow("English")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _timeFormat24 = MutableStateFlow(true)
    val timeFormat24: StateFlow<Boolean> = _timeFormat24.asStateFlow()

    private val _remindersEnabled = MutableStateFlow(true)
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _dailySummaryEnabled = MutableStateFlow(true)
    val dailySummaryEnabled: StateFlow<Boolean> = _dailySummaryEnabled.asStateFlow()

    fun toggleDarkMode(enabled: Boolean) { _isDarkMode.value = enabled }
    fun setLanguage(lang: String) { _language.value = lang }
    fun setTimeFormat(is24: Boolean) { _timeFormat24.value = is24 }
    fun toggleReminders(enabled: Boolean) { _remindersEnabled.value = enabled }
    fun toggleDailySummary(enabled: Boolean) { _dailySummaryEnabled.value = enabled }

    // ==========================================
    // 2. User Profile States & Operations
    // ==========================================
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    fun updateProfile(fullname: String, email: String, profilePhoto: String) {
        val current = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(fullname = fullname, email = email, profilePhoto = profilePhoto)
            repository.updateUser(updated)
            _currentUser.value = updated
            addNotification("Your profile information has been updated.")
        }
    }

    // ==========================================
    // 3. Task & Notification Streams
    // ==========================================
    private val _tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
    val tasks: StateFlow<List<TaskEntity>> = _tasks.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationEntity>>(emptyList())
    val notifications: StateFlow<List<NotificationEntity>> = _notifications.asStateFlow()

    private fun observeUserData(userId: Int) {
        viewModelScope.launch {
            repository.getTasks(userId).collect {
                _tasks.value = it
                updateAnalyticsAndSuggestions(it)
            }
        }
        viewModelScope.launch {
            repository.getNotifications(userId).collect {
                _notifications.value = it
            }
        }
    }

    // ==========================================
    // 4. Task Operations
    // ==========================================
    fun createTask(
        title: String,
        description: String,
        category: String,
        priority: String,
        dueDate: String,
        reminderTime: String,
        alertTone: String = "Default",
        alertVibrate: Boolean = true,
        alertSilence: Boolean = false
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val cleanDueDate = DateTimeUtils.formatDateToStandard(dueDate)
            val cleanTime = DateTimeUtils.formatTimeToAmPm(reminderTime)
            val task = TaskEntity(
                userId = user.id,
                title = title.trim(),
                description = description.trim(),
                category = category,
                priority = priority,
                dueDate = cleanDueDate,
                reminderTime = cleanTime,
                status = 0,
                alertTone = alertTone,
                alertVibrate = alertVibrate,
                alertSilence = alertSilence
            )
            val newId = repository.insertTask(task)
            val createdTask = task.copy(id = newId.toInt())
            AlarmScheduler.scheduleTaskReminder(getApplication(), createdTask)
            addNotification("New Task Created: \"${title.trim()}\". Due on $cleanDueDate at $cleanTime.")
        }
    }

    suspend fun getTaskById(taskId: Int): TaskEntity? {
        return repository.getTaskById(taskId)
    }

    fun loadTaskForAlert(taskId: Int) {
        viewModelScope.launch {
            val task = repository.getTaskById(taskId)
            if (task != null) {
                activeAlarmTask.value = task
                if (!task.alertSilence) {
                    playAlarmSound(task.alertTone)
                }
                if (task.alertVibrate) {
                    triggerVibration()
                }
            }
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            val cleanDueDate = DateTimeUtils.formatDateToStandard(task.dueDate)
            val cleanTime = DateTimeUtils.formatTimeToAmPm(task.reminderTime)
            val updated = task.copy(dueDate = cleanDueDate, reminderTime = cleanTime)
            repository.updateTask(updated)
            // Reschedule system alarm for offline reminder
            AlarmScheduler.scheduleTaskReminder(getApplication(), updated)
            // Allow re-trigger if reminder changed to future
            triggeredTaskIds.remove(task.id)
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            val task = repository.getTaskById(taskId)
            repository.deleteTask(taskId)
            AlarmScheduler.cancelTaskReminder(getApplication(), taskId)
            triggeredTaskIds.remove(taskId)
            task?.let {
                addNotification("Deleted Task: \"${it.title}\".")
            }
        }
    }

    fun clearAllTasks() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val tasks = repository.getTasksOnce(user.id)
            for (task in tasks) {
                AlarmScheduler.cancelTaskReminder(getApplication(), task.id)
            }
            repository.deleteAllTasks(user.id)
            triggeredTaskIds.clear()
            addNotification("Cleared all tasks from your list.")
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val nextStatus = if (task.status == 1) 0 else 1
            val updated = task.copy(status = nextStatus)
            repository.updateTask(updated)
            if (nextStatus == 1) {
                AlarmScheduler.cancelTaskReminder(getApplication(), task.id)
                addNotification("Completed: \"${task.title}\"! Great job.")
            } else {
                AlarmScheduler.scheduleTaskReminder(getApplication(), updated)
                addNotification("Restored: \"${task.title}\" is back on your list.")
            }
        }
    }

    fun attendTask(task: TaskEntity) {
        viewModelScope.launch {
            stopAlarmSound()
            activeAlarmTask.value = null
            AlarmScheduler.cancelTaskReminder(getApplication(), task.id)
            val updated = task.copy(status = 2) // 2 = Attended / Overdue
            repository.updateTask(updated)
            addNotification("Attended event: \"${task.title}\". Moved to Overdue / Attended.")
        }
    }

    fun snoozeTask(task: TaskEntity, minutes: Int = 10) {
        viewModelScope.launch {
            stopAlarmSound()
            activeAlarmTask.value = null
            val cal = Calendar.getInstance().apply {
                add(Calendar.MINUTE, minutes)
            }
            val newDueDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
            val newTimeStr = SimpleDateFormat("hh:mm a", Locale.US).format(cal.time)
            val updated = task.copy(dueDate = newDueDate, reminderTime = newTimeStr, status = 0)
            repository.updateTask(updated)
            AlarmScheduler.scheduleTaskReminder(getApplication(), updated)
            triggeredTaskIds.remove(task.id)
            addNotification("Snoozed \"${task.title}\" for $minutes mins (until $newTimeStr).")
        }
    }

    // ==========================================
    // 5. Notifications
    // ==========================================
    fun addNotification(message: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val notification = NotificationEntity(
                userId = user.id,
                message = message,
                status = 0
            )
            repository.insertNotification(notification)
        }
    }

    fun markNotificationsAsRead() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(user.id)
        }
    }

    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    // ==========================================
    // 6. Search, Filter & Search States
    // ==========================================
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterCategory = MutableStateFlow("All")
    val filterCategory: StateFlow<String> = _filterCategory.asStateFlow()

    private val _filterPriority = MutableStateFlow("All")
    val filterPriority: StateFlow<String> = _filterPriority.asStateFlow()

    private val _filterStatus = MutableStateFlow("All") // "All", "Pending", "Overdue", "Completed"
    val filterStatus: StateFlow<String> = _filterStatus.asStateFlow()

    private val _sortBy = MutableStateFlow("Date") // "Date" or "Priority"
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun setFilterCategory(category: String) { _filterCategory.value = category }
    fun setFilterPriority(priority: String) { _filterPriority.value = priority }
    fun setFilterStatus(status: String) { _filterStatus.value = status }
    fun setSortBy(sort: String) { _sortBy.value = sort }

    fun clearSearchAndFilters() {
        _searchQuery.value = ""
        _filterCategory.value = "All"
        _filterPriority.value = "All"
        _filterStatus.value = "All"
        _sortBy.value = "Date"
    }

    @Suppress("UNCHECKED_CAST")
    val filteredTasks: StateFlow<List<TaskEntity>> = combine(
        listOf(_tasks, _searchQuery, _filterCategory, _filterPriority, _filterStatus, _sortBy)
    ) { args ->
        val tasks = args[0] as List<TaskEntity>
        val query = args[1] as String
        val cat = args[2] as String
        val priority = args[3] as String
        val statusFilter = args[4] as String
        val sort = args[5] as String

        var list = tasks.filter { task ->
            task.title.contains(query, ignoreCase = true) ||
            task.description.contains(query, ignoreCase = true)
        }
        if (cat != "All") {
            list = list.filter { it.category.equals(cat, ignoreCase = true) }
        }
        if (priority != "All") {
            list = list.filter { it.priority.equals(priority, ignoreCase = true) }
        }
        if (statusFilter != "All") {
            list = when (statusFilter) {
                "Pending" -> list.filter { it.status == 0 && !isTaskOverdue(it) }
                "Overdue" -> list.filter { isTaskOverdue(it) }
                "Completed" -> list.filter { it.status == 1 }
                else -> list
            }
        }
        if (sort == "Date") {
            list = list.sortedBy { task ->
                DateTimeUtils.parseTaskDateTime(task.dueDate, task.reminderTime) ?: Long.MAX_VALUE
            }
        } else if (sort == "Priority") {
            list = list.sortedBy {
                when (it.priority.lowercase()) {
                    "high" -> 0
                    "medium" -> 1
                    else -> 2
                }
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==========================================
    // 7. Analytics & Suggestions
    // ==========================================
    private val _aiSuggestions = MutableStateFlow("Tap 'Get Suggestion' on the Dashboard to let Gemini suggest personalized productivity changes based on your task history!")
    val aiSuggestions: StateFlow<String> = _aiSuggestions.asStateFlow()

    private val _isSuggestionsLoading = MutableStateFlow(false)
    val isSuggestionsLoading: StateFlow<Boolean> = _isSuggestionsLoading.asStateFlow()

    fun loadAiProductivitySuggestions() {
        val list = _tasks.value
        viewModelScope.launch {
            _isSuggestionsLoading.value = true
            _aiSuggestions.value = "Gemini is analyzing your workflow..."
            val recommendation = geminiSuggestor.getProductivitySuggestions(list)
            _aiSuggestions.value = recommendation
            _isSuggestionsLoading.value = false
        }
    }

    private fun updateAnalyticsAndSuggestions(taskList: List<TaskEntity>) {
        // Run light analytics updates, triggers naturally
    }

    // Helper to get formatted current date
    fun getCurrentDateFormatted(): String {
        val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
        return dateFormat.format(Date())
    }

    // Check if task is overdue
    fun isTaskOverdue(task: TaskEntity): Boolean {
        if (task.status == 1) return false
        if (task.status == 2) return true
        return DateTimeUtils.isDateTimePast(task.dueDate, task.reminderTime)
    }

    // ==========================================
    // 8. Event Schedule Scheduler & Alarm Engine
    // ==========================================
    val activeAlarmTask = MutableStateFlow<TaskEntity?>(null)
    private val triggeredTaskIds = mutableSetOf<Int>()
    private var currentRingtone: Ringtone? = null

    private fun startEventScheduler() {
        viewModelScope.launch {
            while (true) {
                try {
                    val now = System.currentTimeMillis()
                    val tasksToCheck = _tasks.value
                    for (task in tasksToCheck) {
                        // Only trigger for pending tasks (status 0)
                        if (task.status == 0 && !triggeredTaskIds.contains(task.id)) {
                            val taskMillis = DateTimeUtils.parseTaskDateTime(task.dueDate, task.reminderTime)
                            if (taskMillis != null && now >= taskMillis && (now - taskMillis) <= 24 * 60 * 60 * 1000L) {
                                triggeredTaskIds.add(task.id)
                                
                                // Trigger pop-up alert dialog state
                                activeAlarmTask.value = task
                                
                                val displayTime = DateTimeUtils.formatTimeToAmPm(task.reminderTime)
                                // Log in database notifications list
                                addNotification("Event Time Reminder: \"${task.title}\" is starting now ($displayTime)!")
                                
                                // Post a system status-bar notification
                                showSystemNotification(
                                    "Event Schedule: ${task.title}",
                                    task.description.ifBlank { "Your scheduled event ($displayTime) is starting now." }
                                )
                                
                                // Play custom audio alarm
                                if (!task.alertSilence) {
                                    playAlarmSound(task.alertTone)
                                }
                                
                                // Run haptic haptics vibration
                                if (task.alertVibrate) {
                                    triggerVibration()
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(3000) // check every 3 seconds for timely alerts
            }
        }
    }

    fun playAlarmSound(toneType: String) {
        try {
            if (toneType.equals("Silence", ignoreCase = true)) return
            val uri = when (toneType.lowercase()) {
                "classic" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                "digital" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                "gentle" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            } ?: return
            
            currentRingtone?.stop()
            val rt = RingtoneManager.getRingtone(getApplication(), uri)
            rt?.play()
            currentRingtone = rt
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopAlarmSound() {
        try {
            currentRingtone?.stop()
            currentRingtone = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun triggerVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(1000)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun showSystemNotification(title: String, message: String) {
        try {
            val context = getApplication<Application>()
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "taskflow_events"
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Task & Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifies you when your task or event schedule is due"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }
            
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )
            
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
                
            notificationManager.notify(System.currentTimeMillis().toInt(), notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Helper for testing pop-ups immediately
    fun triggerInstantTestAlarm() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val currentFullDate = DateTimeUtils.getTodayDateString()
            val currentTimeStr = DateTimeUtils.getCurrentTimeAmPm()
            val testTask = TaskEntity(
                userId = user.id,
                title = "Live Test Alarm Event",
                description = "This is an instant demo of TaskFlow's popup reminder system.",
                category = "Work",
                priority = "High",
                dueDate = currentFullDate,
                reminderTime = currentTimeStr,
                status = 0,
                alertTone = "Default",
                alertVibrate = true,
                alertSilence = false
            )
            val testId = repository.insertTask(testTask)
            val finalTask = testTask.copy(id = testId.toInt())
            _tasks.value = _tasks.value + finalTask
        }
    }
}
