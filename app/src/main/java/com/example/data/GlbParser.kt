package com.example.data

import android.opengl.Matrix
import com.example.engine3d.AnimState
import com.example.engine3d.Quat
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

data class GlbNodeDef(
    val index: Int,
    val name: String,
    val children: IntArray,
    val meshIndex: Int,
    val skinIndex: Int,
    val translation: FloatArray, // 3
    val rotation: FloatArray,    // 4 (x,y,z,w)
    val scale: FloatArray,       // 3
    val localMatrix: FloatArray? // 16 if explicit matrix given
)

data class GlbSkinDef(
    val joints: IntArray,
    val inverseBindMatrices: FloatArray // joints.size * 16
)

data class GlbAnimChannel(
    val nodeIndex: Int,
    val path: String, // "translation", "rotation", "scale", "weights"
    val times: FloatArray,
    val values: FloatArray,
    val isCubicSpline: Boolean
)

data class GlbAnimationClip(
    val name: String,
    val duration: Float,
    val channels: List<GlbAnimChannel>
)

data class GlbPrimitiveData(
    val positions: FloatArray, // 3 * vCount
    val normals: FloatArray,   // 3 * vCount
    val joints: FloatArray,    // 4 * vCount (float indices)
    val weights: FloatArray,   // 4 * vCount
    val texCoords: FloatArray, // 2 * vCount
    val colors: FloatArray,    // 4 * vCount
    val indices: IntArray,
    val baseColor: FloatArray, // 4 (r,g,b,a)
    val nodeIndex: Int,
    val skinIndex: Int,
    val hasSkinning: Boolean,
    val hasTexCoords: Boolean = false,
    val hasVertexColor: Boolean = false,
    val baseColorTextureIndex: Int = -1,
    val isGlassMaterial: Boolean = false,
    val morphPositionDeltas: List<FloatArray> = emptyList(),
    val defaultMorphWeights: FloatArray = floatArrayOf()
)

data class ParsedGlbMesh(
    val primitives: List<GlbPrimitiveData>,
    val nodes: List<GlbNodeDef>,
    val rootNodes: IntArray,
    val skins: List<GlbSkinDef>,
    val animations: List<GlbAnimationClip>,
    val animationNames: List<String>,
    val minY: Float,
    val maxY: Float,
    val extentXZ: Float,
    val rightHandNodeIndex: Int = -1,
    val headNodeIndex: Int = -1,
    val spineNodeIndex: Int = -1,
    val textureImages: List<ByteArray> = emptyList()
) {
    val isRenderable: Boolean get() = primitives.isNotEmpty()
    val modelHeight: Float get() = (maxY - minY).coerceAtLeast(0.01f)
}

/**
 * Per-instance animation mixer so multiple bots, allies, pets, and lobby models
 * never share playback clocks or clip crossfade states.
 */
class GlbAnimationMixer {
    private var currentClip: GlbAnimationClip? = null
    private var prevClip: GlbAnimationClip? = null
    private var clipTimeSec: Float = 0f
    private var prevClipTimeSec: Float = 0f
    private var blendElapsed: Float = 1f
    private var blendDuration: Float = 0.2f

    fun step(
        parsed: ParsedGlbMesh,
        state: AnimState,
        dt: Float,
        playbackRate: Float = 1.0f
    ): Pair<Array<FloatArray>, FloatArray> {
        val targetClip = GlbParser.selectClip(parsed, state)
        if (targetClip?.name != currentClip?.name) {
            prevClip = currentClip
            prevClipTimeSec = clipTimeSec
            currentClip = targetClip
            clipTimeSec = 0f
            blendDuration = blendTimeFor(state)
            blendElapsed = if (prevClip != null) 0f else blendDuration
        }
        val safeDt = dt.coerceIn(0f, 0.1f)
        clipTimeSec += safeDt * playbackRate
        prevClipTimeSec += safeDt
        if (blendElapsed < blendDuration) {
            blendElapsed = (blendElapsed + safeDt).coerceAtMost(blendDuration)
        }

        val alpha = if (blendDuration > 1e-4f && prevClip != null) {
            (blendElapsed / blendDuration).coerceIn(0f, 1f)
        } else 1f

        val worldMats = GlbParser.computeNodeWorldMatricesBlended(
            nodes = parsed.nodes,
            rootNodes = parsed.rootNodes,
            prevClip = prevClip,
            prevTimeSec = prevClipTimeSec,
            currClip = currentClip,
            currTimeSec = clipTimeSec,
            blendAlpha = alpha
        )

        val morphCount = parsed.primitives.maxOfOrNull { it.morphPositionDeltas.size } ?: 0
        val morphWeights = if (morphCount > 0) {
            GlbParser.sampleMorphWeights(
                clip = currentClip,
                timeSec = clipTimeSec,
                targetCount = morphCount,
                fallback = parsed.primitives.firstOrNull { it.defaultMorphWeights.isNotEmpty() }?.defaultMorphWeights
            )
        } else floatArrayOf()

        return worldMats to morphWeights
    }

    private fun blendTimeFor(state: AnimState): Float = when (state) {
        AnimState.DEATH, AnimState.KNOCKED -> 0.05f
        AnimState.RELOAD, AnimState.FIRE, AnimState.AIM -> 0.10f
        AnimState.SPRINT, AnimState.TAC_SPRINT -> 0.15f
        else -> 0.20f
    }
}

object GlbParser {
    private const val GLTF_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun parse(bytes: ByteArray): ParsedGlbMesh? {
        return runCatching {
            if (bytes.size < 20) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bb.int != GLTF_MAGIC) return null
            if (bb.int != 2) return null
            bb.int // total length

            var jsonBytes: ByteArray? = null
            var binBytes: ByteArray? = null

            while (bb.remaining() >= 8) {
                val chunkLen = bb.int
                val chunkType = bb.int
                if (chunkLen < 0 || chunkLen > bb.remaining()) break
                val data = ByteArray(chunkLen)
                bb.get(data)
                when (chunkType) {
                    CHUNK_JSON -> jsonBytes = data
                    CHUNK_BIN -> binBytes = data
                }
            }

            val jsonStr = jsonBytes?.toString(Charsets.UTF_8) ?: return null
            val root = JSONObject(jsonStr)

            // Skip Draco-compressed files gracefully if encountered
            val extRequired = root.optJSONArray("extensionsRequired")
            if (extRequired != null) {
                for (i in 0 until extRequired.length()) {
                    if (extRequired.optString(i).contains("draco", ignoreCase = true)) {
                        return null
                    }
                }
            }

            val bin = binBytes ?: return null
            val binBuf = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
            val accessors = root.optJSONArray("accessors") ?: return null
            val bufferViews = root.optJSONArray("bufferViews") ?: return null

            fun numComponents(type: String): Int = when (type) {
                "SCALAR" -> 1
                "VEC2" -> 2
                "VEC3" -> 3
                "VEC4" -> 4
                "MAT4" -> 16
                else -> 1
            }

            fun componentSize(compType: Int): Int = when (compType) {
                5120, 5121 -> 1
                5122, 5123 -> 2
                5125, 5126 -> 4
                else -> 4
            }

            fun readAccessorAsFloats(accIdx: Int): Pair<FloatArray, Int> {
                if (accIdx < 0 || accIdx >= accessors.length()) return floatArrayOf() to 0
                val acc = accessors.getJSONObject(accIdx)
                val bvIdx = acc.optInt("bufferView", -1)
                val count = acc.getInt("count")
                val compType = acc.getInt("componentType")
                val normalized = acc.optBoolean("normalized", false)
                val compCount = numComponents(acc.getString("type"))
                if (bvIdx < 0) return FloatArray(count * compCount) to compCount

                val bv = bufferViews.getJSONObject(bvIdx)
                val byteOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val elemBytes = compCount * componentSize(compType)
                val stride = bv.optInt("byteStride", elemBytes).coerceAtLeast(elemBytes)
                val out = FloatArray(count * compCount)

                for (i in 0 until count) {
                    val base = byteOffset + i * stride
                    if (base + elemBytes > bin.size) break
                    for (c in 0 until compCount) {
                        val pos = base + c * componentSize(compType)
                        val v = when (compType) {
                            5126 -> binBuf.getFloat(pos)
                            5121 -> {
                                val u = (bin[pos].toInt() and 0xFF).toFloat()
                                if (normalized) u / 255f else u
                            }
                            5123 -> {
                                val u = (binBuf.getShort(pos).toInt() and 0xFFFF).toFloat()
                                if (normalized) u / 65535f else u
                            }
                            5120 -> {
                                val s = bin[pos].toFloat()
                                if (normalized) max(s / 127f, -1f) else s
                            }
                            5122 -> {
                                val s = binBuf.getShort(pos).toFloat()
                                if (normalized) max(s / 32767f, -1f) else s
                            }
                            else -> 0f
                        }
                        out[i * compCount + c] = v
                    }
                }
                return out to compCount
            }

            fun readIndices(accIdx: Int, vertexCount: Int): IntArray {
                if (accIdx < 0) return IntArray(vertexCount) { it }
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val count = acc.getInt("count")
                val compType = acc.getInt("componentType")
                val offset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val out = IntArray(count)
                for (i in 0 until count) {
                    out[i] = when (compType) {
                        5121 -> (bin[offset + i].toInt() and 0xFF)
                        5123 -> (binBuf.getShort(offset + i * 2).toInt() and 0xFFFF)
                        5125 -> binBuf.getInt(offset + i * 4)
                        else -> 0
                    }
                }
                return out
            }

            // Extract Embedded Texture Images
            val imagesJson = root.optJSONArray("images")
            val textureImages = mutableListOf<ByteArray>()
            if (imagesJson != null) {
                for (i in 0 until imagesJson.length()) {
                    val img = imagesJson.getJSONObject(i)
                    val bvIdx = img.optInt("bufferView", -1)
                    if (bvIdx in 0 until bufferViews.length()) {
                        val bv = bufferViews.getJSONObject(bvIdx)
                        val offset = bv.optInt("byteOffset", 0)
                        val length = bv.optInt("byteLength", 0)
                        if (offset >= 0 && length > 0 && offset + length <= bin.size) {
                            textureImages.add(bin.copyOfRange(offset, offset + length))
                        } else {
                            textureImages.add(byteArrayOf())
                        }
                    } else {
                        textureImages.add(byteArrayOf())
                    }
                }
            }

            val texturesJson = root.optJSONArray("textures")
            val textureToImage = if (texturesJson != null) {
                IntArray(texturesJson.length()) { idx ->
                    texturesJson.getJSONObject(idx).optInt("source", -1)
                }
            } else intArrayOf()

            // Parse Materials (baseColorFactor + baseColorTexture + glass detection)
            val materialsJson = root.optJSONArray("materials")
            val materialColors = mutableListOf<FloatArray>()
            val materialTexIdx = mutableListOf<Int>()
            val materialIsGlass = mutableListOf<Boolean>()
            if (materialsJson != null) {
                for (i in 0 until materialsJson.length()) {
                    val mat = materialsJson.getJSONObject(i)
                    val matName = mat.optString("name", "").lowercase()
                    val alphaMode = mat.optString("alphaMode", "OPAQUE")
                    val pbr = mat.optJSONObject("pbrMetallicRoughness")
                    val factor = pbr?.optJSONArray("baseColorFactor")
                    val isGlass = alphaMode == "BLEND" ||
                        matName.contains("glass") ||
                        matName.contains("window") ||
                        matName.contains("windshield")
                    materialIsGlass.add(isGlass)

                    if (factor != null && factor.length() >= 4) {
                        val aVal = if (isGlass) min(factor.getDouble(3).toFloat(), 0.48f) else factor.getDouble(3).toFloat()
                        materialColors.add(
                            floatArrayOf(
                                factor.getDouble(0).toFloat(),
                                factor.getDouble(1).toFloat(),
                                factor.getDouble(2).toFloat(),
                                aVal
                            )
                        )
                    } else {
                        val defaultCol = if (isGlass) {
                            floatArrayOf(0.55f, 0.78f, 0.92f, 0.45f)
                        } else {
                            floatArrayOf(0.86f, 0.88f, 0.92f, 1.0f)
                        }
                        materialColors.add(defaultCol)
                    }

                    val texObj = pbr?.optJSONObject("baseColorTexture")
                    val tIdx = texObj?.optInt("index", -1) ?: -1
                    val imgIdx = if (tIdx in textureToImage.indices) textureToImage[tIdx] else -1
                    materialTexIdx.add(if (imgIdx in textureImages.indices && textureImages[imgIdx].isNotEmpty()) imgIdx else -1)
                }
            }

            // Parse Nodes
            val nodesJson = root.optJSONArray("nodes") ?: JSONArray()
            val nodes = mutableListOf<GlbNodeDef>()
            for (i in 0 until nodesJson.length()) {
                val n = nodesJson.getJSONObject(i)
                val chArr = n.optJSONArray("children")
                val children = if (chArr != null) IntArray(chArr.length()) { chArr.getInt(it) } else intArrayOf()
                val tArr = n.optJSONArray("translation")
                val t = if (tArr != null && tArr.length() == 3) {
                    floatArrayOf(tArr.getDouble(0).toFloat(), tArr.getDouble(1).toFloat(), tArr.getDouble(2).toFloat())
                } else floatArrayOf(0f, 0f, 0f)
                val rArr = n.optJSONArray("rotation")
                val r = if (rArr != null && rArr.length() == 4) {
                    floatArrayOf(rArr.getDouble(0).toFloat(), rArr.getDouble(1).toFloat(), rArr.getDouble(2).toFloat(), rArr.getDouble(3).toFloat())
                } else floatArrayOf(0f, 0f, 0f, 1f)
                val sArr = n.optJSONArray("scale")
                val s = if (sArr != null && sArr.length() == 3) {
                    floatArrayOf(sArr.getDouble(0).toFloat(), sArr.getDouble(1).toFloat(), sArr.getDouble(2).toFloat())
                } else floatArrayOf(1f, 1f, 1f)
                val mArr = n.optJSONArray("matrix")
                val m = if (mArr != null && mArr.length() == 16) FloatArray(16) { mArr.getDouble(it).toFloat() } else null

                nodes.add(
                    GlbNodeDef(
                        index = i,
                        name = n.optString("name", "node_$i"),
                        children = children,
                        meshIndex = n.optInt("mesh", -1),
                        skinIndex = n.optInt("skin", -1),
                        translation = t,
                        rotation = r,
                        scale = s,
                        localMatrix = m
                    )
                )
            }

            val scenesJson = root.optJSONArray("scenes")
            val sceneIdx = root.optInt("scene", 0)
            val rootNodesArr = scenesJson?.optJSONObject(sceneIdx)?.optJSONArray("nodes")
            val rootNodes = if (rootNodesArr != null) {
                IntArray(rootNodesArr.length()) { rootNodesArr.getInt(it) }
            } else {
                if (nodes.isNotEmpty()) intArrayOf(0) else intArrayOf()
            }

            // Parse Skins
            val skinsJson = root.optJSONArray("skins")
            val skins = mutableListOf<GlbSkinDef>()
            if (skinsJson != null) {
                for (i in 0 until skinsJson.length()) {
                    val s = skinsJson.getJSONObject(i)
                    val jArr = s.getJSONArray("joints")
                    val joints = IntArray(jArr.length()) { jArr.getInt(it) }
                    val ibmAcc = s.optInt("inverseBindMatrices", -1)
                    val ibms = if (ibmAcc >= 0) readAccessorAsFloats(ibmAcc).first else FloatArray(joints.size * 16) { idx ->
                        val c = idx % 16; if (c == 0 || c == 5 || c == 10 || c == 15) 1f else 0f
                    }
                    skins.add(GlbSkinDef(joints, ibms))
                }
            }

            // Parse Animations (translation, rotation, scale, weights)
            val animsJson = root.optJSONArray("animations")
            val animations = mutableListOf<GlbAnimationClip>()
            if (animsJson != null) {
                for (i in 0 until animsJson.length()) {
                    val a = animsJson.getJSONObject(i)
                    val clipName = a.optString("name", "anim_$i")
                    val samplersJson = a.getJSONArray("samplers")
                    val channelsJson = a.getJSONArray("channels")
                    val channels = mutableListOf<GlbAnimChannel>()
                    var maxTime = 0.01f
                    for (c in 0 until channelsJson.length()) {
                        val ch = channelsJson.getJSONObject(c)
                        val target = ch.getJSONObject("target")
                        val targetNode = target.optInt("node", -1)
                        val path = target.optString("path", "")
                        if (targetNode < 0 || path !in listOf("translation", "rotation", "scale", "weights")) continue
                        val sampler = samplersJson.getJSONObject(ch.getInt("sampler"))
                        val times = readAccessorAsFloats(sampler.getInt("input")).first
                        val values = readAccessorAsFloats(sampler.getInt("output")).first
                        val interp = sampler.optString("interpolation", "LINEAR")
                        if (times.isNotEmpty()) {
                            maxTime = max(maxTime, times.last())
                            channels.add(GlbAnimChannel(targetNode, path, times, values, interp == "CUBICSPLINE"))
                        }
                    }
                    animations.add(GlbAnimationClip(clipName, maxTime, channels))
                }
            }

            // Build Mesh Primitives mapped via Nodes
            val meshesJson = root.optJSONArray("meshes") ?: return null
            val primitives = mutableListOf<GlbPrimitiveData>()

            val restWorldMats = computeNodeWorldMatrices(nodes, rootNodes, null, 0f)
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            var maxXZ = 0.01f

            fun computeSmoothNormals(positions: FloatArray, indices: IntArray, vCount: Int): FloatArray {
                val norms = FloatArray(vCount * 3)
                var i = 0
                while (i + 2 < indices.size) {
                    val i0 = indices[i]
                    val i1 = indices[i + 1]
                    val i2 = indices[i + 2]
                    if (i0 < vCount && i1 < vCount && i2 < vCount) {
                        val ax = positions[i0 * 3]; val ay = positions[i0 * 3 + 1]; val az = positions[i0 * 3 + 2]
                        val ux = positions[i1 * 3] - ax; val uy = positions[i1 * 3 + 1] - ay; val uz = positions[i1 * 3 + 2] - az
                        val vx = positions[i2 * 3] - ax; val vy = positions[i2 * 3 + 1] - ay; val vz = positions[i2 * 3 + 2] - az
                        val nx = uy * vz - uz * vy
                        val ny = uz * vx - ux * vz
                        val nz = ux * vy - uy * vx
                        for (vi in intArrayOf(i0, i1, i2)) {
                            norms[vi * 3] += nx
                            norms[vi * 3 + 1] += ny
                            norms[vi * 3 + 2] += nz
                        }
                    }
                    i += 3
                }
                for (vi in 0 until vCount) {
                    val nx = norms[vi * 3]; val ny = norms[vi * 3 + 1]; val nz = norms[vi * 3 + 2]
                    val len = sqrt(nx * nx + ny * ny + nz * nz)
                    if (len > 1e-5f) {
                        norms[vi * 3] = nx / len
                        norms[vi * 3 + 1] = ny / len
                        norms[vi * 3 + 2] = nz / len
                    } else {
                        norms[vi * 3 + 1] = 1f
                    }
                }
                return norms
            }

            fun addMeshForNode(nodeIdx: Int, meshIdx: Int, skinIdx: Int) {
                if (meshIdx < 0 || meshIdx >= meshesJson.length()) return
                val meshObj = meshesJson.getJSONObject(meshIdx)
                val meshWeightsArr = meshObj.optJSONArray("weights")
                val defaultWeights = if (meshWeightsArr != null) {
                    FloatArray(meshWeightsArr.length()) { meshWeightsArr.getDouble(it).toFloat() }
                } else floatArrayOf()

                val primsArr = meshObj.getJSONArray("primitives")
                for (p in 0 until primsArr.length()) {
                    val prim = primsArr.getJSONObject(p)
                    val mode = prim.optInt("mode", 4)
                    if (mode != 4) continue
                    val attrs = prim.getJSONObject("attributes")
                    val posAcc = attrs.optInt("POSITION", -1)
                    if (posAcc < 0) continue

                    val positions = readAccessorAsFloats(posAcc).first
                    val vCount = positions.size / 3
                    if (vCount == 0) continue

                    val indices = readIndices(prim.optInt("indices", -1), vCount)
                    if (indices.isEmpty()) continue

                    val normAcc = attrs.optInt("NORMAL", -1)
                    val normals = if (normAcc >= 0) readAccessorAsFloats(normAcc).first else computeSmoothNormals(positions, indices, vCount)

                    val jAcc = attrs.optInt("JOINTS_0", -1)
                    val wAcc = attrs.optInt("WEIGHTS_0", -1)
                    val hasSkin = skinIdx >= 0 && jAcc >= 0 && wAcc >= 0
                    val joints = if (hasSkin) readAccessorAsFloats(jAcc).first else FloatArray(vCount * 4)
                    val weights = if (hasSkin) readAccessorAsFloats(wAcc).first else FloatArray(vCount * 4) { idx -> if (idx % 4 == 0) 1f else 0f }

                    val uvAcc = attrs.optInt("TEXCOORD_0", -1)
                    val hasUv = uvAcc >= 0
                    val texCoords = if (hasUv) readAccessorAsFloats(uvAcc).first else FloatArray(vCount * 2)

                    val colAcc = attrs.optInt("COLOR_0", -1)
                    val hasColor = colAcc >= 0
                    val colors = if (hasColor) {
                        val (raw, cc) = readAccessorAsFloats(colAcc)
                        if (cc == 4 && raw.size >= vCount * 4) raw
                        else FloatArray(vCount * 4) { idx ->
                            val vi = idx / 4
                            val ch = idx % 4
                            if (ch < cc && vi * cc + ch < raw.size) raw[vi * cc + ch] else 1f
                        }
                    } else FloatArray(vCount * 4) { 1f }

                    // Parse Morph Targets (POSITION deltas)
                    val morphDeltas = mutableListOf<FloatArray>()
                    val targetsArr = prim.optJSONArray("targets")
                    if (targetsArr != null) {
                        for (ti in 0 until targetsArr.length()) {
                            val tObj = targetsArr.getJSONObject(ti)
                            val tPosAcc = tObj.optInt("POSITION", -1)
                            if (tPosAcc >= 0) {
                                val delta = readAccessorAsFloats(tPosAcc).first
                                if (delta.size == positions.size) morphDeltas.add(delta)
                            }
                        }
                    }

                    val matIdx = prim.optInt("material", -1)
                    val baseColor = if (matIdx in materialColors.indices) materialColors[matIdx] else floatArrayOf(0.86f, 0.88f, 0.92f, 1f)
                    val texImgIdx = if (hasUv && matIdx in materialTexIdx.indices) materialTexIdx[matIdx] else -1
                    val isGlass = if (matIdx in materialIsGlass.indices) materialIsGlass[matIdx] else false

                    val nw = restWorldMats.getOrNull(nodeIdx)
                    val skinDef = if (hasSkin) skins.getOrNull(skinIdx) else null
                    val restSkinMats: Array<FloatArray>? = if (skinDef != null && skinDef.joints.isNotEmpty()) {
                        val jCount = skinDef.joints.size
                        Array(jCount) { j ->
                            val outM = FloatArray(16)
                            val jointNode = skinDef.joints[j]
                            val wm = restWorldMats.getOrNull(jointNode)
                            if (wm != null && (j + 1) * 16 <= skinDef.inverseBindMatrices.size) {
                                val ibm = FloatArray(16)
                                System.arraycopy(skinDef.inverseBindMatrices, j * 16, ibm, 0, 16)
                                Matrix.multiplyMM(outM, 0, wm, 0, ibm, 0)
                            } else {
                                Matrix.setIdentityM(outM, 0)
                            }
                            outM
                        }
                    } else null

                    for (vi in 0 until vCount) {
                        val px = positions[vi * 3]
                        val py = positions[vi * 3 + 1]
                        val pz = positions[vi * 3 + 2]
                        val wy: Float
                        val wx: Float
                        val wz: Float
                        if (restSkinMats != null) {
                            var sx = 0f
                            var sy = 0f
                            var sz = 0f
                            var wSum = 0f
                            val jb = vi * 4
                            for (k in 0 until 4) {
                                val w = if (jb + k < weights.size) weights[jb + k] else 0f
                                if (w > 0.001f) {
                                    val ji = (if (jb + k < joints.size) joints[jb + k] else 0f).toInt().coerceIn(0, restSkinMats.lastIndex)
                                    val m = restSkinMats[ji]
                                    sx += w * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                                    sy += w * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                                    sz += w * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                                    wSum += w
                                }
                            }
                            if (wSum > 0.001f) {
                                wx = sx / wSum
                                wy = sy / wSum
                                wz = sz / wSum
                            } else {
                                wx = px; wy = py; wz = pz
                            }
                        } else if (nw != null) {
                            wx = nw[0] * px + nw[4] * py + nw[8] * pz + nw[12]
                            wy = nw[1] * px + nw[5] * py + nw[9] * pz + nw[13]
                            wz = nw[2] * px + nw[6] * py + nw[10] * pz + nw[14]
                        } else {
                            wx = px; wy = py; wz = pz
                        }
                        if (wy < minY) minY = wy
                        if (wy > maxY) maxY = wy
                        maxXZ = max(maxXZ, max(abs(wx), abs(wz)))
                    }

                    primitives.add(
                        GlbPrimitiveData(
                            positions = positions,
                            normals = normals,
                            joints = joints,
                            weights = weights,
                            texCoords = texCoords,
                            colors = colors,
                            indices = indices,
                            baseColor = baseColor,
                            nodeIndex = nodeIdx,
                            skinIndex = skinIdx,
                            hasSkinning = hasSkin,
                            hasTexCoords = hasUv,
                            hasVertexColor = hasColor,
                            baseColorTextureIndex = texImgIdx,
                            isGlassMaterial = isGlass,
                            morphPositionDeltas = morphDeltas,
                            defaultMorphWeights = if (defaultWeights.isNotEmpty()) defaultWeights else FloatArray(morphDeltas.size)
                        )
                    )
                }
            }

            if (nodes.isNotEmpty()) {
                for (n in nodes) {
                    if (n.meshIndex >= 0) addMeshForNode(n.index, n.meshIndex, n.skinIndex)
                }
            } else {
                for (m in 0 until meshesJson.length()) {
                    addMeshForNode(0, m, -1)
                }
            }

            if (minY > maxY) { minY = 0f; maxY = 1.8f }

            fun findBone(exactCandidates: List<String>, fallbackSubstrings: List<String>, exclude: String = "end"): Int {
                for (cand in exactCandidates) {
                    val idx = nodes.indexOfFirst { it.name.equals(cand, ignoreCase = true) || it.name.lowercase().endsWith(cand) }
                    if (idx >= 0) return idx
                }
                for (sub in fallbackSubstrings) {
                    val idx = nodes.indexOfFirst {
                        val n = it.name.lowercase()
                        n.contains(sub) && !n.contains(exclude)
                    }
                    if (idx >= 0) return idx
                }
                return -1
            }

            val rightHandIdx = findBone(
                exactCandidates = listOf("mixamorigrighthand", "righthand", "hand.r", "hand_r", "palm.r", "r_hand"),
                fallbackSubstrings = listOf("righthand", "hand.r", "hand_r", "palm.r", "lowerarm.r", "rightforearm")
            )
            val headIdx = findBone(
                exactCandidates = listOf("mixamorighead", "head"),
                fallbackSubstrings = listOf("head")
            )
            val spineIdx = findBone(
                exactCandidates = listOf("mixamorigspine2", "spine2", "chest", "torso", "mixamorigspine1", "spine1", "spine"),
                fallbackSubstrings = listOf("spine2", "chest", "torso", "spine")
            )

            ParsedGlbMesh(
                primitives = primitives,
                nodes = nodes,
                rootNodes = rootNodes,
                skins = skins,
                animations = animations,
                animationNames = animations.map { it.name },
                minY = minY,
                maxY = maxY,
                extentXZ = maxXZ,
                rightHandNodeIndex = rightHandIdx,
                headNodeIndex = headIdx,
                spineNodeIndex = spineIdx,
                textureImages = textureImages
            )
        }.getOrNull()
    }

    fun selectClip(model: ParsedGlbMesh, state: AnimState): GlbAnimationClip? {
        if (model.animations.isEmpty()) return null
        val keywords = when (state) {
            AnimState.IDLE, AnimState.INSPECT -> listOf("idle", "standing", "survey")
            AnimState.WALK, AnimState.CROUCH -> listOf("walk", "sneak", "fly")
            AnimState.SPRINT, AnimState.TAC_SPRINT, AnimState.SLIDE -> listOf("run", "sprint", "fly")
            AnimState.JUMP, AnimState.CLIMB, AnimState.SKYDIVE, AnimState.PARACHUTE -> listOf("jump", "run", "walk", "fly")
            AnimState.EMOTE -> listOf("dance", "wave", "thumbsup", "agree")
            AnimState.FIRE, AnimState.AIM, AnimState.RELOAD -> listOf("punch", "walk", "idle")
            AnimState.DEATH, AnimState.KNOCKED -> listOf("death", "sitting", "sad")
            else -> listOf("idle", "standing", "walk")
        }
        for (kw in keywords) {
            val found = model.animations.firstOrNull { it.name.contains(kw, ignoreCase = true) }
            if (found != null) return found
        }
        return model.animations.firstOrNull { !it.name.contains("tpose", ignoreCase = true) }
            ?: model.animations.firstOrNull()
    }

    fun computeNodeWorldMatrices(
        nodes: List<GlbNodeDef>,
        rootNodes: IntArray,
        clip: GlbAnimationClip?,
        timeSec: Float
    ): Array<FloatArray> = computeNodeWorldMatricesBlended(nodes, rootNodes, null, 0f, clip, timeSec, 1f)

    fun computeNodeWorldMatricesBlended(
        nodes: List<GlbNodeDef>,
        rootNodes: IntArray,
        prevClip: GlbAnimationClip?,
        prevTimeSec: Float,
        currClip: GlbAnimationClip?,
        currTimeSec: Float,
        blendAlpha: Float
    ): Array<FloatArray> {
        val count = nodes.size.coerceAtLeast(1)
        val localMats = Array(count) { FloatArray(16).apply { Matrix.setIdentityM(this, 0) } }
        val worldMats = Array(count) { FloatArray(16).apply { Matrix.setIdentityM(this, 0) } }
        if (nodes.isEmpty()) return worldMats

        val tCurr = Array(count) { nodes[it].translation.copyOf() }
        val rCurr = Array(count) { nodes[it].rotation.copyOf() }
        val sCurr = Array(count) { nodes[it].scale.copyOf() }
        val overridden = BooleanArray(count)

        if (currClip != null && currClip.duration > 0f) {
            val tMod = currTimeSec % currClip.duration
            for (ch in currClip.channels) {
                val ni = ch.nodeIndex
                if (ni !in nodes.indices) continue
                when (ch.path) {
                    "translation" -> { overridden[ni] = true; sampleVec3(ch, tMod, tCurr[ni]) }
                    "scale" -> { overridden[ni] = true; sampleVec3(ch, tMod, sCurr[ni]) }
                    "rotation" -> { overridden[ni] = true; sampleQuat(ch, tMod, rCurr[ni]) }
                }
            }
        }

        if (prevClip != null && prevClip.duration > 0f && blendAlpha < 0.999f) {
            val tPrev = Array(count) { nodes[it].translation.copyOf() }
            val rPrev = Array(count) { nodes[it].rotation.copyOf() }
            val sPrev = Array(count) { nodes[it].scale.copyOf() }
            val prevMod = prevTimeSec % prevClip.duration
            for (ch in prevClip.channels) {
                val ni = ch.nodeIndex
                if (ni !in nodes.indices) continue
                when (ch.path) {
                    "translation" -> { overridden[ni] = true; sampleVec3(ch, prevMod, tPrev[ni]) }
                    "scale" -> { overridden[ni] = true; sampleVec3(ch, prevMod, sPrev[ni]) }
                    "rotation" -> { overridden[ni] = true; sampleQuat(ch, prevMod, rPrev[ni]) }
                }
            }
            val inv = 1f - blendAlpha
            for (i in nodes.indices) {
                if (!overridden[i]) continue
                for (k in 0 until 3) {
                    tCurr[i][k] = tPrev[i][k] * inv + tCurr[i][k] * blendAlpha
                    sCurr[i][k] = sPrev[i][k] * inv + sCurr[i][k] * blendAlpha
                }
                val qP = Quat(rPrev[i][0], rPrev[i][1], rPrev[i][2], rPrev[i][3]).normalized()
                val qC = Quat(rCurr[i][0], rCurr[i][1], rCurr[i][2], rCurr[i][3]).normalized()
                val qB = Quat.slerp(qP, qC, blendAlpha)
                rCurr[i][0] = qB.x; rCurr[i][1] = qB.y; rCurr[i][2] = qB.z; rCurr[i][3] = qB.w
            }
        }

        val rotM = FloatArray(16)
        val trsM = FloatArray(16)
        for (i in nodes.indices) {
            val n = nodes[i]
            if (n.localMatrix != null && !overridden[i]) {
                System.arraycopy(n.localMatrix, 0, localMats[i], 0, 16)
            } else {
                val q = Quat(rCurr[i][0], rCurr[i][1], rCurr[i][2], rCurr[i][3]).normalized()
                q.toMat4(rotM)
                Matrix.setIdentityM(trsM, 0)
                Matrix.translateM(trsM, 0, tCurr[i][0], tCurr[i][1], tCurr[i][2])
                Matrix.multiplyMM(localMats[i], 0, trsM, 0, rotM, 0)
                Matrix.scaleM(localMats[i], 0, sCurr[i][0], sCurr[i][1], sCurr[i][2])
            }
        }

        val visited = BooleanArray(count)
        fun traverse(idx: Int, parentMat: FloatArray?) {
            if (idx !in 0 until count || visited[idx]) return
            visited[idx] = true
            if (parentMat == null) {
                System.arraycopy(localMats[idx], 0, worldMats[idx], 0, 16)
            } else {
                Matrix.multiplyMM(worldMats[idx], 0, parentMat, 0, localMats[idx], 0)
            }
            for (child in nodes[idx].children) {
                traverse(child, worldMats[idx])
            }
        }

        for (r in rootNodes) traverse(r, null)
        for (i in 0 until count) {
            if (!visited[i]) traverse(i, null)
        }
        return worldMats
    }

    fun sampleMorphWeights(
        clip: GlbAnimationClip?,
        timeSec: Float,
        targetCount: Int,
        fallback: FloatArray?
    ): FloatArray {
        val out = FloatArray(targetCount)
        if (fallback != null) {
            for (i in 0 until min(targetCount, fallback.size)) out[i] = fallback[i]
        }
        if (clip == null || clip.duration <= 0f || targetCount <= 0) return out
        val ch = clip.channels.firstOrNull { it.path == "weights" } ?: return out
        val tMod = timeSec % clip.duration
        val (i0, i1, a) = findKeyframeInterval(ch.times, tMod)
        val stride = if (ch.isCubicSpline) targetCount * 3 else targetCount
        val off = if (ch.isCubicSpline) targetCount else 0
        val b0 = i0 * stride + off
        val b1 = i1 * stride + off
        for (k in 0 until targetCount) {
            if (b0 + k < ch.values.size && b1 + k < ch.values.size) {
                out[k] = ch.values[b0 + k] + (ch.values[b1 + k] - ch.values[b0 + k]) * a
            }
        }
        return out
    }

    private fun findKeyframeInterval(times: FloatArray, t: Float): Triple<Int, Int, Float> {
        if (times.size <= 1 || t <= times[0]) return Triple(0, 0, 0f)
        val last = times.size - 1
        if (t >= times[last]) return Triple(last, last, 0f)
        var lo = 0
        var hi = last
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (times[mid] <= t) lo = mid else hi = mid
        }
        val span = (times[hi] - times[lo]).coerceAtLeast(1e-5f)
        val alpha = ((t - times[lo]) / span).coerceIn(0f, 1f)
        return Triple(lo, hi, alpha)
    }

    private fun sampleVec3(ch: GlbAnimChannel, t: Float, out: FloatArray) {
        val (i0, i1, a) = findKeyframeInterval(ch.times, t)
        val stride = if (ch.isCubicSpline) 9 else 3
        val off = if (ch.isCubicSpline) 3 else 0
        val b0 = i0 * stride + off
        val b1 = i1 * stride + off
        if (b0 + 2 >= ch.values.size || b1 + 2 >= ch.values.size) return
        out[0] = ch.values[b0] + (ch.values[b1] - ch.values[b0]) * a
        out[1] = ch.values[b0 + 1] + (ch.values[b1 + 1] - ch.values[b0 + 1]) * a
        out[2] = ch.values[b0 + 2] + (ch.values[b1 + 2] - ch.values[b0 + 2]) * a
    }

    private fun sampleQuat(ch: GlbAnimChannel, t: Float, out: FloatArray) {
        val (i0, i1, a) = findKeyframeInterval(ch.times, t)
        val stride = if (ch.isCubicSpline) 12 else 4
        val off = if (ch.isCubicSpline) 4 else 0
        val b0 = i0 * stride + off
        val b1 = i1 * stride + off
        if (b0 + 3 >= ch.values.size || b1 + 3 >= ch.values.size) return
        val q0 = Quat(ch.values[b0], ch.values[b0 + 1], ch.values[b0 + 2], ch.values[b0 + 3]).normalized()
        val q1 = Quat(ch.values[b1], ch.values[b1 + 1], ch.values[b1 + 2], ch.values[b1 + 3]).normalized()
        val q = Quat.slerp(q0, q1, a)
        out[0] = q.x; out[1] = q.y; out[2] = q.z; out[3] = q.w
    }
}
