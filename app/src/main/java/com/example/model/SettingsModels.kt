package com.example.model

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false)
}

enum class TimeOfDay(
    val labelEn: String,
    val labelAr: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val lightX: Float,
    val lightY: Float,
    val lightZ: Float,
    val sunIntensity: Float
) {
    MORNING("Morning", "صباحاً", 0xFF1D4ED8, 0xFFFDE68A, 0.72f, 0.56f, 0.42f, 0.92f),
    NOON("Noon", "ظهراً", 0xFF0284C7, 0xFFBAE6FD, 0.52f, 0.90f, 0.44f, 1.05f),
    SUNSET("Sunset", "غروب", 0xFF4C1D95, 0xFFFB923C, -0.78f, 0.34f, 0.52f, 0.85f),
    NIGHT("Night", "ليلاً", 0xFF070B19, 0xFF1E293B, 0.35f, 0.82f, -0.45f, 0.42f)
}

enum class WeatherPreset(val labelEn: String, val labelAr: String) {
    CLEAR("Clear", "صافي"),
    RAIN("Rain", "ممطر"),
    FOG("Fog", "ضباب"),
    STORM("Storm", "عاصفة")
}

enum class ColorblindMode(val labelEn: String, val labelAr: String) {
    NONE("Off", "إيقاف"),
    DEUTERANOPIA("Deuteranopia", "عمى الأخضر"),
    PROTANOPIA("Protanopia", "عمى الأحمر"),
    TRITANOPIA("Tritanopia", "عمى الأزرق")
}

enum class GraphicsQuality(val labelEn: String, val labelAr: String, val renderScale: Float, val drawDist: Float) {
    VERY_LOW("Very Low", "منخفضة جداً", 0.70f, 110f),
    LOW("Low", "منخفضة", 0.80f, 140f),
    MEDIUM("Medium", "متوسطة", 0.90f, 175f),
    HIGH("High", "عالية", 1.0f, 220f),
    ULTRA("Ultra", "فائقة", 1.0f, 270f);

    fun maxRainParticles(): Int = when (this) {
        VERY_LOW, LOW -> 0
        MEDIUM -> 4000
        HIGH, ULTRA -> 15000
    }

    fun downgradeOneTier(): GraphicsQuality = when (this) {
        ULTRA -> HIGH
        HIGH -> MEDIUM
        MEDIUM -> LOW
        LOW, VERY_LOW -> VERY_LOW
    }
}

enum class VehicleControlMode(val labelEn: String, val labelAr: String) {
    TWO_HAND("Two-Hand Buttons", "أزرار باليدين"),
    ONE_HAND("One-Hand Joystick", "عصا تحكم بيد واحدة")
}

enum class HudButtonId(val labelEn: String, val labelAr: String) {
    JOYSTICK("Joystick", "التحرك"),
    FIRE_RIGHT("Fire (R)", "إطلاق (يمين)"),
    FIRE_LEFT("Fire (L)", "إطلاق (يسار)"),
    SCOPE("Scope", "منظار"),
    JUMP("Jump", "قفز"),
    CROUCH("Crouch", "انحناء"),
    PRONE("Prone", "انبطاح"),
    CLIMB("Climb", "تسلق"),
    GLOO_WALL("Ice/Gloo", "جدار جليد"),
    HERO_SKILL("Skill", "مهارة البطل"),
    RELOAD("Reload", "تلقيم"),
    MEDKIT("Medkit", "علاج"),
    INTERACT("Interact", "تفاعل"),
    WEAPON_SWITCH("Weapons", "الأسلحة"),
    EMOTE("Emote", "رقصة"),
    THROWABLE("Grenade", "قنبلة"),
    INSPECT("Inspect", "فحص"),
    LEAN_LEFT("Lean L", "ميل ◄"),
    LEAN_RIGHT("Lean R", "ميل ►"),
    WEAPON_WHEEL("Wheel", "عجلة السلاح")
}

data class HudButtonLayout(
    val id: HudButtonId,
    val xFraction: Float, // 0f..1f across screen width
    val yFraction: Float, // 0f..1f across screen height
    val scale: Float = 1.0f,
    val opacity: Float = 0.88f,
    val visible: Boolean = true
)

data class ControlsSettings(
    val oneButtonFire: Boolean = true,
    val twoButtonFire: Boolean = false,
    val autoAim: Boolean = true,
    val aimAssist: Boolean = true,
    val autoWeaponSwitch: Boolean = true,
    val autoReload: Boolean = true,
    val autoSprint: Boolean = true,
    val continuousSprint: Boolean = false,
    val jumpEnabled: Boolean = true,
    val crouchEnabled: Boolean = true,
    val proneEnabled: Boolean = true,
    val climbEnabled: Boolean = true,
    val thirdPersonPerspective: Boolean = false,
    val showJoystick: Boolean = true,
    val cameraShake: Boolean = true,
    val quickWeaponSwitch: Boolean = true,
    val showInteractButton: Boolean = true,
    val autoOpenDoors: Boolean = true
)

data class SensitivitySettings(
    val general: Int = 100,
    val redDot: Int = 95,
    val scope2x: Int = 80,
    val scope4x: Int = 65,
    val sniperScope: Int = 50,
    val freeLook: Int = 110,
    val camera: Int = 100,
    val aiming: Int = 85
)

data class GraphicsSettings(
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsCap: Int = 60, // 30, 45, 60, 90
    val shadows: Boolean = true,
    val lighting: Boolean = true,
    val textures: Boolean = true,
    val vfx: Boolean = true,
    val reflections: Boolean = true,
    val antiAliasing: Boolean = true,
    val performanceMode: Boolean = false,
    val weather: WeatherPreset = WeatherPreset.CLEAR,
    val timeOfDay: TimeOfDay = TimeOfDay.NOON
)

data class AudioSettings(
    val master: Int = 85,
    val music: Int = 60,
    val weapons: Int = 90,
    val footsteps: Int = 85,
    val environment: Int = 70,
    val vehicles: Int = 80,
    val notifications: Int = 85,
    val voiceChat: Int = 75,
    val ambient: Int = 55,
    val uiVolume: Int = 80,
    val muteMaster: Boolean = false,
    val muteMusic: Boolean = false,
    val muteVoiceChat: Boolean = false,
    val muteAmbient: Boolean = true
)

data class AutoPickupSettings(
    val weapons: Boolean = true,
    val ammo: Boolean = true,
    val medkits: Boolean = true,
    val armor: Boolean = true,
    val attachments: Boolean = true,
    val priorityWeapon: WeaponCategory = WeaponCategory.AR,
    val maxArAmmo: Int = 180,
    val maxSmgAmmo: Int = 150,
    val maxSniperAmmo: Int = 40
)

data class VehicleSettings(
    val carSensitivity: Int = 100,
    val boatSensitivity: Int = 100,
    val layoutRightSteer: Boolean = false,
    val controlMode: VehicleControlMode = VehicleControlMode.TWO_HAND,
    val autoCameraFollow: Boolean = true,
    val cameraAngleHigh: Boolean = false
)

data class PrivacySettings(
    val profilePublic: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val allowFriendInvites: Boolean = true,
    val allowSpectators: Boolean = true
)

data class NotificationSettings(
    val matchInvites: Boolean = true,
    val dailyRewards: Boolean = true,
    val eventsAndDrops: Boolean = true,
    val clanMessages: Boolean = true
)

data class AccessibilitySettings(
    val uiScale: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val visualSubtitles: Boolean = true,
    val colorblindMode: ColorblindMode = ColorblindMode.NONE
)

data class GameSettings(
    val controls: ControlsSettings = ControlsSettings(),
    val sensitivity: SensitivitySettings = SensitivitySettings(),
    val graphics: GraphicsSettings = GraphicsSettings(),
    val audio: AudioSettings = AudioSettings(),
    val autoPickup: AutoPickupSettings = AutoPickupSettings(),
    val vehicles: VehicleSettings = VehicleSettings(),
    val language: AppLanguage = AppLanguage.ARABIC,
    val privacy: PrivacySettings = PrivacySettings(),
    val notifications: NotificationSettings = NotificationSettings(),
    val accessibility: AccessibilitySettings = AccessibilitySettings(),
    val activeHudPreset: Int = 0, // 0, 1, 2
    val hudPresets: List<Map<HudButtonId, HudButtonLayout>> = listOf(
        defaultHudLayout(),
        clawHudLayout(),
        minimalHudLayout()
    )
) {
    val currentHudLayout: Map<HudButtonId, HudButtonLayout>
        get() = hudPresets.getOrElse(activeHudPreset) { defaultHudLayout() }
}

fun defaultHudLayout(): Map<HudButtonId, HudButtonLayout> = mapOf(
    HudButtonId.JOYSTICK to HudButtonLayout(HudButtonId.JOYSTICK, 0.11f, 0.76f, 1.0f, 0.86f, true),
    HudButtonId.FIRE_RIGHT to HudButtonLayout(HudButtonId.FIRE_RIGHT, 0.90f, 0.72f, 1.18f, 0.90f, true),
    HudButtonId.FIRE_LEFT to HudButtonLayout(HudButtonId.FIRE_LEFT, 0.26f, 0.58f, 0.90f, 0.76f, false),
    HudButtonId.SCOPE to HudButtonLayout(HudButtonId.SCOPE, 0.90f, 0.46f, 0.94f, 0.82f, true),
    HudButtonId.PRONE to HudButtonLayout(HudButtonId.PRONE, 0.90f, 0.89f, 0.86f, 0.80f, true),
    HudButtonId.LEAN_RIGHT to HudButtonLayout(HudButtonId.LEAN_RIGHT, 0.90f, 0.28f, 0.82f, 0.76f, true),
    HudButtonId.RELOAD to HudButtonLayout(HudButtonId.RELOAD, 0.80f, 0.46f, 0.88f, 0.82f, true),
    HudButtonId.GLOO_WALL to HudButtonLayout(HudButtonId.GLOO_WALL, 0.80f, 0.64f, 0.90f, 0.82f, true),
    HudButtonId.CROUCH to HudButtonLayout(HudButtonId.CROUCH, 0.80f, 0.83f, 0.88f, 0.80f, true),
    HudButtonId.LEAN_LEFT to HudButtonLayout(HudButtonId.LEAN_LEFT, 0.80f, 0.28f, 0.82f, 0.76f, true),
    HudButtonId.EMOTE to HudButtonLayout(HudButtonId.EMOTE, 0.80f, 0.14f, 0.80f, 0.72f, false),
    HudButtonId.THROWABLE to HudButtonLayout(HudButtonId.THROWABLE, 0.70f, 0.46f, 0.88f, 0.80f, true),
    HudButtonId.HERO_SKILL to HudButtonLayout(HudButtonId.HERO_SKILL, 0.70f, 0.64f, 0.92f, 0.84f, true),
    HudButtonId.JUMP to HudButtonLayout(HudButtonId.JUMP, 0.70f, 0.83f, 0.92f, 0.82f, true),
    HudButtonId.INSPECT to HudButtonLayout(HudButtonId.INSPECT, 0.70f, 0.28f, 0.80f, 0.72f, false),
    HudButtonId.CLIMB to HudButtonLayout(HudButtonId.CLIMB, 0.60f, 0.46f, 0.84f, 0.76f, true),
    HudButtonId.WEAPON_WHEEL to HudButtonLayout(HudButtonId.WEAPON_WHEEL, 0.60f, 0.64f, 0.92f, 0.86f, true),
    HudButtonId.MEDKIT to HudButtonLayout(HudButtonId.MEDKIT, 0.60f, 0.83f, 0.88f, 0.82f, true),
    HudButtonId.WEAPON_SWITCH to HudButtonLayout(HudButtonId.WEAPON_SWITCH, 0.60f, 0.28f, 0.88f, 0.82f, true),
    HudButtonId.INTERACT to HudButtonLayout(HudButtonId.INTERACT, 0.50f, 0.56f, 0.92f, 0.88f, true)
)

fun clawHudLayout(): Map<HudButtonId, HudButtonLayout> = defaultHudLayout().toMutableMap().apply {
    put(HudButtonId.SCOPE, HudButtonLayout(HudButtonId.SCOPE, 0.88f, 0.30f, 1.0f, 0.86f, true))
    put(HudButtonId.GLOO_WALL, HudButtonLayout(HudButtonId.GLOO_WALL, 0.80f, 0.64f, 0.98f, 0.86f, true))
    put(HudButtonId.WEAPON_WHEEL, HudButtonLayout(HudButtonId.WEAPON_WHEEL, 0.60f, 0.64f, 0.96f, 0.88f, true))
}

fun minimalHudLayout(): Map<HudButtonId, HudButtonLayout> = defaultHudLayout().toMutableMap().apply {
    put(HudButtonId.EMOTE, HudButtonLayout(HudButtonId.EMOTE, 0.80f, 0.14f, 0.80f, 0.65f, false))
    put(HudButtonId.CLIMB, HudButtonLayout(HudButtonId.CLIMB, 0.60f, 0.46f, 0.84f, 0.65f, false))
    put(HudButtonId.INSPECT, HudButtonLayout(HudButtonId.INSPECT, 0.70f, 0.28f, 0.80f, 0.65f, false))
    put(HudButtonId.LEAN_LEFT, HudButtonLayout(HudButtonId.LEAN_LEFT, 0.80f, 0.28f, 0.80f, 0.65f, false))
    put(HudButtonId.LEAN_RIGHT, HudButtonLayout(HudButtonId.LEAN_RIGHT, 0.90f, 0.28f, 0.80f, 0.65f, false))
}
