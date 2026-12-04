package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine3d.DropPhase
import com.example.engine3d.GameSimulation
import com.example.engine3d.HudGameSnapshot
import com.example.i18n.LocalizedStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameplayHudOverlay(
    sim: GameSimulation?,
    snap: HudGameSnapshot,
    settings: GameSettings,
    strings: LocalizedStrings,
    pingMs: Int,
    rankPointsBefore: Int,
    rankPointsAfter: Int,
    rpDelta: Int,
    onCameraDrag: (Float, Float) -> Unit,
    onOpenSettings: () -> Unit,
    onExitToLobby: () -> Unit,
    onPlayAgain: () -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize(1280, 720)) }
    val density = LocalDensity.current
    val layout = settings.currentHudLayout
    val ctrl = settings.controls
    val isAr = settings.language == AppLanguage.ARABIC
    var weaponWheelOpen by remember { mutableStateOf(false) }
    var wheelDragSlot by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .onSizeChanged { boxSize = it }
    ) {
        // Fullscreen Camera Drag Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onCameraDrag(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // Futuristic Helmet Visor Edge Vignette & Glowing Grid Lines
        if (!snap.matchEnded) {
            TacticalVisorFrame(outsideZone = snap.outsideZone)
        }

        // Sniper / Scope Overlay Ring or Standard Crosshair + Crisp Diagonal X-Hitmarker
        if (snap.dropPhase == DropPhase.LANDED && !snap.matchEnded) {
            if (snap.scopeLevel > 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    if (snap.scopeLevel >= 4) {
                        drawCircle(Color.Black.copy(alpha = 0.72f), radius = size.height * 0.46f, center = c, style = Stroke(width = size.width * 0.35f))
                    }
                    drawLine(ArenaCrimson, Offset(c.x - 18f, c.y), Offset(c.x + 18f, c.y), strokeWidth = 2.5f)
                    drawLine(ArenaCrimson, Offset(c.x, c.y - 18f), Offset(c.x, c.y + 18f), strokeWidth = 2.5f)
                    drawCircle(ArenaGoldBright, radius = 4f, center = c)
                    if (snap.hitmarkerTimer > 0f) {
                        val hmCol = if (snap.lastDamageHeadshot) ArenaCrimson else ArenaGoldBright
                        val inner = 10f
                        val outer = if (snap.lastDamageHeadshot) 28f else 22f
                        val w = if (snap.lastDamageHeadshot) 4f else 3f
                        drawLine(hmCol, Offset(c.x - outer, c.y - outer), Offset(c.x - inner, c.y - inner), w, cap = StrokeCap.Round)
                        drawLine(hmCol, Offset(c.x + inner, c.y - inner), Offset(c.x + outer, c.y - outer), w, cap = StrokeCap.Round)
                        drawLine(hmCol, Offset(c.x - outer, c.y + outer), Offset(c.x - inner, c.y + inner), w, cap = StrokeCap.Round)
                        drawLine(hmCol, Offset(c.x + inner, c.y + inner), Offset(c.x + outer, c.y + outer), w, cap = StrokeCap.Round)
                    }
                }
            } else {
                Canvas(modifier = Modifier.align(Alignment.Center).size(44.dp)) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val col = if (snap.hitmarkerTimer > 0f) {
                        if (snap.lastDamageHeadshot) ArenaCrimson else ArenaGoldBright
                    } else Color.White.copy(alpha = 0.88f)
                    val spread = if (snap.tacSprintActive) 9f else 5f
                    drawLine(col, Offset(c.x - 13f - spread * 0.3f, c.y), Offset(c.x - spread, c.y), 2.4f, cap = StrokeCap.Round)
                    drawLine(col, Offset(c.x + spread, c.y), Offset(c.x + 13f + spread * 0.3f, c.y), 2.4f, cap = StrokeCap.Round)
                    drawLine(col, Offset(c.x, c.y - 13f - spread * 0.3f), Offset(c.x, c.y - spread), 2.4f, cap = StrokeCap.Round)
                    drawLine(col, Offset(c.x, c.y + spread), Offset(c.x, c.y + 13f + spread * 0.3f), 2.4f, cap = StrokeCap.Round)
                    drawCircle(ArenaCyan.copy(alpha = 0.88f), radius = 1.8f, center = c)
                    if (snap.hitmarkerTimer > 0f) {
                        val inner = 7f
                        val outer = if (snap.lastDamageHeadshot) 22f else 17f
                        val w = if (snap.lastDamageHeadshot) 3.6f else 2.8f
                        drawLine(col, Offset(c.x - outer, c.y - outer), Offset(c.x - inner, c.y - inner), w, cap = StrokeCap.Round)
                        drawLine(col, Offset(c.x + inner, c.y - inner), Offset(c.x + outer, c.y - outer), w, cap = StrokeCap.Round)
                        drawLine(col, Offset(c.x - outer, c.y + outer), Offset(c.x - inner, c.y + inner), w, cap = StrokeCap.Round)
                        drawLine(col, Offset(c.x + inner, c.y + inner), Offset(c.x + outer, c.y + outer), w, cap = StrokeCap.Round)
                    }
                }
            }
        }

        // Headshot / Damage popup above crosshair
        if (snap.lastDamageText != null) {
            Text(
                text = snap.lastDamageText,
                color = if (snap.lastDamageHeadshot) ArenaCrimson else ArenaGoldBright,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (snap.lastDamageHeadshot) 20.sp else 15.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-44).dp)
                    .clip(CutCornerShape(6.dp))
                    .background(if (snap.lastDamageHeadshot) ArenaGoldBright.copy(alpha = 0.24f) else Color.Transparent)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        // TOP CENTER: Glowing Cyan Armor/Shield Bar + Directional Compass Strip + Status Alerts
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!snap.matchEnded) {
                TopCenterShieldAndCompass(snap = snap, strings = strings)
            }
            if (snap.dropPhase != DropPhase.LANDED) {
                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(8.dp))
                        .background(ArenaObsidian.copy(alpha = 0.84f))
                        .border(1.dp, ArenaCyan, CutCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "ALT ${snap.altitudeMeters}m  •  ${if (snap.dropPhase == DropPhase.IN_DROPSHIP) "DROPSHIP" else snap.dropPhase.name}",
                        color = ArenaCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
            if (snap.airdropIncomingBanner) {
                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(8.dp))
                        .background(ArenaGoldBright.copy(alpha = 0.92f))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = ArenaObsidian, modifier = Modifier.size(15.dp))
                    Text(strings.airdropIncoming, color = ArenaObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
            if (snap.armorBrokenBanner) {
                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(7.dp))
                        .background(ArenaCrimson.copy(alpha = 0.90f))
                        .border(1.2.dp, ArenaCyan, CutCornerShape(7.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("armor_broken_banner"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonOnlineIcon("icon_shield", Icons.Filled.Shield, null, ArenaCyan, Modifier.size(14.dp))
                    Text(strings.armorBroken, color = ArenaWhite, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
            if (snap.uavActive) {
                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(6.dp))
                        .background(ArenaCyan.copy(alpha = 0.22f))
                        .border(1.dp, ArenaCyan, CutCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text("UAV RECON ACTIVE", color = ArenaCyan, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }

        // TOP-LEFT: Tactical Cash, Self-Revive & Suppressor Telemetry Pills
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CutCornerShape(6.dp))
                    .background(Color(0xC209111E))
                    .border(1.dp, ArenaEmerald.copy(alpha = 0.78f), CutCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("hud_cash_badge"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonOnlineIcon("icon_cash", Icons.Filled.AttachMoney, strings.cashLabel, ArenaEmerald, Modifier.size(13.dp), glow = false)
                Text("$${snap.cash}", color = ArenaEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
            if (snap.selfRevives > 0) {
                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(6.dp))
                        .background(Color(0xC209111E))
                        .border(1.dp, ArenaGoldBright.copy(alpha = 0.8f), CutCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("+REV ${snap.selfRevives}", color = ArenaGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
            if (snap.suppressedWeapon) {
                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(6.dp))
                        .background(Color(0xC209111E))
                        .border(1.dp, ArenaCyan.copy(alpha = 0.7f), CutCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("SUPP", color = ArenaCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // TOP-RIGHT: Alive / Kills / Ping / Settings / Exit + Holographic Weapon Silhouette & 064 Counter + Kill Feed
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatBadge(strings.alive, "${snap.aliveCount}", ArenaCyan)
                StatBadge(strings.kills, "${snap.kills}", ArenaCrimson)
                LivePingBadge(pingMs)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CutCornerShape(8.dp))
                        .background(Color(0xBA09101E))
                        .border(1.2.dp, ArenaGoldBright.copy(alpha = 0.85f), CutCornerShape(8.dp))
                        .testTag("ingame_settings_button")
                ) {
                    NeonOnlineIcon("icon_settings", Icons.Filled.Settings, strings.settings, ArenaGoldBright, Modifier.size(19.dp))
                }
                IconButton(
                    onClick = onExitToLobby,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CutCornerShape(8.dp))
                        .background(ArenaCrimson.copy(alpha = 0.82f))
                        .border(1.2.dp, ArenaGoldBright.copy(alpha = 0.6f), CutCornerShape(8.dp))
                        .testTag("ingame_exit_button")
                ) {
                    NeonOnlineIcon("icon_exit", Icons.Filled.ExitToApp, strings.returnLobby, ArenaWhite, Modifier.size(19.dp))
                }
            }

            if (!snap.matchEnded) {
                TopRightHoloWeaponCard(
                    snap = snap,
                    onSelectThrowable = { tType ->
                        sim?.activeThrowable = tType
                        sim?.equipWheelSlot(6)
                    },
                    onDeployGloo = { sim?.deployGlooWall(false) },
                    onOpenWheel = {
                        wheelDragSlot = null
                        weaponWheelOpen = true
                    }
                )
            }

            // Live Top-Right Kill Feed (compact max 2 entries to keep view uncluttered)
            snap.killFeed.take(2).forEach { kf ->
                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(6.dp))
                        .background(Color(0xB809101E))
                        .border(1.dp, if (kf.isHeadshot) ArenaCrimson.copy(alpha = 0.7f) else ArenaCardBorder, CutCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(kf.killer, color = ArenaGoldBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("[${kf.weapon}]", color = ArenaMuted, fontSize = 12.sp)
                    if (kf.isHeadshot) {
                        NeonOnlineIcon("icon_crosshair", Icons.Filled.GpsFixed, "Headshot", ArenaCrimson, Modifier.size(12.dp))
                    }
                    Text(kf.victim, color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // BOTTOM-LEFT: Circular Sci-Fi Radar Minimap + Anime/Esports Portrait Health & Energy Card (clear of Left Joystick)
        if (!snap.matchEnded) {
            BottomLeftRadarAndPortraitCard(
                snap = snap,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 152.dp, bottom = 8.dp)
            )
        }

        // DROPSHIP JUMP & PARACHUTE DEPLOY BUTTONS
        if (snap.dropPhase == DropPhase.IN_DROPSHIP) {
            GoldEsportsButton(
                text = strings.jumpFromPlane,
                onClick = { sim?.jumpFromDropship() },
                icon = Icons.Filled.FlightTakeoff,
                svgId = "icon_plane",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .width(200.dp)
                    .height(56.dp),
                testTag = "hud_jump_plane"
            )
        } else if (snap.dropPhase == DropPhase.FREEFALL) {
            GoldEsportsButton(
                text = strings.deployParachute,
                onClick = { sim?.deployParachute() },
                icon = Icons.Filled.Paragliding,
                svgId = "icon_plane",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .width(200.dp)
                    .height(54.dp),
                testTag = "hud_deploy_parachute"
            )
        }

        // KNOCKDOWN / REVIVE BANNER
        if (snap.isKnocked && !snap.matchEnded) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 88.dp)
                    .width(290.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaCrimson.copy(alpha = 0.88f))
                    .border(1.5.dp, ArenaGoldBright, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(strings.knockedDown, color = ArenaWhite, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                LinearProgressIndicator(
                    progress = { (snap.knockHp / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = ArenaGoldBright,
                    trackColor = ArenaObsidian
                )
                if (snap.reviveProgress > 0.01f) {
                    Text("${strings.reviveAlly}: ${(snap.reviveProgress * 100).roundToInt()}%", color = ArenaEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { snap.reviveProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = ArenaEmerald,
                        trackColor = ArenaObsidian
                    )
                }
            }
        }

        // BOTTOM-LEFT MOVEMENT JOYSTICK
        val joyLayout = layout[HudButtonId.JOYSTICK]
        if (ctrl.showJoystick && joyLayout?.visible == true && snap.dropPhase != DropPhase.IN_DROPSHIP) {
            val joySize = 104.dp * joyLayout.scale
            val joyPx = with(density) { joySize.toPx() }
            val jx = (joyLayout.xFraction * boxSize.width - joyPx * 0.5f).roundToInt()
            val jy = (joyLayout.yFraction * boxSize.height - joyPx * 0.5f).roundToInt()
            VirtualJoystick(
                modifier = Modifier
                    .offset { IntOffset(jx, jy) }
                    .size(joySize)
                    .alpha(joyLayout.opacity),
                onMove = { vx, vy ->
                    sim?.joyX = vx
                    sim?.joyY = vy
                }
            )
        }

        // DEDICATED DRIVING HUD (BOTTOM-RIGHT NITRO + EXIT) OR ERGONOMIC RIGHT-HAND COMBAT CONTROLS
        if (snap.dropPhase == DropPhase.LANDED && !snap.isKnocked && !snap.matchEnded) {
            if (snap.inVehicleName != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ArenaCyan.copy(alpha = 0.25f))
                            .border(2.dp, ArenaCyan, CircleShape)
                            .pointerInput("nitro_hold") {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        sim?.nitroActive = ev.changes.any { it.pressed }
                                    }
                                }
                            }
                            .testTag("hud_vehicle_nitro"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NeonOnlineIcon("icon_zap", Icons.Filled.Bolt, "Nitro", ArenaCyan, Modifier.size(26.dp))
                            Text("NITRO", color = ArenaCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ArenaCrimson.copy(alpha = 0.72f))
                            .border(2.dp, ArenaGoldBright, CircleShape)
                            .clickable { sim?.triggerInteract() }
                            .testTag("hud_vehicle_exit"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NeonOnlineIcon("icon_exit", Icons.Filled.ExitToApp, strings.exitVehicle, ArenaWhite, Modifier.size(22.dp))
                            Text(strings.exitVehicle, color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                HudCircleButton(HudButtonId.FIRE_RIGHT, layout, boxSize, ctrl.oneButtonFire, "icon_crosshair", Icons.Filled.GpsFixed, "FIRE", ArenaGoldBright, ArenaCrimson.copy(alpha = 0.54f),
                    onPress = {}, onHoldChange = { sim?.isFiring = it })
                HudCircleButton(HudButtonId.FIRE_LEFT, layout, boxSize, ctrl.twoButtonFire, "icon_crosshair", Icons.Filled.GpsFixed, null, ArenaGoldBright, ArenaCrimson.copy(alpha = 0.48f),
                    onPress = {}, onHoldChange = { sim?.isFiring = it })

                val scopeLabel = if (snap.scopeLevel == 0) "AIM" else "${snap.scopeLevel}X"
                HudCircleButton(HudButtonId.SCOPE, layout, boxSize, true, "icon_eye", Icons.Filled.CenterFocusStrong, scopeLabel, ArenaCyan, onPress = { sim?.cycleScope() })
                HudCircleButton(HudButtonId.JUMP, layout, boxSize, ctrl.jumpEnabled, "icon_jump", Icons.Filled.ArrowUpward, null, ArenaWhite, onPress = { sim?.triggerJump() })
                HudCircleButton(HudButtonId.CROUCH, layout, boxSize, ctrl.crouchEnabled, "icon_crouch", Icons.Filled.South, null, ArenaWhite, onPress = { sim?.toggleCrouch() })
                HudCircleButton(HudButtonId.PRONE, layout, boxSize, ctrl.proneEnabled, "icon_crouch", Icons.Filled.HorizontalRule, null, ArenaMuted, onPress = { sim?.toggleProne() })
                HudCircleButton(HudButtonId.CLIMB, layout, boxSize, ctrl.climbEnabled, "icon_jump", Icons.Filled.Stairs, null, ArenaAmber, onPress = { sim?.triggerClimb() })
                HudCircleButton(HudButtonId.GLOO_WALL, layout, boxSize, true, "icon_shield", Icons.Filled.Shield, "${snap.glooWalls}", ArenaCyan, onPress = { sim?.deployGlooWall(false) })

                val throwCount = when (snap.activeThrowable) {
                    ThrowableType.FRAG -> snap.fragCount
                    ThrowableType.SMOKE -> snap.smokeCount
                    ThrowableType.FLASH -> snap.flashCount
                }
                val throwLabel = if (snap.isAimingThrow) "THROW" else "${snap.activeThrowable.name.take(3)} $throwCount"
                HudCircleButton(
                    id = HudButtonId.THROWABLE,
                    layout = layout,
                    boxSize = boxSize,
                    enabledBySetting = true,
                    svgId = "icon_bomb",
                    icon = Icons.Filled.BrightnessHigh,
                    label = throwLabel,
                    tint = Color(snap.activeThrowable.colorHex),
                    bgColor = if (snap.isAimingThrow) Color(snap.activeThrowable.colorHex).copy(alpha = 0.30f) else Color(0x880B1221),
                    onPress = {
                        if (sim != null) {
                            if (sim.isAimingThrow) sim.throwActiveGrenade()
                            else sim.isAimingThrow = true
                        }
                    }
                )

                val cdTxt = if (snap.skillCooldownRemaining > 0f) "${snap.skillCooldownRemaining.roundToInt()}s" else "SKILL"
                HudCircleButton(
                    HudButtonId.HERO_SKILL, layout, boxSize, true, "icon_zap", Icons.Filled.Bolt, cdTxt,
                    if (snap.skillCooldownRemaining > 0f) ArenaMuted else ArenaGoldBright,
                    if (snap.skillCooldownRemaining > 0f) Color(0x880B1221) else ArenaGoldDim.copy(alpha = 0.45f),
                    onPress = { sim?.activateHeroSkill() }
                )
                HudCircleButton(HudButtonId.RELOAD, layout, boxSize, true, "icon_reload", Icons.Filled.Refresh, "${snap.ammoInMag}", ArenaWhite, onPress = { sim?.triggerReload() })
                HudCircleButton(HudButtonId.MEDKIT, layout, boxSize, true, "icon_medkit", Icons.Filled.MedicalServices, "${snap.medkits}", ArenaEmerald, onPress = { sim?.useMedkit() })
                HudCircleButton(HudButtonId.EMOTE, layout, boxSize, true, "icon_emote", Icons.Filled.EmojiEmotions, null, ArenaGoldBright, onPress = { sim?.triggerEmote() })

                HudCircleButton(
                    id = HudButtonId.LEAN_LEFT,
                    layout = layout,
                    boxSize = boxSize,
                    enabledBySetting = true,
                    svgId = "icon_lean_l",
                    icon = Icons.Filled.RotateLeft,
                    label = "Q",
                    tint = if (snap.leanDir == -1) ArenaCyan else ArenaWhite,
                    bgColor = if (snap.leanDir == -1) ArenaCyan.copy(alpha = 0.25f) else Color(0x880B1221),
                    onPress = { sim?.toggleLean(-1) }
                )
                HudCircleButton(
                    id = HudButtonId.LEAN_RIGHT,
                    layout = layout,
                    boxSize = boxSize,
                    enabledBySetting = true,
                    svgId = "icon_lean_r",
                    icon = Icons.Filled.RotateRight,
                    label = "E",
                    tint = if (snap.leanDir == 1) ArenaCyan else ArenaWhite,
                    bgColor = if (snap.leanDir == 1) ArenaCyan.copy(alpha = 0.25f) else Color(0x880B1221),
                    onPress = { sim?.toggleLean(1) }
                )
                HudCircleButton(
                    id = HudButtonId.INSPECT,
                    layout = layout,
                    boxSize = boxSize,
                    enabledBySetting = true,
                    svgId = "icon_inspect",
                    icon = Icons.Filled.Visibility,
                    label = strings.inspectWeapon.take(4).uppercase(),
                    tint = if (snap.isInspecting) ArenaGoldBright else ArenaWhite,
                    bgColor = if (snap.isInspecting) ArenaGoldBright.copy(alpha = 0.22f) else Color(0x880B1221),
                    onPress = { sim?.triggerWeaponInspect() }
                )

                // Interactive Hold-or-Tap Weapon Wheel Trigger Button
                val wheelBtn = layout[HudButtonId.WEAPON_WHEEL]
                if (wheelBtn?.visible == true) {
                    val sz = (50.dp * wheelBtn.scale).coerceAtLeast(48.dp)
                    val szPx = with(density) { sz.toPx() }
                    val wx = (wheelBtn.xFraction * boxSize.width - szPx * 0.5f).roundToInt()
                    val wy = (wheelBtn.yFraction * boxSize.height - szPx * 0.5f).roundToInt()
                    val shape = CutCornerShape(9.dp)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(wx, wy) }
                            .size(sz)
                            .alpha(wheelBtn.opacity)
                            .clip(shape)
                            .background(if (weaponWheelOpen) ArenaCyan.copy(alpha = 0.28f) else Color(0x8E0B1221))
                            .border(1.5.dp, ArenaCyan, shape)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val downMs = System.currentTimeMillis()
                                    var totalX = 0f
                                    var totalY = 0f
                                    var draggedEnough = false
                                    var lastPos = down.position
                                    weaponWheelOpen = true
                                    wheelDragSlot = snap.selectedWheelSlot
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val change = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val delta = change.position - lastPos
                                        lastPos = change.position
                                        totalX += delta.x
                                        totalY += delta.y
                                        if (hypot(totalX, totalY) > 22f) {
                                            draggedEnough = true
                                            val deg = ((Math.toDegrees(atan2(totalY.toDouble(), totalX.toDouble())) + 90.0 + (360.0 / 14.0)) % 360.0 + 360.0) % 360.0
                                            wheelDragSlot = (deg / (360.0 / 7.0)).toInt().coerceIn(0, 6)
                                        }
                                        change.consume()
                                    }
                                    val heldMs = System.currentTimeMillis() - downMs
                                    val chosen = wheelDragSlot
                                    if (draggedEnough && chosen != null) {
                                        sim?.equipWheelSlot(chosen)
                                        weaponWheelOpen = false
                                        wheelDragSlot = null
                                    } else if (heldMs > 320L && chosen != null) {
                                        sim?.equipWheelSlot(chosen)
                                        weaponWheelOpen = false
                                        wheelDragSlot = null
                                    } else {
                                        // Tap keeps the radial wheel open for easy single-tap selection
                                        wheelDragSlot = null
                                    }
                                }
                            }
                            .testTag("hud_weapon_wheel"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NeonOnlineIcon("icon_crosshair", Icons.Filled.DonutLarge, "Weapon Wheel", ArenaCyan, Modifier.size(19.dp))
                            Text("WHEEL", color = ArenaCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Quick Weapon Switch pill (above combat cluster on right side)
                val ws = layout[HudButtonId.WEAPON_SWITCH]
                if (ctrl.quickWeaponSwitch && ws?.visible == true) {
                    val halfW = with(density) { 54.dp.toPx() }
                    val halfH = with(density) { 18.dp.toPx() }
                    val px = (ws.xFraction * boxSize.width - halfW).roundToInt()
                    val py = (ws.yFraction * boxSize.height - halfH).roundToInt()
                    Row(
                        modifier = Modifier
                            .offset { IntOffset(px, py) }
                            .widthIn(min = 108.dp)
                            .heightIn(min = 48.dp)
                            .alpha(ws.opacity)
                            .clip(CutCornerShape(8.dp))
                            .background(Color(0x9609101E))
                            .border(1.2.dp, ArenaGoldBright.copy(alpha = 0.80f), CutCornerShape(8.dp))
                            .clickable { sim?.switchWeaponSlot() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("hud_weapon_switch"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("SWAP", color = ArenaGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Spacer(Modifier.width(5.dp))
                        Text(snap.activeWeaponName, color = ArenaWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                }

                // Dynamic Interact Button (Vehicle, Buy Station, Door, Loot Pickup)
                if (ctrl.showInteractButton && snap.nearbyInteractPrompt != null && !snap.buyStationOpen) {
                    val promptLabel = when (snap.nearbyInteractPrompt) {
                        "EXIT_VEHICLE" -> strings.exitVehicle
                        "ENTER_VEHICLE" -> strings.enterVehicle
                        "BUY_STATION" -> "${strings.buyStation} ($)"
                        "OPEN_DOOR" -> strings.openDoor
                        "CLOSE_DOOR" -> strings.closeDoor
                        else -> strings.pickupLoot
                    }
                    val promptSvg = when (snap.nearbyInteractPrompt) {
                        "ENTER_VEHICLE" -> "icon_car"
                        "BUY_STATION" -> "icon_shop"
                        else -> null
                    }
                    val promptIcon = when (snap.nearbyInteractPrompt) {
                        "ENTER_VEHICLE" -> Icons.Filled.DirectionsCar
                        "BUY_STATION" -> Icons.Filled.Storefront
                        else -> null
                    }
                    GoldEsportsButton(
                        text = promptLabel,
                        onClick = { sim?.triggerInteract() },
                        icon = promptIcon,
                        svgId = promptSvg,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = 82.dp)
                            .testTag("hud_interact_button")
                    )
                }
            }
        }

        // CENTER INTERACTIVE 7-SLOT WEAPON WHEEL
        if (weaponWheelOpen && !snap.matchEnded && snap.dropPhase == DropPhase.LANDED) {
            InteractiveWeaponWheelOverlay(
                slots = snap.wheelSlots,
                selectedSlot = snap.selectedWheelSlot,
                highlightedSlot = wheelDragSlot,
                isAr = isAr,
                strings = strings,
                onSelectSlot = { idx ->
                    sim?.equipWheelSlot(idx)
                    weaponWheelOpen = false
                    wheelDragSlot = null
                },
                onDismiss = {
                    weaponWheelOpen = false
                    wheelDragSlot = null
                }
            )
        }

        // Flashbang White Screen Overlay
        if (snap.flashScreenAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = snap.flashScreenAlpha.coerceIn(0f, 0.9f)))
            )
        }

        // Interactive 3D Buy Station Overlay Modal
        if (snap.buyStationOpen && !snap.matchEnded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaObsidian.copy(alpha = 0.68f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .clip(CutCornerShape(14.dp))
                        .background(Color(0xEE0B1222))
                        .border(2.dp, ArenaEmerald, CutCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NeonOnlineIcon("icon_shop", Icons.Filled.Storefront, strings.buyStation, ArenaEmerald, Modifier.size(22.dp))
                            Text(strings.buyStation, color = ArenaEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${strings.cashLabel}: $${snap.cash}", color = ArenaGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            IconButton(
                                onClick = { sim?.toggleBuyStation(false) },
                                modifier = Modifier.testTag("close_buy_station_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite)
                            }
                        }
                    }

                    BuyStationItem.entries.forEach { item ->
                        val affordable = snap.cash >= item.costCash
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(10.dp))
                                .background(if (affordable) Color(0xCC131F36) else Color(0xAA0B101B))
                                .border(1.2.dp, if (affordable) ArenaEmerald.copy(alpha = 0.78f) else ArenaCardBorder, CutCornerShape(10.dp))
                                .clickable(enabled = affordable) { sim?.purchaseAtBuyStation(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("buy_item_${item.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(if (isAr) item.labelAr else item.labelEn, color = ArenaWhite, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Text(if (isAr) item.descAr else item.descEn, color = ArenaMuted, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(7.dp))
                                    .background(if (affordable) ArenaEmerald else ArenaSurface)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$${item.costCash}",
                                    color = if (affordable) ArenaObsidian else ArenaMuted,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Celebratory 3D Victory ("BOOYAH!") & Rank Progression Summary Screen
        if (snap.matchEnded) {
            val currentTier = RankTier.fromPoints(rankPointsAfter)
            val prevTier = RankTier.fromPoints(rankPointsBefore)
            val nextTier = RankTier.nextTier(rankPointsAfter)
            val goldReward = 250 + snap.kills * 120 + if (snap.isVictory) 600 else 0
            val tierProgress = if (nextTier != null) {
                val span = (nextTier.minRp - currentTier.minRp).coerceAtLeast(1)
                ((rankPointsAfter - currentTier.minRp).toFloat() / span).coerceIn(0f, 1f)
            } else 1f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaObsidian.copy(alpha = 0.62f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface.copy(alpha = 0.95f))
                        .border(2.dp, if (snap.isVictory) ArenaGoldBright else ArenaCrimson, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (snap.isVictory) strings.victoryBooyah else strings.eliminated,
                        color = if (snap.isVictory) ArenaGoldBright else ArenaCrimson,
                        style = MaterialTheme.typography.headlineLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatCard(strings.placementLabel, "#${snap.placementRank}", ArenaGoldBright, Modifier.weight(1f))
                        SummaryStatCard(strings.kills, "${snap.kills}", ArenaCrimson, Modifier.weight(1f))
                        SummaryStatCard(strings.damageDealt, "${snap.totalDamageDealt}", ArenaCyan, Modifier.weight(1f))
                        SummaryStatCard(strings.gold, "+$goldReward", ArenaEmerald, Modifier.weight(1f))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaObsidian)
                            .border(1.dp, Color(currentTier.colorHex).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                NeonOnlineIcon("icon_trophy", Icons.Filled.EmojiEvents, strings.rankLabel, Color(currentTier.colorHex), Modifier.size(18.dp))
                                Text(
                                    text = "${strings.rankLabel}: ${if (isAr) currentTier.titleAr else currentTier.titleEn}",
                                    color = Color(currentTier.colorHex),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                if (currentTier.ordinal > prevTier.ordinal) {
                                    Text("RANK UP!", color = ArenaGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = "$rankPointsAfter RP (${if (rpDelta >= 0) "+" else ""}$rpDelta)",
                                color = if (rpDelta >= 0) ArenaEmerald else ArenaCrimson,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        LinearProgressIndicator(
                            progress = { tierProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = Color(currentTier.colorHex),
                            trackColor = ArenaSurfaceElevated
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            RankTier.entries.forEach { t ->
                                val reached = rankPointsAfter >= t.minRp
                                Text(
                                    text = (if (isAr) t.titleAr else t.titleEn).take(5),
                                    color = if (t == currentTier) Color(t.colorHex) else if (reached) ArenaWhite else ArenaMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (t == currentTier) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onExitToLobby, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(strings.returnLobby, color = ArenaWhite)
                        }
                        GoldEsportsButton(text = strings.playAgain, onClick = onPlayAgain, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaSurfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(label, color = ArenaMuted, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun VirtualJoystick(modifier: Modifier, onMove: (Float, Float) -> Unit) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0x78070F1B))
            .border(1.8.dp, ArenaCyan.copy(alpha = 0.78f), CircleShape)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val next = knobOffset + drag
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxR && dist > 0.01f) {
                            Offset(next.x * (maxR / dist), next.y * (maxR / dist))
                        } else next
                        knobOffset = clamped
                        onMove(clamped.x / maxR, -clamped.y / maxR)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text("▲", color = ArenaCyan.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
        Text("▼", color = ArenaCyan.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
        Text("◄", color = ArenaCyan.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 5.dp))
        Text("►", color = ArenaCyan.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 5.dp))

        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(38.dp)
                .clip(CircleShape)
                .background(ArenaCyan.copy(alpha = 0.85f))
                .border(1.5.dp, ArenaWhite, CircleShape)
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(CutCornerShape(7.dp))
            .background(Color(0xBA09101E))
            .border(1.dp, accent.copy(alpha = 0.68f), CutCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        Text(label, color = ArenaWhite, fontSize = 12.sp)
    }
}

@Composable
private fun HudCircleButton(
    id: HudButtonId,
    layout: Map<HudButtonId, HudButtonLayout>,
    boxSize: IntSize,
    enabledBySetting: Boolean,
    svgId: String,
    icon: ImageVector,
    label: String? = null,
    tint: Color = ArenaWhite,
    bgColor: Color = Color(0x880B1221),
    onPress: () -> Unit,
    onHoldChange: ((Boolean) -> Unit)? = null
) {
    val btn = layout[id] ?: return
    if (!enabledBySetting || !btn.visible) return
    val density = LocalDensity.current
    val sz = (50.dp * btn.scale).coerceAtLeast(48.dp)
    val szPx = with(density) { sz.toPx() }
    val px = (btn.xFraction * boxSize.width - szPx * 0.5f).roundToInt()
    val py = (btn.yFraction * boxSize.height - szPx * 0.5f).roundToInt()
    val shape = CutCornerShape(9.dp)

    Box(
        modifier = Modifier
            .offset { IntOffset(px, py) }
            .size(sz)
            .alpha(btn.opacity)
            .clip(shape)
            .background(bgColor)
            .border(1.4.dp, tint.copy(alpha = 0.84f), shape)
            .then(
                if (onHoldChange != null) {
                    Modifier.pointerInput(id) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                onHoldChange(ev.changes.any { it.pressed })
                            }
                        }
                    }
                } else {
                    Modifier.clickable(onClick = onPress)
                }
            )
            .testTag("hud_${id.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NeonOnlineIcon(svgId = svgId, fallbackIcon = icon, contentDescription = id.labelEn, tint = tint, modifier = Modifier.size(19.dp))
            if (label != null) {
                Text(label.uppercase(), color = tint, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}
