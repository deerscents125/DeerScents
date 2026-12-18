package com.example.ui.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaBg
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal data class ScentTile(
    val id: Int,
    val accord: String,
    val isFlipped: Boolean = false,
    val isMatched: Boolean = false
)

internal data class RoyalBrick(
    val row: Int,
    val col: Int,
    var hp: Int,
    val maxHp: Int = hp
)

private data class BrickSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float = 1f
)

internal object VaultAndBreakerGenerator {
    private val accordPools = listOf(
        listOf("OUD", "AMBER", "BERGAMOT", "SAFFRON", "SEA SALT", "MUSK", "JASMINE", "CEDAR", "CARDAMOM", "INCENSE"),
        listOf("NEROLI", "VETIVER", "IRIS", "SANDALWOOD", "TONKA", "PATCHOULI", "ROSE", "VANILLA", "SAGE", "LEATHER"),
        listOf("MYRRH", "LABDANUM", "CASHMERE", "FIG", "PEONY", "GERANIUM", "SUEDE", "BENZOIN", "VIOLET", "OAKMOSS")
    )

    fun generateScentDeck(spec: StageSpec, waveIdx: Int): List<ScentTile> {
        val rng = Random(spec.deterministicSeed xor (waveIdx.toLong() * 997L + 7L))
        val pool = accordPools[(spec.chapterNumber + spec.stageNumber + waveIdx) % accordPools.size]
        val pairCount = when {
            spec.stageNumber >= 3 -> 10
            spec.stageNumber == 2 -> 8
            else -> 6
        }
        val selected = pool.shuffled(rng).take(pairCount)
        return (selected + selected)
            .shuffled(rng)
            .mapIndexed { idx, name -> ScentTile(id = idx, accord = name) }
    }

    fun generateBreakerWave(spec: StageSpec, waveIdx: Int, cols: Int = 6, rows: Int = 5): List<RoyalBrick> {
        val rng = Random(spec.deterministicSeed xor (waveIdx.toLong() * 541L + 19L))
        val list = mutableListOf<RoyalBrick>()
        val extraArmor = when {
            spec.tier == StageTier.BOSS_100 -> 2
            spec.tier == StageTier.SPECIAL_10 || spec.stageNumber >= 3 -> 1
            else -> 0
        }
        val formation = (spec.stageNumber - 1 + waveIdx) % 6
        val effectiveRows = if (spec.stageNumber == 1) (rows - 1).coerceAtLeast(3) else rows
        for (r in 0 until effectiveRows) {
            for (c in 0 until cols) {
                val include = when (formation) {
                    0 -> true
                    1 -> abs(c - (cols - 1) / 2f) + abs(r - (effectiveRows - 1) / 2f) <= 3.1f // Diamond Core
                    2 -> c == 0 || c == 1 || c == cols - 2 || c == cols - 1 || r == 0 // Twin Towers
                    3 -> c >= r / 2 && c <= cols - 1 - r / 2 // V-Chevron
                    4 -> (r + c) % 2 == 0 || r == 0 // Checker Vault
                    else -> r == 0 || abs(c - (cols - 1) / 2f) <= r * 0.85f // Crown Pyramid
                }
                if (!include) continue
                val hp = when {
                    r == 0 -> (2 + extraArmor).coerceAtMost(4)
                    r == 1 && (spec.difficultyFactor > 1.25f || rng.nextFloat() < 0.45f) -> (2 + (extraArmor / 2)).coerceAtMost(3)
                    r == 2 && spec.stageNumber >= 4 && rng.nextFloat() < 0.3f -> 2
                    else -> 1
                }
                list.add(RoyalBrick(row = r, col = c, hp = hp, maxHp = hp))
            }
        }
        return list
    }
}

@Composable
fun ScentMatchGame(
    stageSpec: StageSpec,
    runKey: Int,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val scenery = stageSpec.scenery
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, scenery)
    }
    val totalWaves = stageSpec.checkpointCount + 1
    val mismatchPenaltySec = when {
        stageSpec.stageNumber >= 5 -> 3
        stageSpec.stageNumber >= 2 -> 2
        else -> 0
    }
    var currentWave by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    val tiles = remember(runKey) {
        mutableStateListOf<ScentTile>().apply {
            addAll(VaultAndBreakerGenerator.generateScentDeck(stageSpec, 0))
        }
    }
    var firstIdx by remember(runKey) { mutableStateOf<Int?>(null) }
    var lockInput by remember(runKey) { mutableStateOf(false) }
    var moves by remember(runKey) { mutableIntStateOf(0) }
    var streak by remember(runKey) { mutableIntStateOf(0) }
    var secondsLeft by remember(runKey) { mutableIntStateOf(stageSpec.durationSec) }
    var elapsedSec by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var waveBanner by remember(runKey) {
        mutableStateOf<String?>("STAGE ${stageSpec.stageNumber} • ${atmosphere.label.uppercase()}")
    }

    LaunchedEffect(runKey) {
        while (!finished && secondsLeft > 0) {
            delay(1000L)
            secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            elapsedSec++
        }
        if (!finished && secondsLeft <= 0) {
            finished = true
            onGameFinished(
                GameSessionOutcome(
                    score = score,
                    coinsEarned = 0L,
                    victory = false,
                    nextUnlockedStage = stageSpec.stageNumber.toLong(),
                    dailyMissionCompleted = false,
                    summaryText = "${atmosphere.label}: Vault timer expired at Wave ${currentWave + 1}/$totalWaves.",
                    completedStageNumber = 0L,
                    playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                )
            )
        }
    }

    LaunchedEffect(lockInput) {
        if (lockInput) {
            delay(440L)
            val flipped = tiles.mapIndexedNotNull { idx, t -> if (t.isFlipped && !t.isMatched) idx else null }
            if (flipped.size == 2) {
                val a = flipped[0]
                val b = flipped[1]
                if (tiles[a].accord == tiles[b].accord) {
                    tiles[a] = tiles[a].copy(isMatched = true)
                    tiles[b] = tiles[b].copy(isMatched = true)
                    streak++
                    score += 55L + streak * 25L
                    onScoreChanged(score)
                } else {
                    tiles[a] = tiles[a].copy(isFlipped = false)
                    tiles[b] = tiles[b].copy(isFlipped = false)
                    streak = 0
                    if (mismatchPenaltySec > 0) {
                        secondsLeft = (secondsLeft - mismatchPenaltySec).coerceAtLeast(0)
                        waveBanner = "MISMATCH PENALTY: -${mismatchPenaltySec}s"
                    }
                }
            }
            firstIdx = null
            lockInput = false

            if (!finished && tiles.all { it.isMatched }) {
                if (currentWave + 1 < totalWaves) {
                    currentWave++
                    savedCheckpointIndex = currentWave
                    secondsLeft += 14
                    waveBanner = "CHECKPOINT $savedCheckpointIndex SAVED! (+14s)"
                    score += 160L
                    onScoreChanged(score)
                    tiles.clear()
                    tiles.addAll(VaultAndBreakerGenerator.generateScentDeck(stageSpec, currentWave))
                } else {
                    finished = true
                    val timeBonus = secondsLeft * 5L
                    val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                    onGameFinished(
                        GameSessionOutcome(
                            score = score + timeBonus + 220L,
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = true,
                            summaryText = "${atmosphere.label}: Unlocked all $totalWaves fragrance vaults in ${elapsedSec}s!",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.trackSurface)))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "${stageSpec.title} • ${atmosphere.label}",
                    style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                )
                Text(
                    "Wave ${currentWave + 1}/$totalWaves • Streak x${streak.coerceAtLeast(1)} • Moves: $moves",
                    style = MaterialTheme.typography.bodySmall.copy(color = atmosphere.accentColor)
                )
            }
            Text(
                "Time: ${secondsLeft}s",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (secondsLeft <= 10) CrimsonError else ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        if (waveBanner != null) {
            Surface(
                color = RoyalBlueDeep.copy(alpha = 0.9f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LuxuryGoldBright),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = waveBanner ?: "",
                    style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(tiles) { idx, tile ->
                val revealed = tile.isFlipped || tile.isMatched
                val flipScale by animateFloatAsState(
                    targetValue = if (revealed) 1f else 0.96f,
                    animationSpec = tween(durationMillis = 180),
                    label = "card_flip"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        tile.isMatched -> EmeraldSuccess.copy(alpha = 0.28f)
                        revealed -> RoyalBlue
                        else -> GamingArenaCard
                    },
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            tile.isMatched -> EmeraldSuccess
                            revealed -> LuxuryGoldBright
                            else -> atmosphere.accentColor.copy(alpha = 0.65f)
                        }
                    ),
                    modifier = Modifier
                        .aspectRatio(0.86f)
                        .graphicsLayer {
                            scaleX = flipScale
                            scaleY = flipScale
                        }
                        .clickable(enabled = !lockInput && !revealed) {
                            tiles[idx] = tile.copy(isFlipped = true)
                            if (firstIdx == null) {
                                firstIdx = idx
                            } else {
                                moves++
                                lockInput = true
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (revealed) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (tile.isMatched) "✓" else "◆",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (tile.isMatched) EmeraldSuccess else atmosphere.accentColor
                                    )
                                )
                                Text(
                                    text = tile.accord,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = LuxuryGoldBright,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            DeerScentsLogoBadge(size = 38.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoyalBreakerGame(
    stageSpec: StageSpec,
    runKey: Int,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val scenery = stageSpec.scenery
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, scenery)
    }
    val cols = 6
    val rows = 5
    val totalWaves = stageSpec.checkpointCount + 1
    val paddleHalfWidth = (0.145f - (stageSpec.difficultyFactor - 0.9f) * 0.02f).coerceIn(0.105f, 0.145f)

    var currentWave by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1) 2 else 1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }

    val bricks = remember(runKey) {
        mutableStateListOf<RoyalBrick>().apply {
            addAll(VaultAndBreakerGenerator.generateBreakerWave(stageSpec, 0, cols, rows))
        }
    }
    val sparks = remember(runKey) { mutableStateListOf<BrickSpark>() }
    val trail = remember(runKey) { mutableStateListOf<Offset>() }

    var targetPaddleX by remember(runKey) { mutableFloatStateOf(0.5f) }
    var visualPaddleX by remember(runKey) { mutableFloatStateOf(0.5f) }
    var ballX by remember(runKey) { mutableFloatStateOf(0.5f) }
    var ballY by remember(runKey) { mutableFloatStateOf(0.75f) }
    val baseSpeed = 0.50f + (stageSpec.difficultyFactor - 0.92f) * 0.14f
    var vx by remember(runKey) { mutableFloatStateOf(baseSpeed) }
    var vy by remember(runKey) { mutableFloatStateOf(-baseSpeed - 0.14f) }
    var lives by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1) 3 else 2) }
    var brokenCount by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var elapsedSec by remember(runKey) { mutableFloatStateOf(0f) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var waveBanner by remember(runKey) { mutableStateOf<String?>("STAGE ${stageSpec.stageNumber} • ${atmosphere.label.uppercase()}") }
    var bannerTimer by remember(runKey) { mutableFloatStateOf(2.2f) }

    LaunchedEffect(runKey, finished, pausedForCheckpoint) {
        var lastNanos = 0L
        while (!finished && !pausedForCheckpoint) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                visualPaddleX += (targetPaddleX - visualPaddleX) * (dt * 20f).coerceAtMost(1f)

                if (bannerTimer > 0f) {
                    bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
                    if (bannerTimer <= 0f) waveBanner = null
                }

                ballX += vx * dt
                ballY += vy * dt

                trail.add(0, Offset(ballX, ballY))
                if (trail.size > 7) trail.removeAt(trail.lastIndex)

                if (ballX <= 0.025f) {
                    ballX = 0.025f
                    vx = abs(vx)
                } else if (ballX >= 0.975f) {
                    ballX = 0.975f
                    vx = -abs(vx)
                }
                if (ballY <= 0.025f) {
                    ballY = 0.025f
                    vy = abs(vy)
                }

                if (ballY in 0.84f..0.895f && vy > 0f && abs(ballX - visualPaddleX) < paddleHalfWidth + 0.02f) {
                    vy = -abs(vy) * 1.015f
                    val offset = (ballX - visualPaddleX) / paddleHalfWidth
                    vx = (vx * 0.55f + offset * 0.65f).coerceIn(-0.88f, 0.88f)
                }

                val bW = 1f / cols
                val bH = 0.068f
                val iter = bricks.listIterator()
                while (iter.hasNext()) {
                    val b = iter.next()
                    val left = b.col * bW + 0.01f
                    val right = left + bW - 0.02f
                    val top = 0.07f + b.row * (bH + 0.014f)
                    val bottom = top + bH
                    if (ballX in left..right && ballY in top..bottom) {
                        val centerDistX = abs(ballX - (left + right) / 2f) / ((right - left) / 2f)
                        val centerDistY = abs(ballY - (top + bottom) / 2f) / ((bottom - top) / 2f)
                        if (centerDistX > centerDistY) vx = -vx else vy = -vy
                        b.hp--
                        val sparkColor = if (b.hp >= 2) CrimsonError else LuxuryGoldBright
                        repeat(5) { sIdx ->
                            sparks.add(
                                BrickSpark(
                                    x = (left + right) / 2f,
                                    y = (top + bottom) / 2f,
                                    vx = ((sIdx - 2) * 0.14f),
                                    vy = sin(sIdx * 1.2f) * 0.25f,
                                    color = sparkColor
                                )
                            )
                        }
                        if (b.hp <= 0) {
                            iter.remove()
                            brokenCount++
                            score += 35L
                        } else {
                            score += 18L
                        }
                        onScoreChanged(score)
                        break
                    }
                }

                val spIter = sparks.listIterator()
                while (spIter.hasNext()) {
                    val sp = spIter.next()
                    sp.x += sp.vx * dt
                    sp.y += sp.vy * dt
                    sp.life -= dt * 2.8f
                    if (sp.life <= 0f) spIter.remove()
                }

                if (ballY > 0.985f) {
                    lives--
                    ballX = visualPaddleX
                    ballY = 0.76f
                    trail.clear()
                    vy = -abs(vy)
                }

                if (bricks.isEmpty()) {
                    if (currentWave + 1 < totalWaves) {
                        currentWave++
                        savedCheckpointIndex = currentWave
                        lives = (lives + 1).coerceAtMost(3)
                        waveBanner = "CHECKPOINT $savedCheckpointIndex • +1 Life"
                        bannerTimer = 2.4f
                        ballX = 0.5f
                        ballY = 0.76f
                        trail.clear()
                        vy = -abs(vy)
                        bricks.addAll(VaultAndBreakerGenerator.generateBreakerWave(stageSpec, currentWave, cols, rows))
                    } else {
                        finished = true
                        val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                        onGameFinished(
                            GameSessionOutcome(
                                score = score + 240L,
                                coinsEarned = 1L,
                                victory = true,
                                nextUnlockedStage = nextStage.toLong(),
                                dailyMissionCompleted = true,
                                summaryText = "${atmosphere.label}: Shattered all $totalWaves crystal vaults ($brokenCount blocks)!",
                                completedStageNumber = stageSpec.stageNumber.toLong(),
                                playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                            )
                        )
                    }
                } else if (lives <= 0) {
                    if (savedCheckpointIndex > 0 && checkpointRevivesLeft > 0) {
                        pausedForCheckpoint = true
                    } else {
                        finished = true
                        onGameFinished(
                            GameSessionOutcome(
                                score = score,
                                coinsEarned = 0L,
                                victory = false,
                                nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                dailyMissionCompleted = false,
                                summaryText = "Out of lives on Wave ${currentWave + 1}/$totalWaves. Shattered $brokenCount blocks.",
                                completedStageNumber = 0L,
                                playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                            )
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GamingArenaBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${stageSpec.title} • ${atmosphere.label}", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                Text("Lives: $lives", style = MaterialTheme.typography.titleSmall.copy(color = atmosphere.accentColor, fontWeight = FontWeight.Bold))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Wave ${currentWave + 1}/$totalWaves • Blocks Left: ${bricks.size}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite))
                Text("CP $savedCheckpointIndex/${stageSpec.checkpointCount}", style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGold))
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(runKey) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (!pausedForCheckpoint) {
                            targetPaddleX = (targetPaddleX + dragAmount / size.width).coerceIn(paddleHalfWidth, 1f - paddleHalfWidth)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.trackSurface)), size = size)

                val bW = w / cols
                val bH = 0.068f * h
                bricks.forEach { b ->
                    val bx = b.col * bW + 5f
                    val by = 0.07f * h + b.row * (bH + 0.014f * h)
                    val bw = bW - 10f
                    val baseColor = when {
                        b.hp >= 4 -> Color(0xFF9C27B0)
                        b.hp == 3 -> CrimsonError
                        b.hp == 2 -> LuxuryGold
                        else -> atmosphere.accentColor
                    }
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(bx + 2f, by + 4f),
                        size = Size(bw, bH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PureWhite.copy(alpha = 0.35f), baseColor)),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = PureWhite.copy(alpha = 0.45f),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bH),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 2f)
                    )
                    if (b.hp < b.maxHp) {
                        drawLine(
                            color = ObsidianSurface,
                            start = Offset(bx + bw * 0.25f, by + 4f),
                            end = Offset(bx + bw * 0.65f, by + bH - 4f),
                            strokeWidth = 3f
                        )
                    }
                }

                sparks.forEach { sp ->
                    drawCircle(
                        color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                        radius = 7f * sp.life,
                        center = Offset(sp.x * w, sp.y * h)
                    )
                }

                trail.forEachIndexed { idx, pt ->
                    val frac = 1f - (idx / 7f)
                    drawCircle(
                        color = atmosphere.accentColor.copy(alpha = frac * 0.35f),
                        radius = 15f * frac,
                        center = Offset(pt.x * w, pt.y * h)
                    )
                }

                val px = visualPaddleX * w
                val py = 0.87f * h
                val pHalfPx = paddleHalfWidth * w
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(RoyalBlueDeep, RoyalBlue, atmosphere.accentColor, RoyalBlue, RoyalBlueDeep)),
                    topLeft = Offset(px - pHalfPx, py - 14f),
                    size = Size(pHalfPx * 2f, 28f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = LuxuryGoldBright,
                    topLeft = Offset(px - pHalfPx, py - 14f),
                    size = Size(pHalfPx * 2f, 28f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 3.5f)
                )
                drawCircle(color = LuxuryGoldBright.copy(alpha = 0.35f), radius = 24f, center = Offset(ballX * w, ballY * h))
                drawCircle(color = LuxuryGoldBright, radius = 15f, center = Offset(ballX * w, ballY * h))
                drawCircle(color = PureWhite, radius = 6f, center = Offset(ballX * w - 4f, ballY * h - 4f))
            }

            if (waveBanner != null) {
                Surface(
                    color = RoyalBlueDeep.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, LuxuryGoldBright),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                ) {
                    Text(
                        waveBanner ?: "",
                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (pausedForCheckpoint) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                        border = BorderStroke(1.5.dp, LuxuryGoldBright),
                        modifier = Modifier.fillMaxWidth(0.86f).padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(34.dp))
                            Text("CHECKPOINT $savedCheckpointIndex READY", style = MaterialTheme.typography.titleLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            Text("Retry Wave ${currentWave + 1}/$totalWaves with 2 lives.", style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan), textAlign = TextAlign.Center)
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    lives = 2
                                    ballX = 0.5f
                                    ballY = 0.76f
                                    trail.clear()
                                    vy = -abs(vy)
                                    bricks.clear()
                                    bricks.addAll(VaultAndBreakerGenerator.generateBreakerWave(stageSpec, currentWave, cols, rows))
                                    pausedForCheckpoint = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Resume Checkpoint $savedCheckpointIndex", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    pausedForCheckpoint = false
                                    finished = true
                                    onGameFinished(
                                        GameSessionOutcome(
                                            score = score,
                                            coinsEarned = 0L,
                                            victory = false,
                                            nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                            dailyMissionCompleted = false,
                                            summaryText = "Ended on Wave ${currentWave + 1}/$totalWaves.",
                                            completedStageNumber = 0L,
                                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("End Stage") }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { if (!pausedForCheckpoint) targetPaddleX = (targetPaddleX - 0.14f).coerceAtLeast(paddleHalfWidth) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("SLIDE LEFT", fontWeight = FontWeight.Bold) }

            Button(
                onClick = { if (!pausedForCheckpoint) targetPaddleX = (targetPaddleX + 0.14f).coerceAtMost(1f - paddleHalfWidth) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("SLIDE RIGHT", fontWeight = FontWeight.Bold) }
        }
    }
}
