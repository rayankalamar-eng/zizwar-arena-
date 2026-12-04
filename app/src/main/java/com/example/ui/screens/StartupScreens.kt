package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssetLoadProgress
import com.example.i18n.LocalizedStrings
import com.example.model.AuthProvider
import com.example.ui.components.GoldEsportsButton
import com.example.ui.components.NeonOnlineIcon
import com.example.ui.theme.*

@Composable
fun LoadingFlythroughOverlay(
    progress: AssetLoadProgress,
    strings: LocalizedStrings,
    onRetryLoad: (liteMode: Boolean) -> Unit = {}
) {
    val animPct by animateFloatAsState(targetValue = progress.percent / 100f, label = "loadPct")
    val infinite = rememberInfiniteTransition(label = "neonSweep")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "ringSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x33050B1C),
                        Color.Transparent,
                        Color(0x99060914)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(22.dp)
    ) {
        // Animated Neon Cyber Reticle & Title Banner Top-Left
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    rotate(spinDeg) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(ArenaCyan, ArenaGoldBright, ArenaCrimson, ArenaCyan)),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                        )
                    }
                    rotate(-spinDeg * 1.4f) {
                        drawCircle(
                            color = ArenaGoldBright.copy(alpha = 0.55f * pulse),
                            radius = size.minDimension * 0.34f,
                            style = Stroke(width = 2f)
                        )
                    }
                }
                NeonOnlineIcon(
                    svgId = "icon_crosshair",
                    fallbackIcon = Icons.Filled.GpsFixed,
                    contentDescription = null,
                    tint = ArenaGoldBright,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column {
                Text(
                    text = "ZIZWAR ARENA",
                    color = ArenaGoldBright,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ArenaCyan.copy(alpha = 0.22f))
                            .border(1.dp, ArenaCyan.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "3D BATTLE ROYALE • 60 FPS",
                            color = ArenaCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "${progress.cachedCount}/${progress.totalCount} ASSETS",
                        color = ArenaGoldBright.copy(alpha = pulse),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bold Glowing Neon Gold & Cyan Progress Panel
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ArenaObsidian.copy(alpha = 0.88f),
                            Color(0xDF101935),
                            ArenaObsidian.copy(alpha = 0.88f)
                        )
                    )
                )
                .border(
                    width = 1.8.dp,
                    brush = Brush.horizontalGradient(listOf(ArenaCyan, ArenaGoldBright, ArenaCyan)),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(ArenaCyan.copy(alpha = pulse))
                    )
                    Text(
                        text = progress.statusText,
                        color = ArenaWhite,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${progress.percent}%",
                    color = ArenaGoldBright,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("loading_percentage")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(13.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF070B16))
                    .border(1.dp, ArenaCyan.copy(alpha = 0.45f), CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animPct.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ArenaCyan, ArenaEmerald, ArenaGold, ArenaGoldBright)
                            )
                        )
                )
            }
            Text(
                text = strings.loadingAssets,
                color = ArenaCyan.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall
            )
            if (progress.errorMessage != null) {
                Text(
                    text = progress.errorMessage,
                    color = ArenaCrimson,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldEsportsButton(
                        text = "Retry",
                        onClick = { onRetryLoad(false) },
                        modifier = Modifier.weight(1f),
                        testTag = "retry_load_button"
                    )
                    OutlinedButton(
                        onClick = { onRetryLoad(true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lite_mode_button"),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, ArenaCyan)
                    ) {
                        Text("Lite Mode", color = ArenaCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AgeGateDialogOverlay(
    strings: LocalizedStrings,
    onYes: () -> Unit,
    onNoExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.80f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ArenaSurface)
                .border(2.dp, ArenaGold, RoundedCornerShape(18.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = strings.ageGateTitle,
                tint = ArenaGoldBright,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = strings.ageGateTitle,
                color = ArenaGoldBright,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = strings.ageGateQuestion,
                color = ArenaWhite,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedButton(
                    onClick = onNoExit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("age_no_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaCrimson),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, ArenaCrimson)
                ) {
                    Text(text = strings.no, fontWeight = FontWeight.Bold)
                }
                GoldEsportsButton(
                    text = strings.yes,
                    onClick = onYes,
                    modifier = Modifier.weight(1f),
                    testTag = "age_yes_button"
                )
            }
        }
    }
}

@Composable
fun LoginScreenOverlay(
    strings: LocalizedStrings,
    onLogin: (AuthProvider) -> Unit
) {
    var acceptedTerms by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.72f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ArenaSurface.copy(alpha = 0.95f))
                .border(1.5.dp, ArenaGold.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "ZIZWAR ARENA",
                color = ArenaGoldBright,
                style = MaterialTheme.typography.displayLarge,
                fontSize = 30.sp
            )
            Text(
                text = strings.loginSubtitle,
                color = ArenaCyan,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoldEsportsButton(
                    text = strings.loginGuest,
                    enabled = acceptedTerms,
                    onClick = { onLogin(AuthProvider.GUEST) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    icon = Icons.Filled.Person,
                    testTag = "login_guest_button"
                )
            }

            // Mandatory Terms & Privacy Checkbox at bottom before buttons become clickable
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { acceptedTerms = !acceptedTerms }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("terms_checkbox_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = acceptedTerms,
                    onCheckedChange = { acceptedTerms = it },
                    modifier = Modifier.testTag("terms_checkbox"),
                    colors = CheckboxDefaults.colors(checkedColor = ArenaGold, uncheckedColor = ArenaMuted)
                )
                Text(
                    text = strings.acceptTerms,
                    color = if (acceptedTerms) ArenaWhite else ArenaMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
