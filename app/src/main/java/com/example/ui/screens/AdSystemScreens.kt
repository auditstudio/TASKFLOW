package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdCampaignEntity
import com.example.ui.TaskFlowViewModel
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSecondary
import kotlinx.coroutines.delay

// ==========================================================
// 1. ADVERTISER DASHBOARD SCREEN
// ==========================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvertiserDashboardScreen(
    viewModel: TaskFlowViewModel,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
    val campaigns by viewModel.allCampaigns.collectAsState()
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf("my_campaigns") } // "my_campaigns" or "create_campaign"

    // Form inputs
    var companyName by remember { mutableStateOf("") }
    var campaignTitle by remember { mutableStateOf("") }
    var campaignDesc by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var placementType by remember { mutableStateOf("Card") } // "Banner", "Card", "Featured"
    var themePreset by remember { mutableStateOf("tech") } // "tech", "productivity", "finance", "health"
    var campaignBudget by remember { mutableStateOf("") }

    // Checkout/Payment states
    var isPaying by remember { mutableStateOf(false) }
    var selectedGateway by remember { mutableStateOf("paystack") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var cardName by remember { mutableStateOf("") }
    var payStage by remember { mutableStateOf("") }
    var showOtp by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var showSuccess by remember { mutableStateOf(false) }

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
            // Header Custom App bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BluePrimary)
                }
                Text(
                    text = "Advertiser Center",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                // Small role badge
                Card(
                    colors = CardDefaults.cardColors(containerColor = BlueSecondary.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Partner Business",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Tab Bar
            TabRow(
                selectedTabIndex = if (selectedTab == "my_campaigns") 0 else 1,
                contentColor = BluePrimary,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == "my_campaigns",
                    onClick = { selectedTab = "my_campaigns" },
                    text = { Text("My Campaigns", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Filled.Campaign, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == "create_campaign",
                    onClick = { selectedTab = "create_campaign" },
                    text = { Text("New Campaign", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Filled.AddBusiness, contentDescription = null) }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (selectedTab == "my_campaigns") {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = "Campaign Performance Tracker",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        val myCampaigns = campaigns.filter { it.id > 3 || it.isPaid }
                        if (myCampaigns.isEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudOff,
                                        contentDescription = "No campaigns",
                                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Active Campaigns Yet",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = "Purchase a sponsored campaign placement to boost traffic and display to non-premium app users.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        } else {
                            myCampaigns.forEach { campaign ->
                                BusinessAdCampaignRow(campaign = campaign)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                } else {
                    // Create Campaign Form
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = "Sponsor New Applet Placement",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Fill in details, securely purchase the display contract, and your ad will instantly queue for Admin approval and dynamic rotation.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                        )

                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it },
                            label = { Text("Business/Advertiser Name") },
                            placeholder = { Text("e.g. Acme Corp") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        )

                        OutlinedTextField(
                            value = campaignTitle,
                            onValueChange = { campaignTitle = it },
                            label = { Text("Ad Title Heading") },
                            placeholder = { Text("e.g. Professional Coding Courses") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        )

                        OutlinedTextField(
                            value = campaignDesc,
                            onValueChange = { campaignDesc = it },
                            label = { Text("Ad Short Description") },
                            placeholder = { Text("Unlock your potential with dynamic professional workshops online.") },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            minLines = 2,
                            maxLines = 3
                        )

                        OutlinedTextField(
                            value = targetUrl,
                            onValueChange = { targetUrl = it },
                            label = { Text("Action Link / Target URL") },
                            placeholder = { Text("https://acmeworkshops.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        )

                        OutlinedTextField(
                            value = campaignBudget,
                            onValueChange = {
                                if (it.all { c -> c.isDigit() || c == '.' }) {
                                    campaignBudget = it
                                }
                            },
                            label = { Text("Campaign Budget ($)") },
                            placeholder = { Text("250.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                        )

                        // Placement Type Choice
                        Text(
                            text = "Choose Ad Layout Format",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Banner" to "Bottom/Top banner", "Card" to "Task List Card item", "Featured" to "Featured main panel").forEach { (type, desc) ->
                                FilterChip(
                                    selected = placementType == type,
                                    onClick = { placementType = type },
                                    label = { Text("$type ($desc)") }
                                )
                            }
                        }

                        // Theme Presets
                        Text(
                            text = "Design Aesthetic Motif",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("tech" to "Technology Slate", "productivity" to "Goal Emerald", "finance" to "Wealth Teal", "health" to "Wellness Lavender").forEach { (preset, label) ->
                                FilterChip(
                                    selected = themePreset == preset,
                                    onClick = { themePreset = preset },
                                    label = { Text(label) }
                                )
                            }
                        }

                        // Purchase Summary Button
                        Button(
                            onClick = {
                                if (companyName.isBlank() || campaignTitle.isBlank() || campaignDesc.isBlank() || targetUrl.isBlank() || campaignBudget.isBlank()) {
                                    Toast.makeText(context, "Please configure complete details for the ad campaign.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val budgetNum = campaignBudget.toDoubleOrNull() ?: 0.0
                                if (budgetNum <= 0.0) {
                                    Toast.makeText(context, "Budget must be greater than zero.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                // Trigger pay gateway logic
                                isPaying = true
                                payStage = "Ready to proceed"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                        ) {
                            Icon(Icons.Filled.Payment, "Pay")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Secure Ad Placement ($$campaignBudget)", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            }
        }

        // CO-INTEGRATED ADVERTISER GATEWAY SECURE PAYMENT MODAL
        if (isPaying) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Secure Checkout",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(onClick = { isPaying = false }) {
                                Icon(Icons.Filled.Close, "close")
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // Selected Gateway Selector
                        Row(
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedGateway == "paystack") Color(0xFFE0F2F1) else MaterialTheme.colorScheme.background)
                                    .clickable { selectedGateway = "paystack" }
                                    .border(1.dp, if (selectedGateway == "paystack") Color(0xFF009688) else Color.Transparent, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Paystack", fontWeight = FontWeight.Bold, color = if (selectedGateway == "paystack") Color(0xFF004D40) else Color.Gray, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedGateway == "flutterwave") Color(0xFFFFF3E0) else MaterialTheme.colorScheme.background)
                                    .clickable { selectedGateway = "flutterwave" }
                                    .border(1.dp, if (selectedGateway == "flutterwave") Color(0xFFFF9800) else Color.Transparent, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Flutterwave", fontWeight = FontWeight.Bold, color = if (selectedGateway == "flutterwave") Color(0xFFE65100) else Color.Gray, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = cardName,
                            onValueChange = { cardName = it },
                            label = { Text("Cardholder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )

                        OutlinedTextField(
                            value = cardNumber,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 16) cardNumber = it },
                            label = { Text("Card Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = cardExpiry,
                                onValueChange = { if (it.length <= 5) cardExpiry = it },
                                label = { Text("Expiry (MM/YY)") },
                                placeholder = { Text("12/28") },
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = cardCvv,
                                onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) cardCvv = it },
                                label = { Text("CVV") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (cardName.isBlank() || cardNumber.length < 15 || cardExpiry.isBlank() || cardCvv.length < 3) {
                                    Toast.makeText(context, "Please complete card authorizations.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                showOtp = true
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedGateway == "paystack") Color(0xFF009688) else Color(0xFFFF9800)
                            )
                        ) {
                            Text("Process Dynamic Settlement ($$campaignBudget)", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // VERIFICATION OTP MODAL WINDOW
        if (showOtp) {
            AlertDialog(
                onDismissRequest = { showOtp = false },
                title = { Text("3D-Secure Pin verification") },
                text = {
                    Column {
                        Text(
                            text = "A secure verification pin is sent. Confirm execution of campaign sponsor fees of $$campaignBudget",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 6) otpCode = it },
                            label = { Text("Enter OTP Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (otpCode.isBlank()) {
                                Toast.makeText(context, "Verify with valid credentials.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            showOtp = false
                            isPaying = false
                            showSuccess = true
                        }
                    ) {
                        Text("Confirm pin", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showOtp = false }) {
                        Text("Dismiss")
                    }
                }
            )
        }

        // SUCCESS CONFIRMED CONSOLE CELEBRATION
        if (showSuccess) {
            AlertDialog(
                onDismissRequest = { /* forced action */ },
                icon = { Icon(Icons.Filled.Verified, "", tint = Color(0xFF2E7D32), modifier = Modifier.size(48.dp)) },
                title = { Text("Placement Secured!", textAlign = TextAlign.Center) },
                text = {
                    Text(
                        text = "Payments processed completely through ${selectedGateway.uppercase()}. Your premium ad campaign '$campaignTitle' budget contract is active. Admin reviewer will publish live shortly.",
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val budgetNum = campaignBudget.toDoubleOrNull() ?: 100.0
                            viewModel.createAdCampaign(
                                advertiserName = companyName,
                                title = campaignTitle,
                                description = campaignDesc,
                                type = placementType,
                                targetUrl = targetUrl,
                                imageUrl = themePreset,
                                budget = budgetNum,
                                isPaid = true
                            ) {
                                showSuccess = false
                                companyName = ""
                                campaignTitle = ""
                                campaignDesc = ""
                                targetUrl = ""
                                campaignBudget = ""
                                selectedTab = "my_campaigns"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Return to Dashboard", color = Color.White)
                    }
                }
            )
        }
    }
}

@Composable
fun BusinessAdCampaignRow(campaign: AdCampaignEntity) {
    val themeColor = when (campaign.imageUrl.lowercase()) {
        "tech" -> Color(0xFF0D47A1)
        "productivity" -> Color(0xFF2E7D32)
        "finance" -> Color(0xFF00695C)
        "health" -> Color(0xFF6A1B9A)
        else -> BluePrimary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(campaign.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(campaign.advertiserName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when (campaign.status) {
                                "Approved" -> Color(0xFFE8F5E9)
                                "Pending" -> Color(0xFFFFF3E0)
                                else -> Color(0xFFFFEBEE)
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = campaign.status.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = when (campaign.status) {
                            "Approved" -> Color(0xFF2E7D32)
                            "Pending" -> Color(0xFFEF6C00)
                            else -> Color(0xFFC62828)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(campaign.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatsMini(label = "Views", valStr = "${campaign.viewsCount}")
                StatsMini(label = "Clicks", valStr = "${campaign.clicksCount}")
                StatsMini(label = "Format", valStr = campaign.type)
                StatsMini(label = "Budget", valStr = "$${campaign.budget}")
            }
        }
    }
}

@Composable
fun StatsMini(label: String, valStr: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Color.Gray)
        Text(valStr, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
    }
}


// ==========================================================
// 2. ADMIN AD APPROVAL CONTROL PANEL SCREEN
// ==========================================================
@Composable
fun AdminPanelScreen(
    viewModel: TaskFlowViewModel,
    onBack: () -> Unit
) {
    val campaigns by viewModel.allCampaigns.collectAsState()
    val scrollState = rememberScrollState()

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
            // Header block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BluePrimary)
                }
                Text(
                    text = "System Admin Center",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFC62828))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("ADM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Sponsor Placement Review System",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Verify business content details and budget transactions before pushing ads live onto user rosters.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                val pendingCampaigns = campaigns.filter { it.status == "Pending" }
                val approvedCampaigns = campaigns.filter { it.status == "Approved" }
                val rejectedCampaigns = campaigns.filter { it.status == "Rejected" }

                // Section 1: Pending Requests
                Text(
                    text = "Awaiting Verification Review (${pendingCampaigns.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BlueSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                if (pendingCampaigns.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                    ) {
                        Text(
                            text = "Zero pending validation requests. App is operating securely.",
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    pendingCampaigns.forEach { campaign ->
                        AdminCampaignReviewCard(
                            campaign = campaign,
                            onApprove = { viewModel.updateAdCampaignStatus(campaign, "Approved") },
                            onReject = { viewModel.updateAdCampaignStatus(campaign, "Rejected") }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Section 2: Approved / System Rostered
                Text(
                    text = "Operating In Rotation (${approvedCampaigns.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF2E7D32),
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                if (approvedCampaigns.isEmpty()) {
                    Text("No published campaigns in active rotation.", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 24.dp))
                } else {
                    approvedCampaigns.forEach { camp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, Color(0xFF2E7D32).copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(camp.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${camp.advertiserName} • Budget: $${camp.budget}", fontSize = 11.sp, color = Color.Gray)
                            }
                            IconButton(onClick = { viewModel.updateAdCampaignStatus(camp, "Rejected") }) {
                                Icon(Icons.Filled.Pause, "pause and pull back", tint = Color.Gray)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Section 3: Rejected / Archival Logs
                if (rejectedCampaigns.isNotEmpty()) {
                    Text(
                        text = "Rejected Campaigns / Pulled Back",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFC62828),
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    rejectedCampaigns.forEach { camp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(camp.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Gray)
                                Text(camp.advertiserName, fontSize = 11.sp, color = Color.Gray)
                            }
                            TextButton(onClick = { viewModel.updateAdCampaignStatus(camp, "Approved") }) {
                                Text("Re-Approve", fontSize = 11.sp, color = Color(0xFF2E7D32))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCampaignReviewCard(
    campaign: AdCampaignEntity,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, BlueSecondary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(campaign.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("By ${campaign.advertiserName}", fontSize = 11.sp, color = Color.Gray)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE0F7FA))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(campaign.type, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color(0xFF006064))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(campaign.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))

            Spacer(modifier = Modifier.height(6.dp))

            Text("Action Target: ${campaign.targetUrl}", fontSize = 11.sp, color = BluePrimary)

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.AccountBalanceWallet, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Contract Budget Proposal: $${campaign.budget} USD (Paid)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                    border = BorderStroke(1.dp, Color(0xFFC62828))
                ) {
                    Text("Reject", fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onApprove,
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Approve & Publish", fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}


// ==========================================================
// 3. DYNAMIC SPONSORED ADS DISPLAY RENDERING SYSTEM
// ==========================================================

@Composable
fun SponsoredCardInTaskList(
    campaign: AdCampaignEntity,
    viewModel: TaskFlowViewModel
) {
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(campaign.id) {
        viewModel.trackCampaignView(campaign.id)
    }

    val themeColor = when (campaign.imageUrl.lowercase()) {
        "tech" -> Color(0xFF0D47A1)
        "productivity" -> Color(0xFF2E7D32)
        "finance" -> Color(0xFF00695C)
        "health" -> Color(0xFF6A1B9A)
        else -> BluePrimary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                viewModel.trackCampaignClick(campaign.id)
                try {
                    uriHandler.openUri(campaign.targetUrl)
                } catch (e: Exception) {
                    // fall back
                }
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = themeColor.copy(alpha = 0.05f)),
        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(themeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = campaign.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Sponsored Content • ${campaign.advertiserName}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = Color.Gray
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Gray.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Ad", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = campaign.description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.align(Alignment.End),
                shape = RoundedCornerShape(8.dp),
                color = themeColor
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Learn More", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}
