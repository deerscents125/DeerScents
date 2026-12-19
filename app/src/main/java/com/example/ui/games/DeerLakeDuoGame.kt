package com.example.ui.games

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDeep
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class DuoLakeParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val color: Color,
    val size: Float
)

private data class HikerState(
    var y: Float = 0f, // 0 = dock surface, > 0 = airborne height (meters)
    var vy: Float = 0f,
    var slideTimer: Float = 0f,
    var fallen: Boolean = false,
    var invulnTimer: Float = 0f,
    var boostReady: Boolean = false
)

@Composable
fun DeerLakeDuoGame(
    stageSpec: StageSpec,
    runKey: Int,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val audio = remember { LuxuryGameAudio() }

    val layout = remember(stageSpec.stageNumber, stageSpec.deterministicSeed) {
        DeerLakeDuoEngine.generateStage(stageSpec.stageNumber, stageSpec.deterministicSeed, stageSpec.durationSec)
    }
    val atmosphere = remember(stageSpec.stageNumber, stageSpec.scenery) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, stageSpec.scenery)
    }

    var p1Name by remember { mutableStateOf("P1") }
    var p2Name by remember { mutableStateOf("P2") }
    var showNameDialog by remember { mutableStateOf(false) }

    var soloAiPartner by remember(runKey) { mutableStateOf(false) }
    var musicOn by remember { mutableStateOf(false) }
    var sfxOn by remember { mutableStateOf(true) }

    var phase by remember(runKey, layout) { mutableStateOf("PLAYING") } // PLAYING | WON | FAILED
    var distanceM by remember(runKey, layout) { mutableFloatStateOf(0f) }
    var worldTime by remember(runKey, layout) { mutableFloatStateOf(0f) }
    var sharedLives by remember(runKey, layout) { mutableIntStateOf(3) }
    var helpUsed by remember(runKey, layout) { mutableStateOf(false) }
    var dropsCollected by remember(runKey, layout) { mutableIntStateOf(0) }
    var gatesCleared by remember(runKey, layout) { mutableIntStateOf(0) }
    var score by remember(runKey, layout) { mutableLongStateOf(0L) }
    var checkpointM by remember(runKey, layout) { mutableFloatStateOf(0f) }
    var eventBanner by remember(runKey, layout) {
        mutableStateOf(
            layout.tutorialPrompt
                ?: layout.bossTitle?.let { "BOSS: $it" }
                ?: "${atmosphere.label} • ${layout.mechanic.name.replace('_', ' ')}"
        )
    }
    var startedAtMs by remember(runKey, layout) { mutableLongStateOf(System.currentTimeMillis()) }

    val p1 = remember(runKey, layout) { HikerState() }
    val p2 = remember(runKey, layout) { HikerState() }
    // Reactive snapshots so Compose HUD updates smoothly
    var p1Fallen by remember(runKey, layout) { mutableStateOf(false) }
    var p2Fallen by remember(runKey, layout) { mutableStateOf(false) }

    val collectedDropIds = remember(runKey, layout) { HashSet<Int>() }
    val resolvedObsIds = remember(runKey, layout) { HashSet<Int>() }
    val particles = remember(runKey, layout) { mutableStateListOf<DuoLakeParticle>() }

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    fun spawnBurst(nx: Float, ny: Float, color: Color, count: Int = 10) {
        repeat(count) { i ->
            val a = (2.0 * PI * i / count) + (Random.nextFloat() - 0.5f) * 0.4f
            val sp = 0.004f + Random.nextFloat() * 0.008f
            particles.add(
                DuoLakeParticle(
                    x = nx,
                    y = ny,
                    vx = (cos(a) * sp).toFloat(),
                    vy = (sin(a) * sp).toFloat() - 0.006f,
                    life = 1f,
                    color = color,
                    size = 4f + Random.nextFloat() * 5f
                )
            )
        }
    }

    fun triggerJump(hiker: HikerState, boost: Boolean = false) {
        if (phase != "PLAYING" || hiker.fallen) return
        if (hiker.y <= 0.08f) {
            hiker.vy = if (boost) 13.8f else 11.4f
            hiker.slideTimer = 0f
            audio.playJump()
        }
    }

    fun triggerSlide(hiker: HikerState) {
        if (phase != "PLAYING" || hiker.fallen) return
        if (hiker.y <= 0.35f) {
            hiker.slideTimer = 0.72f
            audio.playTap()
        } else {
            hiker.vy = -10.5f // fast drop
        }
    }

    fun triggerHelpPartner() {
        if (phase != "PLAYING" || helpUsed) return
        if (p1.fallen && !p2.fallen) {
            p1.fallen = false
            p1.invulnTimer = 2.0f
            p1.y = 1.6f
            p1.vy = 2f
            helpUsed = true
            audio.playCoopGate()
            eventBanner = "$p2Name pulled $p1Name back onto the dock!"
            spawnBurst(0.24f, 0.55f, ElectricCyan, 14)
        } else if (p2.fallen && !p1.fallen) {
            p2.fallen = false
            p2.invulnTimer = 2.0f
            p2.y = 1.6f
            p2.vy = 2f
            helpUsed = true
            audio.playCoopGate()
            eventBanner = "$p1Name pulled $p2Name back onto the dock!"
            spawnBurst(0.32f, 0.55f, LuxuryGoldBright, 14)
        }
    }

    fun computeStars(): Int = when {
        sharedLives >= 3 && dropsCollected >= layout.targetDropsFor3Stars -> 3
        sharedLives >= 2 -> 2
        else -> 1
    }

    // Core 60fps simulation loop
    LaunchedEffect(runKey, layout, phase, soloAiPartner) {
        if (phase != "PLAYING") return@LaunchedEffect
        val dt = 0.025f
        while (phase == "PLAYING") {
            delay(25L)
            worldTime += dt

            val gust = if (layout.mechanic == DuoMechanic.WIND_GUSTS) {
                (sin(worldTime * 0.9f) * 1.15f)
            } else 0f
            val speed = (layout.runSpeedMps + gust).coerceAtLeast(6.0f)
            distanceM += speed * dt

            // Checkpoint activation
            layout.checkpointsMeters.forEach { cp ->
                if (distanceM >= cp && checkpointM < cp) {
                    checkpointM = cp
                    eventBanner = "Checkpoint Saved! Keep running together!"
                    spawnBurst(0.5f, 0.4f, LuxuryGoldBright, 16)
                    audio.playCoopGate()
                }
            }

            // Update hikers physics
            listOf(p1, p2).forEach { h ->
                if (h.y > 0f || h.vy > 0f) {
                    h.y += h.vy * dt
                    h.vy -= 28.0f * dt
                    if (h.y <= 0f) {
                        h.y = 0f
                        h.vy = 0f
                    }
                }
                if (h.slideTimer > 0f) h.slideTimer = (h.slideTimer - dt).coerceAtLeast(0f)
                if (h.invulnTimer > 0f) h.invulnTimer = (h.invulnTimer - dt).coerceAtLeast(0f)
            }

            // Solo AI partner gently jumps/slides to cooperate
            if (soloAiPartner && !p2.fallen) {
                val upcoming = layout.obstacles.firstOrNull {
                    !it.isCheckpoint && it.xMeters > distanceM - 0.5f && it.xMeters < distanceM + 3.4f
                }
                if (upcoming != null && (upcoming.targetPlayer == 0 || upcoming.targetPlayer == 2)) {
                    when (upcoming.kind) {
                        DuoObstacleKind.LOW_BRANCH, DuoObstacleKind.SWINGING_LANTERN -> triggerSlide(p2)
                        DuoObstacleKind.BOOST_GAP -> triggerJump(p2, boost = true)
                        DuoObstacleKind.COOP_GATE -> {
                            // AI holds ground on the plank
                        }
                        else -> triggerJump(p2, boost = false)
                    }
                }
            }

            // Collect shared Deer Drops
            layout.drops.forEach { drop ->
                if (drop.id !in collectedDropIds && kotlin.math.abs(drop.xMeters - distanceM) < 1.5f) {
                    val p1Gets = !p1.fallen && (drop.heightOffset == 0f || p1.y > 0.35f) && (drop.lane == 0 || drop.lane == 1)
                    val p2Gets = !p2.fallen && (drop.heightOffset == 0f || p2.y > 0.35f) && (drop.lane == 0 || drop.lane == 2)
                    if (p1Gets || p2Gets) {
                        collectedDropIds.add(drop.id)
                        dropsCollected++
                        score += 35L
                        onScoreChanged(score)
                        audio.playPickup()
                        spawnBurst(0.28f, if (drop.heightOffset > 0f) 0.45f else 0.58f, LuxuryGoldBright, 8)
                    }
                }
            }

            // Evaluate obstacles
            layout.obstacles.forEach { obs ->
                if (obs.isCheckpoint || obs.id in resolvedObsIds) return@forEach
                val rel = obs.xMeters - distanceM
                if (rel < -obs.widthMeters * 0.6f) {
                    resolvedObsIds.add(obs.id)
                    score += 20L
                    onScoreChanged(score)
                    return@forEach
                }
                if (rel in -0.35f..obs.widthMeters * 0.58f) {
                    when (obs.kind) {
                        DuoObstacleKind.COOP_GATE -> {
                            // Opens cleanly if BOTH hikers are on deck together (or one is helping)
                            if (!p1.fallen && !p2.fallen && p1.y <= 0.6f && p2.y <= 0.6f) {
                                resolvedObsIds.add(obs.id)
                                gatesCleared++
                                score += 90L
                                onScoreChanged(score)
                                audio.playCoopGate()
                                eventBanner = "Co-Op Gate Opened Together! +90"
                                spawnBurst(0.32f, 0.52f, ElectricCyan, 14)
                            }
                        }

                        DuoObstacleKind.BOOST_GAP -> {
                            val boostReady = (!p1.fallen && !p2.fallen)
                            val p1Clear = p1.y > 0.65f || p1.invulnTimer > 0f || (boostReady && p1.y > 0.25f)
                            val p2Clear = p2.y > 0.65f || p2.invulnTimer > 0f || (boostReady && p2.y > 0.25f)
                            if (!p1Clear && !p1.fallen) {
                                p1.fallen = true
                                audio.playSplash()
                                spawnBurst(0.22f, 0.64f, ElectricCyan, 14)
                                eventBanner = "$p1Name splashed! Tap HELP!"
                            }
                            if (!p2Clear && !p2.fallen) {
                                p2.fallen = true
                                audio.playSplash()
                                spawnBurst(0.30f, 0.64f, ElectricCyan, 14)
                                eventBanner = "$p2Name splashed! Tap HELP!"
                            }
                        }

                        DuoObstacleKind.LOW_BRANCH, DuoObstacleKind.SWINGING_LANTERN -> {
                            val checkP1 = (obs.targetPlayer == 0 || obs.targetPlayer == 1) && !p1.fallen && p1.invulnTimer <= 0f
                            val checkP2 = (obs.targetPlayer == 0 || obs.targetPlayer == 2) && !p2.fallen && p2.invulnTimer <= 0f
                            if (checkP1 && p1.slideTimer <= 0f) {
                                p1.invulnTimer = 1.6f
                                sharedLives--
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                audio.playBump()
                                eventBanner = "$p1Name clipped a low obstacle!"
                            }
                            if (checkP2 && p2.slideTimer <= 0f) {
                                p2.invulnTimer = 1.6f
                                sharedLives--
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                audio.playBump()
                                eventBanner = "$p2Name clipped a low obstacle!"
                            }
                            resolvedObsIds.add(obs.id)
                        }

                        DuoObstacleKind.MOVING_PLATFORM -> {
                            // Safe golden timber bridge boost!
                            resolvedObsIds.add(obs.id)
                            score += 25L
                            onScoreChanged(score)
                        }

                        else -> {
                            val checkP1 = (obs.targetPlayer == 0 || obs.targetPlayer == 1) && !p1.fallen && p1.invulnTimer <= 0f
                            val checkP2 = (obs.targetPlayer == 0 || obs.targetPlayer == 2) && !p2.fallen && p2.invulnTimer <= 0f
                            if (checkP1 && p1.y <= 0.48f) {
                                if (obs.kind == DuoObstacleKind.MISSING_PLANK || obs.kind == DuoObstacleKind.FALLING_BOARD) {
                                    p1.fallen = true
                                    audio.playSplash()
                                    spawnBurst(0.22f, 0.64f, ElectricCyan, 14)
                                    eventBanner = "$p1Name fell in the lake! Tap HELP!"
                                } else {
                                    p1.invulnTimer = 1.6f
                                    sharedLives--
                                    audio.playBump()
                                    eventBanner = "$p1Name tripped! Watch the dock!"
                                }
                            }
                            if (checkP2 && p2.y <= 0.48f) {
                                if (obs.kind == DuoObstacleKind.MISSING_PLANK || obs.kind == DuoObstacleKind.FALLING_BOARD) {
                                    p2.fallen = true
                                    audio.playSplash()
                                    spawnBurst(0.30f, 0.64f, ElectricCyan, 14)
                                    eventBanner = "$p2Name fell in the lake! Tap HELP!"
                                } else {
                                    p2.invulnTimer = 1.6f
                                    sharedLives--
                                    audio.playBump()
                                    eventBanner = "$p2Name tripped! Watch the dock!"
                                }
                            }
                            if (obs.kind != DuoObstacleKind.MISSING_PLANK && obs.kind != DuoObstacleKind.FALLING_BOARD) {
                                resolvedObsIds.add(obs.id)
                            }
                        }
                    }
                }
            }

            // If a single hiker falls and Help already used, consume 1 shared life and respawn at dock edge
            if (p1.fallen && p2.fallen) {
                sharedLives = 0
            } else if ((p1.fallen || p2.fallen) && helpUsed) {
                sharedLives = (sharedLives - 1).coerceAtLeast(0)
                if (sharedLives > 0) {
                    if (p1.fallen) { p1.fallen = false; p1.invulnTimer = 2.0f }
                    if (p2.fallen) { p2.fallen = false; p2.invulnTimer = 2.0f }
                    eventBanner = "Recovered at checkpoint edge! $sharedLives lives left."
                }
            }

            p1Fallen = p1.fallen
            p2Fallen = p2.fallen

            // Update particles
            for (i in particles.lastIndex downTo 0) {
                val pt = particles[i]
                val nl = pt.life - 0.045f
                if (nl <= 0f) particles.removeAt(i)
                else particles[i] = pt.copy(x = pt.x + pt.vx, y = pt.y + pt.vy, vy = pt.vy + 0.0005f, life = nl)
            }

            // Check win/fail
            if (sharedLives <= 0) {
                audio.playFail()
                phase = "FAILED"
            } else if (distanceM >= layout.totalMeters) {
                score += sharedLives * 180L + gatesCleared * 60L + dropsCollected * 20L
                onScoreChanged(score)
                audio.playVictory()
                phase = "WON"
            }
        }
    }

    val progress = (distanceM / layout.totalMeters).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        // Full-bleed 2.5D layered parallax mountain lake canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.44f
            val deckY = h * 0.66f

            // Sky gradient from StageCatalog atmosphere
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(atmosphere.skyTop, atmosphere.skyBottom, atmosphere.horizonColor.copy(alpha = 0.65f)),
                    startY = 0f,
                    endY = horizonY + h * 0.08f
                ),
                size = Size(w, horizonY + h * 0.08f)
            )

            // Moon / Sun halo
            val orbCenter = Offset(w * 0.72f, h * 0.21f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(LuxuryGoldBright.copy(alpha = 0.48f), Color.Transparent),
                    center = orbCenter,
                    radius = w * 0.22f
                ),
                radius = w * 0.22f,
                center = orbCenter
            )
            drawCircle(
                color = if (layout.mechanic == DuoMechanic.LANTERN_NIGHT) Color(0xFFFFF4C8) else LuxuryGoldBright,
                radius = w * 0.055f,
                center = orbCenter
            )

            // Far & near parallax mountain ranges
            fun drawMountainLayer(scrollFactor: Float, baseOffset: Float, peakH: Float, color: Color) {
                val shift = (distanceM * scrollFactor) % (w * 0.5f)
                val p = Path().apply {
                    moveTo(-w, horizonY)
                    var x = -w * 0.5f - shift
                    var idx = 0
                    while (x < w * 1.4f) {
                        val heightMod = if (idx % 2 == 0) peakH else peakH * 0.64f
                        lineTo(x + w * 0.14f, horizonY - heightMod - baseOffset)
                        lineTo(x + w * 0.28f, horizonY)
                        x += w * 0.28f
                        idx++
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p, color = color)
            }
            drawMountainLayer(2.2f, 18f, h * 0.18f, atmosphere.skyBottom.copy(alpha = 0.75f))
            drawMountainLayer(5.4f, 0f, h * 0.12f, atmosphere.trackSurface.copy(alpha = 0.92f))

            // Calm shimmering lake water
            val tideRise = if (layout.mechanic == DuoMechanic.RISING_WATER) {
                (sin(worldTime * 1.6f) * 14f) - 18f
            } else 0f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(atmosphere.trackSurface, Color(0xFF041522), ObsidianBlack),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY + tideRise),
                size = Size(w, h - horizonY - tideRise)
            )
            // Lake shimmer ripples
            repeat(12) { idx ->
                val ry = horizonY + 26f + idx * (h * 0.036f)
                val rw = w * (0.12f + (idx % 3) * 0.06f)
                val rx = ((w * 0.5f + idx * 83f - distanceM * (18f + idx * 2f)) % (w + rw)) - rw * 0.5f
                drawLine(
                    color = atmosphere.horizonColor.copy(alpha = 0.16f),
                    start = Offset(rx, ry),
                    end = Offset(rx + rw, ry),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }

            // Wooden dock perspective planks + pilings
            val meterPx = w * 0.072f
            fun worldToX(wm: Float): Float = w * 0.24f + (wm - distanceM) * meterPx

            // Support pilings
            val firstPiling = (distanceM / 6f).toInt() * 6f
            var pm = firstPiling - 6f
            while (pm < distanceM + 18f) {
                val px = worldToX(pm)
                drawRect(
                    color = Color(0xFF3E2614),
                    topLeft = Offset(px - 6f, deckY + 12f),
                    size = Size(12f, h - deckY)
                )
                pm += 6f
            }

            // Main timber dock surface with missing plank cutouts
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF8B5E34), Color(0xFF5C3A1E))),
                topLeft = Offset(0f, deckY),
                size = Size(w, 24f)
            )
            drawLine(
                color = LuxuryGold.copy(alpha = 0.55f),
                start = Offset(0f, deckY),
                end = Offset(w, deckY),
                strokeWidth = 3f
            )

            // Plank seams
            val firstPlank = (distanceM / 1.1f).toInt() * 1.1f
            var pl = firstPlank - 1.1f
            while (pl < distanceM + 16f) {
                val px = worldToX(pl)
                drawLine(Color(0xFF3A2311), Offset(px, deckY), Offset(px, deckY + 24f), strokeWidth = 2f)
                pl += 1.1f
            }

            // Giant Pike Boss silhouette lurking/leaping on every 100th stage
            if (layout.isBossPike) {
                val pikeX = w * 0.14f + sin(worldTime * 2.1f) * 26f
                val pikeArc = sin(worldTime * 1.7f).coerceAtLeast(0f)
                val pikeY = deckY + 46f - pikeArc * 115f
                drawOval(
                    color = Color(0xFF0A2433),
                    topLeft = Offset(pikeX - 48f, pikeY - 18f),
                    size = Size(96f, 36f)
                )
                drawOval(
                    color = ElectricCyan.copy(alpha = 0.65f),
                    topLeft = Offset(pikeX - 48f, pikeY - 18f),
                    size = Size(96f, 36f),
                    style = Stroke(2.5f)
                )
                drawCircle(LuxuryGoldBright, radius = 5f, center = Offset(pikeX + 26f, pikeY - 4f))
            }

            // Obstacles
            layout.obstacles.forEach { obs ->
                val ox = worldToX(obs.xMeters)
                if (ox < -120f || ox > w + 140f) return@forEach
                val ow = (obs.widthMeters * meterPx).coerceAtLeast(28f)

                when (obs.kind) {
                    DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.BOOST_GAP -> {
                        // Cut out dock section showing shimmering lake below
                        drawRect(
                            color = atmosphere.trackSurface,
                            topLeft = Offset(ox - ow * 0.5f, deckY - 1f),
                            size = Size(ow, 28f)
                        )
                        val glow = if (obs.kind == DuoObstacleKind.BOOST_GAP) LuxuryGoldBright else ElectricCyan
                        drawLine(glow.copy(alpha = 0.65f), Offset(ox - ow * 0.5f, deckY), Offset(ox - ow * 0.5f, deckY + 26f), 4f)
                        drawLine(glow.copy(alpha = 0.65f), Offset(ox + ow * 0.5f, deckY), Offset(ox + ow * 0.5f, deckY + 26f), 4f)
                    }

                    DuoObstacleKind.FALLING_BOARD -> {
                        val wobble = sin(worldTime * 12f) * 4f
                        drawRect(
                            color = Color(0xFFB36B2C),
                            topLeft = Offset(ox - ow * 0.5f, deckY + wobble),
                            size = Size(ow, 20f)
                        )
                    }

                    DuoObstacleKind.ROLLING_LOG -> {
                        drawCircle(Color(0xFF6B3F1E), radius = 18f, center = Offset(ox, deckY - 16f))
                        drawCircle(LuxuryGold, radius = 18f, center = Offset(ox, deckY - 16f), style = Stroke(2.2f))
                    }

                    DuoObstacleKind.LOW_BRANCH -> {
                        drawRoundRect(
                            color = Color(0xFF214A2B),
                            topLeft = Offset(ox - ow * 0.5f, deckY - 82f),
                            size = Size(ow, 34f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = LuxuryGold.copy(alpha = 0.6f),
                            topLeft = Offset(ox - ow * 0.5f, deckY - 82f),
                            size = Size(ow, 34f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(2f)
                        )
                    }

                    DuoObstacleKind.SWINGING_LANTERN -> {
                        val swing = sin(worldTime * 3.5f + obs.id) * 16f
                        drawLine(LuxuryGold.copy(alpha = 0.6f), Offset(ox, deckY - 135f), Offset(ox + swing, deckY - 64f), 2.5f)
                        drawCircle(LuxuryGoldBright, radius = 13f, center = Offset(ox + swing, deckY - 64f))
                    }

                    DuoObstacleKind.JUMPING_FISH -> {
                        val fy = deckY - 8f - (sin(worldTime * 4.2f + obs.id).coerceAtLeast(0f) * 62f)
                        drawOval(ElectricCyan, topLeft = Offset(ox - 18f, fy - 10f), size = Size(36f, 20f))
                    }

                    DuoObstacleKind.COOP_GATE -> {
                        // Heavy royal gate requiring both players on the golden plank
                        val isOpen = obs.id in resolvedObsIds
                        val lift = if (isOpen) -82f else 0f
                        drawRoundRect(
                            color = if (isOpen) EmeraldSuccess.copy(alpha = 0.55f) else LuxuryGold,
                            topLeft = Offset(ox - 14f, deckY - 96f + lift),
                            size = Size(28f, 96f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRect(
                            color = ElectricCyan.copy(alpha = 0.8f),
                            topLeft = Offset(ox - 42f, deckY - 4f),
                            size = Size(84f, 8f)
                        )
                    }

                    DuoObstacleKind.MOVING_PLATFORM -> {
                        val tint = if (obs.isCheckpoint) LuxuryGoldBright else ElectricCyan
                        drawRect(tint.copy(alpha = 0.7f), Offset(ox - ow * 0.5f, deckY - 4f), Size(ow, 8f))
                        if (obs.isCheckpoint) {
                            drawLine(LuxuryGoldBright, Offset(ox, deckY), Offset(ox, deckY - 90f), 4f)
                            drawCircle(LuxuryGoldBright, radius = 9f, center = Offset(ox, deckY - 90f))
                        }
                    }
                }
            }

            // Shared Deer Drops (glowing gold dew drops)
            layout.drops.forEach { drop ->
                if (drop.id in collectedDropIds) return@forEach
                val dx = worldToX(drop.xMeters)
                if (dx < -40f || dx > w + 40f) return@forEach
                val bob = sin(worldTime * 4f + drop.id) * 5f
                val dy = deckY - (if (drop.heightOffset > 0f) 76f else 28f) + bob
                drawCircle(LuxuryGoldBright.copy(alpha = 0.35f), radius = 14f, center = Offset(dx, dy))
                drawCircle(LuxuryGoldBright, radius = 7.5f, center = Offset(dx, dy))
                drawCircle(PureWhite, radius = 3f, center = Offset(dx - 2f, dy - 2f))
            }

            // Draw both hikers with stride & cape colors
            fun drawHiker(hiker: HikerState, xPos: Float, capeColor: Color, badgeColor: Color) {
                if (hiker.fallen) return
                val bob = if (hiker.y <= 0.05f) kotlin.math.abs(sin(worldTime * 11f)) * 5f else 0f
                val bodyH = if (hiker.slideTimer > 0f) 26f else 48f
                val footY = deckY - hiker.y * 20f
                val headY = footY - bodyH - 12f - bob

                // Lantern glow in Lantern Night mechanic
                if (layout.mechanic == DuoMechanic.LANTERN_NIGHT) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(LuxuryGoldBright.copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(xPos, headY + 18f),
                            radius = 96f
                        ),
                        radius = 96f,
                        center = Offset(xPos, headY + 18f)
                    )
                }

                // Cape & body
                val alpha = if (hiker.invulnTimer > 0f) 0.58f else 1f
                drawRoundRect(
                    color = capeColor.copy(alpha = alpha),
                    topLeft = Offset(xPos - 13f, footY - bodyH - bob),
                    size = Size(26f, bodyH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawCircle(color = badgeColor.copy(alpha = alpha), radius = 11f, center = Offset(xPos, headY))
                drawCircle(color = PureWhite.copy(alpha = 0.7f * alpha), radius = 11f, center = Offset(xPos, headY), style = Stroke(2f))
            }
            drawHiker(p1, w * 0.21f, ElectricCyan, Color(0xFF0E4A8C))
            drawHiker(p2, w * 0.28f, LuxuryGoldBright, Color(0xFF7A5600))

            // Wind gusts or fog atmosphere overlay
            if (layout.mechanic == DuoMechanic.WIND_GUSTS) {
                repeat(6) { i ->
                    val y = h * (0.28f + i * 0.08f)
                    val x = w - ((worldTime * 340f + i * 190f) % (w + 180f))
                    drawLine(PureWhite.copy(alpha = 0.22f), Offset(x, y), Offset(x + 90f, y), 2.5f)
                }
            } else if (layout.mechanic == DuoMechanic.LAKE_FOG) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, PureWhite.copy(alpha = 0.16f), PureWhite.copy(alpha = 0.28f)),
                        startY = horizonY - 40f,
                        endY = deckY + 60f
                    )
                )
            }

            // Gold dust motes & burst particles
            repeat(10) { i ->
                val gx = ((i * 113f + worldTime * 18f) % w)
                val gy = ((i * 67f + sin(worldTime + i) * 20f) % horizonY)
                drawCircle(LuxuryGoldBright.copy(alpha = 0.35f), radius = 2.6f, center = Offset(gx, gy))
            }
            particles.forEach { pt ->
                drawCircle(
                    color = pt.color.copy(alpha = pt.life.coerceIn(0f, 1f)),
                    radius = pt.size * pt.life,
                    center = Offset(pt.x * w, pt.y * h)
                )
            }
        }

        // Split-screen invisible swipe/tap zones: Left half = P1, Right half = P2
        if (phase == "PLAYING") {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(runKey) {
                            detectVerticalDragGestures(
                                onDragEnd = {},
                                onVerticalDrag = { _, dragAmount ->
                                    if (dragAmount < -18f) triggerJump(p1, boost = false)
                                    else if (dragAmount > 18f) triggerSlide(p1)
                                }
                            )
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(runKey, soloAiPartner) {
                            detectVerticalDragGestures(
                                onDragEnd = {},
                                onVerticalDrag = { _, dragAmount ->
                                    if (soloAiPartner) {
                                        if (dragAmount < -18f) triggerJump(p1, boost = false)
                                        else if (dragAmount > 18f) triggerSlide(p1)
                                    } else {
                                        if (dragAmount < -18f) triggerJump(p2, boost = false)
                                        else if (dragAmount > 18f) triggerSlide(p2)
                                    }
                                }
                            )
                        }
                )
            }
        }

        // Top HUD overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STAGE ${stageSpec.stageNumber} • ${if (layout.isBossPike) "BOSS PIKE" else "LAKE DUO"}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = LuxuryGoldBright,
                            fontFamily = CormorantGaramondFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "$dropsCollected Drops • $score pts",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = PureWhite,
                            fontFamily = JetBrainsMonoFamily
                        )
                    )
                }

                // Shared 3 lives
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .border(1.dp, LuxuryGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = if (idx < sharedLives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (idx < sharedLives) CrimsonError else PureWhite.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { soloAiPartner = !soloAiPartner },
                    modifier = Modifier.testTag("lake_solo_toggle")
                ) {
                    Icon(
                        imageVector = if (soloAiPartner) Icons.Filled.Person else Icons.Filled.Groups,
                        contentDescription = "Toggle Solo AI Partner",
                        tint = if (soloAiPartner) ElectricCyan else LuxuryGoldBright
                    )
                }
                IconButton(
                    onClick = {
                        musicOn = !musicOn
                        audio.setMusic(musicOn, LuxuryGameAudio.AmbientTheme.MOUNTAIN_LAKE)
                    }
                ) {
                    Icon(
                        imageVector = if (musicOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "Toggle lake music",
                        tint = if (musicOn) LuxuryGoldBright else PureWhite.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = {
                        sfxOn = !sfxOn
                        audio.sfxEnabled = sfxOn
                    }
                ) {
                    Icon(
                        imageVector = if (sfxOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle sound effects",
                        tint = if (sfxOn) ElectricCyan else PureWhite.copy(alpha = 0.6f)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = LuxuryGoldBright,
                trackColor = ObsidianBlack.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBlack.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eventBanner,
                        style = MaterialTheme.typography.labelSmall.copy(color = PureWhite),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showNameDialog = true }) {
                        Text("$p1Name & $p2Name", color = LuxuryGoldBright, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Bottom split control pads + central Help Pull-Up button
        if (phase == "PLAYING") {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // P1 Pad (Left half)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p1Name, style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { triggerJump(p1, boost = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3F6E).copy(alpha = 0.88f)),
                            modifier = Modifier.height(48.dp).testTag("lake_p1_jump")
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "P1 Jump", tint = ElectricCyan)
                        }
                        Button(
                            onClick = { triggerSlide(p1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3F6E).copy(alpha = 0.88f)),
                            modifier = Modifier.height(48.dp).testTag("lake_p1_slide")
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "P1 Slide", tint = ElectricCyan)
                        }
                    }
                }

                // Center Help Pull-Up (once per stage when one player falls)
                if ((p1Fallen || p2Fallen) && !helpUsed) {
                    Button(
                        onClick = { triggerHelpPartner() },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp).testTag("lake_help_button")
                    ) {
                        Text("HELP!", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBlack.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = if (soloAiPartner) "AI Partner" else "Split Co-Op",
                            style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.75f)),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // P2 Pad (Right half)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (soloAiPartner) "AI ($p2Name)" else p2Name, style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { triggerJump(p2, boost = false) },
                            enabled = !soloAiPartner,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A4008).copy(alpha = 0.88f)),
                            modifier = Modifier.height(48.dp).testTag("lake_p2_jump")
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "P2 Jump", tint = LuxuryGoldBright)
                        }
                        Button(
                            onClick = { triggerSlide(p2) },
                            enabled = !soloAiPartner,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A4008).copy(alpha = 0.88f)),
                            modifier = Modifier.height(48.dp).testTag("lake_p2_slide")
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "P2 Slide", tint = LuxuryGoldBright)
                        }
                    }
                }
            }
        }

        // Player names dialog
        if (showNameDialog) {
            AlertDialog(
                onDismissRequest = { showNameDialog = false },
                containerColor = ObsidianSurface,
                title = { Text("Hiker Names", color = LuxuryGoldBright) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = p1Name, onValueChange = { p1Name = it.take(12) }, label = { Text("Player 1 Name") }, singleLine = true)
                        OutlinedTextField(value = p2Name, onValueChange = { p2Name = it.take(12) }, label = { Text("Player 2 Name") }, singleLine = true)
                    }
                },
                confirmButton = {
                    Button(onClick = { showNameDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep)) {
                        Text("Save")
                    }
                }
            )
        }

        // Win / Fail Result Overlay with Shareable Card
        AnimatedVisibility(
            visible = phase != "PLAYING",
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            val won = phase == "WON"
            val stars = if (won) computeStars() else 0
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.84f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(2.dp, if (won) LuxuryGoldBright else CrimsonError),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (won) LuxuryGoldBright else CrimsonError,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (won) "Dock Crossed!" else "Splashed Out",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CormorantGaramondFamily,
                                color = if (won) LuxuryGoldBright else CrimsonError,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "$p1Name & $p2Name • Stage ${stageSpec.stageNumber}",
                            style = MaterialTheme.typography.titleSmall.copy(color = PureWhite)
                        )
                        if (won) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = if (idx < stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = null,
                                        tint = if (idx < stars) LuxuryGoldBright else PureWhite.copy(alpha = 0.25f),
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Drops: $dropsCollected • Gates: $gatesCleared • Score: $score",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = ElectricCyan,
                                fontFamily = JetBrainsMonoFamily
                            ),
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = {
                                val text = "DEER SCENTS • DEER LAKE DUO\n" +
                                    "$p1Name & $p2Name ${if (won) "CLEARED" else "played"} Stage ${stageSpec.stageNumber}!\n" +
                                    "Stars: ${stars}/3 • Deer Drops: $dropsCollected • Co-Op Gates: $gatesCleared • Score: $score"
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Co-Op Result"))
                            },
                            border = BorderStroke(1.dp, ElectricCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Duo Result Card")
                        }
                        Button(
                            onClick = {
                                val elapsed = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(5L)
                                onGameFinished(
                                    GameSessionOutcome(
                                        score = score,
                                        coinsEarned = if (won) 1L else 0L,
                                        victory = won,
                                        dailyMissionCompleted = won,
                                        summaryText = if (won) {
                                            "$p1Name & $p2Name crossed Stage ${stageSpec.stageNumber} ($stars★, $dropsCollected Deer Drops)"
                                        } else {
                                            "Reached ${distanceM.toInt()}m / ${layout.totalMeters.toInt()}m with $dropsCollected Deer Drops"
                                        },
                                        nextUnlockedStage = if (won) (stageSpec.stageNumber + 1L).coerceAtMost(1000L) else stageSpec.stageNumber.toLong(),
                                        completedStageNumber = if (won) stageSpec.stageNumber.toLong() else 0L,
                                        playtimeSec = elapsed
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (won) LuxuryGold else ElectricCyan,
                                contentColor = RoyalBlueDeep
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lake_finish_continue_button")
                        ) {
                            Text(if (won) "Claim Progress (+1 Coin First Clear)" else "Save & Exit", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
