package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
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
import com.example.util.AdMobManager
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal enum class FruitKind(val outerColor: Color, val innerColor: Color, val points: Long) {
    ROYAL_CITRUS(Color(0xFFFF8F00), Color(0xFFFFD54F), 15L),
    RUBY_POMEGRANATE(Color(0xFFD32F2F), Color(0xFFFF8A80), 20L),
    EMERALD_LIME(EmeraldSuccess, Color(0xFFA5D6A7), 15L),
    SAPPHIRE_BERRY(ElectricBlue, ElectricCyan, 25L),
    GOLDEN_DRAGON(LuxuryGold, PureWhite, 45L),
    BOMB(Color(0xFF1F1F2E), CrimsonError, 0L)
}

internal data class FruitWaveEvent(
    val progressAt: Float,
    val startX: Float,
    val vx: Float,
    val vy: Float,
    val kind: FruitKind
)

internal object FruitSliceLevelGenerator {
    fun generateStageSchedule(spec: StageSpec): List<FruitWaveEvent> {
        val rng = Random(spec.deterministicSeed)
        val events = mutableListOf<FruitWaveEvent>()
        val isSpecial = spec.tier == StageTier.SPECIAL_10
        val isBoss = spec.tier == StageTier.BOSS_100
        val diffNorm = ((spec.difficultyFactor - 0.90f) / 1.7f).coerceIn(0f, 1f)
        val stepSec = (1.18f - diffNorm * 0.36f).coerceIn(0.72f, 1.22f)
        val progressStep = (stepSec / spec.durationSec.coerceAtLeast(60)).coerceIn(0.0044f, 0.022f)
        val volleyPattern = (spec.stageNumber - 1) % 3

        var p = 0.02f
        var waveCounter = 0
        val standardFruits = listOf(
            FruitKind.ROYAL_CITRUS,
            FruitKind.RUBY_POMEGRANATE,
            FruitKind.EMERALD_LIME,
            FruitKind.SAPPHIRE_BERRY
        )
        while (p < 0.96f) {
            waveCounter++
            val nearCheckpoint = spec.checkpointFractions.any { cp -> abs(p - cp) < 0.022f }
            val burstCount = when {
                nearCheckpoint -> 2
                isBoss && waveCounter % 4 == 0 -> 4
                isSpecial && waveCounter % 5 == 0 -> 3
                spec.stageNumber >= 2 && waveCounter % 3 == 0 -> 3
                else -> if (rng.nextFloat() < 0.55f) 2 else 1
            }
            repeat(burstCount) { idx ->
                val bombChance = if (nearCheckpoint) 0f else (0.14f + diffNorm * 0.16f + if (spec.stageNumber >= 2) 0.04f else 0f).coerceAtMost(0.32f)
                val kind = when {
                    rng.nextFloat() < bombChance -> FruitKind.BOMB
                    nearCheckpoint || rng.nextFloat() < 0.15f -> FruitKind.GOLDEN_DRAGON
                    else -> standardFruits[(waveCounter + idx + rng.nextInt(4)) % standardFruits.size]
                }
                val startX = when (volleyPattern) {
                    1 -> if (idx % 2 == 0) 0.15f + rng.nextFloat() * 0.15f else 0.70f + rng.nextFloat() * 0.15f
                    2 -> 0.12f + (idx / burstCount.coerceAtLeast(1).toFloat()) * 0.72f
                    else -> 0.18f + rng.nextFloat() * 0.64f
                }
                val towardCenterVx = (0.5f - startX) * (0.52f + rng.nextFloat() * 0.52f)
                val vy = -(1.24f + diffNorm * 0.22f + rng.nextFloat() * 0.22f)
                events.add(FruitWaveEvent(p, startX, towardCenterVx, vy, kind))
            }
            p += progressStep * (0.88f + rng.nextFloat() * 0.24f)
        }
        return events.sortedBy { it.progressAt }
    }
}

private data class TossFruit(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radiusNorm: Float,
    val kind: FruitKind,
    var sliced: Boolean = false
)

private data class SplitHalf(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float = 1f
)

private enum class FruitMode { CLASSIC, BLITZ_SURVIVAL }

@Composable
fun FruitSliceGame(
    stageSpec: StageSpec,
    runKey: Int,
    rewardedAdsEnabled: Boolean,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val context = LocalContext.current
    val scenery = stageSpec.scenery
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, scenery)
    }
    val targetSlices = stageSpec.targetGoalValue
    val checkpoints = stageSpec.checkpointFractions
    val schedule = remember(stageSpec.deterministicSeed) {
        FruitSliceLevelGenerator.generateStageSchedule(stageSpec)
    }
    var mode by remember(runKey) { mutableStateOf(FruitMode.CLASSIC) }

    val fruits = remember(runKey) { mutableStateListOf<TossFruit>() }
    val halves = remember(runKey) { mutableStateListOf<SplitHalf>() }
    val trail = remember(runKey) { mutableStateListOf<Offset>() }

    var slicedCount by remember(runKey) { mutableIntStateOf(0) }
    var lives by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1 && stageSpec.tier == StageTier.STANDARD) 3 else 2) }
    var stageProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var swipeCombo by remember(runKey) { mutableIntStateOf(0) }
    var comboBanner by remember(runKey) { mutableStateOf("") }
    var rewardPerkUsed by remember(runKey) { mutableStateOf(false) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var elapsedSec by remember(runKey) { mutableFloatStateOf(0f) }

    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1) 2 else 1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }
    var nextEventIndex by remember(runKey) { mutableIntStateOf(0) }

    var canvasW by remember(runKey) { mutableFloatStateOf(900f) }
    var canvasH by remember(runKey) { mutableFloatStateOf(1200f) }

    LaunchedEffect(runKey, finished, pausedForCheckpoint) {
        if (elapsedSec == 0f) {
            fruits.clear()
            halves.clear()
            nextEventIndex = 0
        }
        var nextId = 1 + slicedCount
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
                stageProgress = (stageProgress + dt / stageSpec.durationSec.coerceAtLeast(60).toFloat()).coerceIn(0f, 1.01f)

                if (savedCheckpointIndex < checkpoints.size && stageProgress >= checkpoints[savedCheckpointIndex]) {
                    savedCheckpointIndex++
                    savedCheckpointProgress = checkpoints[savedCheckpointIndex - 1]
                    if (stageSpec.stageNumber == 1) {
                        lives = (lives + 1).coerceAtMost(3)
                        comboBanner = "CHECKPOINT $savedCheckpointIndex SAVED! (+1 Life)"
                    } else {
                        comboBanner = "CHECKPOINT $savedCheckpointIndex • ${atmosphere.label}"
                    }
                    score += 110L
                    onScoreChanged(score)
                }

                while (nextEventIndex < schedule.size && schedule[nextEventIndex].progressAt <= stageProgress) {
                    val ev = schedule[nextEventIndex]
                    fruits.add(
                        TossFruit(
                            id = nextId++,
                            x = ev.startX,
                            y = 1.04f,
                            vx = ev.vx,
                            vy = ev.vy,
                            radiusNorm = if (ev.kind == FruitKind.GOLDEN_DRAGON) 0.056f else 0.068f,
                            kind = ev.kind
                        )
                    )
                    nextEventIndex++
                }

                val toRemove = mutableListOf<TossFruit>()
                for (f in fruits) {
                    f.x += f.vx * dt
                    f.y += f.vy * dt
                    f.vy += 1.44f * dt
                    if (f.y > 1.15f && f.vy > 0f) {
                        if (!f.sliced && f.kind != FruitKind.BOMB && mode == FruitMode.CLASSIC) {
                            lives--
                        }
                        toRemove.add(f)
                    }
                }
                fruits.removeAll(toRemove)

                val expiredHalves = mutableListOf<SplitHalf>()
                for (h in halves) {
                    h.x += h.vx * dt
                    h.y += h.vy * dt
                    h.vy += 1.65f * dt
                    h.alpha = (h.alpha - 0.90f * dt).coerceAtLeast(0f)
                    if (h.alpha <= 0.02f || h.y > 1.2f) expiredHalves.add(h)
                }
                halves.removeAll(expiredHalves)

                if (trail.size > 16) {
                    trail.removeAt(0)
                }

            val allCheckpointsPassed = savedCheckpointIndex >= checkpoints.size
            if ((stageProgress >= 1.0f || (allCheckpointsPassed && slicedCount >= targetSlices)) && !finished) {
                val metQuota = slicedCount >= (targetSlices * 0.7f).toInt().coerceAtLeast(15)
                finished = true
                if (metQuota) {
                    val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                    onGameFinished(
                        GameSessionOutcome(
                            score = score + (lives.coerceAtLeast(0) * 80L) + 250L,
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = slicedCount >= targetSlices,
                            summaryText = "${scenery.name}: Sliced $slicedCount fruits across ${checkpoints.size} checkpoints!",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                } else {
                    onGameFinished(
                        GameSessionOutcome(
                            score = score,
                            coinsEarned = 0L,
                            victory = false,
                            nextUnlockedStage = stageSpec.stageNumber.toLong(),
                            dailyMissionCompleted = false,
                            summaryText = "Sliced $slicedCount fruits — need ${(targetSlices * 0.7f).toInt()} to clear stage!",
                            completedStageNumber = 0L,
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                }
            } else if (lives <= 0 && !finished) {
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
                            dailyMissionCompleted = slicedCount >= 20,
                            summaryText = "Sliced $slicedCount / $targetSlices fruits. Watch out for bombs!",
                            completedStageNumber = 0L,
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                }
            }
        }
    }
    }

    fun sliceAtPoint(pos: Offset) {
        if (finished || pausedForCheckpoint) return
        val nx = pos.x / canvasW.coerceAtLeast(1f)
        val ny = pos.y / canvasH.coerceAtLeast(1f)
        val iterator = fruits.listIterator()
        while (iterator.hasNext()) {
            val f = iterator.next()
            if (f.sliced) continue
            if (hypot(nx - f.x, ny - f.y) <= f.radiusNorm * 1.45f) {
                f.sliced = true
                iterator.remove()
                if (f.kind == FruitKind.BOMB) {
                    swipeCombo = 0
                    comboBanner = "BOMB HIT!"
                    if (mode == FruitMode.CLASSIC) {
                        lives = 0
                    } else {
                        lives = (lives - 1).coerceAtLeast(0)
                        score = (score - 60L).coerceAtLeast(0L)
                        onScoreChanged(score)
                    }
                } else {
                    slicedCount++
                    swipeCombo++
                    val comboBonus = if (swipeCombo >= 2) swipeCombo * 12L else 0L
                    if (swipeCombo >= 3) comboBanner = "${swipeCombo}x BLADE COMBO!"
                    score += f.kind.points + comboBonus
                    onScoreChanged(score)
                    halves.add(SplitHalf(f.x, f.y, f.vx - 0.35f, f.vy - 0.12f, f.kind.innerColor))
                    halves.add(SplitHalf(f.x, f.y, f.vx + 0.35f, f.vy - 0.12f, f.kind.outerColor))
                }
            }
        }
    }

    val remainingSec = ((1f - stageProgress.coerceIn(0f, 1f)) * stageSpec.durationSec).toInt().coerceAtLeast(0)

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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stageSpec.title} • ${atmosphere.label}",
                    style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "♥".repeat(lives.coerceAtLeast(0)) + " • ${remainingSec}s",
                    style = MaterialTheme.typography.titleSmall.copy(color = atmosphere.accentColor, fontWeight = FontWeight.Bold)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sliced: $slicedCount / $targetSlices • CP $savedCheckpointIndex/${checkpoints.size}",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite)
                )
                if (comboBanner.isNotBlank()) {
                    Text(
                        text = comboBanner,
                        style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
                    )
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackY = size.height / 2f
                drawLine(RoyalBlueDeep, Offset(0f, trackY), Offset(size.width, trackY), strokeWidth = 8f)
                drawLine(scenery.accentColor, Offset(0f, trackY), Offset(size.width * stageProgress.coerceIn(0f, 1f), trackY), strokeWidth = 8f)
                checkpoints.forEach { cp ->
                    val cx = size.width * cp
                    val reached = stageProgress >= cp
                    drawCircle(
                        color = if (reached) LuxuryGoldBright else ObsidianSurface,
                        radius = 7f,
                        center = Offset(cx, trackY)
                    )
                    drawCircle(
                        color = if (reached) EmeraldSuccess else scenery.accentColor,
                        radius = 7f,
                        center = Offset(cx, trackY),
                        style = Stroke(width = 2f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == FruitMode.CLASSIC,
                    onClick = { mode = FruitMode.CLASSIC },
                    label = { Text("Classic Blade") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = PureWhite,
                        labelColor = PureWhite.copy(alpha = 0.7f)
                    )
                )
                FilterChip(
                    selected = mode == FruitMode.BLITZ_SURVIVAL,
                    onClick = { mode = FruitMode.BLITZ_SURVIVAL },
                    label = { Text("Blitz Mode") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = PureWhite,
                        labelColor = PureWhite.copy(alpha = 0.7f)
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(runKey) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (pausedForCheckpoint) return@detectDragGestures
                                canvasW = size.width.toFloat()
                                canvasH = size.height.toFloat()
                                swipeCombo = 0
                                trail.clear()
                                trail.add(start)
                                sliceAtPoint(start)
                            },
                            onDrag = { change, _ ->
                                if (pausedForCheckpoint) return@detectDragGestures
                                canvasW = size.width.toFloat()
                                canvasH = size.height.toFloat()
                                trail.add(change.position)
                                sliceAtPoint(change.position)
                            },
                            onDragEnd = {
                                trail.clear()
                                swipeCombo = 0
                            }
                        )
                    }
            ) {
                canvasW = size.width
                canvasH = size.height
                val w = size.width
                val h = size.height

                drawRect(brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.trackSurface)), size = size)

                // Subtle Luxury Dojo Grid / Shoji Lattice
                for (g in 1..4) {
                    val gy = h * (g / 5f)
                    drawLine(
                        color = atmosphere.horizonColor.copy(alpha = 0.08f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 2f
                    )
                }

                halves.forEach { half ->
                    val r = w * 0.046f
                    drawArc(
                        color = half.color.copy(alpha = half.alpha),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(half.x * w - r, half.y * h - r),
                        size = Size(r * 2f, r * 2f)
                    )
                }

                fruits.forEach { f ->
                    val cx = f.x * w
                    val cy = f.y * h
                    val r = f.radiusNorm * w
                    if (f.kind == FruitKind.BOMB) {
                        drawCircle(color = CrimsonError.copy(alpha = 0.25f), radius = r * 1.35f, center = Offset(cx, cy))
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFF424256), Color(0xFF14141F))),
                            radius = r,
                            center = Offset(cx, cy)
                        )
                        drawCircle(color = CrimsonError, radius = r * 0.26f, center = Offset(cx, cy))
                        drawLine(
                            color = LuxuryGoldBright,
                            start = Offset(cx, cy - r * 0.75f),
                            end = Offset(cx + r * 0.45f, cy - r * 1.25f),
                            strokeWidth = 5f
                        )
                        val sparkR = 5f + abs(sin(elapsedSec * 16f + f.id)) * 4f
                        drawCircle(Color(0xFFFFEA00), radius = sparkR, center = Offset(cx + r * 0.45f, cy - r * 1.25f))
                    } else {
                        drawCircle(color = f.kind.outerColor.copy(alpha = 0.24f), radius = r * 1.26f, center = Offset(cx, cy))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(f.kind.innerColor, f.kind.outerColor),
                                center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                                radius = r * 1.2f
                            ),
                            radius = r,
                            center = Offset(cx, cy)
                        )
                        // Specular gloss highlight & leaf crown
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.55f),
                            radius = r * 0.24f,
                            center = Offset(cx - r * 0.34f, cy - r * 0.34f)
                        )
                    }
                }

                // Dual-layer glowing katana blade trail
                for (i in 1 until trail.size) {
                    val frac = i.toFloat() / trail.size
                    drawLine(
                        color = atmosphere.accentColor.copy(alpha = 0.48f),
                        start = trail[i - 1],
                        end = trail[i],
                        strokeWidth = frac * 24f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = PureWhite,
                        start = trail[i - 1],
                        end = trail[i],
                        strokeWidth = frac * 9f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Text(
                text = "SWIPE ACROSS FRUITS • AVOID BOMBS",
                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )

            if (rewardedAdsEnabled && !rewardPerkUsed && lives <= 1 && !pausedForCheckpoint) {
                Surface(
                    onClick = {
                        AdMobManager.showRewardedInGamePerk(
                            context = context,
                            enabled = true,
                            onInGamePerkGranted = {
                                rewardPerkUsed = true
                                lives = (lives + 1).coerceAtMost(3)
                            }
                        )
                    },
                    color = RoyalBlue,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, LuxuryGold),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Watch Ad: +1 Life",
                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(34.dp))
                            Text(
                                text = "CHECKPOINT $savedCheckpointIndex READY",
                                style = MaterialTheme.typography.titleLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Resume from ${(savedCheckpointProgress * 100).toInt()}% with 2 lives ($checkpointRevivesLeft revives left).",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    lives = 2
                                    fruits.clear()
                                    stageProgress = savedCheckpointProgress
                                    nextEventIndex = schedule.indexOfFirst { it.progressAt > savedCheckpointProgress }
                                        .let { if (it < 0) schedule.size else it }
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
                                            summaryText = "Sliced $slicedCount fruits before ending run.",
                                            completedStageNumber = 0L,
                                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("End Stage")
                            }
                        }
                    }
                }
            }
        }
    }
}
