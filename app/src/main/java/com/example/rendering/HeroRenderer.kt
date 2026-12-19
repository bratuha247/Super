package com.example.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.animation.HeroAnimState
import com.example.data.HatStyle
import com.example.data.HeroSkin
import com.example.entities.Player
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Articulated 2.5D cartoon hero renderer supporting all 20 animation states
 * and all 15 unique outfits, hats, scarves, and glowing magical backpacks.
 */
class HeroRenderer {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.6f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = 0xFF14213D.toInt()
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x440D1B2A }
    private val path = Path()
    private val rect = RectF()

    fun drawHero(canvas: Canvas, player: Player, skin: HeroSkin, groundShadowY: Float?) {
        // Invincibility blink
        if (player.invincibilityTimer > 0f && ((player.animTime * 18f).toInt() % 2 == 0) && player.respawnTimer <= 0f) {
            return
        }

        // Soft ground contact shadow
        if (groundShadowY != null) {
            val heightDelta = (groundShadowY - player.bottom).coerceIn(0f, 240f)
            val shadowScale = (1f - heightDelta / 290f).coerceIn(0.32f, 1f)
            shadowPaint.alpha = (88 * shadowScale).toInt()
            canvas.drawOval(
                player.centerX - 30f * shadowScale,
                groundShadowY - 7f,
                player.centerX + 30f * shadowScale,
                groundShadowY + 8f,
                shadowPaint,
            )
        }

        canvas.save()
        canvas.translate(player.centerX, player.bottom)
        canvas.scale(player.scaleX * player.facingDir, player.scaleY)

        // Spin/roll/celebrate rotation
        val rot = when (player.animState) {
            HeroAnimState.AIR_SPIN, HeroAnimState.DOUBLE_JUMP -> (player.animTime * 720f) % 360f
            HeroAnimState.ROLL -> (player.animTime * 860f) % 360f
            HeroAnimState.SLIDE -> -22f
            HeroAnimState.DAMAGE -> -16f
            HeroAnimState.DEATH -> -68f
            HeroAnimState.JUMP_TAKEOFF, HeroAnimState.JUMP_RISE -> -8f
            HeroAnimState.FALL -> 8f
            HeroAnimState.WALL_SLIDE -> 14f
            HeroAnimState.FAST_RUN -> 10f
            else -> 4f
        }
        if (player.animState == HeroAnimState.ROLL || player.animState == HeroAnimState.AIR_SPIN || player.animState == HeroAnimState.DOUBLE_JUMP) {
            canvas.translate(0f, -38f)
            canvas.rotate(rot)
            canvas.translate(0f, 38f)
        } else {
            canvas.rotate(rot)
        }

        val stride = when (player.animState) {
            HeroAnimState.FAST_RUN -> sin(player.animTime * 19f)
            HeroAnimState.RUN -> sin(player.animTime * 14f)
            HeroAnimState.VICTORY, HeroAnimState.CELEBRATE -> sin(player.animTime * 10f) * 0.4f
            else -> 0f
        }
        val bob = when (player.animState) {
            HeroAnimState.RUN -> kotlin.math.abs(sin(player.animTime * 14f)) * 5f
            HeroAnimState.FAST_RUN -> kotlin.math.abs(sin(player.animTime * 19f)) * 7f
            HeroAnimState.IDLE -> sin(player.animTime * 3.5f) * 2.5f
            HeroAnimState.CELEBRATE -> kotlin.math.abs(sin(player.animTime * 9f)) * 14f
            else -> 0f
        }

        canvas.translate(0f, -bob)

        // 1. Magical backpack behind torso
        drawBackpack(canvas, skin, player.animTime)

        // 2. Flowing multi-segment scarf
        drawScarf(canvas, skin, player.scarfWave)

        // 3. Back leg & brown adventure boot
        drawLeg(canvas, -6f, stride * -17f, skin.pantsColor.toInt(), skin.bootColor.toInt(), player.animState == HeroAnimState.SLIDE)

        // 4. Front leg & brown adventure boot
        drawLeg(canvas, 6f, stride * 17f, skin.pantsColor.toInt(), skin.bootColor.toInt(), player.animState == HeroAnimState.SLIDE)

        // 5. Royal blue adventure jacket torso
        rect.set(-19f, -54f, 19f, -18f)
        fill.color = skin.jacketColor.toInt()
        canvas.drawRoundRect(rect, 11f, 11f, fill)
        // Jacket shade stripe
        rect.set(-18f, -34f, 18f, -19f)
        fill.color = skin.jacketShade.toInt()
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        rect.set(-19f, -54f, 19f, -18f)
        canvas.drawRoundRect(rect, 11f, 11f, outline)

        // Gold buttons & belt
        fill.color = 0xFF6B3E26.toInt()
        canvas.drawRect(-18f, -29f, 18f, -23f, fill)
        fill.color = 0xFFFFC62B.toInt()
        canvas.drawCircle(5f, -45f, 2.8f, fill)
        canvas.drawCircle(5f, -36f, 2.8f, fill)
        canvas.drawRect(-3f, -29.5f, 7f, -22.5f, fill)

        // 6. Front swinging arm
        val armAngle = when (player.animState) {
            HeroAnimState.VICTORY, HeroAnimState.CELEBRATE -> -125f + sin(player.animTime * 12f) * 14f
            HeroAnimState.JUMP_TAKEOFF, HeroAnimState.JUMP_RISE -> -65f
            HeroAnimState.FALL -> -110f
            else -> stride * -28f
        }
        canvas.save()
        canvas.translate(-2f, -48f)
        canvas.rotate(armAngle)
        rect.set(-6f, -4f, 7f, 20f)
        fill.color = skin.jacketColor.toInt()
        canvas.drawRoundRect(rect, 6f, 6f, fill)
        canvas.drawRoundRect(rect, 6f, 6f, outline)
        fill.color = 0xFFFFC8A2.toInt()
        canvas.drawCircle(0.5f, 22f, 6f, fill)
        canvas.drawCircle(0.5f, 22f, 6f, outline)
        canvas.restore()

        // 7. Expressive Head + Hair + Hat
        drawHeadAndHat(canvas, skin, player)

        // 8. Scarf collar wrap over neck
        rect.set(-18f, -58f, 19f, -47f)
        fill.color = skin.scarfColor.toInt()
        canvas.drawRoundRect(rect, 7f, 7f, fill)
        canvas.drawRoundRect(rect, 7f, 7f, outline)

        // 9. Recovery / Respawn magical aura
        if (player.respawnTimer > 0f || player.invincibilityTimer > 0.2f) {
            outline.color = skin.packGlowColor.toInt()
            outline.alpha = 140
            outline.strokeWidth = 4f
            canvas.drawCircle(0f, -44f, 44f + sin(player.animTime * 16f) * 4f, outline)
            outline.color = 0xFF14213D.toInt()
            outline.alpha = 255
            outline.strokeWidth = 3.6f
        }

        canvas.restore()
    }

    /** Standalone animated preview for Shop & Character Selection cards. */
    fun drawPreview(canvas: Canvas, width: Float, height: Float, skin: HeroSkin, time: Float) {
        val dummy = Player().apply {
            x = width * 0.5f - 26f
            y = height * 0.80f - standingHeight
            vx = 280f
            grounded = true
            animState = HeroAnimState.RUN
            animTime = time
            scarfWave = time * 10f
        }
        val scale = (minOf(width, height) / 138f).coerceIn(0.65f, 1.5f)
        canvas.save()
        canvas.translate(width * 0.5f, height * 0.84f)
        canvas.scale(scale, scale)
        canvas.translate(-dummy.centerX, -dummy.bottom)
        drawHero(canvas, dummy, skin, dummy.bottom)
        canvas.restore()
    }

    private fun drawBackpack(canvas: Canvas, skin: HeroSkin, animTime: Float) {
        rect.set(-34f, -54f, -15f, -23f)
        fill.color = skin.backpackColor.toInt()
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        canvas.drawRoundRect(rect, 8f, 8f, outline)
        // Glowing crystal core
        val pulse = 5.5f + sin(animTime * 7f) * 1.4f
        fill.color = skin.packGlowColor.toInt()
        canvas.drawCircle(-25f, -38f, pulse + 2.5f, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(-25f, -38f, pulse * 0.55f, fill)
    }

    private fun drawScarf(canvas: Canvas, skin: HeroSkin, wave: Float) {
        path.reset()
        path.moveTo(-12f, -53f)
        val w1 = sin(wave) * 7f
        val w2 = sin(wave + 1.2f) * 11f
        path.cubicTo(-30f, -56f + w1, -44f, -44f + w2, -56f, -50f + w2 * 0.8f)
        path.lineTo(-50f, -37f + w2 * 0.8f)
        path.cubicTo(-36f, -34f + w1, -24f, -44f, -10f, -45f)
        path.close()
        fill.color = skin.scarfColor.toInt()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, outline)
    }

    private fun drawLeg(canvas: Canvas, hipX: Float, swingOffset: Float, pantsColor: Int, bootColor: Int, sliding: Boolean) {
        val footX = if (sliding) hipX + 20f else hipX + swingOffset
        val footY = if (sliding) -8f else -4f - kotlin.math.abs(swingOffset) * 0.25f

        outline.strokeWidth = 10f
        outline.color = pantsColor
        canvas.drawLine(hipX, -22f, footX, footY - 4f, outline)
        outline.strokeWidth = 3.6f
        outline.color = 0xFF14213D.toInt()

        // Boot
        rect.set(footX - 9f, footY - 9f, footX + 14f, footY + 4f)
        fill.color = bootColor
        canvas.drawRoundRect(rect, 5f, 5f, fill)
        canvas.drawRoundRect(rect, 5f, 5f, outline)
    }

    private fun drawHeadAndHat(canvas: Canvas, skin: HeroSkin, player: Player) {
        // Face
        fill.color = 0xFFFFCFB0.toInt()
        canvas.drawCircle(2f, -72f, 20.5f, fill)
        canvas.drawCircle(2f, -72f, 20.5f, outline)

        // Rosy cheek
        fill.color = 0x55FF6B6B
        canvas.drawOval(8f, -68f, 16f, -63f, fill)

        // Expressive cartoon eye (blink briefly every 3.5s)
        val blinking = (player.animTime % 3.5f) > 3.36f && player.animState != HeroAnimState.DAMAGE
        if (blinking) {
            canvas.drawLine(6f, -73f, 15f, -73f, outline)
        } else {
            fill.color = Color.WHITE
            canvas.drawOval(5f, -81f, 18f, -67f, fill)
            canvas.drawOval(5f, -81f, 18f, -67f, outline)
            fill.color = skin.eyeColor.toInt()
            canvas.drawCircle(12.5f, -73.5f, 4.8f, fill)
            fill.color = 0xFF14213D.toInt()
            canvas.drawCircle(13.2f, -73.5f, 2.5f, fill)
            fill.color = Color.WHITE
            canvas.drawCircle(14.3f, -76f, 1.8f, fill)
        }

        // Smile or surprise expression
        if (player.animState == HeroAnimState.DAMAGE || player.animState == HeroAnimState.DEATH) {
            fill.color = 0xFF7B2D26.toInt()
            canvas.drawCircle(11f, -60f, 3.8f, fill)
        } else {
            rect.set(5f, -66f, 16f, -58f)
            canvas.drawArc(rect, 10f, 150f, false, outline)
        }

        // Spiky adventure hair
        path.reset()
        path.moveTo(-18f, -75f)
        path.lineTo(-26f, -86f)
        path.lineTo(-14f, -89f)
        path.lineTo(-16f, -101f)
        path.lineTo(-3f, -94f)
        path.lineTo(8f, -104f)
        path.lineTo(13f, -92f)
        path.lineTo(25f, -94f)
        path.lineTo(18f, -82f)
        path.lineTo(8f, -84f)
        path.lineTo(-8f, -82f)
        path.close()
        fill.color = skin.hairColor.toInt()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, outline)

        // Optional hat / crown cosmetic per skin
        when (skin.hatStyle) {
            HatStyle.NONE -> Unit
            HatStyle.EXPLORER_GOGGLES -> {
                fill.color = 0xFF3E4A59.toInt()
                canvas.drawRect(-18f, -88f, 19f, -82f, fill)
                fill.color = 0xFFFF922B.toInt()
                canvas.drawCircle(12f, -85f, 6f, fill)
                canvas.drawCircle(12f, -85f, 6f, outline)
            }
            HatStyle.CRYSTAL_CROWN -> {
                path.reset()
                path.moveTo(-12f, -94f)
                path.lineTo(-10f, -110f)
                path.lineTo(-1f, -100f)
                path.lineTo(6f, -114f)
                path.lineTo(12f, -100f)
                path.lineTo(19f, -109f)
                path.lineTo(16f, -94f)
                path.close()
                fill.color = 0xFFFFC62B.toInt()
                canvas.drawPath(path, fill)
                canvas.drawPath(path, outline)
            }
            HatStyle.WINTER_BEANIE -> {
                rect.set(-18f, -104f, 18f, -84f)
                fill.color = skin.scarfColor.toInt()
                canvas.drawRoundRect(rect, 12f, 12f, fill)
                canvas.drawRoundRect(rect, 12f, 12f, outline)
                fill.color = Color.WHITE
                canvas.drawCircle(-1f, -107f, 6f, fill)
                canvas.drawCircle(-1f, -107f, 6f, outline)
            }
            HatStyle.WIZARD_HAT -> {
                path.reset()
                path.moveTo(-22f, -88f)
                path.lineTo(0f, -124f)
                path.lineTo(24f, -88f)
                path.close()
                fill.color = skin.jacketShade.toInt()
                canvas.drawPath(path, fill)
                canvas.drawPath(path, outline)
            }
            HatStyle.DRAGON_HORNS -> {
                fill.color = 0xFFFFD54F.toInt()
                path.reset()
                path.moveTo(-8f, -94f); path.lineTo(-18f, -115f); path.lineTo(0f, -97f); path.close()
                canvas.drawPath(path, fill); canvas.drawPath(path, outline)
                path.reset()
                path.moveTo(8f, -94f); path.lineTo(20f, -115f); path.lineTo(15f, -94f); path.close()
                canvas.drawPath(path, fill); canvas.drawPath(path, outline)
            }
            else -> {
                // Sleek stylized band / hood accent matching skin
                fill.color = skin.scarfColor.toInt()
                rect.set(-18f, -92f, 18f, -84f)
                canvas.drawRoundRect(rect, 4f, 4f, fill)
                canvas.drawRoundRect(rect, 4f, 4f, outline)
                fill.color = skin.packGlowColor.toInt()
                canvas.drawCircle(4f, -88f, 3.6f, fill)
            }
        }
    }
}
