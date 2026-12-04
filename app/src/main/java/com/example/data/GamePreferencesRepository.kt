package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zizwarDataStore by preferencesDataStore(name = "zizwar_arena_prefs")

data class PersistedPlayerProfile(
    val playerName: String = "ZIZWAR_HERO",
    val playerId: String = "ZW-804921",
    val authProvider: AuthProvider = AuthProvider.GUEST,
    val isLoggedIn: Boolean = false,
    val ageVerified: Boolean = false,
    val beginnerServer: Boolean = true,
    val gold: Int = 5000,
    val diamonds: Int = 500,
    val selectedHeroId: String = "vex",
    val selectedWeaponId: String = "ak47",
    val selectedVehicleId: String = "veneno",
    val selectedMapId: IslandMapId = IslandMapId.DRAGON_ISLAND,
    val selectedMode: GameMode = GameMode.BATTLE_ROYALE,
    val selectedAvatarId: String = "av_dragon",
    val selectedEmoteId: String = "em_victory",
    val unlockedHeroIds: Set<String> = setOf("vex", "titan", "medix", "volt", "frost"),
    val unlockedSkinIds: Set<String> = setOf("ak_default", "m4_default", "mp40_default", "m1887_default", "awm_default", "rpg_default", "katana_default"),
    val equippedSkins: Map<String, String> = mapOf(
        "ak47" to "ak_default",
        "m4a1" to "m4_default",
        "mp40" to "mp40_default",
        "m1887" to "m1887_default",
        "awm" to "awm_default",
        "rpg7" to "rpg_default",
        "katana" to "katana_default"
    ),
    val unlockedVehicleIds: Set<String> = setOf("veneno", "mercenary"),
    val unlockedEmoteIds: Set<String> = setOf("em_victory", "em_salute"),
    val claimedRewardDays: Set<Int> = emptySet(),
    val claimedMissionIds: Set<String> = emptySet(),
    val killsTotal: Int = 0,
    val matchesPlayed: Int = 0,
    val winsTotal: Int = 0,
    val rankPoints: Int = 1050,
    val selectedParachuteId: String = "para_azure",
    val unlockedParachuteIds: Set<String> = setOf("para_azure"),
    val selectedPetId: String = "cyber_falcon",
    val unlockedPetIds: Set<String> = setOf("cyber_falcon"),
    val gunsmithLoadouts: Map<String, WeaponGunsmithLoadout> = emptyMap(),
    val lastDailyClaimMs: Long = 0L,
    val dailyStreak: Int = 0
)

object DailyStreakCalculator {
    private const val MIN_GAP_MS = 20L * 60L * 60L * 1000L
    private const val EXPIRY_MS = 48L * 60L * 60L * 1000L

    fun canClaim(lastClaimMs: Long, nowMs: Long): Boolean {
        if (lastClaimMs <= 0L) return true
        return (nowMs - lastClaimMs) >= MIN_GAP_MS
    }

    fun nextStreak(currentStreak: Int, lastClaimMs: Long, nowMs: Long): Int {
        if (lastClaimMs <= 0L) return 1
        val delta = nowMs - lastClaimMs
        return if (delta > EXPIRY_MS) 1 else (currentStreak + 1).coerceAtLeast(1)
    }

    fun goldRewardForStreak(streak: Int): Int {
        val s = streak.coerceAtLeast(1)
        return (250 + (s - 1) * 50).coerceAtMost(500)
    }
}

class GamePreferencesRepository(private val context: Context) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val settingsAdapter = moshi.adapter(GameSettingsDto::class.java)
    private val profileAdapter = moshi.adapter(PersistedPlayerProfileDto::class.java)

    private object Keys {
        val PROFILE_JSON = stringPreferencesKey("profile_json")
        val SETTINGS_JSON = stringPreferencesKey("settings_json_v6")
    }

    val profileFlow: Flow<PersistedPlayerProfile> = context.zizwarDataStore.data.map { prefs ->
        val raw = prefs[Keys.PROFILE_JSON]
        if (raw.isNullOrBlank()) PersistedPlayerProfile()
        else runCatching { profileAdapter.fromJson(raw)?.toDomain() }.getOrNull() ?: PersistedPlayerProfile()
    }

    val settingsFlow: Flow<GameSettings> = context.zizwarDataStore.data.map { prefs ->
        val raw = prefs[Keys.SETTINGS_JSON]
        if (raw.isNullOrBlank()) GameSettings()
        else runCatching { settingsAdapter.fromJson(raw)?.toDomain() }.getOrNull() ?: GameSettings()
    }

    suspend fun saveProfile(profile: PersistedPlayerProfile) {
        context.zizwarDataStore.edit { prefs ->
            prefs[Keys.PROFILE_JSON] = profileAdapter.toJson(PersistedPlayerProfileDto.fromDomain(profile))
        }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.zizwarDataStore.edit { prefs ->
            prefs[Keys.SETTINGS_JSON] = settingsAdapter.toJson(GameSettingsDto.fromDomain(settings))
        }
    }

    suspend fun resetSettings() {
        saveSettings(GameSettings())
    }

    suspend fun clearAllLocalData() {
        context.zizwarDataStore.edit { it.clear() }
    }
}

// Moshi-safe DTOs
data class PersistedPlayerProfileDto(
    val playerName: String = "ZIZWAR_HERO",
    val playerId: String = "ZW-804921",
    val authProvider: String = "GUEST",
    val isLoggedIn: Boolean = false,
    val ageVerified: Boolean = false,
    val beginnerServer: Boolean = true,
    val gold: Int = 5000,
    val diamonds: Int = 500,
    val selectedHeroId: String = "vex",
    val selectedWeaponId: String = "ak47",
    val selectedVehicleId: String = "veneno",
    val selectedMapId: String = "DRAGON_ISLAND",
    val selectedMode: String = "BATTLE_ROYALE",
    val selectedAvatarId: String = "av_dragon",
    val selectedEmoteId: String = "em_victory",
    val unlockedHeroIds: List<String> = listOf("vex", "titan", "medix", "volt", "frost"),
    val unlockedSkinIds: List<String> = listOf("ak_default", "m4_default", "mp40_default", "m1887_default", "awm_default", "rpg_default", "katana_default"),
    val equippedSkins: Map<String, String> = mapOf("ak47" to "ak_default", "rpg7" to "rpg_default", "katana" to "katana_default"),
    val unlockedVehicleIds: List<String> = listOf("veneno", "mercenary"),
    val unlockedEmoteIds: List<String> = listOf("em_victory", "em_salute"),
    val claimedRewardDays: List<Int> = emptyList(),
    val claimedMissionIds: List<String> = emptyList(),
    val killsTotal: Int = 0,
    val matchesPlayed: Int = 0,
    val winsTotal: Int = 0,
    val rankPoints: Int = 1050,
    val selectedParachuteId: String = "para_azure",
    val unlockedParachuteIds: List<String> = listOf("para_azure"),
    val selectedPetId: String = "cyber_falcon",
    val unlockedPetIds: List<String> = listOf("cyber_falcon"),
    val gunsmithLoadouts: Map<String, WeaponGunsmithDto> = emptyMap(),
    val lastDailyClaimMs: Long = 0L,
    val dailyStreak: Int = 0
) {
    fun toDomain() = PersistedPlayerProfile(
        playerName = playerName,
        playerId = playerId,
        authProvider = runCatching { AuthProvider.valueOf(authProvider) }.getOrDefault(AuthProvider.GUEST),
        isLoggedIn = isLoggedIn,
        ageVerified = ageVerified,
        beginnerServer = beginnerServer,
        gold = gold,
        diamonds = diamonds,
        selectedHeroId = selectedHeroId,
        selectedWeaponId = selectedWeaponId,
        selectedVehicleId = selectedVehicleId,
        selectedMapId = runCatching { IslandMapId.valueOf(selectedMapId) }.getOrDefault(IslandMapId.DRAGON_ISLAND),
        selectedMode = runCatching { GameMode.valueOf(selectedMode) }.getOrDefault(GameMode.BATTLE_ROYALE),
        selectedAvatarId = selectedAvatarId,
        selectedEmoteId = selectedEmoteId,
        unlockedHeroIds = unlockedHeroIds.toSet(),
        unlockedSkinIds = unlockedSkinIds.toSet(),
        equippedSkins = equippedSkins,
        unlockedVehicleIds = unlockedVehicleIds.toSet(),
        unlockedEmoteIds = unlockedEmoteIds.toSet(),
        claimedRewardDays = claimedRewardDays.toSet(),
        claimedMissionIds = claimedMissionIds.toSet(),
        killsTotal = killsTotal,
        matchesPlayed = matchesPlayed,
        winsTotal = winsTotal,
        rankPoints = rankPoints,
        selectedParachuteId = selectedParachuteId,
        unlockedParachuteIds = unlockedParachuteIds.toSet(),
        selectedPetId = selectedPetId,
        unlockedPetIds = unlockedPetIds.toSet(),
        gunsmithLoadouts = gunsmithLoadouts.mapValues { (_, dto) -> dto.toDomain() },
        lastDailyClaimMs = lastDailyClaimMs,
        dailyStreak = dailyStreak
    )

    companion object {
        fun fromDomain(p: PersistedPlayerProfile) = PersistedPlayerProfileDto(
            playerName = p.playerName,
            playerId = p.playerId,
            authProvider = p.authProvider.name,
            isLoggedIn = p.isLoggedIn,
            ageVerified = p.ageVerified,
            beginnerServer = p.beginnerServer,
            gold = p.gold,
            diamonds = p.diamonds,
            selectedHeroId = p.selectedHeroId,
            selectedWeaponId = p.selectedWeaponId,
            selectedVehicleId = p.selectedVehicleId,
            selectedMapId = p.selectedMapId.name,
            selectedMode = p.selectedMode.name,
            selectedAvatarId = p.selectedAvatarId,
            selectedEmoteId = p.selectedEmoteId,
            unlockedHeroIds = p.unlockedHeroIds.toList(),
            unlockedSkinIds = p.unlockedSkinIds.toList(),
            equippedSkins = p.equippedSkins,
            unlockedVehicleIds = p.unlockedVehicleIds.toList(),
            unlockedEmoteIds = p.unlockedEmoteIds.toList(),
            claimedRewardDays = p.claimedRewardDays.toList(),
            claimedMissionIds = p.claimedMissionIds.toList(),
            killsTotal = p.killsTotal,
            matchesPlayed = p.matchesPlayed,
            winsTotal = p.winsTotal,
            rankPoints = p.rankPoints,
            selectedParachuteId = p.selectedParachuteId,
            unlockedParachuteIds = p.unlockedParachuteIds.toList(),
            selectedPetId = p.selectedPetId,
            unlockedPetIds = p.unlockedPetIds.toList(),
            gunsmithLoadouts = p.gunsmithLoadouts.mapValues { (_, l) -> WeaponGunsmithDto.fromDomain(l) },
            lastDailyClaimMs = p.lastDailyClaimMs,
            dailyStreak = p.dailyStreak
        )
    }
}

data class WeaponGunsmithDto(
    val muzzle: String = "STANDARD",
    val optic: String = "HOLO_1X",
    val mag: String = "STANDARD",
    val grip: String = "NONE"
) {
    fun toDomain() = WeaponGunsmithLoadout(
        muzzle = runCatching { MuzzleAttachment.valueOf(muzzle) }.getOrDefault(MuzzleAttachment.STANDARD),
        optic = runCatching { OpticAttachment.valueOf(optic) }.getOrDefault(OpticAttachment.HOLO_1X),
        mag = runCatching { MagAttachment.valueOf(mag) }.getOrDefault(MagAttachment.STANDARD),
        grip = runCatching { GripAttachment.valueOf(grip) }.getOrDefault(GripAttachment.NONE)
    )

    companion object {
        fun fromDomain(l: WeaponGunsmithLoadout) = WeaponGunsmithDto(
            muzzle = l.muzzle.name,
            optic = l.optic.name,
            mag = l.mag.name,
            grip = l.grip.name
        )
    }
}

data class HudButtonLayoutDto(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float,
    val opacity: Float,
    val visible: Boolean
)

data class AccessibilityDto(
    val uiScale: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val visualSubtitles: Boolean = true,
    val colorblindMode: String = "NONE"
) {
    fun toDomain() = AccessibilitySettings(
        uiScale = uiScale.coerceIn(0.85f, 1.35f),
        reduceMotion = reduceMotion,
        visualSubtitles = visualSubtitles,
        colorblindMode = runCatching { ColorblindMode.valueOf(colorblindMode) }.getOrDefault(ColorblindMode.NONE)
    )

    companion object {
        fun fromDomain(a: AccessibilitySettings) = AccessibilityDto(
            uiScale = a.uiScale.coerceIn(0.85f, 1.35f),
            reduceMotion = a.reduceMotion,
            visualSubtitles = a.visualSubtitles,
            colorblindMode = a.colorblindMode.name
        )
    }
}

data class GameSettingsDto(
    val schemaVersion: Int = 2,
    val controls: ControlsSettings = ControlsSettings(),
    val sensitivity: SensitivitySettings = SensitivitySettings(),
    val quality: String = "HIGH",
    val fpsCap: Int = 60,
    val shadows: Boolean = true,
    val lighting: Boolean = true,
    val textures: Boolean = true,
    val vfx: Boolean = true,
    val reflections: Boolean = true,
    val antiAliasing: Boolean = true,
    val performanceMode: Boolean = false,
    val weather: String = "CLEAR",
    val timeOfDay: String = "NOON",
    val audio: AudioSettings = AudioSettings(),
    val autoWeapons: Boolean = true,
    val autoAmmo: Boolean = true,
    val autoMedkits: Boolean = true,
    val autoArmor: Boolean = true,
    val autoAttachments: Boolean = true,
    val priorityWeapon: String = "AR",
    val maxArAmmo: Int = 180,
    val maxSmgAmmo: Int = 150,
    val maxSniperAmmo: Int = 40,
    val carSensitivity: Int = 100,
    val boatSensitivity: Int = 100,
    val layoutRightSteer: Boolean = false,
    val vehicleControlMode: String = "TWO_HAND",
    val autoCameraFollow: Boolean = true,
    val cameraAngleHigh: Boolean = false,
    val language: String = "ARABIC",
    val privacy: PrivacySettings = PrivacySettings(),
    val notifications: NotificationSettings = NotificationSettings(),
    val accessibility: AccessibilityDto = AccessibilityDto(),
    val activeHudPreset: Int = 0,
    val hudPresets: List<List<HudButtonLayoutDto>> = emptyList()
) {
    fun toDomain(): GameSettings {
        val parsedPresets = if (hudPresets.size == 3) {
            hudPresets.map { list ->
                val base = defaultHudLayout().toMutableMap()
                list.forEach { dto ->
                    runCatching { HudButtonId.valueOf(dto.id) }.getOrNull()?.let { id ->
                        base[id] = HudButtonLayout(id, dto.xFraction, dto.yFraction, dto.scale, dto.opacity, dto.visible)
                    }
                }
                base.toMap()
            }
        } else listOf(defaultHudLayout(), clawHudLayout(), minimalHudLayout())

        return GameSettings(
            controls = controls,
            sensitivity = sensitivity,
            graphics = GraphicsSettings(
                quality = runCatching { GraphicsQuality.valueOf(quality) }.getOrDefault(GraphicsQuality.HIGH),
                fpsCap = fpsCap,
                shadows = shadows,
                lighting = lighting,
                textures = textures,
                vfx = vfx,
                reflections = reflections,
                antiAliasing = antiAliasing,
                performanceMode = performanceMode,
                weather = runCatching { WeatherPreset.valueOf(weather) }.getOrDefault(WeatherPreset.CLEAR),
                timeOfDay = runCatching { TimeOfDay.valueOf(timeOfDay) }.getOrDefault(TimeOfDay.NOON)
            ),
            audio = audio,
            autoPickup = AutoPickupSettings(
                weapons = autoWeapons,
                ammo = autoAmmo,
                medkits = autoMedkits,
                armor = autoArmor,
                attachments = autoAttachments,
                priorityWeapon = runCatching { WeaponCategory.valueOf(priorityWeapon) }.getOrDefault(WeaponCategory.AR),
                maxArAmmo = maxArAmmo,
                maxSmgAmmo = maxSmgAmmo,
                maxSniperAmmo = maxSniperAmmo
            ),
            vehicles = VehicleSettings(
                carSensitivity = carSensitivity,
                boatSensitivity = boatSensitivity,
                layoutRightSteer = layoutRightSteer,
                controlMode = runCatching { VehicleControlMode.valueOf(vehicleControlMode) }.getOrDefault(VehicleControlMode.TWO_HAND),
                autoCameraFollow = autoCameraFollow,
                cameraAngleHigh = cameraAngleHigh
            ),
            language = runCatching { AppLanguage.valueOf(language) }.getOrDefault(AppLanguage.ARABIC),
            privacy = privacy,
            notifications = notifications,
            accessibility = accessibility.toDomain(),
            activeHudPreset = activeHudPreset.coerceIn(0, 2),
            hudPresets = parsedPresets
        )
    }

    companion object {
        fun fromDomain(s: GameSettings) = GameSettingsDto(
            schemaVersion = 2,
            controls = s.controls,
            sensitivity = s.sensitivity,
            quality = s.graphics.quality.name,
            fpsCap = s.graphics.fpsCap,
            shadows = s.graphics.shadows,
            lighting = s.graphics.lighting,
            textures = s.graphics.textures,
            vfx = s.graphics.vfx,
            reflections = s.graphics.reflections,
            antiAliasing = s.graphics.antiAliasing,
            performanceMode = s.graphics.performanceMode,
            weather = s.graphics.weather.name,
            timeOfDay = s.graphics.timeOfDay.name,
            audio = s.audio,
            autoWeapons = s.autoPickup.weapons,
            autoAmmo = s.autoPickup.ammo,
            autoMedkits = s.autoPickup.medkits,
            autoArmor = s.autoPickup.armor,
            autoAttachments = s.autoPickup.attachments,
            priorityWeapon = s.autoPickup.priorityWeapon.name,
            maxArAmmo = s.autoPickup.maxArAmmo,
            maxSmgAmmo = s.autoPickup.maxSmgAmmo,
            maxSniperAmmo = s.autoPickup.maxSniperAmmo,
            carSensitivity = s.vehicles.carSensitivity,
            boatSensitivity = s.vehicles.boatSensitivity,
            layoutRightSteer = s.vehicles.layoutRightSteer,
            vehicleControlMode = s.vehicles.controlMode.name,
            autoCameraFollow = s.vehicles.autoCameraFollow,
            cameraAngleHigh = s.vehicles.cameraAngleHigh,
            language = s.language.name,
            privacy = s.privacy,
            notifications = s.notifications,
            accessibility = AccessibilityDto.fromDomain(s.accessibility),
            activeHudPreset = s.activeHudPreset,
            hudPresets = s.hudPresets.map { preset ->
                preset.values.map { b ->
                    HudButtonLayoutDto(b.id.name, b.xFraction, b.yFraction, b.scale, b.opacity, b.visible)
                }
            }
        )
    }
}
