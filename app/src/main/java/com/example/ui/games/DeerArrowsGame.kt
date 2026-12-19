package com.example.ui.games

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private data class SlidingArrowAnim(
    val arrow: ArrowPiece,
    val progress: Float = 0f
)

private data class ArrowSparkleParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float = 1f,
    val color: Color = LuxuryGoldBright,
    val radius: Float = 4f
)

private data class ArrowSnapshot(
    val arrows: List<ArrowPiece>,
    val hearts: Int
)

private const val ARROWS_PREFS = "deer_arrows_prefs"

@Composable
fun DeerArrowsGame(
    stageSpec: StageSpec,
    runKey: Int,
    availableCoins: Long = 0L,
    hintCostCoins: Long = 5L,
    freeHintsPerDay: Long = 3L,
    onSpendHintCoins: (amount: Long, reason: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) },
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val audio = remember { LuxuryGameAudio() }

    val prefs = remember(context) { context.getSharedPreferences(ARROWS_PREFS, Context.MODE_PRIVATE) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val board = remember(stageSpec.stageNumber, stageSpec.deterministicSeed) {
        DeerArrowsEngine.generateStage(stageSpec.stageNumber, stageSpec.deterministicSeed)
    }
    val atmosphere = remember(stageSpec.stageNumber, stageSpec.scenery) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, stageSpec.scenery)
    }

    var remainingArrows by remember(runKey, board) { mutableStateOf(board.arrows) }
    var hearts by remember(runKey, board) { mutableIntStateOf(board.maxHearts) }
    var score by remember(runKey, board) { mutableLongStateOf(0L) }
    var moves by remember(runKey, board) { mutableIntStateOf(0) }
    var clearedCount by remember(runKey, board) { mutableIntStateOf(0) }
    var undoUsed by remember(runKey, board) { mutableStateOf(false) }
    var undoSnapshot by remember(runKey, board) { mutableStateOf<ArrowSnapshot?>(null) }
    var highlightedArrowId by remember(runKey, board) { mutableStateOf<Int?>(null) }
    var bumpedArrowId by remember(runKey, board) { mutableStateOf<Int?>(null) }
    var statusBanner by remember(runKey, board) {
        mutableStateOf(
            when {
                board.isBoss -> "BOSS CITADEL • Only 2 hearts! Plan every move."
                stageSpec.stageNumber <= 5 -> "Tap any golden arrow with a clear path out!"
                board.isSpecialShape -> "${board.shapeLabel} • ${board.mechanicLabel}"
                else -> board.mechanicLabel
            }
        )
    }
    var musicOn by remember { mutableStateOf(false) }
    var sfxOn by remember { mutableStateOf(true) }
    var phase by remember(runKey, board) { mutableStateOf("PLAYING") } // PLAYING | WON | FAILED
    var startedAtMs by remember(runKey, board) { mutableLongStateOf(System.currentTimeMillis()) }
    var spendingHint by remember { mutableStateOf(false) }

    var freeHintsUsedToday by remember(todayKey) {
        mutableIntStateOf(
            if (prefs.getString("hint_date", "") == todayKey) prefs.getInt("hint_used", 0) else 0
        )
    }
    val freeHintsLeft = (freeHintsPerDay.toInt() - freeHintsUsedToday).coerceAtLeast(0)

    val slidingAnims = remember(runKey, board) { mutableStateListOf<SlidingArrowAnim>() }
    val particles = remember(runKey, board) { mutableStateListOf<ArrowSparkleParticle>() }
    val bumpOffset = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "hint_pulse")
    val hintPulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(680, easing = LinearEasing), RepeatMode.Reverse),
        label = "hint_alpha"
    )

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    // Smooth animation loop for sliding arrows and gold sparkle particles
    LaunchedEffect(runKey, board) {
        while (true) {
            delay(16L)
            if (slidingAnims.isNotEmpty()) {
                for (i in slidingAnims.lastIndex downTo 0) {
                    val cur = slidingAnims[i]
                    val nextP = cur.progress + 0.085f
                    if (nextP >= 1.15f) slidingAnims.removeAt(i)
                    else slidingAnims[i] = cur.copy(progress = nextP)
                }
            }
            if (particles.isNotEmpty()) {
                for (i in particles.lastIndex downTo 0) {
                    val p = particles[i]
                    val nl = p.life - 0.045f
                    if (nl <= 0f) particles.removeAt(i)
                    else particles[i] = p.copy(
                        x = p.x + p.vx,
                        y = p.y + p.vy,
                        vy = p.vy + 0.14f,
                        life = nl
                    )
                }
            }
        }
    }

    fun spawnSparkles(normX: Float, normY: Float, color: Color = LuxuryGoldBright, count: Int = 14) {
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + (Random.nextFloat() - 0.5f) * 0.3f
            val speed = 0.004f + Random.nextFloat() * 0.008f
            particles.add(
                ArrowSparkleParticle(
                    x = normX,
                    y = normY,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 0.002f,
                    color = if (i % 3 == 0) ElectricCyan else color,
                    radius = 3.5f + Random.nextFloat() * 4.5f
                )
            )
        }
    }

    fun saveStageStars(stage: Int, stars: Int) {
        val key = "stars_$stage"
        val prev = prefs.getInt(key, 0)
        if (stars > prev) prefs.edit().putInt(key, stars).apply()
    }

    fun computeStars(): Int = when {
        hearts >= board.maxHearts -> 3
        hearts == board.maxHearts - 1 -> 2
        else -> 1
    }

    fun handleArrowTap(arrow: ArrowPiece) {
        if (phase != "PLAYING") return
        moves++
        val prevSnapshot = ArrowSnapshot(remainingArrows, hearts)
        val (nextList, result) = DeerArrowsEngine.applyTap(board, remainingArrows, arrow.id)

        when (result) {
            is ArrowTapResult.Escaped -> {
                undoSnapshot = prevSnapshot
                highlightedArrowId = null
                remainingArrows = nextList
                clearedCount++
                val pts = 60L + (result.arrow.cells.size * 15L) + if (result.unlockedIds.isNotEmpty()) 40L else 0L
                score += pts
                onScoreChanged(score)
                slidingAnims.add(SlidingArrowAnim(result.arrow))
                val hx = (result.arrow.head.col + 0.5f) / board.cols
                val hy = (result.arrow.head.row + 0.5f) / board.rows
                spawnSparkles(hx, hy, LuxuryGoldBright, count = 16)
                if (result.unlockedIds.isNotEmpty()) {
                    audio.playUnlock()
                    statusBanner = "Unlocked ${result.unlockedIds.size} golden lock!"
                } else {
                    audio.playSlideEscape()
                    statusBanner = "Cleared! ${nextList.size} remaining"
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                if (nextList.isEmpty()) {
                    val stars = computeStars()
                    score += stars * 150L + hearts * 80L
                    onScoreChanged(score)
                    saveStageStars(stageSpec.stageNumber, stars)
                    audio.playVictory()
                    phase = "WON"
                }
            }

            is ArrowTapResult.Rotated -> {
                undoSnapshot = prevSnapshot
                remainingArrows = nextList
                audio.playRotate()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                statusBanner = if (result.updatedArrow.headDir == result.updatedArrow.escapeDir) {
                    "Aligned! Tap again to slide out."
                } else {
                    "Rotated 90° clockwise • Tap again to align."
                }
            }

            is ArrowTapResult.Locked -> {
                bumpedArrowId = arrow.id
                audio.playBump()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                statusBanner = "Locked! Clear arrow #${result.blockerId ?: "?"} first."
                scope.launch {
                    bumpOffset.snapTo(0f)
                    bumpOffset.animateTo(12f, tween(45))
                    bumpOffset.animateTo(-10f, tween(45))
                    bumpOffset.animateTo(6f, tween(45))
                    bumpOffset.animateTo(0f, tween(45))
                    bumpedArrowId = null
                }
            }

            is ArrowTapResult.Blocked -> {
                bumpedArrowId = arrow.id
                hearts = (hearts - 1).coerceAtLeast(0)
                audio.playBump()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                statusBanner = if (hearts > 0) "Blocked path! Lost 1 heart." else "No hearts remaining!"
                scope.launch {
                    bumpOffset.snapTo(0f)
                    bumpOffset.animateTo(14f, tween(45))
                    bumpOffset.animateTo(-12f, tween(45))
                    bumpOffset.animateTo(7f, tween(45))
                    bumpOffset.animateTo(0f, tween(45))
                    bumpedArrowId = null
                }
                if (hearts <= 0) {
                    audio.playFail()
                    phase = "FAILED"
                }
            }
        }
    }

    fun triggerHint() {
        if (phase != "PLAYING" || spendingHint || remainingArrows.isEmpty()) return
        val hintId = DeerArrowsEngine.findHintArrowId(board, remainingArrows) ?: return
        if (freeHintsLeft > 0) {
            freeHintsUsedToday++
            prefs.edit().putString("hint_date", todayKey).putInt("hint_used", freeHintsUsedToday).apply()
            highlightedArrowId = hintId
            audio.playTap()
            statusBanner = "Hint active! Tap the glowing arrow (${freeHintsLeft - 1} free left today)."
        } else {
            val cost = hintCostCoins.coerceAtLeast(1L)
            if (availableCoins < cost) {
                statusBanner = "Need $cost Deer Coins for a hint (Balance: $availableCoins)."
                audio.playBump()
                return
            }
            spendingHint = true
            onSpendHintCoins(cost, "DEER ARROWS Hint • Stage ${stageSpec.stageNumber}") { ok ->
                spendingHint = false
                if (ok) {
                    highlightedArrowId = hintId
                    audio.playUnlock()
                    statusBanner = "Hint unlocked (-$cost Coins)! Tap the glowing arrow."
                } else {
                    statusBanner = "Could not spend hint coins. Try again."
                    audio.playBump()
                }
            }
        }
    }

    fun triggerUndo() {
        if (phase != "PLAYING" || undoUsed || undoSnapshot == null) return
        val snap = undoSnapshot ?: return
        remainingArrows = snap.arrows
        hearts = snap.hearts
        undoUsed = true
        undoSnapshot = null
        highlightedArrowId = null
        audio.playTap()
        statusBanner = "Undo used! Plan your next move carefully."
    }

    fun resetStage() {
        remainingArrows = board.arrows
        hearts = board.maxHearts
        score = 0L
        moves = 0
        clearedCount = 0
        undoUsed = false
        undoSnapshot = null
        highlightedArrowId = null
        bumpedArrowId = null
        slidingAnims.clear()
        particles.clear()
        startedAtMs = System.currentTimeMillis()
        phase = "PLAYING"
        statusBanner = "Stage reset. Ready to solve!"
        onScoreChanged(0L)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBlack,
                        atmosphere.skyTop.copy(alpha = 0.92f),
                        atmosphere.skyBottom.copy(alpha = 0.72f),
                        ObsidianBlack
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top luxury HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STAGE ${stageSpec.stageNumber} • ${board.rows}×${board.cols}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = LuxuryGoldBright,
                            fontFamily = CormorantGaramondFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    val savedStars = prefs.getInt("stars_${stageSpec.stageNumber}", 0)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (board.isBoss) "BOSS" else stageSpec.environmentName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (board.isBoss) CrimsonError else ElectricCyan
                            )
                        )
                        if (savedStars > 0) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = if (idx < savedStars) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = null,
                                    tint = LuxuryGoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                // Hearts display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurface.copy(alpha = 0.85f))
                        .border(1.dp, LuxuryGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    repeat(board.maxHearts) { idx ->
                        Icon(
                            imageVector = if (idx < hearts) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (idx < hearts) "Heart remaining" else "Heart lost",
                            tint = if (idx < hearts) CrimsonError else PureWhite.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Music & SFX toggles
                IconButton(
                    onClick = {
                        musicOn = !musicOn
                        audio.setMusic(musicOn, LuxuryGameAudio.AmbientTheme.OBSIDIAN_ARROWS)
                    },
                    modifier = Modifier.testTag("arrows_music_toggle")
                ) {
                    Icon(
                        imageVector = if (musicOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "Toggle calm music",
                        tint = if (musicOn) LuxuryGoldBright else PureWhite.copy(alpha = 0.55f)
                    )
                }
                IconButton(
                    onClick = {
                        sfxOn = !sfxOn
                        audio.sfxEnabled = sfxOn
                    },
                    modifier = Modifier.testTag("arrows_sfx_toggle")
                ) {
                    Icon(
                        imageVector = if (sfxOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle sound effects",
                        tint = if (sfxOn) ElectricCyan else PureWhite.copy(alpha = 0.55f)
                    )
                }
            }

            // Status / mechanic pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSurface.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, atmosphere.accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${remainingArrows.size} left",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = LuxuryGoldBright,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Main obsidian luxury board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF0E1324), Color(0xFF06070B))
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(LuxuryGoldBright, RoyalBlueDeep, LuxuryGold)),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .pointerInput(board, remainingArrows, phase) {
                            detectTapGestures { offset ->
                                if (phase != "PLAYING") return@detectTapGestures
                                val pad = size.width * 0.055f
                                val gridSize = size.width - pad * 2f
                                val cellSize = gridSize / board.cols
                                val col = ((offset.x - pad) / cellSize).toInt()
                                val row = ((offset.y - pad) / cellSize).toInt()
                                if (row in 0 until board.rows && col in 0 until board.cols) {
                                    val hitCell = ArrowCell(row, col)
                                    val tapped = remainingArrows.firstOrNull { hitCell in it.cells }
                                    if (tapped != null) {
                                        handleArrowTap(tapped)
                                    } else {
                                        audio.playTap()
                                    }
                                }
                            }
                        }
                        .testTag("deer_arrows_board")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = size.width * 0.055f
                        val gridSize = size.width - pad * 2f
                        val cellW = gridSize / board.cols
                        val cellH = gridSize / board.rows

                        fun cellCenter(r: Int, c: Int): Offset =
                            Offset(pad + (c + 0.5f) * cellW, pad + (r + 0.5f) * cellH)

                        // Subtle grid cells & blocked stone cells
                        for (r in 0 until board.rows) {
                            for (c in 0 until board.cols) {
                                val pt = ArrowCell(r, c)
                                val topLeft = Offset(pad + c * cellW + 2f, pad + r * cellH + 2f)
                                val tileSize = Size(cellW - 4f, cellH - 4f)
                                if (pt in board.blockedCells) {
                                    drawRoundRect(
                                        color = Color(0xFF1A1E2E).copy(alpha = 0.85f),
                                        topLeft = topLeft,
                                        size = tileSize,
                                        cornerRadius = CornerRadius(cellW * 0.18f, cellW * 0.18f)
                                    )
                                    drawRoundRect(
                                        color = LuxuryGold.copy(alpha = 0.15f),
                                        topLeft = topLeft,
                                        size = tileSize,
                                        cornerRadius = CornerRadius(cellW * 0.18f, cellW * 0.18f),
                                        style = Stroke(1.2f)
                                    )
                                } else {
                                    drawRoundRect(
                                        color = Color(0xFF0E1528).copy(alpha = 0.65f),
                                        topLeft = topLeft,
                                        size = tileSize,
                                        cornerRadius = CornerRadius(cellW * 0.14f, cellW * 0.14f)
                                    )
                                }
                            }
                        }

                        // One-way gates (cyan directional chevrons)
                        board.gates.forEach { gate ->
                            val center = cellCenter(gate.row, gate.col)
                            val r = min(cellW, cellH) * 0.34f
                            drawCircle(
                                color = ElectricCyan.copy(alpha = 0.16f),
                                radius = r,
                                center = center
                            )
                            drawCircle(
                                color = ElectricCyan.copy(alpha = 0.72f),
                                radius = r,
                                center = center,
                                style = Stroke(2f)
                            )
                            val dx = gate.allowedDir.dc * r * 0.5f
                            val dy = gate.allowedDir.dr * r * 0.5f
                            val px = -gate.allowedDir.dr * r * 0.4f
                            val py = gate.allowedDir.dc * r * 0.4f
                            val chevron = Path().apply {
                                moveTo(center.x - dx + px, center.y - dy + py)
                                lineTo(center.x + dx, center.y + dy)
                                lineTo(center.x - dx - px, center.y - dy - py)
                            }
                            drawPath(
                                path = chevron,
                                color = ElectricCyan,
                                style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        // Helper to draw a single arrow with satin glow
                        fun drawArrowPiece(
                            arrow: ArrowPiece,
                            offsetX: Float = 0f,
                            offsetY: Float = 0f,
                            alpha: Float = 1f,
                            highlight: Boolean = false
                        ) {
                            val strokeW = (min(cellW, cellH) * 0.24f).coerceIn(6f, 20f)
                            val baseColor = when {
                                highlight -> Color(0xFFFFF2A6)
                                arrow.mechanic == ArrowMechanic.LOCKED -> Color(0xFF9EA6B8)
                                arrow.mechanic == ArrowMechanic.ROTATING -> ElectricCyan
                                arrow.colorVariant == 1 -> LuxuryGoldBright
                                arrow.colorVariant == 2 -> Color(0xFFE6C26E)
                                else -> LuxuryGold
                            }
                            val glowColor = when {
                                highlight -> LuxuryGoldBright.copy(alpha = hintPulse * 0.75f)
                                arrow.mechanic == ArrowMechanic.ROTATING -> ElectricCyan.copy(alpha = 0.38f * alpha)
                                arrow.mechanic == ArrowMechanic.LOCKED -> Color.Transparent
                                else -> LuxuryGoldBright.copy(alpha = 0.30f * alpha)
                            }

                            val linePath = Path()
                            val first = cellCenter(arrow.cells.first().row, arrow.cells.first().col)
                            linePath.moveTo(first.x + offsetX, first.y + offsetY)
                            for (i in 1 until arrow.cells.size) {
                                val pt = cellCenter(arrow.cells[i].row, arrow.cells[i].col)
                                linePath.lineTo(pt.x + offsetX, pt.y + offsetY)
                            }

                            if (arrow.cells.size == 1) {
                                val c = first
                                val tailBack = min(cellW, cellH) * 0.22f
                                linePath.moveTo(
                                    c.x - arrow.headDir.dc * tailBack + offsetX,
                                    c.y - arrow.headDir.dr * tailBack + offsetY
                                )
                                linePath.lineTo(
                                    c.x + arrow.headDir.dc * (tailBack * 0.35f) + offsetX,
                                    c.y + arrow.headDir.dr * (tailBack * 0.35f) + offsetY
                                )
                            }

                            // Soft outer glow
                            drawPath(
                                path = linePath,
                                color = glowColor,
                                style = Stroke(width = strokeW * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            // Satin sapphire inner edge for depth
                            drawPath(
                                path = linePath,
                                color = RoyalBlueDeep.copy(alpha = 0.85f * alpha),
                                style = Stroke(width = strokeW * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            // Main luminous body
                            drawPath(
                                path = linePath,
                                color = baseColor.copy(alpha = alpha),
                                style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            // Tail jewel dot
                            drawCircle(
                                color = baseColor.copy(alpha = alpha),
                                radius = strokeW * 0.48f,
                                center = Offset(first.x + offsetX, first.y + offsetY)
                            )

                            // Arrow head triangle pointing in headDir
                            val headC = cellCenter(arrow.head.row, arrow.head.col)
                            val tipDist = min(cellW, cellH) * 0.34f
                            val wingDist = min(cellW, cellH) * 0.24f
                            val dx = arrow.headDir.dc.toFloat()
                            val dy = arrow.headDir.dr.toFloat()
                            val px = -dy
                            val py = dx

                            val tip = Offset(headC.x + dx * tipDist + offsetX, headC.y + dy * tipDist + offsetY)
                            val leftW = Offset(headC.x - dx * (tipDist * 0.25f) + px * wingDist + offsetX, headC.y - dy * (tipDist * 0.25f) + py * wingDist + offsetY)
                            val rightW = Offset(headC.x - dx * (tipDist * 0.25f) - px * wingDist + offsetX, headC.y - dy * (tipDist * 0.25f) - py * wingDist + offsetY)

                            val headPath = Path().apply {
                                moveTo(tip.x, tip.y)
                                lineTo(leftW.x, leftW.y)
                                lineTo(rightW.x, rightW.y)
                                close()
                            }
                            drawPath(headPath, color = baseColor.copy(alpha = alpha))

                            // Locked padlock badge on head
                            if (arrow.mechanic == ArrowMechanic.LOCKED) {
                                drawCircle(
                                    color = ObsidianBlack.copy(alpha = 0.9f * alpha),
                                    radius = strokeW * 0.72f,
                                    center = Offset(headC.x + offsetX, headC.y + offsetY)
                                )
                                drawCircle(
                                    color = LuxuryGold.copy(alpha = alpha),
                                    radius = strokeW * 0.56f,
                                    center = Offset(headC.x + offsetX, headC.y + offsetY),
                                    style = Stroke(2f)
                                )
                            } else if (arrow.mechanic == ArrowMechanic.ROTATING) {
                                drawCircle(
                                    color = PureWhite.copy(alpha = 0.85f * alpha),
                                    radius = strokeW * 0.24f,
                                    center = Offset(headC.x + offsetX, headC.y + offsetY)
                                )
                            }
                        }

                        // Remaining board arrows
                        remainingArrows.forEach { arrow ->
                            val isBumped = arrow.id == bumpedArrowId
                            val isHint = arrow.id == highlightedArrowId
                            val ox = if (isBumped) bumpOffset.value * (if (arrow.headDir.dc != 0) arrow.headDir.dc else 1) else 0f
                            val oy = if (isBumped) bumpOffset.value * arrow.headDir.dr * 0.6f else 0f
                            drawArrowPiece(arrow, ox, oy, alpha = 1f, highlight = isHint)
                        }

                        // Slide-out animations with satin trail
                        slidingAnims.forEach { anim ->
                            val dist = size.width * anim.progress * 0.92f
                            val ox = anim.arrow.headDir.dc * dist
                            val oy = anim.arrow.headDir.dr * dist
                            val alpha = (1f - anim.progress).coerceIn(0f, 1f)
                            val headC = cellCenter(anim.arrow.head.row, anim.arrow.head.col)
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.Transparent,
                                        LuxuryGoldBright.copy(alpha = alpha * 0.6f)
                                    ),
                                    start = headC,
                                    end = Offset(headC.x + ox, headC.y + oy)
                                ),
                                start = headC,
                                end = Offset(headC.x + ox, headC.y + oy),
                                strokeWidth = (min(cellW, cellH) * 0.28f),
                                cap = StrokeCap.Round
                            )
                            drawArrowPiece(anim.arrow, ox, oy, alpha = alpha)
                        }

                        // Gold sparkle particles
                        particles.forEach { p ->
                            drawCircle(
                                color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                                radius = p.radius * p.life,
                                center = Offset(p.x * size.width, p.y * size.height)
                            )
                        }
                    }
                }
            }

            // Mechanic legend strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(LuxuryGoldBright))
                    Text("Gold = Escape", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                }
                if (stageSpec.stageNumber >= 25) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(12.dp))
                        Text("Locked", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                    }
                }
                if (stageSpec.stageNumber >= 50) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(ElectricCyan))
                        Text("Tap = Rotate", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                    }
                }
            }

            // Bottom helper toolbar: Hint, Undo, Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { triggerHint() },
                    enabled = phase == "PLAYING" && !spendingHint,
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("arrows_hint_button")
                ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (freeHintsLeft > 0) "Hint ($freeHintsLeft Free)" else "Hint ($hintCostCoins Coins)",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { triggerUndo() },
                    enabled = phase == "PLAYING" && !undoUsed && undoSnapshot != null,
                    border = BorderStroke(1.dp, if (!undoUsed && undoSnapshot != null) ElectricCyan else PureWhite.copy(alpha = 0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .testTag("arrows_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (undoUsed) "Used" else "Undo", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { resetStage() },
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGoldBright),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("arrows_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset stage", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Luxury Win / Fail Overlay
        AnimatedVisibility(
            visible = phase != "PLAYING",
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            val won = phase == "WON"
            val stars = if (won) computeStars() else 0
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.82f))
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (won) Icons.Filled.AutoAwesome else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (won) LuxuryGoldBright else CrimsonError,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (won) "Stage ${stageSpec.stageNumber} Cleared!" else "Out of Hearts",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CormorantGaramondFamily,
                                color = if (won) LuxuryGoldBright else CrimsonError,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                        if (won) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = if (idx < stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = null,
                                        tint = if (idx < stars) LuxuryGoldBright else PureWhite.copy(alpha = 0.25f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (stars) {
                                    3 -> "Flawless Mastery • Zero hearts lost!"
                                    2 -> "Royal Solve • 1 heart lost"
                                    else -> "Stage Solved • Try for 3 stars!"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSuccess)
                            )
                        } else {
                            Text(
                                text = "Cleared $clearedCount / ${board.arrows.size} arrows • Try a different escape order!",
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f)),
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "Score: $score • Moves: $moves",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = ElectricCyan,
                                fontFamily = JetBrainsMonoFamily
                            )
                        )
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
                                            "Cleared all ${board.arrows.size} arrows with $stars★ (${board.maxHearts - hearts} hearts lost)"
                                        } else {
                                            "Cleared $clearedCount/${board.arrows.size} arrows before running out of hearts"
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("arrows_finish_continue_button")
                        ) {
                            Text(
                                text = if (won) "Claim Progress (+1 Coin First Clear)" else "Save & Exit",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { resetStage() },
                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGoldBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (won) "Replay Stage" else "Retry Stage")
                        }
                    }
                }
            }
        }
    }
}
