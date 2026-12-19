package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorldCatalog
import com.example.data.WorldInfo
import com.example.levels.LevelManager
import com.example.storage.LevelProgressEntity
import com.example.ui.theme.KingdomCardDark
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold

@Composable
fun WorldSelectionScreen(
    coins: Int,
    levels: List<LevelProgressEntity>,
    isOnline: Boolean,
    onSelectWorld: (Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val levelsByWorld = levels.groupBy { it.worldId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A3566), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(title = "Choose a World", coins = coins, onBack = onBack)

        LazyRow(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(WorldCatalog.all) { world ->
                val worldLevels = levelsByWorld[world.id].orEmpty()
                val cleared = worldLevels.count { it.completed }
                val stars = worldLevels.sumOf { it.stars }
                val unlocked = world.id == 1 || worldLevels.any { it.unlocked }
                WorldCard(
                    world = world,
                    cleared = cleared,
                    stars = stars,
                    unlocked = unlocked,
                    onClick = { if (unlocked) onSelectWorld(world.id) },
                )
            }
        }

        AdMobBannerBar(isOnline = isOnline)
    }
}

@Composable
private fun WorldCard(
    world: WorldInfo,
    cleared: Int,
    stars: Int,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val accent = Color(world.accentColor)
    Surface(
        modifier = Modifier
            .width(250.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("world_card_${world.id}"),
        shape = RoundedCornerShape(24.dp),
        color = KingdomCardDark,
        border = BorderStroke(2.5.dp, if (unlocked) accent else SoftWhite.copy(alpha = 0.2f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = world.bannerDrawableRes),
                contentDescription = world.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                KingdomNight.copy(alpha = if (unlocked) 0.20f else 0.72f),
                                KingdomNight.copy(alpha = if (unlocked) 0.86f else 0.94f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent,
                    ) {
                        Text(
                            text = "WORLD ${world.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (!unlocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = SoftWhite.copy(alpha = 0.85f),
                        )
                    } else {
                        Text(
                            text = "★ $stars/60",
                            style = MaterialTheme.typography.labelLarge,
                            color = TreasureGold,
                        )
                    }
                }

                Column {
                    Text(
                        text = world.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftWhite,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = world.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Levels ${world.startLevel}–${world.endLevel}  •  Cleared $cleared/20",
                        style = MaterialTheme.typography.labelSmall,
                        color = TreasureGold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = KingdomNight.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = world.mechanicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LevelSelectionScreen(
    worldId: Int,
    coins: Int,
    levels: List<LevelProgressEntity>,
    onPlayLevel: (Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val world = WorldCatalog.byId(worldId)
    val levelIds = LevelManager.levelsForWorld(worldId)
    val progressMap = levels.associateBy { it.levelId }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = world.bannerDrawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KingdomNight.copy(alpha = 0.74f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            ScreenTopBar(
                title = "${world.name}  •  Levels ${world.startLevel}–${world.endLevel}",
                coins = coins,
                onBack = onBack,
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(levelIds) { levelId ->
                    val prog = progressMap[levelId]
                    val unlocked = prog?.unlocked == true || levelId == 1
                    val isBoss = (levelId % 20) == 0
                    val name = LevelManager.getLevelName(levelId)
                    val diff = LevelManager.getDifficulty(levelId)
                    LevelTile(
                        levelId = levelId,
                        name = name,
                        stars = prog?.stars ?: 0,
                        difficulty = diff,
                        unlocked = unlocked,
                        completed = prog?.completed == true,
                        isBoss = isBoss,
                        accent = Color(world.accentColor),
                        onClick = { if (unlocked) onPlayLevel(levelId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(
    levelId: Int,
    name: String,
    stars: Int,
    difficulty: Int,
    unlocked: Boolean,
    completed: Boolean,
    isBoss: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val borderColor = when {
        isBoss && unlocked -> TreasureGold
        completed -> accent
        unlocked -> SoftWhite.copy(alpha = 0.55f)
        else -> SoftWhite.copy(alpha = 0.16f)
    }
    Surface(
        modifier = Modifier
            .height(94.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_tile_$levelId"),
        shape = RoundedCornerShape(18.dp),
        color = when {
            isBoss && unlocked -> Color(0xFF4D1F3F)
            unlocked -> KingdomCardDark.copy(alpha = 0.94f)
            else -> KingdomNight.copy(alpha = 0.6f)
        },
        border = BorderStroke(2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isBoss) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Boss level",
                        tint = TreasureGold,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = if (isBoss) "BOSS $levelId" else "$levelId",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) SoftWhite else SoftWhite.copy(alpha = 0.45f),
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) SoftWhite.copy(alpha = 0.85f) else SoftWhite.copy(alpha = 0.35f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!unlocked) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(SoftWhite.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = SoftWhite.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                StarRow(stars = stars, starSizeDp = 15)
            }
            DifficultyDots(difficulty = difficulty)
        }
    }
}
