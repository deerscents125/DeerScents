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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
import com.example.data.model.StageWeather
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDeep
import com.example.util.AdMobManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class BridgeObstacleKind {
    BROKEN_PLANK_GAP,
    TIMBER_CRATE,
    ROLLING_LOG,
    PERFUME_CHEST,
    SYNC_BOOST
}

data class BridgeScheduleEvent(
    val id: Int,
    val progressAt: Float,
    val lane: Int, // 0, 1, 2
    val secondaryLane: Int?, // optional dual-lane obstacle on harder stages
    val kind: BridgeObstacleKind
)

private data class ActiveBridgeObject(
    val id: Int,
    val zProgress: Float, // 1.0 = horizon, 0.0 = camera/players
    val lane: Int,
    val kind: BridgeObstacleKind,
    val spinPhase: Float = 0f,
    val resolved: Boolean = false
)

private data class LakeParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val color: Color,
    val radius: Float
)

object LakeBridgeLevelGenerator {
    fun generateStageSchedule(spec: StageSpec): List<BridgeScheduleEvent> {
        val rng = Random(spec.deterministicSeed)
        val stage = spec.stageNumber
        val pattern = (stage - 1) % 4
        val densityMultiplier = when {
            stage == 1 -> 0.85f
            stage == 2 -> 1.02f
            stage == 3 -> 1.18f
            else -> (0.95f + (spec.difficultyFactor - 0.96f) * 0.42f).coerceIn(0.95f, 1.85f)
        }
        val baseEvents = ((26 + (stage.coerceAtMost(120) / 3)) * densityMultiplier)
            .roundToInt()
            .coerceIn(22, 84)
        val list = mutableListOf<BridgeScheduleEvent>()
        var nextId = 1

        for (i in 0 until baseEvents) {
            val rawFrac = (i + 1).toFloat() / (baseEvents + 1).toFloat()
            val nearCheckpoint = spec.checkpointFractions.any { abs(rawFrac - it) < 0.025f }

            if (nearCheckpoint) {
                list += BridgeScheduleEvent(
                    id = nextId++,
                    progressAt = rawFrac,
                    lane = 1,
                    secondaryLane = null,
                    kind = BridgeObstacleKind.PERFUME_CHEST
                )
                continue
            }

            val lane = when (pattern) {
                0 -> (i + rng.nextInt(3)) % 3
                1 -> if (i % 2 == 0) 0 else 2
                2 -> (i % 3)
                else -> rng.nextInt(3)
            }

            val kind = when {
                i % 5 == 4 -> BridgeObstacleKind.PERFUME_CHEST
                i % 7 == 3 && stage >= 2 -> BridgeObstacleKind.SYNC_BOOST
                stage == 1 -> if (i % 2 == 0) BridgeObstacleKind.BROKEN_PLANK_GAP else BridgeObstacleKind.TIMBER_CRATE
                pattern == 1 && i % 3 == 0 -> BridgeObstacleKind.ROLLING_LOG
                pattern == 2 && i % 3 != 1 -> BridgeObstacleKind.BROKEN_PLANK_GAP
                rng.nextFloat() < 0.34f -> BridgeObstacleKind.ROLLING_LOG
                rng.nextFloat() < 0.65f -> BridgeObstacleKind.BROKEN_PLANK_GAP
                else -> BridgeObstacleKind.TIMBER_CRATE
            }

            val dualLane = if (
                stage >= 2 &&
                kind != BridgeObstacleKind.PERFUME_CHEST &&
                kind != BridgeObstacleKind.SYNC_BOOST &&
                rng.nextFloat() < (0.22f + stage.coerceAtMost(80) * 0.005f)
            ) {
                (lane + 1 + rng.nextInt(2)) % 3
            } else null

            list += BridgeScheduleEvent(
                id = nextId++,
                progressAt = rawFrac,
                lane = lane,
                secondaryLane = dualLane,
                kind = kind
            )
        }
        return list
    }
}

@Composable
fun LakeBridgeDuoGame(
    stageSpec: StageSpec,
    runKey: Int,
    rewardedAdsEnabled: Boolean,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val context = LocalContext.current
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, stageSpec.scenery)
    }
    val schedule = remember(stageSpec) {
        LakeBridgeLevelGenerator.generateStageSchedule(stageSpec)
    }
    val targetMeters = stageSpec.targetGoalValue.toFloat().coerceAtLeast(900f)

    // True = Co-Op AI Partner follows P1; False = Dual 2-Player Local Control (P1 + P2)
    var partnerAutoMode by remember(runKey) { mutableStateOf(true) }

    var p1Lane by remember(runKey) { mutableIntStateOf(0) }
    var p2Lane by remember(runKey) { mutableIntStateOf(2) }
    var p1VisualLane by remember(runKey) { mutableFloatStateOf(0f) }
    var p2VisualLane by remember(runKey) { mutableFloatStateOf(2f) }

    var p1JumpVel by remember(runKey) { mutableFloatStateOf(0f) }
    var p1JumpHeight by remember(runKey) { mutableFloatStateOf(0f) }
    var p2JumpVel by remember(runKey) { mutableFloatStateOf(0f) }
    var p2JumpHeight by remember(runKey) { mutableFloatStateOf(0f) }

    val initialHearts = if (stageSpec.stageNumber == 1) 3 else 2
    var hearts by remember(runKey) { mutableIntStateOf(initialHearts) }
    var chestsCollected by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableIntStateOf(0) }
    var distanceMeters by remember(runKey) { mutableFloatStateOf(0f) }
    var boostTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var invulnTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var shakeTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var simTime by remember(runKey) { mutableFloatStateOf(0f) }
    var compassHeading by remember(runKey) { mutableIntStateOf(358) }
    var crosswindDir by remember(runKey) { mutableFloatStateOf(0f) }

    var nextScheduleIdx by remember(runKey) { mutableIntStateOf(0) }
    var nextCheckpointIdx by remember(runKey) { mutableIntStateOf(0) }
    var statusBanner by remember(runKey) {
        mutableStateOf("${atmosphere.label} • P1 & P2 Bridge Expedition")
    }
    var ended by remember(runKey) { mutableStateOf(false) }
    var pendingRevivePrompt by remember(runKey) { mutableStateOf(false) }
    var reviveUsed by remember(runKey) { mutableStateOf(false) }

    val activeObjects = remember(runKey) { mutableStateListOf<ActiveBridgeObject>() }
    val particles = remember(runKey) { mutableStateListOf<LakeParticle>() }

    fun spawnParticles(x: Float, y: Float, color: Color, count: Int = 10) {
        val rng = Random((simTime * 1000).toInt() + count)
        repeat(count) {
            particles += LakeParticle(
                x = x,
                y = y,
                vx = (rng.nextFloat() - 0.5f) * 0.45f,
                vy = -rng.nextFloat() * 0.35f - 0.05f,
                life = 0.55f,
                color = color,
                radius = 4f + rng.nextFloat() * 5f
            )
        }
    }

    LaunchedEffect(runKey, ended, pendingRevivePrompt) {
        var lastNanos = 0L
        while (!ended && !pendingRevivePrompt) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                simTime += dt

                // Crosswind twists on Stage 2+ & Golden Dusk/Storm stages
                val hasWind = stageSpec.stageNumber >= 2 ||
                    atmosphere.weather == StageWeather.GOLDEN_DUSK ||
                    atmosphere.weather == StageWeather.CRIMSON_STORM
                crosswindDir = if (hasWind) sin(simTime * 0.9f) * 0.65f else 0f

                val boostFactor = if (boostTimer > 0f) 1.48f else 1f
                if (boostTimer > 0f) boostTimer = (boostTimer - dt).coerceAtLeast(0f)
                if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
                if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)

                val baseSpeedMps = (16f + (stageSpec.difficultyFactor - 0.95f) * 8.5f).coerceIn(15f, 34f) * boostFactor
                distanceMeters += baseSpeedMps * dt
                val progress = (distanceMeters / targetMeters).coerceIn(0f, 1.05f)
                compassHeading = (358 + (sin(simTime * 0.7f) * 14).roundToInt() + 360) % 360

                // Checkpoints
                if (nextCheckpointIdx < stageSpec.checkpointFractions.size &&
                    progress >= stageSpec.checkpointFractions[nextCheckpointIdx]
                ) {
                    nextCheckpointIdx++
                    score += 180
                    statusBanner = "Checkpoint $nextCheckpointIdx Reached! +180 Sync Bonus"
                    spawnParticles(0.5f, 0.72f, LuxuryGoldBright, 16)
                    onScoreChanged(score.toLong())
                }

                // Spawn scheduled objects ahead on the horizon (lookahead = 0.08 progress)
                while (nextScheduleIdx < schedule.size &&
                    schedule[nextScheduleIdx].progressAt <= progress + 0.08f
                ) {
                    val ev = schedule[nextScheduleIdx++]
                    activeObjects += ActiveBridgeObject(
                        id = ev.id,
                        zProgress = 1.0f,
                        lane = ev.lane,
                        kind = ev.kind
                    )
                    if (ev.secondaryLane != null) {
                        activeObjects += ActiveBridgeObject(
                            id = ev.id * 100 + 1,
                            zProgress = 1.0f,
                            lane = ev.secondaryLane,
                            kind = ev.kind
                        )
                    }
                }

                // Smooth P1 & P2 lane interpolation (60fps spring lerp)
                p1VisualLane += (p1Lane - p1VisualLane) * (dt * 14f).coerceAtMost(1f)
                if (partnerAutoMode) {
                    // Partner AI smartly takes adjacent safe lane or shadows P1
                    val dangerAhead = activeObjects.firstOrNull {
                        it.zProgress in 0.14f..0.48f &&
                            it.lane == p2Lane &&
                            it.kind != BridgeObstacleKind.PERFUME_CHEST &&
                            it.kind != BridgeObstacleKind.SYNC_BOOST
                    }
                    if (dangerAhead != null) {
                        val safeLane = (0..2).firstOrNull { candidate ->
                            candidate != dangerAhead.lane && activeObjects.none {
                                it.zProgress in 0.14f..0.48f && it.lane == candidate &&
                                    it.kind != BridgeObstacleKind.PERFUME_CHEST
                            }
                        }
                        if (safeLane != null) {
                            p2Lane = safeLane
                        } else if (p2JumpHeight == 0f) {
                            p2JumpVel = 2.65f
                        }
                    } else if (abs(p2Lane - p1Lane) == 0) {
                        // Prefer running beside P1 on the bridge for crisp duo look
                        p2Lane = if (p1Lane < 2) p1Lane + 1 else 1
                    }
                }
                p2VisualLane += (p2Lane - p2VisualLane) * (dt * 12f).coerceAtMost(1f)

                // Jump physics for P1 & P2
                if (p1JumpHeight > 0f || p1JumpVel != 0f) {
                    p1JumpHeight += p1JumpVel * dt
                    p1JumpVel -= 7.8f * dt
                    if (p1JumpHeight <= 0f) {
                        p1JumpHeight = 0f
                        p1JumpVel = 0f
                    }
                }
                if (p2JumpHeight > 0f || p2JumpVel != 0f) {
                    p2JumpHeight += p2JumpVel * dt
                    p2JumpVel -= 7.8f * dt
                    if (p2JumpHeight <= 0f) {
                        p2JumpHeight = 0f
                        p2JumpVel = 0f
                    }
                }

                // Advance bridge objects toward players
                val zSpeed = (0.58f + (stageSpec.difficultyFactor - 0.95f) * 0.22f) * boostFactor
                val hitList = mutableListOf<Int>()
                for (idx in activeObjects.indices) {
                    val obj = activeObjects[idx]
                    val nextZ = obj.zProgress - zSpeed * dt
                    var nextResolved = obj.resolved

                    // Check collision when crossing player plane z in [0.05..0.14]
                    if (!nextResolved && nextZ in 0.04f..0.14f) {
                        val p1Near = abs(p1VisualLane - obj.lane) < 0.44f
                        val p2Near = abs(p2VisualLane - obj.lane) < 0.44f
                        when (obj.kind) {
                            BridgeObstacleKind.PERFUME_CHEST -> {
                                if (p1Near || p2Near) {
                                    nextResolved = true
                                    chestsCollected++
                                    val syncMult = if (abs(p1VisualLane - p2VisualLane) <= 1.25f) 2 else 1
                                    score += 65 * syncMult
                                    statusBanner = "Royal Chest +${65 * syncMult}!"
                                    spawnParticles(0.32f + obj.lane * 0.18f, 0.74f, LuxuryGoldBright, 12)
                                    onScoreChanged(score.toLong())
                                }
                            }
                            BridgeObstacleKind.SYNC_BOOST -> {
                                if (p1Near || p2Near) {
                                    nextResolved = true
                                    boostTimer = 2.4f
                                    score += 90
                                    statusBanner = "2026 TANDEM BOOST!"
                                    spawnParticles(0.5f, 0.74f, ElectricCyan, 14)
                                    onScoreChanged(score.toLong())
                                }
                            }
                            BridgeObstacleKind.BROKEN_PLANK_GAP -> {
                                val p1Fell = p1Near && p1JumpHeight < 0.20f
                                val p2Fell = !partnerAutoMode && p2Near && p2JumpHeight < 0.20f
                                if ((p1Fell || p2Fell) && invulnTimer <= 0f) {
                                    nextResolved = true
                                    hearts--
                                    invulnTimer = 1.25f
                                    shakeTimer = 0.28f
                                    statusBanner = "Broken Plank! Jump gaps!"
                                    spawnParticles(0.32f + obj.lane * 0.18f, 0.80f, ElectricCyan, 14)
                                }
                            }
                            BridgeObstacleKind.TIMBER_CRATE, BridgeObstacleKind.ROLLING_LOG -> {
                                val p1Hit = p1Near && p1JumpHeight < 0.24f
                                val p2Hit = !partnerAutoMode && p2Near && p2JumpHeight < 0.24f
                                if ((p1Hit || p2Hit) && invulnTimer <= 0f) {
                                    nextResolved = true
                                    hearts--
                                    invulnTimer = 1.25f
                                    shakeTimer = 0.30f
                                    statusBanner = if (obj.kind == BridgeObstacleKind.ROLLING_LOG) {
                                        "Hit by Rolling Log!"
                                    } else {
                                        "Crate Collision!"
                                    }
                                    spawnParticles(0.32f + obj.lane * 0.18f, 0.76f, CrimsonError, 12)
                                }
                            }
                        }
                    }

                    if (nextZ < -0.10f) {
                        hitList += idx
                    } else {
                        activeObjects[idx] = obj.copy(
                            zProgress = nextZ,
                            spinPhase = obj.spinPhase + dt * 6f,
                            resolved = nextResolved
                        )
                    }
                }
                for (rIdx in hitList.asReversed()) {
                    activeObjects.removeAt(rIdx)
                }

                // Update particles
                for (i in particles.indices.reversed()) {
                    val p = particles[i]
                    val rem = p.life - dt
                    if (rem <= 0f) {
                        particles.removeAt(i)
                    } else {
                        particles[i] = p.copy(
                            x = p.x + p.vx * dt,
                            y = p.y + p.vy * dt,
                            vy = p.vy + 0.85f * dt,
                            life = rem
                        )
                    }
                }

                // Win / Loss check
                if (hearts <= 0) {
                    if (rewardedAdsEnabled && !reviveUsed) {
                        pendingRevivePrompt = true
                    } else {
                        ended = true
                        onGameFinished(
                            GameSessionOutcome(
                                score = score.toLong(),
                                coinsEarned = 0L,
                                victory = false,
                                nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                dailyMissionCompleted = false,
                                summaryText = "P1 & P2 fell at ${distanceMeters.roundToInt()}m / ${targetMeters.roundToInt()}m. Stay sharp on plank gaps!",
                                completedStageNumber = 0L,
                                playtimeSec = simTime.roundToInt().coerceAtLeast(5).toLong()
                            )
                        )
                    }
                } else if (distanceMeters >= targetMeters) {
                    ended = true
                    val finalScore = score + (hearts * 120) + (chestsCollected * 25)
                    onScoreChanged(finalScore.toLong())
                    onGameFinished(
                        GameSessionOutcome(
                            score = finalScore.toLong(),
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = (stageSpec.stageNumber + 1).coerceAtMost(1000).toLong(),
                            dailyMissionCompleted = chestsCollected >= 4,
                            summaryText = "Bridge Crossed! ${distanceMeters.roundToInt()}m with $chestsCollected chests & $hearts heart(s) left.",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = simTime.roundToInt().coerceAtLeast(10).toLong()
                        )
                    )
                }
            }
        }
    }

    val progressFraction = (distanceMeters / targetMeters).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Top HUD Strip
        Surface(
            color = RoyalBlueDeep.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(initialHearts) { i ->
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = if (i < hearts) CrimsonError else Color.Gray.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${distanceMeters.roundToInt()}/${targetMeters.roundToInt()}m",
                            style = MaterialTheme.typography.labelLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                        )
                    }

                    // Compass indicator matching Screenshot 1 (N 358)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                        Text(
                            text = "N $compassHeading",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                        )
                    }

                    Surface(
                        onClick = { partnerAutoMode = !partnerAutoMode },
                        color = if (partnerAutoMode) ElectricBlue else LuxuryGold,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("bridge_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Group,
                                contentDescription = "Toggle Co-op AI or Dual Control",
                                tint = if (partnerAutoMode) PureWhite else RoyalBlueDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (partnerAutoMode) "CO-OP AI" else "2P DUAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (partnerAutoMode) PureWhite else RoyalBlueDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = LuxuryGoldBright,
                    trackColor = ObsidianSurface,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )

                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright),
                    maxLines = 1
                )
            }
        }

        // Main 3D Perspective Lake & Wooden Bridge Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(runKey, partnerAutoMode) {
                    var dragAccumX = 0f
                    var dragAccumY = 0f
                    detectDragGestures(
                        onDragStart = {
                            dragAccumX = 0f
                            dragAccumY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragAccumX += dragAmount.x
                            dragAccumY += dragAmount.y
                            if (abs(dragAccumX) > 36f) {
                                val step = if (dragAccumX > 0f) 1 else -1
                                val onRightHalf = !partnerAutoMode && change.position.x > size.width * 0.52f
                                if (onRightHalf) {
                                    p2Lane = (p2Lane + step).coerceIn(0, 2)
                                } else {
                                    p1Lane = (p1Lane + step).coerceIn(0, 2)
                                }
                                dragAccumX = 0f
                            }
                            if (dragAccumY < -40f) {
                                if (p1JumpHeight == 0f) p1JumpVel = 2.75f
                                if (!partnerAutoMode && p2JumpHeight == 0f) p2JumpVel = 2.75f
                                dragAccumY = 0f
                            }
                        }
                    )
                }
        ) {
            val textMeasurer = rememberTextMeasurer()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shakeOffset = if (shakeTimer > 0f) {
                    Offset(sin(simTime * 65f) * 9f, cos(simTime * 58f) * 6f)
                } else Offset.Zero

                drawLakeBridgeScene(
                    stageSpec = stageSpec,
                    atmosphere = atmosphere,
                    simTime = simTime,
                    distanceMeters = distanceMeters,
                    crosswindDir = crosswindDir,
                    p1VisualLane = p1VisualLane,
                    p2VisualLane = p2VisualLane,
                    p1JumpHeight = p1JumpHeight,
                    p2JumpHeight = p2JumpHeight,
                    invuln = invulnTimer > 0f,
                    boost = boostTimer > 0f,
                    activeObjects = activeObjects,
                    particles = particles,
                    shakeOffset = shakeOffset,
                    textMeasurer = textMeasurer
                )
            }

            if (boostTimer > 0f) {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                        Text("TANDEM TURBO ACTIVE", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Ergonomic Controls Bar (supports Single Co-Op & Dual P1/P2 mode cleanly)
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { p1Lane = (p1Lane - 1).coerceIn(0, 2) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep, contentColor = LuxuryGoldBright),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("bridge_p1_left")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "P1 Left")
                    if (!partnerAutoMode) Text("P1", fontWeight = FontWeight.Bold)
                }

                if (!partnerAutoMode) {
                    Button(
                        onClick = { p1Lane = (p1Lane + 1).coerceIn(0, 2) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep, contentColor = LuxuryGoldBright),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("bridge_p1_right")
                    ) {
                        Text("P1", fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "P1 Right")
                    }
                }

                Button(
                    onClick = {
                        if (p1JumpHeight == 0f) p1JumpVel = 2.75f
                        if (p2JumpHeight == 0f) p2JumpVel = 2.75f
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f).height(50.dp).testTag("bridge_jump_button")
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Jump Planks", modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("JUMP", fontWeight = FontWeight.Bold)
                }

                if (partnerAutoMode) {
                    Button(
                        onClick = { p1Lane = (p1Lane + 1).coerceIn(0, 2) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep, contentColor = LuxuryGoldBright),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("bridge_p1_right")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "P1 Right")
                    }
                } else {
                    Button(
                        onClick = { p2Lane = (p2Lane - 1).coerceIn(0, 2) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = PureWhite),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("bridge_p2_left")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "P2 Left")
                        Text("P2", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { p2Lane = (p2Lane + 1).coerceIn(0, 2) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = PureWhite),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("bridge_p2_right")
                    ) {
                        Text("P2", fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "P2 Right")
                    }
                }
            }
        }
    }

    if (pendingRevivePrompt) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.5.dp, LuxuryGold),
                modifier = Modifier.padding(24.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Rescue P1 & P2?",
                        style = MaterialTheme.typography.titleLarge.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Watch a rewarded ad to restore 1 Rescue Heart at ${distanceMeters.roundToInt()}m!",
                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite)
                    )
                    Button(
                        onClick = {
                            reviveUsed = true
                            AdMobManager.showRewardedInGamePerk(
                                context = context,
                                enabled = true,
                                onInGamePerkGranted = {
                                    hearts = 1
                                    invulnTimer = 2.0f
                                    pendingRevivePrompt = false
                                    statusBanner = "Rescued! Finish the crossing!"
                                },
                                onUnavailable = {
                                    pendingRevivePrompt = false
                                    ended = true
                                    onGameFinished(
                                        GameSessionOutcome(
                                            score = score.toLong(),
                                            coinsEarned = 0L,
                                            victory = false,
                                            nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                            dailyMissionCompleted = false,
                                            summaryText = "Run ended at ${distanceMeters.roundToInt()}m.",
                                            completedStageNumber = 0L,
                                            playtimeSec = simTime.roundToInt().coerceAtLeast(5).toLong()
                                        )
                                    )
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Watch Ad & Rescue Duo", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            pendingRevivePrompt = false
                            ended = true
                            onGameFinished(
                                GameSessionOutcome(
                                    score = score.toLong(),
                                    coinsEarned = 0L,
                                    victory = false,
                                    nextUnlockedStage = stageSpec.stageNumber.toLong(),
                                    dailyMissionCompleted = false,
                                    summaryText = "Run ended at ${distanceMeters.roundToInt()}m / ${targetMeters.roundToInt()}m.",
                                    completedStageNumber = 0L,
                                    playtimeSec = simTime.roundToInt().coerceAtLeast(5).toLong()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("End Run", color = PureWhite) }
                }
            }
        }
    }
}

private fun DrawScope.drawLakeBridgeScene(
    stageSpec: StageSpec,
    atmosphere: com.example.data.model.StageAtmosphere,
    simTime: Float,
    distanceMeters: Float,
    crosswindDir: Float,
    p1VisualLane: Float,
    p2VisualLane: Float,
    p1JumpHeight: Float,
    p2JumpHeight: Float,
    invuln: Boolean,
    boost: Boolean,
    activeObjects: List<ActiveBridgeObject>,
    particles: List<LakeParticle>,
    shakeOffset: Offset,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.44f

    // Use vibrant alpine sky on Stage 1 / CLEAR_LUXE matching Screenshot 1, tinted on later stages
    val isDaylightStage = stageSpec.stageNumber == 1 || atmosphere.weather == StageWeather.CLEAR_LUXE
    val skyTopCol = if (isDaylightStage) Color(0xFF1565C0) else atmosphere.skyTop
    val skyBotCol = if (isDaylightStage) Color(0xFF64B5F6) else atmosphere.skyBottom
    val lakeTopCol = if (isDaylightStage) Color(0xFF1E4C78) else lerp(atmosphere.skyBottom, Color(0xFF0A2440), 0.55f)
    val lakeBotCol = if (isDaylightStage) Color(0xFF2B6799) else atmosphere.trackSurface

    // 1. Scenic Sky Backdrop
    drawRect(
        brush = Brush.verticalGradient(listOf(skyTopCol, skyBotCol)),
        topLeft = Offset.Zero,
        size = Size(w, horizonY)
    )

    // Drifting luxury clouds
    val cloudAlpha = if (isDaylightStage) 0.42f else 0.18f
    for (c in 0..4) {
        val cx = ((c * w * 0.28f + simTime * (9f + c * 2f)) % (w + 180f)) - 90f
        val cy = horizonY * (0.22f + (c % 3) * 0.18f)
        drawOval(
            color = PureWhite.copy(alpha = cloudAlpha),
            topLeft = Offset(cx, cy),
            size = Size(120f + c * 15f, 34f)
        )
    }

    // 2. Reflective Lake Surface
    drawRect(
        brush = Brush.verticalGradient(listOf(lakeTopCol, lakeBotCol)),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // Shoreline Hills & Pines (left & right shores) + Reflected Silhouettes
    val hillColor = if (isDaylightStage) Color(0xFF6E9438) else lerp(Color(0xFF1E4D2B), atmosphere.accentColor, 0.22f)
    val pineColor = if (isDaylightStage) Color(0xFF1E4620) else lerp(Color(0xFF0E2918), atmosphere.skyTop, 0.3f)

    // Left hill & reflection
    val leftHill = Path().apply {
        moveTo(0f, horizonY + 4f)
        lineTo(0f, horizonY - 56f)
        lineTo(w * 0.24f, horizonY - 28f)
        lineTo(w * 0.40f, horizonY + 4f)
        close()
    }
    drawPath(leftHill, hillColor)
    val rightHill = Path().apply {
        moveTo(w, horizonY + 4f)
        lineTo(w, horizonY - 64f)
        lineTo(w * 0.72f, horizonY - 34f)
        lineTo(w * 0.56f, horizonY + 4f)
        close()
    }
    drawPath(rightHill, hillColor)

    // Shoreline pine silhouettes + lake reflections
    val treePositions = listOf(0.06f, 0.14f, 0.22f, 0.31f, 0.68f, 0.77f, 0.86f, 0.94f)
    treePositions.forEachIndexed { idx, xFrac ->
        val tx = w * xFrac + shakeOffset.x * 0.3f
        val treeH = 42f + (idx % 3) * 20f
        // Upright pine
        val tri = Path().apply {
            moveTo(tx, horizonY - treeH)
            lineTo(tx - 16f, horizonY)
            lineTo(tx + 16f, horizonY)
            close()
        }
        drawPath(tri, pineColor)
        // Mirrored water reflection
        val refl = Path().apply {
            moveTo(tx, horizonY + treeH * 1.15f)
            lineTo(tx - 16f, horizonY + 4f)
            lineTo(tx + 16f, horizonY + 4f)
            close()
        }
        drawPath(refl, pineColor.copy(alpha = 0.24f))
    }

    // Animated water ripples
    for (r in 0..10) {
        val frac = r / 10f
        val ry = horizonY + 12f + frac * (h - horizonY - 16f)
        val waveShift = sin(simTime * 3.2f + r * 0.9f) * 18f
        drawLine(
            color = PureWhite.copy(alpha = 0.10f + frac * 0.12f),
            start = Offset(w * 0.05f + waveShift, ry),
            end = Offset(w * 0.26f + waveShift, ry),
            strokeWidth = 2f + frac * 2f
        )
        drawLine(
            color = PureWhite.copy(alpha = 0.10f + frac * 0.12f),
            start = Offset(w * 0.74f - waveShift, ry),
            end = Offset(w * 0.95f - waveShift, ry),
            strokeWidth = 2f + frac * 2f
        )
    }

    // 3. 3D Perspective Wooden Bridge Converging to Horizon
    val vanishX = w * 0.5f + shakeOffset.x
    val topHalfW = w * 0.045f
    val botHalfW = w * 0.42f

    fun bridgeHalfWAt(z: Float): Float {
        // z = 1.0 horizon, z = 0.0 bottom camera
        val t = 1f - z.coerceIn(0f, 1f)
        val persp = t * t * 0.78f + t * 0.22f
        return topHalfW + (botHalfW - topHalfW) * persp
    }

    fun bridgeYAt(z: Float): Float {
        val t = 1f - z.coerceIn(0f, 1f)
        val persp = t * t * 0.78f + t * 0.22f
        return horizonY + (h - horizonY) * persp + shakeOffset.y
    }

    fun laneCenterXAt(laneF: Float, z: Float): Float {
        val hw = bridgeHalfWAt(z)
        return vanishX + (laneF - 1f) * (hw * 0.56f)
    }

    // Draw bridge under-shadow on lake
    val shadowPath = Path().apply {
        moveTo(vanishX - topHalfW * 1.15f, horizonY)
        lineTo(vanishX + topHalfW * 1.15f, horizonY)
        lineTo(vanishX + botHalfW * 1.15f, h)
        lineTo(vanishX - botHalfW * 1.15f, h)
        close()
    }
    drawPath(shadowPath, Color(0xFF061626).copy(alpha = 0.48f))

    // Draw timber planks with realistic spacing scrolling smoothly
    val plankCount = 26
    val scrollPhase = (distanceMeters * 0.35f) % 1f
    val woodLight = Color(0xFFC98744)
    val woodMid = Color(0xFFA86A2E)
    val woodDark = Color(0xFF704218)

    for (i in 0 until plankCount) {
        val zFront = ((i - scrollPhase) / plankCount.toFloat()).coerceIn(0.01f, 0.99f)
        val zBack = ((i + 0.86f - scrollPhase) / plankCount.toFloat()).coerceIn(0.01f, 1.0f)
        if (zBack <= zFront) continue

        val y0 = bridgeYAt(zBack)
        val y1 = bridgeYAt(zFront)
        val hw0 = bridgeHalfWAt(zBack)
        val hw1 = bridgeHalfWAt(zFront)

        // Check if any lane has a broken plank gap right over this plank slice
        val plankPath = Path().apply {
            moveTo(vanishX - hw0, y0)
            lineTo(vanishX + hw0, y0)
            lineTo(vanishX + hw1, y1)
            lineTo(vanishX - hw1, y1)
            close()
        }
        val plankTone = if (i % 2 == 0) woodLight else woodMid
        drawPath(plankPath, plankTone)
        drawPath(plankPath, woodDark, style = Stroke(width = 1.6f))

        // Timber side rail posts every 2 planks (just like Screenshot 1)
        if (i % 2 == 0) {
            val postRadius = (4f + (1f - zFront) * 12f)
            val postH = postRadius * 2.1f
            // Left post
            drawRoundRect(
                color = woodDark,
                topLeft = Offset(vanishX - hw1 - postRadius * 0.6f, y1 - postH),
                size = Size(postRadius * 1.4f, postH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawOval(
                color = woodLight,
                topLeft = Offset(vanishX - hw1 - postRadius * 0.6f, y1 - postH - postRadius * 0.35f),
                size = Size(postRadius * 1.4f, postRadius * 0.65f)
            )
            // Right post
            drawRoundRect(
                color = woodDark,
                topLeft = Offset(vanishX + hw1 - postRadius * 0.8f, y1 - postH),
                size = Size(postRadius * 1.4f, postH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawOval(
                color = woodLight,
                topLeft = Offset(vanishX + hw1 - postRadius * 0.8f, y1 - postH - postRadius * 0.35f),
                size = Size(postRadius * 1.4f, postRadius * 0.65f)
            )
        }
    }

    // 4. Draw Sorted Active Bridge Obstacles & Collectibles (horizon -> foreground)
    activeObjects.sortedByDescending { it.zProgress }.forEach { obj ->
        if (obj.zProgress !in 0.01f..1.0f) return@forEach
        val cx = laneCenterXAt(obj.lane.toFloat(), obj.zProgress)
        val cy = bridgeYAt(obj.zProgress)
        val scale = (1f - obj.zProgress).coerceIn(0.08f, 1.15f)
        val laneW = bridgeHalfWAt(obj.zProgress) * 0.48f

        when (obj.kind) {
            BridgeObstacleKind.BROKEN_PLANK_GAP -> {
                // Dark water gap tearing across this lane's planks
                drawRoundRect(
                    color = lakeTopCol.copy(alpha = 0.95f),
                    topLeft = Offset(cx - laneW * 0.56f, cy - 18f * scale),
                    size = Size(laneW * 1.12f, 34f * scale),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawLine(
                    color = Color(0xFF42A5F5).copy(alpha = 0.7f),
                    start = Offset(cx - laneW * 0.4f, cy),
                    end = Offset(cx + laneW * 0.4f, cy),
                    strokeWidth = 2.5f * scale
                )
            }
            BridgeObstacleKind.TIMBER_CRATE -> {
                val boxSize = 44f * scale
                drawRoundRect(
                    color = Color(0xFF5D3A1A),
                    topLeft = Offset(cx - boxSize / 2f, cy - boxSize),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(6f * scale, 6f * scale)
                )
                drawRoundRect(
                    color = LuxuryGold.copy(alpha = 0.8f),
                    topLeft = Offset(cx - boxSize / 2f, cy - boxSize),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(6f * scale, 6f * scale),
                    style = Stroke(width = 2.5f * scale)
                )
                drawLine(
                    color = Color(0xFF3E240D),
                    start = Offset(cx - boxSize / 2f, cy - boxSize),
                    end = Offset(cx + boxSize / 2f, cy),
                    strokeWidth = 2.5f * scale
                )
            }
            BridgeObstacleKind.ROLLING_LOG -> {
                val logW = laneW * 1.1f
                val logH = 26f * scale
                drawRoundRect(
                    color = Color(0xFF4A2C11),
                    topLeft = Offset(cx - logW / 2f, cy - logH),
                    size = Size(logW, logH),
                    cornerRadius = CornerRadius(logH / 2f, logH / 2f)
                )
                val stripeOffset = sin(obj.spinPhase) * (logH * 0.25f)
                drawLine(
                    color = Color(0xFFA66E38),
                    start = Offset(cx - logW * 0.4f, cy - logH * 0.5f + stripeOffset),
                    end = Offset(cx + logW * 0.4f, cy - logH * 0.5f + stripeOffset),
                    strokeWidth = 3f * scale,
                    cap = StrokeCap.Round
                )
            }
            BridgeObstacleKind.PERFUME_CHEST -> {
                if (!obj.resolved) {
                    val bob = sin(simTime * 5f + obj.id) * 6f * scale
                    val r = 20f * scale
                    drawCircle(
                        color = LuxuryGoldBright.copy(alpha = 0.32f),
                        radius = r * 1.45f,
                        center = Offset(cx, cy - r * 1.2f + bob)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(LuxuryGoldBright, LuxuryGold)),
                        topLeft = Offset(cx - r, cy - r * 2f + bob),
                        size = Size(r * 2f, r * 1.6f),
                        cornerRadius = CornerRadius(6f * scale, 6f * scale)
                    )
                    drawCircle(
                        color = ElectricCyan,
                        radius = r * 0.32f,
                        center = Offset(cx, cy - r * 1.2f + bob)
                    )
                }
            }
            BridgeObstacleKind.SYNC_BOOST -> {
                if (!obj.resolved) {
                    val r = 22f * scale
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.28f),
                        radius = r * 1.5f,
                        center = Offset(cx, cy - r * 0.8f)
                    )
                    drawCircle(
                        color = ElectricCyan,
                        radius = r,
                        center = Offset(cx, cy - r * 0.8f),
                        style = Stroke(width = 4f * scale)
                    )
                }
            }
        }
    }

    // 5. Crosswind & Monsoon Weather FX
    if (abs(crosswindDir) > 0.1f) {
        for (i in 0..5) {
            val wy = horizonY + ((i * 68f + simTime * 90f) % (h - horizonY))
            val wxStart = ((simTime * 320f * (if (crosswindDir > 0) 1f else -1f) + i * 190f) % w + w) % w
            drawLine(
                color = PureWhite.copy(alpha = 0.26f),
                start = Offset(wxStart, wy),
                end = Offset(wxStart + 65f * crosswindDir, wy + 4f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }
    }
    if (atmosphere.weather == StageWeather.EMERALD_RAIN || atmosphere.weather == StageWeather.CRIMSON_STORM) {
        for (r in 0..22) {
            val rx = ((r * 73f + simTime * 140f) % w)
            val ry = ((r * 97f + simTime * 480f) % h)
            drawLine(
                color = atmosphere.accentColor.copy(alpha = 0.35f),
                start = Offset(rx, ry),
                end = Offset(rx - 8f, ry + 20f),
                strokeWidth = 2f
            )
        }
    }

    // 6. Articulated P1 & P2 Backpack Runners (matching Screenshot 1 silhouettes)
    val playerZ = 0.08f
    val p1X = laneCenterXAt(p1VisualLane, playerZ)
    val p2X = laneCenterXAt(p2VisualLane, playerZ)
    val basePlayerY = bridgeYAt(playerZ)

    val blinkSkip = invuln && ((simTime * 14f).toInt() % 2 == 0)
    if (!blinkSkip) {
        drawBackpackRunner(
            cx = p2X,
            groundY = basePlayerY - 26f,
            jumpOffset = p2JumpHeight * 240f,
            shirtColor = Color(0xFF1565C0),
            backpackColor = Color(0xFF0055FF),
            pantsColor = Color(0xFF7A5633),
            badgeColor = ElectricCyan,
            labelText = "P2",
            textMeasurer = textMeasurer,
            stridePhase = simTime * 11f + 1.4f,
            scale = 0.88f,
            hasSpeedAura = boost
        )

        drawBackpackRunner(
            cx = p1X,
            groundY = basePlayerY + 4f,
            jumpOffset = p1JumpHeight * 240f,
            shirtColor = Color(0xFFB71C4B),
            backpackColor = Color(0xFF1C2029),
            pantsColor = Color(0xFF6BA6D9),
            badgeColor = LuxuryGoldBright,
            labelText = "P1",
            textMeasurer = textMeasurer,
            stridePhase = simTime * 11f,
            scale = 1.0f,
            hasSpeedAura = boost
        )
    }

    // 7. Splash & Gold Spark Particles
    particles.forEach { p ->
        drawCircle(
            color = p.color.copy(alpha = (p.life / 0.55f).coerceIn(0f, 1f)),
            radius = p.radius,
            center = Offset(p.x * w, p.y * h)
        )
    }
}

private fun DrawScope.drawBackpackRunner(
    cx: Float,
    groundY: Float,
    jumpOffset: Float,
    shirtColor: Color,
    backpackColor: Color,
    pantsColor: Color,
    badgeColor: Color,
    labelText: String,
    textMeasurer: TextMeasurer,
    stridePhase: Float,
    scale: Float,
    hasSpeedAura: Boolean
) {
    val footY = groundY - jumpOffset
    val shadowScale = (1f - (jumpOffset / 180f)).coerceIn(0.4f, 1f) * scale

    // Ground shadow
    drawOval(
        color = ObsidianBlack.copy(alpha = 0.42f * shadowScale),
        topLeft = Offset(cx - 24f * shadowScale, groundY - 6f),
        size = Size(48f * shadowScale, 14f * shadowScale)
    )

    if (hasSpeedAura) {
        drawCircle(
            color = ElectricCyan.copy(alpha = 0.25f),
            radius = 48f * scale,
            center = Offset(cx, footY - 46f * scale)
        )
    }

    val legSwing = sin(stridePhase) * 12f * scale
    // Left & Right Legs
    drawLine(
        color = pantsColor,
        start = Offset(cx - 8f * scale, footY - 38f * scale),
        end = Offset(cx - 10f * scale + legSwing * 0.5f, footY - legSwing.coerceAtLeast(0f)),
        strokeWidth = 10f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = pantsColor,
        start = Offset(cx + 8f * scale, footY - 38f * scale),
        end = Offset(cx + 10f * scale - legSwing * 0.5f, footY - (-legSwing).coerceAtLeast(0f)),
        strokeWidth = 10f * scale,
        cap = StrokeCap.Round
    )

    // Torso
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(cx - 16f * scale, footY - 76f * scale),
        size = Size(32f * scale, 40f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale)
    )

    // Signature Backpack
    drawRoundRect(
        color = backpackColor,
        topLeft = Offset(cx - 14f * scale, footY - 74f * scale),
        size = Size(28f * scale, 32f * scale),
        cornerRadius = CornerRadius(8f * scale, 8f * scale)
    )
    drawRoundRect(
        color = LuxuryGold.copy(alpha = 0.85f),
        topLeft = Offset(cx - 10f * scale, footY - 62f * scale),
        size = Size(20f * scale, 3.5f * scale),
        cornerRadius = CornerRadius(2f, 2f)
    )

    // Head + Hair
    drawCircle(
        color = Color(0xFFE5B391),
        radius = 12f * scale,
        center = Offset(cx, footY - 90f * scale)
    )
    drawArc(
        color = Color(0xFF2B1B12),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - 13f * scale, footY - 104f * scale),
        size = Size(26f * scale, 22f * scale)
    )

    // Overhead P1 / P2 Floating Label matching Screenshot 1
    val labelResult = textMeasurer.measure(
        text = labelText,
        style = TextStyle(
            color = badgeColor,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.ExtraBold
        )
    )
    drawText(
        textLayoutResult = labelResult,
        topLeft = Offset(
            cx - labelResult.size.width / 2f,
            footY - 130f * scale - labelResult.size.height / 2f
        )
    )
}
