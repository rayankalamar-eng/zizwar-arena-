package com.example.engine3d

import kotlin.math.*

enum class AnimState {
    IDLE, WALK, SPRINT, TAC_SPRINT, JUMP, CROUCH, PRONE, CLIMB, SLIDE, SWIM, AIM, FIRE, RELOAD, INSPECT, DRIVE, EMOTE, DEATH, SKYDIVE, PARACHUTE, KNOCKED
}

data class SkeletonPose(
    var hipYOffset: Float = 0f,
    var hipPitch: Float = 0f,
    var torso: Quat = Quat.IDENTITY,
    var head: Quat = Quat.IDENTITY,
    var armL: Quat = Quat.IDENTITY,
    var forearmL: Quat = Quat.IDENTITY,
    var armR: Quat = Quat.IDENTITY,
    var forearmR: Quat = Quat.IDENTITY,
    var thighL: Quat = Quat.IDENTITY,
    var shinL: Quat = Quat.IDENTITY,
    var thighR: Quat = Quat.IDENTITY,
    var shinR: Quat = Quat.IDENTITY
)

class CharacterAnimator {
    private val current = SkeletonPose()
    private var stridePhase = 0f

    fun update(state: AnimState, moveSpeed: Float, dt: Float, time: Float, upperAction: AnimState = state): SkeletonPose {
        // Velocity-synced stride phase prevents foot sliding
        val strideRate = when (state) {
            AnimState.WALK -> (moveSpeed * 1.35f).coerceAtLeast(3.5f)
            AnimState.SPRINT -> (moveSpeed * 1.45f).coerceAtLeast(7.5f)
            AnimState.TAC_SPRINT -> (moveSpeed * 1.60f).coerceAtLeast(9.0f)
            AnimState.CLIMB -> 7.0f
            AnimState.SWIM -> 5.5f
            else -> if (moveSpeed > 0.35f) (moveSpeed * 1.35f).coerceAtLeast(3.5f) else 2.4f
        }
        stridePhase += dt * strideRate
        val s = sin(stridePhase)
        val c = cos(stridePhase)
        val breathe = sin(time * 2.5f)

        val target = SkeletonPose()
        when (state) {
            AnimState.IDLE -> {
                target.hipYOffset = breathe * 0.02f
                target.torso = Quat.fromEulerDeg(breathe * 1.5f, -8f, 0f)
                target.armR = Quat.fromEulerDeg(-35f, 15f, -10f)
                target.forearmR = Quat.fromEulerDeg(-50f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-32f, -20f, 12f)
                target.forearmL = Quat.fromEulerDeg(-45f, 0f, 0f)
            }
            AnimState.WALK -> {
                target.hipYOffset = abs(c) * 0.04f
                target.torso = Quat.fromEulerDeg(5f, s * 5f, 0f)
                target.thighL = Quat.fromEulerDeg(s * 34f, 0f, 0f)
                target.shinL = Quat.fromEulerDeg(max(0f, -s) * 42f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-s * 34f, 0f, 0f)
                target.shinR = Quat.fromEulerDeg(max(0f, s) * 42f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-35f - s * 12f, -15f, 10f)
                target.armR = Quat.fromEulerDeg(-45f + s * 8f, 15f, -8f)
                target.forearmR = Quat.fromEulerDeg(-45f, 0f, 0f)
                target.forearmL = Quat.fromEulerDeg(-45f, 0f, 0f)
            }
            AnimState.SPRINT, AnimState.TAC_SPRINT -> {
                val tac = state == AnimState.TAC_SPRINT
                target.hipYOffset = abs(c) * if (tac) 0.10f else 0.08f
                target.torso = Quat.fromEulerDeg(if (tac) 24f else 18f, s * 8f, 0f)
                target.head = Quat.fromEulerDeg(if (tac) -16f else -12f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(s * 64f, 0f, 0f)
                target.shinL = Quat.fromEulerDeg(max(0f, -s) * 78f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-s * 64f, 0f, 0f)
                target.shinR = Quat.fromEulerDeg(max(0f, s) * 78f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(if (tac) -85f else -s * 48f - 10f, 0f, 12f)
                target.forearmL = Quat.fromEulerDeg(if (tac) -75f else -65f, 0f, 0f)
                target.armR = Quat.fromEulerDeg(if (tac) -92f else s * 48f - 10f, 0f, -12f)
                target.forearmR = Quat.fromEulerDeg(if (tac) -75f else -65f, 0f, 0f)
            }
            AnimState.JUMP -> {
                target.hipYOffset = 0.06f
                target.torso = Quat.fromEulerDeg(8f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(-42f, 0f, 5f)
                target.shinL = Quat.fromEulerDeg(65f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-20f, 0f, -5f)
                target.shinR = Quat.fromEulerDeg(40f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-50f, 0f, 25f)
                target.armR = Quat.fromEulerDeg(-55f, 0f, -20f)
            }
            AnimState.CROUCH -> {
                target.hipYOffset = -0.34f
                target.torso = Quat.fromEulerDeg(16f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(-68f + s * 16f, 0f, 5f)
                target.shinL = Quat.fromEulerDeg(92f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-68f - s * 16f, 0f, -5f)
                target.shinR = Quat.fromEulerDeg(92f, 0f, 0f)
                target.armR = Quat.fromEulerDeg(-60f, 15f, -5f)
                target.armL = Quat.fromEulerDeg(-55f, -20f, 10f)
            }
            AnimState.PRONE -> {
                target.hipYOffset = -0.72f
                target.hipPitch = 84f
                target.head = Quat.fromEulerDeg(-68f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-75f + s * 15f, -15f, 15f)
                target.armR = Quat.fromEulerDeg(-75f - s * 15f, 15f, -15f)
                target.thighL = Quat.fromEulerDeg(s * 12f, 0f, 8f)
                target.thighR = Quat.fromEulerDeg(-s * 12f, 0f, -8f)
            }
            AnimState.SLIDE -> {
                target.hipYOffset = -0.45f
                target.hipPitch = -35f
                target.torso = Quat.fromEulerDeg(-15f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(-75f, 0f, 8f)
                target.shinL = Quat.fromEulerDeg(10f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-25f, 0f, -8f)
                target.shinR = Quat.fromEulerDeg(85f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(20f, 0f, 28f)
                target.armR = Quat.fromEulerDeg(-50f, 10f, -10f)
            }
            AnimState.CLIMB -> {
                target.torso = Quat.fromEulerDeg(14f, s * 6f, 0f)
                target.armL = Quat.fromEulerDeg(-115f + s * 35f, 0f, 8f)
                target.forearmL = Quat.fromEulerDeg(-45f, 0f, 0f)
                target.armR = Quat.fromEulerDeg(-115f - s * 35f, 0f, -8f)
                target.forearmR = Quat.fromEulerDeg(-45f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(-45f - s * 30f, 0f, 0f)
                target.shinL = Quat.fromEulerDeg(65f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-45f + s * 30f, 0f, 0f)
                target.shinR = Quat.fromEulerDeg(65f, 0f, 0f)
            }
            AnimState.SWIM -> {
                target.hipYOffset = -0.22f
                target.hipPitch = 68f
                target.head = Quat.fromEulerDeg(-52f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-105f + s * 55f, 0f, 22f)
                target.armR = Quat.fromEulerDeg(-105f - s * 55f, 0f, -22f)
                target.thighL = Quat.fromEulerDeg(s * 24f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-s * 24f, 0f, 0f)
            }
            AnimState.AIM, AnimState.FIRE -> {
                val recoilKick = if (state == AnimState.FIRE) -12f * abs(sin(time * 36f)) else 0f
                target.torso = Quat.fromEulerDeg(4f + recoilKick * 0.3f, -14f, 0f)
                target.head = Quat.fromEulerDeg(0f, 12f, 0f)
                target.armR = Quat.fromEulerDeg(-82f + recoilKick, 18f, -6f)
                target.forearmR = Quat.fromEulerDeg(-25f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-76f + recoilKick, -28f, 16f)
                target.forearmL = Quat.fromEulerDeg(-40f, 0f, 0f)
                if (moveSpeed > 0.4f) {
                    target.thighL = Quat.fromEulerDeg(s * 42f, 0f, 0f)
                    target.shinL = Quat.fromEulerDeg(max(0f, -s) * 48f, 0f, 0f)
                    target.thighR = Quat.fromEulerDeg(-s * 42f, 0f, 0f)
                    target.shinR = Quat.fromEulerDeg(max(0f, s) * 48f, 0f, 0f)
                }
            }
            AnimState.RELOAD -> {
                target.torso = Quat.fromEulerDeg(10f, -6f, 0f)
                target.head = Quat.fromEulerDeg(16f, 0f, 0f)
                target.armR = Quat.fromEulerDeg(-58f, 25f, -12f)
                target.armL = Quat.fromEulerDeg(-65f + s * 22f, -32f, 15f)
                target.forearmL = Quat.fromEulerDeg(-70f, 0f, 0f)
            }
            AnimState.INSPECT -> {
                target.torso = Quat.fromEulerDeg(2f, -12f, 0f)
                target.armR = Quat.fromEulerDeg(-66f, 28f, -18f)
                target.forearmR = Quat.fromEulerDeg(-55f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-62f, -20f, 14f)
                target.forearmL = Quat.fromEulerDeg(-52f, 0f, 0f)
            }
            AnimState.DRIVE -> {
                target.hipYOffset = -0.35f
                target.thighL = Quat.fromEulerDeg(-82f, 0f, 8f)
                target.shinL = Quat.fromEulerDeg(78f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-82f, 0f, -8f)
                target.shinR = Quat.fromEulerDeg(78f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-65f, -12f, 10f)
                target.armR = Quat.fromEulerDeg(-65f, 12f, -10f)
            }
            AnimState.EMOTE -> {
                val dance = sin(time * 6.5f)
                target.hipYOffset = abs(dance) * 0.09f
                target.torso = Quat.fromEulerDeg(dance * 8f, sin(time * 3.2f) * 24f, dance * 10f)
                target.armL = Quat.fromEulerDeg(-135f + dance * 25f, 0f, 35f)
                target.armR = Quat.fromEulerDeg(-135f - dance * 25f, 0f, -35f)
                target.thighL = Quat.fromEulerDeg(dance * 15f, 0f, 10f)
                target.thighR = Quat.fromEulerDeg(-dance * 15f, 0f, -10f)
            }
            AnimState.DEATH -> {
                target.hipYOffset = -0.78f
                target.hipPitch = -88f
                target.armL = Quat.fromEulerDeg(-25f, 0f, 45f)
                target.armR = Quat.fromEulerDeg(-15f, 0f, -52f)
                target.thighL = Quat.fromEulerDeg(12f, 0f, 14f)
                target.thighR = Quat.fromEulerDeg(-8f, 0f, -10f)
            }
            AnimState.SKYDIVE -> {
                target.hipPitch = 62f
                target.head = Quat.fromEulerDeg(-45f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-60f, 0f, 70f + breathe * 6f)
                target.armR = Quat.fromEulerDeg(-60f, 0f, -70f - breathe * 6f)
                target.thighL = Quat.fromEulerDeg(18f, 0f, 16f)
                target.thighR = Quat.fromEulerDeg(18f, 0f, -16f)
            }
            AnimState.PARACHUTE -> {
                target.hipYOffset = 0.05f
                target.torso = Quat.fromEulerDeg(6f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-155f, 0f, 22f)
                target.forearmL = Quat.fromEulerDeg(-25f, 0f, 0f)
                target.armR = Quat.fromEulerDeg(-155f, 0f, -22f)
                target.forearmR = Quat.fromEulerDeg(-25f, 0f, 0f)
                target.thighL = Quat.fromEulerDeg(-18f + breathe * 4f, 0f, 6f)
                target.shinL = Quat.fromEulerDeg(28f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-18f - breathe * 4f, 0f, -6f)
                target.shinR = Quat.fromEulerDeg(28f, 0f, 0f)
            }
            AnimState.KNOCKED -> {
                target.hipYOffset = -0.58f
                target.hipPitch = 68f
                target.head = Quat.fromEulerDeg(-48f, 0f, 0f)
                target.armL = Quat.fromEulerDeg(-85f + s * 22f, -10f, 12f)
                target.armR = Quat.fromEulerDeg(-85f - s * 22f, 10f, -12f)
                target.thighL = Quat.fromEulerDeg(-35f - s * 18f, 0f, 10f)
                target.shinL = Quat.fromEulerDeg(65f, 0f, 0f)
                target.thighR = Quat.fromEulerDeg(-35f + s * 18f, 0f, -10f)
                target.shinR = Quat.fromEulerDeg(65f, 0f, 0f)
            }
        }

        // Upper-body combat overlay decoupled from lower-body locomotion so firing/reloading never freezes movement
        if (upperAction != state) {
            when (upperAction) {
                AnimState.FIRE, AnimState.AIM -> {
                    val recoilKick = if (upperAction == AnimState.FIRE) -12f * abs(sin(time * 36f)) else 0f
                    target.armR = Quat.fromEulerDeg(-82f + recoilKick, 18f, -6f)
                    target.forearmR = Quat.fromEulerDeg(-25f, 0f, 0f)
                    target.armL = Quat.fromEulerDeg(-76f + recoilKick, -28f, 16f)
                    target.forearmL = Quat.fromEulerDeg(-40f, 0f, 0f)
                }
                AnimState.RELOAD -> {
                    target.armR = Quat.fromEulerDeg(-58f, 25f, -12f)
                    target.armL = Quat.fromEulerDeg(-65f + s * 22f, -32f, 15f)
                    target.forearmL = Quat.fromEulerDeg(-70f, 0f, 0f)
                }
                AnimState.INSPECT -> {
                    target.armR = Quat.fromEulerDeg(-66f, 28f, -18f)
                    target.forearmR = Quat.fromEulerDeg(-55f, 0f, 0f)
                }
                else -> Unit
            }
        }

        val blend = (dt * 12f).coerceIn(0.05f, 0.9f)
        current.hipYOffset += (target.hipYOffset - current.hipYOffset) * blend
        current.hipPitch += (target.hipPitch - current.hipPitch) * blend
        current.torso = Quat.slerp(current.torso, target.torso, blend)
        current.head = Quat.slerp(current.head, target.head, blend)
        current.armL = Quat.slerp(current.armL, target.armL, blend)
        current.forearmL = Quat.slerp(current.forearmL, target.forearmL, blend)
        current.armR = Quat.slerp(current.armR, target.armR, blend)
        current.forearmR = Quat.slerp(current.forearmR, target.forearmR, blend)
        current.thighL = Quat.slerp(current.thighL, target.thighL, blend)
        current.shinL = Quat.slerp(current.shinL, target.shinL, blend)
        current.thighR = Quat.slerp(current.thighR, target.thighR, blend)
        current.shinR = Quat.slerp(current.shinR, target.shinR, blend)
        return current
    }
}
