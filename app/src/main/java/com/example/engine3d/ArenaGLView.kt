package com.example.engine3d

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.util.Log
import android.view.MotionEvent
import android.view.TextureView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Hardware-accelerated OpenGL ES 3.0 viewport backed by TextureView + EGL14.
 * Rendering via TextureView composites directly inside the Compose/HWUI window stack,
 * eliminating SurfaceView punch-hole blackouts across devices and streaming emulators.
 */
@Composable
fun ArenaGLSurface(
    renderer: ArenaRenderer,
    modifier: Modifier = Modifier,
    onRendererRestoring: (Boolean) -> Unit = {},
    onUnsupportedGles3: () -> Unit = {},
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val textureView = remember {
        var prevX = 0f
        var prevY = 0f
        val renderThread = ArenaEglRenderThread(
            renderer = renderer,
            onRendererRestoring = onRendererRestoring,
            onUnsupportedGles3 = onUnsupportedGles3
        )
        renderThread.start()

        object : TextureView(context) {
            val threadRef = renderThread

            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        prevX = event.x
                        prevY = event.y
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - prevX
                        val dy = event.y - prevY
                        prevX = event.x
                        prevY = event.y
                        onDragDelta(dx, dy)
                    }
                }
                return true
            }
        }.apply {
            isOpaque = true
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val dprScale = if (density > 1.25f) 1.25f / density else 1f
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    val targetW = (width * dprScale).toInt().coerceAtLeast(1)
                    val targetH = (height * dprScale).toInt().coerceAtLeast(1)
                    if (dprScale < 0.999f) {
                        surface.setDefaultBufferSize(targetW, targetH)
                    }
                    renderThread.onSurfaceAvailable(surface, targetW, targetH)
                }

                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                    val targetW = (width * dprScale).toInt().coerceAtLeast(1)
                    val targetH = (height * dprScale).toInt().coerceAtLeast(1)
                    if (dprScale < 0.999f) {
                        surface.setDefaultBufferSize(targetW, targetH)
                    }
                    renderThread.onSurfaceResized(targetW, targetH)
                }

                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    renderThread.onSurfaceDestroyed()
                    return true
                }

                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
        }
    }

    DisposableEffect(lifecycleOwner, textureView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> textureView.threadRef.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> textureView.threadRef.setPaused(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            textureView.threadRef.requestExit()
        }
    }

    AndroidView(
        factory = { textureView },
        modifier = modifier.fillMaxSize()
    )
}

private class ArenaEglRenderThread(
    private val renderer: ArenaRenderer,
    private val onRendererRestoring: (Boolean) -> Unit,
    private val onUnsupportedGles3: () -> Unit
) : Thread("ZizwarGLThread") {

    private val lock = Object()
    private var shouldExit = false
    private var paused = false
    private var surfaceTexture: SurfaceTexture? = null
    private var viewWidth = 1280
    private var viewHeight = 720
    private var surfaceChanged = false
    private var sizeChanged = false
    private var surfaceInitialized = false
    private var hadContextLoss = false

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var eglConfig: EGLConfig? = null

    fun onSurfaceAvailable(st: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            surfaceTexture = st
            viewWidth = width.coerceAtLeast(1)
            viewHeight = height.coerceAtLeast(1)
            surfaceChanged = true
            sizeChanged = true
            lock.notifyAll()
        }
    }

    fun onSurfaceResized(width: Int, height: Int) {
        synchronized(lock) {
            viewWidth = width.coerceAtLeast(1)
            viewHeight = height.coerceAtLeast(1)
            sizeChanged = true
            lock.notifyAll()
        }
    }

    fun onSurfaceDestroyed() {
        synchronized(lock) {
            surfaceTexture = null
            surfaceChanged = true
            lock.notifyAll()
        }
    }

    fun setPaused(isPaused: Boolean) {
        synchronized(lock) {
            paused = isPaused
            lock.notifyAll()
        }
    }

    fun requestExit() {
        synchronized(lock) {
            shouldExit = true
            lock.notifyAll()
        }
        runCatching { join(800) }
    }

    override fun run() {
        try {
            guardedRun()
        } catch (t: Throwable) {
            Log.e("ZizwarGL", "GL thread error", t)
        } finally {
            cleanupEgl()
        }
    }

    private fun guardedRun() {
        while (true) {
            var st: SurfaceTexture?
            var w: Int
            var h: Int
            var needSurfaceSetup: Boolean
            var needResize: Boolean

            synchronized(lock) {
                while (!shouldExit && (paused || surfaceTexture == null)) {
                    if (surfaceTexture == null && eglSurface != EGL14.EGL_NO_SURFACE) {
                        destroyWindowSurface()
                    }
                    lock.wait(100)
                }
                if (shouldExit) return

                st = surfaceTexture
                w = viewWidth
                h = viewHeight
                needSurfaceSetup = surfaceChanged
                needResize = sizeChanged
                surfaceChanged = false
                sizeChanged = false
            }

            if (needSurfaceSetup) {
                destroyWindowSurface()
                if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
                    if (!initEgl()) {
                        onRendererRestoring(false)
                        onUnsupportedGles3()
                        return
                    }
                }
                val activeSt = st ?: continue
                if (eglConfig != null && eglContext != EGL14.EGL_NO_CONTEXT) {
                    eglSurface = EGL14.eglCreateWindowSurface(
                        eglDisplay,
                        eglConfig,
                        activeSt,
                        intArrayOf(EGL14.EGL_NONE),
                        0
                    )
                    if (eglSurface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
                        if (!surfaceInitialized) {
                            surfaceInitialized = true
                            renderer.onSurfaceCreated(null, null)
                        }
                        if (hadContextLoss) {
                            hadContextLoss = false
                            onRendererRestoring(false)
                        }
                        needResize = true
                    }
                }
            }

            if (eglSurface == EGL14.EGL_NO_SURFACE) {
                sleep(16)
                continue
            }

            if (needResize) {
                renderer.onSurfaceChanged(null, w, h)
            }

            runCatching {
                renderer.onDrawFrame(null)
            }.onFailure {
                Log.e("ZizwarGL", "Frame draw error", it)
            }

            if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                val err = EGL14.eglGetError()
                if (err == EGL14.EGL_BAD_SURFACE || err == EGL14.EGL_CONTEXT_LOST) {
                    hadContextLoss = true
                    onRendererRestoring(true)
                    surfaceInitialized = false
                    cleanupEgl()
                }
            }
        }
    }

    private fun initEgl(): Boolean {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false
        val version = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)

        // Request OpenGL ES 3.0 config first, fall back to ES2-bit config while still creating an ES 3.0 context
        val attribsEs3 = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_NONE
        )
        val attribsEs2 = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_NONE
        )

        var ok = EGL14.eglChooseConfig(eglDisplay, attribsEs3, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0
        if (!ok) {
            ok = EGL14.eglChooseConfig(eglDisplay, attribsEs2, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0
        }
        eglConfig = if (ok) configs[0] else null
        if (eglConfig == null) return false

        val ctxAttribs3 = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, ctxAttribs3, 0)
        return eglContext != EGL14.EGL_NO_CONTEXT
    }

    private fun destroyWindowSurface() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }

    private fun cleanupEgl() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE && eglContext != EGL14.EGL_NO_CONTEXT) {
            if (EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                runCatching { renderer.disposeGlResources() }
            }
        }
        destroyWindowSurface()
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            if (eglContext != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(eglDisplay, eglContext)
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            EGL14.eglTerminate(eglDisplay)
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }
}
