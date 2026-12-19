package com.example.animation

import com.example.entities.Player
import kotlin.math.abs

/**
 * Complete 20-state hero animation machine with smooth squash-and-stretch transitions.
 */
enum class HeroAnimState {
    IDLE,
    RUN,
    FAST_RUN,
    JUMP_PREP,
    JUMP_TAKEOFF,
    JUMP_RISE,
    JUMP_APEX,
    FALL,
    LAND,
    DOUBLE_JUMP,
    AIR_SPIN,
    SLIDE,
    ROLL,
    WALL_SLIDE,
    DAMAGE,
    RECOVERY,
    VICTORY,
    CELEBRATE,
    DEATH,
    RESPAWN,
}

class AnimationManager {
    fun updateHeroAnimation(player: Player, dt: Float, isVictory: Boolean, isDead: Boolean) {
        player.animTime += dt
        val speedAbs = abs(player.vx)
        player.scarfWave += dt * when {
            speedAbs > 420f -> 14f
            speedAbs > 30f -> 10f
            else -> 4.5f
        }

        val nextState = when {
            isDead -> HeroAnimState.DEATH
            player.respawnTimer > 0f -> HeroAnimState.RESPAWN
            isVictory -> if (player.victoryTimer > 1.0f) HeroAnimState.CELEBRATE else HeroAnimState.VICTORY
            player.damageTimer > 0f -> HeroAnimState.DAMAGE
            player.invincibilityTimer > 1.7f -> HeroAnimState.RECOVERY
            player.wallSlideTimer > 0f -> HeroAnimState.WALL_SLIDE
            player.isRolling -> HeroAnimState.ROLL
            player.isSliding -> HeroAnimState.SLIDE
            player.airSpinTimer > 0f -> HeroAnimState.AIR_SPIN
            player.jumpPrepTimer > 0f -> HeroAnimState.JUMP_PREP
            !player.grounded -> {
                when {
                    player.doubleJumpUsed && player.vy < -180f -> HeroAnimState.DOUBLE_JUMP
                    player.vy < -430f -> HeroAnimState.JUMP_TAKEOFF
                    player.vy < -85f -> HeroAnimState.JUMP_RISE
                    abs(player.vy) <= 85f -> HeroAnimState.JUMP_APEX
                    else -> HeroAnimState.FALL
                }
            }
            player.landTimer > 0f -> HeroAnimState.LAND
            speedAbs < 25f -> HeroAnimState.IDLE
            speedAbs > 430f -> HeroAnimState.FAST_RUN
            else -> HeroAnimState.RUN
        }

        if (nextState != player.animState) {
            player.animState = nextState
        }

        // Smooth squash-and-stretch target per state
        val targetSX: Float
        val targetSY: Float
        when (player.animState) {
            HeroAnimState.JUMP_PREP -> {
                targetSX = 1.18f; targetSY = 0.82f
            }
            HeroAnimState.JUMP_TAKEOFF, HeroAnimState.DOUBLE_JUMP -> {
                targetSX = 0.86f; targetSY = 1.16f
            }
            HeroAnimState.LAND -> {
                targetSX = 1.16f; targetSY = 0.84f
            }
            HeroAnimState.SLIDE -> {
                targetSX = 1.22f; targetSY = 0.72f
            }
            HeroAnimState.ROLL -> {
                targetSX = 0.94f; targetSY = 0.94f
            }
            HeroAnimState.DAMAGE -> {
                targetSX = 1.12f; targetSY = 0.88f
            }
            HeroAnimState.RESPAWN -> {
                targetSX = 1.08f; targetSY = 1.08f
            }
            else -> {
                targetSX = 1.0f; targetSY = 1.0f
            }
        }

        val lerpRate = (dt * 14f).coerceIn(0f, 1f)
        player.scaleX += (targetSX - player.scaleX) * lerpRate
        player.scaleY += (targetSY - player.scaleY) * lerpRate
    }
}
