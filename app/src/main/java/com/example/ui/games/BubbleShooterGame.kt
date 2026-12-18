package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class GridBubble(
    var row: Int,
    val col: Int,
    var colorIndex: Int // 0..5 normal, 99 = bomb
)

internal object BubbleShooterLevelGenerator {
    fun generateWaveGrid(spec: StageSpec, waveIndex: Int, cols: Int = 8): List<GridBubble> {
        val rng = Random(spec.deterministicSeed xor (waveIndex.toLong() * 7919L + 13L))
        val colorCount = when {
            spec.difficultyFactor > 1.35f -> 6
            spec.stageNumber >= 2 -> 5
            else -> 4
        }
        val initialRows = when {
            spec.tier == StageTier.BOSS_100 -> 6
            spec.tier == StageTier.SPECIAL_10 -> 5
            spec.stageNumber >= 3 || waveIndex >= 1 -> 5
            else -> 4
        }
        val formation = (spec.stageNumber - 1 + waveIndex) % 6
        val list = mutableListOf<GridBubble>()
        for (r in 0 until initialRows) {
            for (c in 0 until cols) {
                if (r % 2 == 1 && c == cols - 1) continue
                val includeCell = when (formation) {
                    0 -> true // Full bastion
                    1 -> !(r >= 2 && (c == 3 || c == 4)) // Twin citadel pillars
                    2 -> c >= (r / 2) && c <= (cols - 1 - r / 2) // Inverted pyramid
                    3 -> (r + c) % 2 == 0 || r <= 1 // Diamond crown lattice
                    4 -> abs(c - (cols - 1) / 2f) >= (r * 0.45f) // Chevron wings
                    else -> r == 0 || c % 2 == r % 2 // Royal checker vault
                }
                if (!includeCell) continue

                val color = when {
                    spec.tier == StageTier.BOSS_100 && r == initialRows - 1 && c % 2 == 0 -> (waveIndex + c) % colorCount
                    formation == 2 -> ((r / 2) + waveIndex) % colorCount
                    formation == 4 -> (c / 2 + waveIndex) % colorCount
                    else -> rng.nextInt(colorCount)
                }
                list.add(GridBubble(r, c, color))
            }
        }
        return list
    }

    fun pickDeterministicOrb(spec: StageSpec, waveIndex: Int, turn: Int): Int {
        val colorCount = when {
            spec.difficultyFactor > 1.35f -> 6
            spec.stageNumber >= 2 -> 5
            else -> 4
        }
        if (turn > 0 && turn % 7 == 0) return 99
        val rng = Random(spec.deterministicSeed xor (waveIndex.toLong() * 131L + turn.toLong() * 31L))
        return rng.nextInt(colorCount)
    }
}

private data class FlyingBubble(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorIndex: Int
)

private data class PopBurst(
    val x: Float,
    val y: Float,
    val color: Color,
    var life: Float = 1f
)

private val BUBBLE_PALETTE = listOf(
    ElectricBlue,
    LuxuryGold,
    ElectricCyan,
    EmeraldSuccess,
    Color(0xFFE53935),
    Color(0xFFAB47BC)
)

@Composable
fun BubbleShooterGame(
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
    val cols = 8
    val maxRows = 11
    val dangerRow = maxRows - 2
    val totalWaves = stageSpec.checkpointCount + 1
    val totalShotsBudget = (stageSpec.secondaryLimitValue - 3).coerceAtLeast(14) + (totalWaves - 1) * 11
    val dropPressureInterval = if (stageSpec.stageNumber >= 2) 6 else 9

    val grid = remember(runKey) { mutableStateListOf<GridBubble>() }
    val popBursts = remember(runKey) { mutableStateListOf<PopBurst>() }
    var flying by remember(runKey) { mutableStateOf<FlyingBubble?>(null) }
    var aimAngleRad by remember(runKey) { mutableFloatStateOf(-Math.PI.toFloat() / 2f) }
    var currentWave by remember(runKey) { mutableIntStateOf(0) }
    var currentColor by remember(runKey) { mutableIntStateOf(0) }
    var nextColor by remember(runKey) { mutableIntStateOf(1) }
    var shotsLeft by remember(runKey) { mutableIntStateOf(totalShotsBudget) }
    var shotsInWave by remember(runKey) { mutableIntStateOf(0) }
    var turnCount by remember(runKey) { mutableIntStateOf(0) }
    var poppedCount by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableLongStateOf(0L) }
    var comboCount by remember(runKey) { mutableIntStateOf(0) }
    var rewardPerkUsed by remember(runKey) { mutableStateOf(false) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var elapsedSec by remember(runKey) { mutableFloatStateOf(0f) }

    var savedCheckpointIndex by remember(runKey) { mutableIntStateOf(0) }
    var checkpointRevivesLeft by remember(runKey) { mutableIntStateOf(1) }
    var pausedForCheckpoint by remember(runKey) { mutableStateOf(false) }
    var waveBanner by remember(runKey) { mutableStateOf<String?>(null) }
    var waveBannerTimer by remember(runKey) { mutableFloatStateOf(0f) }

    var canvasWidthPx by remember(runKey) { mutableFloatStateOf(900f) }
    var canvasHeightPx by remember(runKey) { mutableFloatStateOf(1100f) }

    fun bubbleCenter(row: Int, col: Int, w: Float): Offset {
        val radius = w / (cols * 2f + 1f)
        val xOffset = if (row % 2 == 1) radius else 0f
        val cx = radius + col * (radius * 2f) + xOffset
        val cy = radius + row * (radius * 1.78f)
        return Offset(cx, cy)
    }

    fun loadWave(waveIdx: Int) {
        grid.clear()
        grid.addAll(BubbleShooterLevelGenerator.generateWaveGrid(stageSpec, waveIdx, cols))
        shotsInWave = 0
        currentColor = BubbleShooterLevelGenerator.pickDeterministicOrb(stageSpec, waveIdx, turnCount + 1)
        nextColor = BubbleShooterLevelGenerator.pickDeterministicOrb(stageSpec, waveIdx, turnCount + 2)
    }

    LaunchedEffect(runKey) {
        currentWave = 0
        loadWave(0)
        waveBanner = "STAGE ${stageSpec.stageNumber} • ${atmosphere.label.uppercase()}"
        waveBannerTimer = 2.2f
    }

    fun neighborsOf(r: Int, c: Int): List<Pair<Int, Int>> {
        val even = r % 2 == 0
        val deltas = if (even) {
            listOf(0 to -1, 0 to 1, -1 to -1, -1 to 0, 1 to -1, 1 to 0)
        } else {
            listOf(0 to -1, 0 to 1, -1 to 0, -1 to 1, 1 to 0, 1 to 1)
        }
        return deltas.map { (dr, dc) -> (r + dr) to (c + dc) }
            .filter { (nr, nc) -> nr in 0 until maxRows && nc in 0 until cols }
    }

    fun resolveSnapAndPop(landedRow: Int, landedCol: Int, orbColor: Int) {
        val r = landedRow.coerceIn(0, maxRows - 1)
        val c = landedCol.coerceIn(0, cols - 1)
        val cellOccupied = grid.any { it.row == r && it.col == c }
        if (!cellOccupied) {
            grid.add(GridBubble(r, c, orbColor))
        }

        val toRemove = mutableSetOf<Pair<Int, Int>>()
        if (orbColor == 99) {
            toRemove.add(r to c)
            neighborsOf(r, c).forEach { n ->
                toRemove.add(n)
                neighborsOf(n.first, n.second).forEach { toRemove.add(it) }
            }
        } else {
            val queue = ArrayDeque<Pair<Int, Int>>()
            val visited = mutableSetOf<Pair<Int, Int>>()
            queue.add(r to c)
            visited.add(r to c)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (n in neighborsOf(cur.first, cur.second)) {
                    if (n !in visited) {
                        val b = grid.firstOrNull { it.row == n.first && it.col == n.second }
                        if (b != null && b.colorIndex == orbColor) {
                            visited.add(n)
                            queue.add(n)
                        }
                    }
                }
            }
            if (visited.size >= 3) {
                toRemove.addAll(visited)
            }
        }

        if (toRemove.isNotEmpty()) {
            val removedBubbles = grid.filter { (it.row to it.col) in toRemove }
            removedBubbles.forEach { b ->
                val center = bubbleCenter(b.row, b.col, canvasWidthPx)
                val col = if (b.colorIndex == 99) LuxuryGoldBright else BUBBLE_PALETTE[b.colorIndex % BUBBLE_PALETTE.size]
                popBursts.add(PopBurst(center.x, center.y, col))
            }
            grid.removeAll { (it.row to it.col) in toRemove }

            val anchored = mutableSetOf<Pair<Int, Int>>()
            val q = ArrayDeque<Pair<Int, Int>>()
            grid.filter { it.row == 0 }.forEach {
                val p = it.row to it.col
                anchored.add(p)
                q.add(p)
            }
            while (q.isNotEmpty()) {
                val cur = q.removeFirst()
                for (n in neighborsOf(cur.first, cur.second)) {
                    if (n !in anchored && grid.any { it.row == n.first && it.col == n.second }) {
                        anchored.add(n)
                        q.add(n)
                    }
                }
            }
            val floating = grid.filter { (it.row to it.col) !in anchored }
            floating.forEach { b ->
                val center = bubbleCenter(b.row, b.col, canvasWidthPx)
                popBursts.add(PopBurst(center.x, center.y, LuxuryGoldBright))
            }
            val floatingCount = floating.size
            grid.removeAll(floating)

            val totalCleared = toRemove.size + floatingCount
            comboCount++
            poppedCount += totalCleared
            score += totalCleared * 28L + comboCount * 40L
            onScoreChanged(score)
        } else {
            comboCount = 0
            // Pressure drop: on non-pop shots, periodically push ceiling down
            if (shotsInWave > 0 && shotsInWave % dropPressureInterval == 0 && grid.isNotEmpty()) {
                grid.forEach { it.row += 1 }
                waveBanner = "CEILING PRESSURE! Clear rows fast!"
                waveBannerTimer = 1.6f
            }
        }

        val breachedDanger = grid.any { it.row >= dangerRow }
        if (breachedDanger && !finished) {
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
                        dailyMissionCompleted = poppedCount >= 20,
                        summaryText = "Orbs breached the danger barrier on Wave ${currentWave + 1}/$totalWaves!",
                        completedStageNumber = 0L,
                        playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                    )
                )
            }
            return
        }

        if (grid.isEmpty() && !finished) {
            if (currentWave + 1 < totalWaves) {
                currentWave++
                savedCheckpointIndex = currentWave
                shotsLeft += 9
                waveBanner = "CHECKPOINT $savedCheckpointIndex • +9 Shots"
                waveBannerTimer = 2.4f
                score += 180L
                onScoreChanged(score)
                loadWave(currentWave)
            } else {
                finished = true
                val bonus = shotsLeft * 25L
                val nextStage = (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages)
                onGameFinished(
                    GameSessionOutcome(
                        score = score + bonus + 320L,
                        coinsEarned = 1L,
                        victory = true,
                        nextUnlockedStage = nextStage.toLong(),
                        dailyMissionCompleted = true,
                        summaryText = "${atmosphere.label}: Cleared all $totalWaves crystal waves ($shotsLeft shots spared)!",
                        completedStageNumber = stageSpec.stageNumber.toLong(),
                        playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                    )
                )
            }
        } else if (shotsLeft <= 0 && !finished) {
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
                        dailyMissionCompleted = poppedCount >= 25,
                        summaryText = "Out of shots on Wave ${currentWave + 1}/$totalWaves. Popped $poppedCount orbs.",
                        completedStageNumber = 0L,
                        playtimeSec = elapsedSec.toLong().coerceAtLeast(1L)
                    )
                )
            }
        }
    }

    fun fireBubble() {
        if (flying != null || shotsLeft <= 0 || finished || pausedForCheckpoint) return
        val w = canvasWidthPx
        val h = canvasHeightPx
        val speed = w * 1.72f
        val startX = w / 2f
        val startY = h - 72f
        flying = FlyingBubble(
            x = startX,
            y = startY,
            vx = cos(aimAngleRad) * speed,
            vy = sin(aimAngleRad) * speed,
            colorIndex = currentColor
        )
        shotsLeft--
        shotsInWave++
        turnCount++
        currentColor = nextColor
        nextColor = BubbleShooterLevelGenerator.pickDeterministicOrb(stageSpec, currentWave, turnCount + 2)
    }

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
                if (waveBannerTimer > 0f) {
                    waveBannerTimer = (waveBannerTimer - dt).coerceAtLeast(0f)
                    if (waveBannerTimer <= 0f) waveBanner = null
                }

                // Animate pop rings
                val bIter = popBursts.listIterator()
                while (bIter.hasNext()) {
                    val burst = bIter.next()
                    burst.life -= dt * 3.1f
                    if (burst.life <= 0f) bIter.remove()
                }

                val f = flying ?: return@withFrameNanos
                val w = canvasWidthPx
                val radius = w / (cols * 2f + 1f)
                f.x += f.vx * dt
                f.y += f.vy * dt
                if (f.x <= radius) {
                    f.x = radius
                    f.vx = abs(f.vx)
                } else if (f.x >= w - radius) {
                    f.x = w - radius
                    f.vx = -abs(f.vx)
                }

                var hit = f.y <= radius + 4f
                if (!hit) {
                    for (b in grid) {
                        val center = bubbleCenter(b.row, b.col, w)
                        if (hypot(f.x - center.x, f.y - center.y) <= radius * 1.80f) {
                            hit = true
                            break
                        }
                    }
                }
                if (hit) {
                    val estRow = ((f.y - radius) / (radius * 1.78f)).roundToInt().coerceIn(0, maxRows - 1)
                    val xShift = if (estRow % 2 == 1) radius else 0f
                    val estCol = ((f.x - radius - xShift) / (radius * 2f)).roundToInt().coerceIn(0, cols - 1)
                    val color = f.colorIndex
                    flying = null
                    resolveSnapAndPop(estRow, estCol, color)
                }
            }
        }
    }

    val waveProgress = (currentWave.toFloat() / totalWaves.toFloat()).coerceIn(0f, 1f)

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stageSpec.title} • ${atmosphere.label}",
                    style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "SHOTS: $shotsLeft",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (shotsLeft <= 4) CrimsonError else atmosphere.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Wave ${currentWave + 1}/$totalWaves (CP $savedCheckpointIndex) • Popped: $poppedCount",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite)
                )
                Text(
                    text = if (currentColor == 99) "BOMB ORB!" else "Combo x${comboCount.coerceAtLeast(1)} • Drop/${dropPressureInterval}",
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
                drawLine(atmosphere.accentColor, Offset(0f, trackY), Offset(size.width * waveProgress, trackY), strokeWidth = 8f)
                stageSpec.checkpointFractions.forEachIndexed { idx, cp ->
                    val cx = size.width * cp
                    val reached = savedCheckpointIndex > idx
                    drawCircle(
                        color = if (reached) LuxuryGoldBright else ObsidianSurface,
                        radius = 7f,
                        center = Offset(cx, trackY)
                    )
                    drawCircle(
                        color = if (reached) EmeraldSuccess else atmosphere.accentColor,
                        radius = 7f,
                        center = Offset(cx, trackY),
                        style = Stroke(width = 2f)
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
                        detectDragGestures(
                            onDrag = { change, _ ->
                                if (pausedForCheckpoint) return@detectDragGestures
                                change.consume()
                                val sx = size.width / 2f
                                val sy = size.height - 72f
                                aimAngleRad = atan2(change.position.y - sy, change.position.x - sx).coerceIn(-2.85f, -0.29f)
                            },
                            onDragEnd = { fireBubble() }
                        )
                    }
                    .pointerInput(runKey) {
                        detectTapGestures { offset ->
                            if (pausedForCheckpoint) return@detectTapGestures
                            canvasWidthPx = size.width.toFloat()
                            canvasHeightPx = size.height.toFloat()
                            val sx = size.width / 2f
                            val sy = size.height - 72f
                            val angle = atan2(offset.y - sy, offset.x - sx).coerceIn(-2.85f, -0.29f)
                            aimAngleRad = angle
                            fireBubble()
                        }
                    }
            ) {
                canvasWidthPx = size.width
                canvasHeightPx = size.height
                val w = size.width
                val h = size.height
                val radius = w / (cols * 2f + 1f)

                drawRect(brush = Brush.verticalGradient(listOf(atmosphere.skyTop, atmosphere.trackSurface)), size = size)

                // Ambient glow behind cannon & vault
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(atmosphere.accentColor.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.3f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.5f, h * 0.3f)
                )

                // Danger line indicator
                val dangerY = bubbleCenter(dangerRow, 0, w).y - radius * 0.4f
                drawLine(
                    color = CrimsonError.copy(alpha = 0.55f),
                    start = Offset(0f, dangerY),
                    end = Offset(w, dangerY),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )

                fun drawLuxuryOrb(center: Offset, r: Float, colorIdx: Int) {
                    if (colorIdx == 99) {
                        drawCircle(color = LuxuryGoldBright.copy(alpha = 0.28f), radius = r * 1.25f, center = center)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(CrimsonError, Color(0xFF1F162A)),
                                center = Offset(center.x - r * 0.2f, center.y - r * 0.2f),
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                        drawCircle(color = LuxuryGoldBright, radius = r * 0.42f, center = center)
                        drawCircle(color = PureWhite.copy(alpha = 0.7f), radius = r * 0.22f, center = Offset(center.x - r * 0.28f, center.y - r * 0.28f))
                    } else {
                        val baseColor = BUBBLE_PALETTE[colorIdx % BUBBLE_PALETTE.size]
                        drawCircle(color = Color.Black.copy(alpha = 0.28f), radius = r * 0.96f, center = Offset(center.x + 2f, center.y + 4f))
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(PureWhite.copy(alpha = 0.85f), baseColor, baseColor.copy(alpha = 0.72f)),
                                center = Offset(center.x - r * 0.30f, center.y - r * 0.30f),
                                radius = r * 1.15f
                            ),
                            radius = r * 0.94f,
                            center = center
                        )
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.55f),
                            radius = r * 0.24f,
                            center = Offset(center.x - r * 0.30f, center.y - r * 0.30f)
                        )
                    }
                }

                grid.forEach { b ->
                    drawLuxuryOrb(bubbleCenter(b.row, b.col, w), radius, b.colorIndex)
                }

                popBursts.forEach { burst ->
                    val expand = (1f - burst.life) * radius * 2.1f + radius * 0.5f
                    drawCircle(
                        color = burst.color.copy(alpha = burst.life.coerceIn(0f, 1f)),
                        radius = expand,
                        center = Offset(burst.x, burst.y),
                        style = Stroke(width = 6f * burst.life)
                    )
                }

                // Multi-bounce dotted laser sight
                val sx = w / 2f
                val sy = h - 72f
                var rx = sx
                var ry = sy
                var dx = cos(aimAngleRad)
                val dy = sin(aimAngleRad)
                val segLen = 22f
                for (step in 0 until 26) {
                    val nx = rx + dx * segLen
                    val ny = ry + dy * segLen
                    val clampedX = if (nx < radius) {
                        dx = abs(dx)
                        radius
                    } else if (nx > w - radius) {
                        dx = -abs(dx)
                        w - radius
                    } else nx
                    if (step % 2 == 0) {
                        drawLine(
                            color = atmosphere.accentColor.copy(alpha = (0.85f - step * 0.025f).coerceAtLeast(0.2f)),
                            start = Offset(rx, ry),
                            end = Offset(clampedX, ny),
                            strokeWidth = 4f
                        )
                    }
                    rx = clampedX
                    ry = ny
                    if (ry < radius) break
                }

                flying?.let { f ->
                    drawLuxuryOrb(Offset(f.x, f.y), radius, f.colorIndex)
                }

                // Cannon pedestal & next orb preview
                drawCircle(color = RoyalBlueDeep, radius = radius * 1.45f, center = Offset(sx, sy))
                drawCircle(color = LuxuryGold, radius = radius * 1.45f, center = Offset(sx, sy), style = Stroke(width = 3f))
                drawLuxuryOrb(Offset(sx, sy), radius, currentColor)
                drawLuxuryOrb(Offset(sx - radius * 2.6f, sy + 6f), radius * 0.62f, nextColor)
            }

            if (waveBanner != null) {
                Surface(
                    color = RoyalBlueDeep.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, LuxuryGoldBright),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = waveBanner ?: "",
                            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (rewardedAdsEnabled && !rewardPerkUsed && shotsLeft <= 5 && !pausedForCheckpoint) {
                Surface(
                    onClick = {
                        AdMobManager.showRewardedInGamePerk(
                            context = context,
                            enabled = true,
                            onInGamePerkGranted = {
                                rewardPerkUsed = true
                                shotsLeft += 8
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
                        text = "Watch Ad: +8 Extra Shots",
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
                                text = "Retry Wave ${currentWave + 1}/$totalWaves with +16 fresh shots!",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    checkpointRevivesLeft--
                                    shotsLeft = 16
                                    loadWave(currentWave)
                                    pausedForCheckpoint = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Continue from Checkpoint $savedCheckpointIndex", fontWeight = FontWeight.Bold)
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
                                            summaryText = "Ended at Wave ${currentWave + 1}/$totalWaves. Popped $poppedCount orbs.",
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { aimAngleRad = (aimAngleRad - 0.14f).coerceIn(-2.85f, -0.29f) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("◀ AIM") }
            Button(
                onClick = { fireBubble() },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("bubble_shoot_button")
            ) { Text("SHOOT!", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { aimAngleRad = (aimAngleRad + 0.14f).coerceIn(-2.85f, -0.29f) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("AIM ▶") }
        }
    }
}
