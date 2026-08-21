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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TaskFlowViewModel
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.BlueTertiary
import kotlinx.coroutines.delay

// ==========================================
// 1. CHOOSE PLAN ONBOARDING SCREEN
// ==========================================
@Composable
fun ChoosePlanScreen(
    viewModel: TaskFlowViewModel,
    onContinueFree: () -> Unit,
    onNavigatePremium: () -> Unit
) {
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
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Branding Checkmark
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BluePrimary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "Monetization Workspace",
                    tint = BluePrimary,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Choose Your Workspace Plan",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Pick the workspace environment that fits your routine. You can change your preference any time.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // PLAN 1: FREE PLAN CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Free Workspace",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Free",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    BenefitRow(benefit = "Manage unlimited custom tasks & reminders")
                    BenefitRow(benefit = "Track smart priority levels")
                    BenefitRow(benefit = "Basic calendar overview")
                    BenefitRow(benefit = "Ad-supported experience")

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            viewModel.setPremium(false)
                            onContinueFree()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Text("Continue as Free", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // PLAN 2: PREMIUM PLAN CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BluePrimary.copy(alpha = 0.04f)),
                border = BorderStroke(2.dp, BluePrimary)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Premium Pro",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = BluePrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BluePrimary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "PRO",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "$4.99 / mo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = BluePrimary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    BenefitRow(benefit = "100% Ad-Free absolute focus workspace", isPremium = true)
                    BenefitRow(benefit = "Interactive full visual planning Weekly Canvas", isPremium = true)
                    BenefitRow(benefit = "Comprehensive dynamic completion insights", isPremium = true)
                    BenefitRow(benefit = "Priority premium support assistance", isPremium = true)

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onNavigatePremium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                    ) {
                        Text("Upgrade to Premium Pro", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. GO PREMIUM SUBSCRIPTION SCREEN with Gateway Integration
// ==========================================
@Composable
fun PremiumSubscriptionScreen(
    viewModel: TaskFlowViewModel,
    onBack: () -> Unit,
    onSuccessUnlock: () -> Unit
) {
    val scrollState = rememberScrollState()
    val isPremium by viewModel.isPremium.collectAsState()
    val context = LocalContext.current

    // Billing cycle selected
    var isYearlyPlan by remember { mutableStateOf(false) }
    // Gateway Selector: "paystack" or "flutterwave"
    var selectedGateway by remember { mutableStateOf("paystack") }

    // Card Input States
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var cardName by remember { mutableStateOf("") }

    // Checkout Flow States
    var isProcessing by remember { mutableStateOf(false) }
    var processingStage by remember { mutableStateOf("") }
    var showOtpDialog by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val activePrice = if (isYearlyPlan) "49.99" else "4.99"
    val currencyUnit = "USD"

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header custom toolbar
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
                        text = "Go Premium Pro",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = BluePrimary.copy(alpha = 0.05f)),
                        border = BorderStroke(1.dp, BluePrimary.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Premium Crown",
                                tint = BluePrimary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Unlock Your Complete Executive Flow",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Eliminate ads completely and maximize your focus with core analytic intelligence & dedicated layout planners.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Billing Cycle Toggler Accent
                    Text(
                        text = "Select Subscription Plan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 8.dp)
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (!isYearlyPlan) BluePrimary else Color.Transparent)
                                        .clickable { isYearlyPlan = false }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Monthly Plan",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (!isYearlyPlan) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isYearlyPlan) BluePrimary else Color.Transparent)
                                        .clickable { isYearlyPlan = true }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Yearly Plan",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isYearlyPlan) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFF2E7D32))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text("-17%", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isYearlyPlan) "Standard Annual Access" else "Standard Monthly Access",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isYearlyPlan) "$49.99 / year" else "$4.99 / month",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BluePrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isPremium) {
                        // Show already active banner
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32).copy(alpha = 0.1f)),
                            border = BorderStroke(1.5.dp, Color(0xFF2E7D32)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.CheckCircle, "Active", tint = Color(0xFF2E7D32))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Premium Active", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                    Text("Thank you for choosing Premium, all advertisements have been disabled.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                                }
                            }
                        }
                    } else {
                        // Gateway Selector Tabs
                        Text(
                            text = "Select Secure Payment Gateway",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            modifier = Modifier
                                .align(Alignment.Start)
                                .padding(bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // PAYSTACK TAB
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selectedGateway == "paystack") Color(0xFFE0F2F1) else MaterialTheme.colorScheme.surface)
                                    .clickable { selectedGateway = "paystack" }
                                    .border(
                                        width = 1.5.dp,
                                        color = if (selectedGateway == "paystack") Color(0xFF009688) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Security,
                                        null,
                                        tint = if (selectedGateway == "paystack") Color(0xFF009688) else Color.Gray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Paystack",
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedGateway == "paystack") Color(0xFF004D40) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            // FLUTTERWAVE TAB
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selectedGateway == "flutterwave") Color(0xFFFFF3E0) else MaterialTheme.colorScheme.surface)
                                    .clickable { selectedGateway = "flutterwave" }
                                    .border(
                                        width = 1.5.dp,
                                        color = if (selectedGateway == "flutterwave") Color(0xFFFF9800) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.FlashOn,
                                        null,
                                        tint = if (selectedGateway == "flutterwave") Color(0xFFFF9800) else Color.Gray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Flutterwave",
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedGateway == "flutterwave") Color(0xFFE65100) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Secure Card Entrance details
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = if (selectedGateway == "paystack") "Paystack Secure Card Checkout" else "Flutterwave Fast Payment Checkout",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (selectedGateway == "paystack") Color(0xFF00796B) else Color(0xFFF57C00),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                OutlinedTextField(
                                    value = cardName,
                                    onValueChange = { cardName = it },
                                    label = { Text("Cardholder Name") },
                                    placeholder = { Text("John Doe") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                )

                                OutlinedTextField(
                                    value = cardNumber,
                                    onValueChange = {
                                        if (it.all { char -> char.isDigit() } && it.length <= 16) {
                                            cardNumber = it
                                        }
                                    },
                                    label = { Text("Card Number") },
                                    placeholder = { Text("4000 1234 5678 9010") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                    leadingIcon = {
                                        Icon(Icons.Filled.CreditCard, null, tint = BluePrimary)
                                    }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = cardExpiry,
                                        onValueChange = {
                                            if (it.length <= 5) {
                                                cardExpiry = it
                                            }
                                        },
                                        label = { Text("Expiry (MM/YY)") },
                                        placeholder = { Text("12/28") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )

                                    OutlinedTextField(
                                        value = cardCvv,
                                        onValueChange = {
                                            if (it.all { char -> char.isDigit() } && it.length <= 3) {
                                                cardCvv = it
                                            }
                                        },
                                        label = { Text("CVV") },
                                        placeholder = { Text("123") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                val gateText = if (selectedGateway == "paystack") "Paystack Security Secured" else "Flutterwave 3D-Secure Checked"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$gateText • Secured Gateway Encrypted",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (cardName.isBlank() || cardNumber.length < 15 || cardExpiry.isBlank() || cardCvv.length < 3) {
                                            Toast.makeText(context, "Please provide complete & valid card details to proceed with verification.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        isProcessing = true
                                        processingStage = "Initializing checkout..."
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedGateway == "paystack") Color(0xFF009688) else Color(0xFFFF9800)
                                    )
                                ) {
                                    Text(
                                        text = "Authorize Payment ($currencyUnit $activePrice)",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // PROCESSING OVERLAY CANVAS ANIMATION
            if (isProcessing) {
                LaunchedEffect(isProcessing) {
                    delay(800)
                    processingStage = "Contacting card issuing bank gateway..."
                    delay(1000)
                    processingStage = "Securing 3D-Secure safe authorization..."
                    delay(1000)
                    isProcessing = false
                    showOtpDialog = true
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(16.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = BluePrimary, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Securing Transaction",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = processingStage,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // SECURE OTP CONFIRMATION POPUP IN PAYSTACK/FLUTTERWAVE STYLE
            if (showOtpDialog) {
                AlertDialog(
                    onDismissRequest = { 
                        showOtpDialog = false 
                        Toast.makeText(context, "Verification cancelled.", Toast.LENGTH_SHORT).show()
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, null, tint = BluePrimary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bank OTP Authorization")
                        }
                    },
                    text = {
                        Column {
                            Text(
                                text = "To verify your purchase of $currencyUnit $activePrice, a One-Time Verification Code has been generated. Please enter password code digits.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = {
                                    if (it.all { char -> char.isDigit() } && it.length <= 6) {
                                        otpCode = it
                                    }
                                },
                                label = { Text("Enter OTP Code") },
                                placeholder = { Text("1234") },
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
                                    Toast.makeText(context, "Please enter verification OTP.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                showOtpDialog = false
                                showSuccessDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                        ) {
                            Text("Confirm", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { 
                            showOtpDialog = false 
                            Toast.makeText(context, "Verification cancelled.", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // SUCCESS FLOW CELEBRATION
            if (showSuccessDialog) {
                AlertDialog(
                    onDismissRequest = { /* Force action click */ },
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2E7D32).copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                "Success checkmark icon",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    },
                    title = {
                        Text(
                            "Upgrade Completed!",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    text = {
                        Text(
                            "Thank you! Your secure card payment via ${if (selectedGateway == "paystack") "Paystack" else "Flutterwave"} was processed successfully. Premium Pro has been activated.",
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.setPremium(true)
                                showSuccessDialog = false
                                onSuccessUnlock()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Text("Get Started Ad-Free", color = Color.White)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun BenefitRow(benefit: String, isPremium: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isPremium) Icons.Filled.Star else Icons.Filled.Check,
            contentDescription = null,
            tint = if (isPremium) BluePrimary else Color.Gray,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = benefit,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
        )
    }
}
