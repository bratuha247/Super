package com.example.rendering

import android.graphics.Canvas
import com.example.animation.ParticlePool
import com.example.data.HeroSkin
import com.example.data.WorldInfo
import com.example.entities.Boss
import com.example.entities.Enemy
import com.example.entities.Player
import com.example.gameplay.CameraManager
import com.example.gameplay.CollisionManager
import com.example.levels.LevelBlueprint

class GameRenderer(
    private val collisionManager: CollisionManager,
    private val particlePool: ParticlePool,
) {
    private val worldRenderer = WorldRenderer()
    private val entityRenderer = EntityRenderer()
    private val heroRenderer = HeroRenderer()

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        virtualWidth: Float,
        virtualHeight: Float,
        blueprint: LevelBlueprint,
        world: WorldInfo,
        player: Player,
        skin: HeroSkin,
        camera: CameraManager,
        enemies: List<Enemy>,
        boss: Boss?,
        collectedCoinIds: Set<Int>,
        openedChestIds: Set<Int>,
        checkpointActivated: Boolean,
        worldTime: Float,
    ) {
        val scale = minOf(width / virtualWidth, height / virtualHeight)
        val offsetX = (width - virtualWidth * scale) * 0.5f
        val offsetY = (height - virtualHeight * scale) * 0.5f

        canvas.save()
        // Parallax sky covers the full screen edge-to-edge even on ultrawide displays
        worldRenderer.drawParallaxBackground(canvas, width, height, camera.x, worldTime, world)

        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        canvas.translate(-camera.x + camera.shakeOffsetX, -camera.y + camera.shakeOffsetY)

        // Draw platforms & compute hero shadow surface
        var heroShadowY: Float? = null
        val viewLeft = camera.x - 180f
        val viewRight = camera.x + virtualWidth + 240f

        for (p in blueprint.platforms) {
            val px = collisionManager.platformCurrentX(p, worldTime)
            val py = collisionManager.platformCurrentY(p, worldTime)
            if (px + p.width < viewLeft || px > viewRight) continue
            worldRenderer.drawPlatform(canvas, p, px, py, world, worldTime)
            if (player.centerX in px..(px + p.width) && py >= player.bottom - 10f) {
                if (heroShadowY == null || py < heroShadowY) heroShadowY = py
            }
        }

        // Goal castle
        worldRenderer.drawGoalCastle(canvas, blueprint.goalX, blueprint.goalY, world, worldTime)

        // Checkpoint
        blueprint.checkpoint?.let { cp ->
            entityRenderer.drawCheckpoint(canvas, cp.x, cp.y, checkpointActivated, worldTime)
        }

        // Treasure chests
        for (chest in blueprint.chests) {
            if (chest.x < viewLeft || chest.x > viewRight) continue
            entityRenderer.drawChest(canvas, chest, openedChestIds.contains(chest.id), worldTime)
        }

        // Coins (Bronze / Silver / Gold)
        for (coin in blueprint.coins) {
            if (collectedCoinIds.contains(coin.id)) continue
            if (coin.x < viewLeft || coin.x > viewRight) continue
            entityRenderer.drawCoin(canvas, coin, worldTime)
        }

        // Hazards
        for (h in blueprint.hazards) {
            if (h.x + h.width < viewLeft || h.x > viewRight) continue
            entityRenderer.drawHazard(canvas, h, worldTime)
        }

        // Enemies
        for (enemy in enemies) {
            if (enemy.x + enemy.width < viewLeft || enemy.x > viewRight) continue
            if (!enemy.alive && enemy.defeatTimer > 1.2f) continue
            entityRenderer.drawEnemy(canvas, enemy)
        }

        // Boss
        if (boss != null) {
            entityRenderer.drawBoss(canvas, boss)
        }

        // Hero character
        heroRenderer.drawHero(canvas, player, skin, heroShadowY)

        // Pooled particles in world coordinates
        particlePool.draw(canvas)

        canvas.restore()

        // Screen-space weather overlay (pollen, snow, embers)
        worldRenderer.drawWeatherOverlay(canvas, width, height, world.id, worldTime)
    }
}
