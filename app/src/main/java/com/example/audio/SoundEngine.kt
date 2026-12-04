package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import com.example.model.AudioSettings
import kotlinx.coroutines.*
import java.io.File
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

enum class SoundChannel { WEAPONS, FOOTSTEPS, ENVIRONMENT, VEHICLES, NOTIFICATIONS, MUSIC, AMBIENT, UI }

class SoundEngine(context: Context? = null) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    @Volatile
    private var settings = AudioSettings()
    private val cache = mutableMapOf<String, ShortArray>()
    private val noiseLut: FloatArray = FloatArray(44100).also { arr ->
        val rng = java.util.Random(42L)
        for (i in arr.indices) {
            arr[i] = rng.nextFloat() * 2f - 1f
        }
    }
    private var musicJob: Job? = null
    private var ambientJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var onlineMusicFile: File? = null
    @Volatile
    private var lobbyMusicRequested: Boolean = false
    @Volatile
    private var lobbyAmbientRequested: Boolean = false
    @Volatile
    private var musicUnlockedByUser: Boolean = false
    private var surfLoopPcm: ShortArray = ShortArray(0)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        precomputeAllSounds()
        if (context != null) {
            runCatching {
                tts = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.language = Locale.US
                        ttsReady = true
                    }
                }
            }
        }
    }

    fun isMusicUnlockedByUser(): Boolean = musicUnlockedByUser

    fun unlockMusicFromUserGesture() {
        val wasLocked = !musicUnlockedByUser
        musicUnlockedByUser = true
        if (wasLocked && lobbyMusicRequested) {
            startLobbyMusic(fromUserGesture = true)
        }
        if (lobbyAmbientRequested) {
            startLobbyAmbient(fromUserGesture = true)
        }
    }

    fun setOnlineLobbyAudioFile(file: File?) {
        onlineMusicFile = file
        if (musicUnlockedByUser && lobbyMusicRequested && !settings.muteMaster && !settings.muteMusic && settings.music > 0) {
            if (mediaPlayer == null && file != null && file.exists()) {
                stopMusicInternal(keepRequestFlag = true)
                startLobbyMusic(fromUserGesture = false)
            }
        }
    }

    fun updateSettings(newSettings: AudioSettings) {
        settings = newSettings
        val shouldPlayMusic = musicUnlockedByUser && lobbyMusicRequested &&
            !settings.muteMaster && !settings.muteMusic && settings.music > 0
        if (!shouldPlayMusic) {
            stopMusicInternal(keepRequestFlag = true)
        } else {
            val vol = computeMusicGain()
            val mp = mediaPlayer
            if (mp != null) {
                runCatching { mp.setVolume(vol, vol) }
            } else if (musicJob?.isActive != true) {
                startLobbyMusic(fromUserGesture = false)
            }
        }

        val shouldPlayAmbient = musicUnlockedByUser && lobbyAmbientRequested &&
            !settings.muteMaster && !settings.muteAmbient && settings.ambient > 0
        if (!shouldPlayAmbient) {
            stopAmbientInternal(keepRequestFlag = true)
        } else if (ambientJob?.isActive != true) {
            startLobbyAmbient(fromUserGesture = false)
        }
    }

    private fun computeMusicGain(): Float {
        if (settings.muteMaster || settings.muteMusic) return 0f
        return ((settings.master / 100f) * (settings.music / 100f) * 0.45f).coerceIn(0f, 1f)
    }

    private fun computeAmbientGain(): Float {
        if (settings.muteMaster || settings.muteAmbient) return 0f
        return ((settings.master / 100f) * (settings.ambient / 100f) * 0.36f).coerceIn(0f, 1f)
    }

    fun startLobbyMusic(fromUserGesture: Boolean = false) {
        lobbyMusicRequested = true
        if (fromUserGesture) {
            musicUnlockedByUser = true
        }
        if (!musicUnlockedByUser) return
        if (settings.muteMaster || settings.muteMusic || settings.music <= 0) {
            stopMusicInternal(keepRequestFlag = true)
            return
        }
        if (mediaPlayer != null || musicJob?.isActive == true) return

        val cachedFile = onlineMusicFile
        if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 4096) {
            val started = runCatching {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(cachedFile.absolutePath)
                mp.isLooping = true
                val g = computeMusicGain()
                mp.setVolume(g, g)
                mp.prepare()
                mp.start()
                mediaPlayer = mp
                true
            }.getOrDefault(false)
            if (started) return
        }

        musicJob = scope.launch {
            val track = generateSynthLoop()
            val bufSize = track.size * 2
            val audioTrack = runCatching {
                AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    bufSize.coerceAtLeast(4096),
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
            }.getOrNull() ?: return@launch

            runCatching { audioTrack.play() }
            while (isActive) {
                val vol = computeMusicGain()
                if (vol > 0.01f) {
                    val scaled = ShortArray(track.size) { i ->
                        (track[i] * vol).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    runCatching { audioTrack.write(scaled, 0, scaled.size) }
                } else {
                    delay(200)
                }
            }
            runCatching {
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }

    fun startLobbyAmbient(fromUserGesture: Boolean = false) {
        lobbyAmbientRequested = true
        if (fromUserGesture) {
            musicUnlockedByUser = true
        }
        if (!musicUnlockedByUser) return
        if (settings.muteMaster || settings.muteAmbient || settings.ambient <= 0) {
            stopAmbientInternal(keepRequestFlag = true)
            return
        }
        if (ambientJob?.isActive == true || surfLoopPcm.isEmpty()) return

        ambientJob = scope.launch {
            val track = surfLoopPcm
            val audioTrack = runCatching {
                AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    (track.size * 2).coerceAtLeast(4096),
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
            }.getOrNull() ?: return@launch

            runCatching { audioTrack.play() }
            while (isActive) {
                val vol = computeAmbientGain()
                if (vol > 0.01f) {
                    val scaled = ShortArray(track.size) { i ->
                        (track[i] * vol).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    runCatching { audioTrack.write(scaled, 0, scaled.size) }
                } else {
                    delay(220)
                }
            }
            runCatching {
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }

    fun stopAmbientSurf() {
        stopAmbientInternal(keepRequestFlag = false)
    }

    fun stopMusic() {
        stopMusicInternal(keepRequestFlag = false)
        stopAmbientInternal(keepRequestFlag = false)
    }

    private fun stopMusicInternal(keepRequestFlag: Boolean) {
        if (!keepRequestFlag) lobbyMusicRequested = false
        musicJob?.cancel()
        musicJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    private fun stopAmbientInternal(keepRequestFlag: Boolean) {
        if (!keepRequestFlag) lobbyAmbientRequested = false
        ambientJob?.cancel()
        ambientJob = null
    }

    fun speakHeroLine(line: String) {
        if (!ttsReady || settings.muteMaster || settings.muteVoiceChat || settings.voiceChat <= 5) return
        runCatching {
            tts?.setSpeechRate(1.05f)
            tts?.setPitch(0.95f)
            tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "hero_voice")
        }
    }

    fun playWeaponFire(weaponId: String, suppressed: Boolean = false) =
        playCached(if (suppressed) "sup_$weaponId" else "fire_$weaponId", SoundChannel.WEAPONS)
    fun playWeaponReload(weaponId: String) = playCached("reload_$weaponId", SoundChannel.WEAPONS)
    fun playScopeToggle(weaponId: String) = playCached("scope_$weaponId", SoundChannel.WEAPONS)
    fun playFootstep() = playCached("footstep", SoundChannel.FOOTSTEPS)
    fun playJump() = playCached("jump", SoundChannel.FOOTSTEPS)
    fun playSlideWhoosh() = playCached("slide_whoosh", SoundChannel.FOOTSTEPS)
    fun playShellDrop() = playCached("shell_drop", SoundChannel.WEAPONS)
    fun playHitmarker(headshot: Boolean) = playCached(if (headshot) "headshot" else "hit", SoundChannel.WEAPONS)
    fun playArmorBreak() = playCached("armor_break", SoundChannel.WEAPONS)
    fun playCashPickup() = playCached("cash_pickup", SoundChannel.NOTIFICATIONS)
    fun playBuyStation() = playCached("buy_station", SoundChannel.NOTIFICATIONS)
    fun playDoorSwing() = playCached("door_swing", SoundChannel.ENVIRONMENT)
    fun playWeaponInspect() = playCached("weapon_inspect", SoundChannel.WEAPONS)
    fun playGlooWall() = playCached("gloo", SoundChannel.ENVIRONMENT)
    fun playMedkit() = playCached("medkit", SoundChannel.NOTIFICATIONS)
    fun playHeroSkill() = playCached("skill", SoundChannel.NOTIFICATIONS)
    fun playUiClick() = playCached("ui_click", SoundChannel.UI)
    fun playRewardClaim() = playCached("reward", SoundChannel.NOTIFICATIONS)
    fun playVehicleEngine(boost: Boolean) = playCached(if (boost) "nitro" else "engine", SoundChannel.VEHICLES)
    fun playTestSound() = playCached("test_chime", SoundChannel.NOTIFICATIONS)
    fun playExplosion() = playCached("explosion", SoundChannel.WEAPONS)
    fun playSmoke() = playCached("smoke", SoundChannel.ENVIRONMENT)
    fun playFlash() = playCached("flash", SoundChannel.WEAPONS)
    fun playParachuteOpen() = playCached("parachute", SoundChannel.ENVIRONMENT)
    fun playRevive() = playCached("revive", SoundChannel.NOTIFICATIONS)
    fun playWheelSelect() = playCached("wheel_select", SoundChannel.UI)
    fun playThunder() = playCached("thunder", SoundChannel.ENVIRONMENT)

    private fun playCached(key: String, channel: SoundChannel) {
        if (settings.muteMaster) return
        val chVol = when (channel) {
            SoundChannel.WEAPONS -> settings.weapons
            SoundChannel.FOOTSTEPS -> settings.footsteps
            SoundChannel.ENVIRONMENT -> settings.environment
            SoundChannel.VEHICLES -> settings.vehicles
            SoundChannel.NOTIFICATIONS -> settings.notifications
            SoundChannel.MUSIC -> settings.music
            SoundChannel.AMBIENT -> if (settings.muteAmbient) 0 else settings.ambient
            SoundChannel.UI -> settings.uiVolume
        }
        val gain = (settings.master / 100f) * (chVol / 100f)
        if (gain <= 0.01f) return
        val pcm = cache[key] ?: return

        scope.launch {
            runCatching {
                val track = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    (pcm.size * 2).coerceAtLeast(2048),
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                val scaled = ShortArray(pcm.size) { i ->
                    (pcm[i] * gain).toInt().coerceIn(-32767, 32767).toShort()
                }
                track.write(scaled, 0, scaled.size)
                track.play()
                delay((pcm.size * 1000L) / sampleRate + 60L)
                track.stop()
                track.release()
            }
        }
    }

    private fun precomputeAllSounds() {
        cache["fire_ak47"] = synthGunshot(durationSec = 0.16f, baseFreq = 160f, crackFreq = 950f, decay = 18f)
        cache["fire_m4a1"] = synthGunshot(durationSec = 0.13f, baseFreq = 220f, crackFreq = 1350f, decay = 24f)
        cache["fire_mp40"] = synthGunshot(durationSec = 0.09f, baseFreq = 320f, crackFreq = 1700f, decay = 32f)
        cache["fire_m1887"] = synthGunshot(durationSec = 0.28f, baseFreq = 95f, crackFreq = 620f, decay = 10f)
        cache["fire_awm"] = synthGunshot(durationSec = 0.36f, baseFreq = 75f, crackFreq = 1450f, decay = 7.5f)
        cache["fire_rpg7"] = synthGunshot(durationSec = 0.42f, baseFreq = 58f, crackFreq = 420f, decay = 6.5f, noiseMix = 0.82f)
        cache["fire_katana"] = synthSweep(0.14f, 1600f, 420f, 0.52f)

        cache["sup_ak47"] = synthGunshot(durationSec = 0.09f, baseFreq = 310f, crackFreq = 2400f, decay = 42f, noiseMix = 0.28f)
        cache["sup_m4a1"] = synthGunshot(durationSec = 0.08f, baseFreq = 350f, crackFreq = 2600f, decay = 46f, noiseMix = 0.24f)
        cache["sup_mp40"] = synthGunshot(durationSec = 0.06f, baseFreq = 440f, crackFreq = 2900f, decay = 54f, noiseMix = 0.20f)
        cache["sup_m1887"] = synthGunshot(durationSec = 0.14f, baseFreq = 210f, crackFreq = 1600f, decay = 28f, noiseMix = 0.35f)
        cache["sup_awm"] = synthGunshot(durationSec = 0.15f, baseFreq = 185f, crackFreq = 2800f, decay = 24f, noiseMix = 0.26f)
        cache["sup_rpg7"] = synthGunshot(durationSec = 0.30f, baseFreq = 90f, crackFreq = 550f, decay = 10f, noiseMix = 0.65f)
        cache["sup_katana"] = synthSweep(0.14f, 1600f, 420f, 0.52f)

        cache["reload_ak47"] = synthMechanicalClick(0.24f, 420f, 680f)
        cache["reload_m4a1"] = synthMechanicalClick(0.22f, 520f, 820f)
        cache["reload_mp40"] = synthMechanicalClick(0.18f, 660f, 940f)
        cache["reload_m1887"] = synthMechanicalClick(0.30f, 260f, 440f)
        cache["reload_awm"] = synthMechanicalClick(0.34f, 340f, 590f)
        cache["reload_rpg7"] = synthMechanicalClick(0.38f, 220f, 410f)
        cache["reload_katana"] = synthTone(0.08f, 1800f, 0.30f)

        cache["scope_ak47"] = synthTone(0.06f, 1100f, 0.35f)
        cache["scope_m4a1"] = synthTone(0.06f, 1280f, 0.35f)
        cache["scope_mp40"] = synthTone(0.05f, 1420f, 0.30f)
        cache["scope_m1887"] = synthTone(0.06f, 900f, 0.35f)
        cache["scope_awm"] = synthTone(0.08f, 1650f, 0.42f)
        cache["scope_rpg7"] = synthTone(0.07f, 820f, 0.38f)
        cache["scope_katana"] = synthTone(0.06f, 1950f, 0.32f)
        cache["wheel_select"] = synthChord(0.10f, floatArrayOf(740f, 1108.73f), 0.38f)

        cache["footstep"] = synthGunshot(0.07f, 110f, 260f, 35f, noiseMix = 0.4f)
        cache["jump"] = synthSweep(0.12f, 240f, 480f, 0.45f)
        cache["slide_whoosh"] = synthGunshot(0.26f, 120f, 680f, 9f, noiseMix = 0.78f)
        cache["shell_drop"] = synthTone(0.045f, 3450f, 0.25f)
        cache["hit"] = synthTone(0.05f, 1950f, 0.55f)
        cache["headshot"] = synthSweep(0.12f, 2200f, 3100f, 0.70f)
        cache["armor_break"] = synthGunshot(0.18f, 1400f, 3600f, 16f, noiseMix = 0.55f)
        cache["cash_pickup"] = synthChord(0.18f, floatArrayOf(880f, 1318.5f), 0.48f)
        cache["buy_station"] = synthChord(0.32f, floatArrayOf(587.33f, 880f, 1174.66f), 0.58f)
        cache["door_swing"] = synthSweep(0.16f, 180f, 110f, 0.48f)
        cache["weapon_inspect"] = synthMechanicalClick(0.20f, 780f, 1150f)
        cache["gloo"] = synthSweep(0.26f, 700f, 190f, 0.60f)
        cache["medkit"] = synthChord(0.35f, floatArrayOf(523.25f, 659.25f, 783.99f), 0.5f)
        cache["skill"] = synthSweep(0.32f, 320f, 1180f, 0.65f)
        cache["ui_click"] = synthTone(0.04f, 980f, 0.35f)
        cache["reward"] = synthChord(0.45f, floatArrayOf(587.3f, 739.99f, 880f, 1174.6f), 0.55f)
        cache["test_chime"] = synthChord(0.38f, floatArrayOf(523.25f, 659.25f, 1046.5f), 0.65f)
        cache["engine"] = synthEnginePulse(0.22f, 85f, 0.42f)
        cache["nitro"] = synthEnginePulse(0.26f, 145f, 0.58f)
        cache["explosion"] = synthGunshot(0.55f, 52f, 340f, 5.2f, noiseMix = 0.85f)
        cache["smoke"] = synthGunshot(0.45f, 95f, 1800f, 6.0f, noiseMix = 0.90f)
        cache["flash"] = synthSweep(0.38f, 2900f, 1800f, 0.72f)
        cache["parachute"] = synthSweep(0.28f, 160f, 520f, 0.55f)
        cache["revive"] = synthChord(0.48f, floatArrayOf(440f, 554.37f, 659.25f, 880f), 0.60f)
        cache["thunder"] = synthThunder()
        surfLoopPcm = synthSurfLoop()
    }

    private fun synthThunder(): ShortArray {
        val len = (sampleRate * 1.4f).toInt()
        var lp = 0f
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 2.1f) * min(1f, t * 28f)
            val raw = noiseLut[i % noiseLut.size]
            lp = lp * 0.94f + raw * 0.06f
            val sub = sin(2f * PI.toFloat() * 44f * t) * 0.35f
            val sample = (lp * 2.2f + raw * 0.16f * exp(-t * 14f) + sub) * env * 0.88f
            (sample * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSurfLoop(): ShortArray {
        val durSec = 4.0f
        val len = (sampleRate * durSec).toInt()
        var lp = 0f
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val swell = 0.42f + 0.58f * (0.5f - 0.5f * cos(2f * PI.toFloat() * 0.25f * t))
            val raw = noiseLut[(i * 3) % noiseLut.size]
            lp = lp * 0.90f + raw * 0.10f
            val foam = noiseLut[(i + 7919) % noiseLut.size] * 0.12f * swell
            val sample = (lp * 0.95f * swell + foam).coerceIn(-0.85f, 0.85f)
            (sample * 32767f).toInt().toShort()
        }
    }

    private fun synthGunshot(
        durationSec: Float,
        baseFreq: Float,
        crackFreq: Float,
        decay: Float,
        noiseMix: Float = 0.68f
    ): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val body = sin(2f * PI.toFloat() * baseFreq * exp(-t * 6f) * t)
            val crack = sin(2f * PI.toFloat() * crackFreq * t) * exp(-t * decay * 1.8f)
            val noise = noiseLut[i % noiseLut.size] * noiseMix
            val sample = (body * 0.55f + crack * 0.35f + noise) * env * 0.85f
            out[i] = (sample * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMechanicalClick(durationSec: Float, f1: Float, f2: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val out = ShortArray(len)
        val half = len / 2
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val localT = if (i < half) t else (i - half).toFloat() / sampleRate
            val freq = if (i < half) f1 else f2
            val env = exp(-localT * 32f)
            val s = sin(2f * PI.toFloat() * freq * localT) * env * 0.55f
            out[i] = (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthTone(durationSec: Float, freq: Float, amp: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 28f)
            val s = sin(2f * PI.toFloat() * freq * t) * env * amp
            (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSweep(durationSec: Float, fStart: Float, fEnd: Float, amp: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        var phase = 0f
        return ShortArray(len) { i ->
            val u = i.toFloat() / len
            val f = fStart + (fEnd - fStart) * u
            phase += 2f * PI.toFloat() * f / sampleRate
            val env = (1f - u) * min(1f, u * 12f)
            val s = sin(phase) * env * amp
            (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthChord(durationSec: Float, freqs: FloatArray, amp: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 5.5f) * min(1f, t * 40f)
            var sum = 0f
            for (f in freqs) sum += sin(2f * PI.toFloat() * f * t)
            val s = (sum / freqs.size) * env * amp
            (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthEnginePulse(durationSec: Float, baseFreq: Float, amp: Float): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val saw = ((t * baseFreq) % 1f) * 2f - 1f
            val sub = sin(2f * PI.toFloat() * (baseFreq * 0.5f) * t)
            val s = (saw * 0.45f + sub * 0.55f) * amp
            (s * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    // 4-Bar 128 BPM Esports Electronic Anthem seamless loop backup
    private fun generateSynthLoop(): ShortArray {
        val bpm = 128f
        val beatSec = 60f / bpm
        val beats = 16
        val loopSec = beatSec * beats
        val len = (sampleRate * loopSec).toInt()
        val bassRoots = floatArrayOf(
            98.00f, 98.00f, 116.54f, 130.81f, // Bar 1: G2 - Bb2 - C3
            98.00f, 98.00f, 146.83f, 130.81f, // Bar 2: G2 - D3 - C3
            87.31f, 87.31f, 116.54f, 130.81f, // Bar 3: F2 - Bb2 - C3
            98.00f, 116.54f, 146.83f, 155.56f // Bar 4: G2 - Bb2 - D3 - Eb3
        )
        val leadMelody = floatArrayOf(
            392.00f, 466.16f, 523.25f, 587.33f,
            392.00f, 587.33f, 622.25f, 523.25f,
            349.23f, 466.16f, 523.25f, 587.33f,
            783.99f, 698.46f, 587.33f, 523.25f
        )
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val beatIdx = ((t / beatSec).toInt()).coerceIn(0, beats - 1)
            val local = (t % beatSec) / beatSec
            val halfBeat = (t % (beatSec * 0.5f)) / (beatSec * 0.5f)

            val kickFreq = 48f + 115f * exp(-local * 26f)
            val kick = sin(2f * PI.toFloat() * kickFreq * local * beatSec) * exp(-local * 11f) * 0.42f

            val hatEnv = if (local > 0.45f) exp(-(local - 0.45f) * 34f) else 0f
            val hat = noiseLut[(i * 5) % noiseLut.size] * hatEnv * 0.14f

            val root = bassRoots[beatIdx]
            val sidechain = min(1f, local * 4.5f)
            val bassSaw = (((t * root) % 1f) * 2f - 1f) * 0.20f + sin(2f * PI.toFloat() * root * t) * 0.25f
            val bass = bassSaw * sidechain

            val leadF = leadMelody[beatIdx]
            val lead = (sin(2f * PI.toFloat() * leadF * t) + 0.35f * sin(4f * PI.toFloat() * leadF * t)) *
                exp(-local * 2.4f) * 0.18f
            val arp = sin(2f * PI.toFloat() * (root * 4f) * t) * exp(-halfBeat * 7f) * 0.12f

            val sample = (kick + hat + bass + lead + arp).coerceIn(-0.92f, 0.92f)
            (sample * 32767f).toInt().toShort()
        }
    }

    fun dispose() = release()

    fun release() {
        stopMusic()
        scope.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
    }
}
