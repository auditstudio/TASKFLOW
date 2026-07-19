package com.example.ui.screens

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import com.example.data.NotificationEntity
import com.example.ui.AdManager
import com.example.ui.TaskFlowViewModel
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.OverdueRed

// ==========================================
// 1. PROFILE SCREEN
// ==========================================
@Composable
fun ProfileScreen(
    viewModel: TaskFlowViewModel,
    onNavigateSettings: () -> Unit,
    onNavigatePremium: () -> Unit,
    onNavigateAdvertiser: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePassDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Core Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "My Profile",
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
            // Profile Card Details
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Profile Avatar Selection header indicators
                    AvatarSelectionRow(
                        selectedAvatar = currentUser?.profilePhoto ?: "avatar_1",
                        onSelected = { avatar ->
                            viewModel.updateProfile(
                                fullname = currentUser?.fullname ?: "",
                                email = currentUser?.email ?: "",
                                profilePhoto = avatar
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = currentUser?.fullname ?: "Productive User",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )

                    Text(
                        text = currentUser?.email ?: "auditinegedu@gmail.com",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Premium Advertisement Settings
            val isPremium by viewModel.isPremium.collectAsState()
            val activity = (LocalContext.current as? Activity)
            val CompleteGreen = Color(0xFF2E7D32)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPremium) CompleteGreen.copy(alpha = 0.1f) else BluePrimary.copy(alpha = 0.05f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp, 
                    if (isPremium) CompleteGreen else BluePrimary.copy(alpha = 0.3f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Premium Status",
                                tint = if (isPremium) CompleteGreen else BluePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isPremium) "Premium Active" else "Go Ad-Free",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPremium) CompleteGreen else BluePrimary)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isPremium) "ACTIVE" else "UPGRADE",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Text(
                        text = if (isPremium) 
                            "Congratulations! Your workspace is fully ad-free. Enjoy unrestricted focus, visual weekly calendars, and advanced productivity analytics." 
                            else "Remove all sticky banner advertisements and unlock interstitial rewards by choosing optional monetization tasks.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 10.dp, bottom = 14.dp)
                    )
                    
                    if (!isPremium) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    activity?.let { act ->
                                        AdManager.showRewarded(
                                            act,
                                            onRewardEarned = {
                                                viewModel.setPremium(true)
                                                AdManager.loadInterstitial(act)
                                            },
                                            onAdDismissed = {}
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1.2f).height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                            ) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = "Ad Reward", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlock with Ad", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                            
                            Button(
                                onClick = onNavigatePremium,
                                modifier = Modifier.weight(1f).height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = "Subscribe", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Subscribe", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                viewModel.setPremium(false)
                            },
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Text("Reset Premium Mode (Demo)", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Menu Items List row cards
            Text("Account Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    ProfileMenuItem(icon = Icons.Filled.Person, title = "Edit Profile Info") {
                        showEditProfileDialog = true
                    }
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ProfileMenuItem(icon = Icons.Filled.Lock, title = "Change Secret Password") {
                        showChangePassDialog = true
                    }
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ProfileMenuItem(icon = Icons.Filled.Settings, title = "Preferences & Settings") {
                        onNavigateSettings()
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Device Aesthetics", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = "dark mode",
                            tint = BluePrimary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Dark Mode Theme", fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isDark,
                        onCheckedChange = { viewModel.toggleDarkMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary, checkedTrackColor = BluePrimary.copy(alpha = 0.3f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Enterprise & Sponsor Systems", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    ProfileMenuItem(icon = Icons.Filled.Campaign, title = "Advertiser Hub (Sponsor Ads)") {
                        onNavigateAdvertiser()
                    }
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ProfileMenuItem(icon = Icons.Filled.AdminPanelSettings, title = "System Admin Board (Review Ads)") {
                        onNavigateAdmin()
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Support Details", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    ProfileMenuItem(icon = Icons.Filled.Help, title = "Help & Support") {}
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ProfileMenuItem(icon = Icons.Filled.Security, title = "Privacy Policy") {}
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ProfileMenuItem(icon = Icons.Filled.Output, title = "Log Out Account", textColor = OverdueRed) {
                        onLogoutClick()
                    }
                }
            }

            Spacer(modifier = Modifier.height(120.dp))
        }
    }

    // Edit Profile Popup dialogs
    if (showEditProfileDialog) {
        var newName by remember { mutableStateOf(currentUser?.fullname ?: "") }
        var newEmail by remember { mutableStateOf(currentUser?.email ?: "") }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile Info") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("Email Address") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(newName, newEmail, currentUser?.profilePhoto ?: "avatar_1")
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                ) {
                    Text("Save Changes", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Change Password Dialogs
    if (showChangePassDialog) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var passError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePassDialog = false },
            title = { Text("Change Password") },
            text = {
                Column {
                    if (passError != null) {
                        Text(passError ?: "", color = OverdueRed, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password (min 8 chars)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ok = viewModel.changePassword(oldPass, newPass)
                        if (ok) {
                            showChangePassDialog = false
                        } else {
                            passError = "Invalid conditions. Ensure matching passwords and 8+ characters length."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                ) {
                    Text("Update", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePassDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ProfileMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (textColor == OverdueRed) OverdueRed else BluePrimary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, fontWeight = FontWeight.SemiBold, color = textColor)
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
        )
    }
}

@Composable
fun AvatarSelectionRow(
    selectedAvatar: String,
    onSelected: (String) -> Unit
) {
    val avatarsList = listOf("avatar_1", "avatar_2", "avatar_3", "avatar_4")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Select Avatar Theme", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            avatarsList.forEach { avatar ->
                val active = avatar == selectedAvatar
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelected(avatar) }
                        .background(
                            color = if (active) BluePrimary.copy(alpha = 0.3f) else Color.Transparent,
                            shape = CircleShape
                        )
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.screens.AvatarView(avatarId = avatar, size = 40.dp)
                }
            }
        }
    }
}

// ==========================================
// 2. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(
    viewModel: TaskFlowViewModel,
    onNavigatePremium: () -> Unit,
    onBack: () -> Unit
) {
    val currentLang by viewModel.language.collectAsState()
    val is24Hr by viewModel.timeFormat24.collectAsState()
    val remindersEn by viewModel.remindersEnabled.collectAsState()
    val dailyDigest by viewModel.dailySummaryEnabled.collectAsState()

    var showLanguageExpanded by remember { mutableStateOf(false) }
    val languagesList = listOf("English", "Spanish", "French", "German")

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, "back", tint = BluePrimary)
                }
                Text("Settings Preferences", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                // Section 0: Monetization Choices
                Text("Monetization & Plan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BlueSecondary, modifier = Modifier.padding(bottom = 8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigatePremium() }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WorkspacePremium, "premium", tint = BluePrimary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = if (viewModel.isPremium.collectAsState().value) "Manage Premium Subscription" else "Upgrade to Premium (Ad-Free)",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, "go", tint = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section 1: General Specs
                Text("General Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BlueSecondary, modifier = Modifier.padding(bottom = 8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        // Language Drop choices
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLanguageExpanded = true }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Translate, "lang", tint = BluePrimary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("App Language", fontWeight = FontWeight.SemiBold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(currentLang, color = Color.Gray, fontSize = 14.sp)
                                Icon(Icons.Filled.ArrowDropDown, "down", tint = Color.Gray)
                            }
                        }
                        DropdownMenu(
                            expanded = showLanguageExpanded,
                            onDismissRequest = { showLanguageExpanded = false }
                        ) {
                            languagesList.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
                                    onClick = {
                                        viewModel.setLanguage(lang)
                                        showLanguageExpanded = false
                                    }
                                )
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                        // Mode selectors format
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AvTimer, "hours", tint = BluePrimary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("24-Hour Format", fontWeight = FontWeight.SemiBold)
                            }
                            Switch(
                                checked = is24Hr,
                                onCheckedChange = { viewModel.setTimeFormat(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section 2: Alerts Config
                Text("Notification Alerts", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BlueSecondary, modifier = Modifier.padding(bottom = 8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.NotificationsActive, "remind", tint = BluePrimary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Enable Due Reminders", fontWeight = FontWeight.SemiBold)
                            }
                            Switch(
                                checked = remindersEn,
                                onCheckedChange = { viewModel.toggleReminders(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Summarize, "summary", tint = BluePrimary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Daily Summary Email", fontWeight = FontWeight.SemiBold)
                            }
                            Switch(
                                checked = dailyDigest,
                                onCheckedChange = { viewModel.toggleDailySummary(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = BluePrimary)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. NOTIFICATIONS LISTS SCREEN
// ==========================================
@Composable
fun NotificationsScreen(
    viewModel: TaskFlowViewModel,
    onBack: () -> Unit
) {
    val list by viewModel.notifications.collectAsState()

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, "back", tint = BluePrimary)
                    }
                    Text("System Alerts", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                if (list.isNotEmpty()) {
                    TextButton(onClick = { viewModel.markNotificationsAsRead() }) {
                        Text("Clear All", color = BluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (list.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Check, "clean", tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No notifications yet.", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { notif ->
                        NotificationCard(
                            notification = notif,
                            onDelete = { viewModel.deleteNotification(notif.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    notification: NotificationEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.status == 0) BluePrimary.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (notification.status == 0) BluePrimary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (notification.status == 0) Icons.Filled.Mail else Icons.Filled.Drafts,
                        contentDescription = "Alert icon",
                        tint = if (notification.status == 0) Color.White else Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = notification.message,
                        fontWeight = if (notification.status == 0) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, "delete alerts", tint = Color.Gray, modifier = Modifier.size(20.dp))
            }
        }
    }
}
