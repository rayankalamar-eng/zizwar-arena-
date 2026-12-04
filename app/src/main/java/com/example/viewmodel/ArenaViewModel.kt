package com.example.viewmodel

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.AssetLoadProgress
import com.example.data.AssetRepository
import com.example.data.DailyStreakCalculator
import com.example.data.GamePreferencesRepository
import com.example.data.PersistedPlayerProfile
import com.example.engine3d.*
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ArenaViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = GamePreferencesRepository(application)
    val assetRepo = AssetRepository(application)
    val soundEngine = SoundEngine(application)

    private val _screen = MutableStateFlow(AppScreen.LOADING)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _lobbyTab = MutableStateFlow(LobbyTab.NONE)
    val lobbyTab: StateFlow<LobbyTab> = _lobbyTab.asStateFlow()

    private val _showSevenDayPopup = MutableStateFlow(false)
    val showSevenDayPopup: StateFlow<Boolean> = _showSevenDayPopup.asStateFlow()

    private val _showSettingsModal = MutableStateFlow(false)
    val showSettingsModal: StateFlow<Boolean> = _showSettingsModal.asStateFlow()

    private val _showHudCustomizer = MutableStateFlow(false)
    val showHudCustomizer: StateFlow<Boolean> = _showHudCustomizer.asStateFlow()

    private val _showAvatarPicker = MutableStateFlow(false)
    val showAvatarPicker: StateFlow<Boolean> = _showAvatarPicker.asStateFlow()

    private val _pingMs = MutableStateFlow(42)
    val pingMs: StateFlow<Int> = _pingMs.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudGameSnapshot())
    val hudSnapshot: StateFlow<HudGameSnapshot> = _hudSnapshot.asStateFlow()

    private val _luckWheelResult = MutableStateFlow<String?>(null)
    val luckWheelResult: StateFlow<String?> = _luckWheelResult.asStateFlow()

    private val _lastRankBeforeMatch = MutableStateFlow(1050)
    val lastRankBeforeMatch: StateFlow<Int> = _lastRankBeforeMatch.asStateFlow()

    private val _perfStats = MutableStateFlow(RenderPerfStats())
    val perfStats: StateFlow<RenderPerfStats> = _perfStats.asStateFlow()

    private val _isIntroPlaying = MutableStateFlow(false)
    val isIntroPlaying: StateFlow<Boolean> = _isIntroPlaying.asStateFlow()

    private val _showPerfOverlay = MutableStateFlow(false)
    val showPerfOverlay: StateFlow<Boolean> = _showPerfOverlay.asStateFlow()

    private val _isPhotoMode = MutableStateFlow(false)
    val isPhotoMode: StateFlow<Boolean> = _isPhotoMode.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _visualSubtitle = MutableStateFlow<String?>(null)
    val visualSubtitle: StateFlow<String?> = _visualSubtitle.asStateFlow()

    @Volatile private var currentMatchRecorded = false

    val profile: StateFlow<PersistedPlayerProfile> = prefsRepo.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PersistedPlayerProfile())

    val settings: StateFlow<GameSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val loadProgress: StateFlow<AssetLoadProgress> = assetRepo.loadProgress

    val renderer = ArenaRenderer(
        glbProvider = { id -> assetRepo.getParsedGlb(id) },
        onHudSnapshot = { snap ->
            _hudSnapshot.value = snap
            if (snap.matchEnded && !currentMatchRecorded) {
                currentMatchRecorded = true
                viewModelScope.launch {
                    recordMatchResult(snap)
                }
            }
        },
        onPerfStats = { stats -> _perfStats.value = stats },
        onIntroStateChanged = { active -> _isIntroPlaying.value = active },
        onThunderStrike = {
            soundEngine.playThunder()
            if (settings.value.accessibility.visualSubtitles) {
                val sub = if (settings.value.language == AppLanguage.ARABIC) "[رعد بعيد]" else "[Thunder Rumbles]"
                showSubtitle(sub)
            }
        },
        onAutoDowngradeQuality = {
            val cur = settings.value.graphics.quality
            val next = cur.downgradeOneTier()
            if (next != cur) {
                updateSettings { it.copy(graphics = it.graphics.copy(quality = next)) }
                val isAr = settings.value.language == AppLanguage.ARABIC
                showBanner(
                    if (isAr) "انخفاض الإطارات — تم خفض الجودة إلى ${next.labelAr}"
                    else "Low FPS detected — Quality set to ${next.labelEn}"
                )
            }
        }
    )

    init {
        // Sync settings & profile to renderer & soundEngine continuously
        viewModelScope.launch {
            settings.collect { s ->
                renderer.settings = s
                soundEngine.updateSettings(s.audio)
            }
        }
        viewModelScope.launch {
            profile.collect { p ->
                renderer.showcaseHero = GameCatalogs.heroes.find { it.id == p.selectedHeroId } ?: GameCatalogs.heroes[0]
                renderer.showcaseWeapon = GameCatalogs.weapons.find { it.id == p.selectedWeaponId } ?: GameCatalogs.weapons[0]
                renderer.showcaseVehicle = GameCatalogs.vehicles.find { it.id == p.selectedVehicleId } ?: GameCatalogs.vehicles[0]
                renderer.showcasePet = GameCatalogs.pets.find { it.id == p.selectedPetId } ?: GameCatalogs.pets[0]
                renderer.showcaseMapId = p.selectedMapId
                renderer.equippedSkins = p.equippedSkins
                renderer.gunsmithLoadouts = p.gunsmithLoadouts
            }
        }
        // Start offline bundled asset prefetching (0 -> 100%)
        startAssetPrefetch(liteMode = false)
        // Live Ping Meter loop
        viewModelScope.launch {
            while (true) {
                _pingMs.value = assetRepo.measureLivePingMs()
                delay(3500)
            }
        }
    }

    fun retryAssetPrefetch(liteMode: Boolean) {
        soundEngine.playUiClick()
        startAssetPrefetch(liteMode)
    }

    private fun startAssetPrefetch(liteMode: Boolean) {
        viewModelScope.launch {
            assetRepo.prefetchAndCacheAll(liteMode = liteMode)
            soundEngine.setOnlineLobbyAudioFile(assetRepo.getCachedAudioFile("lobby_bgm"))
            if (!assetRepo.loadProgress.value.ready) return@launch
            delay(250)
            val p = profile.value
            _screen.value = when {
                !p.ageVerified -> AppScreen.AGE_GATE
                !p.isLoggedIn -> AppScreen.LOGIN
                else -> {
                    enterLobby()
                    AppScreen.LOBBY
                }
            }
        }
    }

    fun confirmAgeYes() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        updateProfile { it.copy(ageVerified = true) }
        _screen.value = if (profile.value.isLoggedIn) {
            enterLobby(); AppScreen.LOBBY
        } else {
            AppScreen.LOGIN
        }
    }

    fun loginWithProvider(provider: AuthProvider) {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playRewardClaim()
        val defaultName = when (provider) {
            AuthProvider.GMAIL -> "ZIZWAR_PRO"
            AuthProvider.FACEBOOK -> "ARENA_KNIGHT"
            AuthProvider.GUEST -> "GUEST_${(1000..9999).random()}"
        }
        updateProfile {
            it.copy(
                isLoggedIn = true,
                authProvider = provider,
                beginnerServer = true,
                playerName = if (it.playerName == "ZIZWAR_HERO") defaultName else it.playerName
            )
        }
        enterLobby()
        _screen.value = AppScreen.LOBBY
        _showSevenDayPopup.value = true
    }

    private fun enterLobby() {
        renderer.sceneMode = RenderSceneMode.LOBBY_SHOWCASE
        renderer.activeSimulation = null
        renderer.triggerLobbyIntro(settings.value.accessibility.reduceMotion)
        soundEngine.startLobbyMusic(fromUserGesture = false)
        soundEngine.startLobbyAmbient(fromUserGesture = false)
    }

    fun unlockAudioOnGesture() {
        soundEngine.unlockMusicFromUserGesture()
    }

    fun skipLobbyIntro() {
        soundEngine.unlockMusicFromUserGesture()
        renderer.skipLobbyIntro()
    }

    fun togglePerfOverlay() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showPerfOverlay.value = !_showPerfOverlay.value
    }

    fun togglePhotoMode() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _isPhotoMode.value = !_isPhotoMode.value
    }

    fun cycleTimeOfDay() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        updateSettings { s ->
            val entries = TimeOfDay.entries
            val next = entries[(entries.indexOf(s.graphics.timeOfDay) + 1) % entries.size]
            s.copy(graphics = s.graphics.copy(timeOfDay = next))
        }
    }

    fun cycleWeather() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        updateSettings { s ->
            val entries = WeatherPreset.entries
            val next = entries[(entries.indexOf(s.graphics.weather) + 1) % entries.size]
            s.copy(graphics = s.graphics.copy(weather = next))
        }
    }

    fun toggleLobbyMusicMute() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        updateSettings { s -> s.copy(audio = s.audio.copy(muteMusic = !s.audio.muteMusic)) }
    }

    fun toggleCoastalSurfMute() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        updateSettings { s -> s.copy(audio = s.audio.copy(muteAmbient = !s.audio.muteAmbient)) }
    }

    fun canClaimDailyStreakNow(): Boolean =
        DailyStreakCalculator.canClaim(profile.value.lastDailyClaimMs, System.currentTimeMillis())

    fun claimDailyStreak() {
        soundEngine.unlockMusicFromUserGesture()
        val nowMs = System.currentTimeMillis()
        val cur = profile.value
        if (!DailyStreakCalculator.canClaim(cur.lastDailyClaimMs, nowMs)) {
            showBanner(if (settings.value.language == AppLanguage.ARABIC) "تم استلام مكافأة اليوم بالفعل" else "Daily streak already claimed today")
            return
        }
        val nextStreak = DailyStreakCalculator.nextStreak(cur.dailyStreak, cur.lastDailyClaimMs, nowMs)
        val reward = DailyStreakCalculator.goldRewardForStreak(nextStreak)
        soundEngine.playRewardClaim()
        updateProfile {
            it.copy(
                gold = it.gold + reward,
                dailyStreak = nextStreak,
                lastDailyClaimMs = nowMs
            )
        }
        val msg = if (settings.value.language == AppLanguage.ARABIC) {
            "مكافأة السلسلة #$nextStreak: +$reward ذهب"
        } else {
            "Streak #$nextStreak Claimed: +$reward Gold!"
        }
        showBanner(msg)
    }

    fun captureScreenshot() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        renderer.requestScreenshot { bmp ->
            if (bmp == null) {
                showBanner(if (settings.value.language == AppLanguage.ARABIC) "تعذر التقاط الصورة" else "Screenshot capture failed")
                return@requestScreenshot
            }
            viewModelScope.launch {
                val saved = saveScreenshotBitmap(bmp)
                bmp.recycle()
                showBanner(
                    if (saved) {
                        if (settings.value.language == AppLanguage.ARABIC) "تم حفظ اللقطة في المعرض" else "Screenshot saved to Pictures"
                    } else {
                        if (settings.value.language == AppLanguage.ARABIC) "فشل حفظ اللقطة" else "Failed to save screenshot"
                    }
                )
            }
        }
    }

    private suspend fun saveScreenshotBitmap(bmp: Bitmap): Boolean = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        val fileName = "zizwar_arena_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ZizwarArena")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = ctx.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            val wrote = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
            }.getOrDefault(false)
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            runCatching { resolver.update(uri, values, null, null) }
            wrote
        } else {
            val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: ctx.filesDir
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            runCatching {
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }.getOrDefault(false)
        }
    }

    private fun showBanner(msg: String) {
        _statusBanner.value = msg
        viewModelScope.launch {
            delay(2600)
            if (_statusBanner.value == msg) _statusBanner.value = null
        }
    }

    private fun showSubtitle(msg: String) {
        _visualSubtitle.value = msg
        viewModelScope.launch {
            delay(2400)
            if (_visualSubtitle.value == msg) _visualSubtitle.value = null
        }
    }

    fun notifyDiagnosticsCopied() {
        soundEngine.playUiClick()
        showBanner(
            if (settings.value.language == AppLanguage.ARABIC) "تم نسخ بيانات التشخيص" else "Diagnostics copied to clipboard"
        )
    }

    fun openTab(tab: LobbyTab) {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _lobbyTab.value = tab
    }

    fun dismissSevenDayPopup() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showSevenDayPopup.value = false
    }

    fun openSevenDayPopup() {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showSevenDayPopup.value = true
    }

    fun toggleSettings(open: Boolean) {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showSettingsModal.value = open
    }

    fun toggleHudCustomizer(open: Boolean) {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showHudCustomizer.value = open
    }

    fun toggleAvatarPicker(open: Boolean) {
        soundEngine.unlockMusicFromUserGesture()
        soundEngine.playUiClick()
        _showAvatarPicker.value = open
    }

    fun rotateShowcase(dx: Float) {
        soundEngine.unlockMusicFromUserGesture()
        renderer.skipLobbyIntro()
        renderer.showcaseOrbitYaw = (renderer.showcaseOrbitYaw + dx * 0.45f) % 360f
    }

    fun triggerLobbyEmote(emoteId: String) {
        soundEngine.unlockMusicFromUserGesture()
        updateProfile { it.copy(selectedEmoteId = emoteId) }
        renderer.showcaseEmoteTrigger = System.currentTimeMillis()
        soundEngine.playUiClick()
    }

    fun selectHero(hero: HeroDefinition) {
        if (hero.id in profile.value.unlockedHeroIds) {
            updateProfile { it.copy(selectedHeroId = hero.id) }
            soundEngine.speakHeroLine(hero.voiceLine)
        } else if (profile.value.gold >= hero.priceGold) {
            updateProfile {
                it.copy(
                    gold = it.gold - hero.priceGold,
                    unlockedHeroIds = it.unlockedHeroIds + hero.id,
                    selectedHeroId = hero.id
                )
            }
            soundEngine.playRewardClaim()
            soundEngine.speakHeroLine(hero.voiceLine)
        }
    }

    fun selectWeapon(weaponId: String) {
        soundEngine.playScopeToggle(weaponId)
        updateProfile { it.copy(selectedWeaponId = weaponId) }
    }

    fun equipOrBuySkin(weaponId: String, skin: WeaponSkin) {
        val p = profile.value
        if (skin.id in p.unlockedSkinIds) {
            soundEngine.playUiClick()
            updateProfile { it.copy(equippedSkins = it.equippedSkins + (weaponId to skin.id)) }
        } else if (p.diamonds >= skin.priceDiamonds) {
            soundEngine.playRewardClaim()
            updateProfile {
                it.copy(
                    diamonds = it.diamonds - skin.priceDiamonds,
                    unlockedSkinIds = it.unlockedSkinIds + skin.id,
                    equippedSkins = it.equippedSkins + (weaponId to skin.id)
                )
            }
        }
    }

    fun updateGunsmithAttachment(weaponId: String, transform: (WeaponGunsmithLoadout) -> WeaponGunsmithLoadout) {
        soundEngine.playUiClick()
        updateProfile { cur ->
            val current = cur.gunsmithLoadouts[weaponId] ?: WeaponGunsmithLoadout()
            cur.copy(gunsmithLoadouts = cur.gunsmithLoadouts + (weaponId to transform(current)))
        }
    }

    fun selectOrBuyVehicle(v: VehicleDefinition) {
        val p = profile.value
        if (v.id in p.unlockedVehicleIds) {
            soundEngine.playVehicleEngine(false)
            updateProfile { it.copy(selectedVehicleId = v.id) }
        } else if (p.gold >= v.priceGold) {
            soundEngine.playRewardClaim()
            updateProfile {
                it.copy(
                    gold = it.gold - v.priceGold,
                    unlockedVehicleIds = it.unlockedVehicleIds + v.id,
                    selectedVehicleId = v.id
                )
            }
        }
    }

    fun selectOrBuyParachute(para: ParachuteSkin) {
        val p = profile.value
        if (para.id in p.unlockedParachuteIds) {
            soundEngine.playParachuteOpen()
            updateProfile { it.copy(selectedParachuteId = para.id) }
        } else if (p.gold >= para.priceGold) {
            soundEngine.playRewardClaim()
            updateProfile {
                it.copy(
                    gold = it.gold - para.priceGold,
                    unlockedParachuteIds = it.unlockedParachuteIds + para.id,
                    selectedParachuteId = para.id
                )
            }
        }
    }

    fun selectOrBuyPet(pet: PetDefinition) {
        val p = profile.value
        if (pet.id in p.unlockedPetIds) {
            soundEngine.playUiClick()
            updateProfile { it.copy(selectedPetId = pet.id) }
        } else if (p.gold >= pet.priceGold) {
            soundEngine.playRewardClaim()
            updateProfile {
                it.copy(
                    gold = it.gold - pet.priceGold,
                    unlockedPetIds = it.unlockedPetIds + pet.id,
                    selectedPetId = pet.id
                )
            }
        }
    }

    fun selectMap(mapId: IslandMapId) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedMapId = mapId) }
    }

    fun selectMode(mode: GameMode) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedMode = mode) }
    }

    fun selectAvatar(avatarId: String) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedAvatarId = avatarId) }
        _showAvatarPicker.value = false
    }

    fun claimDailyReward(reward: DailyReward) {
        val p = profile.value
        if (reward.day in p.claimedRewardDays) return
        soundEngine.playRewardClaim()
        updateProfile { cur ->
            var next = cur.copy(
                gold = cur.gold + reward.goldAmount,
                diamonds = cur.diamonds + reward.diamondAmount,
                claimedRewardDays = cur.claimedRewardDays + reward.day
            )
            reward.unlockHeroId?.let { h -> next = next.copy(unlockedHeroIds = next.unlockedHeroIds + h) }
            reward.unlockSkinId?.let { s -> next = next.copy(unlockedSkinIds = next.unlockedSkinIds + s) }
            next
        }
    }

    fun claimMission(m: MissionItem) {
        val p = profile.value
        if (m.id in p.claimedMissionIds) return
        soundEngine.playRewardClaim()
        updateProfile {
            it.copy(
                gold = it.gold + m.rewardGold,
                diamonds = it.diamonds + m.rewardDiamonds,
                claimedMissionIds = it.claimedMissionIds + m.id
            )
        }
    }

    fun buyStoreItem(item: StoreItem) {
        val p = profile.value
        if (p.gold < item.priceGold || p.diamonds < item.priceDiamonds) return
        soundEngine.playRewardClaim()
        updateProfile { cur ->
            var next = cur.copy(gold = cur.gold - item.priceGold, diamonds = cur.diamonds - item.priceDiamonds)
            item.heroId?.let { next = next.copy(unlockedHeroIds = next.unlockedHeroIds + it) }
            item.skinId?.let { next = next.copy(unlockedSkinIds = next.unlockedSkinIds + it) }
            item.vehicleId?.let { next = next.copy(unlockedVehicleIds = next.unlockedVehicleIds + it) }
            item.emoteId?.let { next = next.copy(unlockedEmoteIds = next.unlockedEmoteIds + it) }
            next
        }
    }

    fun spinLuckRoyale() {
        val p = profile.value
        if (p.diamonds < 50) {
            _luckWheelResult.value = "Need 50 Diamonds"
            return
        }
        soundEngine.playRewardClaim()
        val roll = (0..5).random()
        val rewardMsg = when (roll) {
            0 -> {
                updateProfile { it.copy(diamonds = it.diamonds - 50, gold = it.gold + 2000) }
                "+2000 GOLD!"
            }
            1 -> {
                updateProfile { it.copy(diamonds = it.diamonds + 50) } // +100 net -50 = +50
                "+100 DIAMONDS JACKPOT!"
            }
            2 -> {
                updateProfile { it.copy(diamonds = it.diamonds - 50, unlockedHeroIds = it.unlockedHeroIds + "phantom") }
                "UNLOCKED HERO: PHANTOM!"
            }
            3 -> {
                updateProfile { it.copy(diamonds = it.diamonds - 50, unlockedSkinIds = it.unlockedSkinIds + "awm_cyber") }
                "UNLOCKED AWM QUANTUM RAIL!"
            }
            4 -> {
                updateProfile { it.copy(diamonds = it.diamonds - 50, unlockedVehicleIds = it.unlockedVehicleIds + "kyanos") }
                "UNLOCKED KYANOS SUPERCAR!"
            }
            else -> {
                updateProfile { it.copy(diamonds = it.diamonds - 50, gold = it.gold + 1200) }
                "+1200 GOLD!"
            }
        }
        _luckWheelResult.value = rewardMsg
    }

    fun clearLuckResult() { _luckWheelResult.value = null }

    fun startMatch() {
        val p = profile.value
        val hero = GameCatalogs.heroes.find { it.id == p.selectedHeroId } ?: GameCatalogs.heroes[0]
        val parachute = GameCatalogs.parachutes.find { it.id == p.selectedParachuteId } ?: GameCatalogs.parachutes[0]
        val pet = GameCatalogs.pets.find { it.id == p.selectedPetId } ?: GameCatalogs.pets[0]
        val world = WorldMapBuilder.build(p.selectedMapId)
        val sim = GameSimulation(
            mapWorld = world,
            playerHero = hero,
            playerParachute = parachute,
            playerPet = pet,
            gameMode = p.selectedMode,
            soundEngine = soundEngine,
            gunsmithLoadouts = p.gunsmithLoadouts,
            equippedSkins = p.equippedSkins
        )
        // Equip player's chosen primary weapon in slot 0 with Gunsmith magazine capacity
        val chosenWeapon = GameCatalogs.weapons.find { it.id == p.selectedWeaponId }
        if (chosenWeapon != null) {
            sim.syncPrimarySelection(chosenWeapon)
        }
        val secLoadout = p.gunsmithLoadouts[sim.slotWeapons[1].id] ?: WeaponGunsmithLoadout()
        sim.magAmmo[1] = sim.slotWeapons[1].magSize + secLoadout.mag.extraAmmo
        _lastRankBeforeMatch.value = p.rankPoints
        currentMatchRecorded = false
        renderer.activeSimulation = sim
        renderer.sceneMode = RenderSceneMode.GAMEPLAY
        _hudSnapshot.value = HudGameSnapshot()
        _lobbyTab.value = LobbyTab.NONE
        _screen.value = AppScreen.GAMEPLAY
        soundEngine.stopMusic()
        soundEngine.speakHeroLine(hero.voiceLine)
    }

    private fun recordMatchResult(snap: HudGameSnapshot) {
        val rpDelta = computeRpDelta(snap)
        updateProfile {
            it.copy(
                matchesPlayed = it.matchesPlayed + 1,
                killsTotal = it.killsTotal + snap.kills,
                winsTotal = it.winsTotal + if (snap.isVictory) 1 else 0,
                gold = it.gold + 250 + snap.kills * 120 + if (snap.isVictory) 600 else 0,
                rankPoints = (it.rankPoints + rpDelta).coerceAtLeast(0)
            )
        }
    }

    fun computeRpDelta(snap: HudGameSnapshot): Int {
        val winBonus = if (snap.isVictory) 45 else if (snap.placementRank <= 4) 15 else -10
        return winBonus + snap.kills * 12
    }

    fun exitMatchToLobby() {
        val snap = _hudSnapshot.value
        if (!currentMatchRecorded) {
            currentMatchRecorded = true
            recordMatchResult(snap)
        }
        enterLobby()
        _screen.value = AppScreen.LOBBY
    }

    fun updateCameraDrag(dx: Float, dy: Float) {
        val sim = renderer.activeSimulation ?: return
        val s = settings.value.sensitivity
        val scale = when (sim.scopeLevel) {
            1 -> s.redDot / 100f
            2 -> s.scope2x / 100f
            4 -> s.scope4x / 100f
            8 -> s.sniperScope / 100f
            else -> s.general / 100f
        }.coerceIn(0.1f, 2.0f)

        sim.camYawDeg = (sim.camYawDeg - dx * 0.22f * scale) % 360f
        sim.camPitchDeg = (sim.camPitchDeg + dy * 0.18f * scale).coerceIn(-45f, 55f)
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch {
            val updated = transform(settings.value)
            prefsRepo.saveSettings(updated)
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            prefsRepo.resetSettings()
            soundEngine.playUiClick()
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            soundEngine.stopMusic()
            prefsRepo.clearAllLocalData()
            _showSettingsModal.value = false
            _showSevenDayPopup.value = false
            _showAvatarPicker.value = false
            _lobbyTab.value = LobbyTab.NONE
            renderer.sceneMode = RenderSceneMode.LOADING_FLYTHROUGH
            _screen.value = AppScreen.AGE_GATE
        }
    }

    fun updatePlayerName(newName: String) {
        if (newName.isBlank()) return
        updateProfile { it.copy(playerName = newName.trim().take(18)) }
    }

    fun logout() {
        soundEngine.stopMusic()
        updateProfile { it.copy(isLoggedIn = false) }
        _showSettingsModal.value = false
        _lobbyTab.value = LobbyTab.NONE
        renderer.sceneMode = RenderSceneMode.LOADING_FLYTHROUGH
        _screen.value = AppScreen.LOGIN
    }

    private fun updateProfile(transform: (PersistedPlayerProfile) -> PersistedPlayerProfile) {
        viewModelScope.launch {
            prefsRepo.saveProfile(transform(profile.value))
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
