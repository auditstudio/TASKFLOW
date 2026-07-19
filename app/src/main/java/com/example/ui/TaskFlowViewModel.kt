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
            val loggedInUserId = prefs.getInt("logged_in_user_id", -1)
            if (loggedInUserId != -1) {
                val user = repository.getUserById(loggedInUserId)
                if (user != null) {
                    _currentUser.value = user
                    observeUserData(user.id)
                }
            }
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
    // 2. Authentication States & Operations
    // ==========================================
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _authStateError = MutableStateFlow<String?>(null)
    val authStateError: StateFlow<String?> = _authStateError.asStateFlow()

    private val _authSuccessMessage = MutableStateFlow<String?>(null)
    val authSuccessMessage: StateFlow<String?> = _authSuccessMessage.asStateFlow()

    fun clearAuthMessages() {
        _authStateError.value = null
        _authSuccessMessage.value = null
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            clearAuthMessages()
            if (email.isBlank() || password.isBlank()) {
                _authStateError.value = "Please fill in all fields."
                return@launch
            }
            val user = repository.getUserByEmail(email.trim())
            if (user == null) {
                _authStateError.value = "Google Account or User not found."
            } else if (user.password != password) {
                _authStateError.value = "Invalid password. Try again."
            } else {
                _currentUser.value = user
                prefs.edit().putInt("logged_in_user_id", user.id).apply()
                // Load user data
                observeUserData(user.id)
                onSuccess()
            }
        }
    }

    fun register(fullname: String, email: String, password: String, confirmPass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            clearAuthMessages()
            if (fullname.isBlank() || email.isBlank() || password.isBlank() || confirmPass.isBlank()) {
                _authStateError.value = "All fields are required."
                return@launch
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                _authStateError.value = "Invalid email format."
                return@launch
            }
            if (password.length < 8) {
                _authStateError.value = "Password must be at least 8 characters long."
                return@launch
            }
            if (password != confirmPass) {
                _authStateError.value = "Passwords do not match."
                return@launch
            }

            val existing = repository.getUserByEmail(email.trim())
            if (existing != null) {
                _authStateError.value = "An account with this email already exists."
                return@launch
            }

            val newUser = UserEntity(
                fullname = fullname.trim(),
                email = email.trim().lowercase(),
                password = password
            )
            val newId = repository.insertUser(newUser)
            val createdUser = newUser.copy(id = newId.toInt())
            _currentUser.value = createdUser
            prefs.edit().putInt("logged_in_user_id", createdUser.id).apply()
            observeUserData(createdUser.id)
            addNotification("Welcome to TaskFlow, ${fullname.trim()}! Start by adding your first task.")
            onSuccess()
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            clearAuthMessages()
            if (email.isBlank()) {
                _authStateError.value = "Please enter your email."
                return@launch
            }
            val existing = repository.getUserByEmail(email.trim())
            if (existing == null) {
                _authStateError.value = "Email address not found."
            } else {
                _authSuccessMessage.value = "Password reset link sent successfully to ${email.trim()}!"
            }
        }
    }

    fun changePassword(oldPass: String, newPass: String): Boolean {
        val current = _currentUser.value ?: return false
        if (current.password != oldPass) {
            _authStateError.value = "Incorrect old password."
            return false
        }
        if (newPass.length < 8) {
            _authStateError.value = "New password must be at least 8 characters."
            return false
        }
        viewModelScope.launch {
            val updated = current.copy(password = newPass)
            repository.updateUser(updated)
            _currentUser.value = updated
            _authSuccessMessage.value = "Password changed successfully."
            addNotification("Your account password has been updated.")
        }
        return true
    }

    fun updateProfile(fullname: String, email: String, profilePhoto: String) {
        val current = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(fullname = fullname, email = email, profilePhoto = profilePhoto)
            repository.updateUser(updated)
            _currentUser.value = updated
            addNotification("Your profile information has been updated.")
        }
    }

    fun logout() {
        _currentUser.value = null
        _tasks.value = emptyList()
        _notifications.value = emptyList()
        clearSearchAndFilters()
        prefs.edit().remove("logged_in_user_id").apply()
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
            val task = TaskEntity(
                userId = user.id,
                title = title.trim(),
                description = description.trim(),
                category = category,
                priority = priority,
                dueDate = dueDate,
                reminderTime = reminderTime,
                status = 0,
                alertTone = alertTone,
                alertVibrate = alertVibrate,
                alertSilence = alertSilence
            )
            repository.insertTask(task)
            addNotification("New Task Created: \"${title.trim()}\". Due on $dueDate.")
        }
    }

    suspend fun getTaskById(taskId: Int): TaskEntity? {
        return repository.getTaskById(taskId)
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            val task = repository.getTaskById(taskId)
            repository.deleteTask(taskId)
            task?.let {
                addNotification("Deleted Task: \"${it.title}\".")
            }
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val nextStatus = if (task.status == 1) 0 else 1
            val updated = task.copy(status = nextStatus)
            repository.updateTask(updated)
            if (nextStatus == 1) {
                addNotification("Completed: \"${task.title}\"! Great job.")
            } else {
                addNotification("Restored: \"${task.title}\" is back on your list.")
            }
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

    private val _sortBy = MutableStateFlow("Date") // "Date" or "Priority"
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun setFilterCategory(category: String) { _filterCategory.value = category }
    fun setFilterPriority(priority: String) { _filterPriority.value = priority }
    fun setSortBy(sort: String) { _sortBy.value = sort }

    fun clearSearchAndFilters() {
        _searchQuery.value = ""
        _filterCategory.value = "All"
        _filterPriority.value = "All"
        _sortBy.value = "Date"
    }

    val filteredTasks: Flow<List<TaskEntity>> = combine(
        _tasks, _searchQuery, _filterCategory, _filterPriority, _sortBy
    ) { tasks, query, cat, priority, sort ->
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
        if (sort == "Date") {
            list = list.sortedBy { it.dueDate }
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
        val taskDateStr = task.dueDate.trim()
        if (taskDateStr.isEmpty()) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(taskDateStr) ?: return false
            
            // Compare calendar dates (midnight)
            val todayCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val taskCal = Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            taskCal.before(todayCal)
        } catch (e: Exception) {
            false
        }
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
                    val currentFullDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    val currentTimeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    
                    // Filter tasks that are pending, match the date & time, and haven't triggered yet
                    val tasksToCheck = _tasks.value
                    for (task in tasksToCheck) {
                        if (task.status == 0 &&
                            task.dueDate.trim() == currentFullDate &&
                            task.reminderTime.trim() == currentTimeStr &&
                            !triggeredTaskIds.contains(task.id)
                        ) {
                            triggeredTaskIds.add(task.id)
                            
                            // Trigger pop-up alert dialog state
                            activeAlarmTask.value = task
                            
                            // Log in database notifications list
                            addNotification("Reminder: \"${task.title}\" is starting now!")
                            
                            // Post a system status-bar notification
                            showSystemNotification(
                                "Event Schedule: ${task.title}",
                                task.description.ifBlank { "Your scheduled event is starting now." }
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
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(5000) // check every 5 seconds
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
            val currentFullDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val currentTimeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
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
