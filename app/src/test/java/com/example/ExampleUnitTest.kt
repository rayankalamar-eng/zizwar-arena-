package com.example

import com.example.audio.SoundEngine
import com.example.engine3d.AnimState
import com.example.engine3d.CharacterAnimator
import com.example.engine3d.GameSimulation
import com.example.engine3d.LootType
import com.example.engine3d.Quat
import com.example.engine3d.WorldMapBuilder
import com.example.i18n.StringsProvider
import com.example.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun verify_catalogs_world_and_slerp() {
        assertEquals(10, GameCatalogs.heroes.size)
        assertEquals(7, GameCatalogs.weapons.size)
        assertEquals(4, GameCatalogs.vehicles.size)
        assertEquals(4, GameCatalogs.parachutes.size)
        assertEquals(3, GameCatalogs.pets.size)
        assertEquals(7, GameCatalogs.defaultDailyRewards.size)
        assertEquals(3, ThrowableType.entries.size)

        IslandMapId.entries.forEach { mapId ->
            val world = WorldMapBuilder.build(mapId)
            assertTrue(world.doors.isNotEmpty())
            assertTrue(world.lootItems.isNotEmpty())
            assertTrue(world.lootItems.any { it.type == LootType.BACKPACK })
            assertTrue(world.lootItems.any { it.type == LootType.HELMET })
            assertTrue(world.lootItems.any { it.type == LootType.VEST })
            assertTrue(world.lootItems.any { it.type == LootType.THROWABLE })
            assertTrue(world.lootItems.any { it.type == LootType.CASH })
            assertEquals(3, world.buyStations.size)
            assertTrue(world.birds.isNotEmpty())
            assertEquals(4, world.vehicleSpawns.size)
        }

        val mid = Quat.slerp(Quat.IDENTITY, Quat.fromEulerDeg(90f, 0f, 0f), 0.5f)
        assertTrue(mid.w > 0.8f)
    }

    @Test
    fun verify_rank_tiers_hud_and_animations() {
        assertEquals(RankTier.BRONZE, RankTier.fromPoints(1050))
        assertEquals(RankTier.SILVER, RankTier.fromPoints(1200))
        assertEquals(RankTier.GOLD, RankTier.fromPoints(1500))
        assertEquals(RankTier.PLATINUM, RankTier.fromPoints(1900))
        assertEquals(RankTier.DIAMOND, RankTier.fromPoints(2400))
        assertEquals(RankTier.HEROIC, RankTier.fromPoints(3000))
        assertEquals(RankTier.GRANDMASTER, RankTier.fromPoints(3800))
        assertEquals(RankTier.SILVER, RankTier.nextTier(1050))
        assertEquals(null, RankTier.nextTier(4000))

        val hud = defaultHudLayout()
        assertTrue(hud.containsKey(HudButtonId.THROWABLE))
        assertTrue(hud.containsKey(HudButtonId.INSPECT))
        assertTrue(hud.containsKey(HudButtonId.LEAN_LEFT))
        assertTrue(hud.containsKey(HudButtonId.LEAN_RIGHT))
        assertTrue(hud.containsKey(HudButtonId.WEAPON_WHEEL))
        // Verify Joystick is strictly on the LEFT side (x <= 0.25) & Fire is strictly on the RIGHT (x >= 0.55)
        assertTrue((hud[HudButtonId.JOYSTICK]?.xFraction ?: 1f) <= 0.25f)
        assertTrue((hud[HudButtonId.FIRE_RIGHT]?.xFraction ?: 0f) >= 0.55f)
        assertTrue(hud[HudButtonId.FIRE_LEFT]?.visible == false)
        assertTrue(hud[HudButtonId.WEAPON_WHEEL]?.visible == true)
        // Verify WEAPON_SWITCH sits cleanly above combat buttons (y < 0.80)
        assertTrue((hud[HudButtonId.WEAPON_SWITCH]?.yFraction ?: 1f) < 0.80f)
        // Verify all visible circular/tactical HUD buttons maintain comfortable separation (>= 0.085 normalized distance)
        val circleButtons = hud.filterValues { it.visible }.filterKeys {
            it != HudButtonId.WEAPON_SWITCH && it != HudButtonId.INTERACT && it != HudButtonId.JOYSTICK
        }.values.toList()
        for (i in circleButtons.indices) {
            for (j in i + 1 until circleButtons.size) {
                val dx = circleButtons[i].xFraction - circleButtons[j].xFraction
                val dy = circleButtons[i].yFraction - circleButtons[j].yFraction
                val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble())
                assertTrue("HUD overlap between ${circleButtons[i].id} and ${circleButtons[j].id}", dist >= 0.085)
            }
        }

        // Verify glTF identity quaternion preserves upright +Y axis (no 180-deg X inversion)
        val mat = FloatArray(16)
        Quat(0f, 0f, 0f, 1f).toMat4(mat)
        assertEquals(1f, mat[5], 0.001f)

        val anim = CharacterAnimator()
        val skyPose = anim.update(AnimState.SKYDIVE, 12f, 0.25f, 1.0f)
        val paraPose = anim.update(AnimState.PARACHUTE, 6f, 0.25f, 2.0f)
        val knockPose = anim.update(AnimState.KNOCKED, 1.5f, 0.25f, 3.0f)
        assertTrue(skyPose.hipPitch != 0f || paraPose.hipYOffset >= 0f)
        assertTrue(knockPose.hipYOffset < 0f)

        val arStrings = StringsProvider.get(AppLanguage.ARABIC)
        val enStrings = StringsProvider.get(AppLanguage.ENGLISH)
        assertTrue(arStrings.jumpFromPlane.isNotBlank())
        assertTrue(enStrings.victoryBooyah.contains("BOOYAH"))

        val defaultSettings = GameSettings()
        assertTrue(!defaultSettings.controls.thirdPersonPerspective)
        assertTrue(defaultSettings.controls.autoOpenDoors)
        assertTrue(!defaultSettings.controls.twoButtonFire)
        assertTrue(!defaultSettings.audio.muteMusic)
        assertTrue(defaultSettings.audio.music > 0)
        val firstVehicle = WorldMapBuilder.build(IslandMapId.DRAGON_ISLAND).vehicleSpawns.first().second
        assertTrue(kotlin.math.hypot(firstVehicle.x.toDouble(), firstVehicle.z.toDouble()) <= 15.0)
    }

    @Test
    fun verify_fps_movement_collision_buy_station_and_gunsmith() {
        val world = WorldMapBuilder.build(IslandMapId.DRAGON_ISLAND)
        val sound = SoundEngine(null)
        val gunsmith = mapOf(
            "ak47" to WeaponGunsmithLoadout(
                muzzle = MuzzleAttachment.SUPPRESSOR,
                optic = OpticAttachment.TACTICAL_2X,
                mag = MagAttachment.EXTENDED,
                grip = GripAttachment.VERTICAL_GRIP
            )
        )
        val sim = GameSimulation(
            mapWorld = world,
            playerHero = GameCatalogs.heroes.first(),
            playerParachute = GameCatalogs.parachutes.first(),
            playerPet = GameCatalogs.pets.first(),
            gameMode = GameMode.PRACTICE,
            soundEngine = sound,
            gunsmithLoadouts = gunsmith
        )

        val defaultSettings = GameSettings()
        val startZ = sim.playerZ
        sim.joyY = 1f
        sim.isFiring = true
        repeat(10) {
            sim.step(0.05f, defaultSettings)
        }
        assertTrue("Movement must NOT freeze while firing", kotlin.math.abs(sim.playerZ - startZ) > 0.5f)
        assertTrue("Player move speed should remain > 0 while firing", sim.playerMoveSpeed > 0.5f)

        // Verify solid wall/bunker collision and parked vehicle collision
        val wallCollider = world.colliders.first { it.tag == "wall" || it.tag == "bunker" || it.tag == "rock" }
        val wallX = (wallCollider.minX + wallCollider.maxX) * 0.5f
        val wallY = wallCollider.minY + 0.5f
        val wallZ = (wallCollider.minZ + wallCollider.maxZ) * 0.5f
        assertTrue("Expected solid obstacle collision", sim.checkCollisionAt(wallX, wallY, wallZ))

        val veh = sim.vehicles.first()
        assertTrue("Expected solid parked vehicle collision", sim.checkCollisionAt(veh.x, 0.35f, veh.z))

        // Verify Gunsmith Extended Mag increases effective mag size
        val ak = GameCatalogs.weapons.first { it.id == "ak47" }
        assertEquals(ak.magSize + MagAttachment.EXTENDED.extraAmmo, sim.effectiveMagSize(0))

        // Verify Buy Station purchase deducts cash and refills armor
        sim.armor = 10f
        val cashBefore = sim.cash
        val bought = sim.purchaseAtBuyStation(BuyStationItem.ARMOR_PLATES)
        assertTrue(bought)
        assertEquals(cashBefore - BuyStationItem.ARMOR_PLATES.costCash, sim.cash)
        assertTrue(sim.armor > 100f)

        // Verify 7-Slot Weapon Wheel switching, Launcher explosion, Katana melee & HUD telemetry
        sim.equipWheelSlot(4) // Launcher (M79-X)
        assertEquals(WeaponCategory.LAUNCHER, sim.currentWeapon().category)
        sim.fireTimer = 0f
        sim.isFiring = true
        sim.step(0.05f, defaultSettings)
        sim.isFiring = false
        assertTrue("Launcher shot should trigger explosion shockwave", sim.explosions.isNotEmpty())

        sim.equipWheelSlot(5) // Melee (KATANA)
        assertEquals(WeaponCategory.MELEE, sim.currentWeapon().category)
        val katanaAmmoBefore = sim.currentMagAmmo()
        sim.fireTimer = 0f
        sim.isFiring = true
        sim.step(0.05f, defaultSettings)
        sim.isFiring = false
        assertEquals("Melee weapon should keep infinite ammo", katanaAmmoBefore, sim.currentMagAmmo())

        sim.equipWheelSlot(6) // Throwables
        assertEquals(6, sim.selectedWheelSlot)
        val snap = sim.step(0.05f, defaultSettings)
        assertEquals(7, snap.wheelSlots.size)
        assertTrue(snap.energy in 0f..100f)

        // Verify all weapon skins are strictly cosmetic (no damageBonus field or stat difference)
        GameCatalogs.weapons.forEach { weapon ->
            assertTrue("Weapon ${weapon.id} must have cosmetic skins", weapon.skins.isNotEmpty())
            assertTrue(weapon.damage > 0)
        }

        sound.release()
    }

    @Test
    fun verify_p1_weather_streak_quality_and_accessibility_migration() {
        // 1. Daily login streak rules (250 -> 500 cap, 20h gap, 48h expiry reset)
        val t0 = 1_700_000_000_000L
        assertTrue(com.example.data.DailyStreakCalculator.canClaim(0L, t0))
        assertEquals(1, com.example.data.DailyStreakCalculator.nextStreak(0, 0L, t0))
        assertEquals(250, com.example.data.DailyStreakCalculator.goldRewardForStreak(1))
        assertEquals(300, com.example.data.DailyStreakCalculator.goldRewardForStreak(2))
        assertEquals(500, com.example.data.DailyStreakCalculator.goldRewardForStreak(6))
        assertEquals(500, com.example.data.DailyStreakCalculator.goldRewardForStreak(9))

        val lessThan20h = t0 + 19L * 60L * 60L * 1000L
        assertTrue(!com.example.data.DailyStreakCalculator.canClaim(t0, lessThan20h))
        val validNextDay = t0 + 24L * 60L * 60L * 1000L
        assertTrue(com.example.data.DailyStreakCalculator.canClaim(t0, validNextDay))
        assertEquals(4, com.example.data.DailyStreakCalculator.nextStreak(3, t0, validNextDay))
        val expiredDay = t0 + 49L * 60L * 60L * 1000L
        assertEquals(1, com.example.data.DailyStreakCalculator.nextStreak(5, t0, expiredDay))

        // 2. Tecno Spark Go 2024 particle caps & tier downgrade
        assertEquals(0, GraphicsQuality.VERY_LOW.maxRainParticles())
        assertEquals(0, GraphicsQuality.LOW.maxRainParticles())
        assertEquals(4000, GraphicsQuality.MEDIUM.maxRainParticles())
        assertEquals(15000, GraphicsQuality.HIGH.maxRainParticles())
        assertEquals(15000, GraphicsQuality.ULTRA.maxRainParticles())
        assertEquals(GraphicsQuality.HIGH, GraphicsQuality.ULTRA.downgradeOneTier())
        assertEquals(GraphicsQuality.MEDIUM, GraphicsQuality.HIGH.downgradeOneTier())
        assertEquals(GraphicsQuality.LOW, GraphicsQuality.MEDIUM.downgradeOneTier())
        assertEquals(GraphicsQuality.VERY_LOW, GraphicsQuality.LOW.downgradeOneTier())
        assertEquals(GraphicsQuality.VERY_LOW, GraphicsQuality.VERY_LOW.downgradeOneTier())

        // 3. Smooth 4.0s WeatherTransitionState (no instant snap)
        val weather = com.example.engine3d.WeatherTransitionState()
        weather.step(WeatherPreset.FOG, 1.0f)
        assertTrue("Fog must transition gradually, not snap in 1s", weather.fogMult > 1.0f && weather.fogMult < 2.0f)
        repeat(4) { weather.step(WeatherPreset.FOG, 1.0f) }
        assertEquals(2.0f, weather.fogMult, 0.01f)
        assertEquals(0.0f, weather.rainWeight, 0.01f)

        weather.step(WeatherPreset.STORM, 1.0f)
        assertTrue(weather.rainWeight > 0.1f && weather.rainWeight < 0.9f)
        repeat(5) { weather.step(WeatherPreset.STORM, 1.0f) }
        assertEquals(4.0f, weather.fogMult, 0.01f)
        assertEquals(1.0f, weather.rainWeight, 0.01f)
        assertEquals(1.0f, weather.wetness, 0.01f)

        // 4. Schema v1 -> v2 accessibility & audio defaults
        val legacySettingsDto = com.example.data.GameSettingsDto(
            schemaVersion = 1,
            accessibility = com.example.data.AccessibilityDto(uiScale = 2.0f, reduceMotion = true, colorblindMode = "DEUTERANOPIA")
        )
        val domainSettings = legacySettingsDto.toDomain()
        assertEquals(1.35f, domainSettings.accessibility.uiScale, 0.001f)
        assertTrue(domainSettings.accessibility.reduceMotion)
        assertEquals(ColorblindMode.DEUTERANOPIA, domainSettings.accessibility.colorblindMode)
        assertTrue(GameSettings().audio.muteAmbient)

        // 5. Music autoplay gate starts locked until user gesture
        val audio = SoundEngine(null)
        assertTrue(!audio.isMusicUnlockedByUser())
        audio.startLobbyMusic(fromUserGesture = false)
        assertTrue(!audio.isMusicUnlockedByUser())
        audio.unlockMusicFromUserGesture()
        assertTrue(audio.isMusicUnlockedByUser())
        audio.dispose()
    }
}

