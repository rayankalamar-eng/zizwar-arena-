package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine3d.HudGameSnapshot
import com.example.engine3d.WheelSlotSnapshot
import com.example.i18n.LocalizedStrings
import com.example.model.ThrowableType
import com.example.model.WeaponCategory
import com.example.ui.theme.*
import kotlin.math.*

private val VisorPanelBg = Color(0xBD070F1B)
private val VisorOrange = Color(0xFFFF8A2B)
private val VisorEnergyPurple = Color(0xFFA855F7)

@Composable
fun TacticalVisorFrame(outsideZone: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Subtle curved dark helmet visor vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    if (outsideZone) ArenaCrimson.copy(alpha = 0.14f) else Color(0x4D030812)
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = max(w, h) * 0.62f
            )
        )

        val cyanLine = ArenaCyan.copy(alpha = 0.28f)
        val orangeLine = VisorOrange.copy(alpha = 0.26f)

        // Top visor brow contour
        val topPath = Path().apply {
            moveTo(w * 0.16f, 0f)
            lineTo(w * 0.24f, h * 0.032f)
            lineTo(w * 0.76f, h * 0.032f)
            lineTo(w * 0.84f, 0f)
        }
        drawPath(topPath, cyanLine, style = Stroke(width = 1.6f))

        // Side peripheral visor arcs
        val leftArc = Path().apply {
            moveTo(w * 0.015f, h * 0.16f)
            lineTo(w * 0.032f, h * 0.25f)
            lineTo(w * 0.032f, h * 0.75f)
            lineTo(w * 0.015f, h * 0.84f)
        }
        val rightArc = Path().apply {
            moveTo(w * 0.985f, h * 0.16f)
            lineTo(w * 0.968f, h * 0.25f)
            lineTo(w * 0.968f, h * 0.75f)
            lineTo(w * 0.985f, h * 0.84f)
        }
        drawPath(leftArc, orangeLine, style = Stroke(width = 1.5f))
        drawPath(rightArc, orangeLine, style = Stroke(width = 1.5f))

        // Subtle tactical corner brackets
        val bLen = 18f
        drawLine(ArenaCyan.copy(alpha = 0.42f), Offset(w * 0.26f, h * 0.20f), Offset(w * 0.26f + bLen, h * 0.20f), 1.4f)
        drawLine(ArenaCyan.copy(alpha = 0.42f), Offset(w * 0.26f, h * 0.20f), Offset(w * 0.26f, h * 0.20f + bLen), 1.4f)
        drawLine(ArenaCyan.copy(alpha = 0.42f), Offset(w * 0.74f, h * 0.20f), Offset(w * 0.74f - bLen, h * 0.20f), 1.4f)
        drawLine(ArenaCyan.copy(alpha = 0.42f), Offset(w * 0.74f, h * 0.20f), Offset(w * 0.74f, h * 0.20f + bLen), 1.4f)
    }
}

@Composable
fun TopCenterShieldAndCompass(
    snap: HudGameSnapshot,
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    val armorFrac = (snap.armor / snap.maxArmor.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val headingDeg = (((180f - snap.camYawDeg) % 360f) + 360f) % 360f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Glowing Cyan Armor / Shield Bar
        Column(
            modifier = Modifier
                .width(236.dp)
                .clip(CutCornerShape(7.dp))
                .background(VisorPanelBg)
                .border(1.dp, ArenaCyan.copy(alpha = 0.55f), CutCornerShape(7.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("hud_shield_bar"),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = strings.armorLabel, tint = ArenaCyan, modifier = Modifier.size(12.dp))
                    Text(strings.armorLabel, color = ArenaCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                Text(
                    text = "${snap.armor.roundToInt()}/${snap.maxArmor.roundToInt()}",
                    color = ArenaWhite,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            // Segmented glowing cyan bar (10 cells)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val activeCells = (armorFrac * 10f).roundToInt()
                repeat(10) { idx ->
                    val lit = idx < activeCells
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(if (lit) ArenaCyan else Color(0xFF1A283B))
                    )
                }
            }
        }

        // Directional Compass Strip
        Box(
            modifier = Modifier
                .width(256.dp)
                .height(26.dp)
                .clip(CutCornerShape(6.dp))
                .background(VisorPanelBg)
                .border(1.dp, ArenaCyan.copy(alpha = 0.38f), CutCornerShape(6.dp))
                .testTag("hud_compass_strip"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val pxPerDeg = size.width / 110f

                // Center pointer triangle
                val pointer = Path().apply {
                    moveTo(cx, 6f)
                    lineTo(cx - 4.5f, 0f)
                    lineTo(cx + 4.5f, 0f)
                    close()
                }
                drawPath(pointer, VisorOrange)

                for (stepDeg in 0 until 360 step 15) {
                    var delta = (stepDeg - headingDeg)
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    if (abs(delta) <= 52f) {
                        val x = cx + delta * pxPerDeg
                        val isCardinal = stepDeg % 45 == 0
                        val topY = if (isCardinal) 8f else 12f
                        drawLine(
                            color = if (isCardinal) ArenaCyan else ArenaMuted.copy(alpha = 0.55f),
                            start = Offset(x, topY),
                            end = Offset(x, size.height - 2f),
                            strokeWidth = if (isCardinal) 2f else 1.1f
                        )
                    }
                }
            }
            // Visible cardinal readout markers
            val directions = listOf(
                0f to "N", 45f to "NE", 90f to "E", 135f to "SE",
                180f to "S", 225f to "SW", 270f to "W", 315f to "NW"
            )
            Box(modifier = Modifier.fillMaxSize()) {
                directions.forEach { (deg, label) ->
                    var delta = deg - headingDeg
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    if (abs(delta) <= 44f) {
                        val xBias = (delta / 55f) * 112f
                        Text(
                            text = label,
                            color = if (label == "N") VisorOrange else ArenaCyan,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(x = xBias.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomLeftRadarAndPortraitCard(
    snap: HudGameSnapshot,
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "radarSweep")
    val sweepDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "radarDeg"
    )
    val hpFrac = (snap.hp / snap.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val energyFrac = (snap.energy / snap.maxEnergy.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val hpActiveColor = if (hpFrac < 0.35f) ArenaCrimson else ArenaEmerald

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Circular Sci-Fi Radar Minimap
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(VisorPanelBg)
                .border(2.dp, if (snap.outsideZone) ArenaCrimson else ArenaCyan.copy(alpha = 0.88f), CircleShape)
                .testTag("hud_circular_radar")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val radius = size.minDimension * 0.48f
                val scale = size.width / 200f

                // Radar grid rings
                drawCircle(ArenaCyan.copy(alpha = 0.22f), radius * 0.48f, Offset(cx, cy), style = Stroke(1f))
                drawCircle(ArenaCyan.copy(alpha = 0.22f), radius * 0.82f, Offset(cx, cy), style = Stroke(1f))
                drawLine(ArenaCyan.copy(alpha = 0.16f), Offset(cx - radius, cy), Offset(cx + radius, cy), 1f)
                drawLine(ArenaCyan.copy(alpha = 0.16f), Offset(cx, cy - radius), Offset(cx, cy + radius), 1f)

                // Rotating sweep beam
                rotate(sweepDeg, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1.0f to ArenaCyan.copy(alpha = 0.32f),
                            center = Offset(cx, cy)
                        ),
                        startAngle = 0f,
                        sweepAngle = 60f,
                        useCenter = true,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2f, radius * 2f)
                    )
                }

                // Safe zone circle
                drawCircle(
                    color = ArenaCyan,
                    radius = (snap.safeZoneRadius * scale).coerceAtMost(radius),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f)
                )

                // Buy Stations ($)
                snap.buyStationLocations.forEach { (sx, sz) ->
                    val px = cx + sx * scale
                    val py = cy + sz * scale
                    drawCircle(ArenaEmerald.copy(alpha = 0.35f), radius = 5.5f, center = Offset(px, py))
                    drawRect(ArenaEmerald, topLeft = Offset(px - 2.6f, py - 2.6f), size = Size(5.2f, 5.2f))
                }
                // Gold Airdrops
                snap.airdropLocations.forEach { (ax, az) ->
                    val px = cx + ax * scale
                    val py = cy + az * scale
                    drawRect(ArenaGoldBright, topLeft = Offset(px - 3.2f, py - 3.2f), size = Size(6.4f, 6.4f))
                }
                // Gunfire pings
                snap.gunfirePings.forEach { (gx, gz) ->
                    drawCircle(VisorOrange, radius = 5.5f, center = Offset(cx + gx * scale, cy + gz * scale), style = Stroke(1.8f))
                }
                // Enemy bots
                snap.botPositions.forEach { (bx, bz) ->
                    drawCircle(ArenaCrimson, radius = 2.5f, center = Offset(cx + bx * scale, cy + bz * scale))
                }
                // Ally dot
                snap.allyPos?.let { (alx, alz) ->
                    drawCircle(ArenaEmerald, radius = 3.2f, center = Offset(cx + alx * scale, cy + alz * scale))
                }
                // Player dot
                drawCircle(ArenaGoldBright, radius = 3.8f, center = Offset(cx + snap.playerX * scale, cy + snap.playerZ * scale))
            }
        }

        // Anime / Esports Operator Portrait + Segmented HP + Purple Energy Card
        Row(
            modifier = Modifier
                .width(196.dp)
                .clip(CutCornerShape(9.dp))
                .background(VisorPanelBg)
                .border(1.2.dp, ArenaCyan.copy(alpha = 0.65f), CutCornerShape(9.dp))
                .padding(6.dp)
                .testTag("hud_portrait_status_card"),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_operator_portrait_1796297464318),
                contentDescription = "Operator Portrait",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CutCornerShape(7.dp))
                    .border(1.3.dp, if (hpFrac < 0.35f) ArenaCrimson else ArenaCyan, CutCornerShape(7.dp))
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // Gear mini-pills + numeric HP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (snap.inVehicleName != null) "${snap.vehicleSpeedKmh}km/h"
                        else "B${snap.backpackLevel} H${snap.helmetLevel} V${snap.vestLevel}",
                        color = ArenaGoldBright,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "${snap.hp.roundToInt()}",
                        color = hpActiveColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                // Segmented Green/Red HP Bar (10 cells)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.8.dp)
                ) {
                    val litHp = (hpFrac * 10f).roundToInt()
                    repeat(10) { idx ->
                        val active = idx < litHp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(
                                    when {
                                        active -> hpActiveColor
                                        else -> Color(0xFF28161C)
                                    }
                                )
                        )
                    }
                }

                // Purple Energy Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.energyLabel.take(2).uppercase(),
                        color = VisorEnergyPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F1630))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(energyFrac)
                                .clip(CircleShape)
                                .background(VisorEnergyPurple)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopRightHoloWeaponCard(
    snap: HudGameSnapshot,
    onSelectThrowable: (ThrowableType) -> Unit,
    onDeployGloo: () -> Unit,
    onOpenWheel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ammoDisplay = if (snap.activeWeaponCategory == WeaponCategory.MELEE) {
        "INF"
    } else {
        snap.ammoInMag.coerceAtLeast(0).toString().padStart(3, '0')
    }

    Column(
        modifier = modifier
            .clip(CutCornerShape(10.dp))
            .background(VisorPanelBg)
            .border(1.2.dp, ArenaCyan.copy(alpha = 0.72f), CutCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("hud_holo_weapon_card"),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.clickable { onOpenWheel() },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Holographic Weapon Silhouette
            Canvas(modifier = Modifier.width(68.dp).height(24.dp)) {
                drawHoloWeaponSilhouette(
                    category = snap.activeWeaponCategory,
                    isThrowableSlot = snap.selectedWheelSlot == 6,
                    color = ArenaCyan
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = ammoDisplay,
                        color = if (snap.ammoInMag <= 3 && snap.activeWeaponCategory != WeaponCategory.MELEE) ArenaCrimson else ArenaWhite,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    if (snap.activeWeaponCategory != WeaponCategory.MELEE) {
                        Text(
                            text = "/${snap.reserveAmmo}",
                            color = ArenaCyan,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = snap.activeWeaponName.uppercase(),
                    color = ArenaGoldBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // Equipment & Grenade Slot Chips
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            EquipmentMiniSlot(
                code = "FRG",
                count = snap.fragCount,
                active = snap.selectedWheelSlot == 6 && snap.activeThrowable == ThrowableType.FRAG,
                accent = VisorOrange,
                onClick = { onSelectThrowable(ThrowableType.FRAG) }
            )
            EquipmentMiniSlot(
                code = "SMK",
                count = snap.smokeCount,
                active = snap.selectedWheelSlot == 6 && snap.activeThrowable == ThrowableType.SMOKE,
                accent = ArenaMuted,
                onClick = { onSelectThrowable(ThrowableType.SMOKE) }
            )
            EquipmentMiniSlot(
                code = "FLS",
                count = snap.flashCount,
                active = snap.selectedWheelSlot == 6 && snap.activeThrowable == ThrowableType.FLASH,
                accent = ArenaGoldBright,
                onClick = { onSelectThrowable(ThrowableType.FLASH) }
            )
            EquipmentMiniSlot(
                code = "ICE",
                count = snap.glooWalls,
                active = false,
                accent = ArenaCyan,
                onClick = onDeployGloo
            )
        }
    }
}

@Composable
private fun EquipmentMiniSlot(
    code: String,
    count: Int,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CutCornerShape(4.dp))
            .background(if (active) accent.copy(alpha = 0.28f) else Color(0x99101A2C))
            .border(1.dp, if (active) accent else accent.copy(alpha = 0.45f), CutCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(code, color = accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text("$count", color = ArenaWhite, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun InteractiveWeaponWheelOverlay(
    slots: List<WheelSlotSnapshot>,
    selectedSlot: Int,
    highlightedSlot: Int?,
    isAr: Boolean,
    strings: LocalizedStrings,
    onSelectSlot: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val activeIdx = highlightedSlot ?: selectedSlot
    val focused = slots.find { it.slotIndex == activeIdx } ?: slots.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88030812))
            .clickable { onDismiss() }
            .testTag("weapon_wheel_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(340.dp)
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            val sectorCount = 7
            val sweepAngle = 360f / sectorCount

            // Radial Sector Ring Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerR = size.minDimension * 0.48f
                val innerR = size.minDimension * 0.21f
                val ringWidth = outerR - innerR
                val arcRadius = innerR + ringWidth * 0.5f

                for (i in 0 until sectorCount) {
                    val startDeg = -90f - sweepAngle * 0.5f + i * sweepAngle
                    val isFocus = i == activeIdx
                    val isEquipped = i == selectedSlot

                    drawArc(
                        color = when {
                            isFocus -> ArenaCyan.copy(alpha = 0.34f)
                            isEquipped -> ArenaGold.copy(alpha = 0.24f)
                            else -> Color(0xD40A1323)
                        },
                        startAngle = startDeg + 1.5f,
                        sweepAngle = sweepAngle - 3f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.5f - arcRadius, size.height * 0.5f - arcRadius),
                        size = Size(arcRadius * 2f, arcRadius * 2f),
                        style = Stroke(width = ringWidth)
                    )
                    drawArc(
                        color = when {
                            isFocus -> ArenaCyan
                            isEquipped -> ArenaGoldBright
                            else -> ArenaCyan.copy(alpha = 0.32f)
                        },
                        startAngle = startDeg + 1.5f,
                        sweepAngle = sweepAngle - 3f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.5f - outerR, size.height * 0.5f - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = if (isFocus) 3f else 1.4f)
                    )
                }
            }

            // 7 Interactive Radial Slot Buttons
            slots.take(7).forEach { slot ->
                val angleRad = Math.toRadians((-90.0 + slot.slotIndex * sweepAngle))
                val rDp = 118f
                val ox = (cos(angleRad) * rDp).dp
                val oy = (sin(angleRad) * rDp).dp
                val isFocus = slot.slotIndex == activeIdx

                Column(
                    modifier = Modifier
                        .offset(x = ox, y = oy)
                        .width(78.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isFocus) ArenaObsidian.copy(alpha = 0.85f) else Color.Transparent)
                        .clickable { onSelectSlot(slot.slotIndex) }
                        .padding(vertical = 4.dp, horizontal = 3.dp)
                        .testTag("wheel_slot_${slot.slotIndex}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Canvas(modifier = Modifier.width(34.dp).height(14.dp)) {
                        drawHoloWeaponSilhouette(
                            category = slot.category ?: WeaponCategory.AR,
                            isThrowableSlot = slot.slotIndex == 6,
                            color = if (isFocus) ArenaGoldBright else ArenaCyan
                        )
                    }
                    Text(
                        text = if (isAr) slot.labelAr else slot.weaponName,
                        color = if (isFocus) ArenaGoldBright else ArenaWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val ammoTxt = if (slot.category == WeaponCategory.MELEE) "INF" else "${slot.ammoCount}/${slot.reserveCount}"
                    Text(
                        text = ammoTxt,
                        color = if (isFocus) ArenaCyan else ArenaMuted,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Center Hub Info + Attachment Names
            Column(
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(Color(0xEB070E1A))
                    .border(2.dp, ArenaCyan, CircleShape)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = strings.weaponWheelTitle,
                    color = ArenaCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = focused?.weaponName ?: "",
                    color = ArenaGoldBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = focused?.let { if (isAr) it.labelAr else it.labelEn } ?: "",
                    color = ArenaWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = focused?.attachmentSummary ?: "",
                    color = ArenaMuted,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ArenaObsidian.copy(alpha = 0.85f))
                    .border(1.dp, ArenaCyan.copy(alpha = 0.7f), CircleShape)
                    .testTag("close_weapon_wheel_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun DrawScope.drawHoloWeaponSilhouette(
    category: WeaponCategory,
    isThrowableSlot: Boolean,
    color: Color
) {
    val w = size.width
    val h = size.height
    if (isThrowableSlot) {
        drawCircle(color.copy(alpha = 0.25f), radius = h * 0.34f, center = Offset(w * 0.5f, h * 0.55f))
        drawCircle(color, radius = h * 0.34f, center = Offset(w * 0.5f, h * 0.55f), style = Stroke(2f))
        drawRect(color, topLeft = Offset(w * 0.44f, h * 0.12f), size = Size(w * 0.12f, h * 0.14f))
        return
    }
    when (category) {
        WeaponCategory.MELEE -> {
            // Katana blade + guard
            drawLine(color, Offset(w * 0.14f, h * 0.78f), Offset(w * 0.88f, h * 0.22f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawLine(VisorOrange, Offset(w * 0.26f, h * 0.54f), Offset(w * 0.36f, h * 0.74f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        }
        WeaponCategory.LAUNCHER -> {
            // Shoulder RPG tube + flared warhead
            drawRoundRect(color, Offset(w * 0.10f, h * 0.35f), Size(w * 0.72f, h * 0.28f), CornerRadius(3f, 3f), style = Stroke(1.8f))
            drawRect(VisorOrange, Offset(w * 0.80f, h * 0.28f), Size(w * 0.12f, h * 0.42f))
            drawRect(color, Offset(w * 0.34f, h * 0.62f), Size(w * 0.10f, h * 0.26f))
        }
        WeaponCategory.SNIPER -> {
            // Long sniper barrel + scope + stock
            drawRect(color, Offset(w * 0.06f, h * 0.46f), Size(w * 0.88f, h * 0.12f))
            drawRect(color, Offset(w * 0.32f, h * 0.22f), Size(w * 0.28f, h * 0.16f))
            drawRect(color, Offset(w * 0.06f, h * 0.55f), Size(w * 0.20f, h * 0.24f))
            drawRect(color, Offset(w * 0.42f, h * 0.58f), Size(w * 0.12f, h * 0.26f))
        }
        WeaponCategory.SHOTGUN -> {
            // Twin barrel + angled grip
            drawRect(color, Offset(w * 0.10f, h * 0.38f), Size(w * 0.78f, h * 0.16f))
            drawRect(color, Offset(w * 0.36f, h * 0.54f), Size(w * 0.34f, h * 0.14f))
            drawRect(color, Offset(w * 0.12f, h * 0.54f), Size(w * 0.16f, h * 0.28f))
        }
        WeaponCategory.SMG -> {
            // Compact SMG + vertical mag
            drawRect(color, Offset(w * 0.18f, h * 0.38f), Size(w * 0.66f, h * 0.20f))
            drawRect(color, Offset(w * 0.42f, h * 0.58f), Size(w * 0.12f, h * 0.34f))
            drawRect(color, Offset(w * 0.22f, h * 0.58f), Size(w * 0.10f, h * 0.24f))
        }
        WeaponCategory.AR -> {
            // Assault rifle silhouette with curved mag & optic
            drawRect(color, Offset(w * 0.08f, h * 0.40f), Size(w * 0.82f, h * 0.17f))
            drawRect(color, Offset(w * 0.36f, h * 0.24f), Size(w * 0.16f, h * 0.14f))
            drawRect(color, Offset(w * 0.08f, h * 0.55f), Size(w * 0.18f, h * 0.24f))
            drawRect(color, Offset(w * 0.48f, h * 0.57f), Size(w * 0.11f, h * 0.31f))
            drawRect(color, Offset(w * 0.32f, h * 0.57f), Size(w * 0.09f, h * 0.24f))
        }
    }
}
