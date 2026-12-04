package com.example.engine3d

import com.example.model.GameCatalogs
import com.example.model.IslandMapId
import com.example.model.VehicleDefinition
import kotlin.math.*

enum class MeshShape { BOX, SPHERE, CYLINDER, CONE, PRISM, BOULDER, CAPSULE, TERRAIN_DISC }

data class WorldBlock(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val colorHex: Long,
    val emissiveHex: Long = 0L,
    val shape: MeshShape = MeshShape.BOX,
    val rotY: Float = 0f,
    val swayFactor: Float = 0f,
    val collidable: Boolean = true,
    val isFloorOrStair: Boolean = false,
    val alpha: Float = 1f,
    val surfaceMode: Float = 0f
)

data class DoorEntity(
    val id: String,
    val hingeX: Float,
    val y: Float,
    val hingeZ: Float,
    val width: Float,
    val height: Float,
    val thickness: Float,
    val baseRotY: Float,
    var isOpen: Boolean = false,
    var openAngleProgress: Float = 0f
)

data class JumpPad(val x: Float, val y: Float, val z: Float, val radius: Float = 2.2f, val boostY: Float = 18.5f)

enum class LootType { WEAPON, AMMO, MEDKIT, ARMOR, SCOPE, BACKPACK, HELMET, VEST, THROWABLE, CASH }

data class WorldLoot(
    val id: String,
    val type: LootType,
    val weaponId: String? = null,
    val gearLevel: Int = 1,
    val label: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val colorHex: Long,
    var collected: Boolean = false
)

data class BuyStationEntity(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotY: Float = 0f
)

data class BirdEntity(
    val centerX: Float,
    val centerZ: Float,
    val altitude: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float
)

data class MapWorld(
    val mapId: IslandMapId,
    val islandRadius: Float,
    val waterLevel: Float,
    val blocks: List<WorldBlock>,
    val colliders: List<AabbCollider>,
    val doors: MutableList<DoorEntity>,
    val jumpPads: List<JumpPad>,
    val lootItems: MutableList<WorldLoot>,
    val buyStations: List<BuyStationEntity>,
    val birds: List<BirdEntity>,
    val vehicleSpawns: List<Pair<VehicleDefinition, Vec3>>
)

object WorldMapBuilder {
    fun build(mapId: IslandMapId): MapWorld {
        val blocks = mutableListOf<WorldBlock>()
        val colliders = mutableListOf<AabbCollider>()
        val doors = mutableListOf<DoorEntity>()
        val jumpPads = mutableListOf<JumpPad>()
        val loot = mutableListOf<WorldLoot>()
        val buyStations = mutableListOf<BuyStationEntity>()
        var lootSeq = 0

        fun addBlock(b: WorldBlock) {
            blocks.add(b)
            if (b.collidable) {
                val hx = b.sx * 0.5f
                val hy = b.sy * 0.5f
                val hz = b.sz * 0.5f
                colliders.add(
                    AabbCollider(
                        b.x - hx, b.y - hy, b.z - hz,
                        b.x + hx, b.y + hy, b.z + hz,
                        tag = if (b.isFloorOrStair) "floor" else "wall"
                    )
                )
            }
        }

        // Main circular rolling island terrain with shader-driven grass/sand/roads
        val islandRadius = 92f
        val waterLevel = -0.65f
        blocks.add(
            WorldBlock(
                0f, 0f, 0f,
                islandRadius, 1f, islandRadius,
                mapId.groundHex,
                shape = MeshShape.TERRAIN_DISC,
                collidable = false,
                isFloorOrStair = true,
                surfaceMode = 1f
            )
        )
        colliders.add(AabbCollider(-islandRadius, -2f, -islandRadius, islandRadius, 0f, islandRadius, tag = "floor"))

        // Helper to build multi-room enterable houses with doors, windows, stairs & furniture
        fun buildEnterableHouse(cx: Float, cz: Float, wallColor: Long, roofColor: Long, trimColor: Long, twoStory: Boolean) {
            val w = 11f
            val d = 9f
            val h = 3.6f
            val t = 0.35f

            // Raised stone porch foundation
            addBlock(WorldBlock(cx, 0.15f, cz, w + 0.5f, 0.3f, d + 0.5f, 0xFF4A4E5A, collidable = true, isFloorOrStair = true))

            // Corner architectural pillars
            for (px in listOf(cx - w * 0.5f, cx + w * 0.5f)) {
                for (pz in listOf(cz - d * 0.5f, cz + d * 0.5f)) {
                    blocks.add(WorldBlock(px, h * 0.5f + 0.3f, pz, 0.48f, h + 0.1f, 0.48f, trimColor, shape = MeshShape.CYLINDER, collidable = false))
                }
            }

            // North wall (back) with framed glass window
            addBlock(WorldBlock(cx - 3.2f, h * 0.5f + 0.3f, cz - d * 0.5f, 4.6f, h, t, wallColor))
            addBlock(WorldBlock(cx + 3.2f, h * 0.5f + 0.3f, cz - d * 0.5f, 4.6f, h, t, wallColor))
            addBlock(WorldBlock(cx, 0.85f, cz - d * 0.5f, 2.0f, 1.1f, t, wallColor))
            addBlock(WorldBlock(cx, 3.35f, cz - d * 0.5f, 2.0f, 1.1f, t, wallColor))
            blocks.add(WorldBlock(cx, 2.1f, cz - d * 0.5f, 1.9f, 1.35f, 0.08f, 0xFF7DD3FC, collidable = false, alpha = 0.42f))
            blocks.add(WorldBlock(cx, 1.42f, cz - d * 0.5f, 2.1f, 0.12f, 0.45f, trimColor, collidable = false))

            // South wall (front) with framed doorway opening
            addBlock(WorldBlock(cx - 3.25f, h * 0.5f + 0.3f, cz + d * 0.5f, 4.5f, h, t, wallColor))
            addBlock(WorldBlock(cx + 3.25f, h * 0.5f + 0.3f, cz + d * 0.5f, 4.5f, h, t, wallColor))
            addBlock(WorldBlock(cx, 3.45f, cz + d * 0.5f, 2.2f, 0.9f, t, wallColor))
            blocks.add(WorldBlock(cx - 1.02f, 1.6f, cz + d * 0.5f, 0.18f, 2.7f, 0.44f, trimColor, collidable = false))
            blocks.add(WorldBlock(cx + 1.02f, 1.6f, cz + d * 0.5f, 0.18f, 2.7f, 0.44f, trimColor, collidable = false))
            // Hinged Door
            doors.add(
                DoorEntity(
                    id = "door_${cx.toInt()}_${cz.toInt()}",
                    hingeX = cx - 0.95f,
                    y = 0.3f,
                    hingeZ = cz + d * 0.5f,
                    width = 1.9f,
                    height = 2.6f,
                    thickness = 0.16f,
                    baseRotY = 0f
                )
            )

            // West wall with framed glass window
            addBlock(WorldBlock(cx - w * 0.5f, h * 0.5f + 0.3f, cz - 2.6f, t, h, 3.8f, wallColor))
            addBlock(WorldBlock(cx - w * 0.5f, h * 0.5f + 0.3f, cz + 2.6f, t, h, 3.8f, wallColor))
            addBlock(WorldBlock(cx - w * 0.5f, 0.85f, cz, t, 1.1f, 1.6f, wallColor))
            addBlock(WorldBlock(cx - w * 0.5f, 3.35f, cz, t, 1.1f, 1.6f, wallColor))
            blocks.add(WorldBlock(cx - w * 0.5f, 2.1f, cz, 0.08f, 1.35f, 1.55f, 0xFF7DD3FC, collidable = false, alpha = 0.42f))

            // East wall
            addBlock(WorldBlock(cx + w * 0.5f, h * 0.5f + 0.3f, cz, t, h, d, wallColor))

            // Interior dividing wall separating Living Room & Armory Room with open passage
            addBlock(WorldBlock(cx - 0.5f, h * 0.5f + 0.3f, cz - 1.7f, 0.25f, h, 5.2f, trimColor))

            // Detailed 3D Furniture inside rooms
            // Table + 2 Chairs (West room)
            addBlock(WorldBlock(cx - 3.2f, 0.95f, cz + 1.8f, 1.7f, 0.14f, 1.1f, 0xFF8B5A2B))
            addBlock(WorldBlock(cx - 3.9f, 0.55f, cz + 1.4f, 0.12f, 0.7f, 0.12f, 0xFF5C3A1B, collidable = false))
            addBlock(WorldBlock(cx - 2.5f, 0.55f, cz + 1.4f, 0.12f, 0.7f, 0.12f, 0xFF5C3A1B, collidable = false))
            addBlock(WorldBlock(cx - 3.2f, 0.65f, cz + 0.7f, 0.6f, 0.5f, 0.6f, 0xFF9C6644)) // Chair
            addBlock(WorldBlock(cx - 3.2f, 1.15f, cz + 0.45f, 0.6f, 0.7f, 0.1f, 0xFF9C6644, collidable = false))

            // Glowing Lamp on table
            addBlock(WorldBlock(cx - 3.5f, 1.35f, cz + 1.8f, 0.28f, 0.45f, 0.28f, 0xFFFFE066, emissiveHex = 0xFFFFB703, shape = MeshShape.CONE, collidable = false))

            // Bed (North-West corner)
            addBlock(WorldBlock(cx - 3.6f, 0.55f, cz - 2.7f, 2.2f, 0.45f, 1.3f, 0xFF4A3525))
            addBlock(WorldBlock(cx - 3.6f, 0.82f, cz - 2.7f, 2.0f, 0.2f, 1.15f, 0xFFE63946, collidable = false)) // blanket
            addBlock(WorldBlock(cx - 4.3f, 0.96f, cz - 2.7f, 0.45f, 0.18f, 0.9f, 0xFFF1FAEE, collidable = false)) // pillow

            // Interior Rug, Glowing Tactical Console & Weapon Locker
            blocks.add(WorldBlock(cx - 2.6f, 0.32f, cz + 0.1f, 3.2f, 0.04f, 2.4f, 0xFF264653, collidable = false))
            addBlock(WorldBlock(cx + 4.3f, 1.4f, cz - 2.5f, 0.8f, 2.2f, 2.0f, 0xFF334155))
            addBlock(WorldBlock(cx + 1.8f, 1.2f, cz - 3.8f, 2.2f, 1.8f, 0.65f, 0xFF475569))
            // Computer desk + glowing tactical monitor inside house
            addBlock(WorldBlock(cx + 1.7f, 0.92f, cz - 3.3f, 1.4f, 0.12f, 0.7f, 0xFF1E293B))
            blocks.add(WorldBlock(cx + 1.7f, 1.32f, cz - 3.45f, 0.95f, 0.56f, 0.08f, 0xFF00E5FF, emissiveHex = 0xFF00AACC, collidable = false))

            // Loot Crates & Barrels
            addBlock(WorldBlock(cx + 3.8f, 0.75f, cz + 2.4f, 0.95f, 0.9f, 0.95f, 0xFFCA6702))
            addBlock(WorldBlock(cx + 2.4f, 0.85f, cz + 2.9f, 0.75f, 1.1f, 0.75f, 0xFF005F73, shape = MeshShape.CYLINDER))

            // Roof / 2nd Floor & Walkable Stairs
            if (twoStory) {
                // 2nd Floor deck leaving stair opening on East side
                addBlock(WorldBlock(cx - 1.2f, 3.9f, cz, w - 2.6f, 0.35f, d, trimColor, collidable = true, isFloorOrStair = true))
                // Walkable Staircase steps up along East wall
                val steps = 7
                for (s in 0 until steps) {
                    val sy = 0.45f + s * 0.52f
                    val sz = cz + 2.6f - s * 0.85f
                    addBlock(WorldBlock(cx + 3.9f, sy, sz, 2.1f, 0.5f, 0.95f, 0xFF6C757D, collidable = true, isFloorOrStair = true))
                }
                // Rooftop parapet railings
                addBlock(WorldBlock(cx, 4.55f, cz - d * 0.5f, w, 0.9f, 0.25f, wallColor))
                addBlock(WorldBlock(cx, 4.55f, cz + d * 0.5f, w, 0.9f, 0.25f, wallColor))
                addBlock(WorldBlock(cx - w * 0.5f, 4.55f, cz, 0.25f, 0.9f, d, wallColor))
                // Roof crate
                addBlock(WorldBlock(cx - 2.5f, 4.55f, cz, 1.1f, 0.9f, 1.1f, 0xFFE9C46A))
            } else {
                // Overhanging eaves + pitched gable roof prism!
                addBlock(WorldBlock(cx, 3.98f, cz, w + 0.8f, 0.25f, d + 0.8f, trimColor, collidable = true, isFloorOrStair = true))
                blocks.add(WorldBlock(cx, 5.25f, cz, w + 1.0f, 2.35f, d + 0.9f, roofColor, shape = MeshShape.PRISM, rotY = 90f, collidable = false))
            }

            // Spawn indoor loot inside rooms (Weapons, Medkits, Lv.1-3 Gear, Throwables, Cash)
            val weaponsPool = listOf("ak47", "m4a1", "mp40", "m1887", "awm")
            val wId = weaponsPool[lootSeq % weaponsPool.size]
            val wDef = GameCatalogs.weapons.first { it.id == wId }
            val gearLv = (lootSeq % 3) + 1
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.WEAPON, wDef.id, 1, wDef.name, cx - 2.4f, 0.55f, cz + 0.2f, 0xFFF5B82E))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.MEDKIT, null, 1, "MEDKIT", cx + 2.2f, 0.55f, cz - 1.5f, 0xFF00E676))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.VEST, null, gearLv, "VEST LV.$gearLv", cx + 1.5f, 0.55f, cz + 1.6f, 0xFF00E5FF))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.HELMET, null, gearLv, "HELMET LV.$gearLv", cx + 3.0f, 0.55f, cz + 0.4f, 0xFF38BDF8))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.BACKPACK, null, gearLv, "BAG LV.$gearLv", cx - 3.6f, 0.55f, cz - 0.8f, 0xFFF59E0B))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.THROWABLE, null, 1, "GRENADES", cx - 1.5f, 0.55f, cz - 2.2f, 0xFFFF3355))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.CASH, null, 1, "$250 CASH", cx - 3.1f, 1.08f, cz + 1.8f, 0xFF10B981))
            if (twoStory) {
                loot.add(WorldLoot("loot_${lootSeq++}", LootType.WEAPON, "awm", 3, "AWM SNIPER", cx - 1.2f, 4.3f, cz - 1.5f, 0xFFFF3355))
                loot.add(WorldLoot("loot_${lootSeq++}", LootType.CASH, null, 2, "$500 CASH", cx - 2.2f, 4.3f, cz + 1.2f, 0xFF10B981))
            }
        }

        // Reinforced Enterable Military Bunker helper
        fun buildMilitaryBunker(cx: Float, cz: Float) {
            val w = 10f
            val d = 8f
            val h = 3.2f
            val concrete = 0xFF475569
            val darkSteel = 0xFF1E293B
            addBlock(WorldBlock(cx, 0.14f, cz, w + 0.6f, 0.28f, d + 0.6f, darkSteel, collidable = true, isFloorOrStair = true))
            // Back & Side blast walls
            addBlock(WorldBlock(cx, h * 0.5f + 0.28f, cz - d * 0.5f, w, h, 0.45f, concrete))
            addBlock(WorldBlock(cx - w * 0.5f, h * 0.5f + 0.28f, cz, 0.45f, h, d, concrete))
            addBlock(WorldBlock(cx + w * 0.5f, h * 0.5f + 0.28f, cz, 0.45f, h, d, concrete))
            // Front armored wall with hinged blast door
            addBlock(WorldBlock(cx - 3.0f, h * 0.5f + 0.28f, cz + d * 0.5f, 4.0f, h, 0.45f, concrete))
            addBlock(WorldBlock(cx + 3.0f, h * 0.5f + 0.28f, cz + d * 0.5f, 4.0f, h, 0.45f, concrete))
            addBlock(WorldBlock(cx, 3.05f, cz + d * 0.5f, 2.2f, 0.85f, 0.45f, concrete))
            doors.add(
                DoorEntity(
                    id = "bunker_door_${cx.toInt()}_${cz.toInt()}",
                    hingeX = cx - 0.95f,
                    y = 0.28f,
                    hingeZ = cz + d * 0.5f,
                    width = 1.9f,
                    height = 2.45f,
                    thickness = 0.22f,
                    baseRotY = 0f
                )
            )
            // Concrete bunker roof + sandbags
            addBlock(WorldBlock(cx, h + 0.45f, cz, w + 0.8f, 0.42f, d + 0.8f, darkSteel, isFloorOrStair = true))
            addBlock(WorldBlock(cx - 2.6f, 0.58f, cz + d * 0.5f + 1.2f, 2.4f, 0.72f, 0.8f, 0xFF9C8966))
            addBlock(WorldBlock(cx + 2.6f, 0.58f, cz + d * 0.5f + 1.2f, 2.4f, 0.72f, 0.8f, 0xFF9C8966))
            // Tactical Bunker Terminals, Lockers, Crate & High-Tier Loot
            addBlock(WorldBlock(cx - 2.8f, 1.0f, cz - 2.9f, 2.4f, 1.4f, 0.8f, 0xFF0F172A))
            blocks.add(WorldBlock(cx - 2.8f, 1.45f, cz - 2.45f, 1.8f, 0.55f, 0.08f, 0xFF00E5FF, emissiveHex = 0xFF00B4D8, collidable = false))
            addBlock(WorldBlock(cx + 3.2f, 1.35f, cz - 2.6f, 1.2f, 2.1f, 1.2f, 0xFF334155))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.VEST, null, 3, "VEST LV.3", cx + 1.2f, 0.55f, cz - 1.2f, 0xFF00E5FF))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.HELMET, null, 3, "HELMET LV.3", cx - 1.4f, 0.55f, cz + 0.8f, 0xFF38BDF8))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.CASH, null, 2, "$500 CASH", cx + 2.2f, 0.55f, cz + 1.0f, 0xFF10B981))
            loot.add(WorldLoot("loot_${lootSeq++}", LootType.WEAPON, "m4a1", 2, "M4A1", cx - 2.2f, 0.55f, cz - 1.0f, 0xFFF5B82E))
        }

        // Build 5 enterable houses/towers + 2 Military Bunkers around the island
        val houseWall = when (mapId) {
            IslandMapId.DRAGON_ISLAND -> 0xFFC2B280
            IslandMapId.VOLCANO_ISLAND -> 0xFF3E3A40
            IslandMapId.CYBER_ISLAND -> 0xFF1F2937
            IslandMapId.TROPICAL_PARADISE -> 0xFFB08968
        }
        val houseRoof = when (mapId) {
            IslandMapId.DRAGON_ISLAND -> 0xFF9B2226
            IslandMapId.VOLCANO_ISLAND -> 0xFF6A040F
            IslandMapId.CYBER_ISLAND -> 0xFF0F172A
            IslandMapId.TROPICAL_PARADISE -> 0xFF7F5539
        }
        buildEnterableHouse(-22f, -20f, houseWall, houseRoof, 0xFF5A5A6A, twoStory = true)
        buildEnterableHouse(24f, -18f, houseWall, houseRoof, 0xFF5A5A6A, twoStory = false)
        buildEnterableHouse(-26f, 24f, houseWall, houseRoof, 0xFF5A5A6A, twoStory = false)
        buildEnterableHouse(22f, 26f, houseWall, houseRoof, 0xFF5A5A6A, twoStory = true)
        buildEnterableHouse(0f, -44f, houseWall, houseRoof, 0xFF5A5A6A, twoStory = false)
        buildMilitaryBunker(38f, 10f)
        buildMilitaryBunker(-36f, -4f)

        // 3 Interactive Tactical Buy Stations
        val stationPositions = listOf(
            Vec3(0f, 0f, 16f),
            Vec3(-16f, 0f, -29f),
            Vec3(26f, 0f, -8f)
        )
        stationPositions.forEachIndexed { idx, pos ->
            buyStations.add(BuyStationEntity("buystation_$idx", pos.x, 0f, pos.z))
            addBlock(WorldBlock(pos.x, 0.95f, pos.z, 1.3f, 1.9f, 0.9f, 0xFF111827, emissiveHex = 0xFF003344))
            blocks.add(WorldBlock(pos.x, 1.45f, pos.z + 0.48f, 1.0f, 0.72f, 0.08f, 0xFF00E5FF, emissiveHex = 0xFF00E5FF, collidable = false))
            blocks.add(WorldBlock(pos.x, 2.25f, pos.z, 1.1f, 0.26f, 0.26f, 0xFFF5B82E, emissiveHex = 0xFFF5B82E, collidable = false))
        }

        // Watchtower at South-West
        addBlock(WorldBlock(-46f, 3.0f, 0f, 4.5f, 6.0f, 4.5f, 0xFF495057, isFloorOrStair = true))
        addBlock(WorldBlock(-46f, 6.2f, 0f, 5.4f, 0.35f, 5.4f, houseRoof, isFloorOrStair = true))

        // Map-Specific Landmarks
        when (mapId) {
            IslandMapId.DRAGON_ISLAND -> {
                // Central Ancient Temple
                addBlock(WorldBlock(0f, 0.5f, 0f, 14f, 1.0f, 14f, 0xFF6C757D, isFloorOrStair = true))
                addBlock(WorldBlock(0f, 1.4f, 0f, 10f, 0.8f, 10f, 0xFFADB5BD, isFloorOrStair = true))
                addBlock(WorldBlock(-4f, 3.8f, -4f, 1.1f, 4.5f, 1.1f, 0xFF9B2226))
                addBlock(WorldBlock(4f, 3.8f, -4f, 1.1f, 4.5f, 1.1f, 0xFF9B2226))
                addBlock(WorldBlock(-4f, 3.8f, 4f, 1.1f, 4.5f, 1.1f, 0xFF9B2226))
                addBlock(WorldBlock(4f, 3.8f, 4f, 1.1f, 4.5f, 1.1f, 0xFF9B2226))
                addBlock(WorldBlock(0f, 6.3f, 0f, 10.5f, 0.7f, 10.5f, 0xFFF5B82E, isFloorOrStair = true))
                // Golden Dragon Statue centerpiece
                addBlock(WorldBlock(0f, 2.8f, 0f, 1.8f, 2.2f, 3.2f, 0xFFF5B82E, emissiveHex = 0xFF553300))
                addBlock(WorldBlock(0f, 4.5f, 1.4f, 1.2f, 1.1f, 1.5f, 0xFFFFDA63, emissiveHex = 0xFF774400))
                // Stone Bridge to East dock
                addBlock(WorldBlock(50f, 0.4f, 0f, 18f, 0.6f, 4.2f, 0xFF8D99AE, isFloorOrStair = true))
            }
            IslandMapId.VOLCANO_ISLAND -> {
                // Glowing Lava River & Volcano Cone
                addBlock(WorldBlock(0f, 0.08f, 0f, 180f, 0.16f, 6f, 0xFFFF4500, emissiveHex = 0xFFFF3300, collidable = false))
                addBlock(WorldBlock(0f, 5.5f, -58f, 18f, 12f, 18f, 0xFF2B1E24, shape = MeshShape.CONE))
                addBlock(WorldBlock(0f, 11.2f, -58f, 5f, 1.4f, 5f, 0xFFFF6D00, emissiveHex = 0xFFFF4500, shape = MeshShape.CYLINDER, collidable = false))
                // Obsidian crystals
                for (i in -3..3) {
                    if (i != 0) addBlock(WorldBlock(i * 15f, 2.5f, 42f, 2.2f, 5f, 2.2f, 0xFF240046, emissiveHex = 0xFF3C096C))
                }
            }
            IslandMapId.CYBER_ISLAND -> {
                // Neon Tech Towers + Jump Pads
                addBlock(WorldBlock(0f, 4.5f, 0f, 6f, 9f, 6f, 0xFF111827, emissiveHex = 0xFF002233))
                addBlock(WorldBlock(0f, 9.2f, 0f, 6.6f, 0.4f, 6.6f, 0xFF00E5FF, emissiveHex = 0xFF00AACC, isFloorOrStair = true))
                val padCoords = listOf(Vec3(-9f, 0.25f, 0f), Vec3(9f, 0.25f, 0f), Vec3(0f, 0.25f, 12f), Vec3(-18f, 0.25f, -8f))
                for (p in padCoords) {
                    jumpPads.add(JumpPad(p.x, p.y, p.z))
                    addBlock(WorldBlock(p.x, p.y, p.z, 3.2f, 0.35f, 3.2f, 0xFF00E5FF, emissiveHex = 0xFF00E5FF, shape = MeshShape.CYLINDER, collidable = false))
                }
            }
            IslandMapId.TROPICAL_PARADISE -> {
                // Wooden Pier + Palm Cove
                addBlock(WorldBlock(0f, 0.35f, 68f, 5.5f, 0.4f, 22f, 0xFF9C6644, isFloorOrStair = true))
                addBlock(WorldBlock(0f, 0.8f, 0f, 6f, 1.4f, 6f, 0xFF7F5539, isFloorOrStair = true))
                addBlock(WorldBlock(0f, 3.2f, 0f, 7.2f, 1.8f, 7.2f, 0xFF52B788, shape = MeshShape.CONE, collidable = false))
            }
        }

        // Multi-layered stylized Trees & Coastal Palms around the island
        val treeTrunkColor = 0xFF5C3A21
        val treeLeafColor = when (mapId) {
            IslandMapId.DRAGON_ISLAND -> 0xFF2D6A4F
            IslandMapId.VOLCANO_ISLAND -> 0xFF5A2D18
            IslandMapId.CYBER_ISLAND -> 0xFF0077B6
            IslandMapId.TROPICAL_PARADISE -> 0xFF40916C
        }
        val treeLeafBright = when (mapId) {
            IslandMapId.DRAGON_ISLAND -> 0xFF52B788
            IslandMapId.VOLCANO_ISLAND -> 0xFF9E2A2B
            IslandMapId.CYBER_ISLAND -> 0xFF00E5FF
            IslandMapId.TROPICAL_PARADISE -> 0xFF74C69D
        }
        val treeCoords = listOf(
            -38f to -32f, -45f to 18f, -15f to -55f, 38f to -36f, 44f to 16f,
            16f to 52f, -35f to 48f, 55f to -12f, -58f to -28f, 32f to 48f,
            -12f to 36f, 14f to -32f, 52f to 38f, -54f to 42f, 68f to 12f, -68f to 10f
        )
        for ((idx, coord) in treeCoords.withIndex()) {
            val (tx, tz) = coord
            addBlock(WorldBlock(tx, 1.9f, tz, 0.72f, 3.8f, 0.72f, treeTrunkColor, shape = MeshShape.CYLINDER))
            if (idx % 2 == 0) {
                // Layered 3-tier lush pine/canopy tree
                blocks.add(WorldBlock(tx, 4.1f, tz, 4.6f, 2.8f, 4.6f, treeLeafColor, shape = MeshShape.CONE, swayFactor = 0.7f, collidable = false))
                blocks.add(WorldBlock(tx, 5.5f, tz, 3.5f, 2.5f, 3.5f, treeLeafBright, shape = MeshShape.CONE, swayFactor = 1.0f, collidable = false))
                blocks.add(WorldBlock(tx, 6.8f, tz, 2.3f, 2.0f, 2.3f, treeLeafBright, shape = MeshShape.CONE, swayFactor = 1.3f, collidable = false))
            } else {
                // Stylized tropical canopy cluster (multi-frond spheres + crown)
                blocks.add(WorldBlock(tx, 4.3f, tz, 3.6f, 2.2f, 3.6f, treeLeafColor, shape = MeshShape.SPHERE, swayFactor = 1.1f, collidable = false))
                blocks.add(WorldBlock(tx + 1.1f, 3.9f, tz + 0.7f, 2.4f, 1.6f, 2.4f, treeLeafBright, shape = MeshShape.SPHERE, swayFactor = 1.2f, collidable = false))
                blocks.add(WorldBlock(tx - 1.1f, 3.9f, tz - 0.7f, 2.4f, 1.6f, 2.4f, treeLeafBright, shape = MeshShape.SPHERE, swayFactor = 1.2f, collidable = false))
            }
        }

        // Organic faceted rock clusters & tactical cover
        val rockCoords = listOf(10f to 14f, -12f to -14f, 15f to -28f, -16f to 18f, 34f to 5f, -32f to -6f)
        for ((rx, rz) in rockCoords) {
            addBlock(WorldBlock(rx, 0.75f, rz, 2.8f, 1.7f, 2.3f, 0xFF64748B, shape = MeshShape.BOULDER))
            blocks.add(WorldBlock(rx + 1.1f, 0.45f, rz + 0.6f, 1.5f, 1.0f, 1.4f, 0xFF475569, shape = MeshShape.BOULDER, collidable = false))
        }

        // Flying Birds overhead
        val birds = List(10) { i ->
            BirdEntity(
                centerX = (i - 5) * 9f,
                centerZ = ((i % 3) - 1) * 18f,
                altitude = 18f + (i % 4) * 3.5f,
                radius = 12f + (i % 5) * 4f,
                speed = 0.55f + (i % 3) * 0.18f,
                phase = i * 0.9f
            )
        }

        // Spawn all 4 Drivable Vehicles around the island (nearest one visible right near landing hub)
        val vehicleSpawns = listOf(
            GameCatalogs.vehicles[0] to Vec3(6.5f, 0f, 8f),
            GameCatalogs.vehicles[1] to Vec3(-14f, 0f, 12f),
            GameCatalogs.vehicles[2] to Vec3(28f, 0f, -6f),
            GameCatalogs.vehicles[3] to Vec3(-32f, 0f, -12f)
        )

        return MapWorld(
            mapId = mapId,
            islandRadius = islandRadius,
            waterLevel = waterLevel,
            blocks = blocks,
            colliders = colliders,
            doors = doors,
            jumpPads = jumpPads,
            lootItems = loot,
            buyStations = buyStations,
            birds = birds,
            vehicleSpawns = vehicleSpawns
        )
    }
}
