package com.example.engine3d

import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.data.GlbPrimitiveData
import com.example.data.ParsedGlbMesh
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import java.nio.ShortBuffer
import kotlin.math.*

class GpuMesh(vertices: FloatArray, indices: ShortArray) {
    private val vaoId: Int
    private val vboId: Int
    private val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vao = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(2, buffers, 0)
        vaoId = vao[0]
        vboId = buffers[0]
        iboId = buffers[1]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(vertices); position(0)
            }
        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices); position(0)
            }

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, 12)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glDisableVertexAttribArray(3)
        GLES30.glDisableVertexAttribArray(4)
        GLES30.glDisableVertexAttribArray(5)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glVertexAttrib4f(2, 0f, 0f, 0f, 0f)
        GLES30.glVertexAttrib4f(3, 1f, 0f, 0f, 0f)
        GLES30.glVertexAttrib2f(4, 0f, 0f)
        GLES30.glVertexAttrib4f(5, 1f, 1f, 1f, 1f)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        GLES30.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class GpuDynamicLineMesh(maxLines: Int) {
    private val vaoId: Int
    private val vboId: Int
    private val maxVerts = maxLines * 2
    private val floatBuf: FloatBuffer = ByteBuffer.allocateDirect(maxVerts * 3 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    init {
        val vao = IntArray(1)
        val bufs = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, bufs, 0)
        vaoId = vao[0]
        vboId = bufs[0]

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxVerts * 3 * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glDisableVertexAttribArray(3)
        GLES30.glDisableVertexAttribArray(4)
        GLES30.glDisableVertexAttribArray(5)
        GLES30.glBindVertexArray(0)
    }

    fun uploadAndDraw(xyzCoords: FloatArray, vertexCount: Int) {
        val count = vertexCount.coerceIn(0, maxVerts)
        if (count < 2) return
        floatBuf.clear()
        floatBuf.put(xyzCoords, 0, count * 3)
        floatBuf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, count * 3 * 4, floatBuf)
        GLES30.glVertexAttrib3f(1, 0f, 1f, 0f)
        GLES30.glVertexAttrib4f(2, 0f, 0f, 0f, 0f)
        GLES30.glVertexAttrib4f(3, 1f, 0f, 0f, 0f)
        GLES30.glVertexAttrib2f(4, 0f, 0f)
        GLES30.glVertexAttrib4f(5, 1f, 1f, 1f, 1f)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, count)
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class GpuGlbPrimitive(private val prim: GlbPrimitiveData) {
    private val vaoId: Int
    private val vboId: Int
    private val iboId: Int
    val indexCount: Int = prim.indices.size
    val nodeIndex: Int = prim.nodeIndex
    val skinIndex: Int = prim.skinIndex
    val hasSkinning: Boolean = prim.hasSkinning
    val baseColor: FloatArray = prim.baseColor
    val baseColorTextureIndex: Int = prim.baseColorTextureIndex
    val hasVertexColor: Boolean = prim.hasVertexColor
    val isGlassMaterial: Boolean = prim.isGlassMaterial
    val hasMorphTargets: Boolean = prim.morphPositionDeltas.isNotEmpty()

    private val vCount: Int = prim.positions.size / 3
    private val interleaved = FloatArray(vCount * 20)
    private val vBuf: FloatBuffer = ByteBuffer.allocateDirect(interleaved.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    init {
        // Interleave 20 floats per vertex: pos(3), norm(3), joints(4), weights(4), uv(2), color(4)
        for (i in 0 until vCount) {
            val o = i * 20
            interleaved[o + 0] = prim.positions[i * 3]
            interleaved[o + 1] = prim.positions[i * 3 + 1]
            interleaved[o + 2] = prim.positions[i * 3 + 2]
            interleaved[o + 3] = prim.normals.getOrElse(i * 3) { 0f }
            interleaved[o + 4] = prim.normals.getOrElse(i * 3 + 1) { 1f }
            interleaved[o + 5] = prim.normals.getOrElse(i * 3 + 2) { 0f }
            interleaved[o + 6] = prim.joints.getOrElse(i * 4) { 0f }
            interleaved[o + 7] = prim.joints.getOrElse(i * 4 + 1) { 0f }
            interleaved[o + 8] = prim.joints.getOrElse(i * 4 + 2) { 0f }
            interleaved[o + 9] = prim.joints.getOrElse(i * 4 + 3) { 0f }
            interleaved[o + 10] = prim.weights.getOrElse(i * 4) { 1f }
            interleaved[o + 11] = prim.weights.getOrElse(i * 4 + 1) { 0f }
            interleaved[o + 12] = prim.weights.getOrElse(i * 4 + 2) { 0f }
            interleaved[o + 13] = prim.weights.getOrElse(i * 4 + 3) { 0f }
            interleaved[o + 14] = prim.texCoords.getOrElse(i * 2) { 0f }
            interleaved[o + 15] = prim.texCoords.getOrElse(i * 2 + 1) { 0f }
            interleaved[o + 16] = prim.colors.getOrElse(i * 4) { 1f }
            interleaved[o + 17] = prim.colors.getOrElse(i * 4 + 1) { 1f }
            interleaved[o + 18] = prim.colors.getOrElse(i * 4 + 2) { 1f }
            interleaved[o + 19] = prim.colors.getOrElse(i * 4 + 3) { 1f }
        }

        val vao = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vaoId = vao[0]; vboId = bufs[0]; iboId = bufs[1]

        vBuf.clear()
        vBuf.put(interleaved)
        vBuf.position(0)
        val iBuf: IntBuffer = ByteBuffer.allocateDirect(prim.indices.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply {
            put(prim.indices); position(0)
        }

        val usage = if (hasMorphTargets) GLES30.GL_DYNAMIC_DRAW else GLES30.GL_STATIC_DRAW
        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, interleaved.size * 4, vBuf, usage)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, prim.indices.size * 4, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 20 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, stride, 40)
        GLES30.glEnableVertexAttribArray(4)
        GLES30.glVertexAttribPointer(4, 2, GLES30.GL_FLOAT, false, stride, 56)
        GLES30.glEnableVertexAttribArray(5)
        GLES30.glVertexAttribPointer(5, 4, GLES30.GL_FLOAT, false, stride, 64)
        GLES30.glBindVertexArray(0)
    }

    fun applyMorphWeights(morphWeights: FloatArray) {
        if (!hasMorphTargets || morphWeights.isEmpty()) return
        val targets = prim.morphPositionDeltas
        val activeCount = min(targets.size, morphWeights.size)
        for (i in 0 until vCount) {
            var px = prim.positions[i * 3]
            var py = prim.positions[i * 3 + 1]
            var pz = prim.positions[i * 3 + 2]
            for (t in 0 until activeCount) {
                val w = morphWeights[t]
                if (abs(w) > 0.0005f) {
                    val delta = targets[t]
                    px += w * delta[i * 3]
                    py += w * delta[i * 3 + 1]
                    pz += w * delta[i * 3 + 2]
                }
            }
            val o = i * 20
            interleaved[o] = px
            interleaved[o + 1] = py
            interleaved[o + 2] = pz
        }
        vBuf.clear()
        vBuf.put(interleaved)
        vBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, interleaved.size * 4, vBuf)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        GLES30.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class GpuGlbModel(val parsed: ParsedGlbMesh, maxTextureDim: Int = 512) {
    val primitives: List<GpuGlbPrimitive> = parsed.primitives.map { GpuGlbPrimitive(it) }
    val textureIds: IntArray
    val uploadedTextureCount: Int
    val triangleCount: Int = primitives.sumOf { it.indexCount / 3 }

    init {
        val imgCount = parsed.textureImages.size
        textureIds = if (imgCount > 0) IntArray(imgCount) else intArrayOf()
        var uploaded = 0
        if (imgCount > 0) {
            val gen = IntArray(imgCount)
            GLES30.glGenTextures(imgCount, gen, 0)
            for (i in 0 until imgCount) {
                val bytes = parsed.textureImages[i]
                if (bytes.isEmpty()) {
                    GLES30.glDeleteTextures(1, intArrayOf(gen[i]), 0)
                    continue
                }
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > maxTextureDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                if (bmp != null) {
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gen[i])
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
                    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
                    GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
                    GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                    bmp.recycle()
                    textureIds[i] = gen[i]
                    uploaded++
                } else {
                    GLES30.glDeleteTextures(1, intArrayOf(gen[i]), 0)
                }
            }
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        }
        uploadedTextureCount = uploaded
    }

    fun dispose() {
        primitives.forEach { it.dispose() }
        val nonZero = textureIds.filter { it != 0 }.toIntArray()
        if (nonZero.isNotEmpty()) {
            GLES30.glDeleteTextures(nonZero.size, nonZero, 0)
        }
    }
}

class ProceduralMeshLibrary {
    val unitBox: GpuMesh = createChamferedBox(0.08f) // Smooth beveled edges instead of sharp ugly cubes!
    val sharpBox: GpuMesh = createBox()
    val unitSphere: GpuMesh = createSphere(16, 22)
    val unitCylinder: GpuMesh = createCylinder(18)
    val unitCone: GpuMesh = createCone(18)
    val unitPrism: GpuMesh = createPitchedRoofPrism()
    val capsuleLimb: GpuMesh = createCapsule(10, 14)
    val torsoMesh: GpuMesh = createSculptedTorso()
    val rockMesh: GpuMesh = createBoulder(10, 14)
    val carBodyMesh: GpuMesh = createSleekSportsCarBody()
    val terrainDisc: GpuMesh = createIslandDisc(36, 56)
    val skyDome: GpuMesh = createSkyDome(14, 28)
    val shadowDisc: GpuMesh = createFlatDisc(20)
    val waterGrid: GpuMesh = createSubdividedPlane(32, 32)
    val openCylinder: GpuMesh = createOpenCylinder(32)

    fun dispose() {
        listOf(
            unitBox, sharpBox, unitSphere, unitCylinder, unitCone,
            unitPrism, capsuleLimb, torsoMesh, rockMesh, carBodyMesh,
            terrainDisc, skyDome, shadowDisc, waterGrid, openCylinder
        ).forEach { it.dispose() }
    }

    private fun createBox(): GpuMesh {
        val p = 0.5f
        val v = floatArrayOf(
            -p,-p, p, 0f,0f,1f,   p,-p, p, 0f,0f,1f,   p, p, p, 0f,0f,1f,  -p, p, p, 0f,0f,1f,
             p,-p,-p, 0f,0f,-1f, -p,-p,-p, 0f,0f,-1f, -p, p,-p, 0f,0f,-1f,  p, p,-p, 0f,0f,-1f,
            -p, p, p, 0f,1f,0f,   p, p, p, 0f,1f,0f,   p, p,-p, 0f,1f,0f,  -p, p,-p, 0f,1f,0f,
            -p,-p,-p, 0f,-1f,0f,  p,-p,-p, 0f,-1f,0f,  p,-p, p, 0f,-1f,0f, -p,-p, p, 0f,-1f,0f,
             p,-p, p, 1f,0f,0f,   p,-p,-p, 1f,0f,0f,   p, p,-p, 1f,0f,0f,   p, p, p, 1f,0f,0f,
            -p,-p,-p,-1f,0f,0f,  -p,-p, p,-1f,0f,0f,  -p, p, p,-1f,0f,0f,  -p, p,-p,-1f,0f,0f
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val base = (f * 4).toShort()
            idx[f * 6 + 0] = base; idx[f * 6 + 1] = (base + 1).toShort(); idx[f * 6 + 2] = (base + 2).toShort()
            idx[f * 6 + 3] = base; idx[f * 6 + 4] = (base + 2).toShort(); idx[f * 6 + 5] = (base + 3).toShort()
        }
        return GpuMesh(v, idx)
    }

    // Smooth chamfered/rounded-edge block via spherified 6-subdivision cube
    private fun createChamferedBox(bevel: Float): GpuMesh {
        val segs = 3
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        val dirs = arrayOf(
            floatArrayOf(0f,0f,1f, 1f,0f,0f, 0f,1f,0f),
            floatArrayOf(0f,0f,-1f,-1f,0f,0f, 0f,1f,0f),
            floatArrayOf(0f,1f,0f, 1f,0f,0f, 0f,0f,-1f),
            floatArrayOf(0f,-1f,0f, 1f,0f,0f, 0f,0f,1f),
            floatArrayOf(1f,0f,0f, 0f,0f,-1f, 0f,1f,0f),
            floatArrayOf(-1f,0f,0f, 0f,0f,1f, 0f,1f,0f)
        )
        val inner = 0.5f - bevel
        for (d in dirs) {
            val baseIdx = verts.size / 6
            for (iy in 0..segs) {
                val fy = (iy.toFloat() / segs) * 2f - 1f
                for (ix in 0..segs) {
                    val fx = (ix.toFloat() / segs) * 2f - 1f
                    val sx = d[0] * 0.5f + d[3] * fx * 0.5f + d[6] * fy * 0.5f
                    val sy = d[1] * 0.5f + d[4] * fx * 0.5f + d[7] * fy * 0.5f
                    val sz = d[2] * 0.5f + d[5] * fx * 0.5f + d[8] * fy * 0.5f
                    val cx = sx.coerceIn(-inner, inner)
                    val cy = sy.coerceIn(-inner, inner)
                    val cz = sz.coerceIn(-inner, inner)
                    var nx = sx - cx; var ny = sy - cy; var nz = sz - cz
                    val nl = sqrt(nx * nx + ny * ny + nz * nz)
                    if (nl > 1e-4f) {
                        nx /= nl; ny /= nl; nz /= nl
                    } else {
                        nx = d[0]; ny = d[1]; nz = d[2]
                    }
                    verts.addAll(listOf(cx + nx * bevel, cy + ny * bevel, cz + nz * bevel, nx, ny, nz))
                }
            }
            for (iy in 0 until segs) {
                for (ix in 0 until segs) {
                    val a = (baseIdx + iy * (segs + 1) + ix).toShort()
                    val b = (baseIdx + (iy + 1) * (segs + 1) + ix).toShort()
                    inds.addAll(listOf(a, (a + 1).toShort(), b, (a + 1).toShort(), (b + 1).toShort(), b))
                }
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createCapsule(rings: Int, slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..rings) {
            val t = i.toFloat() / rings
            val phi = PI * t
            val r = sin(phi).toFloat() * 0.48f
            val y = cos(phi).toFloat() * 0.50f
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val nx = (sin(phi) * cos(theta)).toFloat()
                val ny = cos(phi).toFloat()
                val nz = (sin(phi) * sin(theta)).toFloat()
                verts.addAll(listOf(r * cos(theta).toFloat(), y, r * sin(theta).toFloat(), nx, ny, nz))
            }
        }
        for (i in 0 until rings) {
            for (j in 0 until slices) {
                val a = (i * (slices + 1) + j).toShort()
                val b = ((i + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), (a + 1).toShort(), b, (b + 1).toShort()))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    // Athletic tapered humanoid chest/waist armor mesh
    private fun createSculptedTorso(): GpuMesh {
        val slices = 18
        val profY = floatArrayOf(-0.48f, -0.35f, -0.10f, 0.15f, 0.35f, 0.48f)
        val profRx = floatArrayOf(0.32f, 0.36f, 0.34f, 0.46f, 0.48f, 0.24f)
        val profRz = floatArrayOf(0.24f, 0.28f, 0.26f, 0.33f, 0.30f, 0.20f)
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (r in profY.indices) {
            for (j in 0..slices) {
                val a = (2.0 * PI * j / slices).toFloat()
                val cx = cos(a); val sz = sin(a)
                val x = cx * profRx[r]
                val z = sz * profRz[r]
                val ny = when (r) {
                    0 -> -0.6f; profY.lastIndex -> 0.7f; else -> 0.1f
                }
                val nl = sqrt(cx * cx + ny * ny + sz * sz)
                verts.addAll(listOf(x, profY[r], z, cx / nl, ny / nl, sz / nl))
            }
        }
        for (r in 0 until profY.lastIndex) {
            for (j in 0 until slices) {
                val a = (r * (slices + 1) + j).toShort()
                val b = ((r + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, (a + 1).toShort(), b, (a + 1).toShort(), (b + 1).toShort(), b))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    // Pitched triangular prism roof
    private fun createPitchedRoofPrism(): GpuMesh {
        val v = floatArrayOf(
            // Left slope
            -0.5f, -0.5f, 0.5f, -0.7f, 0.7f, 0f,
            0f, 0.5f, 0.5f, -0.7f, 0.7f, 0f,
            0f, 0.5f, -0.5f, -0.7f, 0.7f, 0f,
            -0.5f, -0.5f, -0.5f, -0.7f, 0.7f, 0f,
            // Right slope
            0.5f, -0.5f, -0.5f, 0.7f, 0.7f, 0f,
            0f, 0.5f, -0.5f, 0.7f, 0.7f, 0f,
            0f, 0.5f, 0.5f, 0.7f, 0.7f, 0f,
            0.5f, -0.5f, 0.5f, 0.7f, 0.7f, 0f,
            // Front gable
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
            0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
            0f, 0.5f, 0.5f, 0f, 0f, 1f,
            // Back gable
            0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            0f, 0.5f, -0.5f, 0f, 0f, -1f
        )
        val idx = shortArrayOf(
            0, 1, 2, 0, 2, 3,
            4, 5, 6, 4, 6, 7,
            8, 9, 10,
            11, 12, 13
        )
        return GpuMesh(v, idx)
    }

    // Sleek sculpted aerodynamic sports car body (no box silhouettes!)
    private fun createSleekSportsCarBody(): GpuMesh {
        val segsZ = 8
        val profZ = floatArrayOf(-0.50f, -0.44f, -0.25f, -0.10f, 0.14f, 0.34f, 0.45f, 0.50f)
        val profH = floatArrayOf(0.24f, 0.46f, 0.56f, 0.96f, 0.98f, 0.72f, 0.68f, 0.42f)
        val profW = floatArrayOf(0.42f, 0.48f, 0.50f, 0.44f, 0.44f, 0.50f, 0.49f, 0.45f)
        val slices = 12
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()

        for (iz in profZ.indices) {
            val z = profZ[iz]
            val w = profW[iz]
            val h = profH[iz]
            for (j in 0..slices) {
                val a = (PI * j / slices).toFloat() // arch over top from left(-w) to right(+w)
                val x = -cos(a) * w
                val y = sin(a) * h - 0.35f
                val nx = -cos(a)
                val ny = sin(a)
                val nz = if (iz == 0) -0.45f else if (iz == segsZ - 1) 0.45f else 0f
                val nl = sqrt(nx * nx + ny * ny + nz * nz)
                verts.addAll(listOf(x, y, z, nx / nl, ny / nl, nz / nl))
            }
        }
        for (iz in 0 until profZ.lastIndex) {
            for (j in 0 until slices) {
                val a = (iz * (slices + 1) + j).toShort()
                val b = ((iz + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), (a + 1).toShort(), b, (b + 1).toShort()))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createBoulder(stacks: Int, slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..stacks) {
            val phi = PI * i / stacks
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val bump = 0.78f + 0.24f * sin(phi * 3.0 + theta * 2.0).toFloat() * cos(theta * 3.0).toFloat()
                val nx = (sin(phi) * cos(theta)).toFloat()
                val ny = cos(phi).toFloat()
                val nz = (sin(phi) * sin(theta)).toFloat()
                verts.addAll(listOf(nx * 0.5f * bump, ny * 0.44f * bump, nz * 0.5f * bump, nx, ny, nz))
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * (slices + 1) + j).toShort()
                val b = ((i + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), (a + 1).toShort(), b, (b + 1).toShort()))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    // Circular rolling island terrain disc (normalized radius 1.0, flat central combat plateau + rolling coast)
    private fun createIslandDisc(rings: Int, slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (rIdx in 0..rings) {
            val r = rIdx.toFloat() / rings
            for (s in 0..slices) {
                val a = (2.0 * PI * s / slices).toFloat()
                val x = cos(a) * r
                val z = sin(a) * r
                // Smoothly slope coastline down below water at r > 0.88, keep combat zone flat at y=0
                val y = when {
                    r < 0.72f -> 0f
                    r < 0.88f -> 0.25f * sin((r - 0.72f) / 0.16f * PI.toFloat())
                    else -> -((r - 0.88f) / 0.12f).pow(1.4f) * 2.2f
                }
                verts.addAll(listOf(x, y, z, 0f, 1f, 0f))
            }
        }
        for (rIdx in 0 until rings) {
            for (s in 0 until slices) {
                val a = (rIdx * (slices + 1) + s).toShort()
                val b = ((rIdx + 1) * (slices + 1) + s).toShort()
                inds.addAll(listOf(a, (a + 1).toShort(), b, (a + 1).toShort(), (b + 1).toShort(), b))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createSkyDome(stacks: Int, slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..stacks) {
            val phi = (PI * 0.55) * i / stacks
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val x = (sin(phi) * cos(theta)).toFloat()
                val y = cos(phi).toFloat() - 0.08f
                val z = (sin(phi) * sin(theta)).toFloat()
                verts.addAll(listOf(x, y, z, -x, -y, -z))
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * (slices + 1) + j).toShort()
                val b = ((i + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, (a + 1).toShort(), b, (a + 1).toShort(), (b + 1).toShort(), b))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createFlatDisc(slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        verts.addAll(listOf(0f, 0f, 0f, 0f, 1f, 0f))
        for (i in 0..slices) {
            val a = (2.0 * PI * i / slices).toFloat()
            verts.addAll(listOf(cos(a) * 0.5f, 0f, sin(a) * 0.5f, 0f, 1f, 0f))
        }
        for (i in 0 until slices) {
            inds.addAll(listOf(0.toShort(), (1 + i + 1).toShort(), (1 + i).toShort()))
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createSphere(stacks: Int, slices: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..stacks) {
            val phi = PI * i / stacks
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val x = (sin(phi) * cos(theta)).toFloat()
                val y = cos(phi).toFloat()
                val z = (sin(phi) * sin(theta)).toFloat()
                verts.addAll(listOf(x * 0.5f, y * 0.5f, z * 0.5f, x, y, z))
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * (slices + 1) + j).toShort()
                val b = ((i + 1) * (slices + 1) + j).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), (a + 1).toShort(), b, (b + 1).toShort()))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createCylinder(segs: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            val c = cos(a); val s = sin(a)
            verts.addAll(listOf(c * 0.5f, -0.5f, s * 0.5f, c, 0f, s))
            verts.addAll(listOf(c * 0.5f, 0.5f, s * 0.5f, c, 0f, s))
        }
        for (i in 0 until segs) {
            val k = (i * 2).toShort()
            inds.addAll(listOf(k, (k + 1).toShort(), (k + 2).toShort(), (k + 1).toShort(), (k + 3).toShort(), (k + 2).toShort()))
        }
        val topCenter = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f))
        for (i in 0..segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            verts.addAll(listOf(cos(a) * 0.5f, 0.5f, sin(a) * 0.5f, 0f, 1f, 0f))
        }
        for (i in 0 until segs) {
            inds.addAll(listOf(topCenter, (topCenter + 1 + i + 1).toShort(), (topCenter + 1 + i).toShort()))
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createOpenCylinder(segs: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (i in 0..segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            val c = cos(a); val s = sin(a)
            verts.addAll(listOf(c, 0f, s, -c, 0f, -s))
            verts.addAll(listOf(c, 1f, s, -c, 0f, -s))
        }
        for (i in 0 until segs) {
            val k = (i * 2).toShort()
            inds.addAll(listOf(k, (k + 2).toShort(), (k + 1).toShort(), (k + 1).toShort(), (k + 2).toShort(), (k + 3).toShort()))
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createCone(segs: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        val tipIdx = 0.toShort()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f))
        for (i in 0..segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            val c = cos(a); val s = sin(a)
            verts.addAll(listOf(c * 0.5f, -0.5f, s * 0.5f, c, 0.5f, s))
        }
        for (i in 0 until segs) {
            inds.addAll(listOf(tipIdx, (1 + i + 1).toShort(), (1 + i).toShort()))
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun createSubdividedPlane(nx: Int, nz: Int): GpuMesh {
        val verts = mutableListOf<Float>()
        val inds = mutableListOf<Short>()
        for (z in 0..nz) {
            for (x in 0..nx) {
                val fx = (x.toFloat() / nx) - 0.5f
                val fz = (z.toFloat() / nz) - 0.5f
                verts.addAll(listOf(fx, 0f, fz, 0f, 1f, 0f))
            }
        }
        for (z in 0 until nz) {
            for (x in 0 until nx) {
                val a = (z * (nx + 1) + x).toShort()
                val b = ((z + 1) * (nx + 1) + x).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), (a + 1).toShort(), b, (b + 1).toShort()))
            }
        }
        return GpuMesh(verts.toFloatArray(), inds.toShortArray())
    }
}
