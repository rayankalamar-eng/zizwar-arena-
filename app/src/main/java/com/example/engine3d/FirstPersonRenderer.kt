package com.example.engine3d

import android.opengl.Matrix
import com.example.model.*
import kotlin.math.*

object FirstPersonRenderer {

    fun drawWeaponWithGunsmith(
        handMat: FloatArray,
        weapon: WeaponDefinition,
        skin: WeaponSkin?,
        loadout: WeaponGunsmithLoadout,
        meshes: ProceduralMeshLibrary,
        alpha: Float,
        drawPart: (FloatArray, GpuMesh, Float, Float, Float, Float, Float, Float, Long, Long, Float) -> Unit
    ) {
        val bodyCol = skin?.colorHex ?: 0xFF334155
        val accentCol = skin?.accentHex ?: 0xFF00E5FF

        // Pistol grip seated directly inside hand origin (0,0,0)
        drawPart(handMat, meshes.capsuleLimb, 0f, -0.04f, 0.02f, 0.045f, 0.12f, 0.055f, 0xFF1E293B, 0L, alpha)

        val muzzleZ: Float
        val opticY: Float
        val opticZ: Float
        val magZ: Float
        val gripZ: Float

        when (weapon.id) {
            "katana" -> {
                // Wrapped hilt + guard tsuba + glowing cyber blade
                drawPart(handMat, meshes.capsuleLimb, 0f, -0.02f, 0.03f, 0.036f, 0.24f, 0.042f, 0xFF0F172A, 0L, alpha)
                drawPart(handMat, meshes.unitCylinder, 0f, 0.10f, 0.02f, 0.088f, 0.018f, 0.088f, 0xFFF5B82E, 0L, alpha)
                drawPart(handMat, meshes.unitPrism, 0f, 0.42f, -0.04f, 0.018f, 0.68f, 0.045f, bodyCol, bodyCol, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.40f, -0.022f, 0.014f, 0.62f, 0.018f, accentCol, 0L, alpha)
                return
            }
            "rpg7" -> {
                // Shoulder rocket launcher tube + flared exhaust + glowing warhead tip
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.06f, -0.14f, 0.105f, 0.105f, 0.88f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.unitCone, 0f, 0.06f, 0.34f, 0.13f, 0.13f, 0.16f, 0xFF1E293B, 0L, alpha)
                drawPart(handMat, meshes.unitCone, 0f, 0.06f, -0.64f, 0.095f, 0.095f, 0.22f, accentCol, 0xFFFF6D00, alpha)
                drawPart(handMat, meshes.unitBox, -0.055f, 0.10f, -0.22f, 0.025f, 0.065f, 0.09f, 0xFF0F172A, 0L, alpha)
                muzzleZ = -0.72f; opticY = 0.13f; opticZ = -0.22f; magZ = -0.18f; gripZ = -0.34f
            }
            "awm" -> {
                drawPart(handMat, meshes.unitBox, 0f, 0.04f, -0.22f, 0.07f, 0.09f, 0.68f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.02f, 0.16f, 0.05f, 0.09f, 0.22f, 0xFF0F172A, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.05f, -0.72f, 0.038f, 0.038f, 0.48f, 0xFF111827, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, -0.04f, -0.18f, 0.045f, 0.13f, 0.09f, accentCol, 0L, alpha)
                muzzleZ = -0.96f; opticY = 0.115f; opticZ = -0.20f; magZ = -0.18f; gripZ = -0.38f
            }
            "mp40" -> {
                drawPart(handMat, meshes.unitBox, 0f, 0.04f, -0.14f, 0.06f, 0.08f, 0.40f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.045f, -0.38f, 0.032f, 0.032f, 0.20f, 0xFF111827, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.04f, 0.11f, 0.04f, 0.05f, 0.14f, 0xFF475569, 0L, alpha)
                muzzleZ = -0.49f; opticY = 0.098f; opticZ = -0.12f; magZ = -0.18f; gripZ = -0.27f
            }
            "m1887" -> {
                drawPart(handMat, meshes.unitBox, 0f, 0.03f, -0.15f, 0.075f, 0.095f, 0.42f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.058f, -0.44f, 0.04f, 0.04f, 0.42f, 0xFF1E293B, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.015f, -0.42f, 0.038f, 0.038f, 0.36f, accentCol, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.01f, 0.14f, 0.055f, 0.085f, 0.20f, 0xFF78350F, 0L, alpha)
                muzzleZ = -0.64f; opticY = 0.096f; opticZ = -0.14f; magZ = -0.18f; gripZ = -0.32f
            }
            "m4a1" -> {
                drawPart(handMat, meshes.unitBox, 0f, 0.04f, -0.18f, 0.068f, 0.092f, 0.52f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.045f, -0.52f, 0.036f, 0.036f, 0.32f, 0xFF111827, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.03f, 0.13f, 0.05f, 0.09f, 0.18f, 0xFF0F172A, 0L, alpha)
                muzzleZ = -0.68f; opticY = 0.105f; opticZ = -0.15f; magZ = -0.16f; gripZ = -0.34f
            }
            else -> { // ak47
                drawPart(handMat, meshes.unitBox, 0f, 0.04f, -0.18f, 0.07f, 0.095f, 0.54f, bodyCol, 0L, alpha)
                drawPart(handMat, meshes.capsuleLimb, 0f, 0.05f, -0.54f, 0.038f, 0.038f, 0.34f, 0xFF111827, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.02f, 0.14f, 0.05f, 0.095f, 0.20f, 0xFF92400E, 0L, alpha)
                drawPart(handMat, meshes.unitBox, 0f, 0.10f, -0.60f, 0.022f, 0.045f, 0.03f, accentCol, 0L, alpha)
                muzzleZ = -0.71f; opticY = 0.105f; opticZ = -0.16f; magZ = -0.20f; gripZ = -0.35f
            }
        }

        // Magazine Attachment (Extended / Fast Mag)
        if (weapon.id != "m1887" && weapon.id != "awm" && weapon.id != "rpg7") {
            val magScaleH = when (loadout.mag) {
                MagAttachment.EXTENDED -> 1.48f
                MagAttachment.FAST_MAG -> 1.12f
                MagAttachment.STANDARD -> 1.0f
            }
            val magScaleW = if (loadout.mag == MagAttachment.FAST_MAG) 1.5f else 1.0f
            drawPart(
                handMat, meshes.unitBox,
                0f, -0.075f * magScaleH, magZ,
                0.042f * magScaleW, 0.16f * magScaleH, 0.072f,
                if (loadout.mag == MagAttachment.EXTENDED) accentCol else 0xFF1E293B,
                if (loadout.mag == MagAttachment.FAST_MAG) 0xFF00E5FF else 0L,
                alpha
            )
            if (loadout.mag == MagAttachment.FAST_MAG) {
                drawPart(handMat, meshes.unitBox, 0f, -0.16f, magZ, 0.068f, 0.03f, 0.08f, 0xFFF5B82E, 0xFFF5B82E, alpha)
            }
        }

        // Optic Attachment (Holo 1X / 2X / 4X)
        when (loadout.optic) {
            OpticAttachment.IRON_SIGHT -> Unit
            OpticAttachment.HOLO_1X -> {
                drawPart(handMat, meshes.unitBox, 0f, opticY, opticZ, 0.046f, 0.044f, 0.095f, 0xFF0F172A, 0L, alpha)
                drawPart(handMat, meshes.unitSphere, 0f, opticY + 0.01f, opticZ - 0.01f, 0.018f, 0.018f, 0.018f, 0xFF00E5FF, 0xFF00E5FF, alpha)
            }
            OpticAttachment.TACTICAL_2X -> {
                drawPart(handMat, meshes.capsuleLimb, 0f, opticY + 0.01f, opticZ, 0.046f, 0.046f, 0.17f, 0xFF1E293B, 0L, alpha)
                drawPart(handMat, meshes.unitSphere, 0f, opticY + 0.01f, opticZ - 0.085f, 0.036f, 0.036f, 0.02f, 0xFF00E676, 0xFF00E676, alpha)
            }
            OpticAttachment.MARKSMAN_4X -> {
                drawPart(handMat, meshes.capsuleLimb, 0f, opticY + 0.016f, opticZ - 0.02f, 0.052f, 0.052f, 0.27f, 0xFF0F172A, 0L, alpha)
                drawPart(handMat, meshes.unitSphere, 0f, opticY + 0.016f, opticZ - 0.155f, 0.044f, 0.044f, 0.025f, accentCol, accentCol, alpha)
            }
        }

        // Muzzle Attachment (Suppressor / Compensator)
        if (weapon.id != "rpg7") {
            when (loadout.muzzle) {
                MuzzleAttachment.STANDARD -> Unit
                MuzzleAttachment.SUPPRESSOR -> {
                    drawPart(handMat, meshes.capsuleLimb, 0f, 0.048f, muzzleZ - 0.11f, 0.052f, 0.052f, 0.24f, 0xFF0F172A, 0L, alpha)
                    drawPart(handMat, meshes.unitCylinder, 0f, 0.048f, muzzleZ - 0.02f, 0.058f, 0.058f, 0.03f, accentCol, 0L, alpha)
                }
                MuzzleAttachment.COMPENSATOR -> {
                    drawPart(handMat, meshes.unitBox, 0f, 0.048f, muzzleZ - 0.05f, 0.064f, 0.054f, 0.11f, 0xFF334155, 0L, alpha)
                    drawPart(handMat, meshes.unitBox, 0f, 0.048f, muzzleZ - 0.05f, 0.068f, 0.018f, 0.08f, 0xFFF5B82E, 0xFFF5B82E, alpha)
                }
            }
        }

        // Foregrip Attachment
        when (loadout.grip) {
            GripAttachment.NONE -> Unit
            GripAttachment.VERTICAL_GRIP -> {
                drawPart(handMat, meshes.capsuleLimb, 0f, -0.055f, gripZ, 0.038f, 0.13f, 0.042f, 0xFF0F172A, 0L, alpha)
            }
            GripAttachment.ANGLED_GRIP -> {
                drawPart(handMat, meshes.unitPrism, 0f, -0.035f, gripZ, 0.042f, 0.065f, 0.13f, accentCol, 0L, alpha)
            }
        }
    }

    fun drawFirstPersonViewmodel(
        sim: GameSimulation,
        totalTime: Float,
        camX: Float,
        camY: Float,
        camZ: Float,
        camYawDeg: Float,
        camPitchDeg: Float,
        camRollDeg: Float,
        meshes: ProceduralMeshLibrary,
        drawPart: (FloatArray, GpuMesh, Float, Float, Float, Float, Float, Float, Long, Long, Float) -> Unit
    ) {
        val weapon = sim.currentWeapon()
        val loadout = sim.activeLoadout()
        val skin = sim.activeWeaponSkin()
        val hero = sim.playerHero

        // Compute dynamic viewmodel offsets (breathing, walk/sprint bob, ADS, recoil, inspect, tactical sprint)
        val moveFactor = (sim.playerMoveSpeed / 8.5f).coerceIn(0f, 1.15f)
        val bobFreq = if (sim.isTacSprinting) 13.5f else 9.2f
        val bobX = sin(totalTime * bobFreq * 0.5f) * 0.016f * moveFactor * (1f - sim.adsAlpha * 0.7f)
        val bobY = abs(cos(totalTime * bobFreq * 0.5f)) * 0.018f * moveFactor * (1f - sim.adsAlpha * 0.7f)
        val breatheY = sin(totalTime * 2.3f) * 0.004f * (1f - sim.adsAlpha * 0.6f)

        val tacAlpha = if (sim.isTacSprinting && sim.adsAlpha < 0.2f && !sim.isFiring) 1f else 0f
        val slideAlpha = if (sim.isSliding) 1f else 0f
        val reloadPhase = if (sim.reloadTimer > 0f) sin((sim.reloadTimer * 4.5f)).coerceIn(0f, 1f) else 0f

        val inspectU = if (sim.inspectTimer > 0f) ((2.4f - sim.inspectTimer) / 2.4f).coerceIn(0f, 1f) else 0f
        val inspectEnv = sin(inspectU * PI.toFloat())
        val inspectRotY = inspectEnv * 58f * sin(inspectU * PI.toFloat() * 2f)
        val inspectRotZ = inspectEnv * 22f

        // Base hip-fire vs ADS eye alignment (angled neatly above bottom-right touch zone)
        val hipX = 0.21f
        val hipY = -0.18f
        val hipZ = -0.45f
        val adsX = 0.0f
        val adsY = -0.135f
        val adsZ = -0.34f

        val vx = hipX + (adsX - hipX) * sim.adsAlpha + bobX - tacAlpha * 0.08f - inspectEnv * 0.14f
        val vy = hipY + (adsY - hipY) * sim.adsAlpha + bobY + breatheY - reloadPhase * 0.16f + tacAlpha * 0.05f + inspectEnv * 0.04f
        val vz = hipZ + (adsZ - hipZ) * sim.adsAlpha + sim.recoilKick * 0.065f + inspectEnv * 0.06f

        val vmBase = FloatArray(16)
        Matrix.setIdentityM(vmBase, 0)
        Matrix.translateM(vmBase, 0, camX, camY, camZ)
        Matrix.rotateM(vmBase, 0, camYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(vmBase, 0, camPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(vmBase, 0, camRollDeg * 0.35f, 0f, 0f, 1f)
        Matrix.translateM(vmBase, 0, vx, vy, vz)

        // Procedural weapon poses: recoil kick / katana slash, Tactical Sprint carry, slide tilt, reload tilt, inspect spin
        val isMelee = sim.selectedWheelSlot == 5 || weapon.id == "katana"
        val slashPitch = if (isMelee) -sim.recoilKick * 52f else sim.recoilKick * 7.5f
        val slashRoll = if (isMelee) sim.recoilKick * 44f else 0f
        Matrix.rotateM(vmBase, 0, slashPitch + reloadPhase * -28f + tacAlpha * 24f, 1f, 0f, 0f)
        Matrix.rotateM(vmBase, 0, tacAlpha * 38f + inspectRotY, 0f, 1f, 0f)
        Matrix.rotateM(vmBase, 0, slideAlpha * -22f + tacAlpha * 20f + reloadPhase * 24f + inspectRotZ + slashRoll, 0f, 0f, 1f)

        if (sim.selectedWheelSlot == 6) {
            // Tactical Throwable in hand
            drawPart(vmBase, meshes.unitSphere, 0f, 0.03f, -0.05f, 0.11f, 0.13f, 0.11f, sim.activeThrowable.colorHex, sim.activeThrowable.colorHex, 1f)
            drawPart(vmBase, meshes.unitBox, 0f, 0.10f, -0.05f, 0.04f, 0.04f, 0.05f, 0xFFCBD5E1, 0L, 1f)
        } else {
            // Draw high-detail Gunsmith Weapon directly at right-hand viewmodel origin
            drawWeaponWithGunsmith(vmBase, weapon, skin, loadout, meshes, 1f, drawPart)
        }

        // Draw First-Person Tactical Right Arm & Armored Glove (holding pistol grip)
        val armRMat = FloatArray(16)
        Matrix.setIdentityM(armRMat, 0)
        Matrix.translateM(armRMat, 0, 0.09f, -0.10f, 0.22f)
        Matrix.rotateM(armRMat, 0, 76f, 1f, 0f, 0f)
        Matrix.rotateM(armRMat, 0, -18f, 0f, 0f, 1f)
        val worldArmR = FloatArray(16)
        Matrix.multiplyMM(worldArmR, 0, vmBase, 0, armRMat, 0)
        drawPart(worldArmR, meshes.capsuleLimb, 0f, 0f, 0f, 0.115f, 0.38f, 0.115f, hero.primaryColorHex, 0L, 1f)
        drawPart(worldArmR, meshes.unitCylinder, 0f, 0.12f, 0f, 0.125f, 0.05f, 0.125f, hero.visorColorHex, hero.visorColorHex, 1f)
        // Right Glove
        drawPart(vmBase, meshes.unitSphere, 0.0f, -0.02f, 0.02f, 0.072f, 0.088f, 0.086f, hero.accentColorHex, 0L, 1f)

        // Draw First-Person Tactical Left Arm & Armored Glove (supporting barrel / foregrip)
        if (!isMelee && sim.selectedWheelSlot != 6) {
            val armLMat = FloatArray(16)
            Matrix.setIdentityM(armLMat, 0)
            Matrix.translateM(armLMat, 0, -0.16f, -0.11f, -0.12f)
            Matrix.rotateM(armLMat, 0, 68f, 1f, 0f, 0f)
            Matrix.rotateM(armLMat, 0, 34f, 0f, 0f, 1f)
            val worldArmL = FloatArray(16)
            Matrix.multiplyMM(worldArmL, 0, vmBase, 0, armLMat, 0)
            drawPart(worldArmL, meshes.capsuleLimb, 0f, 0f, 0f, 0.112f, 0.44f, 0.112f, hero.primaryColorHex, 0L, 1f)
            drawPart(worldArmL, meshes.unitCylinder, 0f, 0.10f, 0f, 0.122f, 0.05f, 0.122f, hero.accentColorHex, 0L, 1f)
            // Left Glove gripping rail
            drawPart(vmBase, meshes.unitSphere, -0.015f, -0.015f, -0.32f, 0.070f, 0.078f, 0.095f, hero.accentColorHex, 0L, 1f)
        }

        // Glowing Muzzle Flash Starburst on fire
        if (sim.muzzleFlashTimer > 0f && !isMelee && sim.selectedWheelSlot != 6) {
            val muzzleTipZ = when (weapon.id) {
                "awm" -> -1.0f
                "rpg7" -> -0.76f
                "mp40" -> -0.52f
                "m1887" -> -0.66f
                else -> -0.74f
            } - (if (loadout.muzzle != MuzzleAttachment.STANDARD && weapon.id != "rpg7") 0.14f else 0f)
            val flashSize = if (loadout.muzzle.suppressed) 0.09f else if (weapon.id == "rpg7") 0.34f else 0.24f
            val flashColor = if (loadout.muzzle.suppressed) 0xFF38BDF8 else 0xFFFFD166
            drawPart(vmBase, meshes.unitSphere, 0f, 0.05f, muzzleTipZ, flashSize, flashSize, flashSize * 1.4f, flashColor, flashColor, 0.92f)
            drawPart(vmBase, meshes.unitPrism, 0f, 0.05f, muzzleTipZ - 0.06f, flashSize * 1.8f, flashSize * 0.55f, flashSize * 1.2f, 0xFFFFFFFF, 0xFFFFEA00, 0.85f)
        }
    }
}
