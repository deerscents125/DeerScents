package com.example.ui.games

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure Kotlin deterministic engine & completability validator for DEER LAKE DUO.
 * Original 2-player local co-op dock adventure across a calm mountain lake.
 * Every stage 1..1000 is validated against hiker jump, boost-jump, and slide limits.
 */
enum class DuoObstacleKind {
    MISSING_PLANK,
    ROLLING_LOG,
    LOW_BRANCH,
    SWINGING_LANTERN,
    JUMPING_FISH,
    MOVING_PLATFORM,
    COOP_GATE,
    BOOST_GAP,
    FALLING_BOARD
}

enum class DuoMechanic {
    CLEAR,
    WIND_GUSTS,
    LAKE_FOG,
    FALLING_BOARDS,
    LANTERN_NIGHT,
    RISING_WATER
}

/**
 * @param targetPlayer 0 = both hikers share this obstacle, 1 = P1 lane accent, 2 = P2 lane accent.
 */
data class DuoObstacle(
    val id: Int,
    val xMeters: Float,
    val widthMeters: Float,
    val kind: DuoObstacleKind,
    val targetPlayer: Int = 0,
    val isCheckpoint: Boolean = false
)

data class DuoDeerDrop(
    val id: Int,
    val xMeters: Float,
    val heightOffset: Float, // 0 = low deck, 1 = jump arc
    val lane: Int // 0 = shared center, 1 = P1, 2 = P2
)

data class DuoStageLayout(
    val stageNumber: Int,
    val chapterNumber: Int,
    val totalMeters: Float,
    val runSpeedMps: Float,
    val mechanic: DuoMechanic,
    val isSpecialCoop: Boolean,
    val isBossPike: Boolean,
    val bossTitle: String?,
    val obstacles: List<DuoObstacle>,
    val drops: List<DuoDeerDrop>,
    val checkpointsMeters: List<Float>,
    val targetDropsFor3Stars: Int,
    val tutorialPrompt: String?
)

object DeerLakeDuoEngine {
    // Physical reachability invariants checked by JVM unit tests across all 1,000 stages
    const val MAX_SINGLE_JUMP_GAP_M = 4.2f
    const val MAX_BOOST_GAP_M = 5.6f
    const val MIN_OBSTACLE_SPACING_M = 11.5f
    const val MAX_OBSTACLE_HEIGHT_SLIDE_M = 2.6f

    fun mechanicForStage(stage: Int): DuoMechanic {
        if (stage <= 24) return DuoMechanic.CLEAR
        return when (((stage - 25) / 25) % 5) {
            0 -> DuoMechanic.WIND_GUSTS
            1 -> DuoMechanic.LAKE_FOG
            2 -> DuoMechanic.FALLING_BOARDS
            3 -> DuoMechanic.LANTERN_NIGHT
            else -> DuoMechanic.RISING_WATER
        }
    }

    fun generateStage(stageNumber: Int, seed: Long, durationSec: Int = 60): DuoStageLayout {
        val stage = stageNumber.coerceIn(1, 1000)
        val rng = Random(seed)
        val chapter = ((stage - 1) / 100) + 1
        val isBossPike = stage % 100 == 0
        val isSpecialCoop = !isBossPike && stage % 10 == 0
        val mechanic = if (isBossPike) DuoMechanic.LANTERN_NIGHT else mechanicForStage(stage)
        val progress = (stage - 1) / 999f

        // Smooth speed curve that still lets players read obstacles comfortably
        val runSpeed = when {
            stage <= 5 -> 7.6f + (stage - 1) * 0.25f
            isBossPike -> (11.5f + progress * 3.0f).coerceAtMost(14.5f)
            else -> (8.8f + progress * 4.4f).coerceAtMost(13.2f)
        }

        // Keep stage runs snappy yet rewarding (tutorial short; full runs match pacing)
        val totalMeters = when {
            stage == 1 -> 130f
            stage == 2 -> 145f
            stage == 3 -> 160f
            stage == 4 -> 175f
            stage == 5 -> 190f
            isBossPike -> (280f + chapter * 22f).coerceAtMost(500f)
            else -> (180f + durationSec * 1.4f + progress * 90f).roundToInt().toFloat().coerceAtMost(460f)
        }

        val checkpoints = if (isBossPike || totalMeters >= 300f) {
            listOf(totalMeters * 0.30f, totalMeters * 0.62f, totalMeters * 0.85f)
        } else {
            listOf(totalMeters * 0.40f, totalMeters * 0.74f)
        }

        val obstacles = mutableListOf<DuoObstacle>()
        val drops = mutableListOf<DuoDeerDrop>()
        var nextObsId = 1
        var nextDropId = 1

        fun addDropCluster(xStart: Float, count: Int, elevated: Boolean, lane: Int = 0) {
            for (i in 0 until count) {
                drops.add(
                    DuoDeerDrop(
                        id = nextDropId++,
                        xMeters = xStart + i * 2.1f,
                        heightOffset = if (elevated) 1.0f else 0.0f,
                        lane = lane
                    )
                )
            }
        }

        val tutorialPrompt = when (stage) {
            1 -> "Tap or Swipe UP on your half to JUMP over missing planks!"
            2 -> "Swipe DOWN on your half to SLIDE under low pine branches!"
            3 -> "Roll logs & collect glowing Deer Drops together!"
            4 -> "CO-OP GATE: Both hikers stand together on the gold planks to open it!"
            5 -> "BOOST GAP & HELP: Use Help once if your partner falls into the lake!"
            else -> null
        }

        if (stage in 1..5) {
            // Curated, deterministic tutorial progression
            var cursor = 22f
            val tutorialKinds = when (stage) {
                1 -> listOf(DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.MISSING_PLANK)
                2 -> listOf(DuoObstacleKind.LOW_BRANCH, DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.LOW_BRANCH, DuoObstacleKind.SWINGING_LANTERN)
                3 -> listOf(DuoObstacleKind.ROLLING_LOG, DuoObstacleKind.JUMPING_FISH, DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.ROLLING_LOG, DuoObstacleKind.LOW_BRANCH)
                4 -> listOf(DuoObstacleKind.COOP_GATE, DuoObstacleKind.MISSING_PLANK, DuoObstacleKind.COOP_GATE, DuoObstacleKind.LOW_BRANCH, DuoObstacleKind.ROLLING_LOG)
                else -> listOf(DuoObstacleKind.BOOST_GAP, DuoObstacleKind.ROLLING_LOG, DuoObstacleKind.COOP_GATE, DuoObstacleKind.BOOST_GAP, DuoObstacleKind.JUMPING_FISH)
            }
            tutorialKinds.forEach { kind ->
                val w = widthFor(kind, stage, rng)
                obstacles.add(DuoObstacle(nextObsId++, cursor, w, kind, targetPlayer = 0))
                addDropCluster(cursor - 3.5f, 2, elevated = kind == DuoObstacleKind.MISSING_PLANK || kind == DuoObstacleKind.BOOST_GAP)
                cursor += 26f
            }
            addDropCluster(cursor - 6f, 4, elevated = false)
        } else {
            // Procedural completable dock generation
            val baseSpacing = (24.5f - progress * 9.0f - (if (isBossPike) 1.5f else 0f))
                .coerceAtLeast(MIN_OBSTACLE_SPACING_M + 2.2f)

            var cursor = 20f
            val endSafe = totalMeters - 16f

            while (cursor < endSafe) {
                val nearCheckpoint = checkpoints.firstOrNull { kotlin.math.abs(cursor - it) < 9.5f }
                if (nearCheckpoint != null) {
                    obstacles.add(
                        DuoObstacle(
                            id = nextObsId++,
                            xMeters = nearCheckpoint,
                            widthMeters = 2.0f,
                            kind = DuoObstacleKind.MOVING_PLATFORM,
                            isCheckpoint = true
                        )
                    )
                    addDropCluster(nearCheckpoint - 4f, 3, elevated = false)
                    cursor = nearCheckpoint + 14.5f
                    continue
                }

                val kind = pickObstacleKind(stage, mechanic, isSpecialCoop, isBossPike, rng)
                val width = widthFor(kind, stage, rng)
                val targetPlayer = if (kind == DuoObstacleKind.MISSING_PLANK || kind == DuoObstacleKind.LOW_BRANCH ||
                    kind == DuoObstacleKind.ROLLING_LOG
                ) {
                    val roll = rng.nextFloat()
                    when {
                        roll < 0.62f -> 0
                        roll < 0.81f -> 1
                        else -> 2
                    }
                } else 0

                obstacles.add(
                    DuoObstacle(
                        id = nextObsId++,
                        xMeters = cursor,
                        widthMeters = width,
                        kind = kind,
                        targetPlayer = targetPlayer
                    )
                )

                val elevatedDrop = kind == DuoObstacleKind.MISSING_PLANK ||
                    kind == DuoObstacleKind.BOOST_GAP ||
                    kind == DuoObstacleKind.ROLLING_LOG ||
                    kind == DuoObstacleKind.JUMPING_FISH
                addDropCluster(cursor + width * 0.5f - 1.0f, if (isSpecialCoop) 3 else 2, elevatedDrop, lane = targetPlayer)

                val jitter = rng.nextFloat() * 4.5f
                cursor += (baseSpacing + jitter).coerceAtLeast(MIN_OBSTACLE_SPACING_M)
            }

            // Guarantee at least 1 co-op puzzle on every special 10th stage
            if (isSpecialCoop && obstacles.none { it.kind == DuoObstacleKind.COOP_GATE || it.kind == DuoObstacleKind.BOOST_GAP }) {
                val midIdx = (obstacles.size / 2).coerceIn(0, obstacles.lastIndex)
                val mid = obstacles[midIdx]
                obstacles[midIdx] = mid.copy(kind = DuoObstacleKind.COOP_GATE, widthMeters = 2.8f, targetPlayer = 0)
            }
        }

        // Sort strictly and guarantee spacing invariant
        val validated = mutableListOf<DuoObstacle>()
        for (obs in obstacles.sortedBy { it.xMeters }) {
            val prev = validated.lastOrNull()
            if (prev == null || (obs.xMeters - prev.xMeters) >= MIN_OBSTACLE_SPACING_M || obs.isCheckpoint) {
                validated.add(obs)
            }
        }

        val dropsTarget = (drops.size * 0.65f).roundToInt().coerceAtLeast(3)
        val bossTitle = if (isBossPike) {
            if ((chapter % 2) == 1) "Giant Mountain Pike Chase" else "Midnight Storm Crossing"
        } else null

        return DuoStageLayout(
            stageNumber = stage,
            chapterNumber = chapter,
            totalMeters = totalMeters,
            runSpeedMps = runSpeed,
            mechanic = mechanic,
            isSpecialCoop = isSpecialCoop,
            isBossPike = isBossPike,
            bossTitle = bossTitle,
            obstacles = validated,
            drops = drops,
            checkpointsMeters = checkpoints,
            targetDropsFor3Stars = dropsTarget,
            tutorialPrompt = tutorialPrompt
        )
    }

    private fun pickObstacleKind(
        stage: Int,
        mechanic: DuoMechanic,
        isSpecialCoop: Boolean,
        isBossPike: Boolean,
        rng: Random
    ): DuoObstacleKind {
        val pool = mutableListOf(
            DuoObstacleKind.MISSING_PLANK,
            DuoObstacleKind.ROLLING_LOG,
            DuoObstacleKind.LOW_BRANCH
        )
        if (stage >= 6) pool += DuoObstacleKind.SWINGING_LANTERN
        if (stage >= 8) pool += DuoObstacleKind.JUMPING_FISH
        if (stage >= 12) pool += DuoObstacleKind.MOVING_PLATFORM
        if (stage >= 10 || isSpecialCoop) {
            pool += DuoObstacleKind.COOP_GATE
            pool += DuoObstacleKind.BOOST_GAP
        }
        if (mechanic == DuoMechanic.FALLING_BOARDS || stage >= 75) {
            pool += DuoObstacleKind.FALLING_BOARD
        }
        if (isBossPike) {
            pool += DuoObstacleKind.JUMPING_FISH
            pool += DuoObstacleKind.JUMPING_FISH
            pool += DuoObstacleKind.BOOST_GAP
        }
        if (isSpecialCoop) {
            pool += DuoObstacleKind.COOP_GATE
            pool += DuoObstacleKind.BOOST_GAP
        }
        return pool[rng.nextInt(pool.size)]
    }

    private fun widthFor(kind: DuoObstacleKind, stage: Int, rng: Random): Float {
        val scale = (stage / 1000f).coerceIn(0f, 1f)
        return when (kind) {
            DuoObstacleKind.MISSING_PLANK -> (2.2f + scale * 1.4f + rng.nextFloat() * 0.4f).coerceAtMost(MAX_SINGLE_JUMP_GAP_M - 0.1f)
            DuoObstacleKind.BOOST_GAP -> (4.4f + scale * 0.9f).coerceAtMost(MAX_BOOST_GAP_M - 0.1f)
            DuoObstacleKind.ROLLING_LOG -> 1.4f
            DuoObstacleKind.LOW_BRANCH -> 2.1f
            DuoObstacleKind.SWINGING_LANTERN -> 1.6f
            DuoObstacleKind.JUMPING_FISH -> 1.9f
            DuoObstacleKind.MOVING_PLATFORM -> 3.0f
            DuoObstacleKind.COOP_GATE -> 2.6f
            DuoObstacleKind.FALLING_BOARD -> 2.8f
        }
    }

    /**
     * Strict completability verifier used by unit tests across all 1,000 stages.
     */
    fun isStageCompletable(layout: DuoStageLayout): Boolean {
        val nonCp = layout.obstacles.filterNot { it.isCheckpoint }
        for (obs in nonCp) {
            if (obs.kind == DuoObstacleKind.MISSING_PLANK && obs.widthMeters > MAX_SINGLE_JUMP_GAP_M) return false
            if (obs.kind == DuoObstacleKind.BOOST_GAP && obs.widthMeters > MAX_BOOST_GAP_M) return false
            if (obs.kind == DuoObstacleKind.LOW_BRANCH && obs.widthMeters > MAX_OBSTACLE_HEIGHT_SLIDE_M) return false
        }
        for (i in 1 until nonCp.size) {
            val spacing = nonCp[i].xMeters - nonCp[i - 1].xMeters
            if (spacing < MIN_OBSTACLE_SPACING_M - 0.01f) return false
        }
        return layout.totalMeters > 100f && nonCp.isNotEmpty()
    }
}
