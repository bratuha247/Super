package com.example.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.WorldInfo
import com.example.levels.PlatformDef
import com.example.levels.PlatformType
import kotlin.math.PI
import kotlin.math.sin

/**
 * Rich 5-layer parallax biome renderer for all 5 worlds plus platforms,
 * animated weather, water/lava, bridges, waterfalls, mushrooms, clouds, crystals, and final castle.
 */
class WorldRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        color = 0xFF14213D.toInt()
    }
    private val path = Path()
    private val rect = RectF()
    private var cachedWorldId = -1
    private var cachedSkyShader: LinearGradient? = null

    fun drawParallaxBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        cameraX: Float,
        worldTime: Float,
        world: WorldInfo,
    ) {
        // Layer 1: Distant sky gradient
        if (cachedWorldId != world.id || cachedSkyShader == null) {
            cachedWorldId = world.id
            cachedSkyShader = LinearGradient(
                0f, 0f, 0f, height,
                world.skyTopColor.toInt(),
                world.skyBottomColor.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        paint.shader = cachedSkyShader
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Celestial sun / moon / volcano glow
        val orbX = width * 0.78f
        val orbY = height * 0.22f
        paint.color = when (world.id) {
            5 -> 0x55FF6B2E
            4 -> 0x55FFD4A3
            3 -> 0x44FFFFFF
            else -> 0x44FFE97D
        }
        canvas.drawCircle(orbX, orbY, 92f, paint)
        paint.color = when (world.id) {
            5 -> 0xFFFF9248.toInt()
            3 -> 0xFFEBF9FF.toInt()
            else -> 0xFFFFF3A1.toInt()
        }
        canvas.drawCircle(orbX, orbY, 46f, paint)

        // Fluffy clouds or drifting ash clouds
        paint.color = if (world.id == 5) 0x55472852 else 0xCCFDFEFF.toInt()
        val cloudSpan = width + 360f
        for (i in 0 until 6) {
            val cx = (((i * 290f) - cameraX * 0.08f + worldTime * (12f + i * 2f)) % cloudSpan + cloudSpan) % cloudSpan - 180f
            val cy = 78f + (i % 3) * 58f
            canvas.drawCircle(cx, cy, 34f, paint)
            canvas.drawCircle(cx + 30f, cy - 12f, 28f, paint)
            canvas.drawCircle(cx + 60f, cy, 30f, paint)
        }

        // Layer 2: Distant mountains / pyramids / glaciers / airships / volcano peaks
        drawHillLayer(canvas, width, height, cameraX * 0.16f, height * 0.60f, 92f, 340f, world.hillFarColor.toInt(), world.id == 2 || world.id == 3 || world.id == 5)

        // Layer 3: Midground silhouettes & biome landmarks
        drawHillLayer(canvas, width, height, cameraX * 0.34f, height * 0.72f, 68f, 260f, world.hillMidColor.toInt(), false)
        drawBiomeLandmarks(canvas, width, height, cameraX * 0.34f, worldTime, world.id)

        // Layer 4: Distant atmospheric mist at bottom
        val mistColor = when (world.id) {
            5 -> 0x44FF5722
            3 -> 0x55E3F8FF
            2 -> 0x44FFD680
            else -> 0x33FFFFFF
        }
        paint.color = mistColor
        canvas.drawRect(0f, height * 0.80f, width, height, paint)
    }

    private fun drawHillLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        scrollX: Float,
        baseY: Float,
        amp: Float,
        period: Float,
        color: Int,
        pointed: Boolean,
    ) {
        paint.color = color
        path.reset()
        path.moveTo(-20f, height + 20f)
        val startIdx = (scrollX / period).toInt() - 1
        val count = (width / period).toInt() + 4
        for (i in 0..count) {
            val idx = startIdx + i
            val px = idx * period - scrollX
            val peakH = amp * (0.6f + 0.4f * kotlin.math.abs(sin(idx * 1.7f)))
            if (pointed) {
                path.lineTo(px, baseY)
                path.lineTo(px + period * 0.5f, baseY - peakH)
            } else {
                path.quadTo(px + period * 0.25f, baseY - peakH, px + period * 0.5f, baseY - peakH * 0.4f)
            }
        }
        path.lineTo(width + 60f, height + 20f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawBiomeLandmarks(canvas: Canvas, width: Float, height: Float, scrollX: Float, time: Float, worldId: Int) {
        val spacing = 280f
        val startIdx = (scrollX / spacing).toInt() - 1
        val count = (width / spacing).toInt() + 3
        val baseLine = height * 0.78f

        for (i in 0..count) {
            val idx = startIdx + i
            val sx = idx * spacing - scrollX
            when (worldId) {
                1 -> {
                    // Lush cartoon forest trees & waterfalls
                    if (idx % 3 == 0) {
                        paint.color = 0x9935D0FF.toInt()
                        canvas.drawRect(sx + 18f, baseLine - 90f, sx + 48f, height, paint)
                    } else {
                        paint.color = 0xFF6B4423.toInt()
                        canvas.drawRect(sx + 12f, baseLine - 70f, sx + 32f, baseLine + 10f, paint)
                        paint.color = 0xFF1F8A44.toInt()
                        canvas.drawCircle(sx + 22f, baseLine - 92f, 36f, paint)
                        paint.color = 0xFF39C463.toInt()
                        canvas.drawCircle(sx + 12f, baseLine - 102f, 24f, paint)
                    }
                }
                2 -> {
                    // Palm trees & golden pyramids
                    paint.color = 0xFF8D5B2B.toInt()
                    canvas.drawRect(sx + 20f, baseLine - 82f, sx + 32f, baseLine + 10f, paint)
                    paint.color = 0xFF2EA043.toInt()
                    canvas.drawOval(sx - 8f, baseLine - 98f, sx + 60f, baseLine - 76f, paint)
                }
                3 -> {
                    // Snow-capped evergreen pines
                    path.reset()
                    path.moveTo(sx + 20f, baseLine - 120f)
                    path.lineTo(sx - 18f, baseLine)
                    path.lineTo(sx + 58f, baseLine)
                    path.close()
                    paint.color = 0xFF2C667E.toInt()
                    canvas.drawPath(path, paint)
                    path.reset()
                    path.moveTo(sx + 20f, baseLine - 120f)
                    path.lineTo(sx + 2f, baseLine - 72f)
                    path.lineTo(sx + 38f, baseLine - 72f)
                    path.close()
                    paint.color = 0xFFF2FCFF.toInt()
                    canvas.drawPath(path, paint)
                }
                4 -> {
                    // Floating mini airship & distant sky islands
                    val floatY = baseLine - 170f - (idx % 2) * 55f + sin(time * 1.4f + idx) * 14f
                    paint.color = 0xFF8B5E3C.toInt()
                    canvas.drawOval(sx - 24f, floatY, sx + 56f, floatY + 26f, paint)
                    paint.color = 0xFFFFE5B4.toInt()
                    canvas.drawOval(sx - 10f, floatY - 38f, sx + 44f, floatY - 4f, paint)
                }
                5 -> {
                    // Glowing cyan & magenta crystal clusters
                    path.reset()
                    path.moveTo(sx + 10f, baseLine + 8f)
                    path.lineTo(sx + 26f, baseLine - 96f)
                    path.lineTo(sx + 44f, baseLine + 8f)
                    path.close()
                    paint.color = if (idx % 2 == 0) 0xFF42E8FF.toInt() else 0xFFD94BFF.toInt()
                    canvas.drawPath(path, paint)
                }
            }
        }
    }

    fun drawPlatform(canvas: Canvas, p: PlatformDef, drawX: Float, drawY: Float, world: WorldInfo, worldTime: Float) {
        when (p.type) {
            PlatformType.SPRING_PAD -> {
                val bounceSquash = sin(worldTime * 8f) * 2.5f
                rect.set(drawX, drawY + 8f, drawX + p.width, drawY + p.height + 6f)
                paint.color = 0xFF455A64.toInt()
                canvas.drawRoundRect(rect, 6f, 6f, paint)
                rect.set(drawX - 4f, drawY - 4f + bounceSquash, drawX + p.width + 4f, drawY + 12f + bounceSquash)
                paint.color = 0xFFFF5252.toInt()
                canvas.drawRoundRect(rect, 10f, 10f, paint)
                canvas.drawRoundRect(rect, 10f, 10f, outline)
                paint.color = 0xFFFFD54F.toInt()
                canvas.drawRect(drawX + 12f, drawY - 2f + bounceSquash, drawX + p.width - 12f, drawY + 5f + bounceSquash, paint)
            }
            PlatformType.BRIDGE, PlatformType.MOVING_H, PlatformType.MOVING_V, PlatformType.SECRET_LEDGE -> {
                rect.set(drawX, drawY, drawX + p.width, drawY + p.height)
                paint.color = when (p.type) {
                    PlatformType.SECRET_LEDGE -> 0xFFFFC62B.toInt()
                    PlatformType.MOVING_H, PlatformType.MOVING_V -> world.accentColor.toInt()
                    else -> 0xFF9C6635.toInt()
                }
                canvas.drawRoundRect(rect, 12f, 12f, paint)
                // Bright top lip highlight
                rect.set(drawX + 3f, drawY + 2f, drawX + p.width - 3f, drawY + 12f)
                paint.color = 0x55FFFFFF
                canvas.drawRoundRect(rect, 8f, 8f, paint)
                rect.set(drawX, drawY, drawX + p.width, drawY + p.height)
                canvas.drawRoundRect(rect, 12f, 12f, outline)
            }
            else -> {
                // Ground body with lush 2.5D top cap
                rect.set(drawX, drawY + 14f, drawX + p.width, drawY + p.height)
                paint.color = world.groundBodyColor.toInt()
                canvas.drawRect(rect, paint)

                // Subtle brick/stone strata texture
                paint.color = 0x22000000
                var sx = drawX + 24f
                while (sx < drawX + p.width - 28f) {
                    canvas.drawRoundRect(sx, drawY + 48f, sx + 48f, drawY + 72f, 6f, 6f, paint)
                    sx += 88f
                }

                // Bright biome cap
                rect.set(drawX - 2f, drawY, drawX + p.width + 2f, drawY + 24f)
                paint.color = when (p.type) {
                    PlatformType.SLIPPERY -> 0xFFC7F7FF.toInt()
                    PlatformType.CRUMBLE -> 0xFFB88762.toInt()
                    else -> world.groundTopColor.toInt()
                }
                canvas.drawRoundRect(rect, 12f, 12f, paint)
                canvas.drawRoundRect(rect, 12f, 12f, outline)

                // Cute tufts of grass / flowers / crystals along solid top
                if (p.type == PlatformType.SOLID && world.id == 1) {
                    paint.color = 0xFF39C463.toInt()
                    var gx = drawX + 28f
                    while (gx < drawX + p.width - 28f) {
                        canvas.drawCircle(gx, drawY - 3f, 8f, paint)
                        if (((gx / 28f).toInt() % 3) == 0) {
                            paint.color = 0xFFFF70A6.toInt()
                            canvas.drawCircle(gx + 14f, drawY - 6f, 4.5f, paint)
                            paint.color = 0xFF39C463.toInt()
                        }
                        gx += 76f
                    }
                }
            }
        }
    }

    fun drawGoalCastle(canvas: Canvas, goalX: Float, goalY: Float, world: WorldInfo, worldTime: Float) {
        val flagWave = sin(worldTime * 6f) * 8f
        // Castle gatehouse
        rect.set(goalX - 58f, goalY - 148f, goalX + 68f, goalY)
        paint.color = 0xFFF2E8D5.toInt()
        canvas.drawRoundRect(rect, 10f, 10f, paint)
        canvas.drawRoundRect(rect, 10f, 10f, outline)

        // Towers
        paint.color = 0xFFE3D5BC.toInt()
        canvas.drawRect(goalX - 74f, goalY - 196f, goalX - 30f, goalY, paint)
        canvas.drawRect(goalX - 74f, goalY - 196f, goalX - 30f, goalY, outline)
        canvas.drawRect(goalX + 40f, goalY - 196f, goalX + 84f, goalY, paint)
        canvas.drawRect(goalX + 40f, goalY - 196f, goalX + 84f, goalY, outline)

        // Pointed roofs
        paint.color = world.accentColor.toInt()
        drawTriangle(canvas, goalX - 52f, goalY - 256f, goalX - 82f, goalY - 196f, goalX - 22f, goalY - 196f)
        drawTriangle(canvas, goalX + 62f, goalY - 256f, goalX + 32f, goalY - 196f, goalX + 92f, goalY - 196f)

        // Archway doorway
        rect.set(goalX - 22f, goalY - 76f, goalX + 32f, goalY)
        paint.color = 0xFF14213D.toInt()
        canvas.drawRoundRect(rect, 26f, 26f, paint)

        // Victory waving banner flag
        paint.color = 0xFFFFC62B.toInt()
        path.reset()
        path.moveTo(goalX + 62f, goalY - 254f)
        path.lineTo(goalX + 114f, goalY - 238f + flagWave)
        path.lineTo(goalX + 62f, goalY - 218f)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawPath(path, outline)
    }

    fun drawWeatherOverlay(canvas: Canvas, width: Float, height: Float, worldId: Int, worldTime: Float) {
        when (worldId) {
            1 -> {
                // Drifting golden sunlit pollen / butterflies
                for (i in 0 until 10) {
                    val x = (i * 157f + worldTime * 32f) % width
                    val y = (i * 93f + sin(worldTime * 2f + i) * 45f) % height
                    paint.color = if (i % 2 == 0) 0xBBFFE97D.toInt() else 0xBBFF8FC7.toInt()
                    canvas.drawCircle(x, y, 4.5f, paint)
                }
            }
            3 -> {
                // Gentle falling snow
                paint.color = 0xCCFFFFFF.toInt()
                for (i in 0 until 24) {
                    val x = (i * 91f + sin(worldTime + i) * 28f + width) % width
                    val y = (i * 57f + worldTime * (85f + (i % 4) * 18f)) % height
                    canvas.drawCircle(x, y, 3f + (i % 3) * 1.5f, paint)
                }
            }
            5 -> {
                // Rising glowing volcanic embers
                for (i in 0 until 18) {
                    val x = (i * 107f + sin(worldTime * 1.6f + i) * 32f + width) % width
                    val y = height - ((i * 73f + worldTime * (70f + (i % 3) * 22f)) % height)
                    paint.color = if (i % 2 == 0) 0xCCFF882B.toInt() else 0xBB42E8FF.toInt()
                    canvas.drawCircle(x, y, 3.5f, paint)
                }
            }
            else -> Unit
        }
    }

    private fun drawTriangle(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        path.reset()
        path.moveTo(x1, y1)
        path.lineTo(x2, y2)
        path.lineTo(x3, y3)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawPath(path, outline)
    }
}
