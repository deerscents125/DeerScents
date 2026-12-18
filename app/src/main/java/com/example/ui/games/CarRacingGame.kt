package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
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
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal data class CarCurveSegment(
    val progressStart: Float,
    val curvature: Float
)

internal object CarRacingLevelGenerator {
    fun generateTrackCurves(spec: StageSpec): List<CarCurveSegment> {
        val rng = Random(spec.deterministicSeed)
        val count = 16 + (spec.durationSec / 15)
        val amp = (0.22f + (spec.difficultyFactor - 0.78f) * 0.14f).coerceIn(0.20f, 0.52f)
        return List(count) { i ->
            val p = i.toFloat() / count.toFloat()
            val c = when {
                i == 0 -> 0f
                spec.tier == StageTier.SPECIAL_10 && i % 2 == 0 -> (if (i % 4 == 0) 1f else -1f) * amp * 1.15f
                spec.tier == StageTier.BOSS_100 && i % 3 == 0 -> (if (i % 2 == 0) 1f else -1f) * amp * 1.25f
                else -> (rng.nextFloat() * 2f - 1f) * amp
            }
            CarCurveSegment(progressStart = p, curvature = c)
        }
    }

    fun generateRivalSpawns(spec: StageSpec, count: Int): List<Float> {
        val rng = Random(spec.deterministicSeed xor 0x33F1A2L)
        val lanes = listOf(-0.65f, -0.25f, 0.25f, 0.65f)
        return List(count) { lanes[rng.nextInt(lanes.size)] }
    }
}

private data class CarRival(
    val id: Int,
    var laneX: Float, // -1f .. +1f
    var relDist: Float, // 0f (player) .. 1f (horizon)
    val baseSpeed: Float,
    val color: Color,
    val isBoss: Boolean = false
)

private enum class CarLivery(val label: String, val bodyColor: Color, val stripeColor: Color) {
    ROYAL_GOLD("Royal Gold", LuxuryGold, RoyalBlueDeep),
    ELECTRIC_GT("Electric GT", ElectricBlue, ElectricCyan),
    OBSIDIAN("Obsidian Noir", Color(0xFF1A2238), LuxuryGold),
    CRIMSON("Ruby Crown", Color(0xFFC62828), PureWhite)
}

@Composable
fun CarRacingGame(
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
    val targetDistance = stageSpec.targetGoalValue.toFloat().coerceAtLeast(1500f)
    val checkpoints = stageSpec.checkpointFractions
    val trackCurves = remember(stageSpec.deterministicSeed) {
        CarRacingLevelGenerator.generateTrackCurves(stageSpec)
    }
    val respawnLanes = remember(stageSpec.deterministicSeed) {
        CarRacingLevelGenerator.generateRivalSpawns(stageSpec, 120)
    }

    var selectedLivery by remember { mutableStateOf(CarLivery.ROYAL_GOLD) }
    var playerX by remember(runKey) { mutableFloatStateOf(0f) }
    var targetPlayerX by remember(runKey) { mutableFloatStateOf(0f) }
    var steerInput by remember(runKey) { mutableFloatStateOf(0f) }
    var accelerating by remember(runKey) { mutableStateOf(true) }
    var braking by remember(runKey) { mutableStateOf(false) }
    var drifting by remember(runKey) { mutableStateOf(false) }
    var nitroActive by remember(runKey) { mutableStateOf(false) }

    var speedKmh by remember(runKey) { mutableFloatStateOf(130f) }
    var distanceM by remember(runKey) { mutableFloatStateOf(0f) }
    var nitroFuel by remember(runKey) { mutableFloatStateOf(0.85f) }
    var timeLeftSec by remember(runKey) { mutableFloatStateOf((stageSpec.durationSec + 6).toFloat()) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var overtakes by remember(runKey) { mutableIntStateOf(0) }
    var roadScroll by remember(runKey) { mutableFloatStateOf(0f) }
    var roadCurve by remember(runKey) { mutableFloatStateOf(0f) }
    var rewardPerkUsed by remember(runKey) { mutableStateOf(false) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var elapsedPlaySec by remember(runKey) { mutableFloatStateOf(0f) }

    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointDist by remember(runKey) { mutableFloatStateOf(0f) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }
    var checkpointBanner by remember(runKey) { mutableStateOf<String?>(null) }
    var checkpointBannerTimer by remember(runKey) { mutableFloatStateOf(0f) }

    val rivals = remember(runKey) { mutableStateListOf<CarRival>() }

    LaunchedEffect(runKey, finished, pausedForCheckpoint) {
        if (elapsedPlaySec == 0f) {
            rivals.clear()
            val rivalColors = listOf(atmosphere.accentColor, Color(0xFFFF6D00), EmeraldSuccess, Color(0xFFAB47BC), Color(0xFFFF5252))
            val rivalCount = when {
                stageSpec.tier == StageTier.BOSS_100 -> 6
                stageSpec.stageNumber >= 2 -> 5
                else -> 4
            }
            val initRng = Random(stageSpec.deterministicSeed xor 0x17A9L)
            for (i in 0 until rivalCount) {
                val bossCar = stageSpec.tier == StageTier.BOSS_100 && i == 0
                rivals.add(
                    CarRival(
                        id = i,
                        laneX = listOf(-0.65f, 0f, 0.6f, -0.35f, 0.35f, 0.72f)[i % 6],
                        relDist = 0.24f + i * 0.14f + initRng.nextFloat() * 0.04f,
                        baseSpeed = (132f + stageSpec.difficultyFactor * 30f) + (if (bossCar) 22f else 0f),
                        color = if (bossCar) LuxuryGold else rivalColors[i % rivalColors.size],
                        isBoss = bossCar
                    )
                )
            }
        }

        var nextId = 100 + rivals.size
        var scoreTickAccum = 0f
        var lastNanos = 0L
        while (!finished && !pausedForCheckpoint) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                elapsedPlaySec += dt
                timeLeftSec = (timeLeftSec - dt).coerceAtLeast(0f)
                if (checkpointBannerTimer > 0f) {
                    checkpointBannerTimer = (checkpointBannerTimer - dt).coerceAtLeast(0f)
                    if (checkpointBannerTimer <= 0f) checkpointBanner = null
                }

                val maxSpeed = (248f + stageSpec.difficultyFactor * 26f).coerceAtMost(355f)
                val targetMax = if (nitroActive && nitroFuel > 0.05f) maxSpeed * 1.32f else maxSpeed
                speedKmh = when {
                    braking -> (speedKmh - 280f * dt).coerceAtLeast(65f)
                    accelerating -> (speedKmh + (if (nitroActive) 260f else 135f) * dt).coerceAtMost(targetMax)
                    else -> (speedKmh - 50f * dt).coerceAtLeast(85f)
                }

                if (nitroActive) {
                    nitroFuel = (nitroFuel - 0.34f * dt).coerceAtLeast(0f)
                    if (nitroFuel <= 0.02f) nitroActive = false
                } else {
                    nitroFuel = (nitroFuel + (if (drifting) 0.22f else 0.045f) * dt).coerceAtMost(1f)
                }

                val progress = (distanceM / targetDistance).coerceIn(0f, 1f)
                val seg = trackCurves.lastOrNull { it.progressStart <= progress } ?: trackCurves.first()
                roadCurve = seg.curvature + sin(elapsedPlaySec * 0.48f) * 0.07f
                val steerStrength = if (drifting) 2.35f else 1.65f
                targetPlayerX = (targetPlayerX + steerInput * steerStrength * dt - roadCurve * 0.24f * dt).coerceIn(-0.92f, 0.92f)
                steerInput *= (1f - dt * 4.5f).coerceIn(0f, 1f)
                playerX += (targetPlayerX - playerX) * (dt * 14f).coerceAtMost(1f)

                val metersPerSec = speedKmh * 0.31f
                distanceM += metersPerSec * dt
                roadScroll = (roadScroll + metersPerSec * dt * 0.062f) % 1f

                if (savedCheckpointIndex < checkpoints.size && (distanceM / targetDistance) >= checkpoints[savedCheckpointIndex]) {
                    savedCheckpointIndex++
                    savedCheckpointDist = checkpoints[savedCheckpointIndex - 1] * targetDistance
                    timeLeftSec += 3.5f
                    nitroFuel = (nitroFuel + 0.35f).coerceAtMost(1f)
                    checkpointBanner = "CHECKPOINT $savedCheckpointIndex • ${atmosphere.label} (+3.5s)"
                    checkpointBannerTimer = 2.4f
                    score += 120L
                    onScoreChanged(score)
                }

                scoreTickAccum += dt
                if (scoreTickAccum >= 0.20f) {
                    scoreTickAccum -= 0.20f
                    val bonus = (speedKmh / 32f).toLong() + (if (drifting) 18L else 0L) + (if (nitroActive) 14L else 0L)
                    score += bonus
                    onScoreChanged(score)
                }

                val weaveAmp = if (stageSpec.stageNumber >= 2) 0.18f else 0f
                for (idx in rivals.indices) {
                    val r = rivals[idx]
                    val relRate = ((speedKmh - r.baseSpeed) * 0.0029f) * dt * 6f
                    val weaveX = if (weaveAmp > 0f && idx % 2 == 1) sin(elapsedPlaySec * 1.4f + r.id) * weaveAmp * dt else 0f
                    r.laneX = (r.laneX + weaveX).coerceIn(-0.82f, 0.82f)
                    r.relDist -= relRate
                    if (r.relDist in 0.05f..0.14f && abs(r.laneX - playerX) < 0.26f) {
                        speedKmh = (speedKmh * 0.50f).coerceAtLeast(62f)
                        r.relDist = 0.26f
                        r.laneX = if (r.laneX < 0f) 0.55f else -0.55f
                    }
                    if (r.relDist < 0f) {
                        overtakes++
                        score += if (r.isBoss) 140L else 60L
                        onScoreChanged(score)
                        nextId++
                        val lanePick = respawnLanes[nextId % respawnLanes.size]
                        rivals[idx] = r.copy(
                            id = nextId,
                            laneX = lanePick,
                            relDist = 0.94f
                        )
                    } else if (r.relDist > 1.05f) {
                        r.relDist = 0.95f
                    }
                }

                if (distanceM >= targetDistance) {
                    finished = true
                    val timeBonus = (timeLeftSec * 14f).toLong()
                    val finalScore = score + timeBonus + 300L
                    val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                    onGameFinished(
                        GameSessionOutcome(
                            score = finalScore,
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = true,
                            summaryText = "${atmosphere.label}: Finished in ${elapsedPlaySec.toInt()}s! Overtakes: $overtakes",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = elapsedPlaySec.toLong().coerceAtLeast(1L)
                        )
                    )
                } else if (timeLeftSec <= 0f) {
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
                                summaryText = "Time expired at ${distanceM.toInt()}m / ${targetDistance.toInt()}m. Use Drift & Nitro!",
                                completedStageNumber = 0L,
                                playtimeSec = elapsedPlaySec.toLong().coerceAtLeast(1L)
                            )
                        )
                    }
                }
            }
        }
    }

    val progressFrac = (distanceM / targetDistance).coerceIn(0f, 1f)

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
                    text = "TIME ${timeLeftSec.toInt()}s",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (timeLeftSec <= 12f) CrimsonError else ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${speedKmh.toInt()} km/h",
                    style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${distanceM.toInt()}m / ${targetDistance.toInt()}m • CP $savedCheckpointIndex/${checkpoints.size}",
                    style = MaterialTheme.typography.bodySmall.copy(color = scenery.accentColor)
                )
                Text(
                    text = "Overtakes: $overtakes",
                    style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGold)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackY = size.height / 2f
                drawLine(RoyalBlueDeep, Offset(0f, trackY), Offset(size.width, trackY), strokeWidth = 8f)
                drawLine(scenery.accentColor, Offset(0f, trackY), Offset(size.width * progressFrac, trackY), strokeWidth = 8f)
                checkpoints.forEach { cp ->
                    val cx = size.width * cp
                    drawCircle(
                        color = if (progressFrac >= cp) LuxuryGoldBright else ObsidianSurface,
                        radius = 7f,
                        center = Offset(cx, trackY)
                    )
                    drawCircle(
                        color = if (progressFrac >= cp) EmeraldSuccess else scenery.accentColor,
                        radius = 7f,
                        center = Offset(cx, trackY),
                        style = Stroke(width = 2f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarLivery.entries.forEach { livery ->
                    FilterChip(
                        selected = selectedLivery == livery,
                        onClick = { selectedLivery = livery },
                        label = { Text(livery.label.split(" ").first(), style = MaterialTheme.typography.labelSmall) },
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
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (!pausedForCheckpoint) {
                                targetPlayerX = (targetPlayerX + dragAmount / (size.width * 0.42f)).coerceIn(-0.92f, 0.92f)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.25f

                // Atmospheric Sky + Sunset/Horizon Glow + Distant Skyline
                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.skyBottom)),
                    size = Size(w, horizonY)
                )
                drawCircle(
                    color = atmosphere.horizonColor.copy(alpha = 0.26f),
                    radius = w * 0.20f,
                    center = Offset(w * 0.5f + roadCurve * w * 0.22f, horizonY * 0.62f)
                )
                // Skyline Towers
                for (b in 0..8) {
                    val bx = (b * w * 0.12f) - roadCurve * w * 0.08f
                    val bh = 16f + ((b * 19 + stageSpec.stageNumber * 7) % 34)
                    drawRect(
                        color = atmosphere.skyTop.copy(alpha = 0.85f),
                        topLeft = Offset(bx, horizonY - bh),
                        size = Size(w * 0.09f, bh)
                    )
                }
                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.trackSurface, GamingArenaBg)),
                    topLeft = Offset(0f, horizonY),
                    size = Size(w, h - horizonY)
                )

                val topHalfW = w * 0.09f
                val botHalfW = w * 0.48f
                val horizonCenterX = w * 0.5f + roadCurve * w * 0.18f

                val roadPath = Path().apply {
                    moveTo(horizonCenterX - topHalfW, horizonY)
                    lineTo(horizonCenterX + topHalfW, horizonY)
                    lineTo(w * 0.5f + botHalfW, h)
                    lineTo(w * 0.5f - botHalfW, h)
                    close()
                }
                drawPath(roadPath, brush = Brush.verticalGradient(listOf(Color(0xFF0E152B), Color(0xFF1A2542))))

                val segments = 14
                for (i in 0 until segments) {
                    val t0 = ((i + roadScroll) % segments) / segments
                    val t1 = ((i + 0.55f + roadScroll) % segments) / segments
                    if (t1 <= t0) continue
                    val p0 = t0 * t0
                    val p1 = t1 * t1
                    val y0 = horizonY + (h - horizonY) * p0
                    val y1 = horizonY + (h - horizonY) * p1
                    val cx0 = horizonCenterX + (w * 0.5f - horizonCenterX) * p0
                    val cx1 = horizonCenterX + (w * 0.5f - horizonCenterX) * p1
                    val hw0 = topHalfW + (botHalfW - topHalfW) * p0
                    val hw1 = topHalfW + (botHalfW - topHalfW) * p1

                    val kerbColor = if (i % 2 == 0) atmosphere.accentColor else LuxuryGold
                    drawLine(kerbColor, Offset(cx0 - hw0, y0), Offset(cx1 - hw1, y1), strokeWidth = 4f + p1 * 10f)
                    drawLine(kerbColor, Offset(cx0 + hw0, y0), Offset(cx1 + hw1, y1), strokeWidth = 4f + p1 * 10f)

                    if (i % 2 == 0) {
                        drawLine(
                            color = atmosphere.accentColor.copy(alpha = 0.72f),
                            start = Offset(cx0, y0),
                            end = Offset(cx1, y1),
                            strokeWidth = 2f + p1 * 5f
                        )
                    }
                }

                // Weather rain/sparks overlay
                if (atmosphere.weather == StageWeather.EMERALD_RAIN || atmosphere.weather == StageWeather.CRIMSON_STORM) {
                    for (rIdx in 0..18) {
                        val rx = ((rIdx * 79f + elapsedPlaySec * 120f) % w)
                        val ry = ((rIdx * 113f + elapsedPlaySec * 580f) % h)
                        drawLine(PureWhite.copy(alpha = 0.25f), Offset(rx, ry), Offset(rx - 5f, ry + 18f), strokeWidth = 1.8f)
                    }
                }

                rivals.sortedByDescending { it.relDist }.forEach { rival ->
                    val depth = (1f - rival.relDist.coerceIn(0.02f, 1f))
                    val p = depth * depth
                    val cy = horizonY + (h - horizonY) * p
                    val cxRoad = horizonCenterX + (w * 0.5f - horizonCenterX) * p
                    val roadHalf = topHalfW + (botHalfW - topHalfW) * p
                    val carX = cxRoad + rival.laneX * roadHalf * 0.78f
                    val carW = (18f + p * 72f)
                    val carH = (14f + p * 52f)
                    drawRoundRect(
                        color = rival.color,
                        topLeft = Offset(carX - carW / 2f, cy - carH),
                        size = Size(carW, carH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Windshield & Rear Spoiler
                    drawRoundRect(
                        color = Color(0xFF0A1224),
                        topLeft = Offset(carX - carW * 0.34f, cy - carH * 0.78f),
                        size = Size(carW * 0.68f, carH * 0.30f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawCircle(Color(0xFFFF1744), radius = 3.5f * (0.4f + p), center = Offset(carX - carW * 0.34f, cy - carH * 0.16f))
                    drawCircle(Color(0xFFFF1744), radius = 3.5f * (0.4f + p), center = Offset(carX + carW * 0.34f, cy - carH * 0.16f))
                }

                val px = w * 0.5f + playerX * botHalfW * 0.78f
                val py = h * 0.84f
                val pw = w * 0.165f
                val ph = h * 0.125f

                // Ground drop shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.48f),
                    topLeft = Offset(px - pw * 0.56f, py - ph * 0.40f),
                    size = Size(pw * 1.12f, ph * 0.96f)
                )

                if (nitroActive) {
                    drawOval(
                        color = ElectricCyan.copy(alpha = 0.88f),
                        topLeft = Offset(px - pw * 0.32f, py + ph * 0.35f),
                        size = Size(pw * 0.25f, ph * 0.55f)
                    )
                    drawOval(
                        color = ElectricCyan.copy(alpha = 0.88f),
                        topLeft = Offset(px + pw * 0.07f, py + ph * 0.35f),
                        size = Size(pw * 0.25f, ph * 0.55f)
                    )
                }
                if (drifting) {
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(px - pw * 0.45f, py + ph * 0.4f), Offset(px - pw * 0.72f, py + ph * 0.92f), strokeWidth = 5f)
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(px + pw * 0.45f, py + ph * 0.4f), Offset(px + pw * 0.72f, py + ph * 0.92f), strokeWidth = 5f)
                }

                // Dual LED Headlight Cones
                drawArc(
                    color = LuxuryGoldBright.copy(alpha = 0.22f),
                    startAngle = 240f,
                    sweepAngle = 60f,
                    useCenter = true,
                    topLeft = Offset(px - pw * 0.65f, py - ph * 1.45f),
                    size = Size(pw * 1.3f, ph * 1.3f)
                )

                // GT Supercar Body + Stripe + Cabin + Rear Wing
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(selectedLivery.bodyColor, selectedLivery.bodyColor.copy(alpha = 0.8f))),
                    topLeft = Offset(px - pw / 2f, py - ph / 2f),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawRoundRect(
                    color = selectedLivery.stripeColor,
                    topLeft = Offset(px - pw * 0.14f, py - ph * 0.46f),
                    size = Size(pw * 0.28f, ph * 0.92f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFF091224),
                    topLeft = Offset(px - pw * 0.34f, py - ph * 0.25f),
                    size = Size(pw * 0.68f, ph * 0.3f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Rear Carbon Wing + LED Taillights
                drawRoundRect(
                    color = Color(0xFF101829),
                    topLeft = Offset(px - pw * 0.54f, py + ph * 0.34f),
                    size = Size(pw * 1.08f, ph * 0.14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCircle(CrimsonError, radius = 5f, center = Offset(px - pw * 0.35f, py + ph * 0.38f))
                drawCircle(CrimsonError, radius = 5f, center = Offset(px + pw * 0.35f, py + ph * 0.38f))
            }

            if (checkpointBanner != null) {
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
                            text = checkpointBanner ?: "",
                            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (rewardedAdsEnabled && !rewardPerkUsed && timeLeftSec < 22f && !pausedForCheckpoint) {
                Surface(
                    onClick = {
                        AdMobManager.showRewardedInGamePerk(
                            context = context,
                            enabled = true,
                            onInGamePerkGranted = {
                                rewardPerkUsed = true
                                timeLeftSec += 12f
                                nitroFuel = 1f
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
                        text = "Watch Ad: +12s & Nitro",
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
                                text = "Resume from ${savedCheckpointDist.toInt()}m with +25s bonus time & Nitro.",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    distanceM = savedCheckpointDist
                                    timeLeftSec = 25f
                                    nitroFuel = 1f
                                    pausedForCheckpoint = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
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
                                            summaryText = "Race ended at ${distanceM.toInt()}m / ${targetDistance.toInt()}m.",
                                            completedStageNumber = 0L,
                                            playtimeSec = elapsedPlaySec.toLong().coerceAtLeast(1L)
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("End Race")
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { if (!pausedForCheckpoint) { targetPlayerX = (targetPlayerX - 0.26f).coerceIn(-0.92f, 0.92f); steerInput = -0.55f } },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("racing_left_button")
            ) {
                Text("◀ STEER", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { drifting = !drifting },
                border = BorderStroke(1.dp, if (drifting) LuxuryGold else ElectricCyan),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (drifting) LuxuryGold.copy(alpha = 0.22f) else Color.Transparent,
                    contentColor = PureWhite
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(if (drifting) "DRIFT ON" else "DRIFT", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { if (nitroFuel > 0.15f) nitroActive = true },
                enabled = nitroFuel > 0.15f && !pausedForCheckpoint,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("racing_nitro_button")
            ) {
                Text("NITRO ${(nitroFuel * 100).toInt()}%", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    braking = !braking
                    accelerating = !braking
                },
                border = BorderStroke(1.dp, if (braking) CrimsonError else LuxuryGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .width(68.dp)
                    .height(50.dp)
            ) {
                Text(if (braking) "GAS" else "BRK")
            }
            Button(
                onClick = { if (!pausedForCheckpoint) { targetPlayerX = (targetPlayerX + 0.26f).coerceIn(-0.92f, 0.92f); steerInput = 0.55f } },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("racing_right_button")
            ) {
                Text("STEER ▶", fontWeight = FontWeight.Bold)
            }
        }
    }
}
