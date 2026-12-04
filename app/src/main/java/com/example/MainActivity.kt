package com.example

import android.app.ActivityManager
import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as PlatformRenderEffect
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine3d.ArenaGLSurface
import com.example.i18n.StringsProvider
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.ColorblindMode
import com.example.model.LobbyTab
import com.example.ui.components.HudCustomizerOverlay
import com.example.ui.components.LocalOnlineSvgLookup
import com.example.ui.components.SettingsModal
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.ArenaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            val vm: ArenaViewModel = viewModel()
            val screen by vm.screen.collectAsStateWithLifecycle()
            val lobbyTab by vm.lobbyTab.collectAsStateWithLifecycle()
            val profile by vm.profile.collectAsStateWithLifecycle()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val loadProgress by vm.loadProgress.collectAsStateWithLifecycle()
            val pingMs by vm.pingMs.collectAsStateWithLifecycle()
            val hudSnapshot by vm.hudSnapshot.collectAsStateWithLifecycle()
            val showSevenDay by vm.showSevenDayPopup.collectAsStateWithLifecycle()
            val showSettings by vm.showSettingsModal.collectAsStateWithLifecycle()
            val showHudCustomizer by vm.showHudCustomizer.collectAsStateWithLifecycle()
            val showAvatarPicker by vm.showAvatarPicker.collectAsStateWithLifecycle()
            val luckResult by vm.luckWheelResult.collectAsStateWithLifecycle()
            val lastRankBeforeMatch by vm.lastRankBeforeMatch.collectAsStateWithLifecycle()
            val perfStats by vm.perfStats.collectAsStateWithLifecycle()
            val isIntroPlaying by vm.isIntroPlaying.collectAsStateWithLifecycle()
            val showPerfOverlay by vm.showPerfOverlay.collectAsStateWithLifecycle()
            val isPhotoMode by vm.isPhotoMode.collectAsStateWithLifecycle()
            val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
            val visualSubtitle by vm.visualSubtitle.collectAsStateWithLifecycle()

            val strings = remember(settings.language) { StringsProvider.get(settings.language) }
            val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val isArabic = settings.language == AppLanguage.ARABIC
            val colorblindEffect: RenderEffect? = remember(settings.accessibility.colorblindMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.accessibility.colorblindMode != ColorblindMode.NONE) {
                    val matrix = when (settings.accessibility.colorblindMode) {
                        ColorblindMode.DEUTERANOPIA -> floatArrayOf(
                            0.80f, 0.20f, 0f, 0f, 0f,
                            0.258f, 0.742f, 0f, 0f, 0f,
                            0f, 0.142f, 0.858f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                        ColorblindMode.PROTANOPIA -> floatArrayOf(
                            0.567f, 0.433f, 0f, 0f, 0f,
                            0.558f, 0.442f, 0f, 0f, 0f,
                            0f, 0.242f, 0.758f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                        ColorblindMode.TRITANOPIA -> floatArrayOf(
                            0.95f, 0.05f, 0f, 0f, 0f,
                            0f, 0.433f, 0.567f, 0f, 0f,
                            0f, 0.475f, 0.525f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                        ColorblindMode.NONE -> null
                    }
                    matrix?.let {
                        PlatformRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix(it)))
                            .asComposeRenderEffect()
                    }
                } else {
                    null
                }
            }
            val supportsEs3 = remember {
                val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0x30000) >= 0x30000
            }
            var gles3Unsupported by remember { mutableStateOf(!supportsEs3) }
            var isRestoringRenderer by remember { mutableStateOf(false) }

            // Handle system Back button gracefully across modals & screens
            BackHandler(enabled = showHudCustomizer || showSettings || showSevenDay || showAvatarPicker || lobbyTab != LobbyTab.NONE || isPhotoMode || screen == AppScreen.GAMEPLAY) {
                when {
                    showHudCustomizer -> vm.toggleHudCustomizer(false)
                    showSettings -> vm.toggleSettings(false)
                    showSevenDay -> vm.dismissSevenDayPopup()
                    showAvatarPicker -> vm.toggleAvatarPicker(false)
                    lobbyTab != LobbyTab.NONE -> vm.openTab(LobbyTab.NONE)
                    isPhotoMode -> vm.togglePhotoMode()
                    screen == AppScreen.GAMEPLAY -> vm.exitMatchToLobby()
                }
            }

            ZizwarArenaTheme(uiScale = settings.accessibility.uiScale) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides layoutDir,
                    LocalOnlineSvgLookup provides { id -> vm.assetRepo.getCachedSvg(id) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (colorblindEffect != null) {
                                    renderEffect = colorblindEffect
                                }
                            }
                    ) {
                        // Persistent Hardware-Accelerated 60 FPS OpenGL ES 3.0 3D Viewport
                        if (!gles3Unsupported) {
                            ArenaGLSurface(
                                renderer = vm.renderer,
                                modifier = Modifier.fillMaxSize(),
                                onRendererRestoring = { restoring -> isRestoringRenderer = restoring },
                                onUnsupportedGles3 = { gles3Unsupported = true }
                            )
                        }

                        // Active UI Overlay per Screen
                        when (screen) {
                            AppScreen.LOADING -> LoadingFlythroughOverlay(
                                progress = loadProgress,
                                strings = strings,
                                onRetryLoad = { lite -> vm.retryAssetPrefetch(lite) }
                            )
                            AppScreen.AGE_GATE -> AgeGateDialogOverlay(
                                strings = strings,
                                onYes = { vm.confirmAgeYes() },
                                onNoExit = { finishAndRemoveTask() }
                            )
                            AppScreen.LOGIN -> LoginScreenOverlay(
                                strings = strings,
                                onLogin = { provider -> vm.loginWithProvider(provider) }
                            )
                            AppScreen.LOBBY -> LobbyOverlay(
                                profile = profile,
                                settings = settings,
                                strings = strings,
                                pingMs = pingMs,
                                activeTab = lobbyTab,
                                showSevenDayPopup = showSevenDay,
                                showAvatarPicker = showAvatarPicker,
                                luckResult = luckResult,
                                perfStats = perfStats,
                                isIntroPlaying = isIntroPlaying,
                                showPerfOverlay = showPerfOverlay,
                                isPhotoMode = isPhotoMode,
                                statusBanner = statusBanner,
                                onRotateShowcase = { dx -> vm.rotateShowcase(dx) },
                                onOpenTab = { tab -> vm.openTab(tab) },
                                onOpenSettings = { vm.toggleSettings(true) },
                                onOpenSevenDay = { vm.openSevenDayPopup() },
                                onDismissSevenDay = { vm.dismissSevenDayPopup() },
                                onClaimDailyReward = { r -> vm.claimDailyReward(r) },
                                onToggleAvatarPicker = { o -> vm.toggleAvatarPicker(o) },
                                onSelectAvatar = { id -> vm.selectAvatar(id) },
                                onSelectMode = { m -> vm.selectMode(m) },
                                onTriggerEmote = { id -> vm.triggerLobbyEmote(id) },
                                onStartMatch = { vm.startMatch() },
                                onSelectHero = { h -> vm.selectHero(h) },
                                onSelectWeapon = { w -> vm.selectWeapon(w) },
                                onEquipOrBuySkin = { w, s -> vm.equipOrBuySkin(w, s) },
                                onSelectOrBuyVehicle = { v -> vm.selectOrBuyVehicle(v) },
                                onSelectMap = { m -> vm.selectMap(m) },
                                onClaimMission = { m -> vm.claimMission(m) },
                                onBuyStoreItem = { item -> vm.buyStoreItem(item) },
                                onSpinLuckRoyale = { vm.spinLuckRoyale() },
                                onClearLuckResult = { vm.clearLuckResult() },
                                onSelectOrBuyParachute = { p -> vm.selectOrBuyParachute(p) },
                                onSelectOrBuyPet = { pet -> vm.selectOrBuyPet(pet) },
                                onUpdateGunsmithAttachment = { w, tr -> vm.updateGunsmithAttachment(w, tr) },
                                onSkipIntro = { vm.skipLobbyIntro() },
                                onCycleTimeOfDay = { vm.cycleTimeOfDay() },
                                onCycleWeather = { vm.cycleWeather() },
                                onToggleMusicMute = { vm.toggleLobbyMusicMute() },
                                onToggleSurfMute = { vm.toggleCoastalSurfMute() },
                                onClaimDailyStreak = { vm.claimDailyStreak() },
                                onCaptureScreenshot = { vm.captureScreenshot() },
                                onTogglePerfOverlay = { vm.togglePerfOverlay() },
                                onTogglePhotoMode = { vm.togglePhotoMode() }
                            )
                            AppScreen.GAMEPLAY -> GameplayHudOverlay(
                                sim = vm.renderer.activeSimulation,
                                snap = hudSnapshot,
                                settings = settings,
                                strings = strings,
                                pingMs = pingMs,
                                rankPointsBefore = lastRankBeforeMatch,
                                rankPointsAfter = profile.rankPoints,
                                rpDelta = vm.computeRpDelta(hudSnapshot),
                                onCameraDrag = { dx, dy -> vm.updateCameraDrag(dx, dy) },
                                onOpenSettings = { vm.toggleSettings(true) },
                                onExitToLobby = { vm.exitMatchToLobby() },
                                onPlayAgain = { vm.startMatch() }
                            )
                        }

                        // Global 11+ Section RTL Settings Modal
                        if (showSettings && !showHudCustomizer) {
                            SettingsModal(
                                settings = settings,
                                profile = profile,
                                strings = strings,
                                perfStats = perfStats,
                                onUpdateSettings = { t -> vm.updateSettings(t) },
                                onOpenHudCustomizer = { vm.toggleHudCustomizer(true) },
                                onTestSound = { vm.soundEngine.playTestSound() },
                                onUpdatePlayerName = { name -> vm.updatePlayerName(name) },
                                onLogout = { vm.logout() },
                                onResetAllSettings = { vm.resetAllSettings() },
                                onClearLocalData = { vm.clearAllLocalData() },
                                onDiagnosticsCopied = { vm.notifyDiagnosticsCopied() },
                                onClose = { vm.toggleSettings(false) }
                            )
                        }

                        // Global Interactive Touch HUD Customizer
                        if (showHudCustomizer) {
                            HudCustomizerOverlay(
                                settings = settings,
                                strings = strings,
                                onSaveLayout = { presetIdx, layoutMap ->
                                    vm.updateSettings { s ->
                                        val nextPresets = s.hudPresets.toMutableList()
                                        nextPresets[presetIdx] = layoutMap
                                        s.copy(activeHudPreset = presetIdx, hudPresets = nextPresets)
                                    }
                                },
                                onClose = { vm.toggleHudCustomizer(false) }
                            )
                        }

                        if (settings.accessibility.visualSubtitles && visualSubtitle != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .safeDrawingPadding()
                                    .padding(top = 56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ArenaObsidian.copy(alpha = 0.88f))
                                    .border(1.dp, ArenaCyan, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("visual_subtitle_pill")
                            ) {
                                Text(
                                    text = visualSubtitle ?: "",
                                    color = ArenaCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isRestoringRenderer && !gles3Unsupported) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 16.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ArenaSurface.copy(alpha = 0.92f))
                                    .border(1.dp, ArenaGoldBright, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("renderer_restoring_banner")
                            ) {
                                Text(
                                    text = if (isArabic) "جاري استعادة العارض ثلاثي الأبعاد..." else "Restoring 3D renderer...",
                                    color = ArenaGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (gles3Unsupported) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ArenaObsidian.copy(alpha = 0.94f))
                                    .padding(24.dp)
                                    .testTag("gles3_unsupported_dialog"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 440.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ArenaSurface)
                                        .border(1.5.dp, ArenaCrimson, RoundedCornerShape(16.dp))
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "OpenGL ES 3.0 مطلوب" else "OpenGL ES 3.0 Required",
                                        color = ArenaGoldBright,
                                        style = MaterialTheme.typography.headlineMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "هذا الجهاز لا يدعم OpenGL ES 3.0 اللازم لتشغيل الرسوميات ثلاثية الأبعاد."
                                        } else {
                                            "This device does not support OpenGL ES 3.0 required for 3D rendering."
                                        },
                                        color = ArenaWhite,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(onClick = { finishAndRemoveTask() }) {
                                        Text(if (isArabic) "إغلاق" else "Exit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
