package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.GameConfig
import com.example.data.model.GameStat
import com.example.data.model.LudoRoom
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
import com.example.ui.components.DEER_SCENTS_ALL_PERFUME_SHOWCASE
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsCornerPerfumeFrame
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.DeerScentsSideCornerPerfumeBadge
import com.example.ui.components.GameIconBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaBg
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.util.AdMobBannerBar
import com.example.util.AdMobManager
import kotlinx.coroutines.delay

private enum class ArenaPhase { LOADING, MENU, PLAYING, RESULT }
private enum class StageListFilter(val label: String) {
    ALL("All Stages"),
    MILESTONES("10th Special & 100th Boss")
}

data class GameSessionOutcome(
    val score: Long,
    val coinsEarned: Long,
    val victory: Boolean,
    val nextUnlockedStage: Long,
    val dailyMissionCompleted: Boolean,
    val summaryText: String,
    val completedStageNumber: Long = 0L,
    val playtimeSec: Long = 30L
)

@Composable
fun GameArenaScreen(
    game: ArcadeGameId,
    gameStat: GameStat?,
    completedStageKeys: Set<String>,
    gameConfig: GameConfig?,
    appSettings: AppSettings,
    currentUserId: String,
    openLudoRooms: List<LudoRoom>,
    myLudoRooms: List<LudoRoom>,
    activeLudoRoom: LudoRoom?,
    onCreateLudoRoom: (Boolean, Int) -> Unit,
    onJoinLudoByCode: (String) -> Unit,
    onJoinLudoById: (String) -> Unit,
    onStartLudoMatch: (String) -> Unit,
    onUpdateLudoMove: (String, String, Int, Int, Boolean, List<Int>, String, String?) -> Unit,
    onLeaveLudoRoom: () -> Unit,
    onSaveOutcome: (
        score: Long,
        coinsEarned: Long,
        newUnlockedStage: Long,
        completedStageNumber: Long,
        playtimeSec: Long,
        dailyMissionCompleted: Boolean
    ) -> Unit,
    onExit: () -> Unit,
    availableCoins: Long = 0L,
    onSpendHintCoins: (amount: Long, reason: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) }
) {
    BackHandler { onExit() }
    val context = LocalContext.current

    val unlockedLimit = (gameStat?.unlockedStage ?: 1L).toInt().coerceIn(1, game.totalStages)
    val completedCount = (gameStat?.completedStages ?: 0L).toInt().coerceIn(0, game.totalStages)

    var phase by remember(game) { mutableStateOf(ArenaPhase.LOADING) }
    var loadProgress by remember(game) { mutableStateOf(0.15f) }
    var isTrainingMode by remember(game) { mutableStateOf(false) }
    var selectedStage by remember(game) { mutableIntStateOf(unlockedLimit.coerceIn(1, game.totalStages)) }
    var selectedChapter by remember(game) { mutableIntStateOf(((unlockedLimit - 1) / 100).coerceIn(0, 9)) }
    var stageFilter by remember(game) { mutableStateOf(StageListFilter.ALL) }
    var runKey by remember(game) { mutableIntStateOf(0) }
    var lastOutcome by remember(game) { mutableStateOf<GameSessionOutcome?>(null) }
    var liveScore by remember(game) { mutableLongStateOf(0L) }

    val animatedProgress by animateFloatAsState(
        targetValue = loadProgress,
        animationSpec = tween(durationMillis = 550),
        label = "game_loading"
    )

    LaunchedEffect(game) {
        loadProgress = 0.3f
        delay(220L)
        loadProgress = 0.78f
        delay(240L)
        loadProgress = 1f
        delay(220L)
        phase = if (game == ArcadeGameId.DEER_SERPENT) ArenaPhase.PLAYING else ArenaPhase.MENU
    }

    val effectiveDifficultyMultiplier = remember(gameConfig, isTrainingMode) {
        val base = gameConfig?.difficultyMultiplier ?: 1.0
        if (isTrainingMode) (base * 0.65).coerceAtLeast(0.5) else base
    }

    val stageSpec = remember(game, selectedStage, effectiveDifficultyMultiplier, gameConfig) {
        StageCatalog.getStageSpec(
            game = game,
            rawStageNumber = selectedStage,
            difficultyMultiplier = effectiveDifficultyMultiplier,
            configBaseCoins = 1
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (phase) {
            ArenaPhase.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(ObsidianBlack, RoyalBlueDeep, ObsidianBlack)))
                ) {
                    DeerScentsCornerPerfumeFrame(
                        showSideRails = true,
                        badgeSize = 36.dp,
                        showLabels = true
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GameIconBadge(game = game, size = 96.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        DeerScentsLogoBadge(size = 44.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "DEER SCENTS ROYAL ARCADE",
                            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.displayLarge.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = LuxuryGoldBright,
                            trackColor = GamingArenaCard,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(8.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Preparing DEER SCENTS Arena...",
                            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                        )
                    }
                }
            }

            ArenaPhase.MENU -> {
                val missionText = gameConfig?.dailyMissionText?.takeIf { it.isNotBlank() } ?: game.dailyChallengeText
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = onExit,
                                    modifier = Modifier.testTag("game_menu_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Games Hub",
                                        tint = PureWhite
                                    )
                                }
                                Text(
                                    text = "DEER SCENTS GAMING",
                                    style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright)
                                )
                                DeerScentsLogoBadge(size = 34.dp)
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    DeerScentsSideCornerPerfumeBadge(
                                        entry = DEER_SCENTS_ALL_PERFUME_SHOWCASE[0],
                                        size = 36.dp,
                                        showLabel = true
                                    )
                                    GameIconBadge(game = game, size = 82.dp)
                                    DeerScentsSideCornerPerfumeBadge(
                                        entry = DEER_SCENTS_ALL_PERFUME_SHOWCASE[1],
                                        size = 36.dp,
                                        showLabel = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = game.subtitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = ElectricCyan),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Training / Tutorial vs Ranked Challenge Mode Switcher
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                                border = BorderStroke(1.2.dp, LuxuryGold.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "SELECT PLAY MODE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = LuxuryGoldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            onClick = { isTrainingMode = true },
                                            color = if (isTrainingMode) ElectricBlue else RoyalBlueDeep,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isTrainingMode) ElectricCyan else PureWhite.copy(alpha = 0.2f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mode_training_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Filled.School, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                                Column {
                                                    Text("Training", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                                                    Text("0 Coins • Practice", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.78f)))
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = { isTrainingMode = false },
                                            color = if (!isTrainingMode) LuxuryGold else RoyalBlueDeep,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (!isTrainingMode) LuxuryGoldBright else PureWhite.copy(alpha = 0.2f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mode_ranked_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Shield,
                                                    contentDescription = null,
                                                    tint = if (!isTrainingMode) RoyalBlueDeep else LuxuryGoldBright,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        "Ranked",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            color = if (!isTrainingMode) RoyalBlueDeep else PureWhite,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                    Text(
                                                        "+1 Coin / Stage",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (!isTrainingMode) RoyalBlueDeep else LuxuryGoldBright
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        color = RoyalBlueDeep.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.School, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "How to Master ${game.title}: ${game.tutorialTip}",
                                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.9f))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                                border = BorderStroke(1.dp, ElectricBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Personal Best", style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.72f)))
                                        Text("${gameStat?.highScore ?: 0L}", style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Stage Progress", style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.72f)))
                                        Text(
                                            text = if (game.totalStages > 1) "Unlocked $unlockedLimit / ${game.totalStages} (Done: $completedCount)" else "Done: $completedCount / 1",
                                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Stage Reward Rule", style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.72f)))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            DeerCoinIcon(size = 16.dp)
                                            Text(
                                                text = "+1 Coin per new Ranked stage",
                                                style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Challenge Goal: $missionText",
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite)
                                    )
                                }
                            }
                        }

                        if (game.totalStages > 1) {
                            val chapterScenery = StageCatalog.getSceneryForStage(selectedChapter * 100 + 1)
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Explore,
                                                contentDescription = null,
                                                tint = LuxuryGoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "STAGE MAP • ${game.totalStages} STAGES",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = LuxuryGoldBright,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                selectedStage = unlockedLimit.coerceIn(1, game.totalStages)
                                                selectedChapter = ((selectedStage - 1) / 100).coerceIn(0, 9)
                                            },
                                            color = RoyalBlue,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.7f)),
                                            modifier = Modifier.testTag("jump_current_stage_button")
                                        ) {
                                            Text(
                                                text = "Current: S$unlockedLimit",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = LuxuryGoldBright,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            )
                                        }
                                    }

                                    // 100-Stage Scenery Chapter Header Card
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                        border = BorderStroke(1.2.dp, chapterScenery.accentColor.copy(alpha = 0.75f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(chapterScenery.skyTop, chapterScenery.skyBottom)
                                                    )
                                                )
                                                .padding(14.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "CHAPTER ${chapterScenery.chapterNumber} SCENERY (Stages ${(chapterScenery.chapterNumber - 1) * 100 + 1}–${chapterScenery.chapterNumber * 100})",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = chapterScenery.accentColor,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                Text(
                                                    text = chapterScenery.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        color = PureWhite,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                Text(
                                                    text = "New scenery every 100 stages • Special challenges every 10th • Checkpoints scale 60s → 180s",
                                                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f))
                                                )
                                            }
                                        }
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items((0..9).toList()) { ch ->
                                            val start = ch * 100 + 1
                                            val end = (ch + 1) * 100
                                            val scenery = StageCatalog.getSceneryForStage(start)
                                            FilterChip(
                                                selected = selectedChapter == ch,
                                                onClick = { selectedChapter = ch },
                                                label = { Text("Ch${ch + 1}: $start-$end") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricBlue,
                                                    selectedLabelColor = PureWhite,
                                                    labelColor = PureWhite.copy(alpha = 0.78f)
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = selectedChapter == ch,
                                                    borderColor = scenery.accentColor.copy(alpha = 0.45f),
                                                    selectedBorderColor = LuxuryGoldBright
                                                )
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StageListFilter.entries.forEach { f ->
                                            FilterChip(
                                                selected = stageFilter == f,
                                                onClick = { stageFilter = f },
                                                label = { Text(f.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = LuxuryGold,
                                                    selectedLabelColor = RoyalBlueDeep,
                                                    labelColor = PureWhite.copy(alpha = 0.75f)
                                                )
                                            )
                                        }
                                    }

                                    // Selected Stage Briefing Card
                                    val selectedAlreadyCleared = ("${game.id}_s$selectedStage" in completedStageKeys) || selectedStage <= completedCount
                                    StageBriefingCard(
                                        spec = stageSpec,
                                        isCompleted = selectedAlreadyCleared,
                                        isTrainingMode = isTrainingMode
                                    )
                                }
                            }

                            val startStage = selectedChapter * 100 + 1
                            val endStage = (selectedChapter + 1) * 100
                            val chapterStages = (startStage..endStage).filter { st ->
                                stageFilter == StageListFilter.ALL || st % 10 == 0
                            }
                            val stageRows = chapterStages.chunked(3)
                            items(stageRows.size, key = { idx -> "map_row_${selectedChapter}_${stageFilter.name}_$idx" }) { rowIdx ->
                                val rowStages = stageRows[rowIdx]
                                val reverseRow = rowIdx % 2 == 1
                                StageMapPathRow(
                                    game = game,
                                    rowStages = rowStages,
                                    reverseOrder = reverseRow,
                                    unlockedLimit = unlockedLimit,
                                    completedCount = completedCount,
                                    completedStageKeys = completedStageKeys,
                                    selectedStage = selectedStage,
                                    accentColor = chapterScenery.accentColor,
                                    onSelectStage = { stNum -> selectedStage = stNum }
                                )
                            }
                        }
                    }

                    AdMobBannerBar(enabled = appSettings.bannerEnabled, appSettings = appSettings)

                    Button(
                        onClick = {
                            liveScore = 0L
                            runKey++
                            phase = ArenaPhase.PLAYING
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTrainingMode) ElectricBlue else LuxuryGold,
                            contentColor = if (isTrainingMode) PureWhite else RoyalBlueDeep
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(54.dp)
                            .testTag("game_start_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isTrainingMode -> "START TRAINING PRACTICE (0 Coins)"
                                game.totalStages > 1 -> "PLAY RANKED STAGE $selectedStage"
                                else -> "START RANKED MATCH"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            ArenaPhase.PLAYING -> {
                if (game == ArcadeGameId.DEER_SERPENT) {
                    DeerSerpentGame(
                        onExit = onExit,
                        onStageCompleted = { clearedStageNum ->
                            val clearedLong = clearedStageNum.toLong().coerceIn(1L, 1000L)
                            val already = ("${game.id}_s$clearedLong" in completedStageKeys) ||
                                clearedLong <= completedCount.toLong()
                            val coinsEarned = if (!already) 1L else 0L
                            val nextUnlock = (clearedLong + 1L).coerceAtMost(1000L)
                            onSaveOutcome(
                                clearedLong * 250L,
                                coinsEarned,
                                nextUnlock,
                                clearedLong,
                                60L,
                                true
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(RoyalBlueDeep, ObsidianSurface)))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { phase = ArenaPhase.MENU },
                                modifier = Modifier.testTag("game_hud_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Pause / Menu",
                                    tint = PureWhite
                                )
                            }
                            GameIconBadge(game = game, size = 30.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = PureWhite)
                                )
                                Text(
                                    text = if (isTrainingMode) "TRAINING MODE" else "RANKED STAGE $selectedStage",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isTrainingMode) ElectricCyan else LuxuryGoldBright
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeerScentsSideCornerPerfumeBadge(
                                entry = DEER_SCENTS_ALL_PERFUME_SHOWCASE[0],
                                size = 26.dp,
                                showLabel = false
                            )
                            Surface(
                                color = GamingArenaBg,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, LuxuryGold)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "SCORE $liveScore",
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val finishHandler: (GameSessionOutcome) -> Unit = { rawOutcome ->
                            val clearedStage = if (!isTrainingMode && rawOutcome.victory) {
                                if (rawOutcome.completedStageNumber >= 1L) rawOutcome.completedStageNumber else selectedStage.toLong()
                            } else {
                                0L
                            }
                            val alreadyCleared = clearedStage >= 1L && (
                                ("${game.id}_s$clearedStage" in completedStageKeys) ||
                                    clearedStage <= completedCount.toLong()
                            )
                            val creditedCoins = if (clearedStage >= 1L && !alreadyCleared) 1L else 0L
                            val safeNextUnlock = if (isTrainingMode) {
                                unlockedLimit.toLong()
                            } else {
                                rawOutcome.nextUnlockedStage
                            }
                            val sanitizedSummary = when {
                                isTrainingMode -> "Training Practice Complete! Switch to Ranked Mode to unlock stages & earn +1 Deer Coin."
                                clearedStage >= 1L && alreadyCleared -> "${rawOutcome.summaryText} (Stage $clearedStage already cleared — 0 replay coins)"
                                creditedCoins == 1L -> "${rawOutcome.summaryText} (+1 Deer Coin earned!)"
                                else -> rawOutcome.summaryText
                            }
                            val finalOutcome = rawOutcome.copy(
                                coinsEarned = creditedCoins,
                                nextUnlockedStage = safeNextUnlock,
                                completedStageNumber = clearedStage,
                                summaryText = sanitizedSummary
                            )
                            lastOutcome = finalOutcome
                            onSaveOutcome(
                                finalOutcome.score,
                                finalOutcome.coinsEarned,
                                finalOutcome.nextUnlockedStage,
                                finalOutcome.completedStageNumber,
                                finalOutcome.playtimeSec,
                                finalOutcome.dailyMissionCompleted && !isTrainingMode
                            )
                            AdMobManager.maybeShowInterstitialAfterRound(
                                context = context,
                                appSettings = appSettings
                            )
                            phase = ArenaPhase.RESULT
                        }

                        when (game) {
                            ArcadeGameId.SHADOW_NINJA -> ShadowNinjaGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.ESSENCE_CATCH -> EssenceCatchGame(
                                runKey = runKey,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.SCENT_MATCH -> ScentMatchGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.DEER_RUNNER -> EndlessRunnerGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.ROYAL_BREAKER -> RoyalBreakerGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.CAR_RACING -> CarRacingGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.BUBBLE_SHOOTER -> BubbleShooterGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.FRUIT_SLICE -> FruitSliceGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.ENDLESS_RUNNER -> EndlessRunnerGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.DEER_LUDO -> DeerLudoGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                currentUserId = currentUserId,
                                openRooms = openLudoRooms,
                                myRooms = myLudoRooms,
                                activeOnlineRoom = activeLudoRoom,
                                onCreateOnlineRoom = onCreateLudoRoom,
                                onJoinRoomByCode = onJoinLudoByCode,
                                onJoinRoomById = onJoinLudoById,
                                onStartOnlineRoom = onStartLudoMatch,
                                onUpdateOnlineRoomMove = onUpdateLudoMove,
                                onLeaveOnlineRoom = onLeaveLudoRoom,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.LAKE_BRIDGE_RUSH -> LakeBridgeDuoGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                rewardedAdsEnabled = appSettings.rewardedEnabled,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.ROYAL_VILLAGE -> RoyalVillageGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.DEER_ARROWS -> DeerArrowsGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                availableCoins = availableCoins,
                                hintCostCoins = appSettings.deerArrowsHintCostCoins,
                                freeHintsPerDay = appSettings.deerArrowsFreeHintsPerDay,
                                onSpendHintCoins = onSpendHintCoins,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.DEER_LAKE_DUO -> DeerLakeDuoGame(
                                stageSpec = stageSpec,
                                runKey = runKey,
                                onScoreChanged = { liveScore = it },
                                onGameFinished = finishHandler
                            )
                            ArcadeGameId.DEER_SERPENT -> Unit
                        }
                    }
                    }
                }
            }

            ArenaPhase.RESULT -> {
                val outcome = lastOutcome
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        DeerScentsCornerPerfumeFrame(
                            showSideRails = false,
                            badgeSize = 36.dp,
                            showLabels = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            GameIconBadge(game = game, size = 86.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = when {
                                    isTrainingMode -> "DEER SCENTS TRAINING"
                                    outcome?.victory == true -> "STAGE CLEARED!"
                                    else -> "RUN COMPLETE"
                                },
                                style = MaterialTheme.typography.displayLarge.copy(
                                    color = if (outcome?.victory == true && !isTrainingMode) LuxuryGoldBright else ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                                border = BorderStroke(1.5.dp, LuxuryGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = LuxuryGoldBright,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "Score: ${outcome?.score ?: 0L}",
                                        style = MaterialTheme.typography.headlineMedium.copy(color = PureWhite)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DeerCoinIcon(size = 24.dp)
                                        Text(
                                            text = "+${outcome?.coinsEarned ?: 0L} DEER SCENTS Coin${if ((outcome?.coinsEarned ?: 0L) == 1L) "" else "s"} Earned",
                                            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright)
                                        )
                                    }
                                    Text(
                                        text = outcome?.summaryText ?: "",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.85f)),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            if (!isTrainingMode && outcome?.victory == true && game.totalStages > 1 && selectedStage < game.totalStages) {
                                Button(
                                    onClick = {
                                        selectedStage = (selectedStage + 1).coerceAtMost(game.totalStages)
                                        selectedChapter = (selectedStage - 1) / 100
                                        liveScore = 0L
                                        runKey++
                                        phase = ArenaPhase.PLAYING
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("game_next_stage_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Next Stage (${selectedStage + 1})", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            Button(
                                onClick = {
                                    liveScore = 0L
                                    runKey++
                                    phase = ArenaPhase.PLAYING
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("game_play_again_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTrainingMode) "Practice Again" else "Replay Stage $selectedStage",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = onExit,
                                border = BorderStroke(1.dp, LuxuryGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("game_exit_hub_button")
                            ) {
                                Text("Return to DEER SCENTS Arcade")
                            }
                        }
                    }

                    AdMobBannerBar(enabled = appSettings.bannerEnabled, appSettings = appSettings)
                }
            }
        }
    }
}

@Composable
private fun StageBriefingCard(
    spec: StageSpec,
    isCompleted: Boolean,
    isTrainingMode: Boolean
) {
    val tierLabel = when (spec.tier) {
        StageTier.BOSS_100 -> "100TH BOSS"
        StageTier.SPECIAL_10 -> "10TH SPECIAL"
        StageTier.STANDARD -> "STANDARD"
    }
    val tierColor = when (spec.tier) {
        StageTier.BOSS_100 -> Color(0xFFFFD54F)
        StageTier.SPECIAL_10 -> ElectricCyan
        StageTier.STANDARD -> LuxuryGoldBright
    }
    val seedHex = (spec.deterministicSeed and 0xFFFFL).toString(16).uppercase().padStart(4, '0')
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stage_briefing_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${spec.environmentName} • Seed #$seedHex",
                        style = MaterialTheme.typography.labelSmall.copy(color = spec.scenery.accentColor)
                    )
                }
                Surface(
                    color = tierColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tierColor)
                ) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = tierColor,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = spec.objectiveText,
                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.88f))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "~${spec.durationSec}s • ${spec.checkpointCount} Checkpoints",
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DeerCoinIcon(size = 15.dp)
                    Text(
                        text = when {
                            isTrainingMode -> "0 Coins (Training)"
                            isCompleted -> "Cleared (0 Replay Coins)"
                            else -> "+1 First Clear"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (!isTrainingMode && !isCompleted) LuxuryGoldBright else PureWhite.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StageMapPathRow(
    game: ArcadeGameId,
    rowStages: List<Int>,
    reverseOrder: Boolean,
    unlockedLimit: Int,
    completedCount: Int,
    completedStageKeys: Set<String>,
    selectedStage: Int,
    accentColor: Color,
    onSelectStage: (Int) -> Unit
) {
    val displaySlots: List<Int?> = if (reverseOrder) {
        val padded = rowStages.map<Int, Int?> { it } + List((3 - rowStages.size).coerceAtLeast(0)) { null }
        padded.reversed()
    } else {
        rowStages.map<Int, Int?> { it } + List((3 - rowStages.size).coerceAtLeast(0)) { null }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Horizontal serpentine path connector
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.Center)
        ) {
            val colWidth = size.width / 3f
            val yCenter = size.height * 0.44f
            for (i in 0 until 2) {
                val leftStage = displaySlots[i]
                val rightStage = displaySlots[i + 1]
                if (leftStage != null && rightStage != null) {
                    val bothUnlocked = leftStage <= unlockedLimit && rightStage <= unlockedLimit
                    val x1 = i * colWidth + colWidth / 2f
                    val x2 = (i + 1) * colWidth + colWidth / 2f
                    drawLine(
                        color = if (bothUnlocked) LuxuryGold.copy(alpha = 0.75f) else PureWhite.copy(alpha = 0.16f),
                        start = Offset(x1, yCenter),
                        end = Offset(x2, yCenter),
                        strokeWidth = if (bothUnlocked) 5f else 3f,
                        pathEffect = if (bothUnlocked) null else PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displaySlots.forEach { stNum ->
                if (stNum == null) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    val isUnlocked = stNum <= unlockedLimit
                    val isCompleted = ("${game.id}_s$stNum" in completedStageKeys) || stNum <= completedCount
                    val isSelected = stNum == selectedStage
                    val isFrontier = stNum == unlockedLimit && !isCompleted
                    val isBoss100 = stNum % 100 == 0
                    val isSpecial10 = !isBoss100 && stNum % 10 == 0

                    val cardBg = when {
                        isSelected -> ElectricBlue
                        isBoss100 -> Color(0xFF2B184B)
                        isSpecial10 -> Color(0xFF132D58)
                        isUnlocked -> ObsidianSurface
                        else -> Color(0xFF0A0F1D)
                    }
                    val borderColor = when {
                        isSelected -> ElectricCyan
                        isFrontier -> LuxuryGoldBright
                        isBoss100 || isSpecial10 -> LuxuryGold
                        isCompleted -> EmeraldSuccess.copy(alpha = 0.7f)
                        isUnlocked -> accentColor.copy(alpha = 0.6f)
                        else -> PureWhite.copy(alpha = 0.14f)
                    }

                    Surface(
                        onClick = { if (isUnlocked) onSelectStage(stNum) },
                        enabled = isUnlocked,
                        color = cardBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isSelected || isFrontier) 1.8.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("stage_node_$stNum")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(
                                        color = when {
                                            isCompleted -> EmeraldSuccess.copy(alpha = 0.2f)
                                            isBoss100 -> LuxuryGold.copy(alpha = 0.22f)
                                            isSpecial10 -> ElectricCyan.copy(alpha = 0.18f)
                                            isUnlocked -> RoyalBlue
                                            else -> PureWhite.copy(alpha = 0.06f)
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isCompleted -> Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Stage $stNum Completed",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    isBoss100 && isUnlocked -> Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Boss Stage $stNum",
                                        tint = LuxuryGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    isSpecial10 && isUnlocked -> Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Special Challenge Stage $stNum",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    isUnlocked -> Text(
                                        text = "$stNum",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                    else -> Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Stage $stNum Locked",
                                        tint = PureWhite.copy(alpha = 0.35f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    isBoss100 -> "BOSS $stNum"
                                    isSpecial10 -> "SP $stNum"
                                    else -> "Stage $stNum"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isUnlocked) PureWhite else PureWhite.copy(alpha = 0.38f),
                                    fontWeight = if (isSelected || isFrontier) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isCompleted -> "Cleared"
                                    isUnlocked -> "+1 Coin"
                                    else -> "Locked"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = when {
                                        isCompleted -> EmeraldSuccess
                                        isUnlocked -> LuxuryGoldBright
                                        else -> PureWhite.copy(alpha = 0.3f)
                                    }
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
