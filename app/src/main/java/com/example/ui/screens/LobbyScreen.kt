package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DailyStreakCalculator
import com.example.data.PersistedPlayerProfile
import com.example.engine3d.RenderPerfStats
import com.example.i18n.LocalizedStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun LobbyOverlay(
    profile: PersistedPlayerProfile,
    settings: GameSettings,
    strings: LocalizedStrings,
    pingMs: Int,
    activeTab: LobbyTab,
    showSevenDayPopup: Boolean,
    showAvatarPicker: Boolean,
    luckResult: String?,
    perfStats: RenderPerfStats = RenderPerfStats(),
    isIntroPlaying: Boolean = false,
    showPerfOverlay: Boolean = false,
    isPhotoMode: Boolean = false,
    statusBanner: String? = null,
    onRotateShowcase: (Float) -> Unit,
    onOpenTab: (LobbyTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSevenDay: () -> Unit,
    onDismissSevenDay: () -> Unit,
    onClaimDailyReward: (DailyReward) -> Unit,
    onToggleAvatarPicker: (Boolean) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onTriggerEmote: (String) -> Unit,
    onStartMatch: () -> Unit,
    onSelectHero: (HeroDefinition) -> Unit,
    onSelectWeapon: (String) -> Unit,
    onEquipOrBuySkin: (String, WeaponSkin) -> Unit,
    onSelectOrBuyVehicle: (VehicleDefinition) -> Unit,
    onSelectMap: (IslandMapId) -> Unit,
    onClaimMission: (MissionItem) -> Unit,
    onBuyStoreItem: (StoreItem) -> Unit,
    onSpinLuckRoyale: () -> Unit,
    onClearLuckResult: () -> Unit,
    onSelectOrBuyParachute: (ParachuteSkin) -> Unit,
    onSelectOrBuyPet: (PetDefinition) -> Unit,
    onUpdateGunsmithAttachment: (String, (WeaponGunsmithLoadout) -> WeaponGunsmithLoadout) -> Unit = { _, _ -> },
    onSkipIntro: () -> Unit = {},
    onCycleTimeOfDay: () -> Unit = {},
    onCycleWeather: () -> Unit = {},
    onToggleMusicMute: () -> Unit = {},
    onToggleSurfMute: () -> Unit = {},
    onClaimDailyStreak: () -> Unit = {},
    onCaptureScreenshot: () -> Unit = {},
    onTogglePerfOverlay: () -> Unit = {},
    onTogglePhotoMode: () -> Unit = {}
) {
    val language = settings.language
    val activeHero = GameCatalogs.heroes.find { it.id == profile.selectedHeroId } ?: GameCatalogs.heroes[0]
    val activePet = GameCatalogs.pets.find { it.id == profile.selectedPetId } ?: GameCatalogs.pets[0]
    val activeRank = RankTier.fromPoints(profile.rankPoints)
    val activeAvatar = GameCatalogs.avatars.find { it.id == profile.selectedAvatarId } ?: GameCatalogs.avatars[0]
    val primaryWeapon = GameCatalogs.weapons.find { it.id == profile.selectedWeaponId } ?: GameCatalogs.weapons[0]
    val secondaryWeapon = GameCatalogs.weapons.firstOrNull { it.id != primaryWeapon.id && it.category == WeaponCategory.SMG }
        ?: GameCatalogs.weapons.first { it.id != primaryWeapon.id }
    val primaryLoadout = profile.gunsmithLoadouts[primaryWeapon.id] ?: WeaponGunsmithLoadout()
    val isAr = language == AppLanguage.ARABIC
    val streakClaimable = remember(profile.lastDailyClaimMs) {
        DailyStreakCalculator.canClaim(profile.lastDailyClaimMs, System.currentTimeMillis())
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        val isCompactWidth = maxWidth < 720.dp

        // Center 360° Touch Rotation Layer (unobstructed Coastal Helipad showcase)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        onRotateShowcase(dragAmount)
                    }
                }
        )

        if (isPhotoMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onCaptureScreenshot,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CutCornerShape(10.dp))
                        .background(HangarSlateBrush)
                        .border(1.2.dp, ArenaCyan, CutCornerShape(10.dp))
                        .testTag("photo_mode_screenshot_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = if (isAr) "لقطة شاشة" else "Screenshot", tint = ArenaCyan)
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CutCornerShape(10.dp))
                        .background(HangarSlateBrush)
                        .border(1.2.dp, ArenaGoldBright, CutCornerShape(10.dp))
                        .clickable(onClick = onTogglePhotoMode)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("restore_ui_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = ArenaGoldBright, modifier = Modifier.size(18.dp))
                    Text(if (isAr) "إظهار الواجهة" else "Show UI", color = ArenaGoldBright, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            statusBanner?.let { bannerMsg ->
                StatusToastPill(bannerMsg, Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
            }
            return@BoxWithConstraints
        }

        // TOP TACTICAL COASTAL HELIPAD BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player Profile + Operator Portrait + Rank Badge
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CutCornerShape(10.dp))
                    .background(HangarSlateBrush)
                    .border(1.2.dp, CoastalMetalBorder, CutCornerShape(10.dp))
                    .clickable { onToggleAvatarPicker(true) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("profile_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CutCornerShape(7.dp))
                        .border(1.5.dp, Color(activeAvatar.colorHex), CutCornerShape(7.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_operator_portrait_1796297464318),
                        contentDescription = profile.playerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.playerName,
                            color = ArenaWhite,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isCompactWidth) {
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(Color(activeRank.colorHex).copy(alpha = 0.22f))
                                    .border(1.dp, Color(activeRank.colorHex), CutCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${if (isAr) activeRank.titleAr else activeRank.titleEn} • ${profile.rankPoints}",
                                    color = Color(activeRank.colorHex),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.playerId, color = ArenaMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        if (profile.beginnerServer && !isCompactWidth) {
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(ArenaEmerald.copy(alpha = 0.20f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(strings.beginnerServer, color = ArenaEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Center Coastal Helipad Status Chip (shown on wide/landscape viewports)
            if (!isCompactWidth) {
                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(8.dp))
                        .background(HangarSlateBrush)
                        .border(1.dp, ArenaCyan.copy(alpha = 0.55f), CutCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(ArenaCyan))
                    Text(
                        text = "${strings.hangarLobby} • ${strings.fpsPerspective}",
                        color = ArenaCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // Right Status: Gold, Diamonds, Ping, Mail, Settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = if (isCompactWidth) Modifier.horizontalScroll(rememberScrollState()) else Modifier
            ) {
                CurrencyPill(strings.gold, profile.gold, ArenaGoldBright, Icons.Filled.MonetizationOn)
                CurrencyPill(strings.diamonds, profile.diamonds, ArenaCyan, Icons.Filled.Diamond)
                if (!isCompactWidth) {
                    LivePingBadge(pingMs)
                }

                IconButton(
                    onClick = { onOpenTab(LobbyTab.MAIL) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CutCornerShape(9.dp))
                        .background(HangarSlateBrush)
                        .border(1.2.dp, ArenaCyan.copy(alpha = 0.72f), CutCornerShape(9.dp))
                        .testTag("mail_button")
                ) {
                    NeonOnlineIcon("icon_mail", Icons.Filled.Mail, strings.mail, ArenaCyan, Modifier.size(20.dp))
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CutCornerShape(9.dp))
                        .background(HangarSlateBrush)
                        .border(1.2.dp, ArenaGoldBright.copy(alpha = 0.85f), CutCornerShape(9.dp))
                        .testTag("settings_button")
                ) {
                    NeonOnlineIcon("icon_settings", Icons.Filled.Settings, strings.settings, ArenaGoldBright, Modifier.size(20.dp))
                }
            }
        }

        // LEFT NAVIGATION RAIL
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 72.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LobbySideButton(strings.store, "icon_store", Icons.Filled.Storefront, ArenaGoldBright, isCompactWidth, { onOpenTab(LobbyTab.STORE) }, "nav_store")
            LobbySideButton(strings.luckRoyale, "icon_dice", Icons.Filled.Casino, ArenaViolet, isCompactWidth, { onOpenTab(LobbyTab.LUCK_ROYALE) }, "nav_luck")
            LobbySideButton(strings.missions, "icon_mission", Icons.Filled.AssignmentTurnedIn, ArenaEmerald, isCompactWidth, { onOpenTab(LobbyTab.MISSIONS) }, "nav_missions")
            LobbySideButton(strings.events, "icon_megaphone", Icons.Filled.Campaign, ArenaCrimson, isCompactWidth, { onOpenTab(LobbyTab.EVENTS) }, "nav_events")
            LobbySideButton("7D", "icon_gift", Icons.Filled.CardGiftcard, ArenaAmber, isCompactWidth, onOpenSevenDay, "nav_7day")
            // Daily Login Streak Claim Pill
            Row(
                modifier = Modifier
                    .then(if (isCompactWidth) Modifier.size(48.dp) else Modifier.widthIn(min = 114.dp).heightIn(min = 48.dp))
                    .clip(CutCornerShape(8.dp))
                    .background(if (streakClaimable) ArenaGold.copy(alpha = 0.24f) else Color(0xD80D1524))
                    .border(1.2.dp, if (streakClaimable) ArenaGoldBright else CoastalMetalBorder, CutCornerShape(8.dp))
                    .clickable(onClick = onClaimDailyStreak)
                    .padding(horizontal = if (isCompactWidth) 0.dp else 10.dp, vertical = 8.dp)
                    .testTag("daily_streak_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isCompactWidth) Arrangement.Center else Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = if (isAr) "سلسلة الدخول اليومي" else "Daily Streak",
                    tint = if (streakClaimable) ArenaGoldBright else ArenaMuted,
                    modifier = Modifier.size(18.dp)
                )
                if (!isCompactWidth) {
                    Text(
                        text = if (isAr) "سلسلة ${profile.dailyStreak}" else "Streak ${profile.dailyStreak}",
                        color = if (streakClaimable) ArenaGoldBright else ArenaWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // COMPACT QUICK CONTROLS STRIP (Time, Weather, Music, Surf, Screenshot, Perf, Photo Mode)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp)
                .horizontalScroll(rememberScrollState())
                .clip(CutCornerShape(10.dp))
                .background(HangarSlateBrush)
                .border(1.dp, CoastalMetalBorder, CutCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip(
                label = if (isAr) settings.graphics.timeOfDay.labelAr else settings.graphics.timeOfDay.labelEn,
                icon = Icons.Filled.WbSunny,
                tint = ArenaGoldBright,
                onClick = onCycleTimeOfDay,
                tag = "quick_time_button"
            )
            QuickChip(
                label = if (isAr) settings.graphics.weather.labelAr else settings.graphics.weather.labelEn,
                icon = Icons.Filled.Cloud,
                tint = ArenaCyan,
                onClick = onCycleWeather,
                tag = "quick_weather_button"
            )
            QuickIconChip(
                icon = if (settings.audio.muteMusic) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                desc = if (isAr) "الموسيقى" else "Music",
                tint = if (settings.audio.muteMusic) ArenaMuted else ArenaGoldBright,
                onClick = onToggleMusicMute,
                tag = "quick_music_button"
            )
            QuickIconChip(
                icon = Icons.Filled.Waves,
                desc = if (isAr) "أمواج البحر" else "Surf",
                tint = if (settings.audio.muteAmbient) ArenaMuted else ArenaCyan,
                onClick = onToggleSurfMute,
                tag = "quick_surf_button"
            )
            QuickIconChip(
                icon = Icons.Filled.CameraAlt,
                desc = if (isAr) "لقطة" else "Screenshot",
                tint = ArenaEmerald,
                onClick = onCaptureScreenshot,
                tag = "quick_screenshot_button"
            )
            QuickIconChip(
                icon = Icons.Filled.Speed,
                desc = "FPS / Perf",
                tint = if (showPerfOverlay) ArenaGoldBright else ArenaWhite,
                onClick = onTogglePerfOverlay,
                tag = "quick_perf_button"
            )
            QuickIconChip(
                icon = Icons.Filled.VisibilityOff,
                desc = if (isAr) "إخفاء الواجهة" else "Photo Mode",
                tint = ArenaWhite,
                onClick = onTogglePhotoMode,
                tag = "quick_photo_mode_button"
            )
        }

        if (isIntroPlaying) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .heightIn(min = 48.dp)
                    .clip(CutCornerShape(10.dp))
                    .background(ArenaObsidian.copy(alpha = 0.86f))
                    .border(1.2.dp, ArenaGoldBright, CutCornerShape(10.dp))
                    .clickable(onClick = onSkipIntro)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("skip_intro_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.FastForward, contentDescription = null, tint = ArenaGoldBright, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isAr) "اضغط لتخطي العرض" else "Tap to Skip Intro",
                    color = ArenaGoldBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showPerfOverlay) {
            PerfStatsOverlayCard(
                stats = perfStats,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 136.dp, top = 120.dp)
            )
        }

        statusBanner?.let { bannerMsg ->
            StatusToastPill(bannerMsg, Modifier.align(Alignment.TopCenter).padding(top = 118.dp))
        }

        // RIGHT NAVIGATION RAIL + HELIPAD RADAR MINIMAP
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isCompactWidth) {
                LobbyHelipadMinimap(
                    heroName = activeHero.name,
                    mapId = profile.selectedMapId,
                    isAr = isAr,
                    onOpenMap = { onOpenTab(LobbyTab.MAPS) }
                )
            }
            LobbySideButton(strings.vault, "icon_vault", Icons.Filled.AccessibilityNew, ArenaCyan, isCompactWidth, { onOpenTab(LobbyTab.VAULT) }, "nav_vault")
            LobbySideButton(strings.armory, "icon_crosshair", Icons.Filled.GpsFixed, ArenaGold, isCompactWidth, { onOpenTab(LobbyTab.ARMORY) }, "nav_armory")
            LobbySideButton(strings.garage, "icon_car", Icons.Filled.DirectionsCar, ArenaCrimson, isCompactWidth, { onOpenTab(LobbyTab.GARAGE) }, "nav_garage")
            LobbySideButton(strings.maps, "icon_map", Icons.Filled.Map, ArenaEmerald, isCompactWidth, { onOpenTab(LobbyTab.MAPS) }, "nav_maps")
        }

        // BOTTOM BAR: RESPONSIVE PORTRAIT VS LANDSCAPE
        if (isCompactWidth) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CutCornerShape(10.dp))
                            .background(HangarSlateBrush)
                            .border(1.2.dp, ArenaCyan.copy(alpha = 0.58f), CutCornerShape(10.dp))
                            .clickable { onOpenTab(LobbyTab.ARMORY) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("lobby_loadout_card"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(primaryWeapon.name, color = ArenaGoldBright, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text("${activeHero.name} • ${if (isAr) activePet.nameAr else activePet.nameEn}", color = ArenaCyan, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = { onTriggerEmote(profile.selectedEmoteId) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CutCornerShape(8.dp))
                            .background(ArenaGold.copy(alpha = 0.22f))
                            .border(1.2.dp, ArenaGoldBright, CutCornerShape(8.dp))
                    ) {
                        NeonOnlineIcon("icon_emote", Icons.Filled.EmojiEmotions, "Emote", ArenaGoldBright, Modifier.size(20.dp))
                    }
                    GoldEsportsButton(
                        text = strings.startMatch,
                        onClick = onStartMatch,
                        modifier = Modifier.height(52.dp),
                        icon = Icons.Filled.PlayArrow,
                        svgId = "icon_play",
                        testTag = "start_match_button"
                    )
                }
            }
        } else {
            // Landscape Bottom Row: Left Tactical Loadout + Agent Ability Cards | Right Mode & Deploy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Tactical Loadout Card
                    Column(
                        modifier = Modifier
                            .width(248.dp)
                            .clip(CutCornerShape(10.dp))
                            .background(HangarSlateBrush)
                            .border(1.2.dp, ArenaCyan.copy(alpha = 0.58f), CutCornerShape(10.dp))
                            .clickable { onOpenTab(LobbyTab.ARMORY) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("lobby_loadout_card"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.primaryLoadout, color = ArenaCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text(
                                text = "${primaryWeapon.name} (${primaryWeapon.category.name})",
                                color = ArenaGoldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            AttachmentChip(if (isAr) primaryLoadout.muzzle.labelAr else primaryLoadout.muzzle.labelEn, ArenaCyan)
                            AttachmentChip(if (isAr) primaryLoadout.optic.labelAr else primaryLoadout.optic.labelEn, ArenaGoldBright)
                            AttachmentChip(if (isAr) primaryLoadout.mag.labelAr else primaryLoadout.mag.labelEn, ArenaEmerald)
                        }
                        HorizontalDivider(color = CoastalMetalBorder.copy(alpha = 0.5f), thickness = 0.7.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.secondaryLoadout, color = ArenaMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${secondaryWeapon.name} (${secondaryWeapon.category.name})", color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    // Agent Ability Card + Emote Button
                    Row(
                        modifier = Modifier
                            .width(268.dp)
                            .clip(CutCornerShape(10.dp))
                            .background(HangarSlateBrush)
                            .border(1.2.dp, activeHero.rarity.color.copy(alpha = 0.78f), CutCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("lobby_agent_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(activeHero.name, color = ArenaWhite, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                RarityBadge(activeHero.rarity)
                                Box(
                                    modifier = Modifier
                                        .clip(CutCornerShape(4.dp))
                                        .background(Color(activePet.bodyColorHex).copy(alpha = 0.22f))
                                        .border(1.dp, Color(activePet.bodyColorHex), CutCornerShape(4.dp))
                                        .clickable { onOpenTab(LobbyTab.VAULT) }
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isAr) activePet.nameAr else activePet.nameEn,
                                        color = Color(activePet.bodyColorHex),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = "${activeHero.activeName}: ${if (isAr) activeHero.activeDescAr else activeHero.activeDescEn}",
                                color = ArenaCyan,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MiniSpecBar("SPD", activeHero.spd, ArenaCyan, Modifier.weight(1f))
                                MiniSpecBar("DEF", activeHero.def, ArenaGoldBright, Modifier.weight(1f))
                                MiniSpecBar("SUP", activeHero.sup, ArenaEmerald, Modifier.weight(1f))
                            }
                        }
                        IconButton(
                            onClick = { onTriggerEmote(profile.selectedEmoteId) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CutCornerShape(8.dp))
                                .background(ArenaGold.copy(alpha = 0.20f))
                                .border(1.2.dp, ArenaGoldBright, CutCornerShape(8.dp))
                        ) {
                            NeonOnlineIcon("icon_emote", Icons.Filled.EmojiEmotions, "Emote", ArenaGoldBright, Modifier.size(20.dp))
                        }
                    }
                }

                // Right: Mode Selector + Map Pill + BIG GOLDEN DEPLOY BUTTON
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GameMode.entries.forEach { mode ->
                                val selected = profile.selectedMode == mode
                                val label = when (language) {
                                    AppLanguage.ARABIC -> mode.labelAr
                                    AppLanguage.ENGLISH -> mode.labelEn
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CutCornerShape(7.dp))
                                        .background(if (selected) ArenaGold.copy(alpha = 0.26f) else Color(0xCC0D1524))
                                        .border(1.dp, if (selected) ArenaGoldBright else CoastalMetalBorder, CutCornerShape(7.dp))
                                        .clickable { onSelectMode(mode) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = if (selected) ArenaGoldBright else ArenaMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        val mapTitle = when (language) {
                            AppLanguage.ARABIC -> profile.selectedMapId.titleAr
                            AppLanguage.ENGLISH -> profile.selectedMapId.titleEn
                        }
                        Text(
                            text = "${strings.selectMap}: $mapTitle  •  360°",
                            color = ArenaCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CutCornerShape(6.dp))
                                .background(Color(0xC20D1524))
                                .border(1.dp, CoastalMetalBorder, CutCornerShape(6.dp))
                                .clickable { onOpenTab(LobbyTab.MAPS) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    GoldEsportsButton(
                        text = strings.startMatch,
                        onClick = onStartMatch,
                        modifier = Modifier.width(156.dp).height(54.dp),
                        icon = Icons.Filled.PlayArrow,
                        svgId = "icon_play",
                        testTag = "start_match_button"
                    )
                }
            }
        }

        // ACTIVE SUB-MENU OVERLAY
        if (activeTab != LobbyTab.NONE) {
            LobbySubMenuModal(
                tab = activeTab,
                profile = profile,
                language = language,
                strings = strings,
                luckResult = luckResult,
                onClose = { onOpenTab(LobbyTab.NONE) },
                onSelectHero = onSelectHero,
                onSelectWeapon = onSelectWeapon,
                onEquipOrBuySkin = onEquipOrBuySkin,
                onSelectOrBuyVehicle = onSelectOrBuyVehicle,
                onSelectMap = onSelectMap,
                onClaimMission = onClaimMission,
                onBuyStoreItem = onBuyStoreItem,
                onSpinLuckRoyale = onSpinLuckRoyale,
                onClearLuckResult = onClearLuckResult,
                onTriggerEmote = onTriggerEmote,
                onSelectOrBuyParachute = onSelectOrBuyParachute,
                onSelectOrBuyPet = onSelectOrBuyPet,
                onUpdateGunsmithAttachment = onUpdateGunsmithAttachment
            )
        }

        // 7-DAY BEGINNER SERVER REWARDS POPUP
        if (showSevenDayPopup) {
            SevenDayRewardsPopup(
                claimedDays = profile.claimedRewardDays,
                isAr = isAr,
                strings = strings,
                onClaim = onClaimDailyReward,
                onClose = onDismissSevenDay
            )
        }

        // AVATAR PICKER POPUP
        if (showAvatarPicker) {
            AvatarPickerModal(
                selectedAvatarId = profile.selectedAvatarId,
                strings = strings,
                onSelect = onSelectAvatar,
                onClose = { onToggleAvatarPicker(false) }
            )
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CutCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun QuickIconChip(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PerfStatsOverlayCard(stats: RenderPerfStats, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(CutCornerShape(10.dp))
            .background(ArenaObsidian.copy(alpha = 0.88f))
            .border(1.dp, ArenaCyan.copy(alpha = 0.68f), CutCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("perf_stats_card"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text("FPS: ${stats.fps}  •  Draws: ${stats.drawCalls}  •  Tris: ${stats.triangles}", color = ArenaGoldBright, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Text("Geoms: ${stats.geometries}  •  Tex: ${stats.textures}  •  Heap: ${stats.javaHeapMb}/${stats.nativeHeapMb}MB", color = ArenaCyan, fontSize = 12.sp)
        Text(stats.glRenderer, color = ArenaMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusToastPill(msg: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CutCornerShape(10.dp))
            .background(ArenaSurface.copy(alpha = 0.94f))
            .border(1.2.dp, ArenaGoldBright, CutCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("lobby_status_banner")
    ) {
        Text(msg, color = ArenaGoldBright, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun LobbyHelipadMinimap(
    heroName: String,
    mapId: IslandMapId,
    isAr: Boolean,
    onOpenMap: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(CutCornerShape(9.dp))
            .background(HangarSlateBrush)
            .border(1.2.dp, ArenaCyan.copy(alpha = 0.65f), CutCornerShape(9.dp))
            .clickable(onClick = onOpenMap)
            .padding(6.dp)
            .testTag("lobby_helipad_minimap"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color(0xFF091424))
                .border(1.4.dp, ArenaCyan.copy(alpha = 0.8f), CircleShape)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = size.minDimension * 0.44f
                drawCircle(ArenaCyan.copy(alpha = 0.25f), r, c, style = Stroke(1.4f))
                drawCircle(ArenaGoldBright.copy(alpha = 0.35f), r * 0.58f, c, style = Stroke(1.2f))
                // Hero dot (center-left)
                drawCircle(ArenaGoldBright, 4.5f, Offset(c.x - r * 0.25f, c.y + r * 0.1f))
                // Pet dot
                drawCircle(ArenaEmerald, 3.2f, Offset(c.x + r * 0.10f, c.y + r * 0.24f))
                // Parked Hypercar dot (right-rear bay)
                drawCircle(ArenaCyan, 4.2f, Offset(c.x + r * 0.42f, c.y - r * 0.45f))
            }
        }
        Text(
            text = "${if (isAr) mapId.titleAr else mapId.titleEn} • $heroName",
            color = ArenaCyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 126.dp)
        )
    }
}

@Composable
private fun AttachmentChip(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(CutCornerShape(4.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(0.8.dp, accent.copy(alpha = 0.52f), CutCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(label, color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniSpecBar(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = ArenaMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Box(modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Color(0xFF172234))) {
            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth((value / 100f).coerceIn(0f, 1f)).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun LobbySideButton(
    label: String,
    svgId: String,
    icon: ImageVector,
    accent: Color,
    iconOnly: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .then(if (iconOnly) Modifier.size(48.dp) else Modifier.widthIn(min = 114.dp).heightIn(min = 48.dp))
            .clip(CutCornerShape(8.dp))
            .background(HangarSlateBrush)
            .border(1.2.dp, accent.copy(alpha = 0.78f), CutCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (iconOnly) 0.dp else 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (iconOnly) Arrangement.Center else Arrangement.spacedBy(8.dp)
    ) {
        NeonOnlineIcon(svgId = svgId, fallbackIcon = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        if (!iconOnly) {
            Text(label, color = ArenaWhite, style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SevenDayRewardsPopup(
    claimedDays: Set<Int>,
    isAr: Boolean,
    strings: LocalizedStrings,
    onClaim: (DailyReward) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.82f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(CutCornerShape(16.dp))
                .background(ArenaSurface)
                .border(2.dp, ArenaGold, CutCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = ArenaGoldBright)
                    Text(strings.sevenDayRewards, color = ArenaGoldBright, style = MaterialTheme.typography.headlineMedium)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ArenaEmerald.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(strings.beginnerServer, color = ArenaEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("close_7day_button")) {
                    Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(GameCatalogs.defaultDailyRewards) { reward ->
                    val claimed = reward.day in claimedDays
                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (claimed) ArenaObsidian else ArenaSurfaceElevated)
                            .border(1.dp, if (claimed) ArenaCardBorder else ArenaGold, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("${strings.dayLabel} ${reward.day}", color = ArenaGoldBright, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = if (isAr) reward.titleAr else reward.titleEn,
                            color = ArenaWhite,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2
                        )
                        if (reward.goldAmount > 0) {
                            Text("+${reward.goldAmount} ${strings.gold}", color = ArenaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (reward.diamondAmount > 0) {
                            Text("+${reward.diamondAmount} ${strings.diamonds}", color = ArenaCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        GoldEsportsButton(
                            text = if (claimed) strings.claimed else strings.claim,
                            enabled = !claimed,
                            onClick = { onClaim(reward) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            testTag = "claim_day_${reward.day}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarPickerModal(
    selectedAvatarId: String,
    strings: LocalizedStrings,
    onSelect: (String) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .clip(CutCornerShape(14.dp))
                .background(ArenaSurface)
                .border(1.5.dp, ArenaGold, CutCornerShape(14.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Select Esports Avatar", color = ArenaGoldBright, style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameCatalogs.avatars.forEach { av ->
                    val sel = av.id == selectedAvatarId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) ArenaGold.copy(alpha = 0.2f) else ArenaSurfaceElevated)
                            .border(1.5.dp, if (sel) ArenaGoldBright else ArenaCardBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelect(av.id) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(av.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(av.badge, color = ArenaObsidian, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(av.name, color = ArenaWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
