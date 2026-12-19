package com.example.gameplay

import kotlin.math.sin

class CameraManager {
    var x: Float = 0f
    var y: Float = 0f
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f
    var shakeOffsetX: Float = 0f
    var shakeOffsetY: Float = 0f

    private var elapsed = 0f

    fun snap(targetX: Float, targetY: Float) {
        x = targetX
        y = targetY
        shakeTimer = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
    }

    fun addShake(intensity: Float, duration: Float) {
        shakeIntensity = maxOf(shakeIntensity, intensity)
        shakeTimer = maxOf(shakeTimer, duration)
    }

    fun update(
        dt: Float,
        heroX: Float,
        heroY: Float,
        virtualWidth: Float,
        virtualHeight: Float,
        levelLength: Float,
        bossLockX: Float?,
        facingDir: Float = 1f,
    ) {
        elapsed += dt
        val desiredX = if (bossLockX != null) {
            bossLockX
        } else {
            val anchorFraction = if (facingDir >= 0f) 0.34f else 0.62f
            val maxCamX = (levelLength - virtualWidth).coerceAtLeast(0f)
            (heroX - virtualWidth * anchorFraction).coerceIn(0f, maxCamX)
        }
        val desiredY = (heroY - virtualHeight * 0.62f).coerceIn(-160f, 95f)

        val lerpX = (dt * 6.5f).coerceIn(0f, 1f)
        val lerpY = (dt * 5.2f).coerceIn(0f, 1f)
        x += (desiredX - x) * lerpX
        y += (desiredY - y) * lerpY

        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
            val falloff = (shakeTimer / 0.25f).coerceIn(0f, 1f)
            shakeOffsetX = sin(elapsed * 65f) * shakeIntensity * falloff
            shakeOffsetY = sin(elapsed * 82f + 1.3f) * shakeIntensity * falloff
            if (shakeTimer <= 0f) shakeIntensity = 0f
        } else {
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }
    }
}
