package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import kotlin.math.sin
import kotlin.random.Random

internal data class NinjaWaveEvent(
    val progressAt: Float,
    val isAerial: Boolean,
    val spawnSpike: Boolean,
    val speed: Float
)

internal object ShadowNinjaLevelGenerator {
    fun generateStageSchedule(spec: StageSpec): List<NinjaWaveEvent> {
        val rng = Random(spec.deterministicSeed)
        val events = mutableListOf<NinjaWaveEvent>()
        val diffNorm = ((spec.difficultyFactor - 0.92f) / 1.7f).coerceIn(0f, 1f)
        val stepSec = (1.32f - diffNorm * 0.42f).coerceIn(0.76f, 1.35f)
        val progressStep = (stepSec / spec.durationSec.coerceAtLeast(60)).coerceIn(0.0042f, 0.024f)
        val ambushPattern = (spec.stageNumber - 1) % 4

        var p = 0.03f
        var waveCounter = 0
        while (p < 0.88f) {
            waveCounter++
            val nearCheckpoint = spec.checkpointFractions.any { cp -> abs(p - cp) < 0.025f }
            if (!nearCheckpoint) {
                val aerial = when (ambushPattern) {
                    1 -> waveCounter % 2 == 0
                    2 -> rng.nextFloat() < 0.55f
                    else -> rng.nextFloat() < (0.34f + diffNorm * 0.24f)
                }
                val spike = (waveCounter % 2 == 0 && (spec.stageNumber >= 2 || ambushPattern == 3)) ||
                    (waveCounter % 3 == 0) ||
                    (spec.tier == StageTier.SPECIAL_10)
                val speed = 0.34f + diffNorm * 0.24f + rng.nextFloat() * 0.08f
                events.add(NinjaWaveEvent(p, aerial, spike, speed))
                if ((ambushPattern == 2 || spec.stageNumber >= 3) && waveCounter % 4 == 0) {
                    events.add(NinjaWaveEvent((p + 0.009f).coerceAtMost(0.87f), !aerial, false, speed * 1.08f))
                }
            }
            p += progressStep * (0.86f + rng.nextFloat() * 0.26f)
        }
        return events.sortedBy { it.progressAt }
    }
}

private data class NinjaEnemy(
    val id: Int,
    var x: Float,
    var y: Float,
    val isAerial: Boolean,
    val speed: Float
)

private data class NinjaSpike(
    val id: Int,
    var x: Float
)

private data class ShurikenProjectile(
    val id: Int,
    var x: Float,
    var y: Float,
    var spinDeg: Float = 0f
)

private data class BossOrb(
    val id: Int,
    var x: Float,
    var y: Float
)

private data class NinjaSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float = 1f
)

@Composable
fun ShadowNinjaGame(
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
    val checkpoints = stageSpec.checkpointFractions
    val schedule = remember(stageSpec.deterministicSeed) {
        ShadowNinjaLevelGenerator.generateStageSchedule(stageSpec)
    }

    val groundY = 0.78f
    var playerY by remember(runKey) { mutableFloatStateOf(groundY) }
    var playerVy by remember(runKey) { mutableFloatStateOf(0f) }
    var jumpCount by remember(runKey) { mutableIntStateOf(0) }
    var slashTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var dashTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var invulnTimer by remember(runKey) { mutableFloatStateOf(0f) }

    val maxHp = if (stageSpec.stageNumber == 1) 4 else 3
    var hp by remember(runKey) { mutableIntStateOf(maxHp) }
    var kills by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var stageProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var elapsedSec by remember(runKey) { mutableFloatStateOf(0f) }
    var scrollOffset by remember(runKey) { mutableFloatStateOf(0f) }

    val maxBossHp = (stageSpec.secondaryLimitValue + if (stageSpec.stageNumber >= 2) 2 else 0).coerceIn(7, 24)
    val bossName = when (stageSpec.tier) {
        StageTier.BOSS_100 -> "Shogun Boss #${stageSpec.chapterNumber}"
        StageTier.SPECIAL_10 -> "Shadow Captain #${stageSpec.stageNumber}"
        StageTier.STANDARD -> "Citadel Warden"
    }
    var bossActive by remember(runKey) { mutableStateOf(false) }
    var bossX by remember(runKey) { mutableFloatStateOf(1.15f) }
    var bossY by remember(runKey) { mutableFloatStateOf(groundY) }
    var bossHp by remember(runKey) { mutableIntStateOf(maxBossHp) }
    var bossAttackCooldown by remember(runKey) { mutableFloatStateOf(1.3f) }
    var bossVolleyIdx by remember(runKey) { mutableIntStateOf(0) }

    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var savedCheckpointProgress by remember(runKey) { mutableFloatStateOf(0f) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(if (stageSpec.stageNumber == 1) 2 else 1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }
    var checkpointBanner by remember(runKey) { mutableStateOf<String?>(null) }
    var bannerTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var nextEventIndex by remember(runKey) { mutableIntStateOf(0) }
    var rewardPerkUsed by remember(runKey) { mutableStateOf(false) }
    var finished by remember(runKey) { mutableStateOf(false) }

    val enemies = remember(runKey) { mutableStateListOf<NinjaEnemy>() }
    val spikes = remember(runKey) { mutableStateListOf<NinjaSpike>() }
    val shurikens = remember(runKey) { mutableStateListOf<ShurikenProjectile>() }
    val bossOrbs = remember(runKey) { mutableStateListOf<BossOrb>() }
    val sparks = remember(runKey) { mutableStateListOf<NinjaSpark>() }
    var nextEntityId by remember(runKey) { mutableIntStateOf(1) }

    fun emitSparks(nx: Float, ny: Float, color: Color) {
        repeat(6) { idx ->
            val angle = idx * 1.05f
            sparks.add(
                NinjaSpark(
                    x = nx,
                    y = ny,
                    vx = kotlin.math.cos(angle) * 0.35f,
                    vy = sin(angle) * 0.35f - 0.12f,
                    color = color
                )
            )
        }
    }

    LaunchedEffect(runKey, finished, pausedForCheckpoint) {
        if (elapsedSec == 0f) {
            enemies.clear()
            spikes.clear()
            shurikens.clear()
            bossOrbs.clear()
            sparks.clear()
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
                scrollOffset += dt * (if (dashTimer > 0f) 0.55f else 0.32f)

                if (bannerTimer > 0f) {
                    bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
                    if (bannerTimer <= 0f) checkpointBanner = null
                }

                if (!bossActive) {
                    stageProgress = (stageProgress + dt / stageSpec.durationSec.coerceAtLeast(60).toFloat()).coerceIn(0f, 1.0f)
                }

                if (savedCheckpointIndex < checkpoints.size && stageProgress >= checkpoints[savedCheckpointIndex]) {
                    savedCheckpointIndex++
                    savedCheckpointProgress = checkpoints[savedCheckpointIndex - 1]
                    hp = (hp + 1).coerceAtMost(maxHp)
                    checkpointBanner = "CHECKPOINT $savedCheckpointIndex • ${atmosphere.label}"
                    bannerTimer = 2.4f
                    score += 120L
                    onScoreChanged(score)
                }

                playerVy += 2.55f * dt
                playerY += playerVy * dt
                if (playerY >= groundY) {
                    playerY = groundY
                    playerVy = 0f
                    jumpCount = 0
                }

                if (slashTimer > 0f) slashTimer = (slashTimer - dt).coerceAtLeast(0f)
                if (dashTimer > 0f) dashTimer = (dashTimer - dt).coerceAtLeast(0f)
                if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

                val worldSpeedBoost = if (dashTimer > 0f) 1.55f else 1.0f

                if (!bossActive) {
                    while (nextEventIndex < schedule.size && schedule[nextEventIndex].progressAt <= stageProgress) {
                        val ev = schedule[nextEventIndex]
                        enemies.add(
                            NinjaEnemy(
                                id = nextEntityId++,
                                x = 1.06f,
                                y = if (ev.isAerial) 0.55f else groundY,
                                isAerial = ev.isAerial,
                                speed = ev.speed
                            )
                        )
                        if (ev.spawnSpike) {
                            spikes.add(NinjaSpike(id = nextEntityId++, x = 1.14f))
                        }
                        nextEventIndex++
                    }
                } else {
                    if (bossX > 0.80f) {
                        bossX -= 0.22f * dt
                    } else {
                        bossY = groundY - abs(sin(elapsedSec * 3.8f)) * 0.16f
                        bossAttackCooldown -= dt
                        if (bossAttackCooldown <= 0f) {
                            bossVolleyIdx++
                            bossOrbs.add(
                                BossOrb(
                                    id = nextEntityId++,
                                    x = bossX - 0.04f,
                                    y = if (bossVolleyIdx % 2 == 0) groundY - 0.03f else 0.56f
                                )
                            )
                            if (stageSpec.stageNumber >= 2 && bossVolleyIdx % 3 == 0) {
                                bossOrbs.add(BossOrb(id = nextEntityId++, x = bossX - 0.09f, y = 0.67f))
                            }
                            bossAttackCooldown = (1.35f - stageSpec.difficultyFactor * 0.26f).coerceAtLeast(0.65f)
                        }
                    }
                }

                val sIter = shurikens.listIterator()
                while (sIter.hasNext()) {
                    val s = sIter.next()
                    s.x += 1.05f * dt
                    s.spinDeg = (s.spinDeg + 720f * dt) % 360f
                    if (s.x > 1.05f) sIter.remove()
                }

                val playerX = 0.18f
                val eIter = enemies.listIterator()
                while (eIter.hasNext()) {
                    val e = eIter.next()
                    e.x -= e.speed * worldSpeedBoost * dt

                    if (slashTimer > 0f && abs(e.x - (playerX + 0.09f)) < 0.13f && abs(e.y - playerY) < 0.16f) {
                        emitSparks(e.x, e.y - 0.05f, atmosphere.accentColor)
                        eIter.remove()
                        kills++
                        score += 40L
                        onScoreChanged(score)
                        continue
                    }

                    var hitByShuriken = false
                    val shIter = shurikens.listIterator()
                    while (shIter.hasNext()) {
                        val sh = shIter.next()
                        if (abs(sh.x - e.x) < 0.06f && abs(sh.y - e.y) < 0.11f) {
                            shIter.remove()
                            hitByShuriken = true
                            break
                        }
                    }
                    if (hitByShuriken) {
                        emitSparks(e.x, e.y - 0.05f, LuxuryGoldBright)
                        eIter.remove()
                        kills++
                        score += 35L
                        onScoreChanged(score)
                        continue
                    }

                    if (invulnTimer <= 0f && dashTimer <= 0f && abs(e.x - playerX) < 0.055f && abs(e.y - playerY) < 0.10f) {
                        eIter.remove()
                        hp--
                        invulnTimer = 0.9f
                        emitSparks(playerX, playerY - 0.05f, CrimsonError)
                        continue
                    }

                    if (e.x < -0.08f) eIter.remove()
                }

                val spIter = spikes.listIterator()
                while (spIter.hasNext()) {
                    val sp = spIter.next()
                    sp.x -= 0.38f * worldSpeedBoost * dt
                    if (invulnTimer <= 0f && dashTimer <= 0f && abs(sp.x - playerX) < 0.045f && playerY > groundY - 0.07f) {
                        hp--
                        invulnTimer = 0.9f
                        emitSparks(playerX, groundY - 0.04f, CrimsonError)
                    }
                    if (sp.x < -0.05f) spIter.remove()
                }

                if (bossActive) {
                    val shIter = shurikens.listIterator()
                    while (shIter.hasNext()) {
                        val sh = shIter.next()
                        if (abs(sh.x - bossX) < 0.08f && abs(sh.y - bossY) < 0.16f) {
                            shIter.remove()
                            bossHp--
                            score += 50L
                            emitSparks(bossX, bossY - 0.08f, LuxuryGoldBright)
                            onScoreChanged(score)
                        }
                    }
                    val oIter = bossOrbs.listIterator()
                    while (oIter.hasNext()) {
                        val orb = oIter.next()
                        orb.x -= (0.48f + stageSpec.difficultyFactor * 0.05f) * dt
                        if (invulnTimer <= 0f && dashTimer <= 0f && abs(orb.x - playerX) < 0.05f && abs(orb.y - playerY) < 0.09f) {
                            oIter.remove()
                            hp--
                            invulnTimer = 0.9f
                            emitSparks(playerX, playerY - 0.04f, CrimsonError)
                            continue
                        }
                        if (orb.x < -0.05f) oIter.remove()
                    }
                }

                val spkIter = sparks.listIterator()
                while (spkIter.hasNext()) {
                    val s = spkIter.next()
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    s.life -= dt * 2.8f
                    if (s.life <= 0f) spkIter.remove()
                }

                if (!bossActive && stageProgress >= 0.88f) {
                    bossActive = true
                    enemies.clear()
                    spikes.clear()
                    checkpointBanner = "FINAL BOSS: $bossName!"
                    bannerTimer = 2.4f
                }

                if (bossActive && bossHp <= 0 && !finished) {
                    finished = true
                    val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                    onGameFinished(
                        GameSessionOutcome(
                            score = score + 300L,
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = true,
                            summaryText = "${atmosphere.label}: Slayed $bossName on Stage ${stageSpec.stageNumber}!",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                        )
                    )
                } else if (hp <= 0 && !finished) {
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
                                dailyMissionCompleted = kills >= 6,
                                summaryText = "Defeated $kills guards in ${atmosphere.label}. Master Dash & Double Jump!",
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                        text = if (bossActive) "BOSS: $bossName ($bossHp HP)" else "Guards: $kills • CP $savedCheckpointIndex/${checkpoints.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (bossActive) CrimsonError else atmosphere.accentColor
                        )
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(maxHp) { idx ->
                        Surface(
                            color = if (idx < hp) EmeraldSuccess else Color.Gray.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(2.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            if (bossActive) {
                LinearProgressIndicator(
                    progress = { bossHp.toFloat() / maxBossHp.toFloat() },
                    color = CrimsonError,
                    trackColor = RoyalBlueDeep,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                    val trackY = size.height / 2f
                    drawLine(RoyalBlueDeep, Offset(0f, trackY), Offset(size.width, trackY), strokeWidth = 8f)
                    drawLine(atmosphere.accentColor, Offset(0f, trackY), Offset(size.width * (stageProgress / 0.88f).coerceIn(0f, 1f), trackY), strokeWidth = 8f)
                    checkpoints.forEach { cp ->
                        val cx = size.width * cp
                        drawCircle(
                            color = if (stageProgress >= cp) LuxuryGoldBright else ObsidianSurface,
                            radius = 7f,
                            center = Offset(cx, trackY)
                        )
                        drawCircle(
                            color = if (stageProgress >= cp) EmeraldSuccess else atmosphere.accentColor,
                            radius = 7f,
                            center = Offset(cx, trackY),
                            style = Stroke(width = 2f)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gY = groundY * h
                val animOffset = (scrollOffset * 280f) % (w / 4f)

                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.skyBottom)),
                    size = Size(w, gY)
                )

                // Full glowing moon
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(LuxuryGoldBright.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(w * 0.78f, gY * 0.28f),
                        radius = w * 0.22f
                    ),
                    radius = w * 0.22f,
                    center = Offset(w * 0.78f, gY * 0.28f)
                )
                drawCircle(
                    color = LuxuryGoldBright.copy(alpha = 0.85f),
                    radius = w * 0.08f,
                    center = Offset(w * 0.78f, gY * 0.28f)
                )

                // Parallax pagoda / ridge silhouettes
                for (i in 0..4) {
                    val px = ((i * (w / 3.5f)) - animOffset * 0.5f + w * 2f) % (w * 1.25f) - w * 0.1f
                    val mH = gY * (0.22f + (i % 2) * 0.12f)
                    val path = Path().apply {
                        moveTo(px - 110f, gY)
                        lineTo(px, gY - mH)
                        lineTo(px + 110f, gY)
                        close()
                    }
                    drawPath(path, color = atmosphere.skyTop.copy(alpha = 0.65f))
                }

                // Rooftop floor with lantern posts
                drawRect(
                    brush = Brush.verticalGradient(listOf(atmosphere.trackSurface, Color(0xFF070912))),
                    topLeft = Offset(0f, gY),
                    size = Size(w, h - gY)
                )
                drawLine(
                    color = atmosphere.horizonColor,
                    start = Offset(0f, gY),
                    end = Offset(w, gY),
                    strokeWidth = 5f
                )

                spikes.forEach { sp ->
                    val sx = sp.x * w
                    val spikePath = Path().apply {
                        moveTo(sx - 20f, gY)
                        lineTo(sx, gY - 40f)
                        lineTo(sx + 20f, gY)
                        close()
                    }
                    drawPath(spikePath, color = CrimsonError)
                    drawPath(spikePath, color = PureWhite.copy(alpha = 0.5f), style = Stroke(width = 2f))
                }

                enemies.forEach { e ->
                    val ex = e.x * w
                    val ey = e.y * h - 34f
                    drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = 26f, center = Offset(ex + 3f, ey + 5f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(if (e.isAerial) ElectricBlue else Color(0xFF8B5CF6), ObsidianSurface),
                            center = Offset(ex, ey),
                            radius = 28f
                        ),
                        radius = 25f,
                        center = Offset(ex, ey)
                    )
                    drawCircle(color = CrimsonError, radius = 7f, center = Offset(ex - 9f, ey - 4f))
                    drawCircle(color = atmosphere.accentColor, radius = 25f, center = Offset(ex, ey), style = Stroke(width = 2.5f))
                }

                if (bossActive) {
                    val bx = bossX * w
                    val by = bossY * h - 56f
                    drawCircle(color = CrimsonError.copy(alpha = 0.34f), radius = 74f, center = Offset(bx, by))
                    drawRect(color = Color(0xFF1E1B4B), topLeft = Offset(bx - 38f, by - 46f), size = Size(76f, 92f))
                    drawRect(color = LuxuryGoldBright, topLeft = Offset(bx - 38f, by - 46f), size = Size(76f, 92f), style = Stroke(width = 4.5f))
                    // Boss horns
                    val horns = Path().apply {
                        moveTo(bx - 30f, by - 46f)
                        lineTo(bx - 42f, by - 70f)
                        lineTo(bx - 16f, by - 46f)
                        moveTo(bx + 16f, by - 46f)
                        lineTo(bx + 42f, by - 70f)
                        lineTo(bx + 30f, by - 46f)
                    }
                    drawPath(horns, color = LuxuryGoldBright)
                }

                bossOrbs.forEach { orb ->
                    val ox = orb.x * w
                    val oy = orb.y * h - 24f
                    drawCircle(color = CrimsonError.copy(alpha = 0.35f), radius = 22f, center = Offset(ox, oy))
                    drawCircle(color = CrimsonError, radius = 14f, center = Offset(ox, oy))
                    drawCircle(color = PureWhite, radius = 6f, center = Offset(ox, oy))
                }

                shurikens.forEach { sh ->
                    val sx = sh.x * w
                    val sy = sh.y * h - 26f
                    rotate(degrees = sh.spinDeg, pivot = Offset(sx, sy)) {
                        drawLine(LuxuryGoldBright, Offset(sx - 16f, sy), Offset(sx + 16f, sy), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(LuxuryGoldBright, Offset(sx, sy - 16f), Offset(sx, sy + 16f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawCircle(color = atmosphere.accentColor, radius = 6f, center = Offset(sx, sy))
                    }
                }

                sparks.forEach { sp ->
                    drawCircle(
                        color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                        radius = 7f * sp.life,
                        center = Offset(sp.x * w, sp.y * h)
                    )
                }

                val px = 0.18f * w
                val py = playerY * h - 34f
                val flash = invulnTimer > 0f && ((elapsedSec * 16f).toInt() % 2 == 0)
                val ninjaColor = if (flash) PureWhite else RoyalBlue
                if (dashTimer > 0f) {
                    drawCircle(color = atmosphere.accentColor.copy(alpha = 0.28f), radius = 48f, center = Offset(px - 24f, py))
                    drawCircle(color = RoyalBlue.copy(alpha = 0.35f), radius = 26f, center = Offset(px - 34f, py))
                }
                val scarfWave = sin(elapsedSec * 18f) * 8f
                drawLine(color = CrimsonError, start = Offset(px - 6f, py - 8f), end = Offset(px - 52f, py - 2f + scarfWave), strokeWidth = 9f, cap = StrokeCap.Round)
                drawCircle(color = ninjaColor, radius = 26f, center = Offset(px, py))
                drawCircle(color = LuxuryGold, radius = 26f, center = Offset(px, py), style = Stroke(width = 3f))
                drawCircle(color = atmosphere.accentColor, radius = 6f, center = Offset(px + 10f, py - 5f))

                if (slashTimer > 0f) {
                    drawArc(
                        color = PureWhite,
                        startAngle = -68f,
                        sweepAngle = 136f,
                        useCenter = false,
                        topLeft = Offset(px + 6f, py - 52f),
                        size = Size(92f, 104f),
                        style = Stroke(width = 14f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = atmosphere.accentColor,
                        startAngle = -62f,
                        sweepAngle = 124f,
                        useCenter = false,
                        topLeft = Offset(px + 10f, py - 48f),
                        size = Size(86f, 96f),
                        style = Stroke(width = 7f, cap = StrokeCap.Round)
                    )
                }
            }

            if (checkpointBanner != null) {
                Surface(
                    color = RoyalBlueDeep.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, LuxuryGoldBright),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                        Text(checkpointBanner ?: "", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                    }
                }
            }

            if (rewardedAdsEnabled && !rewardPerkUsed && hp <= 1 && !pausedForCheckpoint) {
                Surface(
                    onClick = {
                        AdMobManager.showRewardedInGamePerk(
                            context = context,
                            enabled = true,
                            onInGamePerkGranted = {
                                rewardPerkUsed = true
                                hp = (hp + 2).coerceAtMost(maxHp)
                                invulnTimer = 2f
                            }
                        )
                    },
                    color = RoyalBlue,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, LuxuryGold),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                ) {
                    Text(
                        text = "Watch Ad: +2 HP",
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
                        modifier = Modifier.fillMaxWidth(0.86f).padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(34.dp))
                            Text("CHECKPOINT $savedCheckpointIndex READY", style = MaterialTheme.typography.titleLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            Text(
                                text = "Resume from ${(savedCheckpointProgress * 100).toInt()}% with 3 HP ($checkpointRevivesLeft revives left).",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    hp = 3.coerceAtMost(maxHp)
                                    invulnTimer = 2.5f
                                    bossActive = false
                                    enemies.clear()
                                    spikes.clear()
                                    bossOrbs.clear()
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
                                            summaryText = "Defeated $kills guards before ending Citadel run.",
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

        Surface(
            color = GamingArenaCard,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (!pausedForCheckpoint && jumpCount < 2) {
                            playerVy = -1.04f
                            jumpCount++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("ninja_jump_button")
                ) { Text("JUMP", fontWeight = FontWeight.Bold) }

                Button(
                    onClick = { if (!pausedForCheckpoint && dashTimer <= 0f) dashTimer = 0.45f },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("ninja_dash_button")
                ) { Text("DASH", fontWeight = FontWeight.Bold) }

                Button(
                    onClick = { if (!pausedForCheckpoint) slashTimer = 0.24f },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = GamingArenaBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("ninja_slash_button")
                ) { Text("SLASH", fontWeight = FontWeight.Bold) }

                Button(
                    onClick = {
                        if (!pausedForCheckpoint && shurikens.size < 4) {
                            shurikens.add(ShurikenProjectile(id = nextEntityId++, x = 0.22f, y = playerY))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = GamingArenaBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("ninja_shuriken_button")
                ) { Text("STAR", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
