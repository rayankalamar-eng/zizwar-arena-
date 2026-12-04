package com.example.engine3d

import kotlin.math.*

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }
    fun distTo(o: Vec3): Float {
        val dx = x - o.x; val dy = y - o.y; val dz = z - o.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
    fun distXZ(o: Vec3): Float {
        val dx = x - o.x; val dz = z - o.z
        return sqrt(dx * dx + dz * dz)
    }
}

data class Quat(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f, val w: Float = 1f) {
    fun normalized(): Quat {
        val len = sqrt(x * x + y * y + z * z + w * w)
        return if (len > 1e-6f) Quat(x / len, y / len, z / len, w / len) else IDENTITY
    }

    fun toMat4(out: FloatArray) {
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z

        out[0] = 1f - 2f * (yy + zz); out[1] = 2f * (xy + wz);      out[2] = 2f * (xz - wy);      out[3] = 0f
        out[4] = 2f * (xy - wz);      out[5] = 1f - 2f * (xx + zz); out[6] = 2f * (yz + wx);      out[7] = 0f
        out[8] = 2f * (xz + wy);      out[9] = 2f * (yz - wx);      out[10] = 1f - 2f * (xx + yy); out[11] = 0f
        out[12] = 0f;                 out[13] = 0f;                 out[14] = 0f;                 out[15] = 1f
    }

    companion object {
        val IDENTITY = Quat(0f, 0f, 0f, 1f)

        fun fromEulerDeg(pitchX: Float, yawY: Float, rollZ: Float): Quat {
            val rx = Math.toRadians(pitchX.toDouble()).toFloat() * 0.5f
            val ry = Math.toRadians(yawY.toDouble()).toFloat() * 0.5f
            val rz = Math.toRadians(rollZ.toDouble()).toFloat() * 0.5f

            val cx = cos(rx); val sx = sin(rx)
            val cy = cos(ry); val sy = sin(ry)
            val cz = cos(rz); val sz = sin(rz)

            return Quat(
                x = sx * cy * cz + cx * sy * sz,
                y = cx * sy * cz - sx * cy * sz,
                z = cx * cy * sz + sx * sy * cz,
                w = cx * cy * cz - sx * sy * sz
            ).normalized()
        }

        fun slerp(a: Quat, b: Quat, tRaw: Float): Quat {
            val t = tRaw.coerceIn(0f, 1f)
            var dot = a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w
            var bx = b.x; var by = b.y; var bz = b.z; var bw = b.w
            if (dot < 0f) {
                dot = -dot
                bx = -bx; by = -by; bz = -bz; bw = -bw
            }
            if (dot > 0.9995f) {
                return Quat(
                    a.x + t * (bx - a.x),
                    a.y + t * (by - a.y),
                    a.z + t * (bz - a.z),
                    a.w + t * (bw - a.w)
                ).normalized()
            }
            val theta0 = acos(dot.coerceIn(-1f, 1f))
            val theta = theta0 * t
            val sinTheta = sin(theta)
            val sinTheta0 = sin(theta0)
            val s0 = cos(theta) - dot * sinTheta / sinTheta0
            val s1 = sinTheta / sinTheta0
            return Quat(
                s0 * a.x + s1 * bx,
                s0 * a.y + s1 * by,
                s0 * a.z + s1 * bz,
                s0 * a.w + s1 * bw
            ).normalized()
        }
    }
}

data class AabbCollider(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val tag: String = "wall"
) {
    fun intersectsCylinder(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float): Boolean {
        if (baseY + height <= minY || baseY >= maxY) return false
        val closestX = cx.coerceIn(minX, maxX)
        val closestZ = cz.coerceIn(minZ, maxZ)
        val dx = cx - closestX
        val dz = cz - closestZ
        return (dx * dx + dz * dz) < (radius * radius)
    }

    fun rayDistance(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float? {
        var tMin = 0f
        var tMax = maxDist

        fun slab(o: Float, d: Float, minB: Float, maxB: Float): Boolean {
            if (abs(d) < 1e-6f) {
                return o in minB..maxB
            }
            var t1 = (minB - o) / d
            var t2 = (maxB - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }

        if (!slab(ox, dx, minX, maxX)) return null
        if (!slab(oy, dy, minY, maxY)) return null
        if (!slab(oz, dz, minZ, maxZ)) return null
        return tMin
    }
}

fun argbToRgbFloats(argb: Long): FloatArray {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    return floatArrayOf(r, g, b)
}
