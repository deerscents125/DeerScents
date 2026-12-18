package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class VillageBuildingKind(
    val displayName: String,
    val buildCoinCost: Int,
    val buildFoodCost: Int
) {
    TOWN_HALL("Grand Lodge", 0, 0),
    VILLAGER_HUT("Thatch Hut", 80, 40),
    WHEAT_FARM("Wheat Field", 60, 20),
    GOODS_WORKSHOP("Perfume Craft", 110, 60),
    GUARD_TOWER("Watchtower", 100, 50)
}

data class VillagePlotSpec(
    val id: Int,
    val normX: Float,
    val normY: Float,
    val kind: VillageBuildingKind,
    val initialLevel: Int
)

data class VillageStagePlan(
    val plots: List<VillagePlotSpec>,
    val startingCoins: Int,
    val startingFood: Int,
    val startingGems: Int,
    val targetGoods: Int,
    val targetVillagerCap: Int,
    val raidTriggers: List<Float>
)

private data class LiveVillagePlot(
    val id: Int,
    val normX: Float,
    val normY: Float,
    val kind: VillageBuildingKind,
    val level: Int,
    val assignedWorkers: Int,
    val cycleProgress: Float
)

private data class WalkingVillager(
    val id: Int,
    val x: Float,
    val y: Float,
    val targetPlotId: Int,
    val phase: Float
)

private data class VillageFloatText(
    val id: Int,
    val x: Float,
    val y: Float,
    val label: String,
    val color: Color,
    val life: Float
)

object RoyalVillageStageGenerator {
    fun generateStagePlan(spec: StageSpec): VillageStagePlan {
        val rng = Random(spec.deterministicSeed)
        val stage = spec.stageNumber
        val layoutShift = ((stage - 1) % 3) * 0.03f

        val plots = listOf(
            VillagePlotSpec(0, 0.50f, 0.36f, VillageBuildingKind.TOWN_HALL, 1),
            VillagePlotSpec(1, 0.24f + layoutShift, 0.44f, VillageBuildingKind.VILLAGER_HUT, 1),
            VillagePlotSpec(2, 0.17f, 0.60f - layoutShift, VillageBuildingKind.VILLAGER_HUT, if (stage == 1) 1 else 0),
            VillagePlotSpec(3, 0.34f, 0.63f, VillageBuildingKind.VILLAGER_HUT, 0),
            VillagePlotSpec(4, 0.62f, 0.67f, VillageBuildingKind.WHEAT_FARM, 1),
            VillagePlotSpec(5, 0.79f - layoutShift, 0.56f, VillageBuildingKind.WHEAT_FARM, if (stage % 2 == 1) 1 else 0),
            VillagePlotSpec(6, 0.68f, 0.41f, VillageBuildingKind.GOODS_WORKSHOP, if (stage <= 2) 1 else 0),
            VillagePlotSpec(7, 0.34f, 0.25f, VillageBuildingKind.GUARD_TOWER, 0)
        )

        val raids = buildList {
            if (stage >= 2) {
                add(0.45f + rng.nextFloat() * 0.12f)
            }
            if (stage >= 3 || spec.tier != StageTier.STANDARD) {
                add(0.76f + rng.nextFloat() * 0.08f)
            }
        }

        val startingCoins = (220 - (stage.coerceAtMost(20) * 4)).coerceAtLeast(130)
        val startingFood = (150 - (stage.coerceAtMost(20) * 3)).coerceAtLeast(90)

        return VillageStagePlan(
            plots = plots,
            startingCoins = startingCoins,
            startingFood = startingFood,
            startingGems = 15 + (stage % 10),
            targetGoods = spec.targetGoalValue,
            targetVillagerCap = spec.secondaryLimitValue,
            raidTriggers = raids
        )
    }
}

@Composable
fun RoyalVillageGame(
    stageSpec: StageSpec,
    runKey: Int,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, stageSpec.scenery)
    }
    val plan = remember(stageSpec) {
        RoyalVillageStageGenerator.generateStagePlan(stageSpec)
    }

    var coins by remember(runKey) { mutableIntStateOf(plan.startingCoins) }
    var food by remember(runKey) { mutableIntStateOf(plan.startingFood) }
    var goods by remember(runKey) { mutableIntStateOf(0) }
    var gems by remember(runKey) { mutableIntStateOf(plan.startingGems) }
    var score by remember(runKey) { mutableIntStateOf(0) }
    var overworkBoost by remember(runKey) { mutableStateOf(false) }
    var selectedPlotId by remember(runKey) { mutableIntStateOf(4) }
    var showBriefSheet by remember(runKey) { mutableStateOf(false) }
    var showBuildSheet by remember(runKey) { mutableStateOf(false) }

    var simTime by remember(runKey) { mutableFloatStateOf(0f) }
    var timeLeft by remember(runKey) { mutableFloatStateOf(stageSpec.durationSec.toFloat()) }
    var raidWarningTimer by remember(runKey) { mutableFloatStateOf(0f) }
    var nextRaidIdx by remember(runKey) { mutableIntStateOf(0) }
    var nextFloatId by remember(runKey) { mutableIntStateOf(1) }
    var statusBanner by remember(runKey) {
        mutableStateOf("Build & assign workers to craft ${plan.targetGoods} Goods!")
    }
    var ended by remember(runKey) { mutableStateOf(false) }

    val plots = remember(runKey) {
        mutableStateListOf<LiveVillagePlot>().apply {
            plan.plots.forEach { spec ->
                add(
                    LiveVillagePlot(
                        id = spec.id,
                        normX = spec.normX,
                        normY = spec.normY,
                        kind = spec.kind,
                        level = spec.initialLevel,
                        assignedWorkers = when (spec.id) {
                            4 -> 1
                            6 -> if (spec.initialLevel > 0) 1 else 0
                            1 -> 1
                            else -> 0
                        },
                        cycleProgress = 0f
                    )
                )
            }
        }
    }

    val villagers = remember(runKey) {
        mutableStateListOf(
            WalkingVillager(1, 0.48f, 0.48f, 4, 0f),
            WalkingVillager(2, 0.62f, 0.52f, 6, 1.5f),
            WalkingVillager(3, 0.30f, 0.46f, 0, 3.1f)
        )
    }

    val popups = remember(runKey) { mutableStateListOf<VillageFloatText>() }

    fun villagerCap(): Int {
        val hutLevels = plots.filter { it.kind == VillageBuildingKind.VILLAGER_HUT }.sumOf { it.level }
        val hallBonus = (plots.firstOrNull { it.kind == VillageBuildingKind.TOWN_HALL }?.level ?: 1) * 2
        return (2 + hallBonus + hutLevels * 2).coerceIn(4, 18)
    }

    fun assignedCount(): Int = plots.sumOf { it.assignedWorkers }

    fun addPopup(x: Float, y: Float, text: String, color: Color) {
        popups += VillageFloatText(nextFloatId++, x, y, text, color, 1.15f)
    }

    fun upgradeOrBuildSelected() {
        val idx = plots.indexOfFirst { it.id == selectedPlotId }.takeIf { it >= 0 } ?: return
        val plot = plots[idx]
        if (plot.level >= 3) {
            statusBanner = "${plot.kind.displayName} is already Max Level 3!"
            return
        }
        val coinCost = if (plot.level == 0) plot.kind.buildCoinCost else (plot.kind.buildCoinCost.coerceAtLeast(70) * plot.level)
        val foodCost = if (plot.level == 0) plot.kind.buildFoodCost else (plot.kind.buildFoodCost.coerceAtLeast(35) * plot.level)
        if (coins < coinCost || food < foodCost) {
            statusBanner = "Need ${coinCost}c & ${foodCost}f for ${plot.kind.displayName}"
            return
        }
        coins -= coinCost
        food -= foodCost
        val nextLv = plot.level + 1
        plots[idx] = plot.copy(level = nextLv)
        score += 140 * nextLv
        onScoreChanged(score.toLong())
        addPopup(plot.normX, plot.normY - 0.06f, if (plot.level == 0) "BUILT!" else "LV.$nextLv!", LuxuryGoldBright)
        statusBanner = "${plot.kind.displayName} upgraded to Lv.$nextLv!"
        if (plot.kind == VillageBuildingKind.VILLAGER_HUT && villagers.size < villagerCap()) {
            villagers += WalkingVillager(villagers.size + 1, plot.normX, plot.normY, 4, villagers.size.toFloat())
        }
    }

    fun toggleAssignWorker(delta: Int) {
        val idx = plots.indexOfFirst { it.id == selectedPlotId }.takeIf { it >= 0 } ?: return
        val plot = plots[idx]
        if (plot.level <= 0) {
            statusBanner = "Build ${plot.kind.displayName} first!"
            return
        }
        val cap = villagerCap()
        val active = assignedCount()
        if (delta > 0 && active < cap && plot.assignedWorkers < 4) {
            plots[idx] = plot.copy(assignedWorkers = plot.assignedWorkers + 1)
            if (villagers.size < active + 1) {
                villagers += WalkingVillager(villagers.size + 1, 0.5f, 0.44f, plot.id, villagers.size * 1.1f)
            }
            statusBanner = "Assigned villager to ${plot.kind.displayName} (${active + 1}/$cap)"
        } else if (delta < 0 && plot.assignedWorkers > 0) {
            plots[idx] = plot.copy(assignedWorkers = plot.assignedWorkers - 1)
            statusBanner = "Unassigned villager from ${plot.kind.displayName}"
        }
    }

    fun quickHarvestOrRepel() {
        if (raidWarningTimer > 0f) {
            // Emergency defend tap
            raidWarningTimer = 0f
            gems = (gems + 3).coerceAtMost(999)
            score += 160
            onScoreChanged(score.toLong())
            addPopup(0.34f, 0.25f, "RAID REPELLED!", ElectricCyan)
            statusBanner = "Villagers drove the raiders out! +160 pts"
            return
        }
        val idx = plots.indexOfFirst { it.id == selectedPlotId }.takeIf { it >= 0 } ?: return
        val plot = plots[idx]
        if (plot.level <= 0) {
            upgradeOrBuildSelected()
            return
        }
        when (plot.kind) {
            VillageBuildingKind.WHEAT_FARM -> {
                val gain = 14 + plot.level * 6
                food += gain
                score += 15
                addPopup(plot.normX, plot.normY - 0.05f, "+${gain}f", Color(0xFFFFD54F))
            }
            VillageBuildingKind.VILLAGER_HUT, VillageBuildingKind.TOWN_HALL -> {
                val gain = 18 + plot.level * 8
                coins += gain
                score += 15
                addPopup(plot.normX, plot.normY - 0.05f, "+${gain}c", LuxuryGoldBright)
            }
            VillageBuildingKind.GOODS_WORKSHOP -> {
                if (food >= 8) {
                    food -= 8
                    val gGain = 4 + plot.level * 2
                    goods += gGain
                    score += 35 * gGain
                    addPopup(plot.normX, plot.normY - 0.05f, "+${gGain} Goods", EmeraldSuccess)
                } else {
                    statusBanner = "Need 8 Food to hand-craft Goods!"
                }
            }
            VillageBuildingKind.GUARD_TOWER -> {
                gems += 1
                coins += 12
                addPopup(plot.normX, plot.normY - 0.05f, "+1 Gem", ElectricCyan)
            }
        }
        onScoreChanged(score.toLong())
    }

    LaunchedEffect(runKey, ended) {
        var lastNanos = 0L
        while (!ended) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                simTime += dt
                timeLeft = (timeLeft - dt).coerceAtLeast(0f)

                val elapsedFrac = 1f - (timeLeft / stageSpec.durationSec.toFloat().coerceAtLeast(1f))
                if (nextRaidIdx < plan.raidTriggers.size && elapsedFrac >= plan.raidTriggers[nextRaidIdx]) {
                    nextRaidIdx++
                    val towerLevel = plots.firstOrNull { it.kind == VillageBuildingKind.GUARD_TOWER }?.level ?: 0
                    if (towerLevel >= 1) {
                        score += 220
                        onScoreChanged(score.toLong())
                        addPopup(0.34f, 0.25f, "TOWER BLOCKED RAID!", EmeraldSuccess)
                        statusBanner = "Watchtower deflected bandit raid automatically!"
                    } else {
                        raidWarningTimer = 5.0f
                        statusBanner = "BANDIT RAID! Tap Guard Tower or Harvest to repel!"
                    }
                }

                if (raidWarningTimer > 0f) {
                    raidWarningTimer = (raidWarningTimer - dt).coerceAtLeast(0f)
                    if (raidWarningTimer == 0f) {
                        // Raid finishes unblocked -> steals resources
                        val stolenFood = minOf(food, 35)
                        val stolenGoods = minOf(goods, 8)
                        food -= stolenFood
                        goods -= stolenGoods
                        addPopup(0.50f, 0.38f, "-${stolenGoods} Goods Stolen!", CrimsonError)
                        statusBanner = "Raiders looted $stolenGoods Goods & $stolenFood Food!"
                    }
                }

                // Weather penalty on Storm/Golden Dusk if food runs low
                val speedBoost = if (overworkBoost) 1.45f else 1f
                for (i in plots.indices) {
                    val p = plots[i]
                    if (p.level <= 0) continue
                    val workerBonus = if (p.kind == VillageBuildingKind.TOWN_HALL) 1f else (0.35f + p.assignedWorkers * 0.75f)
                    val rate = (0.28f + p.level * 0.14f) * workerBonus * speedBoost
                    var prog = p.cycleProgress + rate * dt
                    if (prog >= 1f) {
                        prog -= 1f
                        when (p.kind) {
                            VillageBuildingKind.TOWN_HALL, VillageBuildingKind.VILLAGER_HUT -> {
                                val gain = (12 + p.level * 8 + p.assignedWorkers * 5)
                                coins += gain
                                addPopup(p.normX, p.normY - 0.05f, "+${gain}c", LuxuryGoldBright)
                            }
                            VillageBuildingKind.WHEAT_FARM -> {
                                val gain = (14 + p.level * 10 + p.assignedWorkers * 7)
                                food += gain
                                addPopup(p.normX, p.normY - 0.05f, "+${gain}f", Color(0xFFFFE082))
                            }
                            VillageBuildingKind.GOODS_WORKSHOP -> {
                                val foodNeeded = 10
                                if (food >= foodNeeded) {
                                    food -= foodNeeded
                                    val crafted = 4 + p.level * 3 + p.assignedWorkers * 3
                                    goods += crafted
                                    score += crafted * 32
                                    onScoreChanged(score.toLong())
                                    addPopup(p.normX, p.normY - 0.05f, "+${crafted} Goods", EmeraldSuccess)
                                }
                            }
                            VillageBuildingKind.GUARD_TOWER -> {
                                gems = (gems + 1).coerceAtMost(999)
                                coins += 10
                                score += 40
                                onScoreChanged(score.toLong())
                            }
                        }
                    }
                    plots[i] = p.copy(cycleProgress = prog)
                }

                // Animate villagers walking smoothly between Town Hall campfire & assigned plots
                for (i in villagers.indices) {
                    val v = villagers[i]
                    val targetPlot = plots.firstOrNull { it.id == v.targetPlotId } ?: plots[0]
                    val dx = targetPlot.normX - v.x
                    val dy = targetPlot.normY - v.y
                    val dist = hypot(dx, dy)
                    if (dist < 0.03f) {
                        val activePlotIds = plots.filter { it.level > 0 }.map { it.id }
                        val nextTarget = activePlotIds[(i + (simTime * 2).toInt()) % activePlotIds.size]
                        villagers[i] = v.copy(targetPlotId = nextTarget, phase = v.phase + dt * 8f)
                    } else {
                        val speed = 0.09f * speedBoost
                        villagers[i] = v.copy(
                            x = v.x + (dx / dist) * speed * dt,
                            y = v.y + (dy / dist) * speed * dt,
                            phase = v.phase + dt * 9f
                        )
                    }
                }

                // Update floating popups
                for (i in popups.indices.reversed()) {
                    val pop = popups[i]
                    val rem = pop.life - dt
                    if (rem <= 0f) {
                        popups.removeAt(i)
                    } else {
                        popups[i] = pop.copy(y = pop.y - 0.04f * dt, life = rem)
                    }
                }

                val currentCap = villagerCap()
                val quotaMet = goods >= plan.targetGoods && currentCap >= plan.targetVillagerCap
                if (quotaMet) {
                    ended = true
                    val finalScore = score + (timeLeft.roundToInt() * 25) + (coins / 2) + (goods * 15)
                    onScoreChanged(finalScore.toLong())
                    onGameFinished(
                        GameSessionOutcome(
                            score = finalScore.toLong(),
                            coinsEarned = 1L,
                            victory = true,
                            nextUnlockedStage = (stageSpec.stageNumber + 1).coerceAtMost(1000).toLong(),
                            dailyMissionCompleted = true,
                            summaryText = "Village Order Fulfilled! Crafted $goods/${plan.targetGoods} Goods with $currentCap villager cap.",
                            completedStageNumber = stageSpec.stageNumber.toLong(),
                            playtimeSec = simTime.roundToInt().coerceAtLeast(10).toLong()
                        )
                    )
                } else if (timeLeft <= 0f) {
                    ended = true
                    onGameFinished(
                        GameSessionOutcome(
                            score = score.toLong(),
                            coinsEarned = 0L,
                            victory = false,
                            nextUnlockedStage = stageSpec.stageNumber.toLong(),
                            dailyMissionCompleted = false,
                            summaryText = "Sunset Reached: Crafted $goods/${plan.targetGoods} Goods & Pop Cap $currentCap/${plan.targetVillagerCap}.",
                            completedStageNumber = 0L,
                            playtimeSec = simTime.roundToInt().coerceAtLeast(10).toLong()
                        )
                    )
                }
            }
        }
    }

    val currentCap = villagerCap()
    val assigned = assignedCount()
    val selectedPlot = plots.firstOrNull { it.id == selectedPlotId } ?: plots[0]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF2E5E24))
    ) {
        // 1. Isometric 2.5D Lush Valley Canvas (Matches Screenshot 2 layout)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(runKey) {
                    detectTapGestures { offset ->
                        val nx = offset.x / size.width.toFloat().coerceAtLeast(1f)
                        val ny = offset.y / size.height.toFloat().coerceAtLeast(1f)
                        val hit = plots.minByOrNull { hypot(it.normX - nx, it.normY - ny) }
                        if (hit != null && hypot(hit.normX - nx, hit.normY - ny) < 0.14f) {
                            selectedPlotId = hit.id
                            quickHarvestOrRepel()
                        }
                    }
                }
        ) {
            drawRoyalVillageValley(
                stageSpec = stageSpec,
                atmosphere = atmosphere,
                simTime = simTime,
                plots = plots,
                selectedPlotId = selectedPlotId,
                villagers = villagers,
                raidActive = raidWarningTimer > 0f
            )
        }

        // Floating Resource Popups in Compose Layer
        popups.forEach { pop ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp),
                contentAlignment = Alignment.TopStart
            ) {
                // Approximate anchored status strip on canvas via BoxWithConstraints avoided; keep clean banner below HUD
            }
        }

        // 2. Top Resource HUD Matching Screenshot 2: [Coins | Food | 3/9 Villager | Goods | Gems | Switch]
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResourceHudPill(
                    icon = Icons.Filled.Bolt,
                    value = "$coins",
                    iconTint = LuxuryGoldBright,
                    modifier = Modifier.weight(1f)
                )
                ResourceHudPill(
                    icon = Icons.Filled.Agriculture,
                    value = "$food",
                    iconTint = Color(0xFFFFD54F),
                    modifier = Modifier.weight(1f)
                )
                // Central Circular Villager Badge (3/9 look!)
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1F5D88),
                    border = BorderStroke(2.dp, Color(0xFF7BE0FF)),
                    modifier = Modifier.size(54.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.People, contentDescription = "Villagers", tint = LuxuryGoldBright, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$assigned/$currentCap",
                            style = MaterialTheme.typography.labelMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                ResourceHudPill(
                    icon = Icons.Filled.Inventory2,
                    value = "$goods/${plan.targetGoods}",
                    iconTint = EmeraldSuccess,
                    modifier = Modifier.weight(1.25f)
                )
                ResourceHudPill(
                    icon = Icons.Filled.Diamond,
                    value = "$gems",
                    iconTint = Color(0xFF00E676),
                    modifier = Modifier.weight(0.85f)
                )
            }

            // Stage Progress & Hustle Toggle Bar
            Surface(
                color = ObsidianSurface.copy(alpha = 0.86f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (raidWarningTimer > 0f) CrimsonError else LuxuryGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (raidWarningTimer > 0f) "RAID IN ${raidWarningTimer.roundToInt()}s!" else statusBanner,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (raidWarningTimer > 0f) Color(0xFFFF8A80) else LuxuryGoldBright,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "${timeLeft.roundToInt()}s",
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (goods.toFloat() / plan.targetGoods.toFloat()).coerceIn(0f, 1f) },
                            color = EmeraldSuccess,
                            trackColor = RoyalBlueDeep,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("2x", style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                        Switch(
                            checked = overworkBoost,
                            onCheckedChange = { overworkBoost = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldSuccess)
                        )
                    }
                }
            }

            if (popups.isNotEmpty()) {
                val latest = popups.last()
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = latest.label,
                        style = MaterialTheme.typography.labelMedium.copy(color = latest.color, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 3. Selected Plot Quick Inspector + Screenshot 2 Circular Action Buttons at Bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showBriefSheet) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface.copy(alpha = 0.95f),
                    border = BorderStroke(1.2.dp, ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("STAGE ${stageSpec.stageNumber} ORDER BRIEF", style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold))
                        Text("1. Goods Target: $goods / ${plan.targetGoods}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite))
                        Text("2. Villager Cap Goal: $currentCap / ${plan.targetVillagerCap} (Upgrade Thatch Huts)", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite))
                        Text("3. Expected Raids: ${plan.raidTriggers.size} (Build Watchtower to auto-defend)", style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright))
                    }
                }
            }

            if (showBuildSheet) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface.copy(alpha = 0.95f),
                    border = BorderStroke(1.2.dp, LuxuryGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${selectedPlot.kind.displayName} (Lv.${selectedPlot.level}/3 • ${selectedPlot.assignedWorkers} Workers)",
                            style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val nextCoin = if (selectedPlot.level == 0) selectedPlot.kind.buildCoinCost else (selectedPlot.kind.buildCoinCost.coerceAtLeast(70) * selectedPlot.level)
                            Button(
                                onClick = { upgradeOrBuildSelected() },
                                enabled = selectedPlot.level < 3,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("village_upgrade_button")
                            ) {
                                Text(
                                    text = if (selectedPlot.level == 0) "Build (${nextCoin}c)" else if (selectedPlot.level < 3) "Upgrade (${nextCoin}c)" else "Max Lv.3",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { toggleAssignWorker(-1) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep),
                                modifier = Modifier.weight(0.7f).height(48.dp).testTag("village_worker_minus")
                            ) { Text("-1", color = PureWhite, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { toggleAssignWorker(1) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier.weight(0.8f).height(48.dp).testTag("village_worker_plus")
                            ) { Text("+Worker", color = PureWhite, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            // Bottom Circular Floating Action Row matching Screenshot 2!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Map / Brief Button
                Surface(
                    onClick = { showBriefSheet = !showBriefSheet },
                    shape = CircleShape,
                    color = Color(0xFF288CC8),
                    border = BorderStroke(3.dp, Color(0xFF0E2A44)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(62.dp).testTag("village_map_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Map, contentDescription = "Stage Order Brief", tint = PureWhite, modifier = Modifier.size(28.dp))
                    }
                }

                // Selected Plot Harvest / Repel Chip
                Button(
                    onClick = { quickHarvestOrRepel() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (raidWarningTimer > 0f) CrimsonError else LuxuryGold,
                        contentColor = if (raidWarningTimer > 0f) PureWhite else RoyalBlueDeep
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(50.dp).testTag("village_harvest_button")
                ) {
                    Icon(
                        imageVector = if (raidWarningTimer > 0f) Icons.Filled.Warning else Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (raidWarningTimer > 0f) "REPEL RAID" else "TAP: ${selectedPlot.kind.displayName}",
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Circular Arrange / Assign Worker Button
                    Surface(
                        onClick = { toggleAssignWorker(1) },
                        shape = CircleShape,
                        color = Color(0xFF288CC8),
                        border = BorderStroke(3.dp, Color(0xFF0E2A44)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(60.dp).testTag("village_assign_circle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.OpenWith, contentDescription = "Assign Villager", tint = PureWhite, modifier = Modifier.size(26.dp))
                        }
                    }

                    // Circular Build Hammer Button
                    Surface(
                        onClick = { showBuildSheet = !showBuildSheet },
                        shape = CircleShape,
                        color = Color(0xFF288CC8),
                        border = BorderStroke(3.dp, Color(0xFF0E2A44)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(64.dp).testTag("village_hammer_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Construction, contentDescription = "Build & Upgrade", tint = PureWhite, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceHudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0E2F44).copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, Color(0xFF4FB3E8).copy(alpha = 0.7f)),
        modifier = modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

private fun DrawScope.drawRoyalVillageValley(
    stageSpec: StageSpec,
    atmosphere: com.example.data.model.StageAtmosphere,
    simTime: Float,
    plots: List<LiveVillagePlot>,
    selectedPlotId: Int,
    villagers: List<WalkingVillager>,
    raidActive: Boolean
) {
    val w = size.width
    val h = size.height
    val isDaylight = stageSpec.stageNumber == 1 || atmosphere.weather == StageWeather.CLEAR_LUXE

    val meadowTop = if (isDaylight) Color(0xFF7EC845) else lerp(Color(0xFF2D6A2E), atmosphere.skyTop, 0.38f)
    val meadowBot = if (isDaylight) Color(0xFF4D942A) else lerp(Color(0xFF1A431C), atmosphere.trackSurface, 0.42f)

    // 1. Lush Rolling Meadow Base
    drawRect(
        brush = Brush.verticalGradient(listOf(meadowTop, meadowBot)),
        topLeft = Offset.Zero,
        size = size
    )

    // Meadow lighter clearing glow under central Town Hall
    drawOval(
        color = if (isDaylight) Color(0xFF9BE055).copy(alpha = 0.45f) else atmosphere.accentColor.copy(alpha = 0.14f),
        topLeft = Offset(w * 0.12f, h * 0.24f),
        size = Size(w * 0.76f, h * 0.56f)
    )

    // 2. Winding Ochre Dirt Paths Connecting Town Hall (plot 0) to all village plots
    val center = Offset(plots[0].normX * w, plots[0].normY * h + 28f)
    val dirtColor = if (isDaylight) Color(0xFFD1A468) else Color(0xFF8C6B43)
    val dirtBorder = Color(0xFF9A713F)

    plots.drop(1).forEach { plot ->
        val pPos = Offset(plot.normX * w, plot.normY * h)
        val mid = Offset((center.x + pPos.x) * 0.5f + 16f, (center.y + pPos.y) * 0.5f - 10f)
        val path = Path().apply {
            moveTo(center.x, center.y)
            quadraticTo(mid.x, mid.y, pPos.x, pPos.y)
        }
        drawPath(path, dirtBorder, style = Stroke(width = 24f, cap = StrokeCap.Round))
        drawPath(path, dirtColor, style = Stroke(width = 16f, cap = StrokeCap.Round))
    }

    // 3. Framing Pine & Autumn Oak Forest + Mossy Boulders along Valley Perimeter (matching Screenshot 2)
    val borderTrees = listOf(
        Triple(0.08f, 0.18f, true), Triple(0.20f, 0.16f, false), Triple(0.62f, 0.20f, true),
        Triple(0.82f, 0.22f, false), Triple(0.92f, 0.34f, true), Triple(0.07f, 0.48f, false),
        Triple(0.90f, 0.76f, true), Triple(0.10f, 0.80f, false), Triple(0.93f, 0.45f, false)
    )
    borderTrees.forEachIndexed { idx, (tx, ty, isPine) ->
        val px = tx * w
        val py = ty * h
        // Tree shadow
        drawOval(
            color = ObsidianBlack.copy(alpha = 0.24f),
            topLeft = Offset(px - 22f, py + 8f),
            size = Size(44f, 16f)
        )
        if (isPine) {
            val darkPine = Color(0xFF1F5428)
            val brightPine = Color(0xFF2F7538)
            for (tier in 0..2) {
                val tri = Path().apply {
                    moveTo(px, py - 58f + tier * 14f)
                    lineTo(px - 22f - tier * 5f, py - 18f + tier * 14f)
                    lineTo(px + 22f + tier * 5f, py - 18f + tier * 14f)
                    close()
                }
                drawPath(tri, if (tier % 2 == 0) brightPine else darkPine)
            }
        } else {
            // Amber/Lush oak canopy
            val foliage = if (idx == 8) Color(0xFFE6A119) else Color(0xFF2D6E32)
            drawCircle(color = foliage, radius = 28f, center = Offset(px, py - 24f))
            drawCircle(color = foliage.copy(alpha = 0.8f), radius = 20f, center = Offset(px - 14f, py - 16f))
        }
    }

    // Scenic Boulders near top hills
    listOf(Offset(w * 0.06f, h * 0.26f), Offset(w * 0.74f, h * 0.19f)).forEach { rock ->
        drawOval(color = Color(0xFF7B858C), topLeft = rock, size = Size(46f, 30f))
        drawOval(color = Color(0xFFA0AAB0), topLeft = Offset(rock.x + 6f, rock.y + 4f), size = Size(24f, 14f))
    }

    // 4. Village Plots & Buildings (sorted by Y for proper 2.5D depth)
    plots.sortedBy { it.normY }.forEach { plot ->
        val px = plot.normX * w
        val py = plot.normY * h
        val isSelected = plot.id == selectedPlotId

        if (isSelected) {
            drawOval(
                color = ElectricCyan.copy(alpha = 0.55f),
                topLeft = Offset(px - 44f, py - 16f),
                size = Size(88f, 38f),
                style = Stroke(width = 4f)
            )
        }

        if (plot.level <= 0) {
            // Unbuilt Foundation Pad
            drawOval(
                color = Color(0xFF8C6E48).copy(alpha = 0.7f),
                topLeft = Offset(px - 28f, py - 12f),
                size = Size(56f, 24f)
            )
            drawOval(
                color = LuxuryGold.copy(alpha = 0.75f),
                topLeft = Offset(px - 28f, py - 12f),
                size = Size(56f, 24f),
                style = Stroke(width = 2.5f)
            )
        } else {
            when (plot.kind) {
                VillageBuildingKind.TOWN_HALL -> {
                    // Grand Lodge + Crackling Campfire in front (centerpiece of Screenshot 2!)
                    val r = 46f + plot.level * 5f
                    drawOval(color = ObsidianBlack.copy(alpha = 0.30f), topLeft = Offset(px - r, py - 12f), size = Size(r * 2f, r * 0.8f))
                    // Lodge cylindrical wall
                    drawOval(color = Color(0xFF8D4E2A), topLeft = Offset(px - r * 0.85f, py - 34f), size = Size(r * 1.7f, r * 0.8f))
                    // Conical thatched dome
                    val dome = Path().apply {
                        moveTo(px, py - 86f - plot.level * 4f)
                        lineTo(px - r * 0.96f, py - 24f)
                        lineTo(px + r * 0.96f, py - 24f)
                        close()
                    }
                    drawPath(dome, Color(0xFFC89B54))
                    drawPath(dome, Color(0xFF6E4720), style = Stroke(width = 2.5f))
                    // Timber Rib Beams
                    drawLine(Color(0xFF5D3A1A), Offset(px, py - 86f - plot.level * 4f), Offset(px - r * 0.55f, py - 20f), strokeWidth = 4f)
                    drawLine(Color(0xFF5D3A1A), Offset(px, py - 86f - plot.level * 4f), Offset(px + r * 0.55f, py - 20f), strokeWidth = 4f)

                    // Crackling Stone Campfire in front of Grand Lodge
                    val fireY = py + 26f
                    drawCircle(color = Color(0xFF6D685F), radius = 14f, center = Offset(px, fireY))
                    val flameH = 18f + sin(simTime * 14f) * 5f
                    drawOval(
                        color = Color(0xFFFF6D00),
                        topLeft = Offset(px - 8f, fireY - flameH),
                        size = Size(16f, flameH + 4f)
                    )
                    drawOval(
                        color = Color(0xFFFFEA00),
                        topLeft = Offset(px - 4.5f, fireY - flameH * 0.7f),
                        size = Size(9f, flameH * 0.7f)
                    )
                }

                VillageBuildingKind.VILLAGER_HUT -> {
                    val r = 24f + plot.level * 4f
                    drawOval(color = ObsidianBlack.copy(alpha = 0.28f), topLeft = Offset(px - r, py - 6f), size = Size(r * 2f, r * 0.8f))
                    val hut = Path().apply {
                        moveTo(px, py - 46f - plot.level * 5f)
                        lineTo(px - r, py + 4f)
                        lineTo(px + r, py + 4f)
                        close()
                    }
                    drawPath(hut, Color(0xFFB88844))
                    drawPath(hut, Color(0xFF5A3918), style = Stroke(width = 2f))
                    // Pole tips sticking out top
                    drawLine(Color(0xFF4A2E12), Offset(px - 5f, py - 52f - plot.level * 5f), Offset(px + 6f, py - 38f), strokeWidth = 3f)
                    drawLine(Color(0xFF4A2E12), Offset(px + 5f, py - 52f - plot.level * 5f), Offset(px - 6f, py - 38f), strokeWidth = 3f)
                    // Doorway
                    drawRoundRect(
                        color = Color(0xFF2D190C),
                        topLeft = Offset(px - 6f, py - 14f),
                        size = Size(12f, 18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                VillageBuildingKind.WHEAT_FARM -> {
                    // Rich Golden Wheat Field Cluster (bottom-right of Screenshot 2)
                    drawOval(
                        color = Color(0xFF9C7238),
                        topLeft = Offset(px - 38f, py - 16f),
                        size = Size(76f, 34f)
                    )
                    for (stalk in -4..4) {
                        val sx = px + stalk * 7.5f
                        val sway = sin(simTime * 3.5f + stalk) * 3f
                        drawLine(
                            color = Color(0xFFFFC107),
                            start = Offset(sx, py + 6f),
                            end = Offset(sx + sway, py - 20f - plot.level * 3f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color(0xFFFFE57F),
                            radius = 3.2f,
                            center = Offset(sx + sway, py - 22f - plot.level * 3f)
                        )
                    }
                }

                VillageBuildingKind.GOODS_WORKSHOP -> {
                    // Side Dome Craft Annex + Crates
                    val r = 28f + plot.level * 3f
                    drawOval(color = ObsidianBlack.copy(alpha = 0.25f), topLeft = Offset(px - r, py - 6f), size = Size(r * 2f, r * 0.7f))
                    drawRoundRect(color = Color(0xFFD9643A), topLeft = Offset(px - r * 0.75f, py - 26f), size = Size(r * 1.5f, 28f), cornerRadius = CornerRadius(8f, 8f))
                    drawArc(
                        color = Color(0xFFD7AD66),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(px - r * 0.85f, py - 50f),
                        size = Size(r * 1.7f, 44f)
                    )
                    // Perfume Crate
                    drawRoundRect(color = Color(0xFF6D421D), topLeft = Offset(px + r * 0.5f, py - 6f), size = Size(16f, 16f), cornerRadius = CornerRadius(3f, 3f))
                }

                VillageBuildingKind.GUARD_TOWER -> {
                    drawOval(color = ObsidianBlack.copy(alpha = 0.28f), topLeft = Offset(px - 22f, py - 4f), size = Size(44f, 16f))
                    drawRoundRect(color = Color(0xFF5D3A1A), topLeft = Offset(px - 14f, py - 54f), size = Size(28f, 56f), cornerRadius = CornerRadius(4f, 4f))
                    drawRoundRect(color = LuxuryGold, topLeft = Offset(px - 18f, py - 60f), size = Size(36f, 12f), cornerRadius = CornerRadius(4f, 4f))
                    drawCircle(color = ElectricCyan, radius = 6f, center = Offset(px, py - 44f))
                }
            }

            // Progress production ring above active buildings
            drawArc(
                color = LuxuryGoldBright,
                startAngle = -90f,
                sweepAngle = 360f * plot.cycleProgress,
                useCenter = false,
                topLeft = Offset(px - 11f, py - 74f),
                size = Size(22f, 22f),
                style = Stroke(width = 3.5f)
            )
        }
    }

    // 5. Animated Villagers Walking Along Paths
    villagers.forEach { v ->
        val vx = v.x * w
        val vy = v.y * h
        val bob = abs(sin(v.phase)) * 4f
        drawOval(color = ObsidianBlack.copy(alpha = 0.26f), topLeft = Offset(vx - 7f, vy + 2f), size = Size(14f, 6f))
        // Tunic body
        drawRoundRect(
            color = Color(0xFF795548),
            topLeft = Offset(vx - 6f, vy - 18f - bob),
            size = Size(12f, 16f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Head
        drawCircle(color = Color(0xFFF0C29C), radius = 5.5f, center = Offset(vx, vy - 23f - bob))
        // Hair/Beard silhouette
        drawCircle(color = Color(0xFF3E2723), radius = 5.8f, center = Offset(vx, vy - 25f - bob))
    }

    // 6. Raid Alert Border Vignette
    if (raidActive) {
        val alpha = 0.22f + abs(sin(simTime * 7f)) * 0.22f
        drawRect(
            color = CrimsonError.copy(alpha = alpha),
            topLeft = Offset.Zero,
            size = size,
            style = Stroke(width = 16f)
        )
    }
}
