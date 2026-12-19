package com.example.levels

import com.example.data.WorldCatalog
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Deterministic generator providing exactly 100 uniquely named, playable,
 * progressive levels spanning 5 distinct worlds (20 levels each, bosses at 20, 40, 60, 80, 100).
 * Every gap and ledge height is clamped to guaranteed hero jump reach.
 */
object LevelManager {
    private const val GROUND_Y = 540f
    private const val FLOOR_HEIGHT = 280f

    private val levelNamesByWorld: Map<Int, List<String>> = mapOf(
        1 to listOf(
            "Sunlit Meadow", "Whispering Path", "Berry Hollow", "Mushroom Bounce", "Clover Bridge",
            "Fern Crossing", "Waterfall Mist", "Amber Canopy", "Firefly Trail", "Mossy Rapids",
            "Timber Heights", "Buttercup Ridge", "Pinecone Drop", "Emerald Leap", "Dewdrop Cave",
            "Bramble Rush", "Squirrel Vault", "Hidden Grove", "Ancient Oak", "Elder Bramble King",
        ),
        2 to listOf(
            "First Dunes", "Oasis Steps", "Sunbeam Gate", "Sandstone Arch", "Palm Breeze",
            "Scarab Run", "Sinking Valley", "Mirage Ledges", "Pyramid Climb", "Golden Trench",
            "Canyon Echo", "Sphinx Terrace", "Windy Obelisk", "Ember Sands", "Secret Tomb",
            "Jackal Pass", "Sunfire Tunnel", "Relic Vault", "Royal Courtyard", "Pharaoh Scarab",
        ),
        3 to listOf(
            "Snowy Trail", "Icicle Ridge", "Frosty Brook", "Pine Avalanche", "Glacier Slide",
            "Crystal Pond", "Chilly Cavern", "Penguin Drift", "Blizzard Gap", "Shattered Ice",
            "Frozen Falls", "Aurora Steps", "Snowball Peak", "Polar Bridge", "Shivering Arch",
            "Iceberg Sprint", "Tundra Vault", "Diamond Frost", "Summit Gate", "Glacier Horn Yeti",
        ),
        4 to listOf(
            "Cloud Nine", "Breezy Isle", "Rainbow Arch", "Airship Deck", "Sunset Glide",
            "Feather Ledge", "Windmill Sky", "Floating Garden", "Starlight Bridge", "Gale Tunnel",
            "Cumulus Leap", "Amber Horizon", "Balloon Drift", "Nimbus Spire", "Skyline Ruins",
            "Thunder Crossing", "Soaring Citadel", "Twilight Vault", "Cloudburst Run", "Tempest Sky Baron",
        ),
        5 to listOf(
            "Basalt Entry", "Amethyst Glow", "Magma River", "Cinder Steps", "Quartz Cavern",
            "Obsidian Bridge", "Lava Geyser", "Prism Leap", "Ashfall Run", "Ruby Ridge",
            "Volcanic Forge", "Gemstone Shaft", "Molten Arch", "Emerald Flame", "Sapphire Gate",
            "Inferno Sprint", "Crystal Spire", "Royal Ramparts", "Throne Approach", "Crystal Sovereign",
        ),
    )

    private val levelCache = HashMap<Int, LevelBlueprint>()

    fun getLevelName(levelId: Int): String {
        val world = WorldCatalog.worldForLevel(levelId)
        val index = (levelId - world.startLevel).coerceIn(0, 19)
        return levelNamesByWorld[world.id]?.getOrNull(index) ?: "Stage $levelId"
    }

    fun getDifficulty(levelId: Int): Int {
        val local = ((levelId - 1) % 20) + 1
        return when {
            local == 20 -> 5
            local >= 16 -> 4
            local >= 11 -> 3
            local >= 6 -> 2
            else -> 1
        }
    }

    fun getLevel(levelId: Int): LevelBlueprint {
        val clamped = levelId.coerceIn(1, 100)
        return levelCache.getOrPut(clamped) { buildLevel(clamped) }
    }

    fun levelsForWorld(worldId: Int): List<Int> {
        val world = WorldCatalog.byId(worldId)
        return (world.startLevel..world.endLevel).toList()
    }

    private fun buildLevel(levelId: Int): LevelBlueprint {
        val world = WorldCatalog.worldForLevel(levelId)
        val localIndex = ((levelId - 1) % 20) + 1
        val isBoss = localIndex == 20
        val difficulty = getDifficulty(levelId)
        val rng = Random(levelId * 7919 + world.id * 101)

        val platforms = mutableListOf<PlatformDef>()
        val coins = mutableListOf<CoinDef>()
        val hazards = mutableListOf<HazardDef>()
        val enemies = mutableListOf<EnemySpawnDef>()
        val chests = mutableListOf<ChestDef>()

        var nextPlatId = 1
        var nextCoinId = 1
        var nextHazardId = 1
        var nextEnemyId = 1

        val baseSpeed = (340f + (world.id - 1) * 28f + localIndex * 4.5f).coerceAtMost(510f)

        // Starting runway (safe intro so player never takes instant damage)
        platforms += PlatformDef(
            id = nextPlatId++,
            x = -200f,
            y = GROUND_Y,
            width = 1050f,
            height = FLOOR_HEIGHT,
            type = if (world.id == 3) PlatformType.SLIPPERY else PlatformType.SOLID,
        )

        // Welcoming coin arc on the runway
        for (i in 0 until 5) {
            coins += CoinDef(
                id = nextCoinId++,
                x = 340f + i * 54f,
                y = GROUND_Y - 78f - sin(i / 4f * PI).toFloat() * 68f,
                type = if (i == 2) CoinType.GOLD else CoinType.BRONZE,
                phase = i * 0.45f,
            )
        }

        if (isBoss) {
            val arenaStart = 820f
            val arenaEnd = 2280f
            platforms += PlatformDef(
                id = nextPlatId++,
                x = arenaStart,
                y = GROUND_Y,
                width = arenaEnd - arenaStart + 400f,
                height = FLOOR_HEIGHT,
                type = PlatformType.BOSS_FLOOR,
            )
            // Elevated tactical dodge ledges inside boss arena
            platforms += PlatformDef(
                id = nextPlatId++,
                x = arenaStart + 220f,
                y = GROUND_Y - 145f,
                width = 230f,
                height = 30f,
                type = PlatformType.BRIDGE,
            )
            platforms += PlatformDef(
                id = nextPlatId++,
                x = arenaStart + 720f,
                y = GROUND_Y - 155f,
                width = 240f,
                height = 30f,
                type = PlatformType.MOVING_V,
                moveRange = 55f,
                moveSpeed = 1.6f,
            )
            platforms += PlatformDef(
                id = nextPlatId++,
                x = arenaStart + 1140f,
                y = GROUND_Y - 140f,
                width = 210f,
                height = 30f,
                type = PlatformType.BRIDGE,
            )
            // Spring pad to dodge & jump over boss
            platforms += PlatformDef(
                id = nextPlatId++,
                x = arenaStart + 480f,
                y = GROUND_Y - 18f,
                width = 86f,
                height = 24f,
                type = PlatformType.SPRING_PAD,
            )
            // Coins across boss arena
            for (i in 0 until 8) {
                coins += CoinDef(
                    id = nextCoinId++,
                    x = arenaStart + 240f + i * 135f,
                    y = GROUND_Y - 210f - (i % 2) * 35f,
                    type = if (i % 3 == 0) CoinType.GOLD else CoinType.SILVER,
                    phase = i * 0.4f,
                )
            }
            // Secret bonus chest on far upper ledge
            chests += ChestDef(
                id = 1,
                x = arenaStart + 1220f,
                y = GROUND_Y - 182f,
                rewardValue = 80 + world.id * 25,
                isSecret = true,
            )

            return LevelBlueprint(
                levelId = levelId,
                worldId = world.id,
                name = getLevelName(levelId),
                difficulty = 5,
                lengthX = arenaEnd + 220f,
                baseSpeed = baseSpeed * 0.92f,
                twoStarScore = 1500 + world.id * 400,
                threeStarScore = 2400 + world.id * 500,
                isBossLevel = true,
                platforms = platforms,
                coins = coins,
                hazards = hazards,
                enemies = enemies,
                chests = chests,
                checkpoint = CheckpointDef(arenaStart - 80f, GROUND_Y),
                bossConfig = BossConfig(
                    worldId = world.id,
                    name = world.bossName,
                    maxHp = 4 + world.id,
                    arenaStartX = arenaStart + 140f,
                    arenaEndX = arenaEnd - 120f,
                    groundY = GROUND_Y,
                ),
                goalX = arenaEnd + 120f,
                goalY = GROUND_Y,
            )
        }

        // Standard progressive platforming level (unique layout per levelId)
        val segmentCount = 7 + localIndex / 2 + (world.id - 1)
        var cursorX = 850f
        var currentY = GROUND_Y
        var checkpoint: CheckpointDef? = null
        val midpoint = segmentCount / 2
        var secretChestPlaced = false

        val enemyPool = enemyPoolForWorld(world.id)

        for (seg in 0 until segmentCount) {
            // Varied gap clamped safely below max jump distance
            val maxGap = (120f + difficulty * 18f).coerceAtMost(205f)
            val hasGap = seg > 0 && rng.nextFloat() < (0.48f + difficulty * 0.08f)
            val gap = if (hasGap) rng.nextFloat() * (maxGap - 78f) + 78f else 0f
            cursorX += gap

            // Modest reachable elevation shifts
            val deltaY = when (rng.nextInt(5)) {
                0 -> -58f
                1 -> 44f
                2 -> -28f
                else -> 0f
            }
            currentY = (currentY + deltaY).coerceIn(390f, 575f)

            val segWidth = when {
                localIndex <= 4 -> rng.nextFloat() * 240f + 420f
                else -> rng.nextFloat() * 250f + 330f
            }

            val platType = when {
                seg == midpoint -> if (world.id == 3) PlatformType.SLIPPERY else PlatformType.SOLID
                world.id == 3 && rng.nextFloat() < 0.55f -> PlatformType.SLIPPERY
                world.id == 4 && rng.nextFloat() < 0.45f -> if (rng.nextBoolean()) PlatformType.MOVING_H else PlatformType.BRIDGE
                localIndex >= 6 && rng.nextFloat() < 0.22f -> PlatformType.MOVING_V
                localIndex >= 8 && rng.nextFloat() < 0.18f -> PlatformType.CRUMBLE
                rng.nextFloat() < 0.25f -> PlatformType.BRIDGE
                else -> PlatformType.SOLID
            }

            val moveRange = when (platType) {
                PlatformType.MOVING_H -> 62f + rng.nextFloat() * 28f
                PlatformType.MOVING_V -> 36f + rng.nextFloat() * 26f
                else -> 0f
            }

            platforms += PlatformDef(
                id = nextPlatId++,
                x = cursorX,
                y = currentY,
                width = segWidth,
                height = if (platType == PlatformType.BRIDGE || platType == PlatformType.MOVING_H || platType == PlatformType.MOVING_V) 34f else FLOOR_HEIGHT,
                type = platType,
                moveRange = moveRange,
                moveSpeed = 1.3f + rng.nextFloat() * 0.9f,
                phase = rng.nextFloat() * 6.28f,
            )

            // Checkpoint at midpoint
            if (seg == midpoint) {
                checkpoint = CheckpointDef(cursorX + segWidth * 0.42f, currentY)
            }

            // Spring pads + bonus elevated coin routes
            if (seg >= 1 && rng.nextFloat() < 0.34f && segWidth > 360f) {
                platforms += PlatformDef(
                    id = nextPlatId++,
                    x = cursorX + 52f,
                    y = currentY - 18f,
                    width = 82f,
                    height = 24f,
                    type = PlatformType.SPRING_PAD,
                )
                val highY = (currentY - 175f).coerceAtLeast(190f)
                platforms += PlatformDef(
                    id = nextPlatId++,
                    x = cursorX + 185f,
                    y = highY,
                    width = 250f,
                    height = 28f,
                    type = PlatformType.SECRET_LEDGE,
                )
                // Rare silver/gold bonus coins on upper secret route
                for (c in 0 until 5) {
                    coins += CoinDef(
                        id = nextCoinId++,
                        x = cursorX + 215f + c * 46f,
                        y = highY - 46f,
                        type = if (c == 2 || c == 4) CoinType.GOLD else CoinType.SILVER,
                        phase = c * 0.35f,
                    )
                }
                if (!secretChestPlaced) {
                    chests += ChestDef(
                        id = 1,
                        x = cursorX + 370f,
                        y = highY - 42f,
                        rewardValue = 45 + world.id * 15,
                        isSecret = true,
                    )
                    secretChestPlaced = true
                }
            }

            // Coin arc over gaps
            if (hasGap) {
                for (c in 0 until 4) {
                    val t = c / 3f
                    coins += CoinDef(
                        id = nextCoinId++,
                        x = cursorX - gap + 12f + t * (gap - 24f),
                        y = currentY - 115f - sin(t * PI).toFloat() * 75f,
                        type = if (c == 1 || c == 2) CoinType.SILVER else CoinType.BRONZE,
                        phase = c * 0.4f,
                    )
                }
            }

            // Ground coins
            val coinRow = 3 + rng.nextInt(3)
            for (c in 0 until coinRow) {
                coins += CoinDef(
                    id = nextCoinId++,
                    x = cursorX + 110f + c * 52f,
                    y = currentY - 44f - (if (c % 2 == 1) 18f else 0f),
                    type = when {
                        rng.nextFloat() < 0.16f -> CoinType.GOLD
                        rng.nextFloat() < 0.38f -> CoinType.SILVER
                        else -> CoinType.BRONZE
                    },
                    phase = c * 0.5f,
                )
            }

            // Hazards introduced cleanly after Level 2
            if (seg != midpoint && segWidth > 360f && localIndex >= 2) {
                val hazardRoll = rng.nextFloat()
                when {
                    hazardRoll < 0.28f -> {
                        // Slide tunnel / low gate encouraging swipe-down slide!
                        hazards += HazardDef(
                            id = nextHazardId++,
                            x = cursorX + segWidth * 0.52f,
                            y = currentY - 165f,
                            width = 96f,
                            height = 108f,
                            type = HazardType.LOW_GATE_SLIDE,
                        )
                        // Rewarding coins right along the slide path
                        for (sc in 0 until 3) {
                            coins += CoinDef(
                                id = nextCoinId++,
                                x = cursorX + segWidth * 0.52f + 12f + sc * 34f,
                                y = currentY - 26f,
                                type = CoinType.SILVER,
                                phase = sc * 0.3f,
                            )
                        }
                    }
                    hazardRoll < 0.50f && localIndex >= 4 -> {
                        val hType = when (world.id) {
                            5 -> HazardType.LAVA_GEYSER
                            3 -> HazardType.FALLING_ICICLE
                            else -> HazardType.SPIKE
                        }
                        hazards += HazardDef(
                            id = nextHazardId++,
                            x = cursorX + segWidth * 0.48f,
                            y = if (hType == HazardType.FALLING_ICICLE) currentY - 220f else currentY - 38f,
                            width = 48f,
                            height = 42f,
                            type = hType,
                            phase = rng.nextFloat() * 6.28f,
                        )
                    }
                    hazardRoll < 0.66f && localIndex >= 6 -> {
                        hazards += HazardDef(
                            id = nextHazardId++,
                            x = cursorX + segWidth * 0.55f,
                            y = currentY - 34f,
                            width = 58f,
                            height = 58f,
                            type = HazardType.ROTATING_SAW,
                            phase = rng.nextFloat() * 6.28f,
                        )
                    }
                }
            }

            // Enemies placed fairly with predictable patrol ranges
            if (seg != midpoint && segWidth >= 320f && rng.nextFloat() < (0.58f + difficulty * 0.08f)) {
                val eType = enemyPool[rng.nextInt(enemyPool.size)]
                val flying = eType == EnemyType.LEAF_WING || eType == EnemyType.MIST_WISP || eType == EnemyType.SKY_BOMBARD
                val spawnY = if (flying) currentY - 122f - rng.nextFloat() * 48f else currentY - eType.baseHeight
                enemies += EnemySpawnDef(
                    id = nextEnemyId++,
                    x = cursorX + segWidth * 0.62f,
                    y = spawnY,
                    type = eType,
                    patrolRange = (segWidth * 0.24f).coerceIn(70f, 150f),
                    speed = 70f + difficulty * 14f + rng.nextFloat() * 25f,
                )
            }

            cursorX += segWidth
        }

        // Fallback secret chest if none spawned on an upper ledge
        if (!secretChestPlaced) {
            chests += ChestDef(
                id = 1,
                x = cursorX - 240f,
                y = currentY - 46f,
                rewardValue = 40 + world.id * 12,
                isSecret = true,
            )
        }

        // Final victory runway & castle goal
        val goalStartX = cursorX + 100f
        platforms += PlatformDef(
            id = nextPlatId++,
            x = goalStartX,
            y = GROUND_Y,
            width = 760f,
            height = FLOOR_HEIGHT,
            type = PlatformType.SOLID,
        )
        val goalX = goalStartX + 340f

        val baseScoreTarget = 600 + segmentCount * 110 + difficulty * 180
        return LevelBlueprint(
            levelId = levelId,
            worldId = world.id,
            name = getLevelName(levelId),
            difficulty = difficulty,
            lengthX = goalX + 260f,
            baseSpeed = baseSpeed,
            twoStarScore = baseScoreTarget,
            threeStarScore = (baseScoreTarget * 1.45f).toInt(),
            isBossLevel = false,
            platforms = platforms,
            coins = coins,
            hazards = hazards,
            enemies = enemies,
            chests = chests,
            checkpoint = checkpoint,
            bossConfig = null,
            goalX = goalX,
            goalY = GROUND_Y,
        )
    }

    private fun enemyPoolForWorld(worldId: Int): List<EnemyType> = when (worldId) {
        1 -> listOf(EnemyType.FOREST_SPROUT, EnemyType.LEAF_WING, EnemyType.BOUNCE_SLIME, EnemyType.PEBBLE_ROLLER)
        2 -> listOf(EnemyType.DUNE_BEETLE, EnemyType.PEBBLE_ROLLER, EnemyType.SHELL_KNIGHT, EnemyType.ZEPHYR_RUNNER)
        3 -> listOf(EnemyType.GLACIER_IMP, EnemyType.BOUNCE_SLIME, EnemyType.MIST_WISP, EnemyType.SHELL_KNIGHT)
        4 -> listOf(EnemyType.LEAF_WING, EnemyType.ZEPHYR_RUNNER, EnemyType.SKY_BOMBARD, EnemyType.MIST_WISP)
        else -> listOf(EnemyType.CRYSTAL_SENTINEL, EnemyType.CINDER_SPRITE, EnemyType.SHELL_KNIGHT, EnemyType.SKY_BOMBARD)
    }
}
