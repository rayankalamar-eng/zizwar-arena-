package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalizedStrings
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun HudCustomizerOverlay(
    settings: GameSettings,
    strings: LocalizedStrings,
    onSaveLayout: (Int, Map<HudButtonId, HudButtonLayout>) -> Unit,
    onClose: () -> Unit
) {
    val isAr = settings.language == AppLanguage.ARABIC
    var presetIdx by remember(settings.activeHudPreset) { mutableStateOf(settings.activeHudPreset) }
    var workingMap by remember(presetIdx, settings.hudPresets) {
        mutableStateOf(settings.hudPresets.getOrElse(presetIdx) { defaultHudLayout() })
    }
    var selectedBtn by remember { mutableStateOf(HudButtonId.FIRE_RIGHT) }
    var previewMode by remember { mutableStateOf(false) }
    var boxSize by remember { mutableStateOf(IntSize(1280, 720)) }
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.85f))
            .safeDrawingPadding()
            .onSizeChanged { boxSize = it }
    ) {
        // Draggable HUD Buttons Canvas
        workingMap.values.forEach { btn ->
            if (previewMode && !btn.visible) return@forEach
            val isSel = selectedBtn == btn.id
            val baseSizeDp = if (btn.id == HudButtonId.JOYSTICK) 110.dp else 54.dp
            val sizePx = with(density) { (baseSizeDp * btn.scale).toPx() }
            val posX = (btn.xFraction * boxSize.width - sizePx * 0.5f).roundToInt()
            val posY = (btn.yFraction * boxSize.height - sizePx * 0.5f).roundToInt()
            val shape = if (btn.id == HudButtonId.JOYSTICK) CircleShape else CutCornerShape(9.dp)
            val (svgId, fallbackIcon) = when (btn.id) {
                HudButtonId.INSPECT -> "icon_inspect" to Icons.Filled.Visibility
                HudButtonId.LEAN_LEFT -> "icon_lean_l" to Icons.Filled.RotateLeft
                HudButtonId.LEAN_RIGHT -> "icon_lean_r" to Icons.Filled.RotateRight
                HudButtonId.FIRE_RIGHT, HudButtonId.FIRE_LEFT -> "icon_crosshair" to Icons.Filled.GpsFixed
                HudButtonId.SCOPE -> "icon_eye" to Icons.Filled.CenterFocusStrong
                HudButtonId.RELOAD -> "icon_reload" to Icons.Filled.Refresh
                HudButtonId.MEDKIT -> "icon_medkit" to Icons.Filled.MedicalServices
                HudButtonId.GLOO_WALL -> "icon_shield" to Icons.Filled.Shield
                HudButtonId.THROWABLE -> "icon_bomb" to Icons.Filled.BrightnessHigh
                HudButtonId.HERO_SKILL -> "icon_zap" to Icons.Filled.Bolt
                HudButtonId.EMOTE -> "icon_emote" to Icons.Filled.EmojiEmotions
                HudButtonId.WEAPON_WHEEL -> "icon_crosshair" to Icons.Filled.DonutLarge
                else -> "icon_jump" to Icons.Filled.TouchApp
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(posX, posY) }
                    .size(baseSizeDp * btn.scale)
                    .alpha(if (btn.visible) btn.opacity else 0.25f)
                    .clip(shape)
                    .background(if (isSel && !previewMode) ArenaGold.copy(alpha = 0.38f) else Color(0xBF0B1221))
                    .border(2.dp, if (isSel && !previewMode) ArenaGoldBright else ArenaCyan, shape)
                    .pointerInput(btn.id, boxSize, previewMode) {
                        if (!previewMode) {
                            detectDragGestures(
                                onDragStart = { selectedBtn = btn.id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val cur = workingMap[btn.id] ?: btn
                                    val nx = (cur.xFraction + dragAmount.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                    val ny = (cur.yFraction + dragAmount.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                    workingMap = workingMap + (btn.id to cur.copy(xFraction = nx, yFraction = ny))
                                }
                            )
                        }
                    }
                    .clickable { selectedBtn = btn.id },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (btn.id != HudButtonId.JOYSTICK) {
                        NeonOnlineIcon(svgId, fallbackIcon, null, if (isSel) ArenaGoldBright else ArenaCyan, Modifier.size(16.dp), glow = false)
                    }
                    Text(
                        text = if (isAr) btn.id.labelAr else btn.id.labelEn,
                        color = ArenaWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Top Floating Control Panel
        if (!previewMode) {
            val selLayout = workingMap[selectedBtn] ?: defaultHudLayout()[selectedBtn]!!
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaSurface.copy(alpha = 0.95f))
                    .border(1.5.dp, ArenaGold, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${strings.hudCustomizerTitle}: ${if (isAr) selectedBtn.labelAr else selectedBtn.labelEn}",
                        color = ArenaGoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..2).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (presetIdx == idx) ArenaGold else ArenaObsidian)
                                    .clickable { presetIdx = idx }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("P${idx + 1}", color = if (presetIdx == idx) ArenaObsidian else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scale: ${(selLayout.scale * 100).roundToInt()}%", color = ArenaWhite, fontSize = 12.sp)
                        Slider(
                            value = selLayout.scale,
                            onValueChange = { s -> workingMap = workingMap + (selectedBtn to selLayout.copy(scale = s)) },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(thumbColor = ArenaGoldBright, activeTrackColor = ArenaGold)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Opacity: ${(selLayout.opacity * 100).roundToInt()}%", color = ArenaWhite, fontSize = 12.sp)
                        Slider(
                            value = selLayout.opacity,
                            onValueChange = { op -> workingMap = workingMap + (selectedBtn to selLayout.copy(opacity = op)) },
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = ArenaCyan, activeTrackColor = ArenaCyan)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = selLayout.visible,
                            onCheckedChange = { v -> workingMap = workingMap + (selectedBtn to selLayout.copy(visible = v)) }
                        )
                        Text("Show", color = ArenaWhite, fontSize = 12.sp)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { workingMap = defaultHudLayout() }, modifier = Modifier.weight(1f)) {
                        Text(strings.reset, color = ArenaAmber, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { previewMode = true }, modifier = Modifier.weight(1f)) {
                        Text(strings.previewMode, color = ArenaCyan, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text(strings.close, color = ArenaMuted, fontSize = 12.sp)
                    }
                    GoldEsportsButton(
                        text = strings.save,
                        onClick = {
                            onSaveLayout(presetIdx, workingMap)
                            onClose()
                        },
                        modifier = Modifier.weight(1.2f).height(40.dp)
                    )
                }
            }
        } else {
            GoldEsportsButton(
                text = strings.close,
                onClick = { previewMode = false },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
            )
        }
    }
}
