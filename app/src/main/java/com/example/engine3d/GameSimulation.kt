package com.example.engine3d

import com.example.audio.SoundEngine
import com.example.model.*
import kotlin.math.*
import kotlin.random.Random

enum class DropPhase { IN_DROPSHIP, FREEFALL, PARACHUTING, LANDED }

data class BulletTracer(
    var x: Float, var y: Float, var z: Float,
    var dx: Float, var dy: Float, var dz: Float,
    var life: Float,
    val colorHex: Long
)

data class ShellCasing(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var rotDeg: Float,
    var life: Float
)

data class ActiveSkillVfx(
    val heroId: String,
    var x: Float, var y: Float, var z: Float,
    var yaw: Float,
    var remainingSec: Float,
    val maxSec: Float
)

data class ThrownProjectile(
    val type: ThrowableType,
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var fuseSec: Float
)

data class ExplosionShockwave(
    val x: Float, val y: Float, val z: Float,
    var remainingSec: Float,
    val maxSec: Float,
    val colorHex: Long
)

data class SmokeCloud(
    val x: Float, val y: Float, val z: Float,
    var remainingSec: Float
)

data class AirdropCrate(
    val id: String,
    val x: Float,
    var y: Float,
    val z: Float,
    var landed: Boolean = false,
    var looted: Boolean = false
)

data class GunfirePing(
    val x: Float,
    val z: Float,
    var remainingSec: Float
)

data class GlooWallEntity(
    val x: Float, val y: Float, val z: Float,
    val rotY: Float,
    val isIce: Boolean,
    var hp: Float = 280f
) {
    val collider = AabbCollider(x - 1.6f, y, z - 0.5f, x + 1.6f, y + 2.4f, z + 0.5f, "gloo")
}

data class VehicleEntity(
    val def: VehicleDefinition,
    var x: Float, var y: Float, var z: Float,
    var yawDeg: Float,
    var speed: Float = 0f,
    var hp: Float = def.maxArmor.toFloat(),
    var occupiedByPlayer: Boolean = false
)

data class BotEntity(
    val id: String,
    val hero: HeroDefinition,
    val animator: CharacterAnimator = CharacterAnimator(),
    var x: Float, var y: Float, var z: Float,
    var yawDeg: Float,
    var hp: Float = 150f,
    var maxHp: Float = 150f,
    var armor: Float = 65f,
    var armorBroken: Boolean = false,
    var alive: Boolean = true,
    var animState: AnimState = AnimState.IDLE,
    var fireCooldown: Float = 1.0f,
    var moveDirTimer: Float = 0f,
    var targetYaw: Float = 0f,
    var isDecoy: Boolean = false,
    var decoyTimer: Float = 0f,
    var isAlly: Boolean = false,
    var stunTimer: Float = 0f
)

data class KillFeedEntry(
    val killer: String,
    val victim: String,
    val weapon: String,
    val isHeadshot: Boolean,
    val timestampMs: Long
)

data class WheelSlotSnapshot(
    val slotIndex: Int,
    val labelEn: String,
    val labelAr: String,
    val weaponId: String,
    val weaponName: String,
    val category: WeaponCategory?,
    val ammoCount: Int,
    val reserveCount: Int,
    val attachmentSummary: String,
    val equipped: Boolean
)

data class HudGameSnapshot(
    val hp: Float = 200f,
    val maxHp: Float = 200f,
    val armor: Float = 50f,
    val maxArmor: Float = 100f,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val backpackLevel: Int = 0,
    val helmetLevel: Int = 0,
    val vestLevel: Int = 0,
    val kills: Int = 0,
    val cash: Int = 350,
    val selfRevives: Int = 0,
    val uavActive: Boolean = false,
    val armorBrokenBanner: Boolean = false,
    val leanDir: Int = 0,
    val isInspecting: Boolean = false,
    val nearBuyStation: Boolean = false,
    val buyStationOpen: Boolean = false,
    val tacSprintActive: Boolean = false,
    val isSliding: Boolean = false,
    val suppressedWeapon: Boolean = false,
    val totalDamageDealt: Int = 0,
    val placementRank: Int = 12,
    val aliveCount: Int = 12,
    val totalCount: Int = 12,
    val dropPhase: DropPhase = DropPhase.LANDED,
    val altitudeMeters: Int = 0,
    val activeWeaponId: String = "ak47",
    val activeWeaponName: String = "AK-47",
    val activeWeaponCategory: WeaponCategory = WeaponCategory.AR,
    val weaponSlot1Name: String = "AK-47",
    val weaponSlot2Name: String = "MP40",
    val activeSlot: Int = 0,
    val selectedWheelSlot: Int = 0,
    val wheelSlots: List<WheelSlotSnapshot> = emptyList(),
    val ammoInMag: Int = 30,
    val magSize: Int = 30,
    val reserveAmmo: Int = 120,
    val maxReserveCapacity: Int = 180,
    val isReloading: Boolean = false,
    val scopeLevel: Int = 0,
    val medkits: Int = 3,
    val glooWalls: Int = 4,
    val activeThrowable: ThrowableType = ThrowableType.FRAG,
    val fragCount: Int = 2,
    val smokeCount: Int = 2,
    val flashCount: Int = 2,
    val isAimingThrow: Boolean = false,
    val flashScreenAlpha: Float = 0f,
    val isKnocked: Boolean = false,
    val knockHp: Float = 100f,
    val reviveProgress: Float = 0f,
    val skillCooldownRemaining: Float = 0f,
    val skillCooldownTotal: Float = 18f,
    val skillActiveRemaining: Float = 0f,
    val inVehicleName: String? = null,
    val vehicleSpeedKmh: Int = 0,
    val nearbyInteractPrompt: String? = null,
    val airdropIncomingBanner: Boolean = false,
    val airdropLocations: List<Pair<Float, Float>> = emptyList(),
    val buyStationLocations: List<Pair<Float, Float>> = emptyList(),
    val gunfirePings: List<Pair<Float, Float>> = emptyList(),
    val safeZoneRadius: Float = 88f,
    val safeZoneCenterX: Float = 0f,
    val safeZoneCenterZ: Float = 0f,
    val outsideZone: Boolean = false,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYawDeg: Float = 0f,
    val camYawDeg: Float = 180f,
    val allyPos: Pair<Float, Float>? = null,
    val botPositions: List<Pair<Float, Float>> = emptyList(),
    val hitmarkerTimer: Float = 0f,
    val lastDamageText: String? = null,
    val lastDamageHeadshot: Boolean = false,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val matchEnded: Boolean = false,
    val isVictory: Boolean = false
)

class GameSimulation(
    val mapWorld: MapWorld,
    val playerHero: HeroDefinition,
    val playerParachute: ParachuteSkin,
    val playerPet: PetDefinition,
    val gameMode: GameMode,
    private val soundEngine: SoundEngine,
    val gunsmithLoadouts: Map<String, WeaponGunsmithLoadout> = emptyMap(),
    val equippedSkins: Map<String, String> = emptyMap()
) {
    val playerAnimator = CharacterAnimator()
    var dropPhase: DropPhase = if (gameMode == GameMode.BATTLE_ROYALE) DropPhase.IN_DROPSHIP else DropPhase.LANDED
    var dropshipX = -85f
    var dropshipY = 48f
    var dropshipZ = -35f
    var dropshipYawDeg = -112f

    var playerX = if (dropPhase == DropPhase.IN_DROPSHIP) dropshipX else 0f
    var playerY = if (dropPhase == DropPhase.IN_DROPSHIP) dropshipY else 0.35f
    var playerZ = if (dropPhase == DropPhase.IN_DROPSHIP) dropshipZ else 8f
    var playerVelY = 0f
    var playerYawDeg = 180f
    var camYawDeg = 180f
    var camPitchDeg = 14f

    var hp = 200f
    val maxHp = 200f
    var armor = if (playerPet.id == "frost_wolf") 70f else 50f
    var maxArmor = if (playerPet.id == "frost_wolf") 120f else 100f
    var energy = 100f
    val maxEnergy = 100f
    var backpackLevel = 0
    var helmetLevel = 0
    var vestLevel = 0
    var kills = 0
    var cash = 350
    var selfRevives = 0
    var uavScanTimer = 0f
    var armorBrokenBannerTimer = 0f
    var buyStationOpen = false
    var totalDamageDealt = 0
    var playerAnimState = AnimState.IDLE
    var playerLowerAnimState = AnimState.IDLE

    // Knockdown / Revive (Squad mode or Self-Revive Kit)
    var isKnocked = false
    var knockHp = 100f
    var reviveProgress = 0f
    private var alreadyKnockedOnce = false

    // Pet companion world coordinates
    var petX = playerX + 1.2f
    var petY = playerY + 0.9f
    var petZ = playerZ + 1.2f
    var petYawDeg = 180f

    // FPS Omni-movement & posture states
    var isCrouching = false
    var isProne = false
    var isSliding = false
    var isTacSprinting = false
    var slideTimer = 0f
    var isClimbing = false
    var climbTimer = 0f
    var emoteTimer = 0f
    var leanDir = 0 // -1 left, 0 neutral, 1 right
    var leanAmount = 0f
    var inspectTimer = 0f
    var recoilKick = 0f
    var muzzleFlashTimer = 0f
    var adsAlpha = 0f
    var fovSurge = 0f
    var playerMoveSpeed = 0f
    var grounded = true
    var footstepAccum = 0f

    // Input state
    var joyX = 0f
    var joyY = 0f
    var isFiring = false
    var scopeLevel = 0
    var nitroActive = false

    // Weapons, 7-Slot Weapon Wheel & Throwables
    val slotWeapons = arrayOf(GameCatalogs.weapons[0], GameCatalogs.weapons[2])
    var activeSlot = 0
    val magAmmo = intArrayOf(30, 28)
    val reserveAmmo = intArrayOf(120, 120)
    var selectedWheelSlot = 0 // 0=AR, 1=SMG, 2=Shotgun, 3=Sniper, 4=Launcher, 5=Melee, 6=Throwables
    private var extraWheelWeapon: WeaponDefinition? = null
    private var extraMagAmmo = 0
    private var extraReserveAmmo = 0
    private val wheelAmmoMemory = mutableMapOf(
        "ak47" to (30 to 120),
        "m4a1" to (30 to 120),
        "mp40" to (28 to 120),
        "m1887" to (2 to 24),
        "awm" to (5 to 25),
        "rpg7" to (1 to 6),
        "katana" to (1 to 999)
    )
    var fireTimer = 0f
    var reloadTimer = 0f
    var medkits = 3
    var glooWalls = 4

    var activeThrowable = ThrowableType.FRAG
    var fragCount = 2
    var smokeCount = 2
    var flashCount = 2
    var isAimingThrow = false
    var flashScreenAlpha = 0f
    val projectiles = mutableListOf<ThrownProjectile>()
    val explosions = mutableListOf<ExplosionShockwave>()
    val smokeClouds = mutableListOf<SmokeCloud>()

    // Airdrops & Gunfire radar
    val airdrops = mutableListOf<AirdropCrate>()
    private var airdropTimer = 18f
    private var airdropBannerTimer = 0f
    val gunfirePings = mutableListOf<GunfirePing>()

    // Hero Skill
    var skillCooldown = 0f
    var skillActiveTimer = 0f
    val activeVfx = mutableListOf<ActiveSkillVfx>()
    val glooWallList = mutableListOf<GlooWallEntity>()
    val tracers = mutableListOf<BulletTracer>()
    val shellCasings = mutableListOf<ShellCasing>()
    val vehicles = mapWorld.vehicleSpawns.map { (def, pos) ->
        VehicleEntity(def, pos.x, 0.4f, pos.z, yawDeg = 35f)
    }.toMutableList()
    var drivenVehicle: VehicleEntity? = null

    val bots = mutableListOf<BotEntity>()
    var allyBot: BotEntity? = null
    val killFeed = mutableListOf<KillFeedEntry>()
    var hitmarkerTimer = 0f
    var lastDamageText: String? = null
    var lastDamageHeadshot = false
    var damageTextTimer = 0f

    var safeZoneRadius = 88f
    val safeZoneCenterX = 0f
    val safeZoneCenterZ = 0f
    var zoneTickTimer = 0f
    var matchEnded = false
    var isVictory = false
    var simTime = 0f

    init {
        val botCount = when (gameMode) {
            GameMode.BATTLE_ROYALE -> 11
            GameMode.CLASH_SQUAD -> 6
            GameMode.PRACTICE -> 5
        }
        val rng = Random(101)
        for (i in 0 until botCount) {
            val angle = (2.0 * PI * i / botCount).toFloat()
            val dist = 28f + rng.nextFloat() * 34f
            val h = GameCatalogs.heroes[(i + 1) % GameCatalogs.heroes.size]
            bots.add(
                BotEntity(
                    id = "bot_$i",
                    hero = h,
                    x = cos(angle) * dist,
                    y = 0.3f,
                    z = sin(angle) * dist,
                    yawDeg = rng.nextFloat() * 360f,
                    hp = if (gameMode == GameMode.PRACTICE) 100f else 150f,
                    maxHp = if (gameMode == GameMode.PRACTICE) 100f else 150f
                )
            )
        }
        if (gameMode == GameMode.CLASH_SQUAD) {
            allyBot = BotEntity(
                id = "ally_1",
                hero = GameCatalogs.heroes[4], // MEDIX ally
                x = -3.5f,
                y = 0.35f,
                z = 9.5f,
                yawDeg = 180f,
                hp = 220f,
                maxHp = 220f,
                isAlly = true
            )
        }
    }

    fun maxAmmoCapacity(): Int = when (backpackLevel) {
        1 -> 180
        2 -> 260
        3 -> 360
        else -> 120
    }

    fun step(dtRaw: Float, settings: GameSettings): HudGameSnapshot {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt

        if (hitmarkerTimer > 0f) hitmarkerTimer = max(0f, hitmarkerTimer - dt)
        if (armorBrokenBannerTimer > 0f) armorBrokenBannerTimer = max(0f, armorBrokenBannerTimer - dt)
        if (uavScanTimer > 0f) uavScanTimer = max(0f, uavScanTimer - dt)
        if (inspectTimer > 0f) inspectTimer = max(0f, inspectTimer - dt)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        if (recoilKick > 0f) recoilKick = max(0f, recoilKick - dt * 6.5f)
        if (flashScreenAlpha > 0f) flashScreenAlpha = max(0f, flashScreenAlpha - dt * 1.4f)
        if (airdropBannerTimer > 0f) airdropBannerTimer = max(0f, airdropBannerTimer - dt)
        if (damageTextTimer > 0f) {
            damageTextTimer = max(0f, damageTextTimer - dt)
            if (damageTextTimer == 0f) lastDamageText = null
        }

        // Smooth Lean, ADS & Tactical FOV Surge interpolation
        val targetLean = leanDir.toFloat()
        leanAmount += (targetLean - leanAmount) * (dt * 14f).coerceAtMost(1f)
        val adsTarget = if (scopeLevel > 0 && drivenVehicle == null && !isKnocked) 1f else 0f
        val adsSpeed = 10f * (1f + activeLoadout().grip.adsSpeedBonus)
        adsAlpha += (adsTarget - adsAlpha) * (dt * adsSpeed).coerceAtMost(1f)
        val targetFovSurge = when {
            isSliding -> 8.5f
            isTacSprinting -> 5.0f
            else -> 0f
        }
        fovSurge += (targetFovSurge - fovSurge) * (dt * 8f).coerceAtMost(1f)

        // Update doors smoothly (+ optional auto-open when approaching on foot)
        for (d in mapWorld.doors) {
            if (settings.controls.autoOpenDoors && dropPhase == DropPhase.LANDED && drivenVehicle == null && !d.isOpen) {
                val doorCx = d.hingeX + cos(Math.toRadians(d.baseRotY.toDouble())).toFloat() * d.width * 0.5f
                val doorCz = d.hingeZ - sin(Math.toRadians(d.baseRotY.toDouble())).toFloat() * d.width * 0.5f
                if (hypot(playerX - doorCx, playerZ - doorCz) < 2.25f && abs(playerY - d.y) < 2.0f) {
                    d.isOpen = true
                    soundEngine.playDoorSwing()
                }
            }
            val target = if (d.isOpen) 1f else 0f
            d.openAngleProgress += (target - d.openAngleProgress) * (dt * 9f).coerceAtMost(1f)
        }

        // Update tracers, brass shell casings, VFX, gunfire pings, smoke, explosions
        val trIter = tracers.iterator()
        while (trIter.hasNext()) {
            val t = trIter.next()
            t.x += t.dx * dt; t.y += t.dy * dt; t.z += t.dz * dt
            t.life -= dt
            if (t.life <= 0f) trIter.remove()
        }
        val shIter = shellCasings.iterator()
        while (shIter.hasNext()) {
            val sh = shIter.next()
            sh.vy -= 14f * dt
            sh.x += sh.vx * dt
            sh.y += sh.vy * dt
            sh.z += sh.vz * dt
            sh.rotDeg += 720f * dt
            sh.life -= dt
            if (sh.life <= 0f || sh.y < playerY - 0.5f) shIter.remove()
        }
        val vfxIter = activeVfx.iterator()
        while (vfxIter.hasNext()) {
            val v = vfxIter.next()
            v.remainingSec -= dt
            if (v.heroId == "medix" || v.heroId == "aurex" || v.heroId == "titan") {
                v.x = playerX; v.y = playerY; v.z = playerZ; v.yaw = playerYawDeg
            }
            if (v.remainingSec <= 0f) vfxIter.remove()
        }
        gunfirePings.removeAll { it.remainingSec -= dt; it.remainingSec <= 0f }
        explosions.removeAll { it.remainingSec -= dt; it.remainingSec <= 0f }
        smokeClouds.removeAll { it.remainingSec -= dt; it.remainingSec <= 0f }
        updateProjectiles(dt)

        // Update Gold Airdrops
        if (gameMode == GameMode.BATTLE_ROYALE && !matchEnded) {
            airdropTimer -= dt
            if (airdropTimer <= 0f && airdrops.size < 3) {
                airdropTimer = 28f
                airdropBannerTimer = 4.5f
                val ax = (Random.nextFloat() - 0.5f) * 60f
                val az = (Random.nextFloat() - 0.5f) * 60f
                airdrops.add(AirdropCrate("drop_${airdrops.size}", ax, 46f, az))
            }
        }
        for (drop in airdrops) {
            if (!drop.landed) {
                drop.y -= 5.8f * dt
                if (drop.y <= 0.55f) {
                    drop.y = 0.55f
                    drop.landed = true
                }
            }
        }

        if (matchEnded) {
            playerAnimator.update(if (isVictory) AnimState.EMOTE else AnimState.DEATH, 0f, dt, simTime)
            updatePetCompanion(dt)
            return buildSnapshot()
        }

        // Dropship & Parachute Phase
        if (dropPhase != DropPhase.LANDED) {
            updateDropSequence(dt)
            updatePetCompanion(dt)
            updateBots(dt)
            return buildSnapshot()
        }

        // Passive Hero abilities
        if (playerHero.id == "aurex" && armor < maxArmor) {
            armor = min(maxArmor, armor + dt * 3.5f)
        }
        if (skillCooldown > 0f) {
            val cdRate = if (playerHero.id == "nova") 1.15f else 1.0f
            skillCooldown = max(0f, skillCooldown - dt * cdRate)
        }
        if (skillActiveTimer > 0f) {
            skillActiveTimer = max(0f, skillActiveTimer - dt)
            if (playerHero.id == "medix") hp = min(maxHp, hp + dt * 18f)
            if (playerHero.id == "aurex") armor = min(maxArmor, armor + dt * 15f)
        }
        // Tactical Energy bar drain/recovery
        energy = if (isSliding || isTacSprinting) {
            max(0f, energy - dt * 7.5f)
        } else {
            min(maxEnergy, energy + dt * 9.0f)
        }

        // Safe zone shrinking (except Practice)
        if (gameMode != GameMode.PRACTICE) {
            safeZoneRadius = max(14f, safeZoneRadius - dt * 0.45f)
            val distFromZone = sqrt((playerX - safeZoneCenterX).pow(2) + (playerZ - safeZoneCenterZ).pow(2))
            if (distFromZone > safeZoneRadius) {
                zoneTickTimer += dt
                if (zoneTickTimer >= 1.0f) {
                    zoneTickTimer = 0f
                    applyDamageToPlayer(6f)
                }
            }
        }

        // Knocked state bleeding & ally / Self-Revive kit
        if (isKnocked) {
            knockHp -= dt * 4.5f
            if (knockHp <= 0f) {
                isKnocked = false
                matchEnded = true
                isVictory = false
                playerAnimState = AnimState.DEATH
                return buildSnapshot()
            }
            if (selfRevives > 0) {
                reviveProgress = (reviveProgress + dt / 2.2f).coerceAtMost(1f)
                if (reviveProgress >= 1f) {
                    selfRevives--
                    isKnocked = false
                    reviveProgress = 0f
                    hp = 120f
                    soundEngine.playRevive()
                }
            }
            updateKnockedMovement(dt)
            updateAllyAndRevive(dt)
            updateBots(dt)
            updatePetCompanion(dt)
            return buildSnapshot()
        }

        // Update Player or Driven Vehicle
        val veh = drivenVehicle
        if (veh != null) {
            updateVehicleDriving(veh, dt, settings)
            playerAnimState = AnimState.DRIVE
            playerLowerAnimState = AnimState.DRIVE
            playerAnimator.update(playerAnimState, 0f, dt, simTime)
        } else {
            updatePlayerOnFoot(dt, settings)
        }

        updatePetCompanion(dt)

        // Update Reload & Weapon Fire
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) finishReload()
        }
        if (fireTimer > 0f) fireTimer = max(0f, fireTimer - dt)
        if (isFiring && drivenVehicle == null && reloadTimer <= 0f && !isAimingThrow) {
            tryFireWeapon(settings)
        }

        // Auto-Pickup nearby loot & Airdrops
        autoPickupLoot(settings.autoPickup)
        checkAirdropPickup()

        // Update Ally & Enemy Bots
        updateAllyAndRevive(dt)
        updateBots(dt)

        // Check match end
        val aliveBots = bots.count { it.alive && !it.isDecoy }
        if (gameMode != GameMode.PRACTICE && aliveBots == 0 && !matchEnded) {
            matchEnded = true
            isVictory = true
            soundEngine.playRewardClaim()
        }

        return buildSnapshot()
    }

    private fun updateDropSequence(dt: Float) {
        // Move Dropship smoothly across island
        dropshipX += 11.5f * dt
        dropshipZ += 4.5f * dt
        if (dropPhase == DropPhase.IN_DROPSHIP) {
            playerX = dropshipX
            playerY = dropshipY
            playerZ = dropshipZ
            playerYawDeg = dropshipYawDeg
            if (dropshipX > 78f) {
                jumpFromDropship()
            }
            return
        }

        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val fwdX = -sin(rad)
        val fwdZ = -cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)
        val steerSpeed = if (dropPhase == DropPhase.FREEFALL) 14f else 11f
        val moveX = fwdX * (joyY + 0.35f) + rightX * joyX
        val moveZ = fwdZ * (joyY + 0.35f) + rightZ * joyX
        playerX = (playerX + moveX * steerSpeed * dt).coerceIn(-mapWorld.islandRadius, mapWorld.islandRadius)
        playerZ = (playerZ + moveZ * steerSpeed * dt).coerceIn(-mapWorld.islandRadius, mapWorld.islandRadius)
        playerYawDeg = camYawDeg

        if (dropPhase == DropPhase.FREEFALL) {
            playerY -= 12.5f * dt
            playerAnimState = AnimState.SKYDIVE
            playerAnimator.update(playerAnimState, 12f, dt, simTime)
            if (playerY <= 18f) {
                deployParachute()
            }
        } else if (dropPhase == DropPhase.PARACHUTING) {
            playerY -= 5.8f * dt
            playerAnimState = AnimState.PARACHUTE
            playerAnimator.update(playerAnimState, 6f, dt, simTime)
            val ground = sampleFloorHeight(playerX, playerY, playerZ)
            if (playerY <= ground + 0.1f) {
                playerY = ground
                dropPhase = DropPhase.LANDED
                grounded = true
                soundEngine.playFootstep()
            }
        }
    }

    fun jumpFromDropship() {
        if (dropPhase != DropPhase.IN_DROPSHIP) return
        dropPhase = DropPhase.FREEFALL
        playerVelY = 0f
        soundEngine.playJump()
    }

    fun deployParachute() {
        if (dropPhase == DropPhase.FREEFALL) {
            dropPhase = DropPhase.PARACHUTING
            soundEngine.playParachuteOpen()
        }
    }

    private fun updatePetCompanion(dt: Float) {
        val rad = Math.toRadians(playerYawDeg.toDouble()).toFloat()
        val targetX = playerX + cos(rad) * 1.15f + sin(rad) * 0.9f
        val targetZ = playerZ - sin(rad) * 1.15f + cos(rad) * 0.9f
        val bob = if (playerPet.isFlying) 1.35f + sin(simTime * 3.8f) * 0.16f else 0.35f
        val targetY = playerY + bob

        val followRate = (dt * 6.5f).coerceIn(0f, 1f)
        petX += (targetX - petX) * followRate
        petY += (targetY - petY) * followRate
        petZ += (targetZ - petZ) * followRate
        petYawDeg = lerpAngle(petYawDeg, playerYawDeg, dt * 8f)
    }

    private fun updateKnockedMovement(dt: Float) {
        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val moveX = (-sin(rad) * joyY + cos(rad) * joyX)
        val moveZ = (-cos(rad) * joyY - sin(rad) * joyX)
        val len = sqrt(moveX * moveX + moveZ * moveZ)
        if (len > 0.08f) {
            val sx = (moveX / len) * 1.8f * dt
            val sz = (moveZ / len) * 1.8f * dt
            if (!collidesWorld(playerX + sx, playerY, playerZ)) playerX += sx
            if (!collidesWorld(playerX, playerY, playerZ + sz)) playerZ += sz
        }
        playerAnimState = AnimState.KNOCKED
        playerAnimator.update(AnimState.KNOCKED, if (len > 0.1f) 1.8f else 0f, dt, simTime)
    }

    private fun updateAllyAndRevive(dt: Float) {
        val ally = allyBot ?: return
        if (!ally.alive) return

        val distToPlayer = hypot(playerX - ally.x, playerZ - ally.z)
        if (isKnocked) {
            // Run to player and revive!
            val dx = playerX - ally.x
            val dz = playerZ - ally.z
            ally.yawDeg = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()
            if (distToPlayer > 2.0f) {
                val spd = 6.8f
                ally.x += (dx / distToPlayer) * spd * dt
                ally.z += (dz / distToPlayer) * spd * dt
                ally.animState = AnimState.SPRINT
            } else {
                ally.animState = AnimState.CROUCH
                reviveProgress = (reviveProgress + dt / 2.8f).coerceAtMost(1f)
                if (reviveProgress >= 1f) {
                    isKnocked = false
                    reviveProgress = 0f
                    hp = 110f
                    soundEngine.playRevive()
                }
            }
            ally.animator.update(ally.animState, 5f, dt, simTime)
            return
        }

        // Normal ally AI: follow player and shoot nearby bots
        val nearestEnemy = bots.filter { it.alive && !it.isDecoy }.minByOrNull { hypot(it.x - ally.x, it.z - ally.z) }
        ally.fireCooldown -= dt
        if (nearestEnemy != null && hypot(nearestEnemy.x - ally.x, nearestEnemy.z - ally.z) < 38f) {
            val dx = nearestEnemy.x - ally.x
            val dz = nearestEnemy.z - ally.z
            ally.yawDeg = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()
            ally.animState = AnimState.AIM
            if (ally.fireCooldown <= 0f) {
                ally.fireCooldown = 0.75f
                ally.animState = AnimState.FIRE
                val d = hypot(dx, dz).coerceAtLeast(1f)
                tracers.add(BulletTracer(ally.x, ally.y + 1.3f, ally.z, (dx / d) * 80f, 0f, (dz / d) * 80f, 0.2f, 0xFF00E676))
                if (Random.nextFloat() < 0.45f) {
                    damageBot(nearestEnemy, 24f, false, "ALLY M4A1", fromPlayer = false)
                }
            }
        } else if (distToPlayer > 5.0f) {
            val dx = playerX - ally.x
            val dz = playerZ - ally.z
            ally.yawDeg = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()
            ally.x += (dx / distToPlayer) * 5.6f * dt
            ally.z += (dz / distToPlayer) * 5.6f * dt
            ally.animState = AnimState.WALK
        } else {
            ally.animState = AnimState.IDLE
        }
        ally.animator.update(ally.animState, 4f, dt, simTime)
    }

    fun cycleThrowable() {
        activeThrowable = when (activeThrowable) {
            ThrowableType.FRAG -> ThrowableType.SMOKE
            ThrowableType.SMOKE -> ThrowableType.FLASH
            ThrowableType.FLASH -> ThrowableType.FRAG
        }
        soundEngine.playUiClick()
    }

    fun computeThrowArc(): List<Vec3> {
        val pts = mutableListOf<Vec3>()
        val yawRad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians((camPitchDeg - 12f).toDouble()).toFloat()
        val speed = 22f
        var vx = -sin(yawRad) * cos(pitchRad) * speed
        var vy = -sin(pitchRad) * speed + 5.5f
        var vz = -cos(yawRad) * cos(pitchRad) * speed
        var px = playerX
        var py = playerY + 1.45f
        var pz = playerZ
        val stepDt = 0.08f
        for (i in 0 until 16) {
            pts.add(Vec3(px, py, pz))
            vy -= 18f * stepDt
            px += vx * stepDt
            py += vy * stepDt
            pz += vz * stepDt
            if (py <= 0.2f) break
        }
        return pts
    }

    fun throwActiveGrenade() {
        if (dropPhase != DropPhase.LANDED || isKnocked) return
        val hasCount = when (activeThrowable) {
            ThrowableType.FRAG -> fragCount > 0
            ThrowableType.SMOKE -> smokeCount > 0
            ThrowableType.FLASH -> flashCount > 0
        }
        if (!hasCount) {
            isAimingThrow = false
            return
        }
        when (activeThrowable) {
            ThrowableType.FRAG -> fragCount--
            ThrowableType.SMOKE -> smokeCount--
            ThrowableType.FLASH -> flashCount--
        }
        isAimingThrow = false

        val yawRad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians((camPitchDeg - 12f).toDouble()).toFloat()
        val speed = 22f
        projectiles.add(
            ThrownProjectile(
                type = activeThrowable,
                x = playerX,
                y = playerY + 1.45f,
                z = playerZ,
                vx = -sin(yawRad) * cos(pitchRad) * speed,
                vy = -sin(pitchRad) * speed + 5.5f,
                vz = -cos(yawRad) * cos(pitchRad) * speed,
                fuseSec = 1.4f
            )
        )
        soundEngine.playJump()
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.vy -= 18f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (p.y <= 0.25f) {
                p.y = 0.25f
                p.vy = abs(p.vy) * 0.35f
                p.vx *= 0.65f
                p.vz *= 0.65f
            }
            p.fuseSec -= dt
            if (p.fuseSec <= 0f) {
                detonateProjectile(p)
                iter.remove()
            }
        }
    }

    private fun detonateProjectile(p: ThrownProjectile) {
        when (p.type) {
            ThrowableType.FRAG -> {
                soundEngine.playExplosion()
                explosions.add(ExplosionShockwave(p.x, p.y, p.z, 0.75f, 0.75f, 0xFFFF5500))
                for (b in bots) {
                    if (b.alive && !b.isDecoy) {
                        val d = hypot(b.x - p.x, b.z - p.z)
                        if (d < 10.5f) {
                            val dmg = 135f * (1f - d / 11.5f)
                            damageBot(b, dmg, false, "FRAG GRENADE")
                        }
                    }
                }
            }
            ThrowableType.SMOKE -> {
                soundEngine.playSmoke()
                smokeClouds.add(SmokeCloud(p.x, p.y + 1.4f, p.z, 10f))
            }
            ThrowableType.FLASH -> {
                soundEngine.playFlash()
                explosions.add(ExplosionShockwave(p.x, p.y, p.z, 0.45f, 0.45f, 0xFFFFFFFF))
                if (hypot(playerX - p.x, playerZ - p.z) < 8f) {
                    flashScreenAlpha = 0.65f
                }
                for (b in bots) {
                    if (b.alive && !b.isDecoy && hypot(b.x - p.x, b.z - p.z) < 12f) {
                        b.stunTimer = 3.5f
                    }
                }
            }
        }
    }

    private fun updatePlayerOnFoot(dt: Float, settings: GameSettings) {
        if (slideTimer > 0f) {
            slideTimer -= dt
            if (slideTimer <= 0f) isSliding = false
        }
        if (climbTimer > 0f) {
            climbTimer -= dt
            if (climbTimer <= 0f) isClimbing = false
        }
        if (emoteTimer > 0f) emoteTimer = max(0f, emoteTimer - dt)

        val mag = sqrt(joyX * joyX + joyY * joyY).coerceAtMost(1f)
        val wantsTacSprint = (mag > 0.86f || (settings.controls.continuousSprint && mag > 0.35f)) && !isCrouching && !isProne && scopeLevel == 0
        val wantsSprint = mag > 0.62f && !isCrouching && !isProne
        isTacSprinting = wantsTacSprint && !isSliding
        val speedBoost = if (playerHero.id == "vex" && skillActiveTimer > 0f) 1.45f else 1.0f
        // Firing / reloading NEVER freezes player movement — omni-movement remains full fluid speed!
        val baseSpeed = when {
            isProne -> 2.3f
            isCrouching -> 3.9f
            isSliding -> 11.8f
            isTacSprinting -> 9.4f
            wantsSprint -> 7.8f
            mag > 0.05f -> 5.0f
            else -> 0f
        } * speedBoost * (if (scopeLevel > 0) 0.78f else 1.0f)

        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val fwdX = -sin(rad)
        val fwdZ = -cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        val moveX = fwdX * joyY + rightX * joyX
        val moveZ = fwdZ * joyY + rightZ * joyX
        val moveLen = sqrt(moveX * moveX + moveZ * moveZ)

        if (moveLen > 0.05f) {
            emoteTimer = 0f
            val nx = moveX / moveLen
            val nz = moveZ / moveLen
            val stepX = nx * baseSpeed * dt
            val stepZ = nz * baseSpeed * dt

            val prevX = playerX
            val prevZ = playerZ
            resolveHorizontalMovement(stepX, stepZ)
            val movedDist = hypot(playerX - prevX, playerZ - prevZ)
            playerMoveSpeed = movedDist / dt

            if (scopeLevel == 0 && !isFiring) {
                val targetYaw = Math.toDegrees(atan2(-nx.toDouble(), -nz.toDouble())).toFloat()
                playerYawDeg = lerpAngle(playerYawDeg, targetYaw, dt * 14f)
            } else {
                playerYawDeg = camYawDeg
            }

            if (grounded && playerHero.id != "shadow") {
                footstepAccum += baseSpeed * dt
                if (footstepAccum >= 2.6f) {
                    footstepAccum = 0f
                    soundEngine.playFootstep()
                }
            }
        } else {
            playerMoveSpeed = 0f
            if (scopeLevel > 0 || isFiring) {
                playerYawDeg = camYawDeg
            }
        }

        val distFromOrigin = sqrt(playerX * playerX + playerZ * playerZ)
        val maxBound = mapWorld.islandRadius + 16f
        if (distFromOrigin > maxBound) {
            val scale = maxBound / distFromOrigin
            playerX *= scale; playerZ *= scale
        }

        for (pad in mapWorld.jumpPads) {
            if (hypot(playerX - pad.x, playerZ - pad.z) < pad.radius && abs(playerY - pad.y) < 1.8f) {
                playerVelY = pad.boostY
                grounded = false
                soundEngine.playJump()
            }
        }

        playerVelY -= 24f * dt
        playerY += playerVelY * dt

        val floorY = sampleFloorHeight(playerX, playerY, playerZ)
        val inWater = distFromOrigin > mapWorld.islandRadius - 1.5f
        val minY = if (inWater) mapWorld.waterLevel - 0.6f else floorY
        if (playerY <= minY) {
            playerY = minY
            playerVelY = 0f
            grounded = true
        } else {
            grounded = false
        }

        // Decoupled lower-body locomotion vs upper-body combat action (zero movement freeze while firing!)
        playerLowerAnimState = when {
            emoteTimer > 0f -> AnimState.EMOTE
            isClimbing -> AnimState.CLIMB
            inWater -> AnimState.SWIM
            !grounded -> AnimState.JUMP
            isSliding -> AnimState.SLIDE
            isProne -> AnimState.PRONE
            isCrouching -> AnimState.CROUCH
            isTacSprinting && moveLen > 0.1f -> AnimState.TAC_SPRINT
            baseSpeed > 6.5f && moveLen > 0.1f -> AnimState.SPRINT
            baseSpeed > 0.5f && moveLen > 0.1f -> AnimState.WALK
            else -> AnimState.IDLE
        }

        val upperAction = when {
            reloadTimer > 0f -> AnimState.RELOAD
            isFiring -> AnimState.FIRE
            scopeLevel > 0 -> AnimState.AIM
            inspectTimer > 0f -> AnimState.INSPECT
            else -> playerLowerAnimState
        }

        playerAnimState = if (upperAction != playerLowerAnimState && moveLen <= 0.1f) upperAction else playerLowerAnimState
        playerAnimator.update(playerLowerAnimState, if (moveLen > 0.1f) baseSpeed else 0f, dt, simTime, upperAction)
    }

    private fun resolveHorizontalMovement(stepX: Float, stepZ: Float) {
        val tryFullX = playerX + stepX
        val tryFullZ = playerZ + stepZ
        // Step-up check allows walking smoothly up 0.52m staircases & house foundations
        val stepUpY = sampleFloorHeight(tryFullX, playerY + 0.58f, tryFullZ)
        val effectiveY = if (stepUpY > playerY && stepUpY <= playerY + 0.58f) stepUpY else playerY

        if (!collidesWorld(tryFullX, effectiveY, tryFullZ)) {
            playerX = tryFullX
            playerZ = tryFullZ
            if (effectiveY > playerY && grounded) playerY = effectiveY
            return
        }
        // Independent axis sliding along X or Z walls
        val stepUpX = sampleFloorHeight(tryFullX, playerY + 0.58f, playerZ)
        val effYx = if (stepUpX > playerY && stepUpX <= playerY + 0.58f) stepUpX else playerY
        if (!collidesWorld(tryFullX, effYx, playerZ)) {
            playerX = tryFullX
            if (effYx > playerY && grounded) playerY = effYx
        }
        val stepUpZ = sampleFloorHeight(playerX, playerY + 0.58f, tryFullZ)
        val effYz = if (stepUpZ > playerY && stepUpZ <= playerY + 0.58f) stepUpZ else playerY
        if (!collidesWorld(playerX, effYz, tryFullZ)) {
            playerZ = tryFullZ
            if (effYz > playerY && grounded) playerY = effYz
        }
    }

    private fun updateVehicleDriving(v: VehicleEntity, dt: Float, settings: GameSettings) {
        val maxSpeedMs = (v.def.topSpeedKmh / 3.6f) * (if (nitroActive) v.def.nitroBoostMultiplier else 1f)
        val throttle = joyY
        val steer = joyX * (settings.vehicles.carSensitivity / 100f)

        if (abs(throttle) > 0.05f) {
            v.speed = (v.speed + throttle * 26f * dt).coerceIn(-12f, maxSpeedMs)
        } else {
            v.speed *= (1f - dt * 2.2f).coerceAtLeast(0f)
        }

        if (abs(v.speed) > 0.6f) {
            val turnRate = 95f * v.def.handling * sign(v.speed)
            v.yawDeg -= steer * turnRate * dt
        }

        val rad = Math.toRadians(v.yawDeg.toDouble()).toFloat()
        val nx = -sin(rad) * v.speed * dt
        val nz = -cos(rad) * v.speed * dt

        val canPass = v.def.isMonsterTruck || !collidesWorld(v.x + nx, 0.5f, v.z + nz, radius = 1.6f)
        if (canPass) {
            v.x = (v.x + nx).coerceIn(-mapWorld.islandRadius, mapWorld.islandRadius)
            v.z = (v.z + nz).coerceIn(-mapWorld.islandRadius, mapWorld.islandRadius)
        } else {
            v.speed *= -0.25f
        }

        if (abs(v.speed) > 10f) {
            for (b in bots) {
                if (b.alive && !b.isDecoy && hypot(b.x - v.x, b.z - v.z) < 2.4f) {
                    damageBot(b, 85f, false, v.def.name)
                }
            }
        }

        playerX = v.x
        playerY = v.y + 0.6f
        playerZ = v.z
        playerYawDeg = v.yawDeg
        if (settings.vehicles.autoCameraFollow) {
            camYawDeg = lerpAngle(camYawDeg, v.yawDeg, dt * 4.5f)
        }
    }

    fun currentWeapon(): WeaponDefinition = extraWheelWeapon ?: slotWeapons[activeSlot]

    private fun categoryToWheelSlot(cat: WeaponCategory): Int = when (cat) {
        WeaponCategory.AR -> 0
        WeaponCategory.SMG -> 1
        WeaponCategory.SHOTGUN -> 2
        WeaponCategory.SNIPER -> 3
        WeaponCategory.LAUNCHER -> 4
        WeaponCategory.MELEE -> 5
    }

    fun syncPrimarySelection(weapon: WeaponDefinition) {
        slotWeapons[0] = weapon
        val loadout = gunsmithLoadouts[weapon.id] ?: WeaponGunsmithLoadout()
        magAmmo[0] = weapon.magSize + loadout.mag.extraAmmo
        reserveAmmo[0] = if (weapon.category == WeaponCategory.LAUNCHER) 6 else if (weapon.category == WeaponCategory.MELEE) 999 else 120
        wheelAmmoMemory[weapon.id] = magAmmo[0] to reserveAmmo[0]
        if (activeSlot == 0 && extraWheelWeapon == null) {
            selectedWheelSlot = categoryToWheelSlot(weapon.category)
        }
    }

    fun equipWheelSlot(wheelIndex: Int) {
        val target = wheelIndex.coerceIn(0, 6)
        // Save current weapon's ammo before switching
        val prevWeapon = currentWeapon()
        if (selectedWheelSlot != 6) {
            val curM = if (extraWheelWeapon != null) extraMagAmmo else magAmmo[activeSlot]
            val curR = if (extraWheelWeapon != null) extraReserveAmmo else reserveAmmo[activeSlot]
            wheelAmmoMemory[prevWeapon.id] = curM to curR
        }

        selectedWheelSlot = target
        reloadTimer = 0f
        scopeLevel = 0
        inspectTimer = 0f
        if (target == 6) {
            extraWheelWeapon = null
            isAimingThrow = true
            soundEngine.playWheelSelect()
            return
        }
        isAimingThrow = false
        val desiredCat = when (target) {
            0 -> WeaponCategory.AR
            1 -> WeaponCategory.SMG
            2 -> WeaponCategory.SHOTGUN
            3 -> WeaponCategory.SNIPER
            4 -> WeaponCategory.LAUNCHER
            else -> WeaponCategory.MELEE
        }
        when {
            slotWeapons[0].category == desiredCat -> {
                activeSlot = 0
                extraWheelWeapon = null
            }
            slotWeapons[1].category == desiredCat -> {
                activeSlot = 1
                extraWheelWeapon = null
            }
            else -> {
                val chosen = GameCatalogs.weapons.first { it.category == desiredCat }
                extraWheelWeapon = chosen
                val (m, r) = wheelAmmoMemory[chosen.id] ?: (effectiveMagFor(chosen) to if (chosen.category == WeaponCategory.LAUNCHER) 6 else if (chosen.category == WeaponCategory.MELEE) 999 else chosen.magSize * 4)
                extraMagAmmo = m
                extraReserveAmmo = r
            }
        }
        soundEngine.playWheelSelect()
    }

    private fun effectiveMagFor(w: WeaponDefinition): Int {
        val l = gunsmithLoadouts[w.id] ?: WeaponGunsmithLoadout()
        return w.magSize + l.mag.extraAmmo
    }

    fun activeLoadout(): WeaponGunsmithLoadout =
        gunsmithLoadouts[currentWeapon().id] ?: WeaponGunsmithLoadout()

    fun activeWeaponSkin(): WeaponSkin {
        val w = currentWeapon()
        val skinId = equippedSkins[w.id]
        return w.skins.firstOrNull { it.id == skinId } ?: w.skins.first()
    }

    fun effectiveMagSize(slot: Int = activeSlot): Int {
        val w = slotWeapons[slot]
        return effectiveMagFor(w)
    }

    fun currentMagAmmo(): Int = if (extraWheelWeapon != null) extraMagAmmo else magAmmo[activeSlot]
    fun currentReserveAmmo(): Int = if (extraWheelWeapon != null) extraReserveAmmo else reserveAmmo[activeSlot]
    fun currentEffectiveMagSize(): Int = effectiveMagFor(currentWeapon())

    private fun consumeOneRound() {
        if (extraWheelWeapon != null) extraMagAmmo = max(0, extraMagAmmo - 1)
        else magAmmo[activeSlot] = max(0, magAmmo[activeSlot] - 1)
    }

    private fun tryFireWeapon(settings: GameSettings) {
        if (fireTimer > 0f) return
        if (selectedWheelSlot == 6) {
            throwActiveGrenade()
            isFiring = false
            return
        }

        val w = currentWeapon()
        val loadout = activeLoadout()
        val furyMult = if (playerHero.id == "reaper" && skillActiveTimer > 0f) 1.3f else 1.0f

        // Close-range Melee Katana slash arc (infinite uses, zero ammo consumption)
        if (w.category == WeaponCategory.MELEE) {
            inspectTimer = 0f
            fireTimer = w.fireRateMs / 1000f
            recoilKick = 1.0f
            soundEngine.playWeaponFire(w.id, suppressed = false)
            val yawRad = Math.toRadians(camYawDeg.toDouble()).toFloat()
            val fwdX = -sin(yawRad)
            val fwdZ = -cos(yawRad)
            for (b in bots) {
                if (!b.alive) continue
                val toX = b.x - playerX
                val toZ = b.z - playerZ
                val d = hypot(toX, toZ).coerceAtLeast(0.01f)
                val dot = (toX * fwdX + toZ * fwdZ) / d
                if (d <= 4.1f && dot > 0.25f) {
                    damageBot(b, w.damage * furyMult, false, w.name)
                }
            }
            return
        }

        if (currentMagAmmo() <= 0) {
            if (settings.controls.autoReload) triggerReload()
            return
        }

        inspectTimer = 0f
        consumeOneRound()
        fireTimer = w.fireRateMs / 1000f
        muzzleFlashTimer = if (loadout.muzzle.suppressed) 0.03f else 0.075f
        recoilKick = min(1.0f, recoilKick + 0.35f * loadout.muzzle.recoilFactor * loadout.grip.recoilFactor)
        soundEngine.playWeaponFire(w.id, suppressed = loadout.muzzle.suppressed)
        if (w.category != WeaponCategory.LAUNCHER) {
            soundEngine.playShellDrop()
        }

        if (settings.controls.cameraShake) {
            val rec = w.recoil * loadout.muzzle.recoilFactor * loadout.grip.recoilFactor
            camPitchDeg = (camPitchDeg - rec * 14f).coerceIn(-35f, 45f)
        }

        val yawRad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(camPitchDeg.toDouble()).toFloat()
        var dx = -sin(yawRad) * cos(pitchRad)
        var dy = -sin(pitchRad)
        var dz = -cos(yawRad) * cos(pitchRad)
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        val ox = playerX + rightX * (leanAmount * 0.38f)
        val oy = playerY + (if (isProne) 0.5f else if (isCrouching || isSliding) 1.05f else 1.52f)
        val oz = playerZ + rightZ * (leanAmount * 0.38f)

        // Eject spinning brass shell casing from right side of receiver (firearms only)
        if (w.category != WeaponCategory.LAUNCHER && shellCasings.size < 24) {
            shellCasings.add(
                ShellCasing(
                    x = ox + rightX * 0.24f + dx * 0.38f,
                    y = oy - 0.14f,
                    z = oz + rightZ * 0.24f + dz * 0.38f,
                    vx = rightX * (2.6f + Random.nextFloat() * 0.9f),
                    vy = 2.4f + Random.nextFloat() * 0.8f,
                    vz = rightZ * (2.6f + Random.nextFloat() * 0.9f),
                    rotDeg = Random.nextFloat() * 360f,
                    life = 0.65f
                )
            )
        }

        val effRange = w.range + loadout.muzzle.rangeBonus
        if (settings.controls.aimAssist || settings.controls.autoAim) {
            val strength = if (settings.controls.autoAim) 0.14f else 0.08f
            val bestBot = bots.filter { it.alive && !it.isDecoy }.minByOrNull { b ->
                val toX = b.x - ox; val toY = (b.y + 1.2f) - oy; val toZ = b.z - oz
                val d = sqrt(toX * toX + toY * toY + toZ * toZ).coerceAtLeast(0.1f)
                val dot = (toX * dx + toY * dy + toZ * dz) / d
                if (dot > 0.90f && d < effRange) d else 9999f
            }
            if (bestBot != null) {
                val toX = bestBot.x - ox
                val toY = (bestBot.y + 1.25f) - oy
                val toZ = bestBot.z - oz
                val d = sqrt(toX * toX + toY * toY + toZ * toZ).coerceAtLeast(0.1f)
                if ((toX * dx + toY * dy + toZ * dz) / d > 0.90f) {
                    dx += ((toX / d) - dx) * strength * 4f
                    dy += ((toY / d) - dy) * strength * 4f
                    dz += ((toZ / d) - dz) * strength * 4f
                    val l = sqrt(dx * dx + dy * dy + dz * dz)
                    dx /= l; dy /= l; dz /= l
                }
            }
        }

        val tracerCol = if (w.category == WeaponCategory.LAUNCHER) 0xFFFF6D00 else 0xFFFFD166
        tracers.add(BulletTracer(ox, oy, oz, dx * 95f, dy * 95f, dz * 95f, 0.24f, tracerCol))

        var wallDist = effRange
        for (col in mapWorld.colliders) {
            val d = col.rayDistance(ox, oy, oz, dx, dy, dz, wallDist)
            if (d != null && d < wallDist) wallDist = d
        }
        for (gw in glooWallList) {
            val d = gw.collider.rayDistance(ox, oy, oz, dx, dy, dz, wallDist)
            if (d != null && d < wallDist) {
                wallDist = d
                gw.hp -= w.damage * 0.5f
            }
        }
        glooWallList.removeAll { it.hp <= 0f }

        // Explosive splash damage for Launcher!
        if (w.category == WeaponCategory.LAUNCHER) {
            var hitDist = wallDist
            for (b in bots) {
                if (!b.alive) continue
                val botCol = AabbCollider(b.x - 0.55f, b.y, b.z - 0.55f, b.x + 0.55f, b.y + 1.85f, b.z + 0.55f, "bot")
                val hd = botCol.rayDistance(ox, oy, oz, dx, dy, dz, hitDist)
                if (hd != null && hd < hitDist) hitDist = hd
            }
            val exX = ox + dx * hitDist
            val exY = (oy + dy * hitDist).coerceAtLeast(0.4f)
            val exZ = oz + dz * hitDist
            soundEngine.playExplosion()
            explosions.add(ExplosionShockwave(exX, exY, exZ, 0.85f, 0.85f, 0xFFFF5500))
            for (b in bots) {
                if (b.alive && !b.isDecoy) {
                    val d = hypot(b.x - exX, b.z - exZ)
                    if (d < 9.5f) {
                        val splashDmg = w.damage * furyMult * (1f - d / 10.5f)
                        damageBot(b, splashDmg, false, w.name)
                    }
                }
            }
            if (currentMagAmmo() == 0 && settings.controls.autoReload) triggerReload()
            return
        }

        for (b in bots) {
            if (!b.alive) continue
            val botCol = AabbCollider(b.x - 0.55f, b.y, b.z - 0.55f, b.x + 0.55f, b.y + 1.85f, b.z + 0.55f, "bot")
            val hitD = botCol.rayDistance(ox, oy, oz, dx, dy, dz, wallDist)
            if (hitD != null) {
                val hitY = oy + dy * hitD
                val isHeadshot = hitY > b.y + 1.38f
                val dmg = w.damage * furyMult * (if (isHeadshot) 1.6f else 1.0f)
                damageBot(b, dmg, isHeadshot, w.name)
                break
            }
        }

        if (currentMagAmmo() == 0 && settings.controls.autoReload) {
            triggerReload()
        }
    }

    private fun damageBot(b: BotEntity, dmg: Float, headshot: Boolean, weaponName: String, fromPlayer: Boolean = true) {
        if (b.isDecoy) {
            b.alive = false
            return
        }
        var hpDmg = dmg
        var armorJustBroke = false
        if (b.armor > 0f) {
            val absorbed = min(b.armor, dmg * 0.55f)
            b.armor -= absorbed
            hpDmg -= absorbed * 0.65f
            if (b.armor <= 0.1f && !b.armorBroken) {
                b.armor = 0f
                b.armorBroken = true
                armorJustBroke = true
            }
        }
        b.hp -= hpDmg
        if (fromPlayer) {
            totalDamageDealt += dmg.toInt()
            hitmarkerTimer = 0.28f
            lastDamageHeadshot = headshot
            if (armorJustBroke) {
                armorBrokenBannerTimer = 1.35f
                lastDamageText = "ARMOR BROKEN -${dmg.toInt()}!"
                soundEngine.playArmorBreak()
            } else {
                lastDamageText = if (headshot) "HEADSHOT -${dmg.toInt()}!" else "-${dmg.toInt()}"
                soundEngine.playHitmarker(headshot)
            }
            damageTextTimer = 0.95f
        }

        if (b.hp <= 0f) {
            b.alive = false
            b.animState = AnimState.DEATH
            if (fromPlayer) {
                kills++
                cash += 150
                energy = min(maxEnergy, energy + 25f)
            }
            val killerLabel = if (fromPlayer) playerHero.name else "ALLY"
            killFeed.add(0, KillFeedEntry(killerLabel, b.hero.name, weaponName, headshot, System.currentTimeMillis()))
            if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)
            mapWorld.lootItems.add(WorldLoot("drop_${b.id}", LootType.MEDKIT, null, 1, "MEDKIT", b.x, b.y + 0.4f, b.z, 0xFF00E676))
            mapWorld.lootItems.add(WorldLoot("drop_cash_${b.id}", LootType.CASH, null, 1, "$200 CASH", b.x + 0.7f, b.y + 0.4f, b.z + 0.4f, 0xFF10B981))
            if (fromPlayer && playerHero.id == "reaper") {
                skillActiveTimer = max(skillActiveTimer, 3.0f)
            }
            if (gameMode == GameMode.PRACTICE) {
                b.hp = b.maxHp
                b.armor = 65f
                b.armorBroken = false
                b.alive = true
                b.x = (Random.nextFloat() - 0.5f) * 65f
                b.z = (Random.nextFloat() - 0.5f) * 65f
            }
        }
    }

    private fun updateBots(dt: Float) {
        val iter = bots.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            if (b.isDecoy) {
                b.decoyTimer -= dt
                if (b.decoyTimer <= 0f || !b.alive) {
                    iter.remove()
                    continue
                }
                val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                b.x += -sin(rad) * 6.5f * dt
                b.z += -cos(rad) * 6.5f * dt
                b.animator.update(AnimState.SPRINT, 6.5f, dt, simTime)
                continue
            }
            if (!b.alive) {
                b.animator.update(AnimState.DEATH, 0f, dt, simTime)
                continue
            }
            if (b.stunTimer > 0f) {
                b.stunTimer -= dt
                b.animator.update(AnimState.IDLE, 0f, dt, simTime)
                continue
            }

            // Smoke cloud conceals player
            val playerInSmoke = smokeClouds.any { hypot(playerX - it.x, playerZ - it.z) < 4.5f }
            val distToPlayer = hypot(playerX - b.x, playerZ - b.z)
            val playerVisible = dropPhase == DropPhase.LANDED && !isKnocked && !playerInSmoke && !(playerHero.id == "shadow" && skillActiveTimer > 0f)
            b.moveDirTimer -= dt
            b.fireCooldown -= dt

            var speed = 0f
            if (distToPlayer < 48f && playerVisible && gameMode != GameMode.PRACTICE) {
                val dx = playerX - b.x; val dz = playerZ - b.z
                b.targetYaw = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()
                b.yawDeg = lerpAngle(b.yawDeg, b.targetYaw, dt * 6f)

                if (distToPlayer > 14f) {
                    speed = 4.4f
                    val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                    val nx = -sin(rad) * speed * dt
                    val nz = -cos(rad) * speed * dt
                    if (!collidesWorld(b.x + nx, b.y, b.z + nz)) {
                        b.x += nx; b.z += nz
                    }
                    b.animState = AnimState.WALK
                } else {
                    b.animState = AnimState.AIM
                }

                if (b.fireCooldown <= 0f && distToPlayer < 40f) {
                    b.fireCooldown = 1.15f + Random.nextFloat() * 0.9f
                    b.animState = AnimState.FIRE
                    gunfirePings.add(GunfirePing(b.x, b.z, 1.8f))
                    val blockedByShield = (playerHero.id == "titan" || playerHero.id == "aurex") && skillActiveTimer > 0f
                    val toX = (playerX - b.x) / distToPlayer.coerceAtLeast(1f)
                    val toZ = (playerZ - b.z) / distToPlayer.coerceAtLeast(1f)
                    tracers.add(BulletTracer(b.x, b.y + 1.3f, b.z, toX * 70f, 0f, toZ * 70f, 0.2f, 0xFFFF3355))

                    var coverHit = false
                    for (gw in glooWallList) {
                        if (gw.collider.rayDistance(b.x, b.y + 1.2f, b.z, toX, 0f, toZ, distToPlayer) != null) {
                            coverHit = true; break
                        }
                    }
                    if (!coverHit && !blockedByShield && Random.nextFloat() < 0.36f) {
                        val helmetMitigation = 1f - helmetLevel * 0.12f
                        val dmg = (if (playerHero.id == "titan") 8f else 11f) * helmetMitigation
                        applyDamageToPlayer(dmg)
                    }
                }
            } else {
                if (b.moveDirTimer <= 0f) {
                    b.moveDirTimer = 2.5f + Random.nextFloat() * 3f
                    b.targetYaw = Random.nextFloat() * 360f
                }
                b.yawDeg = lerpAngle(b.yawDeg, b.targetYaw, dt * 4f)
                speed = 3.2f
                val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                val nx = -sin(rad) * speed * dt
                val nz = -cos(rad) * speed * dt
                if (!collidesWorld(b.x + nx, b.y, b.z + nz) && hypot(b.x + nx, b.z + nz) < mapWorld.islandRadius - 6f) {
                    b.x += nx; b.z += nz
                } else {
                    b.targetYaw += 130f
                }
                b.animState = AnimState.WALK
            }

            b.animator.update(b.animState, speed, dt, simTime)
        }
    }

    private fun applyDamageToPlayer(rawDmg: Float) {
        if (matchEnded || isKnocked) return
        var dmg = rawDmg
        if (armor > 0f) {
            val absorbed = min(armor, dmg * 0.55f)
            armor -= absorbed
            dmg -= absorbed
        }
        hp = max(0f, hp - dmg)
        if (hp <= 0f) {
            if ((gameMode == GameMode.CLASH_SQUAD && !alreadyKnockedOnce && allyBot?.alive == true) || selfRevives > 0) {
                alreadyKnockedOnce = true
                isKnocked = true
                knockHp = 100f
                reviveProgress = 0f
                isFiring = false
                scopeLevel = 0
                leanDir = 0
            } else {
                matchEnded = true
                isVictory = false
                playerAnimState = AnimState.DEATH
            }
        }
    }

    private fun checkAirdropPickup() {
        for (drop in airdrops) {
            if (drop.landed && !drop.looted && hypot(drop.x - playerX, drop.z - playerZ) < 2.8f) {
                drop.looted = true
                // Rare AWM + Full Lv.3 Gear + Medkits + Cash
                slotWeapons[0] = GameCatalogs.weapons.first { it.id == "awm" }
                magAmmo[0] = effectiveMagSize(0)
                reserveAmmo[0] = (reserveAmmo[0] + 25).coerceAtMost(maxAmmoCapacity())
                backpackLevel = 3
                helmetLevel = 3
                vestLevel = 3
                maxArmor = 220f + (if (playerPet.id == "frost_wolf") 20f else 0f)
                armor = maxArmor
                medkits += 2
                fragCount++
                cash += 500
                soundEngine.playRewardClaim()
            }
        }
    }

    private fun autoPickupLoot(auto: AutoPickupSettings) {
        for (item in mapWorld.lootItems) {
            if (item.collected) continue
            if (hypot(item.x - playerX, item.z - playerZ) < 2.2f && abs(item.y - playerY) < 2.0f) {
                val shouldTake = when (item.type) {
                    LootType.WEAPON -> auto.weapons
                    LootType.AMMO -> auto.ammo
                    LootType.MEDKIT -> auto.medkits
                    LootType.ARMOR, LootType.HELMET, LootType.VEST -> auto.armor
                    LootType.SCOPE, LootType.BACKPACK, LootType.THROWABLE -> auto.attachments
                    LootType.CASH -> true
                }
                if (shouldTake) collectLoot(item)
            }
        }
    }

    private fun collectLoot(item: WorldLoot) {
        item.collected = true
        when (item.type) {
            LootType.WEAPON -> {
                val wDef = GameCatalogs.weapons.find { it.id == item.weaponId }
                if (wDef != null) {
                    slotWeapons[activeSlot] = wDef
                    magAmmo[activeSlot] = effectiveMagSize(activeSlot)
                    reserveAmmo[activeSlot] = (reserveAmmo[activeSlot] + wDef.magSize * 2).coerceAtMost(maxAmmoCapacity())
                }
            }
            LootType.AMMO -> reserveAmmo[activeSlot] = (reserveAmmo[activeSlot] + 30).coerceAtMost(maxAmmoCapacity())
            LootType.MEDKIT -> medkits++
            LootType.ARMOR -> armor = min(maxArmor, armor + 50f)
            LootType.BACKPACK -> {
                if (item.gearLevel > backpackLevel) {
                    backpackLevel = item.gearLevel
                    reserveAmmo[activeSlot] = (reserveAmmo[activeSlot] + 40).coerceAtMost(maxAmmoCapacity())
                }
            }
            LootType.HELMET -> if (item.gearLevel > helmetLevel) helmetLevel = item.gearLevel
            LootType.VEST -> {
                if (item.gearLevel >= vestLevel) {
                    vestLevel = item.gearLevel
                    maxArmor = (80f + vestLevel * 45f) + (if (playerPet.id == "frost_wolf") 20f else 0f)
                    armor = maxArmor
                }
            }
            LootType.THROWABLE -> {
                fragCount++
                smokeCount++
                flashCount++
            }
            LootType.CASH -> {
                cash += 250 * item.gearLevel
                soundEngine.playCashPickup()
                return
            }
            LootType.SCOPE -> Unit
        }
        soundEngine.playUiClick()
    }

    fun triggerJump() {
        if (dropPhase == DropPhase.IN_DROPSHIP) {
            jumpFromDropship(); return
        }
        if (dropPhase == DropPhase.FREEFALL) {
            deployParachute(); return
        }
        if (drivenVehicle != null || isKnocked) return
        if (isProne || isCrouching) {
            isProne = false; isCrouching = false; return
        }
        if (grounded) {
            playerVelY = 9.8f
            grounded = false
            soundEngine.playJump()
        }
    }

    fun toggleCrouch() {
        if (drivenVehicle != null || dropPhase != DropPhase.LANDED || isKnocked) return
        isProne = false
        if (playerLowerAnimState == AnimState.SPRINT || playerLowerAnimState == AnimState.TAC_SPRINT) {
            isSliding = true
            slideTimer = 0.72f
            soundEngine.playSlideWhoosh()
        } else {
            isCrouching = !isCrouching
        }
    }

    fun toggleProne() {
        if (drivenVehicle != null || dropPhase != DropPhase.LANDED || isKnocked) return
        isCrouching = false
        leanDir = 0
        isProne = !isProne
    }

    fun toggleLean(dir: Int) {
        if (drivenVehicle != null || dropPhase != DropPhase.LANDED || isKnocked) return
        isProne = false
        leanDir = if (leanDir == dir) 0 else dir
        soundEngine.playUiClick()
    }

    fun triggerWeaponInspect() {
        if (drivenVehicle != null || dropPhase != DropPhase.LANDED || isKnocked || isFiring || reloadTimer > 0f) return
        scopeLevel = 0
        inspectTimer = 2.4f
        soundEngine.playWeaponInspect()
    }

    fun triggerClimb() {
        if (drivenVehicle != null || dropPhase != DropPhase.LANDED || isKnocked) return
        isClimbing = true
        climbTimer = 0.55f
        playerVelY = 8.4f
        grounded = false
        // Ledge/Window Mantle vault forward
        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val vaultX = playerX - sin(rad) * 1.15f
        val vaultZ = playerZ - cos(rad) * 1.15f
        if (!collidesWorld(vaultX, playerY + 1.45f, vaultZ)) {
            playerX = vaultX
            playerZ = vaultZ
        }
        soundEngine.playJump()
    }

    fun cycleScope() {
        if (dropPhase != DropPhase.LANDED || isKnocked) return
        val w = currentWeapon()
        if (w.category == WeaponCategory.MELEE || selectedWheelSlot == 6) return
        inspectTimer = 0f
        val maxZoom = w.maxScopeZoom + activeLoadout().optic.zoomBonus
        scopeLevel = when (scopeLevel) {
            0 -> 1
            1 -> if (maxZoom >= 2) 2 else 0
            2 -> if (maxZoom >= 4) 4 else 0
            4 -> if (maxZoom >= 8) 8 else 0
            else -> 0
        }
        soundEngine.playScopeToggle(w.id)
    }

    fun triggerReload() {
        val w = currentWeapon()
        if (w.category == WeaponCategory.MELEE || selectedWheelSlot == 6) return
        val effMag = currentEffectiveMagSize()
        if (reloadTimer > 0f || currentMagAmmo() >= effMag || currentReserveAmmo() <= 0) return
        inspectTimer = 0f
        val speedMult = (if (playerHero.id == "volt") 0.75f else 1.0f) * activeLoadout().mag.reloadFactor
        reloadTimer = w.reloadSec * speedMult
        soundEngine.playWeaponReload(w.id)
    }

    private fun finishReload() {
        val effMag = currentEffectiveMagSize()
        if (extraWheelWeapon != null) {
            val needed = effMag - extraMagAmmo
            val take = min(needed, extraReserveAmmo)
            extraMagAmmo += take
            extraReserveAmmo -= take
        } else {
            val needed = effMag - magAmmo[activeSlot]
            val take = min(needed, reserveAmmo[activeSlot])
            magAmmo[activeSlot] += take
            reserveAmmo[activeSlot] -= take
        }
    }

    fun switchWeaponSlot() {
        extraWheelWeapon = null
        activeSlot = 1 - activeSlot
        selectedWheelSlot = categoryToWheelSlot(slotWeapons[activeSlot].category)
        isAimingThrow = false
        reloadTimer = 0f
        scopeLevel = 0
        soundEngine.playScopeToggle(slotWeapons[activeSlot].id)
    }

    fun useMedkit() {
        if (medkits <= 0 || hp >= maxHp || isKnocked) return
        medkits--
        var heal = if (playerHero.id == "medix") 85f else 60f
        if (playerPet.id == "mini_mecha") heal *= 1.35f
        hp = min(maxHp, hp + heal)
        energy = min(maxEnergy, energy + 25f)
        soundEngine.playMedkit()
    }

    fun deployGlooWall(isIce: Boolean = false) {
        if (dropPhase != DropPhase.LANDED || isKnocked) return
        if (!isIce && glooWalls <= 0) return
        if (!isIce) glooWalls--
        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        val gx = playerX - sin(rad) * 2.8f
        val gz = playerZ - cos(rad) * 2.8f
        glooWallList.add(GlooWallEntity(gx, playerY, gz, camYawDeg, isIce))
        soundEngine.playGlooWall()
    }

    fun triggerEmote() {
        if (dropPhase != DropPhase.LANDED || isKnocked) return
        emoteTimer = 2.6f
        soundEngine.playUiClick()
    }

    fun activateHeroSkill() {
        if (skillCooldown > 0f || dropPhase != DropPhase.LANDED || isKnocked) return
        skillCooldown = playerHero.cooldownSec
        skillActiveTimer = playerHero.durationSec
        soundEngine.playHeroSkill()
        soundEngine.speakHeroLine(playerHero.voiceLine)

        val rad = Math.toRadians(camYawDeg.toDouble()).toFloat()
        when (playerHero.id) {
            "nova" -> {
                val tx = playerX - sin(rad) * 10f
                val tz = playerZ - cos(rad) * 10f
                if (!collidesWorld(tx, playerY, tz)) {
                    playerX = tx; playerZ = tz
                }
            }
            "frost" -> deployGlooWall(isIce = true)
            "volt" -> {
                for (b in bots) {
                    if (b.alive && !b.isDecoy && hypot(b.x - playerX, b.z - playerZ) < 12f) {
                        damageBot(b, 70f, false, "ELECTRO PULSE")
                    }
                }
            }
            "phantom" -> {
                bots.add(
                    BotEntity(
                        id = "decoy_${simTime}",
                        hero = playerHero,
                        x = playerX - sin(rad) * 1.5f,
                        y = playerY,
                        z = playerZ - cos(rad) * 1.5f,
                        yawDeg = camYawDeg,
                        isDecoy = true,
                        decoyTimer = playerHero.durationSec
                    )
                )
            }
        }
        activeVfx.add(ActiveSkillVfx(playerHero.id, playerX, playerY, playerZ, playerYawDeg, playerHero.durationSec, playerHero.durationSec))
    }

    fun nearbyBuyStation(): BuyStationEntity? =
        mapWorld.buyStations.firstOrNull { hypot(it.x - playerX, it.z - playerZ) < 3.6f && abs(it.y - playerY) < 2.2f }

    fun toggleBuyStation(open: Boolean) {
        buyStationOpen = open
        soundEngine.playUiClick()
    }

    fun purchaseAtBuyStation(item: BuyStationItem): Boolean {
        if (cash < item.costCash) return false
        cash -= item.costCash
        when (item) {
            BuyStationItem.ARMOR_PLATES -> {
                vestLevel = max(vestLevel, 2)
                maxArmor = max(maxArmor, 170f + if (playerPet.id == "frost_wolf") 20f else 0f)
                armor = maxArmor
            }
            BuyStationItem.UAV_SCAN -> {
                uavScanTimer = 15f
            }
            BuyStationItem.SELF_REVIVE -> {
                selfRevives++
            }
            BuyStationItem.AWM_LOADOUT -> {
                slotWeapons[0] = GameCatalogs.weapons.first { it.id == "awm" }
                magAmmo[0] = effectiveMagSize(0)
                reserveAmmo[0] = (reserveAmmo[0] + 15).coerceAtMost(maxAmmoCapacity())
                activeSlot = 0
            }
        }
        soundEngine.playBuyStation()
        return true
    }

    fun triggerInteract() {
        if (dropPhase != DropPhase.LANDED) return
        val curVeh = drivenVehicle
        if (curVeh != null) {
            curVeh.occupiedByPlayer = false
            drivenVehicle = null
            playerX += 2.2f
            soundEngine.playUiClick()
            return
        }

        val station = nearbyBuyStation()
        if (station != null) {
            toggleBuyStation(!buyStationOpen)
            return
        }

        val nearVeh = vehicles.firstOrNull { hypot(it.x - playerX, it.z - playerZ) < 4.2f }
        if (nearVeh != null) {
            nearVeh.occupiedByPlayer = true
            drivenVehicle = nearVeh
            soundEngine.playVehicleEngine(false)
            return
        }

        val nearDoor = mapWorld.doors.firstOrNull { hypot(it.hingeX - playerX, it.hingeZ - playerZ) < 3.6f }
        if (nearDoor != null) {
            nearDoor.isOpen = !nearDoor.isOpen
            soundEngine.playDoorSwing()
            return
        }

        val nearLoot = mapWorld.lootItems.firstOrNull { !it.collected && hypot(it.x - playerX, it.z - playerZ) < 3.0f }
        if (nearLoot != null) collectLoot(nearLoot)
    }

    fun checkCollisionAt(x: Float, y: Float, z: Float, radius: Float = 0.44f): Boolean =
        collidesWorld(x, y, z, radius)

    private fun collidesWorld(x: Float, y: Float, z: Float, radius: Float = 0.44f): Boolean {
        for (col in mapWorld.colliders) {
            if (col.tag == "floor") continue
            if (col.intersectsCylinder(x, y + 0.35f, z, radius, 1.45f)) return true
        }
        for (gw in glooWallList) {
            if (gw.collider.intersectsCylinder(x, y + 0.35f, z, radius, 1.45f)) return true
        }
        for (d in mapWorld.doors) {
            if (!d.isOpen && d.openAngleProgress < 0.45f) {
                val dc = AabbCollider(d.hingeX, d.y, d.hingeZ - 0.28f, d.hingeX + d.width, d.y + d.height, d.hingeZ + 0.28f)
                if (dc.intersectsCylinder(x, y + 0.35f, z, radius, 1.45f)) return true
            }
        }
        // Solid collision against parked vehicles so players never walk through cars
        for (v in vehicles) {
            if (v == drivenVehicle || v.occupiedByPlayer) continue
            val vRad = (if (v.def.isMonsterTruck) 2.2f else 1.72f) + radius * 0.5f
            if (y < v.y + 1.85f && hypot(x - v.x, z - v.z) < vRad) return true
        }
        return false
    }

    private fun sampleFloorHeight(x: Float, y: Float, z: Float): Float {
        var highest = 0f
        for (col in mapWorld.colliders) {
            if (col.tag == "floor" && x in (col.minX - 0.3f)..(col.maxX + 0.3f) && z in (col.minZ - 0.3f)..(col.maxZ + 0.3f)) {
                if (col.maxY <= y + 0.85f && col.maxY > highest) highest = col.maxY
            }
        }
        return highest
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t.coerceIn(0f, 1f)
    }

    private fun buildSnapshot(): HudGameSnapshot {
        val nearStation = nearbyBuyStation() != null
        val nearPrompt = when {
            drivenVehicle != null -> "EXIT_VEHICLE"
            nearStation -> "BUY_STATION"
            vehicles.any { hypot(it.x - playerX, it.z - playerZ) < 4.2f } -> "ENTER_VEHICLE"
            mapWorld.doors.any { hypot(it.hingeX - playerX, it.hingeZ - playerZ) < 3.6f } -> {
                val d = mapWorld.doors.first { hypot(it.hingeX - playerX, it.hingeZ - playerZ) < 3.6f }
                if (d.isOpen) "CLOSE_DOOR" else "OPEN_DOOR"
            }
            mapWorld.lootItems.any { !it.collected && hypot(it.x - playerX, it.z - playerZ) < 3.0f } -> "PICKUP"
            else -> null
        }

        val aliveBots = bots.count { it.alive && !it.isDecoy }
        val aliveTotal = aliveBots + if (hp > 0f || isKnocked) 1 else 0
        val radarRange = when {
            uavScanTimer > 0f -> 220f
            playerPet.id == "cyber_falcon" -> 140f
            else -> 85f
        }
        val distZone = hypot(playerX - safeZoneCenterX, playerZ - safeZoneCenterZ)

        val curW = currentWeapon()
        val wheelSlots = buildWheelSlots()

        return HudGameSnapshot(
            hp = hp,
            maxHp = maxHp,
            armor = armor,
            maxArmor = maxArmor,
            energy = energy,
            maxEnergy = maxEnergy,
            backpackLevel = backpackLevel,
            helmetLevel = helmetLevel,
            vestLevel = vestLevel,
            kills = kills,
            cash = cash,
            selfRevives = selfRevives,
            uavActive = uavScanTimer > 0f,
            armorBrokenBanner = armorBrokenBannerTimer > 0f,
            leanDir = leanDir,
            isInspecting = inspectTimer > 0f,
            nearBuyStation = nearStation,
            buyStationOpen = buyStationOpen && nearStation,
            tacSprintActive = isTacSprinting,
            isSliding = isSliding,
            suppressedWeapon = activeLoadout().muzzle.suppressed,
            totalDamageDealt = totalDamageDealt,
            placementRank = if (isVictory) 1 else aliveTotal.coerceAtLeast(2),
            aliveCount = aliveTotal,
            totalCount = bots.count { !it.isDecoy } + 1,
            dropPhase = dropPhase,
            altitudeMeters = (playerY * 3f).roundToInt().coerceAtLeast(0),
            activeWeaponId = curW.id,
            activeWeaponName = if (selectedWheelSlot == 6) activeThrowable.labelEn else curW.name,
            activeWeaponCategory = curW.category,
            weaponSlot1Name = slotWeapons[0].name,
            weaponSlot2Name = slotWeapons[1].name,
            activeSlot = activeSlot,
            selectedWheelSlot = selectedWheelSlot,
            wheelSlots = wheelSlots,
            ammoInMag = if (selectedWheelSlot == 6) (fragCount + smokeCount + flashCount) else currentMagAmmo(),
            magSize = if (selectedWheelSlot == 6) 6 else currentEffectiveMagSize(),
            reserveAmmo = if (selectedWheelSlot == 6) 0 else currentReserveAmmo(),
            maxReserveCapacity = maxAmmoCapacity(),
            isReloading = reloadTimer > 0f,
            scopeLevel = scopeLevel,
            medkits = medkits,
            glooWalls = glooWalls,
            activeThrowable = activeThrowable,
            fragCount = fragCount,
            smokeCount = smokeCount,
            flashCount = flashCount,
            isAimingThrow = isAimingThrow,
            flashScreenAlpha = flashScreenAlpha,
            isKnocked = isKnocked,
            knockHp = knockHp,
            reviveProgress = reviveProgress,
            skillCooldownRemaining = skillCooldown,
            skillCooldownTotal = playerHero.cooldownSec,
            skillActiveRemaining = skillActiveTimer,
            inVehicleName = drivenVehicle?.def?.name,
            vehicleSpeedKmh = ((abs(drivenVehicle?.speed ?: 0f)) * 3.6f).toInt(),
            nearbyInteractPrompt = nearPrompt,
            airdropIncomingBanner = airdropBannerTimer > 0f,
            airdropLocations = airdrops.filter { !it.looted }.map { it.x to it.z },
            buyStationLocations = mapWorld.buyStations.map { it.x to it.z },
            gunfirePings = gunfirePings.map { it.x to it.z },
            safeZoneRadius = safeZoneRadius,
            safeZoneCenterX = safeZoneCenterX,
            safeZoneCenterZ = safeZoneCenterZ,
            outsideZone = distZone > safeZoneRadius && gameMode != GameMode.PRACTICE,
            playerX = playerX,
            playerZ = playerZ,
            playerYawDeg = playerYawDeg,
            camYawDeg = camYawDeg,
            allyPos = allyBot?.takeIf { it.alive }?.let { it.x to it.z },
            botPositions = bots.filter { it.alive && !it.isDecoy && hypot(it.x - playerX, it.z - playerZ) < radarRange }.map { it.x to it.z },
            hitmarkerTimer = hitmarkerTimer,
            lastDamageText = lastDamageText,
            lastDamageHeadshot = lastDamageHeadshot,
            killFeed = killFeed.toList(),
            matchEnded = matchEnded,
            isVictory = isVictory
        )
    }

    private fun formatAttachments(weaponId: String): String {
        val l = gunsmithLoadouts[weaponId] ?: WeaponGunsmithLoadout()
        val parts = mutableListOf<String>()
        if (l.grip != GripAttachment.NONE) parts += if (l.grip == GripAttachment.VERTICAL_GRIP) "Grip" else "Angled Grip"
        if (l.muzzle != MuzzleAttachment.STANDARD) parts += if (l.muzzle == MuzzleAttachment.SUPPRESSOR) "Suppressor" else "Muzzle Brake"
        if (l.mag != MagAttachment.STANDARD) parts += if (l.mag == MagAttachment.EXTENDED) "Extended Clip" else "Fast Mag"
        if (l.optic != OpticAttachment.IRON_SIGHT) parts += l.optic.labelEn.substringBefore(" ")
        return if (parts.isEmpty()) "Standard Kit" else parts.joinToString(" • ")
    }

    private fun buildWheelSlots(): List<WheelSlotSnapshot> {
        val cats = listOf(
            0 to ("Assault Rifle" to "بندقية هجومية"),
            1 to ("SMG" to "رشاش خفيف"),
            2 to ("Shotgun" to "شوزن قتالي"),
            3 to ("Sniper" to "قناص بعيد"),
            4 to ("Launcher" to "قاذف صواريخ"),
            5 to ("Melee" to "سلاح أبيض")
        )
        val curW = currentWeapon()
        val out = cats.map { (idx, labels) ->
            val cat = WeaponCategory.entries[idx]
            val w = when {
                slotWeapons[0].category == cat -> slotWeapons[0]
                slotWeapons[1].category == cat -> slotWeapons[1]
                else -> GameCatalogs.weapons.first { it.category == cat }
            }
            val (mag, res) = when {
                selectedWheelSlot == idx && curW.id == w.id -> currentMagAmmo() to currentReserveAmmo()
                slotWeapons[0].id == w.id -> magAmmo[0] to reserveAmmo[0]
                slotWeapons[1].id == w.id -> magAmmo[1] to reserveAmmo[1]
                else -> wheelAmmoMemory[w.id] ?: (effectiveMagFor(w) to if (cat == WeaponCategory.LAUNCHER) 6 else if (cat == WeaponCategory.MELEE) 999 else w.magSize * 4)
            }
            WheelSlotSnapshot(
                slotIndex = idx,
                labelEn = labels.first,
                labelAr = labels.second,
                weaponId = w.id,
                weaponName = w.name,
                category = cat,
                ammoCount = mag,
                reserveCount = res,
                attachmentSummary = if (cat == WeaponCategory.MELEE) "Cyber Blade" else formatAttachments(w.id),
                equipped = selectedWheelSlot == idx
            )
        }.toMutableList()
        val totalThrowables = fragCount + smokeCount + flashCount
        out.add(
            WheelSlotSnapshot(
                slotIndex = 6,
                labelEn = "Throwables",
                labelAr = "قنابل تكتيكية",
                weaponId = "throwable",
                weaponName = activeThrowable.labelEn,
                category = null,
                ammoCount = totalThrowables,
                reserveCount = glooWalls,
                attachmentSummary = "FRAG $fragCount • SMK $smokeCount • FLS $flashCount",
                equipped = selectedWheelSlot == 6
            )
        )
        return out
    }
}
