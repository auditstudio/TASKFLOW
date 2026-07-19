package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.BlueTertiary
import kotlinx.coroutines.delay

// ==========================================
// 1. SPLASH SCREEN
// ==========================================
@Composable
fun SplashScreen(
    onNavigateNext: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(3000)
        onNavigateNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(1200))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                // Glow logo checkmark container
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(BlueTertiary.copy(alpha = 0.3f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(BluePrimary, BlueTertiary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = "TaskFlow Logo",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "TaskFlow",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Organize Your Day, Achieve Your Goals",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(48.dp))

                CircularProgressIndicator(
                    color = BluePrimary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Elegant "design by auditstudio" overlay text at the bottom safety area
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "design by",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = "auditstudio",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = BluePrimary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                )
            }
        }
    }
}

// ==========================================
// 2. ONBOARDING SCREEN 1
// ==========================================
@Composable
fun OnboardingScreen1(
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    OnboardingBaseLayout(
        title = "Stay Organized",
        description = "Manage all your daily tasks in one place and never miss important deadlines.",
        illustrationType = IllustrationType.ORGANIZER,
        onNext = onNext,
        onSkip = onSkip,
        step = 1
    )
}

// ==========================================
// 3. ONBOARDING SCREEN 2
// ==========================================
@Composable
fun OnboardingScreen2(
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    OnboardingBaseLayout(
        title = "Track Your Progress",
        description = "Monitor completed tasks and stay motivated with productivity insights.",
        illustrationType = IllustrationType.ANALYTICS,
        onNext = onNext,
        onBack = onBack,
        onSkip = onSkip,
        step = 2
    )
}

// ==========================================
// 4. ONBOARDING SCREEN 3
// ==========================================
@Composable
fun OnboardingScreen3(
    onGetStarted: () -> Unit,
    onBack: () -> Unit
) {
    OnboardingBaseLayout(
        title = "Achieve More",
        description = "Set priorities, reminders, and achieve your goals faster.",
        illustrationType = IllustrationType.ACHIEVEMENT,
        onNext = onGetStarted,
        onBack = onBack,
        step = 3
    )
}

// ==========================================
// 5. HELPER BASE LAYOUT & ILLUSTRATIONS
// ==========================================
enum class IllustrationType {
    ORGANIZER, ANALYTICS, ACHIEVEMENT
}

@Composable
fun OnboardingBaseLayout(
    title: String,
    description: String,
    illustrationType: IllustrationType,
    onNext: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null,
    step: Int
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .navigationBarsPadding()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Skip button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (onSkip != null && step < 3) {
                    TextButton(onClick = onSkip) {
                        Text(
                            text = "Skip",
                            color = BluePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Central Illustration Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                OnboardingIllustration(type = illustrationType)
            }

            // Bottom informational and navigation area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Steps Indicator Pill dots
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    repeat(3) { idx ->
                        val active = idx == (step - 1)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = if (active) 24.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (active) BluePrimary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f))
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        lineHeight = 22.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(40.dp))

                // Bottom Action buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = if (onBack != null) Arrangement.SpaceBetween else Arrangement.Center
                ) {
                    if (onBack != null) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BluePrimary
                            )
                        ) {
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                    }

                    Button(
                        onClick = onNext,
                        modifier = Modifier
                            .weight(if (onBack != null) 1.2f else 1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BluePrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (step == 3) "Get Started" else "Next",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            if (step < 3) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Next Icon",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun OnboardingIllustration(type: IllustrationType) {
    Canvas(
        modifier = Modifier
            .size(240.dp)
    ) {
        val width = size.width
        val height = size.height
        val center = androidx.compose.ui.geometry.Offset(width / 2f, height / 2f)

        when (type) {
            IllustrationType.ORGANIZER -> {
                // Background decorative circle glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BluePrimary.copy(alpha = 0.15f), Color.Transparent)
                    ),
                    radius = width * 0.5f,
                    center = center
                )
                // Draw organizer checklist background
                val docWidth = width * 0.55f
                val docHeight = height * 0.70f
                val docX = (width - docWidth) / 2f
                val docY = (height - docHeight) / 2f
                
                // Draw document shield base
                drawRoundRect(
                    color = BlueSecondary.copy(alpha = 0.1f),
                    size = size.copy(width = docWidth, height = docHeight),
                    topLeft = androidx.compose.ui.geometry.Offset(docX, docY),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
                )

                // Doc borders
                drawRoundRect(
                    color = BlueSecondary.copy(alpha = 0.3f),
                    size = size.copy(width = docWidth, height = docHeight),
                    topLeft = androidx.compose.ui.geometry.Offset(docX, docY),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
                    style = Stroke(width = 4f)
                )

                // List lines & checkmarks
                val startX = docX + 32f
                val endX = docX + docWidth - 32f
                val spaceY = docHeight / 5f

                for (i in 1..3) {
                    val lineY = docY + i * spaceY
                    // Draw checkbox
                    drawRoundRect(
                        color = if (i < 3) BluePrimary else BlueSecondary.copy(alpha = 0.5f),
                        topLeft = androidx.compose.ui.geometry.Offset(startX, lineY - 12f),
                        size = androidx.compose.ui.geometry.Size(24f, 24f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                    // Draw text line indicator
                    drawLine(
                        color = if (i < 3) BluePrimary.copy(alpha = 0.7f) else BlueSecondary.copy(alpha = 0.4f),
                        start = androidx.compose.ui.geometry.Offset(startX + 40f, lineY),
                        end = androidx.compose.ui.geometry.Offset(endX - 20f, lineY),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }

                // Foreground floating checkmark
                drawCircle(
                    color = BluePrimary,
                    radius = 24f,
                    center = androidx.compose.ui.geometry.Offset(docX + docWidth - 10f, docY + 40f)
                )
                // Draw check checkmark in circle
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(docX + docWidth - 20f, docY + 40f)
                    lineTo(docX + docWidth - 12f, docY + 48f)
                    lineTo(docX + docWidth - 2f, docY + 34f)
                }
                drawPath(
                    path = path,
                    color = Color.White,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
            IllustrationType.ANALYTICS -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BlueTertiary.copy(alpha = 0.15f), Color.Transparent)
                    ),
                    radius = width * 0.5f,
                    center = center
                )

                // Draw graph board
                val docX = width * 0.25f
                val docY = height * 0.25f
                val docW = width * 0.5f
                val docH = height * 0.5f

                // Draw base grids
                drawLine(
                    color = BlueSecondary.copy(alpha = 0.2f),
                    start = androidx.compose.ui.geometry.Offset(docX, docY + docH),
                    end = androidx.compose.ui.geometry.Offset(docX + docW, docY + docH),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = BlueSecondary.copy(alpha = 0.2f),
                    start = androidx.compose.ui.geometry.Offset(docX, docY),
                    end = androidx.compose.ui.geometry.Offset(docX, docY + docH),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )

                // Draw bars of completed progress
                val barW = 32f
                val barMaxH = docH - 40f
                val bars = listOf(0.4f, 0.7f, 0.5f, 0.9f)
                val spacing = (docW - bars.size * barW) / (bars.size + 1)

                bars.forEachIndexed { idx, heightPct ->
                    val bX = docX + spacing + idx * (barW + spacing)
                    val bH = barMaxH * heightPct
                    val bY = docY + docH - bH

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(BluePrimary, BlueTertiary)
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(bX, bY),
                        size = androidx.compose.ui.geometry.Size(barW, bH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                    )
                }
            }
            IllustrationType.ACHIEVEMENT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BluePrimary.copy(alpha = 0.2f), Color.Transparent)
                    ),
                    radius = width * 0.5f,
                    center = center
                )

                // Draw Trophy / Goal target bullseye
                val innerR = width * 0.15f
                val midR = width * 0.3f
                val outerR = width * 0.42f

                drawCircle(
                    color = BluePrimary.copy(alpha = 0.05f),
                    radius = outerR,
                    center = center
                )
                drawCircle(
                    color = BlueSecondary.copy(alpha = 0.1f),
                    radius = midR,
                    center = center,
                    style = Stroke(width = 6f)
                )
                drawCircle(
                    color = BluePrimary,
                    radius = innerR,
                    center = center
                )

                // Arrow striking bullseye
                drawLine(
                    color = BlueTertiary,
                    start = androidx.compose.ui.geometry.Offset(width * 0.2f, height * 0.8f),
                    end = androidx.compose.ui.geometry.Offset(center.x - 10f, center.y + 10f),
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )

                // Sparkles around target center
                drawCircle(color = BlueTertiary, radius = 6f, center = androidx.compose.ui.geometry.Offset(center.x - 80f, center.y - 60f))
                drawCircle(color = BlueTertiary, radius = 6f, center = androidx.compose.ui.geometry.Offset(center.x + 80f, center.y + 40f))
            }
        }
    }
}
