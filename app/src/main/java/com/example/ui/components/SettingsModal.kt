package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PersistedPlayerProfile
import com.example.engine3d.RenderPerfStats
import com.example.i18n.LocalizedStrings
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

private enum class SettingsSection(val titleAr: String, val titleEn: String) {
    CONTROLS("1. التحكم", "1. Controls"),
    SENSITIVITY("2. الحساسية", "2. Sensitivity"),
    GRAPHICS("3. الرسومات", "3. Graphics"),
    HUD("4. HUD وتخصيص الأزرار", "4. HUD Customizer"),
    AUDIO("5. الصوت", "5. Audio"),
    AUTO_PICKUP("6. الالتقاط التلقائي", "6. Auto-Pickup"),
    VEHICLES("7. المركبات", "7. Vehicles"),
    LANGUAGE("8. اللغة", "8. Language"),
    PRIVACY("9. الخصوصية", "9. Privacy"),
    NOTIFICATIONS("10. الإشعارات", "10. Notifications"),
    ACCOUNT("11. الحساب", "11. Account"),
    ACCESSIBILITY("12. إمكانية الوصول", "12. Accessibility"),
    ABOUT("13. حول والتراخيص", "13. About & Licenses")
}

@Composable
fun SettingsModal(
    settings: GameSettings,
    profile: PersistedPlayerProfile,
    strings: LocalizedStrings,
    perfStats: RenderPerfStats = RenderPerfStats(),
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onOpenHudCustomizer: () -> Unit,
    onTestSound: () -> Unit,
    onUpdatePlayerName: (String) -> Unit,
    onLogout: () -> Unit,
    onResetAllSettings: () -> Unit,
    onClearLocalData: () -> Unit = {},
    onDiagnosticsCopied: () -> Unit = {},
    onClose: () -> Unit
) {
    var activeSection by remember { mutableStateOf(SettingsSection.CONTROLS) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    val isAr = settings.language == AppLanguage.ARABIC
    val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArenaObsidian.copy(alpha = 0.88f))
                .safeDrawingPadding()
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ArenaObsidian)
                    .border(2.dp, ArenaGold, RoundedCornerShape(16.dp))
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArenaSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = ArenaGoldBright)
                        Text(strings.settings, color = ArenaGoldBright, style = MaterialTheme.typography.headlineMedium)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite)
                    }
                }

                // Body: Responsive Sidebar or Horizontal Tabs + Content Pane
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isNarrow = maxWidth < 600.dp

                    val contentList: @Composable (Modifier) -> Unit = { listModifier ->
                        LazyColumn(
                            modifier = listModifier,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        when (activeSection) {
                            SettingsSection.CONTROLS -> {
                                val c = settings.controls
                                item {
                                    SettingSwitchRow(if (isAr) "زر إطلاق نار واحد" else "One-Button Fire", c.oneButtonFire) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(oneButtonFire = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "زرا إطلاق نار (يمين ويسار)" else "Two-Button Fire", c.twoButtonFire) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(twoButtonFire = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "التصويب التلقائي (Auto-Aim)" else "Auto-Aim", c.autoAim) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(autoAim = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "مساعد التصويب (Aim Assist)" else "Aim Assist", c.aimAssist) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(aimAssist = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "تبديل السلاح التلقائي" else "Auto-Weapon Switch", c.autoWeaponSwitch) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(autoWeaponSwitch = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "التلقيم التلقائي" else "Auto-Reload", c.autoReload) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(autoReload = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "الركض التلقائي" else "Auto-Sprint", c.autoSprint) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(autoSprint = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "الركض المستمر" else "Continuous Sprint", c.continuousSprint) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(continuousSprint = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "زر القفز" else "Jump Button", c.jumpEnabled) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(jumpEnabled = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "زر الانحناء" else "Crouch Button", c.crouchEnabled) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(crouchEnabled = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "زر الانبطاح" else "Prone Button", c.proneEnabled) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(proneEnabled = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "زر التسلق" else "Climb Button", c.climbEnabled) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(climbEnabled = v)) }
                                    }
                                    SettingSwitchRow(strings.fpsPerspective, !c.thirdPersonPerspective) { fpsEnabled ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(thirdPersonPerspective = !fpsEnabled)) }
                                    }
                                    SettingSwitchRow(if (isAr) "فتح الأبواب تلقائياً" else "Auto-Open Doors", c.autoOpenDoors) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(autoOpenDoors = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "إظهار عصا التحكم" else "Show Joystick", c.showJoystick) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(showJoystick = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "اهتزاز الكاميرا" else "Camera Shake", c.cameraShake) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(cameraShake = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "تبديل السلاح السريع" else "Quick Weapon Switch", c.quickWeaponSwitch) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(quickWeaponSwitch = v)) }
                                    }
                                    SettingSwitchRow(if (isAr) "إظهار زر التفاعل" else "Show Interact Button", c.showInteractButton) { v ->
                                        onUpdateSettings { it.copy(controls = it.controls.copy(showInteractButton = v)) }
                                    }
                                }
                            }

                            SettingsSection.SENSITIVITY -> {
                                val sn = settings.sensitivity
                                item {
                                    SettingSliderRow(if (isAr) "عام (General)" else "General", sn.general, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(general = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "نقطة حمراء (Red Dot)" else "Red Dot", sn.redDot, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(redDot = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "عدسة 2X" else "2X Scope", sn.scope2x, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(scope2x = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "عدسة 4X" else "4X Scope", sn.scope4x, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(scope4x = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "عدسة القناص (Sniper)" else "Sniper Scope", sn.sniperScope, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(sniperScope = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "النظرة الحرة (Free Look)" else "Free Look", sn.freeLook, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(freeLook = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "الكاميرا" else "Camera", sn.camera, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(camera = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "التصويب (Aiming)" else "Aiming", sn.aiming, 0..200) { v ->
                                        onUpdateSettings { it.copy(sensitivity = it.sensitivity.copy(aiming = v)) }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GoldEsportsButton(
                                        text = strings.reset,
                                        onClick = { onUpdateSettings { it.copy(sensitivity = SensitivitySettings()) } }
                                    )
                                }
                            }

                            SettingsSection.GRAPHICS -> {
                                val g = settings.graphics
                                item {
                                    Text(if (isAr) "جودة الرسومات" else "Graphics Quality", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        GraphicsQuality.entries.forEach { q ->
                                            val sel = g.quality == q
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(graphics = it.graphics.copy(quality = q)) } }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(if (isAr) q.labelAr else q.labelEn, color = if (sel) ArenaObsidian else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(if (isAr) "وقت اليوم (الإضاءة الساحلية)" else "Time of Day", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        TimeOfDay.entries.forEach { tod ->
                                            val sel = g.timeOfDay == tod
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaCyan else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(graphics = it.graphics.copy(timeOfDay = tod)) } }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(if (isAr) tod.labelAr else tod.labelEn, color = if (sel) ArenaObsidian else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(if (isAr) "الطقس" else "Weather Preset", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        WeatherPreset.entries.forEach { wp ->
                                            val sel = g.weather == wp
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(graphics = it.graphics.copy(weather = wp)) } }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(if (isAr) wp.labelAr else wp.labelEn, color = if (sel) ArenaObsidian else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(if (isAr) "حد الإطارات (FPS Cap)" else "FPS Cap", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(30, 45, 60, 90).forEach { fps ->
                                            val sel = g.fpsCap == fps
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaCyan else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(graphics = it.graphics.copy(fpsCap = fps)) } }
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("$fps FPS", color = if (sel) ArenaObsidian else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    SettingSwitchRow(if (isAr) "الظلال" else "Shadows", g.shadows) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(shadows = v)) } }
                                    SettingSwitchRow(if (isAr) "الإضاءة الديناميكية" else "Lighting", g.lighting) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(lighting = v)) } }
                                    SettingSwitchRow(if (isAr) "دقة الخامات" else "Textures", g.textures) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(textures = v)) } }
                                    SettingSwitchRow(if (isAr) "المؤثرات البصرية (VFX)" else "VFX", g.vfx) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(vfx = v)) } }
                                    SettingSwitchRow(if (isAr) "الانعكاسات" else "Reflections", g.reflections) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(reflections = v)) } }
                                    SettingSwitchRow(if (isAr) "تنعيم الحواف (Anti-Aliasing)" else "Anti-Aliasing", g.antiAliasing) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(antiAliasing = v)) } }
                                    SettingSwitchRow(if (isAr) "وضع الأداء الفائق" else "Performance Mode", g.performanceMode) { v -> onUpdateSettings { it.copy(graphics = it.graphics.copy(performanceMode = v)) } }
                                }
                            }

                            SettingsSection.HUD -> {
                                item {
                                    Text(if (isAr) "المخططات المحفوظة (HUD Presets)" else "Saved HUD Presets", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        (0..2).forEach { idx ->
                                            val sel = settings.activeHudPreset == idx
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(activeHudPreset = idx) } }
                                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    if (isAr) "مخطط ${idx + 1}" else "Preset ${idx + 1}",
                                                    color = if (sel) ArenaObsidian else ArenaWhite,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    GoldEsportsButton(
                                        text = strings.hudCustomizerTitle,
                                        onClick = onOpenHudCustomizer,
                                        icon = Icons.Filled.TouchApp,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        testTag = "open_hud_customizer_button"
                                    )
                                }
                            }

                            SettingsSection.AUDIO -> {
                                val a = settings.audio
                                item {
                                    SettingSwitchRow(
                                        label = if (isAr) "موسيقى الخلفية (Background Music)" else "Background Music (موسيقى الخلفية)",
                                        checked = !a.muteMusic
                                    ) { enabled ->
                                        onUpdateSettings { it.copy(audio = it.audio.copy(muteMusic = !enabled)) }
                                    }
                                    SettingSliderRow(if (isAr) "مستوى موسيقى الخلفية" else "Music Volume", a.music, 0..100) { v ->
                                        onUpdateSettings { it.copy(audio = it.audio.copy(music = v)) }
                                    }
                                    SettingSliderRow(if (isAr) "الصوت الرئيسي (Master)" else "Master", a.master, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(master = v)) } }
                                    SettingSliderRow(if (isAr) "أصوات الأسلحة" else "Weapons", a.weapons, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(weapons = v)) } }
                                    SettingSliderRow(if (isAr) "خطوات الأقدام" else "Footsteps", a.footsteps, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(footsteps = v)) } }
                                    SettingSliderRow(if (isAr) "مستوى صوت الأمواج والبيئة" else "Coastal Ambient Volume", a.ambient, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(ambient = v)) } }
                                    SettingSliderRow(if (isAr) "صوت الواجهة" else "UI Click Volume", a.uiVolume, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(uiVolume = v)) } }
                                    SettingSliderRow(if (isAr) "البيئة" else "Environment", a.environment, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(environment = v)) } }
                                    SettingSliderRow(if (isAr) "المركبات" else "Vehicles", a.vehicles, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(vehicles = v)) } }
                                    SettingSliderRow(if (isAr) "الإشعارات" else "Notifications", a.notifications, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(notifications = v)) } }
                                    SettingSliderRow(if (isAr) "الدردشة الصوتية" else "Voice Chat", a.voiceChat, 0..100) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(voiceChat = v)) } }

                                    SettingSwitchRow(if (isAr) "صوت أمواج البحر (Surf)" else "Coastal Surf Ambient", !a.muteAmbient) { enabled -> onUpdateSettings { it.copy(audio = it.audio.copy(muteAmbient = !enabled)) } }
                                    SettingSwitchRow(if (isAr) "كتم الصوت الرئيسي" else "Mute Master", a.muteMaster) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(muteMaster = v)) } }
                                    SettingSwitchRow(if (isAr) "كتم الدردشة الصوتية" else "Mute Voice Chat", a.muteVoiceChat) { v -> onUpdateSettings { it.copy(audio = it.audio.copy(muteVoiceChat = v)) } }

                                    Spacer(Modifier.height(8.dp))
                                    GoldEsportsButton(text = strings.testSound, onClick = onTestSound, icon = Icons.Filled.VolumeUp, testTag = "test_sound_button")
                                }
                            }

                            SettingsSection.AUTO_PICKUP -> {
                                val ap = settings.autoPickup
                                item {
                                    SettingSwitchRow(if (isAr) "التقاط الأسلحة تلقائياً" else "Auto-Pickup Weapons", ap.weapons) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(weapons = v)) } }
                                    SettingSwitchRow(if (isAr) "التقاط الذخيرة تلقائياً" else "Auto-Pickup Ammo", ap.ammo) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(ammo = v)) } }
                                    SettingSwitchRow(if (isAr) "التقاط حقيبة الإسعاف" else "Auto-Pickup Medkits", ap.medkits) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(medkits = v)) } }
                                    SettingSwitchRow(if (isAr) "التقاط الدروع والخوذ" else "Auto-Pickup Armor", ap.armor) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(armor = v)) } }
                                    SettingSwitchRow(if (isAr) "التقاط الملحقات" else "Auto-Pickup Attachments", ap.attachments) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(attachments = v)) } }

                                    Text(if (isAr) "أولوية السلاح المفضل" else "Preferred Weapon Priority", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WeaponCategory.entries.forEach { cat ->
                                            val sel = ap.priorityWeapon == cat
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(priorityWeapon = cat)) } }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(cat.name, color = if (sel) ArenaObsidian else ArenaWhite, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    SettingSliderRow(if (isAr) "الحد الأقصى لذخيرة AR" else "Max AR Ammo", ap.maxArAmmo, 60..300) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(maxArAmmo = v)) } }
                                    SettingSliderRow(if (isAr) "الحد الأقصى لذخيرة SMG" else "Max SMG Ammo", ap.maxSmgAmmo, 60..300) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(maxSmgAmmo = v)) } }
                                    SettingSliderRow(if (isAr) "الحد الأقصى لذخيرة القناص" else "Max Sniper Ammo", ap.maxSniperAmmo, 10..80) { v -> onUpdateSettings { it.copy(autoPickup = it.autoPickup.copy(maxSniperAmmo = v)) } }
                                }
                            }

                            SettingsSection.VEHICLES -> {
                                val vh = settings.vehicles
                                item {
                                    SettingSliderRow(if (isAr) "حساسية السيارة" else "Car Sensitivity", vh.carSensitivity, 20..200) { v -> onUpdateSettings { it.copy(vehicles = it.vehicles.copy(carSensitivity = v)) } }
                                    SettingSliderRow(if (isAr) "حساسية القارب" else "Boat Sensitivity", vh.boatSensitivity, 20..200) { v -> onUpdateSettings { it.copy(vehicles = it.vehicles.copy(boatSensitivity = v)) } }
                                    SettingSwitchRow(if (isAr) "تخطيط التوجيه لليمين" else "Right-Side Steer Layout", vh.layoutRightSteer) { v -> onUpdateSettings { it.copy(vehicles = it.vehicles.copy(layoutRightSteer = v)) } }
                                    SettingSwitchRow(if (isAr) "تتبع الكاميرا التلقائي" else "Auto-Camera Follow", vh.autoCameraFollow) { v -> onUpdateSettings { it.copy(vehicles = it.vehicles.copy(autoCameraFollow = v)) } }
                                    SettingSwitchRow(if (isAr) "زاوية كاميرا مرتفعة" else "High Camera Angle", vh.cameraAngleHigh) { v -> onUpdateSettings { it.copy(vehicles = it.vehicles.copy(cameraAngleHigh = v)) } }
                                    Text(if (isAr) "نمط التحكم بالمركبة" else "Vehicle Control Mode", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VehicleControlMode.entries.forEach { m ->
                                            val sel = vh.controlMode == m
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(vehicles = it.vehicles.copy(controlMode = m)) } }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(if (isAr) m.labelAr else m.labelEn, color = if (sel) ArenaObsidian else ArenaWhite, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsSection.LANGUAGE -> {
                                item {
                                    Text(if (isAr) "اختر لغة اللعبة" else "Select Game Language", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AppLanguage.entries.forEach { lang ->
                                            val sel = settings.language == lang
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (sel) ArenaGold.copy(alpha = 0.22f) else ArenaSurfaceElevated)
                                                    .border(1.5.dp, if (sel) ArenaGoldBright else ArenaCardBorder, RoundedCornerShape(10.dp))
                                                    .clickable { onUpdateSettings { it.copy(language = lang) } }
                                                    .padding(14.dp)
                                                    .testTag("lang_option_${lang.code}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(lang.displayName, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                                                if (sel) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ArenaGoldBright)
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsSection.PRIVACY -> {
                                val pr = settings.privacy
                                item {
                                    SettingSwitchRow(if (isAr) "ملف شخصي عام" else "Public Profile Visibility", pr.profilePublic) { v -> onUpdateSettings { it.copy(privacy = it.privacy.copy(profilePublic = v)) } }
                                    SettingSwitchRow(if (isAr) "إظهار حالة الاتصال" else "Show Online Status", pr.showOnlineStatus) { v -> onUpdateSettings { it.copy(privacy = it.privacy.copy(showOnlineStatus = v)) } }
                                    SettingSwitchRow(if (isAr) "السماح بدعوات الأصدقاء" else "Allow Friend Invites", pr.allowFriendInvites) { v -> onUpdateSettings { it.copy(privacy = it.privacy.copy(allowFriendInvites = v)) } }
                                    SettingSwitchRow(if (isAr) "السماح بالمشاهدة (Spectate)" else "Allow Spectators", pr.allowSpectators) { v -> onUpdateSettings { it.copy(privacy = it.privacy.copy(allowSpectators = v)) } }
                                }
                            }

                            SettingsSection.NOTIFICATIONS -> {
                                val nt = settings.notifications
                                item {
                                    SettingSwitchRow(if (isAr) "دعوات المباريات" else "Match Invites", nt.matchInvites) { v -> onUpdateSettings { it.copy(notifications = it.notifications.copy(matchInvites = v)) } }
                                    SettingSwitchRow(if (isAr) "تذكير المكافآت اليومية" else "Daily Rewards Alerts", nt.dailyRewards) { v -> onUpdateSettings { it.copy(notifications = it.notifications.copy(dailyRewards = v)) } }
                                    SettingSwitchRow(if (isAr) "الفعاليات والإسقاطات" else "Events & Drops", nt.eventsAndDrops) { v -> onUpdateSettings { it.copy(notifications = it.notifications.copy(eventsAndDrops = v)) } }
                                    SettingSwitchRow(if (isAr) "رسائل الكلان" else "Clan Messages", nt.clanMessages) { v -> onUpdateSettings { it.copy(notifications = it.notifications.copy(clanMessages = v)) } }
                                }
                            }

                            SettingsSection.ACCOUNT -> {
                                item {
                                    var nameEdit by remember(profile.playerName) { mutableStateOf(profile.playerName) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Player ID: ${profile.playerId} (${profile.authProvider.name})", color = ArenaCyan, fontWeight = FontWeight.Bold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(
                                                value = nameEdit,
                                                onValueChange = { nameEdit = it },
                                                label = { Text(if (isAr) "اسم اللاعب" else "Player Name") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            GoldEsportsButton(text = strings.save, onClick = { onUpdatePlayerName(nameEdit) })
                                        }
                                        Text(
                                            text = "Matches: ${profile.matchesPlayed} • Kills: ${profile.killsTotal} • Wins: ${profile.winsTotal}",
                                            color = ArenaMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            OutlinedButton(
                                                onClick = { showResetConfirm = true },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaAmber),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("reset_all_settings_button")
                                            ) {
                                                Text(strings.resetAll, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = onLogout,
                                                colors = ButtonDefaults.buttonColors(containerColor = ArenaCrimson),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("logout_button")
                                            ) {
                                                Text(strings.logout, fontWeight = FontWeight.Bold, color = ArenaWhite)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { showClearDataConfirm = true },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaCrimson),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_local_data_button")
                                        ) {
                                            Text(
                                                if (isAr) "مسح البيانات المحلية وإعادة الضبط" else "Clear Local Data",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }

                            SettingsSection.ACCESSIBILITY -> {
                                val acc = settings.accessibility
                                item {
                                    SettingSliderRow(
                                        label = if (isAr) "حجم الواجهة (%)" else "UI Scale (%)",
                                        value = (acc.uiScale * 100f).roundToInt().coerceIn(85, 135),
                                        range = 85..135
                                    ) { pct ->
                                        onUpdateSettings { it.copy(accessibility = it.accessibility.copy(uiScale = (pct / 100f).coerceIn(0.85f, 1.35f))) }
                                    }
                                    SettingSwitchRow(
                                        label = if (isAr) "تقليل الحركة (تخطي العرض الافتتاحي)" else "Reduce Motion (Skip Intro Sweep)",
                                        checked = acc.reduceMotion
                                    ) { v ->
                                        onUpdateSettings { it.copy(accessibility = it.accessibility.copy(reduceMotion = v)) }
                                    }
                                    SettingSwitchRow(
                                        label = if (isAr) "الترجمة المرئية للأصوات" else "Visual Subtitles (Audio Cues)",
                                        checked = acc.visualSubtitles
                                    ) { v ->
                                        onUpdateSettings { it.copy(accessibility = it.accessibility.copy(visualSubtitles = v)) }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(if (isAr) "فلتر عمى الألوان (API 31+)" else "Colorblind Filter (API 31+)", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ColorblindMode.entries.forEach { mode ->
                                            val sel = acc.colorblindMode == mode
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ArenaGold else ArenaSurfaceElevated)
                                                    .clickable { onUpdateSettings { it.copy(accessibility = it.accessibility.copy(colorblindMode = mode)) } }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    .testTag("colorblind_${mode.name.lowercase()}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isAr) mode.labelAr else mode.labelEn,
                                                    color = if (sel) ArenaObsidian else ArenaWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                        Text(
                                            text = if (isAr) "يتطلب فلتر الألوان أندرويد 12 (API 31) أو أحدث." else "Hardware colorblind filter requires Android 12 (API 31+).",
                                            color = ArenaMuted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            SettingsSection.ABOUT -> {
                                item {
                                    val clipboard = LocalClipboardManager.current
                                    val diagText = remember(perfStats, settings.graphics, profile.selectedHeroId) {
                                        "ZIZWAR ARENA P1 Diagnostics\n" +
                                            "Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})\n" +
                                            "GPU: ${perfStats.glRenderer}\n" +
                                            "FPS: ${perfStats.fps} | DrawCalls: ${perfStats.drawCalls} | Tris: ${perfStats.triangles}\n" +
                                            "Quality: ${settings.graphics.quality.name} | Weather: ${settings.graphics.weather.name} | Time: ${settings.graphics.timeOfDay.name}\n" +
                                            "Heap: Java ${perfStats.javaHeapMb}MB / Native ${perfStats.nativeHeapMb}MB"
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(if (isAr) "معلومات الجهاز والأداء" else "Device & Renderer Diagnostics", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                        Text(diagText, color = ArenaCyan, fontSize = 12.sp)
                                        GoldEsportsButton(
                                            text = if (isAr) "نسخ بيانات التشخيص" else "Copy Diagnostics",
                                            onClick = {
                                                clipboard.setText(AnnotatedString(diagText))
                                                onDiagnosticsCopied()
                                            },
                                            icon = Icons.Filled.ContentCopy,
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            testTag = "copy_diagnostics_button"
                                        )
                                        HorizontalDivider(color = ArenaCardBorder)
                                        Text(if (isAr) "تراخيص الأصول المدمجة (Offline)" else "Bundled Offline Asset Licenses", color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                                        LicenseRow("Soldier.glb, Xbot.glb, RobotExpressive.glb, Flamingo.glb", "Three.js Examples — MIT License")
                                        LicenseRow("Fox.glb", "Khronos glTF-Sample-Assets — CC0 / MIT License")
                                        LicenseRow("CarConcept.glb (Replaces ferrari.glb)", "CC0 / Royalty-Free Showcase Vehicle (ferrari.glb excluded due to trademark restrictions)")
                                        LicenseRow("Tactical SVG Icons (31 icons)", "Lucide Icons — ISC License")
                                    }
                                }
                            }
                        }
                        }
                    }

                    if (isNarrow) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArenaSurface.copy(alpha = 0.7f))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SettingsSection.entries.forEachIndexed { idx, sec ->
                                    val selected = activeSection == sec
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) ArenaGold else Color.Transparent)
                                            .clickable { activeSection = sec }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("settings_tab_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isAr) sec.titleAr else sec.titleEn,
                                            color = if (selected) ArenaObsidian else ArenaWhite,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            contentList(Modifier.weight(1f).fillMaxWidth().padding(12.dp))
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier
                                    .width(210.dp)
                                    .fillMaxHeight()
                                    .background(ArenaSurface.copy(alpha = 0.7f))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(SettingsSection.entries) { idx, sec ->
                                    val selected = activeSection == sec
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) ArenaGold else Color.Transparent)
                                            .clickable { activeSection = sec }
                                            .padding(horizontal = 10.dp, vertical = 9.dp)
                                            .testTag("settings_tab_$idx"),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = if (isAr) sec.titleAr else sec.titleEn,
                                            color = if (selected) ArenaObsidian else ArenaWhite,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            contentList(Modifier.weight(1f).fillMaxHeight().padding(16.dp))
                        }
                    }
                }
            }

            if (showResetConfirm) {
                AlertDialog(
                    onDismissRequest = { showResetConfirm = false },
                    title = { Text(strings.resetAll, color = ArenaGoldBright) },
                    text = { Text(strings.confirmReset, color = ArenaWhite) },
                    containerColor = ArenaSurface,
                    confirmButton = {
                        Button(
                            onClick = {
                                showResetConfirm = false
                                onResetAllSettings()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArenaCrimson)
                        ) { Text(strings.yes, color = ArenaWhite) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showResetConfirm = false }) { Text(strings.no, color = ArenaMuted) }
                    }
                )
            }

            if (showClearDataConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearDataConfirm = false },
                    title = { Text(if (isAr) "مسح البيانات المحلية" else "Clear Local Data", color = ArenaCrimson) },
                    text = {
                        Text(
                            if (isAr) "سيتم حذف ملف اللاعب المحلي والإعدادات والبدء من جديد. هل تريد المتابعة؟"
                            else "This deletes local profile progress and resets settings to factory defaults. Continue?",
                            color = ArenaWhite
                        )
                    },
                    containerColor = ArenaSurface,
                    confirmButton = {
                        Button(
                            onClick = {
                                showClearDataConfirm = false
                                onClearLocalData()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArenaCrimson)
                        ) { Text(strings.yes, color = ArenaWhite) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDataConfirm = false }) { Text(strings.no, color = ArenaMuted) }
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaSurface)
            .border(1.dp, ArenaCardBorder, RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ArenaWhite, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ArenaObsidian, checkedTrackColor = ArenaGoldBright)
        )
    }
}

@Composable
private fun SettingSliderRow(label: String, value: Int, range: IntRange, onValueChange: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaSurface)
            .border(1.dp, ArenaCardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = ArenaWhite, style = MaterialTheme.typography.bodyLarge)
            Text(value.toString(), color = ArenaGoldBright, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = ArenaGoldBright, activeTrackColor = ArenaGold)
        )
    }
}

@Composable
private fun LicenseRow(asset: String, license: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaSurface)
            .border(1.dp, ArenaCardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = asset,
            color = ArenaWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = license,
            color = ArenaMuted,
            fontSize = 12.sp
        )
    }
}

