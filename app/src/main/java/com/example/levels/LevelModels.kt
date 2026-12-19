package com.example.levels

enum class PlatformType {
    SOLID,
    BRIDGE,
    MOVING_H,
    MOVING_V,
    SLIPPERY,
    CRUMBLE,
    SPRING_PAD,
    SECRET_LEDGE,
    BOSS_FLOOR,
}

enum class CoinType(val value: Int, val radius: Float) {
    BRONZE(1, 16f),
    SILVER(5, 19f),
    GOLD(10, 22f),
}

enum class HazardType {
    SPIKE,
    ROTATING_SAW,
    LOW_GATE_SLIDE,
    LAVA_GEYSER,
    FALLING_ICICLE,
}

enum class EnemyType(
    val displayName: String,
    val baseWidth: Float,
    val baseHeight: Float,
    val stompSafe: Boolean,
    val scoreValue: Int,
) {
    FOREST_SPROUT("Sproutling", 48f, 44f, true, 100),
    LEAF_WING("Flutterbat", 54f, 42f, true, 120),
    PEBBLE_ROLLER("Rock Hopper", 50f, 48f, true, 140),
    DUNE_BEETLE("Dune Beetle", 56f, 40f, true, 130),
    GLACIER_IMP("Frost Imp", 48f, 54f, true, 150),
    BOUNCE_SLIME("Spring Slime", 50f, 42f, true, 130),
    MIST_WISP("Mist Wisp", 46f, 46f, true, 160),
    CRYSTAL_SENTINEL("Crystal Guard", 56f, 66f, true, 220),
    CINDER_SPRITE("Ember Sprite", 46f, 48f, false, 180),
    SHELL_KNIGHT("Iron Beetle", 60f, 54f, true, 240),
    ZEPHYR_RUNNER("Gale Dasher", 52f, 44f, true, 170),
    SKY_BOMBARD("Cloud Drake", 64f, 48f, true, 250),
}

data class PlatformDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: PlatformType = PlatformType.SOLID,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 1.6f,
    val phase: Float = 0f,
)

data class CoinDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: CoinType,
    val phase: Float = 0f,
)

data class HazardDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: HazardType,
    val phase: Float = 0f,
)

data class EnemySpawnDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: EnemyType,
    val patrolRange: Float = 120f,
    val speed: Float = 95f,
)

data class ChestDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val rewardValue: Int = 50,
    val isSecret: Boolean = true,
)

data class CheckpointDef(
    val x: Float,
    val y: Float,
)

data class BossConfig(
    val worldId: Int,
    val name: String,
    val maxHp: Int,
    val arenaStartX: Float,
    val arenaEndX: Float,
    val groundY: Float,
)

data class LevelBlueprint(
    val levelId: Int,
    val worldId: Int,
    val name: String,
    val difficulty: Int,
    val lengthX: Float,
    val baseSpeed: Float,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val isBossLevel: Boolean,
    val platforms: List<PlatformDef>,
    val coins: List<CoinDef>,
    val hazards: List<HazardDef>,
    val enemies: List<EnemySpawnDef>,
    val chests: List<ChestDef>,
    val checkpoint: CheckpointDef?,
    val bossConfig: BossConfig?,
    val goalX: Float,
    val goalY: Float,
)
