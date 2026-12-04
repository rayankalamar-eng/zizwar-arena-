package com.example.engine3d

import android.opengl.GLES30
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class ArenaShaderProgram {
    val programId: Int
    val uMvpLoc: Int
    val uModelLoc: Int
    val uColorLoc: Int
    val uEmissiveLoc: Int
    val uAlphaLoc: Int
    val uLightDirLoc: Int
    val uCamPosLoc: Int
    val uFogColorLoc: Int
    val uSkyTopColorLoc: Int
    val uFogDensityLoc: Int
    val uTimeLoc: Int
    val uWaveAmpLoc: Int
    val uLightingEnabledLoc: Int
    val uUseSkinningLoc: Int
    val uSurfaceModeLoc: Int
    val uRimStrengthLoc: Int
    val uIslandRadiusLoc: Int
    val uHasTextureLoc: Int
    val uBaseTexLoc: Int
    val uWetnessLoc: Int
    val uSunIntensityLoc: Int

    private val skinUboId: Int
    private val skinBuffer: FloatBuffer = ByteBuffer.allocateDirect(96 * 16 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    init {
        val primary = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        programId = if (primary != 0) {
            primary
        } else {
            Log.e("ZizwarShader", "Primary shader failed; compiling unskinned fallback shader")
            buildProgram(FALLBACK_VERTEX_SHADER, FRAGMENT_SHADER)
        }

        uMvpLoc = GLES30.glGetUniformLocation(programId, "uMvp")
        uModelLoc = GLES30.glGetUniformLocation(programId, "uModel")
        uColorLoc = GLES30.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES30.glGetUniformLocation(programId, "uEmissive")
        uAlphaLoc = GLES30.glGetUniformLocation(programId, "uAlpha")
        uLightDirLoc = GLES30.glGetUniformLocation(programId, "uLightDir")
        uCamPosLoc = GLES30.glGetUniformLocation(programId, "uCamPos")
        uFogColorLoc = GLES30.glGetUniformLocation(programId, "uFogColor")
        uSkyTopColorLoc = GLES30.glGetUniformLocation(programId, "uSkyTopColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "uTime")
        uWaveAmpLoc = GLES30.glGetUniformLocation(programId, "uWaveAmp")
        uLightingEnabledLoc = GLES30.glGetUniformLocation(programId, "uLightingEnabled")
        uUseSkinningLoc = GLES30.glGetUniformLocation(programId, "uUseSkinning")
        uSurfaceModeLoc = GLES30.glGetUniformLocation(programId, "uSurfaceMode")
        uRimStrengthLoc = GLES30.glGetUniformLocation(programId, "uRimStrength")
        uIslandRadiusLoc = GLES30.glGetUniformLocation(programId, "uIslandRadius")
        uHasTextureLoc = GLES30.glGetUniformLocation(programId, "uHasTexture")
        uBaseTexLoc = GLES30.glGetUniformLocation(programId, "uBaseTex")
        uWetnessLoc = GLES30.glGetUniformLocation(programId, "uWetness")
        uSunIntensityLoc = GLES30.glGetUniformLocation(programId, "uSunIntensity")

        val blockIdx = if (programId != 0) GLES30.glGetUniformBlockIndex(programId, "SkinBlock") else GLES30.GL_INVALID_INDEX
        if (blockIdx != GLES30.GL_INVALID_INDEX && blockIdx >= 0) {
            GLES30.glUniformBlockBinding(programId, blockIdx, 0)
        }
        val uboArr = IntArray(1)
        GLES30.glGenBuffers(1, uboArr, 0)
        skinUboId = uboArr[0]
        val identityBlock = FloatArray(96 * 16) { idx ->
            val m = idx % 16
            if (m == 0 || m == 5 || m == 10 || m == 15) 1f else 0f
        }
        skinBuffer.clear()
        skinBuffer.put(identityBlock)
        skinBuffer.position(0)
        GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, skinUboId)
        GLES30.glBufferData(GLES30.GL_UNIFORM_BUFFER, 96 * 16 * 4, skinBuffer, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glBindBufferBase(GLES30.GL_UNIFORM_BUFFER, 0, skinUboId)
        GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, 0)
    }

    fun dispose() {
        if (skinUboId != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(skinUboId), 0)
        }
        if (programId != 0) {
            GLES30.glDeleteProgram(programId)
        }
    }

    fun uploadSkinMatrices(matricesFlat: FloatArray, jointCount: Int) {
        val floatsToCopy = (jointCount.coerceIn(1, 96)) * 16
        skinBuffer.clear()
        skinBuffer.put(matricesFlat, 0, minOf(floatsToCopy, matricesFlat.size))
        skinBuffer.position(0)
        GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, skinUboId)
        GLES30.glBufferSubData(GLES30.GL_UNIFORM_BUFFER, 0, floatsToCopy * 4, skinBuffer)
        GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, 0)
    }

    private fun buildProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        if (vs == 0 || fs == 0) return 0
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            Log.e("ZizwarShader", "Program link failed: ${GLES30.glGetProgramInfoLog(prog)}")
            GLES30.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ZizwarShader", "Shader compile failed ($type): ${GLES30.glGetShaderInfoLog(shader)}")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec4 aJoints;
layout(location = 3) in vec4 aWeights;
layout(location = 4) in vec2 aUv;
layout(location = 5) in vec4 aColor;

layout(std140) uniform SkinBlock {
    mat4 uJoints[96];
};

uniform mat4 uMvp;
uniform mat4 uModel;
uniform highp float uTime;
uniform float uWaveAmp;
uniform float uUseSkinning;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vLocalPos;
out vec2 vUv;
out vec4 vColor;

void main() {
    vec4 pos4 = vec4(aPos, 1.0);
    vec3 norm3 = aNormal;

    if (uUseSkinning > 0.5) {
        ivec4 j = clamp(ivec4(aJoints + vec4(0.5)), ivec4(0), ivec4(95));
        vec4 w = max(aWeights, vec4(0.0));
        float wSum = w.x + w.y + w.z + w.w;
        if (wSum > 0.0001) {
            w /= wSum;
            mat4 skinMat = w.x * uJoints[j.x]
                         + w.y * uJoints[j.y]
                         + w.z * uJoints[j.z]
                         + w.w * uJoints[j.w];
            pos4 = skinMat * pos4;
            norm3 = mat3(skinMat) * norm3;
        }
    }

    if (uWaveAmp > 0.001) {
        pos4.y += sin(pos4.x * 0.35 + uTime * 2.4) * uWaveAmp + cos(pos4.z * 0.3 + uTime * 1.9) * uWaveAmp * 0.7;
    }

    vec4 world = uModel * pos4;
    vWorldPos = world.xyz;
    vLocalPos = aPos;
    vNormal = normalize(mat3(uModel) * norm3 + vec3(0.0, 0.0001, 0.0));
    vUv = aUv;
    vColor = aColor;
    gl_Position = uMvp * pos4;
}
"""

        private const val FALLBACK_VERTEX_SHADER = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 4) in vec2 aUv;
layout(location = 5) in vec4 aColor;

uniform mat4 uMvp;
uniform mat4 uModel;
uniform highp float uTime;
uniform float uWaveAmp;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vLocalPos;
out vec2 vUv;
out vec4 vColor;

void main() {
    vec4 pos4 = vec4(aPos, 1.0);
    if (uWaveAmp > 0.001) {
        pos4.y += sin(pos4.x * 0.35 + uTime * 2.4) * uWaveAmp + cos(pos4.z * 0.3 + uTime * 1.9) * uWaveAmp * 0.7;
    }
    vec4 world = uModel * pos4;
    vWorldPos = world.xyz;
    vLocalPos = aPos;
    vNormal = normalize(mat3(uModel) * aNormal + vec3(0.0, 0.0001, 0.0));
    vUv = aUv;
    vColor = aColor;
    gl_Position = uMvp * pos4;
}
"""

        private const val FRAGMENT_SHADER = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec3 vLocalPos;
in vec2 vUv;
in vec4 vColor;

uniform vec3 uColor;
uniform vec3 uEmissive;
uniform float uAlpha;
uniform vec3 uLightDir;
uniform vec3 uCamPos;
uniform vec3 uFogColor;
uniform vec3 uSkyTopColor;
uniform float uFogDensity;
uniform float uLightingEnabled;
uniform float uSurfaceMode;
uniform float uRimStrength;
uniform highp float uTime;
uniform float uIslandRadius;
uniform float uHasTexture;
uniform sampler2D uBaseTex;
uniform float uWetness;
uniform float uSunIntensity;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    // Mode 4: Sunlit Coastal Sky Dome with Atmospheric Gradient, Sun Disc & Drifting Clouds
    if (uSurfaceMode > 3.5 && uSurfaceMode < 4.5) {
        vec3 dir = normalize(vWorldPos - uCamPos + vec3(0.0001));
        float h = clamp(dir.y * 1.45 + 0.14, 0.0001, 1.0);
        vec3 sky = mix(uFogColor, uSkyTopColor, pow(h, 0.58));
        vec3 sunDir = normalize(uLightDir);
        float sunDot = max(dot(dir, sunDir), 0.0001);
        float sunPow = max(uSunIntensity, 0.25);
        sky += vec3(1.0, 0.90, 0.68) * pow(sunDot, 14.0) * 0.42 * sunPow;
        sky += vec3(1.0, 0.98, 0.90) * smoothstep(0.992, 0.998, sunDot) * sunPow;

        // Soft drifting coastal clouds above horizon
        if (dir.y > 0.05) {
            vec2 cUv = dir.xz / (dir.y + 0.28) * 1.4 + vec2(uTime * 0.015, uTime * 0.006);
            float c1 = noise2(cUv * 1.8);
            float c2 = noise2(cUv * 4.1 + vec2(3.7, 1.9));
            float cloud = smoothstep(0.56, 0.86, c1 * 0.65 + c2 * 0.35);
            vec3 cloudCol = mix(uFogColor * 1.15, vec3(1.0, 0.99, 0.96), sunPow * 0.7);
            sky = mix(sky, cloudCol, cloud * 0.48 * smoothstep(0.05, 0.24, dir.y));
        }

        fragColor = vec4(sky, 1.0);
        return;
    }

    // Mode 3: Bright Daylight / Vibrant Sky Dome with Sun Disc (Gameplay)
    if (uSurfaceMode > 2.5 && uSurfaceMode < 3.5) {
        vec3 dir = normalize(vWorldPos - uCamPos + vec3(0.0001));
        float h = clamp(dir.y * 1.35 + 0.12, 0.0001, 1.0);
        vec3 sky = mix(uFogColor, uSkyTopColor, pow(h, 0.62));
        vec3 sunDir = normalize(uLightDir);
        float sunDot = max(dot(dir, sunDir), 0.0001);
        float sunPow = max(uSunIntensity, 0.25);
        sky += vec3(1.0, 0.94, 0.72) * pow(sunDot, 20.0) * 0.45 * sunPow;
        sky += vec3(1.0, 0.99, 0.92) * smoothstep(0.993, 0.9985, sunDot) * sunPow;
        fragColor = vec4(sky, 1.0);
        return;
    }

    vec3 n = normalize(vNormal);
    vec3 l = normalize(uLightDir);
    vec3 v = normalize(uCamPos - vWorldPos + vec3(0.0001));
    vec3 baseCol = uColor * vColor.rgb;
    float outAlpha = uAlpha * vColor.a;

    if (uHasTexture > 0.5) {
        vec4 tex = texture(uBaseTex, vUv);
        baseCol *= tex.rgb;
        outAlpha *= tex.a;
    }

    // Mode 6: Illuminated Coastal Helipad Platform Deck (Non-slip Concrete, Markings & Wet Specular)
    if (uSurfaceMode > 5.5 && uSurfaceMode < 6.5) {
        vec2 p = vWorldPos.xz;
        vec2 tile = fract(p * 0.45);
        float seam = 1.0 - smoothstep(0.014, 0.042, min(min(tile.x, 1.0 - tile.x), min(tile.y, 1.0 - tile.y)));
        float brush = noise2(vec2(p.x * 2.8, p.y * 2.8));
        float r = length(p);

        vec3 padConcrete = vec3(0.16, 0.19, 0.25) * (0.88 + 0.22 * brush);
        padConcrete *= mix(1.0, 0.72, uWetness);

        // Helipad outer safety rings & landing crosshairs
        float outerRing = 1.0 - smoothstep(0.02, 0.14, abs(r - 4.35));
        float innerRing = 1.0 - smoothstep(0.02, 0.10, abs(r - 2.15));
        float stripe = step(0.5, fract((p.x + p.y) * 1.4));
        vec3 yellowPaint = vec3(0.98, 0.76, 0.18);
        vec3 cyanAccent = vec3(0.0, 0.85, 1.0);

        padConcrete = mix(padConcrete, mix(vec3(0.10, 0.12, 0.16), yellowPaint, stripe), outerRing * 0.88);
        padConcrete = mix(padConcrete, cyanAccent, innerRing * 0.55);
        padConcrete += vec3(0.0, 0.55, 0.82) * seam * 0.16;

        // Crisp sky/sun reflection across wet or brushed deck
        float nd = max(dot(n, l), 0.0);
        vec3 reflDir = reflect(-v, vec3(0.0, 1.0, 0.0));
        float deckSpec = pow(max(dot(reflDir, l), 0.0001), mix(24.0, 64.0, uWetness)) * mix(0.28, 0.75, uWetness);
        vec3 litPad = padConcrete * (0.58 + 0.55 * nd * max(uSunIntensity, 0.35)) + vec3(0.95, 0.97, 1.0) * deckSpec;
        fragColor = vec4(litPad, 1.0);
        return;
    }

    // Mode 5: Neon Cyber Accent Platform
    if (uSurfaceMode > 4.5) {
        vec2 p = vWorldPos.xz;
        float gx = abs(fract(p.x * 0.50) - 0.5);
        float gz = abs(fract(p.y * 0.50) - 0.5);
        float gridLine = 1.0 - smoothstep(0.014, 0.055, min(gx, gz));
        float r = length(p);
        vec3 stageBase = vec3(0.07, 0.10, 0.24);
        vec3 cyanGlow = vec3(0.0, 0.90, 1.0) * gridLine * 0.62;
        vec3 goldAura = vec3(0.98, 0.76, 0.22) * (1.0 - smoothstep(1.6, 3.6, r)) * 0.42;
        fragColor = vec4(stageBase + cyanGlow + goldAura, 1.0);
        return;
    }

    // Mode 1: Rich Stylized Island Terrain (Grass/Soil/Sand/Paved Roads)
    if (uSurfaceMode > 0.5 && uSurfaceMode < 1.5) {
        float n1 = noise2(vWorldPos.xz * 0.12);
        float n2 = noise2(vWorldPos.xz * 0.45);
        float rDist = length(vWorldPos.xz);

        vec3 grassLush = baseCol * (0.92 + n1 * 0.34);
        vec3 grassDry = mix(baseCol, vec3(0.58, 0.54, 0.32), 0.28);
        baseCol = mix(grassLush, grassDry, smoothstep(0.45, 0.85, n2));

        float beachMask = smoothstep(uIslandRadius - 14.0, uIslandRadius - 4.0, rDist);
        vec3 sandCol = vec3(0.92, 0.83, 0.58) * (0.94 + 0.12 * n2);
        baseCol = mix(baseCol, sandCol, beachMask);

        float roadX = 1.0 - smoothstep(3.0, 3.6, abs(vWorldPos.x));
        float roadZ = 1.0 - smoothstep(3.0, 3.6, abs(vWorldPos.z));
        float roadMask = clamp(max(roadX, roadZ) * (1.0 - smoothstep(uIslandRadius - 12.0, uIslandRadius - 6.0, rDist)), 0.0, 1.0);
        vec3 asphalt = vec3(0.24, 0.27, 0.33) * (0.92 + 0.15 * n2);
        float dash = step(0.45, fract(vWorldPos.z * 0.18)) * (1.0 - smoothstep(0.08, 0.16, abs(vWorldPos.x)))
                   + step(0.45, fract(vWorldPos.x * 0.18)) * (1.0 - smoothstep(0.08, 0.16, abs(vWorldPos.z)));
        asphalt = mix(asphalt, vec3(0.98, 0.84, 0.36), clamp(dash, 0.0, 1.0));
        baseCol = mix(baseCol, asphalt, roadMask * 0.92);
        baseCol *= mix(1.0, 0.78, uWetness);
    }

    // Mode 2: Stylized Water Shimmer, Coastal Ocean Reflections & Shoreline Foam
    if (uSurfaceMode > 1.5 && uSurfaceMode < 2.5) {
        float ripple = noise2(vWorldPos.xz * 0.24 + vec2(uTime * 0.42, -uTime * 0.28));
        float ripple2 = noise2(vWorldPos.xz * 0.65 - vec2(uTime * 0.20, uTime * 0.32));
        baseCol = baseCol * (0.86 + 0.32 * (ripple * 0.65 + ripple2 * 0.35));
        float rDist = length(vWorldPos.xz);
        float foam = (1.0 - smoothstep(0.0, 2.4, abs(rDist - (uIslandRadius - 2.0)))) * (0.5 + 0.5 * sin(uTime * 3.0 + rDist));
        baseCol = mix(baseCol, vec3(0.94, 0.99, 1.0), foam * 0.62);
        n = normalize(vec3(sin(vWorldPos.x * 0.42 + uTime * 2.2) * 0.14, 1.0, cos(vWorldPos.z * 0.38 + uTime * 1.8) * 0.14));
    }

    float ndotl = max(dot(n, l), 0.0);
    float hemi = n.y * 0.24 + 0.80;
    vec3 halfVec = normalize(l + v);
    float isWater = (uSurfaceMode > 1.5 && uSurfaceMode < 2.5) ? 1.0 : 0.0;
    float specPower = mix(mix(26.0, 56.0, uWetness), 64.0, isWater);
    float specAmt = mix(mix(0.24, 0.55, uWetness), 0.72, isWater);
    float spec = pow(max(dot(n, halfVec), 0.0001), specPower) * specAmt * max(uSunIntensity, 0.35);
    float rim = pow(max(1.0 - max(dot(n, v), 0.0), 0.0001), 3.0) * uRimStrength;

    vec3 skyBounce = uFogColor * 0.20 * max(n.y, 0.0);
    vec3 lit = baseCol * (0.54 * hemi + 0.84 * ndotl * max(uSunIntensity, 0.35)) + skyBounce + vec3(spec) + baseCol * rim;
    vec3 finalCol = mix(baseCol * 0.96, lit, uLightingEnabled) + uEmissive;

    // Atmospheric fog (clamped smoothly; uFogDensity can be modulated by Weather)
    float dist = length(uCamPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-dist * uFogDensity), 0.0, 0.82);
    finalCol = mix(finalCol, uFogColor, fogFactor);

    fragColor = vec4(finalCol, outAlpha);
}
"""
    }
}
