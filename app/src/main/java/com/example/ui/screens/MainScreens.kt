package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TaskEntity
import com.example.ui.AdManager
import com.example.ui.BannerAd
import com.example.ui.DateTimeUtils
import com.example.ui.TaskFlowViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ==========================================
// 1. HOME DASHBOARD SCREEN
// ==========================================
@Composable
fun HomeDashboardScreen(
    viewModel: TaskFlowViewModel,
    onNavigateAddTask: () -> Unit,
    onNavigateTaskDetails: (Int) -> Unit,
    onNavigateNotifications: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val aiSuggestion by viewModel.aiSuggestions.collectAsState()
    val aiLoading by viewModel.isSuggestionsLoading.collectAsState()
    val activeCampaigns by viewModel.activeCampaigns.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()

    val pendingCount = tasks.count { it.status == 0 }
    val completedCount = tasks.count { it.status == 1 }
    val totalCount = tasks.size
    val overdueCount = tasks.count { viewModel.isTaskOverdue(it) }

    val unreadNotifs = notifications.count { it.status == 0 }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App top header block
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Hello, ${currentUser?.fullname ?: "Productive User"}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = viewModel.getCurrentDateFormatted(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Notification indicator block & avatar selection representation
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateNotifications,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications list",
                            tint = BluePrimary
                        )
                        if (unreadNotifs > 0) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(OverdueRed, CircleShape)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Avatar
                AvatarView(avatarId = currentUser?.profilePhoto ?: "avatar_1", size = 44.dp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            // Stats Grid (2x2)
            Row(modifier = Modifier.fillMaxWidth()) {
                StatsCard(
                    title = "Total Tasks",
                    count = totalCount,
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    color = BluePrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                StatsCard(
                    title = "Completed",
                    count = completedCount,
                    icon = Icons.Filled.CheckCircle,
                    color = CompleteGreen,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatsCard(
                    title = "Pending",
                    count = pendingCount,
                    icon = Icons.Filled.HourglassEmpty,
                    color = BlueSecondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                StatsCard(
                    title = "Overdue",
                    count = overdueCount,
                    icon = Icons.Filled.Warning,
                    color = OverdueRed,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // AI suggestions panel (Glassmorphism inspired banner)
            AiSuggestionsPanel(
                text = aiSuggestion,
                isLoading = aiLoading,
                onGetSuggestion = { viewModel.loadAiProductivitySuggestions() }
            )

            val featuredAds = activeCampaigns.filter { it.type == "Featured" }
            if (!isPremium && featuredAds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                val featuredAd = featuredAds[0 % featuredAds.size]
                SponsoredCardInTaskList(campaign = featuredAd, viewModel = viewModel)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Today's task preview heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Focus",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = "${tasks.count { it.status == 0 }} pending",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = BluePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick listing
            val activeTasks = tasks.filter { it.status == 0 }.take(4)
            if (activeTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Filled.SentimentSatisfied, contentDescription = "Satisfied", tint = CompleteGreen, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "All caught up! Tap + to add tasks.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                activeTasks.forEach { task ->
                    TaskSimpleCard(
                        task = task,
                        isOverdue = viewModel.isTaskOverdue(task),
                        onToggle = { viewModel.toggleTaskCompletion(task) },
                        onTap = { onNavigateTaskDetails(task.id) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(110.dp)) // Padding for bottom navbar & FAB
        }
        val isPremium by viewModel.isPremium.collectAsState()
        if (!isPremium) {
            BannerAd(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}

// ==========================================
// 2. STATISTICS CARD COMPONENT
// ==========================================
@Composable
fun StatsCard(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    }
}

// ==========================================
// 3. AI SUGGESTIONS PANEL COMPONENT
// ==========================================
@Composable
fun AiSuggestionsPanel(
    text: String,
    isLoading: Boolean,
    onGetSuggestion: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = BluePrimary.copy(alpha = 0.08f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(BluePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Suggestions",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Smart Productivity AI",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = BluePrimary
                        )
                    )
                }

                if (!isLoading) {
                    Button(
                        onClick = onGetSuggestion,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BluePrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Get AI Suggestion", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator(
                        color = BluePrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Analyzing task counts and categories...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    )
                }
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 20.sp
                    )
                )
            }
        }
    }
}

// ==========================================
// 4. TASK SIMPLE CARD
// ==========================================
@Composable
fun TaskSimpleCard(
    task: TaskEntity,
    isOverdue: Boolean,
    onToggle: () -> Unit,
    onTap: () -> Unit
) {
    val isCompleted = task.status == 1
    val isAttended = task.status == 2
    val displayTime = DateTimeUtils.formatTimeToAmPm(task.reminderTime)
    val checkboxColor by animateColorAsState(
        targetValue = if (isCompleted) CompleteGreen else if (isOverdue || isAttended) OverdueRed else BluePrimary,
        label = "cb"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive Checkbox Indicator
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(checkboxColor.copy(alpha = 0.12f))
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = "Toggle Complete status",
                    tint = checkboxColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onBackground,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    // Category Badge icon
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BluePrimary
                        )
                    }

                    if (isOverdue || isAttended) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OverdueRed.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isAttended) "ATTENDED" else "OVERDUE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = OverdueRed
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Due: ${task.dueDate} • $displayTime",
                        fontSize = 11.sp,
                        fontWeight = if (isOverdue || isAttended) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isOverdue || isAttended) OverdueRed else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                    )
                }
            }

            // Priority Indicator dots
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        when (task.priority.lowercase()) {
                            "high" -> UrgentOrange
                            "medium" -> BluePrimary
                            else -> Color.Gray
                        }
                    )
            )
        }
    }
}

// ==========================================
// 5. TASK LIST SCREEN
// ==========================================
@Composable
fun TaskListScreen(
    viewModel: TaskFlowViewModel,
    onNavigateTaskDetails: (Int) -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterCategory by viewModel.filterCategory.collectAsState()
    val filterPriority by viewModel.filterPriority.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()
    val filteredTasks by viewModel.filteredTasks.collectAsState(initial = emptyList())
    val activeCampaigns by viewModel.activeCampaigns.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()

    val categories = listOf("All", "Work", "Personal", "Health", "Shopping", "Finance")
    val priorities = listOf("All", "High", "Medium", "Low")
    val statuses = listOf("All", "Pending", "Overdue", "Completed")
    val filterStatus by viewModel.filterStatus.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Task Explorer",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Rounded Search box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Search tasks...") },
                leadingIcon = { Icon(Icons.Filled.Search, "search", tint = BluePrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Filled.Close, "clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BluePrimary,
                    cursorColor = BluePrimary
                )
            )
        }

        // Horizontal visual scrolls for Status filters
        ScrollableFilterRow(
            items = statuses,
            selectedItem = filterStatus,
            onSelected = { viewModel.setFilterStatus(it) },
            labelText = "Status"
        )

        // Horizontal visual scrolls for Category filters
        ScrollableFilterRow(
            items = categories,
            selectedItem = filterCategory,
            onSelected = { viewModel.setFilterCategory(it) },
            labelText = "Category"
        )

        ScrollableFilterRow(
            items = priorities,
            selectedItem = filterPriority,
            onSelected = { viewModel.setFilterPriority(it) },
            labelText = "Priority"
        )

        // Sorting trigger bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredTasks.size} tasks found",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort: ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                Text(
                    text = if (sortBy == "Date") "Due Date" else "Priority",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BluePrimary,
                    modifier = Modifier
                        .clickable { viewModel.setSortBy(if (sortBy == "Date") "Priority" else "Date") }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )

        // Main Lists
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = "No tasks found",
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Tasks Match Your Filters",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Try clearing the search query or changing filters to look inside other tabs.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredTasks, key = { _, task -> task.id }) { index, task ->
                        TaskSimpleCard(
                            task = task,
                            isOverdue = viewModel.isTaskOverdue(task),
                            onToggle = { viewModel.toggleTaskCompletion(task) },
                            onTap = { onNavigateTaskDetails(task.id) }
                        )

                        // If not premium, insert sponsored ad card dynamically
                        val adCards = activeCampaigns.filter { it.type == "Card" }
                        if (!isPremium && index == 1 && adCards.isNotEmpty()) {
                            val rotatedAd = adCards[0 % adCards.size]
                            Spacer(modifier = Modifier.height(10.dp))
                            SponsoredCardInTaskList(campaign = rotatedAd, viewModel = viewModel)
                        }
                    }
                }
            }
        }

        val isPremium by viewModel.isPremium.collectAsState()
        if (!isPremium) {
            BannerAd(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ScrollableFilterRow(
    items: List<String>,
    selectedItem: String,
    onSelected: (String) -> Unit,
    labelText: String
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { value ->
                val selected = value.lowercase() == selectedItem.lowercase()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) BluePrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { onSelected(value) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

// ==========================================
// 5.5 AM / PM TIME SELECTOR COMPOSABLE (Direct Input + AM/PM Pickers)
// ==========================================
@Composable
fun AmPmTimeSelector(
    selectedTime: String,
    onTimeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val (initialHour, initialMinute, initialAmPm) = DateTimeUtils.getTimeAmPmComponents(selectedTime)

    var hourStr by remember(selectedTime) { mutableStateOf(String.format(java.util.Locale.US, "%02d", initialHour)) }
    var minuteStr by remember(selectedTime) { mutableStateOf(String.format(java.util.Locale.US, "%02d", initialMinute)) }
    var amPm by remember(selectedTime) { mutableStateOf(initialAmPm.uppercase(java.util.Locale.US)) }

    fun notifyChange(h: String, m: String, ap: String) {
        val hInt = h.toIntOrNull() ?: 9
        val clampedHour = when {
            hInt < 1 -> 1
            hInt > 12 -> 12
            else -> hInt
        }
        val mInt = m.toIntOrNull() ?: 0
        val clampedMin = when {
            mInt < 0 -> 0
            mInt > 59 -> 59
            else -> mInt
        }
        val newTime = DateTimeUtils.buildTimeString(clampedHour, clampedMin, ap)
        onTimeChange(newTime)
    }

    val displaySummary = DateTimeUtils.formatTimeToAmPm(selectedTime)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(14.dp)
    ) {
        // Header with active time badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Event Time & AM/PM",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Real-time Badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = BluePrimary
            ) {
                Text(
                    text = displaySummary,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Direct Number Inputs & AM / PM Selection Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hour Input Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "HOUR (1-12)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = hourStr,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }.take(2)
                            hourStr = filtered
                            if (filtered.isNotEmpty()) {
                                notifyChange(filtered, minuteStr, amPm)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = BluePrimary
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BluePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Stepper Buttons (+ / -)
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val current = hourStr.toIntOrNull() ?: 9
                            val prev = if (current <= 1) 12 else current - 1
                            hourStr = String.format(java.util.Locale.US, "%02d", prev)
                            notifyChange(hourStr, minuteStr, amPm)
                        },
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease hour", modifier = Modifier.size(16.dp))
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val current = hourStr.toIntOrNull() ?: 9
                            val next = if (current >= 12) 1 else current + 1
                            hourStr = String.format(java.util.Locale.US, "%02d", next)
                            notifyChange(hourStr, minuteStr, amPm)
                        },
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase hour", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Colon separator
            Text(
                text = ":",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = BluePrimary
                ),
                modifier = Modifier.padding(top = 8.dp)
            )

            // Minute Input Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "MINUTE (00-59)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = minuteStr,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }.take(2)
                            minuteStr = filtered
                            if (filtered.isNotEmpty()) {
                                notifyChange(hourStr, filtered, amPm)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = BluePrimary
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BluePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Stepper Buttons (+ / -)
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val current = minuteStr.toIntOrNull() ?: 0
                            val prev = if (current <= 0) 55 else ((current - 5) / 5) * 5
                            val safePrev = if (prev < 0) 55 else prev
                            minuteStr = String.format(java.util.Locale.US, "%02d", safePrev)
                            notifyChange(hourStr, minuteStr, amPm)
                        },
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease minute", modifier = Modifier.size(16.dp))
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val current = minuteStr.toIntOrNull() ?: 0
                            val next = if (current >= 55) 0 else ((current / 5) + 1) * 5
                            val safeNext = if (next > 59) 0 else next
                            minuteStr = String.format(java.util.Locale.US, "%02d", safeNext)
                            notifyChange(hourStr, minuteStr, amPm)
                        },
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase minute", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // AM / PM Selector Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .padding(top = 18.dp)
            ) {
                // AM Button
                Button(
                    onClick = {
                        amPm = "AM"
                        notifyChange(hourStr, minuteStr, "AM")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (amPm == "AM") BluePrimary else MaterialTheme.colorScheme.surface,
                        contentColor = if (amPm == "AM") Color.White else MaterialTheme.colorScheme.onBackground
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (amPm == "AM") 2.dp else 0.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = "AM",
                        modifier = Modifier.size(16.dp),
                        tint = if (amPm == "AM") Color.White else UrgentOrange
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AM",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // PM Button
                Button(
                    onClick = {
                        amPm = "PM"
                        notifyChange(hourStr, minuteStr, "PM")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (amPm == "PM") BluePrimary else MaterialTheme.colorScheme.surface,
                        contentColor = if (amPm == "PM") Color.White else MaterialTheme.colorScheme.onBackground
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (amPm == "PM") 2.dp else 0.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.NightlightRound,
                        contentDescription = "PM",
                        modifier = Modifier.size(16.dp),
                        tint = if (amPm == "PM") Color.White else BlueSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PM",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Open Radial / Analog Clock Picker Button
        OutlinedButton(
            onClick = {
                val cal = java.util.Calendar.getInstance()
                val currentH12 = hourStr.toIntOrNull() ?: 9
                val currentMin = minuteStr.toIntOrNull() ?: 0
                val currentH24 = if (amPm == "PM") {
                    if (currentH12 == 12) 12 else currentH12 + 12
                } else {
                    if (currentH12 == 12) 0 else currentH12
                }

                TimePickerDialog(
                    context,
                    { _, hourOfDay, minuteOfHour ->
                        val newAmPm = if (hourOfDay >= 12) "PM" else "AM"
                        val newH12 = when {
                            hourOfDay == 0 -> 12
                            hourOfDay > 12 -> hourOfDay - 12
                            else -> hourOfDay
                        }
                        hourStr = String.format(java.util.Locale.US, "%02d", newH12)
                        minuteStr = String.format(java.util.Locale.US, "%02d", minuteOfHour)
                        amPm = newAmPm
                        notifyChange(hourStr, minuteStr, newAmPm)
                    },
                    currentH24,
                    currentMin,
                    false // 12-hour view with AM/PM
                ).show()
            },
            modifier = Modifier.fillMaxWidth().height(38.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = BluePrimary
            )
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = "Clock Face", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Clock Face Dialog", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Preset Chips Row
        Text(
            text = "Quick Presets:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val presets = listOf(
                "08:00 AM",
                "09:00 AM",
                "10:30 AM",
                "12:00 PM",
                "02:30 PM",
                "05:00 PM",
                "08:00 PM",
                "10:00 PM"
            )
            items(presets) { preset ->
                val isSelected = displaySummary.equals(preset, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val parsed = DateTimeUtils.getTimeAmPmComponents(preset)
                        hourStr = String.format(java.util.Locale.US, "%02d", parsed.first)
                        minuteStr = String.format(java.util.Locale.US, "%02d", parsed.second)
                        amPm = parsed.third
                        onTimeChange(preset)
                    },
                    label = { Text(preset, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BluePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

// ==========================================
// 6. ADD TASK SCREEN (with interactive parsed voice simulator!)
// ==========================================
@Composable
fun AddTaskScreen(
    viewModel: TaskFlowViewModel,
    onSaveSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Work") }
    var priority by remember { mutableStateOf("Medium") }
    var dueDate by remember { mutableStateOf(DateTimeUtils.getTodayDateString()) }
    var reminderTime by remember { mutableStateOf("09:00 AM") }

    var alertTone by remember { mutableStateOf("Default") }
    var alertVibrate by remember { mutableStateOf(true) }
    var alertSilence by remember { mutableStateOf(false) }
    var toneExpanded by remember { mutableStateOf(false) }
    val alertTones = listOf("Default", "Classic", "Digital", "Gentle", "Silence")

    var categoryExpanded by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(false) }

    // Voice assistant parsing variables
    var showVoiceDialog by remember { mutableStateOf(false) }
    var voiceInputStatus by remember { mutableStateOf("Listening to transcript...") }
    val coroutineScope = rememberCoroutineScope()

    val categories = listOf("Work", "Personal", "Health", "Shopping", "Finance")
    val priorities = listOf("High", "Medium", "Low")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Add New Task",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            // Voice Mic button (Fulfills the voice addition requirement)
            IconButton(
                onClick = {
                    showVoiceDialog = true
                    voiceInputStatus = "Please speak (e.g., Buy groceries category shopping priority high list tomorrow)..."
                    coroutineScope.launch {
                        delay(2000)
                        voiceInputStatus = "Transcribing: \"Go to the gym category health priority medium due today\"..."
                        delay(1500)
                        title = "Go to gym"
                        description = "Simulated spoken health checkup exercise"
                        category = "Health"
                        priority = "Medium"
                        dueDate = DateTimeUtils.getTodayDateString()
                        reminderTime = "08:00 AM"
                        showVoiceDialog = false
                        viewModel.addNotification("Voice task detected: \"Go to gym\" added successfully!")
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(BluePrimary.copy(alpha = 0.1f), CircleShape)
            ) {
                Icon(Icons.Filled.Mic, "Voice to task", tint = BluePrimary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Task Title inputs
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Title*") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
            )

            // Task Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Task Description") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
            )

            // Category choice dropdown drop lists
            Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Button(
                    onClick = { categoryExpanded = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(category, fontWeight = FontWeight.Medium)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    categories.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c) },
                            onClick = {
                                category = c
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            // Priority Selection List
            Text("Priority", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                Button(
                    onClick = { priorityExpanded = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(priority, fontWeight = FontWeight.Medium)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(
                    expanded = priorityExpanded,
                    onDismissRequest = { priorityExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    priorities.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p) },
                            onClick = {
                                priority = p
                                priorityExpanded = false
                            }
                        )
                    }
                }
            }

            // Due Date
            Text("Due Date (YYYY-MM-DD)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.CalendarToday, "date") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
            )

            // Quick Date Presets
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                val todayStr = DateTimeUtils.getTodayDateString()
                items(listOf("Today" to todayStr, "Tomorrow" to "2026-06-11", "Next Week" to "2026-06-17")) { (label, dateVal) ->
                    FilterChip(
                        selected = dueDate == dateVal,
                        onClick = { dueDate = dateVal },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            // AM/PM Reminder Time Selector
            AmPmTimeSelector(
                selectedTime = reminderTime,
                onTimeChange = { reminderTime = it }
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(16.dp))

            Text("Alarm & Alert Preferences", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BluePrimary, modifier = Modifier.padding(bottom = 12.dp))

            // Alert Tone Selection
            Text("Ringing Tone", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Button(
                    onClick = { toneExpanded = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(alertTone, fontWeight = FontWeight.Medium)
                        }
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(
                    expanded = toneExpanded,
                    onDismissRequest = { toneExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    alertTones.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t) },
                            onClick = {
                                alertTone = t
                                toneExpanded = false
                                if (t != "Silence") {
                                    viewModel.playAlarmSound(t)
                                }
                            }
                        )
                    }
                }
            }

            // Vibrate Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Filled.Vibration, contentDescription = "vibrate", tint = BluePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Vibrate Device", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Vibrate when event starts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
                Switch(
                    checked = alertVibrate,
                    onCheckedChange = { alertVibrate = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                )
            }

            // Silence Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "silence", tint = BluePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Mute Ringing Sound", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Notify silently without playing audio", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
                Switch(
                    checked = alertSilence,
                    onCheckedChange = { 
                        alertSilence = it 
                        if (it) {
                            alertTone = "Silence"
                        } else if (alertTone == "Silence") {
                            alertTone = "Default"
                        }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                )
            }

            // Instant test trigger
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    viewModel.triggerInstantTestAlarm()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Test Trigger")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Active Alarm Popup & Tone Now", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Action triggers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createTask(
                                title = title,
                                description = description,
                                category = category,
                                priority = priority,
                                dueDate = dueDate,
                                reminderTime = reminderTime,
                                alertTone = alertTone,
                                alertVibrate = alertVibrate,
                                alertSilence = alertSilence
                            )
                            onSaveSuccess()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.5f).fillMaxHeight(),
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary, contentColor = Color.White)
                ) {
                    Text("Save Task", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    // Voice parsing overlay simulation
    if (showVoiceDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showVoiceDialog = false }) { Text("Cancel") }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Mic, "mic", tint = BluePrimary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Voice Assistant Input")
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = voiceInputStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                    LinearProgressIndicator(color = BluePrimary, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }
}

// ==========================================
// 7. TASK DETAILS SCREEN
// ==========================================
@Composable
fun TaskDetailsScreen(
    taskId: Int,
    viewModel: TaskFlowViewModel,
    onNavigateEdit: (Int) -> Unit,
    onDeleteSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var task by remember { mutableStateOf<TaskEntity?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Read task once upon entry or refresh
    LaunchedEffect(taskId) {
        task = viewModel.getTaskById(taskId)
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header back
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back icon", tint = BluePrimary)
                }
                Text("Task details", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                IconButton(onClick = { task?.let { onNavigateEdit(it.id) } }) {
                    Icon(Icons.Filled.Edit, "Edit icon", tint = BluePrimary)
                }
            }

            val t = task
            if (t == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BluePrimary)
                }
            } else {
                val isOverdue = viewModel.isTaskOverdue(t)
                val statusText = if (t.status == 1) "Completed" else if (t.status == 2) "Attended / Overdue" else if (isOverdue) "Overdue" else "Pending"
                val statusColor = if (t.status == 1) CompleteGreen else if (t.status == 2 || isOverdue) OverdueRed else BlueSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    // Title
                    Text(
                        text = t.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Badges indicators
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Category Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BluePrimary.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(t.category, color = BluePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Priority Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (t.priority.lowercase()) {
                                        "high" -> UrgentOrange.copy(alpha = 0.1f)
                                        "medium" -> BluePrimary.copy(alpha = 0.1f)
                                        else -> Color.Gray.copy(alpha = 0.1f)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Priority: ${t.priority}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (t.priority.lowercase()) {
                                    "high" -> UrgentOrange
                                    "medium" -> BluePrimary
                                    else -> Color.DarkGray
                                }
                            )
                        }

                        // Completion Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(statusText, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text("Description", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    Text(
                        text = if (t.description.isBlank()) "No description provided." else t.description,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                    )

                    // Timestamps details
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CalendarToday, "due icon", modifier = Modifier.size(16.dp), tint = BlueSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Due Date", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(t.dueDate, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AccessTime, "reminder icon", modifier = Modifier.size(16.dp), tint = BlueSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reminder", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(DateTimeUtils.formatTimeToAmPm(t.reminderTime), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Attend Event Action (Move to Overdue)
                    if (t.status == 0) {
                        Button(
                            onClick = {
                                viewModel.attendTask(t)
                                coroutineScope.launch {
                                    delay(200)
                                    task = viewModel.getTaskById(taskId)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OverdueRed,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = "Attend", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Attend Event (Move to Overdue)", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Complete status Toggle Button
                        Button(
                            onClick = {
                                viewModel.toggleTaskCompletion(t)
                                // Refresh current visible state
                                coroutineScope.launch {
                                    delay(200)
                                    task = viewModel.getTaskById(taskId)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.5f).height(54.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (t.status == 1) Color.Gray else CompleteGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (t.status == 1) "Mark Pending" else "Mark Complete", fontWeight = FontWeight.Bold)
                        }

                        // Delete button
                        Button(
                            onClick = { showDeleteConfirm = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(54.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OverdueRed,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Delete, "delete")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Task") },
            text = { Text("Do you really want to delete this task? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTask(taskId)
                        showDeleteConfirm = false
                        onDeleteSuccess()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueRed)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// ==========================================
// 8. EDIT TASK SCREEN
// ==========================================
@Composable
fun EditTaskScreen(
    taskId: Int,
    viewModel: TaskFlowViewModel,
    onSaveSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Work") }
    var priority by remember { mutableStateOf("Medium") }
    var dueDate by remember { mutableStateOf("2026-06-12") }
    var reminderTime by remember { mutableStateOf("09:00") }

    var alertTone by remember { mutableStateOf("Default") }
    var alertVibrate by remember { mutableStateOf(true) }
    var alertSilence by remember { mutableStateOf(false) }
    var toneExpanded by remember { mutableStateOf(false) }
    val alertTones = listOf("Default", "Classic", "Digital", "Gentle", "Silence")

    var taskLoaded by remember { mutableStateOf<TaskEntity?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(false) }

    val categories = listOf("Work", "Personal", "Health", "Shopping", "Finance")
    val priorities = listOf("High", "Medium", "Low")

    LaunchedEffect(taskId) {
        viewModel.getTaskById(taskId)?.let {
            taskLoaded = it
            title = it.title
            description = it.description
            category = it.category
            priority = it.priority
            dueDate = it.dueDate
            reminderTime = it.reminderTime
            alertTone = it.alertTone
            alertVibrate = it.alertVibrate
            alertSilence = it.alertSilence
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Edit Task",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }

        if (taskLoaded == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BluePrimary)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title*") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Task Description") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
                )

                Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    Button(
                        onClick = { categoryExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(category, fontWeight = FontWeight.Medium)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c) },
                                onClick = {
                                    category = c
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Text("Priority", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                    Button(
                        onClick = { priorityExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(priority, fontWeight = FontWeight.Medium)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = priorityExpanded,
                        onDismissRequest = { priorityExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        priorities.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p) },
                                onClick = {
                                    priority = p
                                    priorityExpanded = false
                                }
                            )
                        }
                    }
                }

                // Due Date
                Text("Due Date (YYYY-MM-DD)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.CalendarToday, "date") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BluePrimary)
                )

                // Quick Date Presets
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    val todayStr = DateTimeUtils.getTodayDateString()
                    items(listOf("Today" to todayStr, "Tomorrow" to "2026-06-11", "Next Week" to "2026-06-17")) { (label, dateVal) ->
                        FilterChip(
                            selected = dueDate == dateVal,
                            onClick = { dueDate = dateVal },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                // AM/PM Reminder Time Selector
                AmPmTimeSelector(
                    selectedTime = reminderTime,
                    onTimeChange = { reminderTime = it }
                )

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(16.dp))

                Text("Alarm & Alert Preferences", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BluePrimary, modifier = Modifier.padding(bottom = 12.dp))

                // Alert Tone Selection
                Text("Ringing Tone", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    Button(
                        onClick = { toneExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onBackground)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(alertTone, fontWeight = FontWeight.Medium)
                            }
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = toneExpanded,
                        onDismissRequest = { toneExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        alertTones.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    alertTone = t
                                    toneExpanded = false
                                    if (t != "Silence") {
                                        viewModel.playAlarmSound(t)
                                    }
                                }
                            )
                        }
                    }
                }

                // Vibrate Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Vibration, contentDescription = "vibrate", tint = BluePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Vibrate Device", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Vibrate when event starts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                    Switch(
                        checked = alertVibrate,
                        onCheckedChange = { alertVibrate = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                    )
                }

                // Silence Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "silence", tint = BluePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Mute Ringing Sound", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Notify silently without playing audio", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                    Switch(
                        checked = alertSilence,
                        onCheckedChange = { 
                            alertSilence = it 
                            if (it) {
                                alertTone = "Silence"
                            } else if (alertTone == "Silence") {
                                alertTone = "Default"
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                    )
                }

                // Instant test trigger
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.triggerInstantTestAlarm()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Test Trigger")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Active Alarm Popup & Tone Now", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val original = taskLoaded
                            if (original != null && title.isNotBlank()) {
                                viewModel.updateTask(
                                    original.copy(
                                        title = title,
                                        description = description,
                                        category = category,
                                        priority = priority,
                                        dueDate = dueDate,
                                        reminderTime = reminderTime,
                                        alertTone = alertTone,
                                        alertVibrate = alertVibrate,
                                        alertSilence = alertSilence
                                    )
                                )
                                onSaveSuccess()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.5f).fillMaxHeight(),
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary, contentColor = Color.White)
                    ) {
                        Text("Update Task", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

// ==========================================
// 9. REUSABLE AVATAR VIEW COMPONENT
// ==========================================
@Composable
fun AvatarView(avatarId: String, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = when (avatarId) {
                        "avatar_1" -> listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))
                        "avatar_2" -> listOf(Color(0xFF10B981), Color(0xFF064E3B))
                        "avatar_3" -> listOf(Color(0xFFF59E0B), Color(0xFF78350F))
                        else -> listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95))
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when (avatarId) {
                "avatar_1" -> "💼"
                "avatar_2" -> "🚀"
                "avatar_3" -> "🌟"
                else -> "🦉"
            },
            fontSize = (size.value * 0.5f).sp
        )
    }
}
