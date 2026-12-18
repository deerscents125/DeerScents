package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaBg
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private data class EssenceDrop(
    var x: Float,
    var y: Float,
    val speed: Float,
    val type: Int // 0 = gold drop, 1 = crystal flacon, 2 = dark mist hazard
)

@Composable
fun EssenceCatchGame(
    runKey: Int,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    var catcherX = remember(runKey) { mutableFloatStateOf(0.5f) }
    var timeLeft = remember(runKey) { mutableFloatStateOf(30f) }
    var lives = remember(runKey) { mutableIntStateOf(3) }
    var score = remember(runKey) { mutableLongStateOf(0L) }
    var combo = remember(runKey) { mutableIntStateOf(0) }
    val drops = remember(runKey) { mutableStateListOf<EssenceDrop>() }

    LaunchedEffect(runKey) {
        var spawnTimer = 0.4f
        while (true) {
            delay(30L)
            val dt = 0.030f
            timeLeft.floatValue = (timeLeft.floatValue - dt).coerceAtLeast(0f)
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val roll = Random.nextFloat()
                val type = when {
                    roll < 0.25f -> 2
                    roll < 0.45f -> 1
                    else -> 0
                }
                drops.add(
                    EssenceDrop(
                        x = 0.08f + Random.nextFloat() * 0.84f,
                        y = -0.05f,
                        speed = 0.34f + Random.nextFloat() * 0.24f,
                        type = type
                    )
                )
                spawnTimer = 0.46f
            }

            val iter = drops.listIterator()
            while (iter.hasNext()) {
                val d = iter.next()
                d.y += d.speed * dt
                if (d.y in 0.80f..0.91f && abs(d.x - catcherX.floatValue) < 0.11f) {
                    iter.remove()
                    if (d.type == 2) {
                        lives.intValue--
                        combo.intValue = 0
                    } else {
                        combo.intValue++
                        val pts = (if (d.type == 1) 40L else 15L) + combo.intValue * 2L
                        score.longValue += pts
                        onScoreChanged(score.longValue)
                    }
                    continue
                }
                if (d.y > 1.04f) iter.remove()
            }

            if (lives.intValue <= 0 || timeLeft.floatValue <= 0f) {
                val finalScore = score.longValue
                val cleared = lives.intValue > 0
                onGameFinished(
                    GameSessionOutcome(
                        score = finalScore,
                        coinsEarned = if (cleared) 1L else 0L,
                        victory = cleared,
                        nextUnlockedStage = if (cleared) 2L else 1L,
                        dailyMissionCompleted = finalScore >= 250L,
                        summaryText = "Caught luxury essence with combo x${combo.intValue}!"
                    )
                )
                break
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GamingArenaBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Time: ${timeLeft.floatValue.toInt()}s",
                style = MaterialTheme.typography.titleSmall.copy(color = ElectricCyan)
            )
            Text(
                text = "Combo x${combo.intValue}",
                style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGold)
            )
            Text(
                text = "Lives: ${lives.intValue}",
                style = MaterialTheme.typography.titleSmall.copy(color = EmeraldSuccess)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(runKey) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        catcherX.floatValue = (catcherX.floatValue + dragAmount / size.width).coerceIn(0.10f, 0.90f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = GamingArenaBg, size = size)

                drops.forEach { d ->
                    val cx = d.x * w
                    val cy = d.y * h
                    when (d.type) {
                        0 -> drawCircle(color = LuxuryGold, radius = 18f, center = Offset(cx, cy))
                        1 -> {
                            drawCircle(color = ElectricCyan.copy(alpha = 0.25f), radius = 30f, center = Offset(cx, cy))
                            drawRoundRect(
                                color = ElectricCyan,
                                topLeft = Offset(cx - 14f, cy - 20f),
                                size = Size(28f, 40f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                        else -> drawCircle(color = CrimsonError, radius = 20f, center = Offset(cx, cy))
                    }
                }

                // Catcher Chalice
                val px = catcherX.floatValue * w
                val py = 0.86f * h
                drawRoundRect(
                    color = RoyalBlue,
                    topLeft = Offset(px - 62f, py - 18f),
                    size = Size(124f, 36f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = LuxuryGold,
                    topLeft = Offset(px - 62f, py - 18f),
                    size = Size(124f, 36f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 4f)
                )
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
                onClick = { catcherX.floatValue = (catcherX.floatValue - 0.14f).coerceAtLeast(0.10f) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) { Text("LEFT", fontWeight = FontWeight.Bold) }

            Button(
                onClick = { catcherX.floatValue = (catcherX.floatValue + 0.14f).coerceAtMost(0.90f) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) { Text("RIGHT", fontWeight = FontWeight.Bold) }
        }
    }
}


