package com.example.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.entities.Boss
import com.example.entities.BossState
import com.example.entities.Enemy
import com.example.levels.ChestDef
import com.example.levels.CoinDef
import com.example.levels.CoinType
import com.example.levels.EnemyType
import com.example.levels.HazardDef
import com.example.levels.HazardType
import kotlin.math.cos
import kotlin.math.sin

class EntityRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        color = 0xFF14213D.toInt()
    }
    private val path = Path()
    private val rect = RectF()

    fun drawCoin(canvas: Canvas, coin: CoinDef, worldTime: Float) {
        val bob = sin(worldTime * 4.5f + coin.phase) * 7f
        val spinWidth = (0.35f + 0.65f * kotlin.math.abs(cos(worldTime * 3.8f + coin.phase))) * coin.type.radius
        val r = coin.type.radius
        val cy = coin.y + bob

        val baseColor = when (coin.type) {
            CoinType.BRONZE -> 0xFFD8844A.toInt()
            CoinType.SILVER -> 0xFFD7E2F0.toInt()
            CoinType.GOLD -> 0xFFFFC62B.toInt()
        }
        val glowColor = when (coin.type) {
            CoinType.BRONZE -> 0x44FF9E57
            CoinType.SILVER -> 0x55FFFFFF
            CoinType.GOLD -> 0x66FFE96B
        }

        paint.color = glowColor
        canvas.drawCircle(coin.x, cy, r + 9f, paint)

        rect.set(coin.x - spinWidth, cy - r, coin.x + spinWidth, cy + r)
        paint.color = baseColor
        canvas.drawOval(rect, paint)
        canvas.drawOval(rect, outline)

        // Inner sheen
        rect.set(coin.x - spinWidth * 0.55f, cy - r * 0.55f, coin.x + spinWidth * 0.55f, cy + r * 0.55f)
        paint.color = 0x77FFFFFF
        canvas.drawOval(rect, paint)
    }

    fun drawChest(canvas: Canvas, chest: ChestDef, opened: Boolean, worldTime: Float) {
        val y = chest.y
        val pulse = if (!opened) sin(worldTime * 5f) * 3f else 0f
        if (!opened) {
            paint.color = 0x44FFD84D
            canvas.drawCircle(chest.x + 28f, y + 18f, 38f + pulse, paint)
        }
        rect.set(chest.x, y + 10f, chest.x + 56f, y + 46f)
        paint.color = if (opened) 0xFF6B4423.toInt() else 0xFF9C5E26.toInt()
        canvas.drawRoundRect(rect, 8f, 8f, paint)
        canvas.drawRoundRect(rect, 8f, 8f, outline)

        // Lid
        rect.set(chest.x - 2f, if (opened) y - 16f else y, chest.x + 58f, if (opened) y + 12f else y + 20f)
        paint.color = 0xFFB8722B.toInt()
        canvas.drawRoundRect(rect, 8f, 8f, paint)
        canvas.drawRoundRect(rect, 8f, 8f, outline)

        // Gold latch
        paint.color = 0xFFFFC62B.toInt()
        canvas.drawRoundRect(chest.x + 22f, y + 14f, chest.x + 34f, y + 26f, 3f, 3f, paint)
        canvas.drawRoundRect(chest.x + 22f, y + 14f, chest.x + 34f, y + 26f, 3f, 3f, outline)
    }

    fun drawCheckpoint(canvas: Canvas, x: Float, groundY: Float, activated: Boolean, worldTime: Float) {
        paint.color = 0xFF7B8FA6.toInt()
        canvas.drawRect(x - 4f, groundY - 98f, x + 4f, groundY, paint)
        canvas.drawRect(x - 4f, groundY - 98f, x + 4f, groundY, outline)

        val wave = sin(worldTime * 7f) * 5f
        paint.color = if (activated) 0xFF25D366.toInt() else 0xFFFF7A21.toInt()
        path.reset()
        path.moveTo(x + 4f, groundY - 96f)
        path.lineTo(x + 48f, groundY - 82f + wave)
        path.lineTo(x + 4f, groundY - 62f)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawPath(path, outline)
    }

    fun drawHazard(canvas: Canvas, h: HazardDef, worldTime: Float) {
        when (h.type) {
            HazardType.SPIKE -> {
                paint.color = 0xFFD7E2F0.toInt()
                for (i in 0 until 2) {
                    val sx = h.x + i * (h.width * 0.5f)
                    path.reset()
                    path.moveTo(sx, h.y + h.height)
                    path.lineTo(sx + h.width * 0.25f, h.y)
                    path.lineTo(sx + h.width * 0.5f, h.y + h.height)
                    path.close()
                    canvas.drawPath(path, paint)
                    canvas.drawPath(path, outline)
                }
            }
            HazardType.ROTATING_SAW -> {
                val cx = h.x + h.width * 0.5f
                val cy = h.y + h.height * 0.5f
                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate((worldTime * 290f) % 360f)
                paint.color = 0xFFB0BEC5.toInt()
                val r = h.width * 0.45f
                canvas.drawCircle(0f, 0f, r, paint)
                for (t in 0 until 8) {
                    canvas.rotate(45f)
                    path.reset()
                    path.moveTo(-6f, -r)
                    path.lineTo(0f, -r - 12f)
                    path.lineTo(6f, -r)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                canvas.drawCircle(0f, 0f, r, outline)
                paint.color = 0xFFE84242.toInt()
                canvas.drawCircle(0f, 0f, 8f, paint)
                canvas.restore()
            }
            HazardType.LOW_GATE_SLIDE -> {
                // Sturdy overhead barrier with bright downward chevron indicator
                rect.set(h.x, h.y, h.x + h.width, h.y + h.height)
                paint.color = 0xFF5D4037.toInt()
                canvas.drawRoundRect(rect, 10f, 10f, paint)
                paint.color = 0xFFFF7A21.toInt()
                canvas.drawRect(h.x + 8f, h.y + h.height - 20f, h.x + h.width - 8f, h.y + h.height - 6f, paint)
                canvas.drawRoundRect(rect, 10f, 10f, outline)
            }
            HazardType.LAVA_GEYSER -> {
                val cycle = sin(worldTime * 2.2f + h.phase)
                val rise = if (cycle < 0.2f) 0f else (cycle - 0.2f) / 0.8f * 115f
                if (rise > 4f) {
                    rect.set(h.x + 6f, h.y - rise, h.x + h.width - 6f, h.y + h.height)
                    paint.color = 0xFFFF6D00.toInt()
                    canvas.drawRoundRect(rect, 18f, 18f, paint)
                    rect.set(h.x + 14f, h.y - rise + 10f, h.x + h.width - 14f, h.y + h.height)
                    paint.color = 0xFFFFEA00.toInt()
                    canvas.drawRoundRect(rect, 14f, 14f, paint)
                } else {
                    paint.color = 0xFFFF5722.toInt()
                    canvas.drawOval(h.x, h.y + h.height - 14f, h.x + h.width, h.y + h.height + 6f, paint)
                }
            }
            HazardType.FALLING_ICICLE -> {
                val t = (worldTime * 0.9f + h.phase) % 2.4f
                val drop = if (t < 1.1f) 0f else ((t - 1.1f) * 260f).coerceAtMost(210f)
                path.reset()
                path.moveTo(h.x + 4f, h.y + drop)
                path.lineTo(h.x + h.width - 4f, h.y + drop)
                path.lineTo(h.x + h.width * 0.5f, h.y + h.height + drop)
                path.close()
                paint.color = 0xFF9BE7FF.toInt()
                canvas.drawPath(path, paint)
                canvas.drawPath(path, outline)
            }
        }
    }

    fun drawEnemy(canvas: Canvas, e: Enemy) {
        val bodyColor = when (e.type) {
            EnemyType.FOREST_SPROUT -> 0xFF4CAF50.toInt()
            EnemyType.LEAF_WING -> 0xFF8BC34A.toInt()
            EnemyType.PEBBLE_ROLLER -> 0xFF78909C.toInt()
            EnemyType.DUNE_BEETLE -> 0xFFFFB300.toInt()
            EnemyType.GLACIER_IMP -> 0xFF29B6F6.toInt()
            EnemyType.BOUNCE_SLIME -> 0xFFAB47BC.toInt()
            EnemyType.MIST_WISP -> 0xFFE1BEE7.toInt()
            EnemyType.CRYSTAL_SENTINEL -> 0xFFD500F9.toInt()
            EnemyType.CINDER_SPRITE -> 0xFFFF5722.toInt()
            EnemyType.SHELL_KNIGHT -> 0xFF546E7A.toInt()
            EnemyType.ZEPHYR_RUNNER -> 0xFF26C6DA.toInt()
            EnemyType.SKY_BOMBARD -> 0xFFFF7043.toInt()
        }

        canvas.save()
        canvas.translate(e.centerX, e.centerY)
        if (!e.alive) canvas.rotate(e.defeatTimer * 420f)
        val hop = sin(e.animTime * 9f) * 3f
        val hw = e.width * 0.5f
        val hh = e.height * 0.5f

        paint.color = if (e.hitFlashTimer > 0f) Color.WHITE else bodyColor
        // Wings for flying types
        if (e.type == EnemyType.LEAF_WING || e.type == EnemyType.SKY_BOMBARD) {
            val flap = sin(e.animTime * 16f) * 14f
            canvas.drawOval(-hw - 16f, -12f + flap, -4f, 6f + flap, paint)
            canvas.drawOval(4f, -12f + flap, hw + 16f, 6f + flap, paint)
        }

        rect.set(-hw, -hh + hop, hw, hh + hop)
        canvas.drawRoundRect(rect, hh * 0.65f, hh * 0.65f, paint)
        canvas.drawRoundRect(rect, hh * 0.65f, hh * 0.65f, outline)

        // Cute / mischievous cartoon eyes
        val eyeOffsetX = e.direction * 6f
        paint.color = Color.WHITE
        canvas.drawCircle(-9f + eyeOffsetX, -4f + hop, 7f, paint)
        canvas.drawCircle(9f + eyeOffsetX, -4f + hop, 7f, paint)
        paint.color = 0xFF14213D.toInt()
        canvas.drawCircle(-9f + eyeOffsetX * 1.2f, -4f + hop, 3.3f, paint)
        canvas.drawCircle(9f + eyeOffsetX * 1.2f, -4f + hop, 3.3f, paint)

        // Flame hazard crown for non-stomp-safe Cinder Sprite
        if (!e.type.stompSafe) {
            paint.color = 0xFFFFEA00.toInt()
            path.reset()
            path.moveTo(-12f, -hh + hop)
            path.lineTo(0f, -hh - 16f + hop)
            path.lineTo(12f, -hh + hop)
            path.close()
            canvas.drawPath(path, paint)
        }
        canvas.restore()
    }

    fun drawBoss(canvas: Canvas, boss: Boss) {
        val primaryColor = when (boss.config.worldId) {
            1 -> 0xFF2E7D32.toInt()
            2 -> 0xFFD98A2B.toInt()
            3 -> 0xFF26A6D6.toInt()
            4 -> 0xFFE65180.toInt()
            else -> 0xFF7B1FA2.toInt()
        }
        val glowColor = when (boss.config.worldId) {
            1 -> 0xFF9BFF75.toInt()
            2 -> 0xFFFFE066.toInt()
            3 -> 0xFFC7F7FF.toInt()
            4 -> 0xFFFFC194.toInt()
            else -> 0xFFFF5252.toInt()
        }

        // Boss projectiles
        for (p in boss.projectiles) {
            if (!p.active) continue
            paint.color = glowColor
            canvas.drawCircle(p.x, p.y, p.radius + 5f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(p.x, p.y, p.radius * 0.55f, paint)
            canvas.drawCircle(p.x, p.y, p.radius, outline)
        }

        canvas.save()
        canvas.translate(boss.centerX, boss.centerY)
        if (boss.state == BossState.DEFEATED) canvas.rotate(boss.animTime * 220f)
        val hw = boss.width * 0.5f
        val hh = boss.height * 0.5f

        paint.color = if (boss.hitFlashTimer > 0f) Color.WHITE else primaryColor
        rect.set(-hw, -hh, hw, hh)
        canvas.drawRoundRect(rect, 34f, 34f, paint)
        canvas.drawRoundRect(rect, 34f, 34f, outline)

        // Boss crown / horns
        paint.color = glowColor
        path.reset()
        path.moveTo(-36f, -hh + 8f)
        path.lineTo(-28f, -hh - 28f)
        path.lineTo(-6f, -hh + 2f)
        path.lineTo(0f, -hh - 34f)
        path.lineTo(12f, -hh + 2f)
        path.lineTo(30f, -hh - 28f)
        path.lineTo(38f, -hh + 8f)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawPath(path, outline)

        // Fierce cartoon eyes
        paint.color = if (boss.state == BossState.TELEGRAPH) 0xFFFFEA00.toInt() else Color.WHITE
        canvas.drawOval(-32f, -22f, -8f, 6f, paint)
        canvas.drawOval(8f, -22f, 32f, 6f, paint)
        paint.color = 0xFF14213D.toInt()
        canvas.drawCircle(-18f + boss.direction * 5f, -8f, 6f, paint)
        canvas.drawCircle(20f + boss.direction * 5f, -8f, 6f, paint)

        // Stunned orbiting stars signaling stomp vulnerability!
        if (boss.state == BossState.STUNNED) {
            paint.color = 0xFFFFD84D.toInt()
            for (i in 0 until 3) {
                val angle = boss.animTime * 6f + i * 2.1f
                canvas.drawCircle(cos(angle) * 44f, -hh - 28f + sin(angle) * 10f, 8f, paint)
            }
        }
        canvas.restore()
    }
}
