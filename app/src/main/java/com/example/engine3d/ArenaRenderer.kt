package com.example.engine3d

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Debug
import android.os.Handler
import android.os.Looper
import com.example.data.GlbAnimationMixer
import com.example.data.GlbParser
import com.example.data.ParsedGlbMesh
import com.example.model.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

enum class RenderSceneMode {
    LOADING_FLYTHROUGH,
    LOBBY_SHOWCASE,
    GAMEPLAY
}

data class RenderPerfStats(
    val fps: Int = 60,
    val drawCalls: Int = 0,
    val triangles: Int = 0,
    val geometries: Int = 0,
    val textures: Int = 0,
    val glRenderer: String = "",
    val javaHeapMb: Int = 0,
    val nativeHeapMb: Int = 0
)

class WeatherTransitionState {
    var fogMult: Float = 1.0f
        private set
    var rainWeight: Float = 0.0f
        private set
    var wetness: Float = 0.0f
        private set

    fun step(target: WeatherPreset, dt: Float) {
        val stepFrac = (dt / 4.0f).coerceIn(0f, 1f)
        val tFog = when (target) {
            WeatherPreset.CLEAR -> 1.0f
            WeatherPreset.RAIN -> 1.35f
            WeatherPreset.FOG -> 2.0f
            WeatherPreset.STORM -> 4.0f
        }
        val tRain = when (target) {
            WeatherPreset.CLEAR, WeatherPreset.FOG -> 0.0f
            WeatherPreset.RAIN, WeatherPreset.STORM -> 1.0f
        }
        val tWet = when (target) {
            WeatherPreset.CLEAR -> 0.0f
            WeatherPreset.FOG -> 0.35f
            WeatherPreset.RAIN, WeatherPreset.STORM -> 1.0f
        }
        fogMult = approach(fogMult, tFog, 3.0f * stepFrac)
        rainWeight = approach(rainWeight, tRain, 1.0f * stepFrac)
        wetness = approach(wetness, tWet, 1.0f * stepFrac)
    }

    private fun approach(cur: Float, target: Float, maxDelta: Float): Float {
        val diff = target - cur
        return if (abs(diff) <= maxDelta) target else cur + sign(diff) * maxDelta
    }
}

class ArenaRenderer(
    private val glbProvider: (String) -> ParsedGlbMesh? = { null },
    private val onHudSnapshot: (HudGameSnapshot) -> Unit,
    private val onPerfStats: (RenderPerfStats) -> Unit = {},
    private val onIntroStateChanged: (Boolean) -> Unit = {},
    private val onThunderStrike: () -> Unit = {},
    private val onAutoDowngradeQuality: () -> Unit = {}
) : GLSurfaceView.Renderer {

    private lateinit var shader: ArenaShaderProgram
    private lateinit var meshes: ProceduralMeshLibrary
    private lateinit var rainMesh: GpuDynamicLineMesh
    private val gpuGlbCache = mutableMapOf<String, GpuGlbModel>()
    private val skinUploadFlat = FloatArray(96 * 16)
    private val rainCoords = FloatArray(15000 * 6)
    private val weatherState = WeatherTransitionState()
    private val weatherRng = java.util.Random(77L)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile var sceneMode: RenderSceneMode = RenderSceneMode.LOADING_FLYTHROUGH
    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var showcaseHero: HeroDefinition = GameCatalogs.heroes[0]
    @Volatile var showcaseWeapon: WeaponDefinition = GameCatalogs.weapons[0]
    @Volatile var showcaseVehicle: VehicleDefinition = GameCatalogs.vehicles[0]
    @Volatile var showcasePet: PetDefinition = GameCatalogs.pets[0]
    @Volatile var showcaseMapId: IslandMapId = IslandMapId.DRAGON_ISLAND
    @Volatile var showcaseOrbitYaw: Float = 18f
    @Volatile var showcaseEmoteTrigger: Long = 0L
    @Volatile var equippedSkins: Map<String, String> = emptyMap()
    @Volatile var gunsmithLoadouts: Map<String, WeaponGunsmithLoadout> = emptyMap()
    @Volatile var perfStats: RenderPerfStats = RenderPerfStats()
        private set
    @Volatile var isIntroPlaying: Boolean = false
        private set

    @Volatile var activeSimulation: GameSimulation? = null
    private var flythroughWorld: MapWorld = WorldMapBuilder.build(IslandMapId.DRAGON_ISLAND)
    private val lobbyAnimator = CharacterAnimator()

    // Independent per-instance GLB animation mixers
    private val lobbyHeroMixer = GlbAnimationMixer()
    private val lobbyPetMixer = GlbAnimationMixer()
    private val playerGlbMixer = GlbAnimationMixer()
    private val allyGlbMixer = GlbAnimationMixer()
    private val playerPetMixer = GlbAnimationMixer()
    private val botGlbMixers = mutableMapOf<String, GlbAnimationMixer>()
    private var lastSimIdentity: GameSimulation? = null

    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private val quatMat = FloatArray(16)

    private var aspect = 1.77f
    private var viewportW = 1
    private var viewportH = 1
    private var lastFrameNs = System.nanoTime()
    private var totalTime = 0f
    private var hudEmitAccum = 0f
    private var perfEmitAccum = 0f
    private var perfFrames = 0
    private var frameDrawCalls = 0
    private var frameTriangles = 0
    private var glRendererName = "GLES3"
    private var introElapsedSec = 0f
    private var introStartYaw = -36f
    private var lightningFlashTimer = 0f
    private var nextLightningTimer = 6.5f
    private var pendingThunderDelay = -1f
    private var lowFpsDuration = 0f
    private var downgradeCooldown = 0f
    @Volatile private var pendingScreenshotCallback: ((Bitmap?) -> Unit)? = null
    private var lastEmoteTriggerSeen = 0L
    private var lobbyEmoteTimer = 0f
    private var glResourcesReady = false

    fun triggerLobbyIntro(reduceMotion: Boolean = settings.accessibility.reduceMotion) {
        if (reduceMotion) {
            if (isIntroPlaying) {
                isIntroPlaying = false
                mainHandler.post { onIntroStateChanged(false) }
            }
            return
        }
        introElapsedSec = 0f
        introStartYaw = -40f
        isIntroPlaying = true
        mainHandler.post { onIntroStateChanged(true) }
    }

    fun skipLobbyIntro() {
        if (isIntroPlaying) {
            isIntroPlaying = false
            mainHandler.post { onIntroStateChanged(false) }
        }
    }

    fun requestScreenshot(onReady: (Bitmap?) -> Unit) {
        pendingScreenshotCallback = onReady
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        if (glResourcesReady) {
            disposeGlResources()
        }
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        glRendererName = GLES30.glGetString(GLES30.GL_RENDERER) ?: "GLES3"
        shader = ArenaShaderProgram()
        meshes = ProceduralMeshLibrary()
        rainMesh = GpuDynamicLineMesh(15000)
        gpuGlbCache.clear()
        glResourcesReady = true
    }

    fun disposeGlResources() {
        if (!glResourcesReady) return
        gpuGlbCache.values.forEach { it.dispose() }
        gpuGlbCache.clear()
        if (::rainMesh.isInitialized) {
            rainMesh.dispose()
        }
        if (::meshes.isInitialized) {
            meshes.dispose()
        }
        if (::shader.isInitialized) {
            shader.dispose()
        }
        glResourcesReady = false
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        aspect = viewportW.toFloat() / viewportH.toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        totalTime += dt
        frameDrawCalls = 0
        frameTriangles = 0

        weatherState.step(settings.graphics.weather, dt)
        if (lightningFlashTimer > 0f) {
            lightningFlashTimer = max(0f, lightningFlashTimer - dt)
        }
        if (pendingThunderDelay > 0f) {
            pendingThunderDelay -= dt
            if (pendingThunderDelay <= 0f) {
                pendingThunderDelay = -1f
                mainHandler.post { onThunderStrike() }
            }
        }
        if (settings.graphics.weather == WeatherPreset.STORM && weatherState.rainWeight > 0.35f) {
            nextLightningTimer -= dt
            if (nextLightningTimer <= 0f) {
                lightningFlashTimer = 0.22f
                pendingThunderDelay = 0.8f + weatherRng.nextFloat() * 2.2f
                nextLightningTimer = 7.0f + weatherRng.nextFloat() * 8.0f
            }
        } else {
            nextLightningTimer = 5.5f
        }

        val cap = settings.graphics.fpsCap.coerceIn(30, 90)
        val targetFrameMs = 1000L / cap

        when (sceneMode) {
            RenderSceneMode.LOADING_FLYTHROUGH -> drawFlythrough(dt)
            RenderSceneMode.LOBBY_SHOWCASE -> drawLobbyShowcase(dt)
            RenderSceneMode.GAMEPLAY -> drawGameplay(dt)
        }

        val screenshotCb = pendingScreenshotCallback
        if (screenshotCb != null) {
            pendingScreenshotCallback = null
            val bmp = captureCurrentFramebuffer()
            mainHandler.post { screenshotCb(bmp) }
        }

        perfFrames++
        perfEmitAccum += dt
        if (downgradeCooldown > 0f) downgradeCooldown = max(0f, downgradeCooldown - dt)
        if (perfEmitAccum >= 0.5f) {
            val measuredFps = (perfFrames / perfEmitAccum).roundToInt().coerceIn(1, 120)
            if (measuredFps < 28 && sceneMode != RenderSceneMode.LOADING_FLYTHROUGH) {
                lowFpsDuration += perfEmitAccum
                if (lowFpsDuration >= 5.0f && settings.graphics.quality != GraphicsQuality.VERY_LOW && downgradeCooldown <= 0f) {
                    lowFpsDuration = 0f
                    downgradeCooldown = 10.0f
                    mainHandler.post { onAutoDowngradeQuality() }
                }
            } else {
                lowFpsDuration = 0f
            }
            val rt = Runtime.getRuntime()
            val javaMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt()
            val nativeMb = (Debug.getNativeHeapAllocatedSize() / (1024L * 1024L)).toInt()
            val geomCount = gpuGlbCache.values.sumOf { it.primitives.size } + 15
            val texCount = gpuGlbCache.values.sumOf { it.uploadedTextureCount }
            val stats = RenderPerfStats(
                fps = measuredFps,
                drawCalls = frameDrawCalls,
                triangles = frameTriangles,
                geometries = geomCount,
                textures = texCount,
                glRenderer = glRendererName,
                javaHeapMb = javaMb,
                nativeHeapMb = nativeMb
            )
            perfStats = stats
            mainHandler.post { onPerfStats(stats) }
            perfEmitAccum = 0f
            perfFrames = 0
        }

        val elapsedMs = (System.nanoTime() - nowNs) / 1_000_000L
        if (elapsedMs < targetFrameMs - 2L) {
            runCatching { Thread.sleep((targetFrameMs - elapsedMs - 1L).coerceAtMost(28L)) }
        }
    }

    private fun captureCurrentFramebuffer(): Bitmap? = runCatching {
        val w = viewportW.coerceAtLeast(1)
        val h = viewportH.coerceAtLeast(1)
        val buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        GLES30.glFinish()
        GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        val raw = IntArray(w * h)
        buf.asIntBuffer().get(raw)
        val flipped = IntArray(w * h)
        for (y in 0 until h) {
            val srcRow = y * w
            val dstRow = (h - 1 - y) * w
            for (x in 0 until w) {
                val rgba = raw[srcRow + x]
                // GL_RGBA bytes in native little-endian int -> ABGR, convert to ARGB_8888
                val r = rgba and 0xFF
                val g = (rgba ushr 8) and 0xFF
                val b = (rgba ushr 16) and 0xFF
                val a = (rgba ushr 24) and 0xFF
                flipped[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        Bitmap.createBitmap(flipped, w, h, Bitmap.Config.ARGB_8888)
    }.getOrNull()

    private fun getOrUploadGlb(id: String): GpuGlbModel? {
        gpuGlbCache[id]?.let { return it }
        val parsed = glbProvider(id) ?: return null
        if (!parsed.isRenderable) return null
        val maxTex = when (settings.graphics.quality) {
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 1024
            else -> 512
        }
        val uploaded = runCatching { GpuGlbModel(parsed, maxTextureDim = maxTex) }.getOrNull() ?: return null
        if (uploaded.primitives.isEmpty()) return null
        gpuGlbCache[id] = uploaded
        return uploaded
    }

    private fun resolveHeroGlb(heroId: String): Pair<String, GpuGlbModel>? {
        val preferred = when (heroId) {
            "titan", "volt", "aurex" -> listOf("hero_robot", "hero_xbot", "hero_soldier")
            "reaper", "shadow", "frost", "phantom" -> listOf("hero_soldier", "hero_xbot", "hero_robot")
            else -> listOf("hero_xbot", "hero_soldier", "hero_robot")
        }
        for (key in preferred) {
            getOrUploadGlb(key)?.let { return key to it }
        }
        return null
    }

    private fun setupFrame(
        skyBottomHex: Long,
        skyTopHex: Long,
        camX: Float, camY: Float, camZ: Float,
        lookX: Float, lookY: Float, lookZ: Float,
        fovDeg: Float,
        drawSkyDome: Boolean = true,
        skyMode: Float = 3.0f,
        islandRadius: Float = 92f,
        camRollDeg: Float = 0f,
        camYawDegForRoll: Float = 0f,
        lightX: Float = 0.55f,
        lightY: Float = 0.88f,
        lightZ: Float = 0.48f,
        sunIntensity: Float = 1.0f
    ) {
        val sky = argbToRgbFloats(skyBottomHex)
        val skyTop = argbToRgbFloats(skyTopHex)
        GLES30.glClearColor(sky[0], sky[1], sky[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        GLES30.glUseProgram(shader.programId)
        val farPlane = max(settings.graphics.quality.drawDist, 280f)
        Matrix.perspectiveM(projMat, 0, fovDeg, aspect, 0.12f, farPlane)
        val rRad = Math.toRadians(camRollDeg.toDouble()).toFloat()
        val yRad = Math.toRadians(camYawDegForRoll.toDouble()).toFloat()
        val upX = cos(yRad) * sin(rRad)
        val upY = cos(rRad)
        val upZ = -sin(yRad) * sin(rRad)
        Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, upX, upY, upZ)

        val lightningBoost = if (lightningFlashTimer > 0f) (lightningFlashTimer / 0.22f) * 1.15f else 0f
        val effectiveSun = sunIntensity + lightningBoost
        val baseFog = if (sceneMode == RenderSceneMode.LOBBY_SHOWCASE) 0.0014f else 0.0011f

        GLES30.glUniform3f(shader.uLightDirLoc, lightX, lightY, lightZ)
        GLES30.glUniform3f(shader.uCamPosLoc, camX, camY, camZ)
        GLES30.glUniform3f(shader.uFogColorLoc, sky[0], sky[1], sky[2])
        GLES30.glUniform3f(shader.uSkyTopColorLoc, skyTop[0], skyTop[1], skyTop[2])
        GLES30.glUniform1f(shader.uFogDensityLoc, baseFog * weatherState.fogMult)
        GLES30.glUniform1f(shader.uTimeLoc, totalTime)
        GLES30.glUniform1f(shader.uLightingEnabledLoc, if (settings.graphics.lighting) 1.0f else 0.0f)
        GLES30.glUniform1f(shader.uUseSkinningLoc, 0f)
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)
        GLES30.glUniform1f(shader.uRimStrengthLoc, 0.26f)
        GLES30.glUniform1f(shader.uIslandRadiusLoc, islandRadius)
        GLES30.glUniform1f(shader.uHasTextureLoc, 0f)
        GLES30.glUniform1f(shader.uWetnessLoc, weatherState.wetness)
        GLES30.glUniform1f(shader.uSunIntensityLoc, effectiveSun)

        if (drawSkyDome) {
            GLES30.glDepthMask(false)
            GLES30.glUniform1f(shader.uSurfaceModeLoc, skyMode)
            drawMesh(meshes.skyDome, camX, camY - 8f, camZ, 175f, 155f, 175f, 0f, skyTopHex)
            GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)
            GLES30.glDepthMask(true)
        }
    }

    private fun drawFlythrough(dt: Float) {
        val angle = totalTime * 0.28f
        val camX = cos(angle) * 42f
        val camZ = sin(angle) * 42f
        val camY = 16.5f + sin(totalTime * 0.6f) * 2.5f
        setupFrame(
            skyBottomHex = 0xFF1A2B5E,
            skyTopHex = 0xFF0A1436,
            camX = camX, camY = camY, camZ = camZ,
            lookX = 0f, lookY = 3.2f, lookZ = 0f,
            fovDeg = 58f,
            drawSkyDome = true,
            skyMode = 4.0f
        )
        renderWorld(flythroughWorld)
        drawDropship(sin(totalTime * 0.4f) * 24f, 24f, cos(totalTime * 0.4f) * 18f, (totalTime * 22f) % 360f)
    }

    private fun drawLobbyShowcase(dt: Float) {
        if (showcaseEmoteTrigger != lastEmoteTriggerSeen) {
            lastEmoteTriggerSeen = showcaseEmoteTrigger
            lobbyEmoteTimer = 2.6f
        }
        if (lobbyEmoteTimer > 0f) lobbyEmoteTimer = max(0f, lobbyEmoteTimer - dt)

        val tod = settings.graphics.timeOfDay
        var orbitDist = 4.65f
        var camY = 1.78f
        var activeYaw = showcaseOrbitYaw
        if (isIntroPlaying) {
            if (settings.accessibility.reduceMotion) {
                isIntroPlaying = false
                mainHandler.post { onIntroStateChanged(false) }
            } else {
                introElapsedSec += dt
                val rawT = (introElapsedSec / 3.6f).coerceIn(0f, 1f)
                val eased = 1f - (1f - rawT).pow(3)
                orbitDist = 9.8f + (4.65f - 9.8f) * eased
                camY = 4.15f + (1.78f - 4.15f) * eased
                activeYaw = introStartYaw + (showcaseOrbitYaw - introStartYaw) * eased
                if (rawT >= 1f) {
                    isIntroPlaying = false
                    mainHandler.post { onIntroStateChanged(false) }
                }
            }
        }
        val yawRad = Math.toRadians(activeYaw.toDouble()).toFloat()
        val camX = sin(yawRad) * orbitDist
        val camZ = cos(yawRad) * orbitDist
        setupFrame(
            skyBottomHex = tod.skyBottomHex,
            skyTopHex = tod.skyTopHex,
            camX = camX, camY = camY, camZ = camZ,
            lookX = 0.10f, lookY = 0.98f, lookZ = -0.25f,
            fovDeg = 46f,
            drawSkyDome = true,
            skyMode = 4.0f,
            islandRadius = 7.4f,
            lightX = tod.lightX,
            lightY = tod.lightY,
            lightZ = tod.lightZ,
            sunIntensity = tod.sunIntensity
        )

        // Open Animated Coastal Ocean Surrounding the Helipad (Mode 2: waves, sun specular & coastal foam)
        val waveAmp = if (settings.graphics.performanceMode) 0f else 0.22f
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 2.0f)
        drawMesh(
            meshes.waterGrid,
            0f, -1.55f, 0f,
            340f, 1f, 340f,
            0f, showcaseMapId.waterHex,
            emissiveHex = if (showcaseMapId == IslandMapId.VOLCANO_ISLAND) 0xFF7A1800 else 0L,
            alpha = 0.94f,
            waveAmp = waveAmp
        )
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)

        // Distant Coastal Headland Cliffs & Palm Silhouettes across the Bay (zero obstruction of Hero/Car)
        drawMesh(meshes.rockMesh, -28f, 1.5f, -46f, 24f, 9f, 14f, 12f, 0xFF334155)
        drawMesh(meshes.rockMesh, 30f, 1.2f, -50f, 22f, 8f, 13f, -18f, 0xFF293548)
        drawMesh(meshes.terrainDisc, -26f, -0.6f, -42f, 28f, 2.5f, 18f, 0f, showcaseMapId.groundHex)
        for (palmX in listOf(-32f, -24f, -19f, 26f, 33f)) {
            val pz = if (palmX < 0f) -43f else -46f
            drawMesh(meshes.unitCylinder, palmX, 2.6f, pz, 0.35f, 5.2f, 0.35f, 0f, 0xFF78512D)
            drawMesh(meshes.unitCone, palmX, 5.6f, pz, 2.8f, 1.3f, 2.8f, totalTime * 4f, 0xFF15803D)
        }

        // Elevated Concrete Coastal Helipad Island Foundation + Illuminated Mode 6 Landing Deck (y = 0.0f)
        drawMesh(meshes.unitCylinder, 0f, -0.85f, -0.4f, 13.6f, 1.65f, 13.6f, 0f, 0xFF1E293B)
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 6.0f)
        drawMesh(meshes.shadowDisc, 0f, 0.0f, -0.4f, 13.2f, 1f, 13.2f, 0f, 0xFF222E44)
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)

        // Perimeter Safety Beacons around Helipad Edge (radius 6.2m — low-profile so ocean horizon stays wide open)
        for (i in 0 until 8) {
            val a = (Math.PI * 2.0 * i / 8.0).toFloat()
            val bx = cos(a) * 6.2f
            val bz = -0.4f + sin(a) * 6.2f
            val col = if (i % 2 == 0) 0xFF00E5FF else 0xFFF5B82E
            drawMesh(meshes.unitCylinder, bx, 0.14f, bz, 0.24f, 0.28f, 0.24f, 0f, 0xFF334155)
            drawMesh(meshes.unitSphere, bx, 0.32f, bz, 0.18f, 0.12f, 0.18f, 0f, col, emissiveHex = col)
        }

        // Illuminated Hero Pedestal (top at y = 0.08f)
        drawMesh(meshes.unitCylinder, -0.72f, 0.03f, 0.28f, 1.9f, 0.06f, 1.9f, totalTime * 10f, 0xFF233252, emissiveHex = 0xFF0E1A36)
        drawMesh(meshes.unitCylinder, -0.72f, 0.065f, 0.28f, 1.55f, 0.02f, 1.55f, -totalTime * 18f, showcaseHero.primaryColorHex, emissiveHex = showcaseHero.primaryColorHex)

        // Soft Ground Contact Shadows under Hero & Parked Hypercar
        drawMesh(meshes.shadowDisc, -0.72f, 0.078f, 0.28f, 1.3f, 1f, 1.3f, 0f, 0xFF05070B, alpha = 0.55f)
        drawMesh(meshes.shadowDisc, 1.45f, 0.01f, -1.65f, 3.4f, 1f, 4.9f, -34f, 0xFF05070B, alpha = 0.52f)

        // Upright 1.75m Hero on center-left Helipad pedestal (100% unobstructed, facing +Z toward Lobby camera)
        val lobbyState = if (lobbyEmoteTimer > 0f) AnimState.EMOTE else AnimState.IDLE
        val pose = lobbyAnimator.update(lobbyState, 0f, dt, totalTime)
        val activeSkin = showcaseWeapon.skins.firstOrNull { it.id == equippedSkins[showcaseWeapon.id] } ?: showcaseWeapon.skins.firstOrNull()
        val activeLoadout = gunsmithLoadouts[showcaseWeapon.id] ?: WeaponGunsmithLoadout()
        drawHeroCharacter(
            hero = showcaseHero,
            animState = lobbyState,
            pose = pose,
            x = -0.72f, y = 0.08f, z = 0.28f,
            yawDeg = 166f,
            weapon = showcaseWeapon,
            alpha = 1f,
            weaponSkin = activeSkin,
            weaponLoadout = activeLoadout,
            dt = dt,
            mixer = lobbyHeroMixer
        )

        // Selected Pet beside Hero & Selected Hypercar parked cleanly on open right-rear Helipad bay
        val petY = if (showcasePet.isFlying) 0.92f + sin(totalTime * 3.5f) * 0.12f else 0.08f
        drawPet(showcasePet, 0.28f, petY, 0.62f, 162f, dt = dt, mixer = lobbyPetMixer, isLobby = true)
        drawVehicle(showcaseVehicle, 1.45f, 0.0f, -1.65f, -34f)
        renderRainStreaks(camX, camY, camZ)
    }

    private fun drawGameplay(dt: Float) {
        val sim = activeSimulation ?: return
        if (lastSimIdentity !== sim) {
            lastSimIdentity = sim
            botGlbMixers.clear()
        }
        val snap = sim.step(dt, settings)
        hudEmitAccum += dt
        if (hudEmitAccum >= 0.033f) {
            hudEmitAccum = 0f
            onHudSnapshot(snap)
        }

        val baseFov = when {
            sim.matchEnded -> 54f
            sim.dropPhase == DropPhase.IN_DROPSHIP -> 66f
            sim.scopeLevel == 1 -> 46f
            sim.scopeLevel == 2 -> 32f
            sim.scopeLevel == 4 -> 19f
            sim.scopeLevel == 8 -> 11f
            else -> 66f
        }
        val fov = baseFov + (if (sim.scopeLevel == 0) sim.fovSurge else 0f)
        val yawRad = Math.toRadians(sim.camYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(sim.camPitchDeg.toDouble()).toFloat()
        val fwdX = -sin(yawRad) * cos(pitchRad)
        val fwdY = -sin(pitchRad)
        val fwdZ = -cos(yawRad) * cos(pitchRad)
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        val headY = sim.playerY + (if (sim.isProne) 0.55f else if (sim.isCrouching || sim.isSliding) 1.08f else 1.56f)
        // True First-Person Perspective ("منظور العينين") default, toggleable to 3rd-person in Settings
        val isFirstPerson = !sim.matchEnded && sim.dropPhase == DropPhase.LANDED && sim.drivenVehicle == null &&
            (!settings.controls.thirdPersonPerspective || sim.scopeLevel >= 4)
        val camRollDeg = if (isFirstPerson) (sim.leanAmount * -8.5f + (if (sim.isSliding) 8.5f else 0f)) else 0f

        val camX: Float
        val camY: Float
        val camZ: Float
        val lookX: Float
        val lookY: Float
        val lookZ: Float

        when {
            sim.dropPhase == DropPhase.IN_DROPSHIP -> {
                val shipRad = Math.toRadians(sim.dropshipYawDeg.toDouble()).toFloat()
                val backX = sin(shipRad)
                val backZ = cos(shipRad)
                camX = sim.dropshipX + backX * 18f
                camY = sim.dropshipY + 7.2f
                camZ = sim.dropshipZ + backZ * 18f
                lookX = sim.dropshipX - backX * 14f
                lookY = sim.dropshipY - 4.5f
                lookZ = sim.dropshipZ - backZ * 14f
            }
            sim.matchEnded -> {
                val orbitRad = Math.toRadians((totalTime * 28f).toDouble()).toFloat()
                camX = sim.playerX + sin(orbitRad) * 4.5f
                camY = sim.playerY + 2.1f
                camZ = sim.playerZ + cos(orbitRad) * 4.5f
                lookX = sim.playerX
                lookY = sim.playerY + 1.05f
                lookZ = sim.playerZ
            }
            else -> {
                val camDist = when {
                    sim.dropPhase == DropPhase.FREEFALL || sim.dropPhase == DropPhase.PARACHUTING -> 6.4f
                    sim.drivenVehicle != null -> if (settings.vehicles.cameraAngleHigh) 7.8f else 6.0f
                    isFirstPerson -> 0.0f
                    sim.scopeLevel >= 1 -> 2.85f
                    else -> 4.15f
                }
                val shoulderOffset = when {
                    isFirstPerson -> sim.leanAmount * 0.42f
                    sim.drivenVehicle != null || sim.dropPhase != DropPhase.LANDED -> 0f
                    else -> 0.72f + sim.leanAmount * 0.35f
                }
                val anchorX = sim.playerX + rightX * shoulderOffset
                val anchorY = headY + (if (sim.drivenVehicle != null) 0.9f else 0f)
                val anchorZ = sim.playerZ + rightZ * shoulderOffset

                camX = anchorX - fwdX * camDist
                camY = (anchorY - fwdY * camDist).coerceAtLeast(sim.playerY + 0.50f)
                camZ = anchorZ - fwdZ * camDist
                lookX = anchorX + fwdX * 18f
                lookY = anchorY + fwdY * 18f
                lookZ = anchorZ + fwdZ * 18f
            }
        }

        setupFrame(
            skyBottomHex = sim.mapWorld.mapId.skyBottomHex,
            skyTopHex = sim.mapWorld.mapId.skyTopHex,
            camX = camX, camY = camY, camZ = camZ,
            lookX = lookX, lookY = lookY, lookZ = lookZ,
            fovDeg = fov,
            drawSkyDome = true,
            islandRadius = sim.mapWorld.islandRadius,
            camRollDeg = camRollDeg,
            camYawDegForRoll = sim.camYawDeg
        )

        renderWorld(sim.mapWorld)

        // Dropship Plane
        if (sim.dropPhase == DropPhase.IN_DROPSHIP || sim.dropshipX < 105f) {
            drawDropship(sim.dropshipX, sim.dropshipY, sim.dropshipZ, sim.dropshipYawDeg)
        }

        // Gold Airdrop Crates & Sky Beacons
        for (drop in sim.airdrops) {
            if (!drop.looted) {
                drawMesh(meshes.unitCylinder, drop.x, drop.y + 22f, drop.z, 0.36f, 44f, 0.36f, totalTime * 25f, 0xFFF5B82E, emissiveHex = 0xFFFFDA63, alpha = 0.25f)
            }
            drawMesh(meshes.unitBox, drop.x, drop.y, drop.z, 1.45f, 1.2f, 1.45f, 0f, if (drop.looted) 0xFF475569 else 0xFFF5B82E, emissiveHex = if (drop.looted) 0L else 0xFF78350F)
            drawMesh(meshes.unitCylinder, drop.x, drop.y + 0.2f, drop.z, 1.56f, 0.22f, 1.56f, 0f, 0xFF0F172A)
            if (!drop.landed) {
                drawParachute(drop.x, drop.y + 2.4f, drop.z, 0f, 0xFFF5B82E, 0xFFFFFFFF)
            }
        }

        // Gloo / Ice Walls
        for (gw in sim.glooWallList) {
            val col = if (gw.isIce) 0xFF38BDF8 else 0xFFE2E8F0
            val em = if (gw.isIce) 0xFF0284C7 else 0xFF334155
            drawMesh(meshes.unitBox, gw.x, gw.y + 1.2f, gw.z, 3.2f, 2.4f, 0.45f, gw.rotY, col, emissiveHex = em, alpha = 0.90f)
        }

        // Vehicles + contact shadows + wheel spin + nitro FX
        for (v in sim.vehicles) {
            drawMesh(meshes.shadowDisc, v.x, v.y - 0.34f, v.z, 3.6f, 1f, 5.2f, v.yawDeg, 0xFF05070B, alpha = 0.42f)
            drawVehicle(v.def, v.x, v.y, v.z, v.yawDeg, v.speed, sim.nitroActive && v.occupiedByPlayer)
        }

        // Player Hero
        if (sim.dropPhase != DropPhase.IN_DROPSHIP && !isFirstPerson && sim.drivenVehicle == null) {
            val ghostAlpha = if (sim.playerHero.id == "shadow" && sim.skillActiveTimer > 0f) 0.35f else 1.0f
            val playerPose = sim.playerAnimator.update(sim.playerAnimState, 0f, 0f, totalTime)
            if (sim.dropPhase == DropPhase.LANDED) {
                drawMesh(meshes.shadowDisc, sim.playerX, sim.playerY + 0.03f, sim.playerZ, 1.15f, 1f, 1.15f, 0f, 0xFF05070B, alpha = 0.45f)
            }
            drawHeroCharacter(
                hero = sim.playerHero,
                animState = sim.playerAnimState,
                pose = playerPose,
                x = sim.playerX, y = sim.playerY, z = sim.playerZ,
                yawDeg = sim.playerYawDeg,
                weapon = sim.currentWeapon(),
                alpha = ghostAlpha,
                backpackLevel = sim.backpackLevel,
                helmetLevel = sim.helmetLevel,
                vestLevel = sim.vestLevel,
                dt = dt,
                mixer = playerGlbMixer
            )
            if (sim.dropPhase == DropPhase.PARACHUTING) {
                drawParachute(
                    sim.playerX, sim.playerY + 2.85f, sim.playerZ,
                    sim.playerYawDeg, sim.playerParachute.primaryColorHex, sim.playerParachute.accentColorHex
                )
            }
        }

        // Pet Companion
        if (sim.dropPhase != DropPhase.IN_DROPSHIP) {
            drawPet(sim.playerPet, sim.petX, sim.petY, sim.petZ, sim.petYawDeg, dt = dt, mixer = playerPetMixer, isLobby = false)
        }

        // Squad Ally Bot
        sim.allyBot?.takeIf { it.alive }?.let { ally ->
            val allyPose = ally.animator.update(ally.animState, 0f, 0f, totalTime)
            drawMesh(meshes.shadowDisc, ally.x, ally.y + 0.03f, ally.z, 1.1f, 1f, 1.1f, 0f, 0xFF05070B, alpha = 0.40f)
            drawHeroCharacter(
                hero = ally.hero,
                animState = ally.animState,
                pose = allyPose,
                x = ally.x, y = ally.y, z = ally.z,
                yawDeg = ally.yawDeg,
                weapon = GameCatalogs.weapons[1],
                alpha = 1f,
                backpackLevel = 2, helmetLevel = 2, vestLevel = 2,
                dt = dt,
                mixer = allyGlbMixer
            )
        }

        // Enemy Bots & Decoys
        for (b in sim.bots) {
            val botPose = b.animator.update(b.animState, 0f, 0f, totalTime)
            val botAlpha = if (b.isDecoy) 0.65f else 1.0f
            val botMixer = botGlbMixers.getOrPut(b.id) { GlbAnimationMixer() }
            drawMesh(meshes.shadowDisc, b.x, b.y + 0.03f, b.z, 1.1f, 1f, 1.1f, 0f, 0xFF05070B, alpha = 0.38f)
            drawHeroCharacter(
                hero = b.hero,
                animState = b.animState,
                pose = botPose,
                x = b.x, y = b.y, z = b.z,
                yawDeg = b.yawDeg,
                weapon = GameCatalogs.weapons[1],
                alpha = botAlpha,
                dt = dt,
                mixer = botMixer
            )
        }

        // Throwable Arc & Grenades & FX
        if (sim.isAimingThrow && sim.dropPhase == DropPhase.LANDED && !sim.isKnocked) {
            for (pt in sim.computeThrowArc()) {
                drawMesh(meshes.unitSphere, pt.x, pt.y, pt.z, 0.14f, 0.14f, 0.14f, 0f, sim.activeThrowable.colorHex, emissiveHex = sim.activeThrowable.colorHex)
            }
        }
        for (p in sim.projectiles) {
            drawMesh(meshes.unitSphere, p.x, p.y, p.z, 0.24f, 0.28f, 0.24f, totalTime * 180f, p.type.colorHex, emissiveHex = p.type.colorHex)
        }
        for (ex in sim.explosions) {
            val progress = 1f - (ex.remainingSec / ex.maxSec).coerceIn(0f, 1f)
            val r = 1.2f + progress * 9.5f
            drawMesh(meshes.unitSphere, ex.x, ex.y + 0.5f, ex.z, r, r * 0.7f, r, 0f, ex.colorHex, emissiveHex = ex.colorHex, alpha = (1f - progress) * 0.58f)
        }
        for (sm in sim.smokeClouds) {
            val fade = (sm.remainingSec / 2.0f).coerceIn(0.15f, 0.72f)
            drawMesh(meshes.unitSphere, sm.x, sm.y, sm.z, 6.2f, 4.4f, 6.2f, totalTime * 12f, 0xFFCBD5E1, alpha = fade)
            drawMesh(meshes.unitSphere, sm.x + 1.4f, sm.y + 0.5f, sm.z - 1.1f, 4.4f, 3.6f, 4.4f, -totalTime * 10f, 0xFF94A3B8, alpha = fade * 0.85f)
        }

        // Hero Skill 3D VFX
        if (settings.graphics.vfx) {
            for (vfx in sim.activeVfx) {
                when (vfx.heroId) {
                    "titan" -> {
                        val r = Math.toRadians(vfx.yaw.toDouble()).toFloat()
                        drawMesh(meshes.unitBox, vfx.x - sin(r) * 1.6f, vfx.y + 1.2f, vfx.z - cos(r) * 1.6f, 2.8f, 2.2f, 0.25f, vfx.yaw, 0xFFE67E22, emissiveHex = 0xFFFFB703, alpha = 0.55f)
                    }
                    "medix" -> drawMesh(meshes.unitCylinder, vfx.x, vfx.y + 0.12f, vfx.z, 7.5f, 0.15f, 7.5f, totalTime * 40f, 0xFF00E676, emissiveHex = 0xFF00E676, alpha = 0.40f)
                    "aurex" -> drawMesh(meshes.unitSphere, vfx.x, vfx.y + 1.1f, vfx.z, 5.2f, 4.2f, 5.2f, totalTime * 30f, 0xFFF5B82E, emissiveHex = 0xFFF5B82E, alpha = 0.30f)
                    "volt" -> {
                        val expand = (1f - vfx.remainingSec / vfx.maxSec) * 14f
                        drawMesh(meshes.unitCylinder, vfx.x, vfx.y + 0.25f, vfx.z, expand, 0.25f, expand, 0f, 0xFF38BDF8, emissiveHex = 0xFFFACC15, alpha = 0.55f)
                    }
                    "reaper" -> drawMesh(meshes.unitCylinder, vfx.x, vfx.y + 1.0f, vfx.z, 2.0f, 2.2f, 2.0f, totalTime * 90f, 0xFFFF3355, emissiveHex = 0xFFFF0033, alpha = 0.28f)
                }
            }
        }

        for (t in sim.tracers) {
            drawMesh(meshes.unitSphere, t.x, t.y, t.z, 0.18f, 0.18f, 0.18f, 0f, t.colorHex, emissiveHex = t.colorHex)
        }
        // Spinning Brass Shell Casings
        for (sh in sim.shellCasings) {
            drawMesh(meshes.unitCylinder, sh.x, sh.y, sh.z, 0.03f, 0.08f, 0.03f, sh.rotDeg, 0xFFFACC15, emissiveHex = 0xFFD97706)
        }

        if (sim.gameMode != GameMode.PRACTICE) {
            drawMesh(meshes.openCylinder, sim.safeZoneCenterX, -2f, sim.safeZoneCenterZ, sim.safeZoneRadius, 36f, sim.safeZoneRadius, 0f, 0xFF00E5FF, emissiveHex = 0xFF3A86FF, alpha = 0.20f)
        }

        renderRainStreaks(camX, camY, camZ)

        // True First-Person Arms, Gloves & Gunsmith Weapon Viewmodel (drawn razor-sharp above depth buffer!)
        if (isFirstPerson && sim.scopeLevel < 4 && !sim.isKnocked) {
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            FirstPersonRenderer.drawFirstPersonViewmodel(
                sim = sim,
                totalTime = totalTime,
                camX = camX, camY = camY, camZ = camZ,
                camYawDeg = sim.camYawDeg,
                camPitchDeg = sim.camPitchDeg,
                camRollDeg = camRollDeg,
                meshes = meshes,
                drawPart = { parentMat, mesh, ox, oy, oz, sx, sy, sz, colorHex, emissiveHex, alpha ->
                    drawPart(parentMat, mesh, ox, oy, oz, sx, sy, sz, colorHex, emissiveHex, alpha)
                }
            )
        }
    }

    private fun renderRainStreaks(camX: Float, camY: Float, camZ: Float) {
        val w = weatherState.rainWeight
        val cap = settings.graphics.quality.maxRainParticles()
        if (w <= 0.02f || cap <= 0 || !::rainMesh.isInitialized) return
        val count = (cap * w).toInt().coerceIn(0, 15000)
        if (count <= 0) return

        val fallBase = totalTime * 22.0f
        for (i in 0 until count) {
            // Fast deterministic integer hash distribution in 30x16x30 box around camera
            val h1 = ((i * 73856093) xor 0x5f3759df)
            val h2 = ((i * 19349663) xor 0x1b873593)
            val h3 = ((i * 83492791) xor 0x9e3779b9.toInt())
            val fx = ((h1 and 0xFFFF) / 65535f - 0.5f) * 30f
            val fz = ((h2 and 0xFFFF) / 65535f - 0.5f) * 30f
            val ySeed = ((h3 and 0xFFFF) / 65535f) * 16f
            val fy = camY - 6f + ((ySeed - fallBase) % 16f + 16f) % 16f
            val x = camX + fx
            val z = camZ + fz
            val base = i * 6
            rainCoords[base] = x
            rainCoords[base + 1] = fy + 0.52f
            rainCoords[base + 2] = z
            rainCoords[base + 3] = x - 0.08f
            rainCoords[base + 4] = fy
            rainCoords[base + 5] = z + 0.04f
        }

        Matrix.setIdentityM(modelMat, 0)
        Matrix.multiplyMM(mvpMat, 0, projMat, 0, viewMat, 0)
        GLES30.glUniform1f(shader.uUseSkinningLoc, 0f)
        GLES30.glUniform1f(shader.uHasTextureLoc, 0f)
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)
        GLES30.glUniform1f(shader.uWaveAmpLoc, 0f)
        GLES30.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMat, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMat, 0)
        GLES30.glUniform3f(shader.uColorLoc, 0.72f, 0.86f, 1.0f)
        GLES30.glUniform3f(shader.uEmissiveLoc, 0.25f, 0.42f, 0.65f)
        GLES30.glUniform1f(shader.uAlphaLoc, (0.42f * w).coerceIn(0f, 0.55f))
        frameDrawCalls++
        rainMesh.uploadAndDraw(rainCoords, count * 2)
    }

    private fun renderWorld(world: MapWorld) {
        val waveAmp = if (settings.graphics.performanceMode) 0f else 0.24f
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 2.0f)
        drawMesh(
            meshes.waterGrid,
            0f, world.waterLevel, 0f,
            360f, 1f, 360f,
            0f, world.mapId.waterHex,
            emissiveHex = if (world.mapId == IslandMapId.VOLCANO_ISLAND) 0xFFAA2200 else 0L,
            alpha = 0.90f,
            waveAmp = waveAmp
        )
        GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)

        for (b in world.blocks) {
            val swayRot = if (b.swayFactor > 0f) sin(totalTime * 1.8f + b.x * 0.2f) * 3.5f * b.swayFactor else 0f
            val mesh = when (b.shape) {
                MeshShape.BOX -> meshes.unitBox
                MeshShape.SPHERE -> meshes.unitSphere
                MeshShape.CYLINDER -> meshes.unitCylinder
                MeshShape.CONE -> meshes.unitCone
                MeshShape.PRISM -> meshes.unitPrism
                MeshShape.BOULDER -> meshes.rockMesh
                MeshShape.CAPSULE -> meshes.capsuleLimb
                MeshShape.TERRAIN_DISC -> meshes.terrainDisc
            }
            GLES30.glUniform1f(shader.uSurfaceModeLoc, b.surfaceMode)
            drawMesh(mesh, b.x, b.y, b.z, b.sx, b.sy, b.sz, b.rotY + swayRot, b.colorHex, b.emissiveHex, alpha = b.alpha)
            if (b.surfaceMode != 0f) GLES30.glUniform1f(shader.uSurfaceModeLoc, 0f)
        }

        for (d in world.doors) {
            val angle = d.baseRotY + d.openAngleProgress * 92f
            val rad = Math.toRadians(angle.toDouble()).toFloat()
            val cx = d.hingeX + cos(rad) * (d.width * 0.5f)
            val cz = d.hingeZ - sin(rad) * (d.width * 0.5f)
            drawMesh(meshes.unitBox, cx, d.y + d.height * 0.5f, cz, d.width, d.height, d.thickness, angle, 0xFF8B5A2B)
        }

        for (l in world.lootItems) {
            if (l.collected) continue
            val bob = sin(totalTime * 3.2f + l.x) * 0.12f
            drawMesh(meshes.unitSphere, l.x, l.y + 0.35f + bob, l.z, 0.45f, 0.30f, 0.45f, totalTime * 55f, l.colorHex, emissiveHex = l.colorHex)
            drawMesh(meshes.unitCylinder, l.x, l.y + 0.8f, l.z, 0.08f, 1.1f, 0.08f, 0f, l.colorHex, emissiveHex = l.colorHex, alpha = 0.35f)
        }

        for (bird in world.birds) {
            val a = totalTime * bird.speed + bird.phase
            val bx = bird.centerX + cos(a) * bird.radius
            val bz = bird.centerZ + sin(a) * bird.radius
            val by = bird.altitude + sin(totalTime * 2f + bird.phase) * 0.9f
            val flap = sin(totalTime * 11f + bird.phase) * 0.22f
            val heading = -Math.toDegrees(a.toDouble()).toFloat()
            drawMesh(meshes.capsuleLimb, bx, by, bz, 0.26f, 0.20f, 0.75f, heading, 0xFFF8FAFC)
            drawMesh(meshes.unitPrism, bx + 0.45f, by + flap, bz, 0.80f, 0.08f, 0.30f, heading, 0xFFE2E8F0)
            drawMesh(meshes.unitPrism, bx - 0.45f, by + flap, bz, 0.80f, 0.08f, 0.30f, heading, 0xFFE2E8F0)
        }
    }

    private fun drawGlbModel(
        glbKey: String,
        glb: GpuGlbModel,
        animState: AnimState,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        targetHeight: Float,
        tintColorHex: Long,
        alpha: Float,
        dt: Float = 0.016f,
        mixer: GlbAnimationMixer? = null,
        tintStrength: Float = 0.25f,
        uniformScaleOverride: Float? = null,
        onPostDraw: (rootMat: FloatArray, nodeWorldMats: Array<FloatArray>) -> Unit = { _, _ -> }
    ) {
        val parsed = glb.parsed
        val scale = uniformScaleOverride ?: (targetHeight / parsed.modelHeight)
        val yOffset = -parsed.minY * scale
        val modelFacingOffset = when (glbKey) {
            "hero_soldier", "vehicle_car_concept" -> 0f
            else -> 180f
        }

        val (nodeWorldMats, morphWeights) = if (mixer != null) {
            mixer.step(parsed, animState, dt)
        } else {
            val clip = GlbParser.selectClip(parsed, animState)
            val mats = GlbParser.computeNodeWorldMatrices(parsed.nodes, parsed.rootNodes, clip, totalTime)
            mats to floatArrayOf()
        }

        val rootMat = FloatArray(16)
        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, x, y + yOffset, z)
        Matrix.rotateM(rootMat, 0, yawDeg + modelFacingOffset, 0f, 1f, 0f)
        Matrix.scaleM(rootMat, 0, scale, scale, scale)

        val tintRgb = argbToRgbFloats(tintColorHex)
        GLES30.glUniform1f(shader.uRimStrengthLoc, 0.42f)

        val invMat = FloatArray(16)
        fun renderPrimitive(prim: GpuGlbPrimitive) {
            if (prim.hasMorphTargets && morphWeights.isNotEmpty()) {
                prim.applyMorphWeights(morphWeights)
            }
            if (prim.hasSkinning && prim.skinIndex in parsed.skins.indices) {
                val skin = parsed.skins[prim.skinIndex]
                val jCount = min(skin.joints.size, 96).coerceAtLeast(1)
                for (ji in 0 until jCount) {
                    val jointNode = skin.joints.getOrElse(ji) { 0 }
                    val jWorld = nodeWorldMats.getOrElse(jointNode) { FloatArray(16).apply { Matrix.setIdentityM(this, 0) } }
                    if ((ji + 1) * 16 <= skin.inverseBindMatrices.size) {
                        System.arraycopy(skin.inverseBindMatrices, ji * 16, invMat, 0, 16)
                    } else {
                        Matrix.setIdentityM(invMat, 0)
                    }
                    Matrix.multiplyMM(tmpMat, 0, jWorld, 0, invMat, 0)
                    System.arraycopy(tmpMat, 0, skinUploadFlat, ji * 16, 16)
                }
                shader.uploadSkinMatrices(skinUploadFlat, jCount)
                GLES30.glUniform1f(shader.uUseSkinningLoc, 1.0f)
                System.arraycopy(rootMat, 0, modelMat, 0, 16)
            } else {
                GLES30.glUniform1f(shader.uUseSkinningLoc, 0f)
                val nw = nodeWorldMats.getOrNull(prim.nodeIndex)
                if (nw != null) {
                    Matrix.multiplyMM(modelMat, 0, rootMat, 0, nw, 0)
                } else {
                    System.arraycopy(rootMat, 0, modelMat, 0, 16)
                }
            }

            val texId = if (prim.baseColorTextureIndex in glb.textureIds.indices) glb.textureIds[prim.baseColorTextureIndex] else 0
            if (texId != 0) {
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
                GLES30.glUniform1i(shader.uBaseTexLoc, 0)
                GLES30.glUniform1f(shader.uHasTextureLoc, 1.0f)
            } else {
                GLES30.glUniform1f(shader.uHasTextureLoc, 0f)
            }

            val effectiveTint = if (texId != 0 || prim.hasVertexColor || prim.isGlassMaterial) {
                min(tintStrength, 0.08f)
            } else {
                tintStrength
            }
            val mr = prim.baseColor[0] * (1f - effectiveTint) + tintRgb[0] * effectiveTint
            val mg = prim.baseColor[1] * (1f - effectiveTint) + tintRgb[1] * effectiveTint
            val mb = prim.baseColor[2] * (1f - effectiveTint) + tintRgb[2] * effectiveTint
            val primAlpha = if (prim.isGlassMaterial) min(alpha * prim.baseColor[3], 0.44f) else alpha * prim.baseColor[3]

            Matrix.multiplyMM(tmpMat, 0, viewMat, 0, modelMat, 0)
            Matrix.multiplyMM(mvpMat, 0, projMat, 0, tmpMat, 0)
            GLES30.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMat, 0)
            GLES30.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMat, 0)
            GLES30.glUniform3f(shader.uColorLoc, mr, mg, mb)
            GLES30.glUniform3f(shader.uEmissiveLoc, tintRgb[0] * 0.05f * effectiveTint, tintRgb[1] * 0.05f * effectiveTint, tintRgb[2] * 0.05f * effectiveTint)
            GLES30.glUniform1f(shader.uAlphaLoc, primAlpha)
            GLES30.glUniform1f(shader.uWaveAmpLoc, 0f)
            frameDrawCalls++
            frameTriangles += prim.indexCount / 3
            prim.draw()
        }

        for (prim in glb.primitives) {
            if (!prim.isGlassMaterial) renderPrimitive(prim)
        }
        val hasGlass = glb.primitives.any { it.isGlassMaterial }
        if (hasGlass) {
            GLES30.glDepthMask(false)
            for (prim in glb.primitives) {
                if (prim.isGlassMaterial) renderPrimitive(prim)
            }
            GLES30.glDepthMask(true)
        }

        GLES30.glUniform1f(shader.uHasTextureLoc, 0f)
        GLES30.glUniform1f(shader.uUseSkinningLoc, 0f)
        onPostDraw(rootMat, nodeWorldMats)
        GLES30.glUniform1f(shader.uRimStrengthLoc, 0.20f)
    }

    private fun extractWorldBonePos(rootMat: FloatArray, nodeWorldMat: FloatArray): FloatArray {
        val full = FloatArray(16)
        Matrix.multiplyMM(full, 0, rootMat, 0, nodeWorldMat, 0)
        return floatArrayOf(full[12], full[13], full[14])
    }

    private fun buildWorldBoneMatrix(rootMat: FloatArray, nodeWorldMat: FloatArray): FloatArray {
        val full = FloatArray(16)
        Matrix.multiplyMM(full, 0, rootMat, 0, nodeWorldMat, 0)
        for (col in 0 until 3) {
            val b = col * 4
            val len = sqrt(full[b] * full[b] + full[b + 1] * full[b + 1] + full[b + 2] * full[b + 2]).coerceAtLeast(1e-5f)
            full[b] /= len
            full[b + 1] /= len
            full[b + 2] /= len
        }
        full[3] = 0f; full[7] = 0f; full[11] = 0f; full[15] = 1f
        return full
    }

    private fun drawHeroCharacter(
        hero: HeroDefinition,
        animState: AnimState,
        pose: SkeletonPose,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        weapon: WeaponDefinition,
        alpha: Float,
        backpackLevel: Int = 0,
        helmetLevel: Int = 0,
        vestLevel: Int = 0,
        weaponSkin: WeaponSkin? = weapon.skins.firstOrNull(),
        weaponLoadout: WeaponGunsmithLoadout = WeaponGunsmithLoadout(),
        dt: Float = 0.016f,
        mixer: GlbAnimationMixer? = null
    ) {
        val glbPair = resolveHeroGlb(hero.id)
        if (glbPair != null) {
            val parsed = glbPair.second.parsed
            val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
            val fwdX = -sin(yawRad)
            val fwdZ = -cos(yawRad)
            val rightX = cos(yawRad)
            val rightZ = -sin(yawRad)
            val heroTintStrength = if (glbPair.first == "hero_soldier") 0.14f else 0.34f

            drawGlbModel(
                glbKey = glbPair.first,
                glb = glbPair.second,
                animState = animState,
                x = x, y = y, z = z,
                yawDeg = yawDeg,
                targetHeight = 1.75f,
                tintColorHex = hero.primaryColorHex,
                alpha = alpha,
                dt = dt,
                mixer = mixer,
                tintStrength = heroTintStrength
            ) { rootMat, nodeWorldMats ->
                // Anchor Weapon strictly to Right Hand bone transform (position + bone orientation!)
                val handNodeMat = nodeWorldMats.getOrNull(parsed.rightHandNodeIndex)
                val wMat = FloatArray(16)
                if (handNodeMat != null) {
                    val boneMat = buildWorldBoneMatrix(rootMat, handNodeMat)
                    System.arraycopy(boneMat, 0, wMat, 0, 16)
                    // Calibrate local bone grip orientation per rig so barrel aims naturally
                    when (glbPair.first) {
                        "hero_soldier" -> {
                            Matrix.translateM(wMat, 0, 0f, 0.05f, 0.02f)
                            Matrix.rotateM(wMat, 0, -78f, 1f, 0f, 0f)
                        }
                        "hero_xbot" -> {
                            Matrix.translateM(wMat, 0, 0.04f, 0.02f, 0.02f)
                            Matrix.rotateM(wMat, 0, -90f, 0f, 1f, 0f)
                            Matrix.rotateM(wMat, 0, -18f, 1f, 0f, 0f)
                        }
                        else -> {
                            Matrix.translateM(wMat, 0, 0f, 0.05f, -0.02f)
                            Matrix.rotateM(wMat, 0, -68f, 1f, 0f, 0f)
                        }
                    }
                } else {
                    Matrix.setIdentityM(wMat, 0)
                    Matrix.translateM(wMat, 0, x + rightX * 0.28f + fwdX * 0.14f, y + 0.96f, z + rightZ * 0.28f + fwdZ * 0.14f)
                    Matrix.rotateM(wMat, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.rotateM(wMat, 0, -24f, 1f, 0f, 0f)
                }
                drawWeaponModel(wMat, weapon, alpha, weaponSkin, weaponLoadout)

                // Attach Lv.1-3 Backpack on Spine bone
                if (backpackLevel > 0) {
                    val spinePos = nodeWorldMats.getOrNull(parsed.spineNodeIndex)
                        ?.let { extractWorldBonePos(rootMat, it) }
                        ?: floatArrayOf(x, y + 1.12f, z)
                    val bpMat = FloatArray(16)
                    Matrix.setIdentityM(bpMat, 0)
                    Matrix.translateM(bpMat, 0, spinePos[0] - fwdX * 0.20f, spinePos[1] + 0.04f, spinePos[2] - fwdZ * 0.20f)
                    Matrix.rotateM(bpMat, 0, yawDeg, 0f, 1f, 0f)
                    val bpCol = if (backpackLevel == 1) 0xFF3F6212 else if (backpackLevel == 2) 0xFF1D4ED8 else 0xFF0F172A
                    val bpAccent = if (backpackLevel >= 3) 0xFFF5B82E else hero.visorColorHex
                    val s = 0.85f + backpackLevel * 0.14f
                    drawPart(bpMat, meshes.unitBox, 0f, 0f, 0f, 0.34f * s, 0.42f * s, 0.18f * s, bpCol, alpha = alpha)
                    drawPart(bpMat, meshes.capsuleLimb, 0f, 0.07f, 0.10f * s, 0.22f * s, 0.10f, 0.06f, bpAccent, emissiveHex = bpAccent, alpha = alpha)
                }

                // Attach Lv.1-3 Helmet on Head bone
                if (helmetLevel > 0) {
                    val headPos = nodeWorldMats.getOrNull(parsed.headNodeIndex)
                        ?.let { extractWorldBonePos(rootMat, it) }
                        ?: floatArrayOf(x, y + 1.56f, z)
                    val hMat = FloatArray(16)
                    Matrix.setIdentityM(hMat, 0)
                    Matrix.translateM(hMat, 0, headPos[0], headPos[1] + 0.12f, headPos[2])
                    Matrix.rotateM(hMat, 0, yawDeg, 0f, 1f, 0f)
                    val helmCol = if (helmetLevel == 1) 0xFF475569 else if (helmetLevel == 2) 0xFF1D4ED8 else 0xFF1E293B
                    drawPart(hMat, meshes.unitSphere, 0f, 0f, 0f, 0.34f, 0.26f, 0.36f, helmCol, emissiveHex = if (helmetLevel >= 3) 0xFFF5B82E else 0L, alpha = alpha)
                }
            }
            return
        }

        // High-Detail Smooth Sculpted Procedural Humanoid (ZERO flat cubes!)
        GLES30.glUniform1f(shader.uRimStrengthLoc, 0.42f)
        val hipY = y + 0.92f + pose.hipYOffset
        val rootMat = FloatArray(16)
        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, x, hipY, z)
        Matrix.rotateM(rootMat, 0, yawDeg, 0f, 1f, 0f)
        if (abs(pose.hipPitch) > 0.1f) Matrix.rotateM(rootMat, 0, pose.hipPitch, 1f, 0f, 0f)

        // Sculpted Pelvis & Tactical Belt
        drawPart(rootMat, meshes.capsuleLimb, 0f, 0.02f, 0f, 0.42f, 0.26f, 0.30f, hero.accentColorHex, alpha = alpha)
        drawPart(rootMat, meshes.unitCylinder, 0f, 0.08f, 0f, 0.44f, 0.08f, 0.32f, hero.visorColorHex, emissiveHex = hero.visorColorHex, alpha = alpha)

        // Athletic Sculpted Torso + Chest Armor + Shoulder Pauldrons
        val torsoMat = mulQuat(rootMat, 0f, 0.12f, 0f, pose.torso)
        drawPart(torsoMat, meshes.torsoMesh, 0f, 0.29f, 0f, 0.54f, 0.58f, 0.42f, hero.primaryColorHex, alpha = alpha)
        drawPart(torsoMat, meshes.unitSphere, 0f, 0.36f, -0.15f, 0.24f, 0.18f, 0.08f, hero.visorColorHex, emissiveHex = hero.visorColorHex, alpha = alpha)
        // Sculpted shoulder pauldrons
        drawPart(torsoMat, meshes.unitSphere, -0.32f, 0.48f, 0f, 0.22f, 0.18f, 0.22f, hero.accentColorHex, alpha = alpha)
        drawPart(torsoMat, meshes.unitSphere, 0.32f, 0.48f, 0f, 0.22f, 0.18f, 0.22f, hero.accentColorHex, alpha = alpha)

        if (vestLevel > 0) {
            val vestCol = if (vestLevel == 1) 0xFF475569 else if (vestLevel == 2) 0xFF0284C7 else 0xFFF5B82E
            drawPart(torsoMat, meshes.torsoMesh, 0f, 0.30f, 0f, 0.59f, 0.46f, 0.46f, vestCol, alpha = alpha)
        }
        if (backpackLevel > 0) {
            val bpCol = if (backpackLevel == 1) 0xFF3F6212 else if (backpackLevel == 2) 0xFF1D4ED8 else 0xFF0F172A
            val bpAccent = if (backpackLevel >= 3) 0xFFF5B82E else hero.visorColorHex
            val bpScale = 0.85f + backpackLevel * 0.16f
            drawPart(torsoMat, meshes.unitBox, 0f, 0.30f, 0.24f, 0.36f * bpScale, 0.42f * bpScale, 0.20f * bpScale, bpCol, alpha = alpha)
            drawPart(torsoMat, meshes.capsuleLimb, 0f, 0.36f, 0.26f + 0.10f * bpScale, 0.24f * bpScale, 0.10f, 0.06f, bpAccent, emissiveHex = bpAccent, alpha = alpha)
        }

        // Sculpted Head + Aerodynamic Visor + Lv.1-3 Helmet
        val headMat = mulQuat(torsoMat, 0f, 0.58f, 0f, pose.head)
        drawPart(headMat, meshes.unitSphere, 0f, 0.19f, 0f, 0.33f, 0.37f, 0.35f, hero.accentColorHex, alpha = alpha)
        drawPart(headMat, meshes.capsuleLimb, 0f, 0.21f, -0.13f, 0.26f, 0.10f, 0.14f, hero.visorColorHex, emissiveHex = hero.visorColorHex, alpha = alpha)
        if (helmetLevel > 0) {
            val helmCol = if (helmetLevel == 1) 0xFF475569 else if (helmetLevel == 2) 0xFF1D4ED8 else 0xFF1E293B
            drawPart(headMat, meshes.unitSphere, 0f, 0.24f, 0.02f, 0.42f, 0.30f, 0.42f, helmCol, emissiveHex = if (helmetLevel >= 3) 0xFFF5B82E else 0L, alpha = alpha)
        }

        // Capsule Arms & Forearms
        val armLMat = mulQuat(torsoMat, -0.34f, 0.48f, 0f, pose.armL)
        drawPart(armLMat, meshes.capsuleLimb, 0f, -0.16f, 0f, 0.16f, 0.34f, 0.16f, hero.primaryColorHex, alpha = alpha)
        val foreLMat = mulQuat(armLMat, 0f, -0.32f, 0f, pose.forearmL)
        drawPart(foreLMat, meshes.capsuleLimb, 0f, -0.14f, 0f, 0.14f, 0.30f, 0.14f, hero.accentColorHex, alpha = alpha)

        val armRMat = mulQuat(torsoMat, 0.34f, 0.48f, 0f, pose.armR)
        drawPart(armRMat, meshes.capsuleLimb, 0f, -0.16f, 0f, 0.16f, 0.34f, 0.16f, hero.primaryColorHex, alpha = alpha)
        val foreRMat = mulQuat(armRMat, 0f, -0.32f, 0f, pose.forearmR)
        drawPart(foreRMat, meshes.capsuleLimb, 0f, -0.14f, 0f, 0.14f, 0.30f, 0.14f, hero.accentColorHex, alpha = alpha)

        // Detailed Multi-Part Sculpted 3D Weapon strictly attached to right hand
        val procWeaponMat = FloatArray(16)
        Matrix.setIdentityM(procWeaponMat, 0)
        Matrix.translateM(procWeaponMat, 0, 0f, -0.25f, -0.06f)
        val combinedWeaponMat = FloatArray(16)
        Matrix.multiplyMM(combinedWeaponMat, 0, foreRMat, 0, procWeaponMat, 0)
        drawWeaponModel(combinedWeaponMat, weapon, alpha, weaponSkin, weaponLoadout)

        // Capsule Thighs, Shins & Boots
        val thighLMat = mulQuat(rootMat, -0.14f, -0.10f, 0f, pose.thighL)
        drawPart(thighLMat, meshes.capsuleLimb, 0f, -0.20f, 0f, 0.18f, 0.42f, 0.18f, hero.accentColorHex, alpha = alpha)
        val shinLMat = mulQuat(thighLMat, 0f, -0.40f, 0f, pose.shinL)
        drawPart(shinLMat, meshes.capsuleLimb, 0f, -0.20f, 0f, 0.15f, 0.44f, 0.15f, hero.primaryColorHex, alpha = alpha)
        drawPart(shinLMat, meshes.capsuleLimb, 0f, -0.42f, -0.05f, 0.16f, 0.12f, 0.24f, 0xFF0F172A, alpha = alpha)

        val thighRMat = mulQuat(rootMat, 0.14f, -0.10f, 0f, pose.thighR)
        drawPart(thighRMat, meshes.capsuleLimb, 0f, -0.20f, 0f, 0.18f, 0.42f, 0.18f, hero.accentColorHex, alpha = alpha)
        val shinRMat = mulQuat(thighRMat, 0f, -0.40f, 0f, pose.shinR)
        drawPart(shinRMat, meshes.capsuleLimb, 0f, -0.20f, 0f, 0.15f, 0.44f, 0.15f, hero.primaryColorHex, alpha = alpha)
        drawPart(shinRMat, meshes.capsuleLimb, 0f, -0.42f, -0.05f, 0.16f, 0.12f, 0.24f, 0xFF0F172A, alpha = alpha)
        GLES30.glUniform1f(shader.uRimStrengthLoc, 0.20f)
    }

    private fun drawWeaponModel(
        handMat: FloatArray,
        weapon: WeaponDefinition,
        alpha: Float,
        skin: WeaponSkin? = weapon.skins.firstOrNull(),
        loadout: WeaponGunsmithLoadout = WeaponGunsmithLoadout()
    ) {
        FirstPersonRenderer.drawWeaponWithGunsmith(
            handMat = handMat,
            weapon = weapon,
            skin = skin,
            loadout = loadout,
            meshes = meshes,
            alpha = alpha,
            drawPart = { parentMat, mesh, ox, oy, oz, sx, sy, sz, colorHex, emissiveHex, partAlpha ->
                drawPart(parentMat, mesh, ox, oy, oz, sx, sy, sz, colorHex, emissiveHex, partAlpha)
            }
        )
    }

    private fun drawDropship(x: Float, y: Float, z: Float, yawDeg: Float) {
        val ship = FloatArray(16)
        Matrix.setIdentityM(ship, 0)
        Matrix.translateM(ship, 0, x, y, z)
        Matrix.rotateM(ship, 0, yawDeg, 0f, 1f, 0f)
        // Sleek sculpted aerodynamic fuselage + nose cone + swept wings + glowing thrusters
        drawPart(ship, meshes.capsuleLimb, 0f, 0f, 0f, 2.8f, 2.4f, 12.2f, 0xFF1E293B)
        drawPart(ship, meshes.unitSphere, 0f, 0.55f, -4.6f, 1.9f, 1.15f, 2.8f, 0xFF00E5FF, emissiveHex = 0xFF00B4D8)
        drawPart(ship, meshes.unitPrism, 0f, 0.15f, 0.6f, 14.2f, 0.45f, 3.0f, 0xFFF5B82E)
        drawPart(ship, meshes.unitPrism, 0f, 1.55f, 4.9f, 0.40f, 2.4f, 2.3f, 0xFFFF3355)
        drawPart(ship, meshes.unitCylinder, -2.5f, -0.3f, 2.2f, 0.95f, 2.6f, 0.95f, 0xFF334155)
        drawPart(ship, meshes.unitCylinder, 2.5f, -0.3f, 2.2f, 0.95f, 2.6f, 0.95f, 0xFF334155)
        drawPart(ship, meshes.unitSphere, -2.5f, -0.3f, 3.5f, 0.75f, 0.75f, 0.75f, 0xFFFF6D00, emissiveHex = 0xFFFFEA00)
        drawPart(ship, meshes.unitSphere, 2.5f, -0.3f, 3.5f, 0.75f, 0.75f, 0.75f, 0xFFFF6D00, emissiveHex = 0xFFFFEA00)
    }

    private fun drawParachute(x: Float, y: Float, z: Float, yawDeg: Float, primaryHex: Long, accentHex: Long) {
        val pMat = FloatArray(16)
        Matrix.setIdentityM(pMat, 0)
        Matrix.translateM(pMat, 0, x, y, z)
        Matrix.rotateM(pMat, 0, yawDeg, 0f, 1f, 0f)
        // Curved domed canopy
        drawPart(pMat, meshes.unitSphere, 0f, 0.45f, 0f, 3.6f, 1.1f, 2.0f, primaryHex, emissiveHex = primaryHex)
        drawPart(pMat, meshes.unitSphere, -1.6f, 0.25f, 0f, 1.4f, 0.8f, 1.8f, accentHex)
        drawPart(pMat, meshes.unitSphere, 1.6f, 0.25f, 0f, 1.4f, 0.8f, 1.8f, accentHex)
        drawPart(pMat, meshes.unitCylinder, -0.95f, -0.8f, 0f, 0.04f, 2.4f, 0.04f, 0xFFE2E8F0)
        drawPart(pMat, meshes.unitCylinder, 0.95f, -0.8f, 0f, 0.04f, 2.4f, 0.04f, 0xFFE2E8F0)
    }

    private fun drawPet(
        pet: PetDefinition,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        dt: Float = 0.016f,
        mixer: GlbAnimationMixer? = null,
        isLobby: Boolean = false
    ) {
        val glbId = when {
            pet.isWolf -> "wildlife_fox"
            pet.id == "mini_mecha" -> "hero_robot"
            else -> "pet_flamingo"
        }
        val glb = getOrUploadGlb(glbId)
        if (glb != null) {
            val targetH = if (pet.isWolf) 0.78f else if (pet.id == "mini_mecha") 0.76f else 0.72f
            val petAnim = if (isLobby && glbId != "pet_flamingo") AnimState.IDLE else AnimState.WALK
            val petTintStrength = if (glbId == "hero_robot") 0.35f else 0.0f
            drawGlbModel(
                glbKey = glbId,
                glb = glb,
                animState = petAnim,
                x = x, y = y, z = z,
                yawDeg = yawDeg,
                targetHeight = targetH,
                tintColorHex = pet.bodyColorHex,
                alpha = 1f,
                dt = dt,
                mixer = mixer,
                tintStrength = petTintStrength
            )
            return
        }

        // Smooth Sculpted Procedural Pet Companion (fallback if GLB unavailable)
        val petMat = FloatArray(16)
        Matrix.setIdentityM(petMat, 0)
        Matrix.translateM(petMat, 0, x, y, z)
        Matrix.rotateM(petMat, 0, yawDeg, 0f, 1f, 0f)
        if (pet.isWolf) {
            drawPart(petMat, meshes.capsuleLimb, 0f, 0.34f, 0f, 0.36f, 0.34f, 0.72f, pet.bodyColorHex)
            drawPart(petMat, meshes.unitSphere, 0f, 0.52f, -0.34f, 0.28f, 0.26f, 0.30f, pet.accentColorHex)
            drawPart(petMat, meshes.unitCone, -0.10f, 0.68f, -0.30f, 0.10f, 0.18f, 0.10f, pet.accentColorHex)
            drawPart(petMat, meshes.unitCone, 0.10f, 0.68f, -0.30f, 0.10f, 0.18f, 0.10f, pet.accentColorHex)
            drawPart(petMat, meshes.capsuleLimb, 0f, 0.54f, -0.49f, 0.18f, 0.07f, 0.06f, 0xFF00E5FF, emissiveHex = 0xFF00E5FF)
            drawPart(petMat, meshes.capsuleLimb, -0.12f, 0.16f, -0.22f, 0.10f, 0.28f, 0.10f, pet.bodyColorHex)
            drawPart(petMat, meshes.capsuleLimb, 0.12f, 0.16f, -0.22f, 0.10f, 0.28f, 0.10f, pet.bodyColorHex)
            drawPart(petMat, meshes.capsuleLimb, -0.12f, 0.16f, 0.22f, 0.10f, 0.28f, 0.10f, pet.bodyColorHex)
            drawPart(petMat, meshes.capsuleLimb, 0.12f, 0.16f, 0.22f, 0.10f, 0.28f, 0.10f, pet.bodyColorHex)
        } else if (pet.id == "mini_mecha") {
            drawPart(petMat, meshes.unitSphere, 0f, 0f, 0f, 0.44f, 0.42f, 0.44f, pet.bodyColorHex, emissiveHex = 0xFF78350F)
            drawPart(petMat, meshes.capsuleLimb, 0f, 0.06f, -0.20f, 0.28f, 0.11f, 0.08f, 0xFF00E5FF, emissiveHex = 0xFF00E5FF)
            drawPart(petMat, meshes.unitPrism, -0.30f, 0.18f, 0f, 0.24f, 0.08f, 0.26f, pet.accentColorHex)
            drawPart(petMat, meshes.unitPrism, 0.30f, 0.18f, 0f, 0.24f, 0.08f, 0.26f, pet.accentColorHex)
        } else {
            val flap = sin(totalTime * 12f) * 0.12f
            drawPart(petMat, meshes.capsuleLimb, 0f, 0f, 0f, 0.26f, 0.20f, 0.62f, pet.bodyColorHex, emissiveHex = pet.bodyColorHex)
            drawPart(petMat, meshes.unitPrism, -0.44f, flap, 0f, 0.72f, 0.07f, 0.28f, pet.accentColorHex)
            drawPart(petMat, meshes.unitPrism, 0.44f, flap, 0f, 0.72f, 0.07f, 0.28f, pet.accentColorHex)
            drawPart(petMat, meshes.unitCone, 0f, 0.06f, -0.34f, 0.14f, 0.14f, 0.18f, 0xFFF5B82E, emissiveHex = 0xFFF5B82E)
        }
    }

    private fun drawVehicle(
        v: VehicleDefinition,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        speed: Float = 0f,
        nitroActive: Boolean = false
    ) {
        if (!v.isJeep && !v.isMonsterTruck) {
            val carGlb = getOrUploadGlb("vehicle_car_concept")
            if (carGlb != null) {
                val parsed = carGlb.parsed
                val targetLen = 4.25f
                val scale = (targetLen / (parsed.extentXZ * 2f).coerceAtLeast(1.2f)).coerceIn(0.45f, 2.5f)
                drawGlbModel(
                    glbKey = "vehicle_car_concept",
                    glb = carGlb,
                    animState = AnimState.IDLE,
                    x = x, y = y, z = z,
                    yawDeg = yawDeg,
                    targetHeight = parsed.modelHeight * scale,
                    tintColorHex = v.bodyColorHex,
                    alpha = 1f,
                    tintStrength = 0.06f,
                    uniformScaleOverride = scale
                )
                return
            }
        }
        val suspensionBounce = sin(totalTime * 16f) * (abs(speed) / 45f).coerceAtMost(1f) * 0.035f
        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, x, y + suspensionBounce, z)
        Matrix.rotateM(base, 0, yawDeg, 0f, 1f, 0f)

        val bodyH = if (v.isMonsterTruck) 1.05f else if (v.isJeep) 0.92f else 0.75f
        val bodyW = if (v.isMonsterTruck) 2.55f else 2.15f
        val bodyL = if (v.isMonsterTruck) 4.45f else 4.35f
        val wheelScale = if (v.isMonsterTruck) 1.32f else 0.80f
        val chassisY = if (v.isMonsterTruck) 1.10f else 0.56f

        // Sleek aerodynamic sculpted car body + Interior Seats & Dashboard
        drawPart(base, meshes.carBodyMesh, 0f, chassisY, 0f, bodyW, bodyH, bodyL, v.bodyColorHex)
        // Interior racing seats & glowing dashboard visible through translucent glass cabin
        drawPart(base, meshes.unitBox, -0.38f, chassisY + 0.18f, 0.24f, 0.42f, 0.46f, 0.36f, 0xFF1E293B)
        drawPart(base, meshes.unitBox, 0.38f, chassisY + 0.18f, 0.24f, 0.42f, 0.46f, 0.36f, 0xFF1E293B)
        drawPart(base, meshes.unitBox, 0f, chassisY + 0.16f, -0.45f, bodyW * 0.58f, 0.22f, 0.24f, 0xFF0F172A, emissiveHex = 0xFF004466)
        // Translucent aerodynamic cockpit glass canopy
        drawPart(base, meshes.unitSphere, 0f, chassisY + bodyH * 0.38f, 0.15f, bodyW * 0.72f, bodyH * 0.66f, bodyL * 0.48f, 0xFF38BDF8, emissiveHex = 0xFF0A192F, alpha = 0.48f)
        // Accent racing stripe & rear GT spoiler
        drawPart(base, meshes.capsuleLimb, 0f, chassisY + bodyH * 0.15f, -bodyL * 0.25f, bodyW * 0.32f, 0.10f, bodyL * 0.42f, v.accentColorHex)
        if (!v.isJeep && !v.isMonsterTruck) {
            drawPart(base, meshes.unitBox, 0f, chassisY + bodyH * 0.48f, bodyL * 0.43f, bodyW * 0.82f, 0.08f, 0.32f, v.accentColorHex)
            drawPart(base, meshes.unitCylinder, -0.55f, chassisY + bodyH * 0.34f, bodyL * 0.43f, 0.08f, 0.24f, 0.08f, 0xFF1E293B)
            drawPart(base, meshes.unitCylinder, 0.55f, chassisY + bodyH * 0.34f, bodyL * 0.43f, 0.08f, 0.24f, 0.08f, 0xFF1E293B)
        }
        // Glowing LED Headlights & Taillight Bar
        drawPart(base, meshes.unitSphere, -0.66f, chassisY - 0.04f, -bodyL * 0.46f, 0.36f, 0.14f, 0.14f, 0xFFFFFFFF, emissiveHex = 0xFFFFFFFF)
        drawPart(base, meshes.unitSphere, 0.66f, chassisY - 0.04f, -bodyL * 0.46f, 0.36f, 0.14f, 0.14f, 0xFFFFFFFF, emissiveHex = 0xFFFFFFFF)
        drawPart(base, meshes.capsuleLimb, 0f, chassisY + 0.04f, bodyL * 0.47f, bodyW * 0.72f, 0.12f, 0.12f, 0xFFFF0033, emissiveHex = 0xFFFF0033)

        // Glowing Nitro Jet Exhaust Flames when Nitro boost is active
        if (nitroActive) {
            val flicker = 0.85f + 0.25f * sin(totalTime * 42f)
            drawPart(base, meshes.unitCone, -0.45f, chassisY - 0.16f, bodyL * 0.56f, 0.26f, 0.26f, 0.95f * flicker, 0xFF00E5FF, emissiveHex = 0xFF00E5FF, alpha = 0.85f)
            drawPart(base, meshes.unitCone, 0.45f, chassisY - 0.16f, bodyL * 0.56f, 0.26f, 0.26f, 0.95f * flicker, 0xFFF5B82E, emissiveHex = 0xFFF5B82E, alpha = 0.85f)
        }

        // 4 Sculpted Wheels with alloy hubcaps & dynamic rolling spin
        val wx = bodyW * 0.49f
        val wz = bodyL * 0.32f
        val wy = wheelScale * 0.46f
        val wheelSpinDeg = -(totalTime * speed * 36f) % 360f
        for (sx in listOf(-wx, wx)) {
            for (sz in listOf(-wz, wz)) {
                val wMat = FloatArray(16)
                Matrix.setIdentityM(wMat, 0)
                Matrix.translateM(wMat, 0, sx, wy, sz)
                Matrix.rotateM(wMat, 0, 90f, 0f, 0f, 1f)
                if (abs(speed) > 0.1f) Matrix.rotateM(wMat, 0, wheelSpinDeg, 0f, 1f, 0f)
                val fullW = FloatArray(16)
                Matrix.multiplyMM(fullW, 0, base, 0, wMat, 0)
                drawPart(fullW, meshes.unitCylinder, 0f, 0f, 0f, wheelScale, wheelScale * 0.42f, wheelScale, 0xFF14171F)
                drawPart(fullW, meshes.unitCylinder, 0f, 0f, 0f, wheelScale * 0.54f, wheelScale * 0.45f, wheelScale * 0.54f, v.accentColorHex)
                drawPart(fullW, meshes.unitBox, 0f, 0f, 0f, wheelScale * 0.72f, wheelScale * 0.46f, wheelScale * 0.12f, 0xFFE2E8F0)
            }
        }
    }

    private fun mulQuat(parent: FloatArray, ox: Float, oy: Float, oz: Float, q: Quat): FloatArray {
        val local = FloatArray(16)
        Matrix.setIdentityM(local, 0)
        Matrix.translateM(local, 0, ox, oy, oz)
        q.toMat4(quatMat)
        val combined = FloatArray(16)
        Matrix.multiplyMM(combined, 0, local, 0, quatMat, 0)
        val out = FloatArray(16)
        Matrix.multiplyMM(out, 0, parent, 0, combined, 0)
        return out
    }

    private fun drawPart(
        parentMat: FloatArray,
        mesh: GpuMesh,
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        colorHex: Long,
        emissiveHex: Long = 0L,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, ox, oy, oz)
        Matrix.scaleM(tmpMat, 0, sx, sy, sz)
        Matrix.multiplyMM(modelMat, 0, parentMat, 0, tmpMat, 0)
        submitDraw(mesh, colorHex, emissiveHex, alpha, 0f)
    }

    private fun drawMesh(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotY: Float,
        colorHex: Long,
        emissiveHex: Long = 0L,
        alpha: Float = 1f,
        waveAmp: Float = 0f
    ) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        if (abs(rotY) > 0.01f) Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)
        submitDraw(mesh, colorHex, emissiveHex, alpha, waveAmp)
    }

    private fun submitDraw(mesh: GpuMesh, colorHex: Long, emissiveHex: Long, alpha: Float, waveAmp: Float) {
        Matrix.multiplyMM(tmpMat, 0, viewMat, 0, modelMat, 0)
        Matrix.multiplyMM(mvpMat, 0, projMat, 0, tmpMat, 0)

        GLES30.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMat, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMat, 0)

        val col = argbToRgbFloats(colorHex)
        val em = if (emissiveHex != 0L) argbToRgbFloats(emissiveHex) else floatArrayOf(0f, 0f, 0f)
        GLES30.glUniform3f(shader.uColorLoc, col[0], col[1], col[2])
        GLES30.glUniform3f(shader.uEmissiveLoc, em[0], em[1], em[2])
        GLES30.glUniform1f(shader.uAlphaLoc, alpha)
        GLES30.glUniform1f(shader.uWaveAmpLoc, waveAmp)

        frameDrawCalls++
        frameTriangles += mesh.indexCount / 3
        mesh.draw()
    }
}
