package com.example.entities

import com.example.levels.EnemySpawnDef
import com.example.levels.EnemyType
import kotlin.math.sin

enum class EnemyAnimState {
    IDLE,
    WALK,
    ATTACK,
    HIT,
    DEFEAT,
}

class Enemy(
    val id: Int,
    val type: EnemyType,
    val startX: Float,
    val startY: Float,
    val patrolRange: Float,
    val speed: Float,
) {
    var x: Float = startX
    var y: Float = startY
    val width: Float = type.baseWidth
    val height: Float = type.baseHeight
    var direction: Float = -1f
    var animState: EnemyAnimState = EnemyAnimState.WALK
    var animTime: Float = (id * 0.6f)
    var alive: Boolean = true
    var defeatTimer: Float = 0f
    var hitFlashTimer: Float = 0f
    var vy: Float = 0f

    val left: Float get() = x
    val right: Float get() = x + width
    val top: Float get() = y
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width * 0.5f
    val centerY: Float get() = y + height * 0.5f

    fun update(dt: Float, heroX: Float) {
        animTime += dt
        if (hitFlashTimer > 0f) hitFlashTimer = (hitFlashTimer - dt).coerceAtLeast(0f)

        if (!alive) {
            defeatTimer += dt
            y += vy * dt
            vy += 760f * dt
            return
        }

        val distanceToHero = kotlin.math.abs(heroX - centerX)
        if (distanceToHero < 260f && animState != EnemyAnimState.HIT) {
            animState = EnemyAnimState.ATTACK
        } else if (animState != EnemyAnimState.HIT) {
            animState = EnemyAnimState.WALK
        }

        when (type) {
            EnemyType.LEAF_WING, EnemyType.MIST_WISP, EnemyType.SKY_BOMBARD -> {
                x += direction * speed * dt
                y = startY + sin(animTime * 3.1f) * 24f
            }
            EnemyType.BOUNCE_SLIME -> {
                x += direction * speed * 0.72f * dt
                val bounce = kotlin.math.abs(sin(animTime * 3.4f))
                y = startY - bounce * 42f
            }
            EnemyType.PEBBLE_ROLLER, EnemyType.ZEPHYR_RUNNER -> {
                x += direction * speed * 1.25f * dt
            }
            EnemyType.CINDER_SPRITE -> {
                x += direction * speed * 0.85f * dt
                y = startY + sin(animTime * 4.5f) * 14f
            }
            else -> {
                x += direction * speed * dt
            }
        }

        if (x < startX - patrolRange) {
            x = startX - patrolRange
            direction = 1f
        } else if (x > startX + patrolRange) {
            x = startX + patrolRange
            direction = -1f
        }
    }

    fun defeat() {
        if (!alive) return
        alive = false
        animState = EnemyAnimState.DEFEAT
        hitFlashTimer = 0.25f
        vy = -260f
    }

    companion object {
        fun fromSpawn(spawn: EnemySpawnDef): Enemy = Enemy(
            id = spawn.id,
            type = spawn.type,
            startX = spawn.x,
            startY = spawn.y,
            patrolRange = spawn.patrolRange,
            speed = spawn.speed,
        )
    }
}
