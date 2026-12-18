package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.example.data.model.ArcadeGameId
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
import com.example.data.model.StageWeather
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class SkyRunnerSkin(val label: String, val primary: Color, val visor: Color) {
    ROYAL("Royal Gold", LuxuryGold, RoyalBlueDeep),
    PHANTOM("Electric", ElectricCyan, RoyalBlue),
    FALCON("Sapphire", ElectricBlue, LuxuryGold),
    EMERALD("Emerald", EmeraldSuccess, PureWhite)
}

internal enum class SkyRunnerEntityKind {
    HURDLE_LOW,      // Jump over
    LASER_HIGH,      // Slide under
    PILLAR_FULL,     // Switch lane
    ESSENCE_ORB,     // Score pickup (not a Deer Coin)
    SHIELD_POWERUP,  // Grants 1 shield hit
    MAGNET_POWERUP   // Auto-collects nearby essence orbs for 8s
}

internal data class DeerRunWaveEvent(
    val progressAt: Float,
    val lane: Int,
    val kind: SkyRunnerEntityKind
)

internal object DeerRunLevelGenerator {
    /**
     * Generates the complete deterministic sequence of hazards, power-ups, and score orbs
     * for [spec] across normalized stage progress [0f..1f].
     * Same game + stageNumber always produces the exact same layout for every player.
     */
    fun generateStageSchedule(spec: StageSpec): List<DeerRunWaveEvent> {
        val rng = Random(spec.deterministicSeed)
        val events = mutableListOf<DeerRunWaveEvent>()
        val isSpecial = spec.tier == StageTier.SPECIAL_10
        val isBoss = spec.tier == StageTier.BOSS_100
        val diffNorm = ((spec.difficultyFactor - 0.90f) / 1.7f).coerceIn(0f, 1f)

        // Tightens smoothly across Stage 1 -> 2 -> 3 -> 1000
        val baseIntervalSec = (0.94f - diffNorm * 0.30f - if (isBoss) 0.10f else if (isSpecial) 0.06f else 0f)
            .coerceIn(0.52f, 0.96f)
        val progressStep = (baseIntervalSec / spec.durationSec.coerceAtLeast(60)).coerceIn(0.0034f, 0.017f)

        var p = 0.03f
        var waveCounter = 0
        while (p < 0.965f) {
            waveCounter++
            val nearCheckpoint = spec.checkpointFractions.any { cp -> abs(p - cp) < 0.024f }
            if (nearCheckpoint) {
                events.add(
                    DeerRunWaveEvent(
                        progressAt = p,
                        lane = 1,
                        kind = if (waveCounter % 2 == 0) SkyRunnerEntityKind.ESSENCE_ORB else SkyRunnerEntityKind.SHIELD_POWERUP
                    )
                )
                p += progressStep * 1.15f
                continue
            }

            val lane = rng.nextInt(3)
            val roll = rng.nextFloat()
            val stageTwins = (spec.stageNumber >= 2 && waveCounter % 5 == 0)
            val triggerTwinFormation = (isBoss && waveCounter % 3 == 0) ||
                (isSpecial && waveCounter % 4 == 0) ||
                stageTwins ||
                (diffNorm > 0.25f && waveCounter % 7 == 0)

            if (triggerTwinFormation) {
                val safeLane = lane
                val altKind = if (waveCounter % 2 == 0) SkyRunnerEntityKind.HURDLE_LOW else SkyRunnerEntityKind.LASER_HIGH
                for (l in 0..2) {
                    if (l == safeLane) {
                        events.add(DeerRunWaveEvent(p, l, SkyRunnerEntityKind.ESSENCE_ORB))
                    } else {
                        events.add(DeerRunWaveEvent(p, l, if (l == (safeLane + 1) % 3) SkyRunnerEntityKind.PILLAR_FULL else altKind))
                    }
                }
            } else {
                val pillarChance = 0.18f + diffNorm * 0.16f
                val hazardThreshold = 0.58f + diffNorm * 0.18f
                val kind = when {
                    roll < 0.24f -> SkyRunnerEntityKind.ESSENCE_ORB
                    roll < 0.28f -> SkyRunnerEntityKind.SHIELD_POWERUP
                    roll < 0.31f -> SkyRunnerEntityKind.MAGNET_POWERUP
                    roll < 0.31f + pillarChance -> SkyRunnerEntityKind.PILLAR_FULL
                    roll < hazardThreshold -> SkyRunnerEntityKind.HURDLE_LOW
                    else -> SkyRunnerEntityKind.LASER_HIGH
                }
                events.add(DeerRunWaveEvent(progressAt = p, lane = lane, kind = kind))
            }

            val jitter = 0.84f + rng.nextFloat() * 0.28f
            p += progressStep * jitter
        }
        return events.sortedBy { it.progressAt }
    }
}

private data class SkyRunnerEntity(
    var lane: Int,
    var yNorm: Float, // -0.05f (horizon) .. 1.05f (past bottom)
    val kind: SkyRunnerEntityKind
)

@Composable
fun EndlessRunnerGame(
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
    val targetMeters = stageSpec.targetGoalValue.toFloat().coerceAtLeast(300f)
    val checkpoints = stageSpec.checkpointFractions
    val schedule = remember(stageSpec.game.id, stageSpec.stageNumber, stageSpec.deterministicSeed) {
        DeerRunLevelGenerator.generateStageSchedule(stageSpec)
    }

    var selectedSkin by remember { mutableStateOf(SkyRunnerSkin.ROYAL) }
    var playerLane by remember(runKey) { mutableIntStateOf(1) }
    var visualLane by remember(runKey) { mutableFloatStateOf(1f) }
    var jumpTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var slideTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var shieldActive by remember(runKey) { mutableStateOf(false) }
    var magnetTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var invulnTimer by remember(runKey) { mutableFloatStateOf(0f) }

    var stageProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var collectedOrbs by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var lives by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1 && stageSpec.tier == StageTier.STANDARD) 3 else 2) }
    var rewardPerkUsed by remember(runKey) { mutableStateOf(false) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var elapsedSec by remember(runKey) { mutableFloatStateOf(0f) }
    var trackScroll by remember(runKey) { mutableFloatStateOf(0f) }

    // Real Checkpoint state
    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1) 2 else 1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }
    var checkpointBannerText by remember(runKey) { mutableStateOf<String?>(null) }
    var checkpointBannerTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var nextEventIndex by remember(runKey) { mutableIntStateOf(0) }

    val entities = remember(runKey) { mutableStateListOf<SkyRunnerEntity>() }

    LaunchedEffect(runKey, finished, pausedForCheckpoint) {
        if (elapsedSec == 0f) {
            entities.clear()
            nextEventIndex = 0
        }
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
                visualLane += (playerLane - visualLane) * (dt * 16f).coerceAtMost(1f)
                if (jumpTimer > 0f) jumpTimer = (jumpTimer - dt).coerceAtLeast(0f)
                if (slideTimer > 0f) slideTimer = (slideTimer - dt).coerceAtLeast(0f)
                if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
                if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
                if (checkpointBannerTimer > 0f) {
                    checkpointBannerTimer = (checkpointBannerTimer - dt).coerceAtLeast(0f)
                    if (checkpointBannerTimer <= 0f) checkpointBannerText = null
                }

                stageProgress = (stageProgress + dt / stageSpec.durationSec.coerceAtLeast(60).toFloat()).coerceIn(0f, 1.01f)
                val entityFallSpeed = (0.62f + stageSpec.difficultyFactor * 0.21f).coerceIn(0.62f, 1.24f)
                trackScroll = (trackScroll + entityFallSpeed * dt * 2.8f) % 1f

                // Check checkpoint crossing
                if (savedCheckpointIndex < checkpoints.size && stageProgress >= checkpoints[savedCheckpointIndex]) {
                    savedCheckpointIndex += 1
                    savedCheckpointProgress = checkpoints[savedCheckpointIndex - 1]
                    checkpointBannerText = "CHECKPOINT $savedCheckpointIndex • ${atmosphere.label}"
                    checkpointBannerTimer = 2.4f
                    invulnTimer = maxOf(invulnTimer, 1.1f)
                    score += 100L
                    onScoreChanged(score)
                }

                // Spawn deterministic scheduled entities matching current stageProgress
                while (nextEventIndex < schedule.size && schedule[nextEventIndex].progressAt <= stageProgress) {
                    val ev = schedule[nextEventIndex]
                    entities.add(SkyRunnerEntity(lane = ev.lane, yNorm = -0.05f, kind = ev.kind))
                    nextEventIndex++
                }

                val toRemove = mutableListOf<SkyRunnerEntity>()
                for (obj in entities) {
                    obj.yNorm += entityFallSpeed * dt
                    if (magnetTimer > 0f && obj.kind == SkyRunnerEntityKind.ESSENCE_ORB && obj.yNorm > 0.40f) {
                        obj.lane = playerLane
                    }
                    if (obj.yNorm in 0.72f..0.85f && obj.lane == playerLane) {
                        when (obj.kind) {
                            SkyRunnerEntityKind.ESSENCE_ORB -> {
                                collectedOrbs++
                                score += 35L
                                onScoreChanged(score)
                                toRemove.add(obj)
                            }
                            SkyRunnerEntityKind.SHIELD_POWERUP -> {
                                shieldActive = true
                                score += 45L
                                onScoreChanged(score)
                                toRemove.add(obj)
                            }
                            SkyRunnerEntityKind.MAGNET_POWERUP -> {
                                magnetTimer = 8f
                                score += 45L
                                onScoreChanged(score)
                                toRemove.add(obj)
                            }
                            SkyRunnerEntityKind.HURDLE_LOW -> {
                                if (jumpTimer <= 0.02f) {
                                    if (invulnTimer <= 0f) {
                                        if (shieldActive) shieldActive = false else lives--
                                    }
                                    toRemove.add(obj)
                                }
                            }
                            SkyRunnerEntityKind.LASER_HIGH -> {
                                if (slideTimer <= 0.02f) {
                                    if (invulnTimer <= 0f) {
                                        if (shieldActive) shieldActive = false else lives--
                                    }
                                    toRemove.add(obj)
                                }
                            }
                            SkyRunnerEntityKind.PILLAR_FULL -> {
                                if (invulnTimer <= 0f) {
                                    if (shieldActive) shieldActive = false else lives--
                                }
                                toRemove.add(obj)
                            }
                        }
                    } else if (obj.yNorm > 1.05f) {
                        score += 8L
                        onScoreChanged(score)
                        toRemove.add(obj)
                    }
                }
                entities.removeAll(toRemove)

                if (stageProgress >= 1.0f && !finished) {
                    finished = true
                    val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                    val finalMeters = targetMeters.toInt()
                    onGameFinished(
                        GameSessionOutcome(
                            score = score + (collectedOrbs * 25L) + 300L,
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = collectedOrbs >= stageSpec.secondaryLimitValue,
                            summaryText = "${scenery.name}: Cleared Stage ${stageSpec.stageNumber} ($finalMeters m, ${elapsedSec.toInt()}s)!",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                } else if (lives <= 0 && !finished) {
                    if (savedCheckpointIndex > 0 && checkpointRevivesLeft > 0) {
                        pausedForCheckpoint = true
                    } else {
                        finished = true
                        val coveredM = (stageProgress * targetMeters).toInt()
                        onGameFinished(
                            GameSessionOutcome(
                                score = score,
                                coinsEarned = 0L,
                                victory = false,
                                nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                dailyMissionCompleted = false,
                                summaryText = "Crashed at ${coveredM}m / ${targetMeters.toInt()}m in ${scenery.name}. Reach checkpoints & master Jump/Slide!",
                                completedStageNumber = 0L,
                                playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                            )
                        )
                    }
                }
            }
        }
    }

    val currentMeters = (stageProgress.coerceIn(0f, 1f) * targetMeters).toInt()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stageSpec.title} • ${atmosphere.label}",
                        style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Time: ${remainingSec}s • ${atmosphere.twistLabel} • CP $savedCheckpointIndex/${checkpoints.size}",
                        style = MaterialTheme.typography.labelSmall.copy(color = atmosphere.accentColor)
                    )
                }
                Text(
                    text = "♥".repeat(lives.coerceAtLeast(0)) + (if (shieldActive) " 🛡" else "") + (if (magnetTimer > 0f) " 🧲" else ""),
                    style = MaterialTheme.typography.titleSmall.copy(color = ElectricCyan)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${currentMeters}m / ${targetMeters.toInt()}m (${(stageProgress.coerceIn(0f, 1f) * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Essence Orbs: $collectedOrbs • Stage +1 Coin",
                    style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGold)
                )
            }
            // Checkpoint progress track
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackY = size.height / 2f
                drawLine(
                    color = RoyalBlueDeep,
                    start = Offset(0f, trackY),
                    end = Offset(size.width, trackY),
                    strokeWidth = 8f
                )
                drawLine(
                    color = scenery.accentColor,
                    start = Offset(0f, trackY),
                    end = Offset(size.width * stageProgress.coerceIn(0f, 1f), trackY),
                    strokeWidth = 8f
                )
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SkyRunnerSkin.entries.forEach { skin ->
                    FilterChip(
                        selected = selectedSkin == skin,
                        onClick = { selectedSkin = skin },
                        label = { Text(skin.label.split(" ").first(), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                            labelColor = PureWhite.copy(alpha = 0.7f)
                        )
                    )
                }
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
                        var totalX = 0f
                        var totalY = 0f
                        var handled = false
                        detectDragGestures(
                            onDragStart = {
                                totalX = 0f
                                totalY = 0f
                                handled = false
                            },
                            onDrag = { _, drag ->
                                if (pausedForCheckpoint) return@detectDragGestures
                                totalX += drag.x
                                totalY += drag.y
                                if (!handled && (abs(totalX) > 36f || abs(totalY) > 36f)) {
                                    handled = true
                                    if (abs(totalX) > abs(totalY)) {
                                        if (totalX < 0f) playerLane = (playerLane - 1).coerceAtLeast(0)
                                        else playerLane = (playerLane + 1).coerceAtMost(2)
                                    } else {
                                        if (totalY < 0f) {
                                            jumpTimer = 0.65f
                                            slideTimer = 0f
                                        } else {
                                            slideTimer = 0.65f
                                            jumpTimer = 0f
                                        }
                                    }
                                }
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.22f
                val vanishX = w * 0.5f
                val topHalfW = w * 0.14f
                val botHalfW = w * 0.48f

                fun roadHalfW(yNorm: Float): Float {
                    val p = ((yNorm - 0.22f) / 0.78f).coerceIn(0f, 1.15f)
                    val persp = p * p * 0.45f + p * 0.55f
                    return topHalfW + (botHalfW - topHalfW) * persp
                }

                fun laneCenterX(laneF: Float, yNorm: Float): Float {
                    val hw = roadHalfW(yNorm)
                    return vanishX + (laneF - 1f) * (hw * 0.62f)
                }

                // Per-stage Atmosphere Sky & Glowing Celestial Crest
                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.skyBottom)),
                    size = Size(w, horizonY + 14f)
                )
                drawCircle(
                    color = atmosphere.horizonColor.copy(alpha = 0.22f),
                    radius = w * 0.12f,
                    center = Offset(w * 0.76f, horizonY * 0.48f)
                )
                drawCircle(
                    color = atmosphere.horizonColor.copy(alpha = 0.78f),
                    radius = w * 0.055f,
                    center = Offset(w * 0.76f, horizonY * 0.48f)
                )

                val ridgePath = Path().apply {
                    moveTo(0f, horizonY)
                    lineTo(w * 0.18f, horizonY * 0.54f)
                    lineTo(w * 0.36f, horizonY * 0.84f)
                    lineTo(w * 0.58f, horizonY * 0.42f)
                    lineTo(w * 0.78f, horizonY * 0.80f)
                    lineTo(w, horizonY * 0.58f)
                    lineTo(w, horizonY)
                    close()
                }
                drawPath(ridgePath, color = atmosphere.horizonColor.copy(alpha = 0.24f))

                // Distant Void Sides & 3D Perspective Runway
                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.trackSurface, GamingArenaBg)),
                    topLeft = Offset(0f, horizonY),
                    size = Size(w, h - horizonY)
                )
                val runwayPath = Path().apply {
                    moveTo(vanishX - topHalfW, horizonY)
                    lineTo(vanishX + topHalfW, horizonY)
                    lineTo(vanishX + botHalfW, h)
                    lineTo(vanishX - botHalfW, h)
                    close()
                }
                drawPath(
                    runwayPath,
                    brush = Brush.verticalGradient(listOf(RoyalBlueDeep, atmosphere.trackSurface))
                )
                // Glowing neon runway outer rails
                drawLine(atmosphere.accentColor, Offset(vanishX - topHalfW, horizonY), Offset(vanishX - botHalfW, h), strokeWidth = 5f)
                drawLine(atmosphere.accentColor, Offset(vanishX + topHalfW, horizonY), Offset(vanishX + botHalfW, h), strokeWidth = 5f)
                drawLine(atmosphere.horizonColor.copy(alpha = 0.85f), Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 3f)

                // Perspective scrolling lane dividers & speed chevrons
                for (seg in 0..9) {
                    val y0N = 0.22f + (((seg + trackScroll) % 10f) / 10f) * 0.78f
                    val y1N = (y0N + 0.045f).coerceAtMost(1f)
                    val hw0 = roadHalfW(y0N)
                    val hw1 = roadHalfW(y1N)
                    for (div in listOf(-0.31f, 0.31f)) {
                        drawLine(
                            color = atmosphere.accentColor.copy(alpha = 0.55f),
                            start = Offset(vanishX + hw0 * div, y0N * h),
                            end = Offset(vanishX + hw1 * div, y1N * h),
                            strokeWidth = 3.5f
                        )
                    }
                }

                // Weather particle streaks for Rain/Storm stages
                if (atmosphere.weather == StageWeather.EMERALD_RAIN ||
                    atmosphere.weather == StageWeather.CRIMSON_STORM ||
                    atmosphere.weather == StageWeather.AURORA_FROST
                ) {
                    for (pIdx in 0..20) {
                        val rx = ((pIdx * 67f + elapsedSec * 160f) % w)
                        val ry = ((pIdx * 91f + elapsedSec * 520f) % h)
                        drawLine(
                            color = atmosphere.accentColor.copy(alpha = 0.32f),
                            start = Offset(rx, ry),
                            end = Offset(rx - 6f, ry + 18f),
                            strokeWidth = 2f
                        )
                    }
                }

                // Perspective Obstacles & Collectibles
                entities.sortedBy { it.yNorm }.forEach { obj ->
                    val yClamped = obj.yNorm.coerceAtLeast(0.22f)
                    val scale = ((yClamped - 0.16f) / 0.84f).coerceIn(0.22f, 1.15f)
                    val cx = laneCenterX(obj.lane.toFloat(), yClamped)
                    val cy = yClamped * h
                    val laneSpan = roadHalfW(yClamped) * 0.52f

                    when (obj.kind) {
                        SkyRunnerEntityKind.ESSENCE_ORB -> {
                            drawCircle(color = LuxuryGold.copy(alpha = 0.30f), radius = 28f * scale, center = Offset(cx, cy))
                            drawCircle(
                                brush = Brush.radialGradient(listOf(PureWhite, LuxuryGoldBright, LuxuryGold)),
                                radius = 16f * scale,
                                center = Offset(cx, cy)
                            )
                        }
                        SkyRunnerEntityKind.SHIELD_POWERUP -> {
                            drawCircle(color = ElectricCyan.copy(alpha = 0.32f), radius = 28f * scale, center = Offset(cx, cy))
                            drawCircle(color = ElectricCyan, radius = 18f * scale, center = Offset(cx, cy), style = Stroke(width = 4f * scale))
                            drawCircle(color = RoyalBlueDeep, radius = 10f * scale, center = Offset(cx, cy))
                        }
                        SkyRunnerEntityKind.MAGNET_POWERUP -> {
                            drawCircle(color = EmeraldSuccess.copy(alpha = 0.32f), radius = 26f * scale, center = Offset(cx, cy))
                            drawCircle(color = EmeraldSuccess, radius = 16f * scale, center = Offset(cx, cy))
                        }
                        SkyRunnerEntityKind.HURDLE_LOW -> {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(Color(0xFFFF6D00), LuxuryGoldBright, Color(0xFFFF6D00))),
                                topLeft = Offset(cx - laneSpan * 0.85f, cy - 14f * scale),
                                size = Size(laneSpan * 1.7f, 22f * scale),
                                cornerRadius = CornerRadius(8f * scale, 8f * scale)
                            )
                        }
                        SkyRunnerEntityKind.LASER_HIGH -> {
                            drawRoundRect(
                                color = CrimsonError.copy(alpha = 0.35f),
                                topLeft = Offset(cx - laneSpan * 0.95f, cy - 36f * scale),
                                size = Size(laneSpan * 1.9f, 22f * scale),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            drawRoundRect(
                                color = Color(0xFFFF5252),
                                topLeft = Offset(cx - laneSpan * 0.9f, cy - 31f * scale),
                                size = Size(laneSpan * 1.8f, 12f * scale),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        SkyRunnerEntityKind.PILLAR_FULL -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(Color(0xFFD32F2F), Color(0xFF4A0A12))),
                                topLeft = Offset(cx - laneSpan * 0.65f, cy - 52f * scale),
                                size = Size(laneSpan * 1.3f, 68f * scale),
                                cornerRadius = CornerRadius(10f * scale, 10f * scale)
                            )
                            drawRoundRect(
                                color = LuxuryGold.copy(alpha = 0.7f),
                                topLeft = Offset(cx - laneSpan * 0.65f, cy - 52f * scale),
                                size = Size(laneSpan * 1.3f, 68f * scale),
                                cornerRadius = CornerRadius(10f * scale, 10f * scale),
                                style = Stroke(width = 2.5f * scale)
                            )
                        }
                    }
                }

                // Draw Smooth 60fps Runner Character with parabolic jump & stride
                val px = laneCenterX(visualLane, 0.79f)
                val groundY = h * 0.79f
                val jumpPhase = if (jumpTimer > 0f) sin((jumpTimer / 0.68f) * PI).toFloat() else 0f
                val py = groundY - jumpPhase * 68f
                val bodyH = if (slideTimer > 0f) 24f else 52f
                val bodyW = if (slideTimer > 0f) 54f else 44f

                // Ground Shadow
                val shScale = (1f - jumpPhase * 0.45f).coerceIn(0.45f, 1f)
                drawOval(
                    color = Color.Black.copy(alpha = 0.42f * shScale),
                    topLeft = Offset(px - 26f * shScale, groundY + 18f),
                    size = Size(52f * shScale, 14f * shScale)
                )

                if (shieldActive || invulnTimer > 0f) {
                    drawCircle(
                        color = if (invulnTimer > 0f) LuxuryGoldBright.copy(alpha = 0.34f) else ElectricCyan.copy(alpha = 0.30f),
                        radius = 48f,
                        center = Offset(px, py)
                    )
                }
                if (stageSpec.game == ArcadeGameId.DEER_RUNNER && slideTimer <= 0.02f) {
                    val antlerTopY = py - bodyH / 2f - 20f
                    drawLine(LuxuryGoldBright, Offset(px - 8f, py - bodyH / 2f), Offset(px - 19f, antlerTopY), strokeWidth = 4.5f)
                    drawLine(LuxuryGoldBright, Offset(px + 8f, py - bodyH / 2f), Offset(px + 19f, antlerTopY), strokeWidth = 4.5f)
                    drawLine(LuxuryGoldBright, Offset(px - 13f, py - bodyH / 2f - 9f), Offset(px - 25f, antlerTopY + 5f), strokeWidth = 3f)
                    drawLine(LuxuryGoldBright, Offset(px + 13f, py - bodyH / 2f - 9f), Offset(px + 25f, antlerTopY + 5f), strokeWidth = 3f)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(selectedSkin.primary, selectedSkin.visor)),
                    topLeft = Offset(px - bodyW / 2f, py - bodyH / 2f),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawCircle(color = PureWhite.copy(alpha = 0.9f), radius = 8f, center = Offset(px, py - bodyH * 0.16f))
            }

            if (checkpointBannerText != null) {
                Surface(
                    color = RoyalBlueDeep.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, LuxuryGoldBright),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = checkpointBannerText ?: "",
                            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (rewardedAdsEnabled && !rewardPerkUsed && lives == 1 && !pausedForCheckpoint) {
                Surface(
                    onClick = {
                        AdMobManager.showRewardedInGamePerk(
                            context = context,
                            enabled = true,
                            onInGamePerkGranted = {
                                rewardPerkUsed = true
                                lives++
                                shieldActive = true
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
                        text = "Watch Ad: +1 Life & Shield",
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
                                text = "Resume from ${(savedCheckpointProgress * 100).toInt()}% with 2 lives & shield ($checkpointRevivesLeft checkpoint revives left).",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    lives = 2
                                    invulnTimer = 2.6f
                                    shieldActive = true
                                    stageProgress = savedCheckpointProgress
                                    entities.clear()
                                    nextEventIndex = schedule.indexOfFirst { it.progressAt > savedCheckpointProgress }
                                        .let { if (it < 0) schedule.size else it }
                                    pausedForCheckpoint = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("runner_checkpoint_resume_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Resume from Checkpoint $savedCheckpointIndex", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    pausedForCheckpoint = false
                                    finished = true
                                    val coveredM = (stageProgress * targetMeters).toInt()
                                    onGameFinished(
                                        GameSessionOutcome(
                                            score = score,
                                            coinsEarned = 0L,
                                            victory = false,
                                            nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                            dailyMissionCompleted = false,
                                            summaryText = "Run ended at ${coveredM}m / ${targetMeters.toInt()}m.",
                                            completedStageNumber = 0L,
                                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("End Run")
                            }
                        }
                    }
                }
            }
        }

        // 4 Controls: Left | Jump | Slide | Right (minimum 48.dp height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { if (!pausedForCheckpoint) playerLane = (playerLane - 1).coerceAtLeast(0) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("◀ LEFT") }
            Button(
                onClick = {
                    if (!pausedForCheckpoint) {
                        jumpTimer = 0.68f
                        slideTimer = 0f
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("runner_jump_button")
            ) { Text("JUMP ▲", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = {
                    if (!pausedForCheckpoint) {
                        slideTimer = 0.68f
                        jumpTimer = 0f
                    }
                },
                border = BorderStroke(1.dp, LuxuryGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("SLIDE ▼") }
            Button(
                onClick = { if (!pausedForCheckpoint) playerLane = (playerLane + 1).coerceAtMost(2) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("RIGHT ▶") }
        }
    }
}
