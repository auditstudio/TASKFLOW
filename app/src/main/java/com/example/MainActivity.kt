package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.AdManager
import com.example.ui.TaskFlowViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdManager.initialize(this) // Initialize AdMob SDK and pre-load ads
        setContent {
            val viewModel: TaskFlowViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkMode.collectAsState()

            MyApplicationTheme(darkTheme = isDarkTheme) {
                TaskFlowNavigationEngine(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun TaskFlowNavigationEngine(viewModel: TaskFlowViewModel) {
    val navController = rememberNavController()
    val activity = (LocalContext.current as? Activity)

    // Popup modal states
    var showExitDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val activeAlarmTask by viewModel.activeAlarmTask.collectAsState()

    if (activeAlarmTask != null) {
        val task = activeAlarmTask!!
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
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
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
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Settings applied for this schedule:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (task.alertSilence) Icons.Filled.VolumeMute else Icons.Filled.MusicNote,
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
                Button(
                    onClick = {
                        viewModel.stopAlarmSound()
                        viewModel.activeAlarmTask.value = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Dismiss Event", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.stopAlarmSound()
                        viewModel.activeAlarmTask.value = null
                        viewModel.addNotification("Quiet/Snoozed event reminder: \"${task.title}\"")
                    }
                ) {
                    Text("Snooze / Quiet", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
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
                        icon = { Icon(Icons.Filled.List, "Tasks") },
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
                        navController.navigate("login") {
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
                        val isLoggedIn = viewModel.currentUser.value != null
                        if (isLoggedIn) {
                            navController.navigate("dashboard") {
                                popUpTo("profile") { inclusive = false }
                            }
                        } else {
                            navController.navigate("login") {
                                popUpTo("onboarding1") { inclusive = true }
                            }
                        }
                    }
                )
            }

            // Authentication workflows
            composable("login") {
                LoginScreen(
                    viewModel = viewModel,
                    onNavigateRegister = { navController.navigate("signup") },
                    onNavigateForgot = { navController.navigate("forgot_password") },
                    onLoginSuccess = {
                        navController.navigate("dashboard") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("signup") {
                SignUpScreen(
                    viewModel = viewModel,
                    onNavigateLogin = { navController.navigate("login") },
                    onRegisterSuccess = {
                        navController.navigate("dashboard") {
                            popUpTo("signup") { inclusive = true }
                        }
                    }
                )
            }

            composable("forgot_password") {
                ForgotPasswordScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.navigate("login") { popUpTo("forgot_password") { inclusive = true } } }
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
                    onNavigateAdmin = { navController.navigate("admin_panel") },
                    onLogoutClick = { showLogoutDialog = true }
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

    // Logout confirmation prompt Dialog (Fulfills logout requirement)
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout") },
            text = { Text("Are you sure you want to logout?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logout()
                        showLogoutDialog = false
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueRed)
                ) {
                    Text("Logout", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
