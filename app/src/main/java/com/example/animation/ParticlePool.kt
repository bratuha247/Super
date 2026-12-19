package com.example.animation

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleShape {
    CIRCLE,
    SPARK,
    LEAF,
    SNOW,
    RING,
}

class Particle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var size: Float = 6f
    var color: Int = 0xFFFFFFFF.toInt()
    var life: Float = 0f
    var maxLife: Float = 0.5f
    var gravity: Float = 0f
    var shape: ParticleShape = ParticleShape.CIRCLE
    var rotation: Float = 0f
    var rotSpeed: Float = 0f
}

/**
 * Fixed-capacity object pool preventing GC allocations inside the 60 FPS game loop.
 */
class ParticlePool(capacity: Int = 200) {
    private val pool = Array(capacity) { Particle() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val rng = Random(42)
    private var cursor = 0

    fun clear() {
        for (p in pool) p.active = false
    }

    fun spawn(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        size: Float,
        color: Int,
        maxLife: Float,
        gravity: Float = 0f,
        shape: ParticleShape = ParticleShape.CIRCLE,
    ) {
        val p = pool[cursor]
        cursor = (cursor + 1) % pool.size
        p.active = true
        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.size = size
        p.color = color
        p.life = maxLife
        p.maxLife = maxLife
        p.gravity = gravity
        p.shape = shape
        p.rotation = rng.nextFloat() * 360f
        p.rotSpeed = (rng.nextFloat() - 0.5f) * 280f
    }

    fun emitDustBurst(x: Float, y: Float, count: Int = 6, color: Int = 0xFFEFE9DC.toInt()) {
        for (i in 0 until count) {
            spawn(
                x = x + (rng.nextFloat() - 0.5f) * 28f,
                y = y - rng.nextFloat() * 6f,
                vx = (rng.nextFloat() - 0.5f) * 140f - 40f,
                vy = -30f - rng.nextFloat() * 80f,
                size = 6f + rng.nextFloat() * 7f,
                color = color,
                maxLife = 0.28f + rng.nextFloat() * 0.22f,
                gravity = 60f,
                shape = ParticleShape.CIRCLE,
            )
        }
    }

    fun emitCoinSparkle(x: Float, y: Float, color: Int = 0xFFFFD84D.toInt()) {
        for (i in 0 until 8) {
            val angle = (i / 8f) * (2f * PI.toFloat())
            val spd = 90f + rng.nextFloat() * 90f
            spawn(
                x = x,
                y = y,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                size = 5f + rng.nextFloat() * 5f,
                color = color,
                maxLife = 0.34f + rng.nextFloat() * 0.16f,
                gravity = 40f,
                shape = ParticleShape.SPARK,
            )
        }
    }

    fun emitReviveRing(x: Float, y: Float) {
        spawn(x, y, 0f, 0f, 18f, 0xFF42E8FF.toInt(), 0.72f, 0f, ParticleShape.RING)
        spawn(x, y, 0f, 0f, 32f, 0xFFFFD84D.toInt(), 0.86f, 0f, ParticleShape.RING)
        for (i in 0 until 20) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val spd = 110f + rng.nextFloat() * 210f
            spawn(
                x = x,
                y = y,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd - 60f,
                size = 7f + rng.nextFloat() * 6f,
                color = if (i % 2 == 0) 0xFF42E8FF.toInt() else 0xFFFFD84D.toInt(),
                maxLife = 0.65f + rng.nextFloat() * 0.3f,
                gravity = 160f,
                shape = ParticleShape.SPARK,
            )
        }
    }

    fun emitFirework(x: Float, y: Float, baseColor: Int) {
        for (i in 0 until 18) {
            val angle = (i / 18f) * (2f * PI.toFloat()) + rng.nextFloat() * 0.18f
            val spd = 130f + rng.nextFloat() * 190f
            spawn(
                x = x,
                y = y,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                size = 6f + rng.nextFloat() * 6f,
                color = if (i % 3 == 0) 0xFFFFFFFF.toInt() else baseColor,
                maxLife = 0.7f + rng.nextFloat() * 0.35f,
                gravity = 240f,
                shape = ParticleShape.SPARK,
            )
        }
    }

    fun update(dt: Float) {
        for (p in pool) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += p.gravity * dt
            p.rotation += p.rotSpeed * dt
            if (p.shape == ParticleShape.RING) {
                p.size += 210f * dt
            }
        }
    }

    fun draw(canvas: Canvas) {
        for (p in pool) {
            if (!p.active) continue
            val alpha = ((p.life / p.maxLife).coerceIn(0f, 1f) * 255).toInt()
            when (p.shape) {
                ParticleShape.CIRCLE -> {
                    paint.color = p.color
                    paint.alpha = alpha
                    canvas.drawCircle(p.x, p.y, p.size * (0.4f + 0.6f * (p.life / p.maxLife)), paint)
                }
                ParticleShape.SPARK -> {
                    paint.color = p.color
                    paint.alpha = alpha
                    canvas.save()
                    canvas.translate(p.x, p.y)
                    canvas.rotate(p.rotation)
                    val s = p.size
                    canvas.drawRect(-s * 0.3f, -s, s * 0.3f, s, paint)
                    canvas.drawRect(-s, -s * 0.3f, s, s * 0.3f, paint)
                    canvas.restore()
                }
                ParticleShape.LEAF -> {
                    paint.color = p.color
                    paint.alpha = alpha
                    canvas.save()
                    canvas.translate(p.x, p.y)
                    canvas.rotate(p.rotation)
                    canvas.drawOval(-p.size, -p.size * 0.45f, p.size, p.size * 0.45f, paint)
                    canvas.restore()
                }
                ParticleShape.SNOW -> {
                    paint.color = 0xFFFFFFFF.toInt()
                    paint.alpha = alpha
                    canvas.drawCircle(p.x, p.y, p.size * 0.6f, paint)
                }
                ParticleShape.RING -> {
                    strokePaint.color = p.color
                    strokePaint.alpha = alpha
                    strokePaint.strokeWidth = 6f * (p.life / p.maxLife) + 2f
                    canvas.drawCircle(p.x, p.y, p.size, strokePaint)
                }
            }
        }
        paint.alpha = 255
    }
}
