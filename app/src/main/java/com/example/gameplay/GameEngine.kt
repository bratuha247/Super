package com.example.gameplay

import android.graphics.Canvas
import com.example.animation.AnimationManager
import com.example.animation.ParticlePool
import com.example.animation.ParticleShape
import com.example.audio.SfxType
import com.example.data.HeroSkin
import com.example.data.SkinCatalog
import com.example.data.WorldCatalog
import com.example.entities.Boss
import com.example.entities.BossState
import com.example.entities.Enemy
import com.example.entities.Player
import com.example.levels.CoinType
import com.example.levels.LevelBlueprint
import com.example.levels.LevelManager
import com.example.levels.PlatformType
import com.example.rendering.GameRenderer
import com.example.storage.RunCompletionInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class GamePhase {
    RUNNING,
    PAUSED,
    BOSS_INTRO,
    VICTORY,
    GAME_OVER,
}

data class HudSnapshot(
    val phase: GamePhase = GamePhase.RUNNING,
    val levelId: Int = 1,
    val worldId: Int = 1,
    val levelName: String = "Sunlit Meadow",
    val isBossLevel: Boolean = false,
    val hearts: Int = 3,
    val maxHearts: Int = 3,
    val score: Int = 0,
    val bronzeCoins: Int = 0,
    val silverCoins: Int = 0,
    val goldCoins: Int = 0,
    val chestBonusCoins: Int = 0,
    val totalRunCoins: Int = 0,
    val progressFraction: Float = 0f,
    val checkpointReached: Boolean = false,
    val reviveUsed: Boolean = false,
    val starsEarned: Int = 0,
    val secretChestFound: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val elapsedMs: Long = 0L,
    val jumps: Int = 0,
    val slides: Int = 0,
    val enemiesDefeated: Int = 0,
    val perfectLandings: Int = 0,
    val bossDefeated: Boolean = false,
    val statusBanner: String? = null,
)

interface GameCallbacks {
    fun onPlaySfx(sfx: SfxType)
    fun onHaptic(heavy: Boolean)
    fun onLevelVictory(input: RunCompletionInput, snapshot: HudSnapshot)
    fun onLevelGameOver(snapshot: HudSnapshot)
    fun onBossMusicStart()
}

class GameEngine(
    private val callbacks: GameCallbacks,
) {
    private val virtualWidth = 1280f
    private val virtualHeight = 720f

    private val collisionManager = CollisionManager()
    private val cameraManager = CameraManager()
    private val animationManager = AnimationManager()
    private val particlePool = ParticlePool(220)
    private val renderer = GameRenderer(collisionManager, particlePool)

    private val player = Player()
    private var blueprint: LevelBlueprint = LevelManager.getLevel(1)
    private var skin: HeroSkin = SkinCatalog.all.first()
    private var enemies: MutableList<Enemy> = mutableListOf()
    private var boss: Boss? = null

    private val collectedCoinIds = HashSet<Int>()
    private val openedChestIds = HashSet<Int>()
    private val crumbleTimers = HashMap<Int, Float>()

    @Volatile
    var phase: GamePhase = GamePhase.RUNNING
        private set

    private var worldTime = 0f
    private var runTimeSec = 0f
    private var checkpointReached = false
    private var reviveUsed = false
    private var score = 0
    private var bronzeCoins = 0
    private var silverCoins = 0
    private var goldCoins = 0
    private var chestBonusCoins = 0
    private var jumpsCount = 0
    private var slidesCount = 0
    private var enemiesDefeatedCount = 0
    private var perfectLandingsCount = 0
    private var bossDefeated = false
    private var secretChestFound = false
    private var fireworkCooldown = 0f
    private var trailCooldown = 0f
    private var bossMusicTriggered = false
    private var statusBanner: String? = null
    private var statusBannerTimer = 0f
    private var outcomeReported = false
    private var lastHudEmitTime = 0f

    @Volatile
    private var inputLeft = false
    @Volatile
    private var inputRight = false

    val heroX: Float get() = player.x
    val heroVx: Float get() = player.vx
    val heroFacingDir: Float get() = player.facingDir

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    @Synchronized
    fun startLevel(levelId: Int, skinId: String) {
        blueprint = LevelManager.getLevel(levelId)
        skin = SkinCatalog.byId(skinId)
        enemies = blueprint.enemies.map { Enemy.fromSpawn(it) }.toMutableList()
        boss = blueprint.bossConfig?.let { Boss(it) }
        collectedCoinIds.clear()
        openedChestIds.clear()
        crumbleTimers.clear()
        particlePool.clear()

        worldTime = 0f
        runTimeSec = 0f
        checkpointReached = false
        reviveUsed = false
        score = 0
        bronzeCoins = 0
        silverCoins = 0
        goldCoins = 0
        chestBonusCoins = 0
        jumpsCount = 0
        slidesCount = 0
        enemiesDefeatedCount = 0
        perfectLandingsCount = 0
        bossDefeated = false
        secretChestFound = false
        fireworkCooldown = 0f
        bossMusicTriggered = false
        statusBanner = null
        statusBannerTimer = 0f
        outcomeReported = false
        clearInputs()

        player.reset(150f, 540f, blueprint.baseSpeed)
        cameraManager.snap(0f, 0f)
        phase = if (blueprint.isBossLevel) GamePhase.BOSS_INTRO else GamePhase.RUNNING
        if (blueprint.isBossLevel) {
            showBanner(blueprint.bossConfig?.name ?: "BOSS BATTLE", 2.0f)
            callbacks.onPlaySfx(SfxType.BOSS_APPEAR)
        }
        emitHud(force = true)
    }

    @Synchronized
    fun clearInputs() {
        inputLeft = false
        inputRight = false
        player.isJumpHeld = false
    }

    @Synchronized
    fun setMoveLeft(pressed: Boolean) {
        inputLeft = pressed
    }

    @Synchronized
    fun setMoveRight(pressed: Boolean) {
        inputRight = pressed
    }

    @Synchronized
    fun pause() {
        if (phase == GamePhase.RUNNING || phase == GamePhase.BOSS_INTRO) {
            clearInputs()
            phase = GamePhase.PAUSED
            emitHud(force = true)
        }
    }

    @Synchronized
    fun resume() {
        if (phase == GamePhase.PAUSED) {
            clearInputs()
            phase = GamePhase.RUNNING
            emitHud(force = true)
        }
    }

    @Synchronized
    fun reviveFromCheckpoint() {
        if (reviveUsed) return
        reviveUsed = true
        outcomeReported = false
        clearInputs()
        val cpX = if (checkpointReached && blueprint.checkpoint != null) blueprint.checkpoint!!.x else 150f
        val cpY = if (checkpointReached && blueprint.checkpoint != null) blueprint.checkpoint!!.y else 540f
        player.restoreAtCheckpoint(cpX, cpY, blueprint.baseSpeed)
        particlePool.emitReviveRing(player.centerX, player.centerY)
        cameraManager.addShake(8f, 0.25f)
        showBanner("REVIVED!", 1.5f)
        callbacks.onPlaySfx(SfxType.REVIVE)
        callbacks.onHaptic(heavy = true)
        phase = GamePhase.RUNNING
        emitHud(force = true)
    }

    @Synchronized
    fun onJumpPressed() {
        if (phase != GamePhase.RUNNING && phase != GamePhase.BOSS_INTRO) return
        player.isJumpHeld = true
        player.jumpBufferTimer = 0.13f

        if (player.grounded || player.coyoteTimer > 0f) {
            performJump(doubleJump = false)
        } else if (!player.doubleJumpUsed) {
            performJump(doubleJump = true)
        }
    }

    @Synchronized
    fun onJumpReleased() {
        player.isJumpHeld = false
    }

    @Synchronized
    fun onSlideGesture() {
        if (phase != GamePhase.RUNNING) return
        if (!player.grounded) {
            // Fast-drop air roll
            player.vy = maxOf(player.vy, 640f)
            player.isRolling = true
            player.slideTimer = 0.45f
        } else {
            player.isSliding = true
            player.isRolling = false
            player.slideTimer = 0.56f
            val trailX = if (player.facingDir >= 0f) player.centerX - 18f else player.centerX + 18f
            particlePool.emitDustBurst(trailX, player.bottom, 5)
        }
        slidesCount++
        callbacks.onPlaySfx(SfxType.SLIDE)
        callbacks.onHaptic(heavy = false)
    }

    private fun performJump(doubleJump: Boolean) {
        player.jumpBufferTimer = 0f
        player.grounded = false
        player.coyoteTimer = 0f
        player.isSliding = false
        player.isRolling = false
        player.jumpHoldTimer = 0.19f
        jumpsCount++

        if (doubleJump) {
            player.doubleJumpUsed = true
            player.vy = -590f
            player.airSpinTimer = 0.42f
            particlePool.emitCoinSparkle(player.centerX, player.bottom, skin.packGlowColor.toInt())
            callbacks.onPlaySfx(SfxType.DOUBLE_JUMP)
        } else {
            player.jumpPrepTimer = 0.05f
            player.vy = -640f
            particlePool.emitDustBurst(player.centerX, player.bottom, 6)
            callbacks.onPlaySfx(SfxType.JUMP)
        }
        callbacks.onHaptic(heavy = false)
    }

    @Synchronized
    fun update(dt: Float) {
        if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) {
            particlePool.update(dt)
            return
        }

        worldTime += dt
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) statusBanner = null
        }

        if (phase == GamePhase.VICTORY) {
            player.victoryTimer += dt
            fireworkCooldown -= dt
            if (fireworkCooldown <= 0f) {
                fireworkCooldown = 0.45f
                val fx = cameraManager.x + virtualWidth * (0.25f + (worldTime * 0.7f % 0.55f))
                val fy = 150f + ((worldTime * 90f) % 180f)
                val colors = intArrayOf(0xFFFFC62B.toInt(), 0xFF42E8FF.toInt(), 0xFFFF6FA5.toInt(), 0xFF52FF94.toInt())
                particlePool.emitFirework(fx, fy, colors[(worldTime * 3f).toInt() % colors.size])
            }
            animationManager.updateHeroAnimation(player, dt, isVictory = true, isDead = false)
            particlePool.update(dt)
            emitHud(force = false)
            return
        }

        runTimeSec += dt

        if (phase == GamePhase.BOSS_INTRO) {
            boss?.update(dt, player.centerX)
            if (!bossMusicTriggered) {
                bossMusicTriggered = true
                callbacks.onBossMusicStart()
            }
            if (boss == null || boss?.state != BossState.INTRO) {
                phase = GamePhase.RUNNING
            }
        }

        // Update timers
        if (player.invincibilityTimer > 0f) player.invincibilityTimer = (player.invincibilityTimer - dt).coerceAtLeast(0f)
        if (player.damageTimer > 0f) player.damageTimer = (player.damageTimer - dt).coerceAtLeast(0f)
        if (player.respawnTimer > 0f) player.respawnTimer = (player.respawnTimer - dt).coerceAtLeast(0f)
        if (player.airSpinTimer > 0f) player.airSpinTimer = (player.airSpinTimer - dt).coerceAtLeast(0f)
        if (player.jumpPrepTimer > 0f) player.jumpPrepTimer = (player.jumpPrepTimer - dt).coerceAtLeast(0f)
        if (player.landTimer > 0f) player.landTimer = (player.landTimer - dt).coerceAtLeast(0f)
        if (player.coyoteTimer > 0f) player.coyoteTimer = (player.coyoteTimer - dt).coerceAtLeast(0f)
        if (player.jumpBufferTimer > 0f) player.jumpBufferTimer = (player.jumpBufferTimer - dt).coerceAtLeast(0f)

        if (player.slideTimer > 0f) {
            player.slideTimer -= dt
            if (player.slideTimer <= 0f) {
                player.isSliding = false
                player.isRolling = false
            }
        }

        // Manual horizontal movement controlled by Left/Right buttons
        val moveDir = (if (inputRight) 1f else 0f) - (if (inputLeft) 1f else 0f)
        if (moveDir != 0f) {
            player.facingDir = moveDir
        }
        val moveSpeed = if (player.onSlippery) blueprint.baseSpeed * 1.12f else blueprint.baseSpeed
        val targetVx = moveDir * moveSpeed
        val accelRate = when {
            player.onSlippery && moveDir == 0f -> 3.0f
            player.onSlippery -> 6.0f
            moveDir == 0f -> 18.0f
            else -> 14.0f
        }
        player.vx += (targetVx - player.vx) * (dt * accelRate).coerceIn(0f, 1f)
        if (moveDir == 0f && kotlin.math.abs(player.vx) < 8f) {
            player.vx = 0f
        }

        val prevBottom = player.bottom
        player.x += player.vx * dt

        // Keep player within level start or boss arena bounds (free movement left & right)
        val activeBoss = boss
        if (activeBoss != null && activeBoss.isAlive && player.x >= activeBoss.config.arenaStartX - 20f) {
            val minX = activeBoss.config.arenaStartX - 20f
            val maxX = activeBoss.config.arenaEndX - player.width + 20f
            player.x = player.x.coerceIn(minX, maxX)
        } else {
            if (player.x < 24f) {
                player.x = 24f
                if (player.vx < 0f) player.vx = 0f
            }
            val levelMaxX = (blueprint.lengthX - player.width).coerceAtLeast(24f)
            if (player.x > levelMaxX) {
                player.x = levelMaxX
                if (player.vx > 0f) player.vx = 0f
            }
        }

        // Variable jump hold impulse
        if (player.isJumpHeld && player.jumpHoldTimer > 0f && player.vy < 0f) {
            player.vy -= 920f * dt
            player.jumpHoldTimer -= dt
        }

        // Gravity
        val gravity = 1780f
        player.vy += gravity * dt
        player.y += player.vy * dt

        // Platform collisions
        val wasGrounded = player.grounded
        player.grounded = false
        player.onSlippery = false

        for (p in blueprint.platforms) {
            val px = collisionManager.platformCurrentX(p, worldTime)
            val py = collisionManager.platformCurrentY(p, worldTime)
            if (p.type == PlatformType.CRUMBLE) {
                val crumbled = (crumbleTimers[p.id] ?: 0f) > 0.65f
                if (crumbled) continue
            }

            if (collisionManager.resolvesLanding(player, prevBottom, px, py, p.width, p.height)) {
                if (p.type == PlatformType.SPRING_PAD) {
                    player.y = py - player.height
                    player.vy = -880f
                    player.grounded = false
                    player.doubleJumpUsed = false
                    player.airSpinTimer = 0.45f
                    score += 40
                    particlePool.emitCoinSparkle(player.centerX, py, 0xFFFF5252.toInt())
                    callbacks.onPlaySfx(SfxType.DOUBLE_JUMP)
                    callbacks.onHaptic(heavy = true)
                    continue
                }
                player.y = py - player.height
                player.vy = 0f
                player.grounded = true
                player.doubleJumpUsed = false
                player.onSlippery = (p.type == PlatformType.SLIPPERY)
                if (p.type == PlatformType.CRUMBLE) {
                    crumbleTimers[p.id] = (crumbleTimers[p.id] ?: 0f) + dt
                }
                if (!wasGrounded) {
                    player.landTimer = 0.11f
                    particlePool.emitDustBurst(player.centerX, py, 6)
                    callbacks.onPlaySfx(SfxType.LAND)
                    if (player.jumpBufferTimer > 0f) {
                        performJump(doubleJump = false)
                    }
                }
            }
        }

        if (wasGrounded && !player.grounded && player.vy >= 0f) {
            player.coyoteTimer = 0.11f
        }

        // Skin particle trail (only while moving, emitted behind facing direction)
        if (kotlin.math.abs(player.vx) > 35f) {
            trailCooldown -= dt
            if (trailCooldown <= 0f) {
                trailCooldown = 0.08f
                val spawnX = if (player.facingDir >= 0f) player.left - 4f else player.right + 4f
                val trailVx = -player.facingDir * 40f
                particlePool.spawn(
                    x = spawnX,
                    y = player.centerY + 14f,
                    vx = trailVx,
                    vy = -10f,
                    size = 5f,
                    color = skin.packGlowColor.toInt(),
                    maxLife = 0.3f,
                    gravity = 20f,
                    shape = ParticleShape.SPARK,
                )
            }
        }

        // Pitfall death check
        if (player.top > 790f) {
            triggerGameOver()
            return
        }

        // Checkpoint check
        blueprint.checkpoint?.let { cp ->
            if (!checkpointReached && player.centerX >= cp.x) {
                checkpointReached = true
                score += 120
                showBanner("CHECKPOINT!", 1.4f)
                particlePool.emitCoinSparkle(cp.x, cp.y - 60f, 0xFF25D366.toInt())
                callbacks.onPlaySfx(SfxType.ACHIEVEMENT)
            }
        }

        // Coin collection (deduplicated strictly by unique coin ID per run)
        for (coin in blueprint.coins) {
            if (collectedCoinIds.contains(coin.id)) continue
            val r = coin.type.radius + 14f
            if (collisionManager.overlaps(
                    player.left, player.top, player.width, player.height,
                    coin.x - r, coin.y - r, r * 2f, r * 2f,
                )
            ) {
                collectedCoinIds.add(coin.id)
                when (coin.type) {
                    CoinType.BRONZE -> {
                        bronzeCoins++; score += 25
                    }
                    CoinType.SILVER -> {
                        silverCoins++; score += 60
                    }
                    CoinType.GOLD -> {
                        goldCoins++; score += 120
                    }
                }
                val col = when (coin.type) {
                    CoinType.BRONZE -> 0xFFD8844A.toInt()
                    CoinType.SILVER -> 0xFFEAF4FF.toInt()
                    CoinType.GOLD -> 0xFFFFD84D.toInt()
                }
                particlePool.emitCoinSparkle(coin.x, coin.y, col)
                callbacks.onPlaySfx(SfxType.COIN)
            }
        }

        // Secret Treasure Chests
        for (chest in blueprint.chests) {
            if (openedChestIds.contains(chest.id)) continue
            if (collisionManager.overlaps(
                    player.left, player.top, player.width, player.height,
                    chest.x, chest.y, 56f, 46f,
                )
            ) {
                openedChestIds.add(chest.id)
                chestBonusCoins += chest.rewardValue
                score += 300
                secretChestFound = true
                showBanner("SECRET TREASURE +${chest.rewardValue}!", 1.8f)
                particlePool.emitFirework(chest.x + 28f, chest.y, 0xFFFFD84D.toInt())
                callbacks.onPlaySfx(SfxType.CHEST)
                callbacks.onHaptic(heavy = true)
            }
        }

        // Hazard collisions
        if (player.invincibilityTimer <= 0f) {
            for (h in blueprint.hazards) {
                if (collisionManager.hitsHazard(player, h, worldTime)) {
                    damageHero()
                    break
                }
            }
        }

        // Enemies update & collision
        for (enemy in enemies) {
            enemy.update(dt, player.centerX)
            if (!enemy.alive) continue
            if (collisionManager.overlaps(
                    player.left + 6f, player.top + 4f, player.width - 12f, player.height - 6f,
                    enemy.left + 4f, enemy.top + 4f, enemy.width - 8f, enemy.height - 8f,
                )
            ) {
                if (collisionManager.isPlayerStompingEnemy(player, enemy)) {
                    enemy.defeat()
                    player.vy = -520f
                    player.doubleJumpUsed = false
                    enemiesDefeatedCount++
                    perfectLandingsCount++
                    score += enemy.type.scoreValue
                    particlePool.emitCoinSparkle(enemy.centerX, enemy.centerY, 0xFFFFFFFF.toInt())
                    cameraManager.addShake(5f, 0.14f)
                    callbacks.onPlaySfx(SfxType.ENEMY_HIT)
                    callbacks.onHaptic(heavy = false)
                } else if (player.invincibilityTimer <= 0f) {
                    damageHero()
                }
            }
        }

        // Boss fight logic
        if (activeBoss != null) {
            activeBoss.update(dt, player.centerX)
            if (activeBoss.shockwaveActive) {
                cameraManager.addShake(11f, 0.30f)
            }
            if (activeBoss.isAlive) {
                // Projectile collisions
                if (player.invincibilityTimer <= 0f) {
                    for (proj in activeBoss.projectiles) {
                        if (!proj.active) continue
                        if (collisionManager.overlaps(
                                player.left + 8f, player.top + 8f, player.width - 16f, player.height - 12f,
                                proj.x - proj.radius, proj.y - proj.radius, proj.radius * 2f, proj.radius * 2f,
                            )
                        ) {
                            proj.active = false
                            damageHero()
                            break
                        }
                    }
                }
                // Stomp boss or get hit
                if (collisionManager.overlaps(
                        player.left + 6f, player.top + 4f, player.width - 12f, player.height - 6f,
                        activeBoss.left + 10f, activeBoss.top + 10f, activeBoss.width - 20f, activeBoss.height - 16f,
                    )
                ) {
                    if (collisionManager.isPlayerStompingBoss(player, activeBoss)) {
                        val defeatedNow = activeBoss.takeHit()
                        player.vy = -660f
                        player.doubleJumpUsed = false
                        score += 350
                        perfectLandingsCount++
                        cameraManager.addShake(9f, 0.22f)
                        particlePool.emitFirework(activeBoss.centerX, activeBoss.top, 0xFFFFD84D.toInt())
                        callbacks.onPlaySfx(SfxType.ENEMY_HIT)
                        callbacks.onHaptic(heavy = true)
                        if (defeatedNow) {
                            bossDefeated = true
                            score += 1000
                            showBanner("BOSS DEFEATED!", 2.2f)
                            triggerVictory()
                            return
                        }
                    } else if (player.invincibilityTimer <= 0f) {
                        damageHero()
                    }
                }
            }
        }

        // Standard level goal castle victory
        if (!blueprint.isBossLevel && player.right >= blueprint.goalX - 18f) {
            triggerVictory()
            return
        }

        // Smooth bidirectional camera tracking
        val bossLock = if (activeBoss != null && activeBoss.isAlive) activeBoss.config.arenaStartX - 60f else null
        cameraManager.update(
            dt = dt,
            heroX = player.centerX,
            heroY = player.centerY,
            virtualWidth = virtualWidth,
            virtualHeight = virtualHeight,
            levelLength = blueprint.lengthX,
            bossLockX = bossLock,
            facingDir = player.facingDir,
        )

        animationManager.updateHeroAnimation(player, dt, isVictory = false, isDead = false)
        particlePool.update(dt)
        emitHud(force = false)
    }

    private fun damageHero() {
        player.hearts = (player.hearts - 1).coerceAtLeast(0)
        player.damageTimer = 0.35f
        player.invincibilityTimer = 2.1f
        player.vy = -340f
        cameraManager.addShake(10f, 0.28f)
        particlePool.emitCoinSparkle(player.centerX, player.centerY, 0xFFFF5252.toInt())
        callbacks.onHaptic(heavy = true)
        if (player.hearts <= 0) {
            triggerGameOver()
        } else {
            callbacks.onPlaySfx(SfxType.ENEMY_HIT)
        }
    }

    private fun triggerVictory() {
        clearInputs()
        phase = GamePhase.VICTORY
        player.victoryTimer = 0f
        val snap = buildSnapshot(forceStars = true)
        if (!outcomeReported) {
            outcomeReported = true
            callbacks.onPlaySfx(SfxType.LEVEL_COMPLETE)
            callbacks.onLevelVictory(
                RunCompletionInput(
                    levelId = blueprint.levelId,
                    score = snap.score,
                    coinsEarned = snap.totalRunCoins,
                    stars = snap.starsEarned,
                    durationMs = snap.elapsedMs,
                    jumps = jumpsCount,
                    slides = slidesCount,
                    enemiesDefeated = enemiesDefeatedCount,
                    perfectLandings = perfectLandingsCount,
                    bossDefeated = bossDefeated,
                    secretChestFound = secretChestFound,
                ),
                snap,
            )
        }
        emitHud(force = true)
    }

    private fun triggerGameOver() {
        clearInputs()
        phase = GamePhase.GAME_OVER
        val snap = buildSnapshot(forceStars = false)
        animationManager.updateHeroAnimation(player, 0.016f, isVictory = false, isDead = true)
        callbacks.onPlaySfx(SfxType.GAME_OVER)
        if (!outcomeReported) {
            outcomeReported = true
            callbacks.onLevelGameOver(snap)
        }
        emitHud(force = true)
    }

    private fun showBanner(text: String, duration: Float) {
        statusBanner = text
        statusBannerTimer = duration
    }

    private fun buildSnapshot(forceStars: Boolean): HudSnapshot {
        val totalCoins = bronzeCoins * 1 + silverCoins * 5 + goldCoins * 10 + chestBonusCoins
        val stars = if (forceStars || phase == GamePhase.VICTORY) {
            when {
                score >= blueprint.threeStarScore || (player.hearts == player.maxHearts && secretChestFound) -> 3
                score >= blueprint.twoStarScore || player.hearts >= 2 -> 2
                else -> 1
            }
        } else 0
        val progress = if (blueprint.isBossLevel) {
            val b = boss
            if (b != null && b.maxHp > 0) (1f - b.hp.toFloat() / b.maxHp.toFloat()).coerceIn(0f, 1f) else 0f
        } else {
            ((player.x - 150f) / (blueprint.goalX - 150f).coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
        return HudSnapshot(
            phase = phase,
            levelId = blueprint.levelId,
            worldId = blueprint.worldId,
            levelName = blueprint.name,
            isBossLevel = blueprint.isBossLevel,
            hearts = player.hearts,
            maxHearts = player.maxHearts,
            score = score,
            bronzeCoins = bronzeCoins,
            silverCoins = silverCoins,
            goldCoins = goldCoins,
            chestBonusCoins = chestBonusCoins,
            totalRunCoins = totalCoins,
            progressFraction = progress,
            checkpointReached = checkpointReached,
            reviveUsed = reviveUsed,
            starsEarned = stars,
            secretChestFound = secretChestFound,
            bossName = boss?.config?.name.orEmpty(),
            bossHp = boss?.hp ?: 0,
            bossMaxHp = boss?.maxHp ?: 0,
            elapsedMs = (runTimeSec * 1000L).toLong(),
            jumps = jumpsCount,
            slides = slidesCount,
            enemiesDefeated = enemiesDefeatedCount,
            perfectLandings = perfectLandingsCount,
            bossDefeated = bossDefeated,
            statusBanner = statusBanner,
        )
    }

    private fun emitHud(force: Boolean) {
        if (!force && (worldTime - lastHudEmitTime) < 0.08f) return
        lastHudEmitTime = worldTime
        _hudState.value = buildSnapshot(forceStars = phase == GamePhase.VICTORY)
    }

    @Synchronized
    fun draw(canvas: Canvas, width: Int, height: Int) {
        val world = WorldCatalog.byId(blueprint.worldId)
        renderer.render(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            virtualWidth = virtualWidth,
            virtualHeight = virtualHeight,
            blueprint = blueprint,
            world = world,
            player = player,
            skin = skin,
            camera = cameraManager,
            enemies = enemies,
            boss = boss,
            collectedCoinIds = collectedCoinIds,
            openedChestIds = openedChestIds,
            checkpointActivated = checkpointReached,
            worldTime = worldTime,
        )
    }
}
