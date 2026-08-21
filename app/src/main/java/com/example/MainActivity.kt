package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.AdManager
import com.example.ui.DateTimeUtils
import com.example.ui.TaskFlowViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    private var pendingTaskId = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdManager.initialize(this) // Initialize AdMob SDK
        handleIntent(intent)

        setContent {
            val viewModel: TaskFlowViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkMode.collectAsState()

            val targetId by pendingTaskId
            LaunchedEffect(targetId) {
                targetId?.let { id ->
                    if (id > 0) {
                        viewModel.loadTaskForAlert(id)
                        pendingTaskId.value = null
                    }
                }
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                TaskFlowNavigationEngine(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val taskId = intent?.getIntExtra("EXTRA_TARGET_TASK_ID", -1) ?: -1
        if (taskId > 0) {
            pendingTaskId.value = taskId
        }
    }
}

@Composable
fun TaskFlowNavigationEngine(viewModel: TaskFlowViewModel) {
    val navController = rememberNavController()
    val activity = (LocalContext.current as? Activity)

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Popup modal states
    var showExitDialog by remember { mutableStateOf(false) }

    val activeAlarmTask by viewModel.activeAlarmTask.collectAsState()

    if (activeAlarmTask != null) {
        val task = activeAlarmTask!!
        val formattedTime = DateTimeUtils.formatTimeToAmPm(task.reminderTime)
        AlertDialog(
            onDismissRequest = {
                viewModel.stopAlarmSound()
                viewModel.activeAlarmTask.value = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = "Event Timer",
                    tint = BluePrimary,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = "Event Schedule Time!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = BluePrimary
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Time display with AM / PM
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BluePrimary.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Time: $formattedTime • ${task.dueDate}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BluePrimary
                        )
                    }

                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text("Category: ${task.category}") }
                        )
                        SuggestionChip(
                            onClick = {},
                            label = { Text("Priority: ${task.priority}") }
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (task.alertSilence) Icons.AutoMirrored.Filled.VolumeMute else Icons.Filled.MusicNote,
                                    contentDescription = "Tone",
                                    tint = BluePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (task.alertSilence) "Silenced" else "Tone: ${task.alertTone}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                )
                                if (task.alertVibrate) {
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Vibration,
                                        contentDescription = "Vibrate",
                                        tint = BluePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Vibrate Active",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Attend Task (Move to Overdue)
                    Button(
                        onClick = {
                            viewModel.attendTask(task)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OverdueRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = "Attend", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attend (Move to Overdue)", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.toggleTaskCompletion(task)
                                viewModel.stopAlarmSound()
                                viewModel.activeAlarmTask.value = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CompleteGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Complete", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.snoozeTask(task, 10)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Snooze (10m)")
                        }
                    }
                }
            },
            dismissButton = {}
        )
    }

    // Intercept Back Press on Dashboard to show Exit confirmation
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route ?: "splash"

    val bottomTabs = listOf("dashboard", "tasks", "calendar", "analytics", "profile")
    val isBottomTabRoute = bottomTabs.any { currentRoute.startsWith(it) }

    if (currentRoute == "dashboard") {
        BackHandler {
            showExitDialog = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (isBottomTabRoute) {
                FloatingActionButton(
                    onClick = {
                        navController.navigate("add_task/2026-06-10")
                    },
                    containerColor = BluePrimary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.offset(y = (-10).dp)
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "Quick Add Task")
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        bottomBar = {
            if (isBottomTabRoute) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    NavigationBarItem(
                        selected = currentRoute == "dashboard",
                        onClick = {
                            navController.navigate("dashboard") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.Home, "Home") },
                        label = { Text("Home") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BluePrimary,
                            selectedTextColor = BluePrimary,
                            indicatorColor = BluePrimary.copy(alpha = 0.1f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == "tasks",
                        onClick = {
                            navController.navigate("tasks") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, "Tasks") },
                        label = { Text("Tasks") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BluePrimary,
                            selectedTextColor = BluePrimary,
                            indicatorColor = BluePrimary.copy(alpha = 0.1f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == "calendar",
                        onClick = {
                            navController.navigate("calendar") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.CalendarMonth, "Calendar") },
                        label = { Text("Calendar") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BluePrimary,
                            selectedTextColor = BluePrimary,
                            indicatorColor = BluePrimary.copy(alpha = 0.1f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == "analytics",
                        onClick = {
                            navController.navigate("analytics") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.Analytics, "Analytics") },
                        label = { Text("Analytics") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BluePrimary,
                            selectedTextColor = BluePrimary,
                            indicatorColor = BluePrimary.copy(alpha = 0.1f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == "profile",
                        onClick = {
                            navController.navigate("profile") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.Person, "Profile") },
                        label = { Text("Profile") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BluePrimary,
                            selectedTextColor = BluePrimary,
                            indicatorColor = BluePrimary.copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(
                bottom = if (isBottomTabRoute) innerPadding.calculateBottomPadding() else 0.dp
            )
        ) {
            // Splash Screen (with design by auditstudio override constraint)
            composable("splash") {
                SplashScreen(
                    onNavigateNext = {
                        // Forward to custom onboarding flow
                        navController.navigate("onboarding1") {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                )
            }

            // Onboarding 1
            composable("onboarding1") {
                OnboardingScreen1(
                    onNext = { navController.navigate("onboarding2") },
                    onSkip = { navController.navigate("choose_plan") { popUpTo("onboarding1") { inclusive = true } } }
                )
            }

            // Onboarding 2
            composable("onboarding2") {
                OnboardingScreen2(
                    onNext = { navController.navigate("onboarding3") },
                    onBack = { navController.popBackStack() },
                    onSkip = { navController.navigate("choose_plan") { popUpTo("onboarding1") { inclusive = true } } }
                )
            }

            // Onboarding 3
            composable("onboarding3") {
                OnboardingScreen3(
                    onGetStarted = { navController.navigate("choose_plan") { popUpTo("onboarding1") { inclusive = true } } },
                    onBack = { navController.popBackStack() }
                )
            }

            // Choose Plan Screen
            composable("choose_plan") {
                ChoosePlanScreen(
                    viewModel = viewModel,
                    onContinueFree = {
                        navController.navigate("dashboard") {
                            popUpTo("onboarding1") { inclusive = true }
                        }
                    },
                    onNavigatePremium = {
                        navController.navigate("premium_checkout")
                    }
                )
            }

            // Premium Checkout Screen
            composable("premium_checkout") {
                PremiumSubscriptionScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSuccessUnlock = {
                        navController.navigate("dashboard") {
                            popUpTo(0) { inclusive = false }
                        }
                    }
                )
            }

            // Primary bottom tabs
            composable("dashboard") {
                HomeDashboardScreen(
                    viewModel = viewModel,
                    onNavigateAddTask = { navController.navigate("add_task/2026-06-10") },
                    onNavigateTaskDetails = { taskId -> navController.navigate("task_details/$taskId") },
                    onNavigateNotifications = { navController.navigate("alerts") }
                )
            }

            composable("tasks") {
                TaskListScreen(
                    viewModel = viewModel,
                    onNavigateTaskDetails = { taskId -> navController.navigate("task_details/$taskId") }
                )
            }

            composable("calendar") {
                CalendarScreen(
                    viewModel = viewModel,
                    onNavigateAddTaskWithDate = { dateStr -> navController.navigate("add_task/$dateStr") },
                    onNavigateTaskDetails = { taskId -> navController.navigate("task_details/$taskId") }
                )
            }

            composable("analytics") {
                AnalyticsScreen(viewModel = viewModel)
            }

            composable("profile") {
                ProfileScreen(
                    viewModel = viewModel,
                    onNavigateSettings = { navController.navigate("settings") },
                    onNavigatePremium = { navController.navigate("premium_checkout") },
                    onNavigateAdvertiser = { navController.navigate("advertiser_dashboard") },
                    onNavigateAdmin = { navController.navigate("admin_panel") }
                )
            }

            // Detail sub-flows
            composable(
                route = "add_task/{dueDate}",
                arguments = listOf(navArgument("dueDate") { type = NavType.StringType })
            ) { backStackEntry ->
                val presetDate = backStackEntry.arguments?.getString("dueDate") ?: "2026-06-10"
                AddTaskScreen(
                    viewModel = viewModel,
                    onSaveSuccess = { navController.popBackStack() },
                    onCancel = { navController.popBackStack() }
                )
            }

            composable(
                route = "task_details/{taskId}",
                arguments = listOf(navArgument("taskId") { type = NavType.IntType })
            ) { backStackEntry ->
                val idNum = backStackEntry.arguments?.getInt("taskId") ?: 0
                TaskDetailsScreen(
                    taskId = idNum,
                    viewModel = viewModel,
                    onNavigateEdit = { id -> navController.navigate("edit_task/$id") },
                    onDeleteSuccess = { navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = false } } },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "edit_task/{taskId}",
                arguments = listOf(navArgument("taskId") { type = NavType.IntType })
            ) { backStackEntry ->
                val idNum = backStackEntry.arguments?.getInt("taskId") ?: 0
                EditTaskScreen(
                    taskId = idNum,
                    viewModel = viewModel,
                    onSaveSuccess = {
                        // Go back to details
                        navController.popBackStack()
                    },
                    onCancel = { navController.popBackStack() }
                )
            }

            // Misc settings details
            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigatePremium = { navController.navigate("premium_checkout") },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("alerts") {
                NotificationsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("advertiser_dashboard") {
                AdvertiserDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("admin_panel") {
                AdminPanelScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    // Interactive exit-application overlay dialog (Fulfills back exit requirement)
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Application") },
            text = { Text("Do you really want to exit TaskFlow?") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        activity?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueRed)
                ) {
                    Text("Yes", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("No")
                }
            }
        )
    }
}
