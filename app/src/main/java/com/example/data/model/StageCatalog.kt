package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.exp
import kotlin.math.roundToInt

enum class StageTier {
    STANDARD,
    SPECIAL_10,
    BOSS_100
}

enum class StageWeather {
    CLEAR_LUXE,
    GOLDEN_DUSK,
    NEON_NIGHT,
    EMERALD_RAIN,
    AURORA_FROST,
    CRIMSON_STORM,
    AMBER_HAZARD
}

data class StageAtmosphere(
    val label: String,
    val weather: StageWeather,
    val skyTop: Color,
    val skyBottom: Color,
    val trackSurface: Color,
    val accentColor: Color,
    val horizonColor: Color,
    val twistLabel: String
)

data class StageScenery(
    val chapterNumber: Int,
    val name: String,
    val skyTop: Color,
    val skyBottom: Color,
    val trackSurface: Color,
    val accentColor: Color,
    val horizonColor: Color
)

data class StageSpec(
    val game: ArcadeGameId,
    val stageNumber: Int,
    val chapterNumber: Int,
    val title: String,
    val environmentName: String,
    val scenery: StageScenery,
    val objectiveText: String,
    val tier: StageTier,
    val difficultyFactor: Float,
    val durationSec: Int,
    val checkpointFractions: List<Float>,
    val targetGoalValue: Int,
    val secondaryLimitValue: Int,
    val deterministicSeed: Long,
    val baseRewardCoins: Int = 1
) {
    val isSpecialChallenge: Boolean get() = tier != StageTier.STANDARD
    val checkpointCount: Int get() = checkpointFractions.size
}

object StageCatalog {

    val SCENERY_BIOMES: List<StageScenery> = listOf(
        StageScenery(
            chapterNumber = 1,
            name = "Royal Atelier Sapphire",
            skyTop = Color(0xFF060E24),
            skyBottom = Color(0xFF102454),
            trackSurface = Color(0xFF0B1736),
            accentColor = Color(0xFF00E5FF),
            horizonColor = Color(0xFFD4AF37)
        ),
        StageScenery(
            chapterNumber = 2,
            name = "Golden Amber Dunes",
            skyTop = Color(0xFF1C1306),
            skyBottom = Color(0xFF3E290C),
            trackSurface = Color(0xFF261A09),
            accentColor = Color(0xFFFFB300),
            horizonColor = Color(0xFFFFE082)
        ),
        StageScenery(
            chapterNumber = 3,
            name = "Emerald Botanical Vault",
            skyTop = Color(0xFF061B15),
            skyBottom = Color(0xFF0D3B2C),
            trackSurface = Color(0xFF08251C),
            accentColor = Color(0xFF00E676),
            horizonColor = Color(0xFFD4AF37)
        ),
        StageScenery(
            chapterNumber = 4,
            name = "Crimson Rose Sanctuary",
            skyTop = Color(0xFF200812),
            skyBottom = Color(0xFF471226),
            trackSurface = Color(0xFF2A0C18),
            accentColor = Color(0xFFFF4081),
            horizonColor = Color(0xFFF5D06F)
        ),
        StageScenery(
            chapterNumber = 5,
            name = "Margalla Electric Twilight",
            skyTop = Color(0xFF0D1033),
            skyBottom = Color(0xFF1C2466),
            trackSurface = Color(0xFF121742),
            accentColor = Color(0xFF448AFF),
            horizonColor = Color(0xFF00E5FF)
        ),
        StageScenery(
            chapterNumber = 6,
            name = "Obsidian Oud Citadel",
            skyTop = Color(0xFF0E0E17),
            skyBottom = Color(0xFF232136),
            trackSurface = Color(0xFF161524),
            accentColor = Color(0xFFB388FF),
            horizonColor = Color(0xFFD4AF37)
        ),
        StageScenery(
            chapterNumber = 7,
            name = "Gwadar Pearl Horizon",
            skyTop = Color(0xFF041922),
            skyBottom = Color(0xFF0B3847),
            trackSurface = Color(0xFF07232E),
            accentColor = Color(0xFF18FFFF),
            horizonColor = Color(0xFFFFD54F)
        ),
        StageScenery(
            chapterNumber = 8,
            name = "Saffron Sunset Boulevard",
            skyTop = Color(0xFF1C0E24),
            skyBottom = Color(0xFF3E1C4A),
            trackSurface = Color(0xFF271230),
            accentColor = Color(0xFFFF6E40),
            horizonColor = Color(0xFFFFD740)
        ),
        StageScenery(
            chapterNumber = 9,
            name = "Crystal Glacier Pavilion",
            skyTop = Color(0xFF091829),
            skyBottom = Color(0xFF163859),
            trackSurface = Color(0xFF0E233A),
            accentColor = Color(0xFF80D8FF),
            horizonColor = Color(0xFFFFFFFF)
        ),
        StageScenery(
            chapterNumber = 10,
            name = "Imperial Crown Zenith",
            skyTop = Color(0xFF140724),
            skyBottom = Color(0xFF2E1150),
            trackSurface = Color(0xFF1B0B30),
            accentColor = Color(0xFFFFD700),
            horizonColor = Color(0xFF00E5FF)
        )
    )

    fun getSceneryForStage(stageNumber: Int): StageScenery {
        val chapterZeroBased = ((stageNumber.coerceIn(1, 1000) - 1) / 100).coerceIn(0, 9)
        return SCENERY_BIOMES[chapterZeroBased]
    }

    fun getStageAtmosphere(stageNumber: Int, base: StageScenery = getSceneryForStage(stageNumber)): StageAtmosphere {
        val st = stageNumber.coerceIn(1, 1000)
        val variant = (st - 1) % 7
        return when (variant) {
            0 -> StageAtmosphere(
                label = "Sunlit Azure",
                weather = StageWeather.CLEAR_LUXE,
                skyTop = base.skyTop,
                skyBottom = base.skyBottom,
                trackSurface = base.trackSurface,
                accentColor = base.accentColor,
                horizonColor = base.horizonColor,
                twistLabel = "Balanced Precision"
            )
            1 -> StageAtmosphere(
                label = "Golden Dusk",
                weather = StageWeather.GOLDEN_DUSK,
                skyTop = lerp(base.skyTop, Color(0xFF2E1705), 0.55f),
                skyBottom = lerp(base.skyBottom, Color(0xFF8C4312), 0.52f),
                trackSurface = lerp(base.trackSurface, Color(0xFF2D1A0B), 0.48f),
                accentColor = Color(0xFFFFD54F),
                horizonColor = Color(0xFFFF8A65),
                twistLabel = "Crosswind Surge"
            )
            2 -> StageAtmosphere(
                label = "Neon Midnight",
                weather = StageWeather.NEON_NIGHT,
                skyTop = lerp(base.skyTop, Color(0xFF040717), 0.72f),
                skyBottom = lerp(base.skyBottom, Color(0xFF14184D), 0.65f),
                trackSurface = Color(0xFF070B1E),
                accentColor = Color(0xFF00E5FF),
                horizonColor = Color(0xFFE040FB),
                twistLabel = "High-Velocity Blitz"
            )
            3 -> StageAtmosphere(
                label = "Emerald Monsoon",
                weather = StageWeather.EMERALD_RAIN,
                skyTop = lerp(base.skyTop, Color(0xFF041C1A), 0.65f),
                skyBottom = lerp(base.skyBottom, Color(0xFF0E4A42), 0.58f),
                trackSurface = Color(0xFF072320),
                accentColor = Color(0xFF00E676),
                horizonColor = Color(0xFF64FFDA),
                twistLabel = "Slick Drift Rain"
            )
            4 -> StageAtmosphere(
                label = "Aurora Zenith",
                weather = StageWeather.AURORA_FROST,
                skyTop = lerp(base.skyTop, Color(0xFF081A33), 0.62f),
                skyBottom = lerp(base.skyBottom, Color(0xFF184B6E), 0.58f),
                trackSurface = Color(0xFF0B2239),
                accentColor = Color(0xFF80D8FF),
                horizonColor = Color(0xFFA7FFEB),
                twistLabel = "Twin-Hazard Gate"
            )
            5 -> StageAtmosphere(
                label = "Crimson Eclipse",
                weather = StageWeather.CRIMSON_STORM,
                skyTop = lerp(base.skyTop, Color(0xFF210612), 0.68f),
                skyBottom = lerp(base.skyBottom, Color(0xFF59142B), 0.60f),
                trackSurface = Color(0xFF1F0914),
                accentColor = Color(0xFFFF5252),
                horizonColor = Color(0xFFFFD180),
                twistLabel = "Aggressive Gauntlet"
            )
            else -> StageAtmosphere(
                label = "Imperial Amber",
                weather = StageWeather.AMBER_HAZARD,
                skyTop = lerp(base.skyTop, Color(0xFF1A1205), 0.60f),
                skyBottom = lerp(base.skyBottom, Color(0xFF4F340B), 0.58f),
                trackSurface = Color(0xFF221606),
                accentColor = Color(0xFFFFB300),
                horizonColor = Color(0xFFFFF176),
                twistLabel = "Apex Endurance"
            )
        }
    }

    fun computeStageDurationSec(stageNumber: Int): Int {
        val stage = stageNumber.coerceIn(1, 1000)
        // Smoothly rises from 60s at Stage 1 to 180s (3 minutes) at Stage 1000
        return (60f + ((stage - 1) / 999f) * 120f).roundToInt().coerceIn(60, 180)
    }

    fun computeDeterministicSeed(game: ArcadeGameId, stageNumber: Int): Long {
        var h = 0x9E3779B97F4A7C15UL.toLong()
        for (ch in game.id) {
            h = (h * 31L) xor ch.code.toLong()
        }
        h = (h * 1315423911L) xor (stageNumber.toLong() * 0x517CC1B727220A95L)
        return h xor (h ushr 29)
    }

    fun getStageSpec(
        game: ArcadeGameId,
        rawStageNumber: Int,
        difficultyMultiplier: Double = 1.0,
        configBaseCoins: Int? = null
    ): StageSpec {
        val stage = rawStageNumber.coerceIn(1, game.totalStages.coerceAtLeast(1))
        val tier = when {
            stage % 100 == 0 -> StageTier.BOSS_100
            stage % 10 == 0 -> StageTier.SPECIAL_10
            else -> StageTier.STANDARD
        }

        val scenery = getSceneryForStage(stage)
        val atmosphere = getStageAtmosphere(stage, scenery)
        val chapter = scenery.chapterNumber
        val progress = (stage - 1) / 999f
        val mult = difficultyMultiplier.coerceIn(0.5, 2.5).toFloat()
        val tierBonus = when (tier) {
            StageTier.BOSS_100 -> 0.34f
            StageTier.SPECIAL_10 -> 0.18f
            StageTier.STANDARD -> 0f
        }
        // Noticeably ramps even across Stages 1 -> 2 -> 3 -> 4 while monotonically scaling to 1000
        val earlyRamp = (1f - exp(-((stage - 1) / 40.0)).toFloat()) * 0.30f
        val stageTwistDelta = ((stage - 1) % 5) * 0.032f
        val difficulty = (0.96f + progress * 1.38f + earlyRamp + stageTwistDelta + tierBonus) * mult
        val durationSec = computeStageDurationSec(stage)
        val checkpoints = if (durationSec >= 110) listOf(0.25f, 0.50f, 0.75f) else listOf(0.33f, 0.67f)
        val seed = computeDeterministicSeed(game, stage)
        val rewardCoins = 1

        return when (game) {
            ArcadeGameId.DEER_RUNNER, ArcadeGameId.ENDLESS_RUNNER -> {
                val metersPerSec = 14f + progress * 8f
                val targetMeters = (durationSec * metersPerSec).roundToInt()
                val orbGoal = (10 + (durationSec / 8)).coerceIn(10, 42)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Gauntlet #$chapter"
                    StageTier.SPECIAL_10 -> "Special Surge #$stage"
                    StageTier.STANDARD -> if (game == ArcadeGameId.DEER_RUNNER) "Deer Run" else "Sky Run"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Run (${durationSec}s): Clear ${checkpoints.size} checkpoints & reach ${targetMeters}m"
                    StageTier.SPECIAL_10 -> "Special Challenge (${durationSec}s): High-density dash for ${targetMeters}m"
                    StageTier.STANDARD -> "Reach ${targetMeters}m (${durationSec}s) with ${checkpoints.size} checkpoints"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetMeters,
                    secondaryLimitValue = orbGoal,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.CAR_RACING -> {
                val targetMeters = (durationSec * (32f + progress * 14f)).roundToInt()
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Championship #$chapter"
                    StageTier.SPECIAL_10 -> "Special Drift Trial #$stage"
                    StageTier.STANDARD -> "Grand Prix"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Race (${durationSec}s): Overtake Boss Rival across ${targetMeters}m"
                    StageTier.SPECIAL_10 -> "Special Drift (${durationSec}s): Clear ${checkpoints.size} checkpoints over ${targetMeters}m"
                    StageTier.STANDARD -> "Finish ${targetMeters}m across ${checkpoints.size} checkpoints in ${durationSec}s"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetMeters,
                    secondaryLimitValue = durationSec,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.BUBBLE_SHOOTER -> {
                val targetClear = (24 + (stage / 16)).coerceIn(24, 96)
                val shotLimit = when (tier) {
                    StageTier.BOSS_100 -> targetClear + 10
                    StageTier.SPECIAL_10 -> targetClear + 12
                    StageTier.STANDARD -> targetClear + 16
                }
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Matrix #$chapter"
                    StageTier.SPECIAL_10 -> "Special Precision #$stage"
                    StageTier.STANDARD -> "Orb Puzzle"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Matrix: Pop $targetClear orbs across ${checkpoints.size} waves in $shotLimit shots"
                    StageTier.SPECIAL_10 -> "Special Challenge: Clear $targetClear orbs across ${checkpoints.size} checkpoints"
                    StageTier.STANDARD -> "Clear $targetClear matching orbs across ${checkpoints.size} checkpoints ($shotLimit shots)"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetClear,
                    secondaryLimitValue = shotLimit,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.FRUIT_SLICE -> {
                val targetSlices = (32 + (stage / 14)).coerceIn(32, 110)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Cyclone #$chapter"
                    StageTier.SPECIAL_10 -> "Special Blitz #$stage"
                    StageTier.STANDARD -> "Blade Trial"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Wave (${durationSec}s): Slice $targetSlices fruits & dodge bomb storms"
                    StageTier.SPECIAL_10 -> "Special Frenzy (${durationSec}s): Slice $targetSlices fruits across ${checkpoints.size} waves"
                    StageTier.STANDARD -> "Slice $targetSlices fruits (${durationSec}s) across ${checkpoints.size} checkpoints"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetSlices,
                    secondaryLimitValue = durationSec,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.DEER_LUDO -> {
                val opponents = when {
                    tier == StageTier.BOSS_100 -> 3
                    stage % 3 == 0 -> 3
                    stage % 2 == 0 -> 2
                    else -> 1
                }
                val tokensGoal = when {
                    tier == StageTier.BOSS_100 -> 4
                    stage <= 20 -> 2
                    stage <= 150 -> 3
                    else -> 4
                }
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Grandmaster Cup #$chapter"
                    StageTier.SPECIAL_10 -> "Special Royal Blitz #$stage"
                    StageTier.STANDARD -> "Crown Duel"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Table: Race all 4 tokens home vs 3 Master AI (${tokensGoal} checkpoints)"
                    StageTier.SPECIAL_10 -> "Special Table: Send $tokensGoal tokens home vs $opponents Pro AI"
                    StageTier.STANDARD -> "Bring $tokensGoal tokens home first vs $opponents AI"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = tokensGoal,
                    secondaryLimitValue = opponents,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.SHADOW_NINJA -> {
                val targetKills = (8 + (stage / 40)).coerceIn(8, 34)
                val bossHp = (6 + (stage / 80) + if (tier == StageTier.BOSS_100) 6 else 0).coerceIn(6, 22)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Citadel Shogun #$chapter"
                    StageTier.SPECIAL_10 -> "Special Shadow Ambush #$stage"
                    StageTier.STANDARD -> "Citadel Run"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Citadel (${durationSec}s): Defeat $targetKills guards & ${bossHp}HP Boss"
                    StageTier.SPECIAL_10 -> "Special Ambush (${durationSec}s): Clear ${checkpoints.size} checkpoints & $targetKills guards"
                    StageTier.STANDARD -> "Defeat $targetKills guards & Boss (${durationSec}s, ${checkpoints.size} checkpoints)"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetKills,
                    secondaryLimitValue = bossHp,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.SCENT_MATCH -> {
                val rounds = if (durationSec >= 110) 3 else 2
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Grand Vault #$chapter"
                    StageTier.SPECIAL_10 -> "Special Accord Blitz #$stage"
                    StageTier.STANDARD -> "Accord Vault"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Vault: Solve $rounds progressive memory waves within ${durationSec}s"
                    StageTier.SPECIAL_10 -> "Special Blitz: Match $rounds accord waves (${checkpoints.size} checkpoints)"
                    StageTier.STANDARD -> "Solve $rounds memory vaults across ${checkpoints.size} checkpoints (${durationSec}s)"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = rounds,
                    secondaryLimitValue = durationSec,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.ROYAL_BREAKER -> {
                val waves = if (durationSec >= 110) 3 else 2
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Crystal Citadel #$chapter"
                    StageTier.SPECIAL_10 -> "Special Prism Siege #$stage"
                    StageTier.STANDARD -> "Crystal Siege"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Matrix: Shatter $waves armored waves within ${durationSec}s"
                    StageTier.SPECIAL_10 -> "Special Siege: Clear $waves crystal waves across ${checkpoints.size} checkpoints"
                    StageTier.STANDARD -> "Shatter $waves crystal waves across ${checkpoints.size} checkpoints (${durationSec}s)"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = waves,
                    secondaryLimitValue = durationSec,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.DEER_SERPENT -> {
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Serpent Royale #$chapter"
                    StageTier.SPECIAL_10 -> "Special Royale #$stage"
                    StageTier.STANDARD -> "Serpent Royale"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = "Collect Deer Scents perfumes & be the last serpent standing in the arena (${atmosphere.label})",
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = 10,
                    secondaryLimitValue = durationSec,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.LAKE_BRIDGE_RUSH -> {
                val targetMeters = (durationSec * (16f + progress * 10f)).roundToInt()
                val chestGoal = (8 + (stage / 25)).coerceIn(8, 36)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Grand Crossing #$chapter"
                    StageTier.SPECIAL_10 -> "Storm Bridge #$stage"
                    StageTier.STANDARD -> "Lake Bridge Duo"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Crossing (${durationSec}s): Lead P1 & P2 across ${targetMeters}m in ${atmosphere.label}"
                    StageTier.SPECIAL_10 -> "Special Surge (${durationSec}s): Dodge ${atmosphere.twistLabel} over ${targetMeters}m"
                    StageTier.STANDARD -> "${atmosphere.label} • Cross ${targetMeters}m bridge & collect $chestGoal chests"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetMeters,
                    secondaryLimitValue = chestGoal,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.ROYAL_VILLAGE -> {
                val goodsQuota = (40 + (stage * 4).coerceAtMost(240) + if (tier == StageTier.BOSS_100) 60 else 0)
                val villagerCap = (6 + (stage / 25).coerceAtMost(9) + if (tier == StageTier.BOSS_100) 3 else 0)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Imperial Citadel #$chapter"
                    StageTier.SPECIAL_10 -> "Harvest Siege #$stage"
                    StageTier.STANDARD -> "Royal Village"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Estate (${durationSec}s): Craft $goodsQuota Goods & reach $villagerCap villagers"
                    StageTier.SPECIAL_10 -> "Special Order (${durationSec}s): Produce $goodsQuota Goods during ${atmosphere.twistLabel}"
                    StageTier.STANDARD -> "${atmosphere.label} • Produce $goodsQuota Goods & grow to $villagerCap villager cap in ${durationSec}s"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = goodsQuota,
                    secondaryLimitValue = villagerCap,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.DEER_ARROWS -> {
                val arrowCount = when {
                    stage <= 5 -> (stage + 2).coerceAtMost(5)
                    tier == StageTier.BOSS_100 -> 28
                    tier == StageTier.SPECIAL_10 -> (10 + stage / 50).coerceAtMost(24)
                    else -> (6 + stage / 32).coerceIn(6, 32)
                }
                val hearts = if (tier == StageTier.BOSS_100) 2 else 3
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Boss Citadel #$chapter"
                    StageTier.SPECIAL_10 -> "Special Silhouette #$stage"
                    StageTier.STANDARD -> "Arrow Escape"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Puzzle (2 Hearts): Clear $arrowCount arrows on a 12×12 obsidian board"
                    StageTier.SPECIAL_10 -> "Special Shape: Solve the themed outline in ${atmosphere.label}"
                    StageTier.STANDARD -> "Slide all $arrowCount golden arrows clear (${hearts} hearts)"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = arrowCount,
                    secondaryLimitValue = hearts,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.DEER_LAKE_DUO -> {
                val targetMeters = (durationSec * (3.2f + progress * 1.4f)).roundToInt().coerceIn(130, 500)
                val dropGoal = (6 + (stage / 35)).coerceIn(6, 32)
                val prefix = when (tier) {
                    StageTier.BOSS_100 -> "Giant Pike Boss #$chapter"
                    StageTier.SPECIAL_10 -> "Co-Op Puzzle #$stage"
                    StageTier.STANDARD -> "Lake Dock Run"
                }
                val obj = when (tier) {
                    StageTier.BOSS_100 -> "Boss Chase: Outrun the Giant Pike & reach ${targetMeters}m together"
                    StageTier.SPECIAL_10 -> "Special Co-Op: Clear team gates & gather $dropGoal Deer Drops"
                    StageTier.STANDARD -> "${atmosphere.label} • Cross ${targetMeters}m wooden dock with $dropGoal Deer Drops"
                }
                StageSpec(
                    game = game,
                    stageNumber = stage,
                    chapterNumber = chapter,
                    title = "Stage $stage • $prefix",
                    environmentName = scenery.name,
                    scenery = scenery,
                    objectiveText = obj,
                    tier = tier,
                    difficultyFactor = difficulty,
                    durationSec = durationSec,
                    checkpointFractions = checkpoints,
                    targetGoalValue = targetMeters,
                    secondaryLimitValue = dropGoal,
                    deterministicSeed = seed,
                    baseRewardCoins = rewardCoins
                )
            }

            ArcadeGameId.ESSENCE_CATCH -> StageSpec(
                game = game,
                stageNumber = stage,
                chapterNumber = chapter,
                title = "Stage $stage • Legacy",
                environmentName = scenery.name,
                scenery = scenery,
                objectiveText = game.dailyChallengeText,
                tier = tier,
                difficultyFactor = difficulty,
                durationSec = durationSec,
                checkpointFractions = checkpoints,
                targetGoalValue = 250,
                secondaryLimitValue = durationSec,
                deterministicSeed = seed,
                baseRewardCoins = rewardCoins
            )
        }
    }

    fun computeUnlockedAchievements(
        game: ArcadeGameId,
        currentAchievements: List<String>,
        unlockedStage: Long,
        highScore: Long,
        playsCount: Long,
        missionCompleted: Boolean
    ): List<String> {
        val next = currentAchievements.toMutableSet()
        if (playsCount >= 1L) next += "${game.title}: First Run"
        if (unlockedStage >= 10L) next += "${game.title}: Stage 10 Sprinter"
        if (unlockedStage >= 50L) next += "${game.title}: Stage 50 Challenger"
        if (unlockedStage >= 100L) next += "${game.title}: Century Champion"
        if (unlockedStage >= 500L) next += "${game.title}: Half-Millennium Legend"
        if (unlockedStage >= 1000L) next += "${game.title}: 1,000-Stage Conqueror"
        if (highScore >= 1000L) next += "${game.title}: 1K Score Master"
        if (missionCompleted) next += "${game.title}: Daily Finisher"
        return next.toList().take(30)
    }
}
