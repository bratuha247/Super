package com.example.entities

import com.example.levels.BossConfig
import kotlin.math.sin

enum class BossState {
    INTRO,
    PATROL,
    TELEGRAPH,
    CHARGE,
    SLAM,
    STUNNED,
    HIT,
    DEFEATED,
}

class BossProjectile(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 18f,
    var active: Boolean = false,
)

class Boss(val config: BossConfig) {
    val width: Float = 128f
    val height: Float = 132f
    var x: Float = config.arenaEndX - 180f
    var y: Float = config.groundY - height
    var vx: Float = 0f
    var vy: Float = 0f
    var hp: Int = config.maxHp
    val maxHp: Int = config.maxHp
    var state: BossState = BossState.INTRO
    var stateTimer: Float = 2.0f
    var animTime: Float = 0f
    var direction: Float = -1f
    var attackCycle: Int = 0
    var hitFlashTimer: Float = 0f
    var shockwaveActive: Boolean = false

    val projectiles = Array(6) { BossProjectile() }

    val left: Float get() = x
    val right: Float get() = x + width
    val top: Float get() = y
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width * 0.5f
    val centerY: Float get() = y + height * 0.5f
    val isAlive: Boolean get() = hp > 0 && state != BossState.DEFEATED

    fun update(dt: Float, heroX: Float) {
        animTime += dt
        stateTimer -= dt
        shockwaveActive = false
        if (hitFlashTimer > 0f) hitFlashTimer = (hitFlashTimer - dt).coerceAtLeast(0f)

        // Update pooled projectiles
        for (p in projectiles) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 420f * dt
            if (p.y > config.groundY + 80f || p.x < config.arenaStartX - 240f || p.x > config.arenaEndX + 240f) {
                p.active = false
            }
        }

        if (state == BossState.DEFEATED) {
            y += vy * dt
            vy += 650f * dt
            return
        }

        when (state) {
            BossState.INTRO -> {
                y = config.groundY - height - kotlin.math.abs(sin(animTime * 4f)) * 18f
                if (stateTimer <= 0f) {
                    state = BossState.PATROL
                    stateTimer = 2.1f
                }
            }
            BossState.PATROL -> {
                direction = if (heroX < centerX) -1f else 1f
                val patrolSpeed = 95f + config.worldId * 16f
                x += direction * patrolSpeed * dt
                y = config.groundY - height - kotlin.math.abs(sin(animTime * 4.5f)) * 12f
                if (stateTimer <= 0f) {
                    state = BossState.TELEGRAPH
                    stateTimer = 0.72f
                    attackCycle = (attackCycle + 1) % 3
                }
            }
            BossState.TELEGRAPH -> {
                y = config.groundY - height + sin(animTime * 28f) * 4f
                if (stateTimer <= 0f) {
                    when (attackCycle) {
                        0 -> {
                            state = BossState.CHARGE
                            direction = if (heroX < centerX) -1f else 1f
                            vx = direction * (330f + config.worldId * 28f)
                            stateTimer = 1.25f
                        }
                        1 -> {
                            state = BossState.SLAM
                            vy = -560f
                            vx = if (heroX < centerX) -140f else 140f
                            stateTimer = 1.6f
                        }
                        else -> {
                            fireOrbVolley(heroX)
                            state = BossState.STUNNED
                            stateTimer = 2.2f
                        }
                    }
                }
            }
            BossState.CHARGE -> {
                x += vx * dt
                if (stateTimer <= 0f || x <= config.arenaStartX || x + width >= config.arenaEndX) {
                    vx = 0f
                    state = BossState.STUNNED
                    stateTimer = 2.1f
                }
            }
            BossState.SLAM -> {
                x += vx * dt
                y += vy * dt
                vy += 1200f * dt
                if (y >= config.groundY - height) {
                    y = config.groundY - height
                    vy = 0f
                    vx = 0f
                    shockwaveActive = true
                    state = BossState.STUNNED
                    stateTimer = 2.2f
                }
            }
            BossState.STUNNED -> {
                // Vulnerable window so player can stomp!
                y = config.groundY - height
                if (stateTimer <= 0f) {
                    state = BossState.PATROL
                    stateTimer = 1.9f
                }
            }
            BossState.HIT -> {
                if (stateTimer <= 0f) {
                    state = BossState.PATROL
                    stateTimer = 1.8f
                }
            }
            BossState.DEFEATED -> Unit
        }

        x = x.coerceIn(config.arenaStartX, config.arenaEndX - width)
    }

    private fun fireOrbVolley(heroX: Float) {
        val dir = if (heroX < centerX) -1f else 1f
        var spawned = 0
        for (p in projectiles) {
            if (!p.active) {
                p.active = true
                p.x = centerX
                p.y = top + 40f
                p.vx = dir * (250f + spawned * 75f)
                p.vy = -210f - spawned * 80f
                p.radius = 18f
                spawned++
                if (spawned >= 2) break
            }
        }
    }

    fun takeHit(): Boolean {
        if (state == BossState.DEFEATED || hitFlashTimer > 0.1f) return false
        hp = (hp - 1).coerceAtLeast(0)
        hitFlashTimer = 0.45f
        if (hp == 0) {
            state = BossState.DEFEATED
            vy = -340f
            for (p in projectiles) p.active = false
            return true
        }
        state = BossState.HIT
        stateTimer = 0.65f
        return false
    }
}
