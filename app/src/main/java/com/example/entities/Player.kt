package com.example.entities

import com.example.animation.HeroAnimState

class Player {
    var x: Float = 140f
    var y: Float = 420f
    var vx: Float = 0f
    var vy: Float = 0f
    var facingDir: Float = 1f // +1f = right, -1f = left

    val width: Float = 52f
    val standingHeight: Float = 82f
    val slidingHeight: Float = 44f
    val height: Float
        get() = if (isSliding || isRolling) slidingHeight else standingHeight

    var grounded: Boolean = false
    var onSlippery: Boolean = false
    var isSliding: Boolean = false
    var isRolling: Boolean = false
    var doubleJumpUsed: Boolean = false
    var airSpinTimer: Float = 0f
    var slideTimer: Float = 0f
    var jumpPrepTimer: Float = 0f
    var landTimer: Float = 0f
    var wallSlideTimer: Float = 0f

    var coyoteTimer: Float = 0f
    var jumpBufferTimer: Float = 0f
    var isJumpHeld: Boolean = false
    var jumpHoldTimer: Float = 0f

    var hearts: Int = 3
    var maxHearts: Int = 3
    var invincibilityTimer: Float = 0f
    var damageTimer: Float = 0f
    var respawnTimer: Float = 0f
    var deathTimer: Float = 0f
    var victoryTimer: Float = 0f

    var animState: HeroAnimState = HeroAnimState.IDLE
    var animTime: Float = 0f
    var scarfWave: Float = 0f
    var scaleX: Float = 1f
    var scaleY: Float = 1f

    val left: Float get() = x
    val right: Float get() = x + width
    val top: Float get() = y
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width * 0.5f
    val centerY: Float get() = y + height * 0.5f

    fun reset(spawnX: Float, spawnY: Float, baseSpeed: Float) {
        x = spawnX
        y = spawnY - standingHeight
        vx = 0f
        vy = 0f
        facingDir = 1f
        grounded = true
        onSlippery = false
        isSliding = false
        isRolling = false
        doubleJumpUsed = false
        airSpinTimer = 0f
        slideTimer = 0f
        jumpPrepTimer = 0f
        landTimer = 0f
        wallSlideTimer = 0f
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        isJumpHeld = false
        jumpHoldTimer = 0f
        hearts = maxHearts
        invincibilityTimer = 0f
        damageTimer = 0f
        respawnTimer = 0f
        deathTimer = 0f
        victoryTimer = 0f
        animState = HeroAnimState.IDLE
        animTime = 0f
        scaleX = 1f
        scaleY = 1f
    }

    fun restoreAtCheckpoint(checkpointX: Float, checkpointY: Float, baseSpeed: Float) {
        x = checkpointX
        y = checkpointY - standingHeight - 10f
        vx = 0f
        vy = -120f
        facingDir = 1f
        grounded = false
        isSliding = false
        isRolling = false
        doubleJumpUsed = false
        hearts = maxHearts
        invincibilityTimer = 2.6f
        damageTimer = 0f
        deathTimer = 0f
        respawnTimer = 0.7f
        animState = HeroAnimState.RESPAWN
        scaleX = 1f
        scaleY = 1f
    }
}
