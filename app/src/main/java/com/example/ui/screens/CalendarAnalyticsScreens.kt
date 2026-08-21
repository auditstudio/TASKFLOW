package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TaskEntity
import com.example.ui.BannerAd
import com.example.ui.TaskFlowViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ==========================================
// 1. CALENDAR SCREEN
// ==========================================
@Composable
fun CalendarScreen(
    viewModel: TaskFlowViewModel,
    onNavigateAddTaskWithDate: (String) -> Unit,
    onNavigateTaskDetails: (Int) -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()

    // Format tracker for calendar navigation
    val calendar = remember { Calendar.getInstance() }
    val currentMonthName = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time) }
    val currentYear = calendar.get(Calendar.YEAR)
    val currentMonth = calendar.get(Calendar.MONTH) // 0-indexed

    var selectedDay by remember { mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }

    // Computes dates list of current Month (assuming June 2026 starts on Monday)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    // Format helper to build parsed dates matching "YYYY-MM-DD"
    fun getFormattedDateStr(day: Int): String {
        return String.format(Locale.US, "%d-%02d-%02d", currentYear, currentMonth + 1, day)
    }

    val selectedDateStr = getFormattedDateStr(selectedDay)
    val tasksForSelectedDay = tasks.filter { it.dueDate.trim() == selectedDateStr }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Workspace Calendar",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Text(
                text = currentMonthName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = BluePrimary,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Calendar Grid Layout card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Day representation rows header (M, T, W, T, F, S, S)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val daysHeader = listOf("M", "T", "W", "T", "F", "S", "S")
                    daysHeader.forEach { dayName ->
                        Text(
                            text = dayName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Build days grid (Simplified responsive listing)
                val totalSlots = 35
                val startOffset = 0 // Offset adjustments if required

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rowsCount = (maxDays + startOffset + 6) / 7
                    for (rowIdx in 0 until rowsCount) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (colIdx in 0..6) {
                                val dayNum = rowIdx * 7 + colIdx + 1 - startOffset
                                if (dayNum in 1..maxDays) {
                                    val dayDateStr = getFormattedDateStr(dayNum)
                                    val dayHasTasks = tasks.any { it.dueDate.trim() == dayDateStr && it.status == 0 }
                                    val isSelected = dayNum == selectedDay

                                    val bgColour = if (isSelected) BluePrimary else Color.Transparent
                                    val textColour = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgColour)
                                            .clickable { selectedDay = dayNum }
                                            .padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = textColour
                                        )
                                        if (dayHasTasks && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .size(5.dp)
                                                    .background(BlueTertiary, CircleShape)
                                            )
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subheader day tasks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tasks for June $selectedDay",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            // Prompt Direct add with date preset
            Button(
                onClick = { onNavigateAddTaskWithDate(selectedDateStr) },
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary.copy(alpha = 0.1f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, "add icon", tint = BluePrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Task", color = BluePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Selected Day listings
        if (tasksForSelectedDay.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = "No tasks",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No tasks scheduled for this day.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasksForSelectedDay, key = { it.id }) { task ->
                    TaskSimpleCard(
                        task = task,
                        isOverdue = viewModel.isTaskOverdue(task),
                        onToggle = { viewModel.toggleTaskCompletion(task) },
                        onTap = { onNavigateTaskDetails(task.id) }
                    )
                }
            }
        }
    }
}

// ==========================================
// 2. ANALYTICS SCREEN (Includes Glass Pie, Bar, and Line Graph)
// ==========================================
@Composable
fun AnalyticsScreen(viewModel: TaskFlowViewModel) {
    val tasks by viewModel.tasks.collectAsState()

    val total = tasks.size
    val completed = tasks.count { it.status == 1 }
    val pending = tasks.count { it.status == 0 }
    val overdue = tasks.count { viewModel.isTaskOverdue(it) }

    // Computes Productivity Score as completed ratio
    val completionRate = if (total > 0) (completed.toFloat() / total.toFloat() * 100).toInt() else 0
    val scrollState = rememberScrollState()

    // Aggregate category distribution data maps
    val categoryCounts = tasks.groupBy { it.category }.mapValues { it.value.size }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Productivity Insights",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            // General Productivity KPI board
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BluePrimary)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Productivity Score",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$completionRate%",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Trending",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { completionRate.toFloat() / 100f },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = "Weekly completion rate is on track! Keep going.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Graph Card 1: Pie Chart (Task Category Distribution)
            Text("Tasks by Category", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (total == 0) {
                        EmptyChartPlaceholder()
                    } else {
                        PieChartCanvas(categoryCounts)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Graph Card 2: Bar Chart (Completion status breakdown)
            Text("Task Accomplishment Status", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (total == 0) {
                        EmptyChartPlaceholder()
                    } else {
                        BarChartCanvas(completed, pending, overdue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Graph Card 3: Line Chart (Daily productivity scores trend)
            Text("Productivity Progress Trend", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    LineChartCanvas(completionRate)
                }
            }

            Spacer(modifier = Modifier.height(110.dp))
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
// 3. CANVAS PIE CHART COMPONENT
// ==========================================
@Composable
fun PieChartCanvas(categoryCounts: Map<String, Int>) {
    val totalSum = categoryCounts.values.sum().toFloat()
    val listColors = listOf(BluePrimary, BlueSecondary, BlueTertiary, CompleteGreen, UrgentOrange, Color.Magenta)

    Row(
        modifier = Modifier.fillMaxWidth().height(160.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            var startArc = 0f
            categoryCounts.entries.forEachIndexed { idx, entry ->
                val sweep = (entry.value / totalSum) * 360f
                drawArc(
                    color = listColors.getOrElse(idx) { Color.Gray },
                    startAngle = startArc,
                    sweepAngle = sweep,
                    useCenter = true,
                    size = size
                )
                startArc += sweep
            }
        }

        Spacer(modifier = Modifier.width(24.dp))

        // Legend details
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            categoryCounts.entries.forEachIndexed { idx, entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(listColors.getOrElse(idx) { Color.Gray })
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${entry.key} (${entry.value})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

// ==========================================
// 4. CANVAS BAR CHART COMPONENT
// ==========================================
@Composable
fun BarChartCanvas(completed: Int, pending: Int, overdue: Int) {
    val maxValue = maxOf(completed, pending, overdue, 1).toFloat()

    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
            val spaceX = size.width / 4f
            val itemWidth = 44f
            val maxBarHeight = size.height * 0.75f

            // Completed Bar
            val compH = (completed / maxValue) * maxBarHeight
            drawRoundRect(
                color = CompleteGreen,
                topLeft = Offset(spaceX - (itemWidth/2), size.height - compH),
                size = Size(itemWidth, compH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
            )

            // Pending Bar
            val pendH = (pending / maxValue) * maxBarHeight
            drawRoundRect(
                color = BluePrimary,
                topLeft = Offset(size.width * 0.5f - (itemWidth/2), size.height - pendH),
                size = Size(itemWidth, pendH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
            )

            // Overdue Bar
            val overH = (overdue / maxValue) * maxBarHeight
            drawRoundRect(
                color = OverdueRed,
                topLeft = Offset((spaceX * 3) - (itemWidth/2), size.height - overH),
                size = Size(itemWidth, overH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Titles row labels
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Text("Done ($completed)", color = CompleteGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("Pending ($pending)", color = BluePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("Alerts ($overdue)", color = OverdueRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
}

// ==========================================
// 5. CANVAS LINE CHART COMPONENT
// ==========================================
@Composable
fun LineChartCanvas(productivityScore: Int) {
    // Generate simple dynamic metrics trend based on current productivity score
    val points = listOf(
        35f,
        (productivityScore * 0.6f).coerceIn(0f, 100f),
        (productivityScore * 0.75f).coerceIn(0f, 100f),
        (productivityScore * 0.9f).coerceIn(0f, 100f),
        productivityScore.toFloat()
    )

    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val padding = 30f
            val activeW = size.width - (padding * 2)
            val activeH = size.height - 40f
            val stepX = activeW / (points.size - 1)

            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { idx, pctValue ->
                val x = padding + (idx * stepX)
                // Invert y since 0,0 is at the top left of Canvas
                val y = size.height - 20f - ((pctValue / 100f) * activeH)

                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height - 20f)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }

                if (idx == points.size - 1) {
                    fillPath.lineTo(x, size.height - 20f)
                    fillPath.close()
                }

                // Draw bullet circle point indicators
                drawCircle(color = BlueTertiary, radius = 6f, center = Offset(x, y))
            }

            // Draw line curve
            drawPath(
                path = linePath,
                color = BluePrimary,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )

            // Transparent Gradient fill under curve
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(BluePrimary.copy(alpha = 0.25f), Color.Transparent)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Timeline intervals labels row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val datesHeader = listOf("Mon", "Tue", "Wed", "Thu", "Today")
            datesHeader.forEach { d ->
                Text(
                    text = d,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun EmptyChartPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.PieChartOutline, "No data analytics charts", tint = Color.Gray, modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text("No Task Data Available", fontSize = 12.sp, color = Color.Gray)
        Text("Add/Complete more tasks to construct progress insights.", fontSize = 10.sp, color = Color.LightGray)
    }
}
