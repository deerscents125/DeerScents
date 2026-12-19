package com.example

import com.example.data.model.ArcadeGameId
import com.example.data.model.StageCatalog
import com.example.data.model.StageTier
import com.example.ui.games.BubbleShooterLevelGenerator
import com.example.ui.games.CarRacingLevelGenerator
import com.example.ui.games.DeerArrowsEngine
import com.example.ui.games.DeerLakeDuoEngine
import com.example.ui.games.DeerRunLevelGenerator
import com.example.ui.games.FruitSliceLevelGenerator
import com.example.ui.games.LakeBridgeLevelGenerator
import com.example.ui.games.LudoStageGenerator
import com.example.ui.games.RoyalVillageStageGenerator
import com.example.ui.games.ShadowNinjaLevelGenerator
import com.example.ui.games.VaultAndBreakerGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class StageCatalogTest {

    @Test
    fun allFeaturedGamesHave1000Stages() {
        val featured = ArcadeGameId.entries.filter { it.isFeaturedInArcade }
        assertEquals(14, featured.size)
        featured.forEach { game ->
            assertEquals("${game.name} should have 1000 stages", 1000, game.totalStages)
        }
    }

    @Test
    fun stageSpecsAreDeterministicAndUniquePerStageAndGame() {
        val featured = ArcadeGameId.entries.filter { it.isFeaturedInArcade }
        featured.forEach { game ->
            val s1a = StageCatalog.getStageSpec(game, 42)
            val s1b = StageCatalog.getStageSpec(game, 42)
            val s2 = StageCatalog.getStageSpec(game, 43)

            assertEquals(s1a.deterministicSeed, s1b.deterministicSeed)
            assertEquals(s1a.targetGoalValue, s1b.targetGoalValue)
            assertEquals(s1a.durationSec, s1b.durationSec)
            assertEquals(s1a.checkpointFractions, s1b.checkpointFractions)
            assertNotEquals(s1a.deterministicSeed, s2.deterministicSeed)
            assertEquals(1, s1a.baseRewardCoins)
        }
        val deer42 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 42)
        val race42 = StageCatalog.getStageSpec(ArcadeGameId.CAR_RACING, 42)
        assertNotEquals(deer42.deterministicSeed, race42.deterministicSeed)
    }

    @Test
    fun stageDurationScalesFrom60sTo180sWithCheckpointsAcrossGames() {
        ArcadeGameId.entries.filter { it.isFeaturedInArcade }.forEach { game ->
            val first = StageCatalog.getStageSpec(game, 1)
            val mid = StageCatalog.getStageSpec(game, 500)
            val last = StageCatalog.getStageSpec(game, 1000)

            assertEquals("${game.name} stage 1 duration", 60, first.durationSec)
            assertTrue("${game.name} mid duration", mid.durationSec in 115..125)
            assertEquals("${game.name} stage 1000 duration", 180, last.durationSec)

            assertTrue(first.checkpointFractions.size in 2..3)
            assertEquals(3, last.checkpointFractions.size)
            last.checkpointFractions.forEach { frac ->
                assertTrue("Checkpoint fraction $frac must be inside (0,1)", frac > 0f && frac < 1f)
            }
        }
    }

    @Test
    fun specialChallengeEvery10thAndBossEvery100thAndNewSceneryEvery100() {
        val chaptersSeen = mutableSetOf<String>()
        for (st in 1..1000) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, st)
            when {
                st % 100 == 0 -> assertEquals(StageTier.BOSS_100, spec.tier)
                st % 10 == 0 -> assertEquals(StageTier.SPECIAL_10, spec.tier)
                else -> assertEquals(StageTier.STANDARD, spec.tier)
            }
            assertEquals(1, spec.baseRewardCoins)
            chaptersSeen += spec.environmentName
        }
        assertEquals(10, chaptersSeen.size)

        val s100 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 100)
        val s101 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 101)
        assertNotEquals(s100.environmentName, s101.environmentName)
        assertNotEquals(s100.scenery.skyTop, s101.scenery.skyTop)
    }

    @Test
    fun difficultyRisesAcrossStagesAndAtmosphereVariesPerStage() {
        val d1 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 1).difficultyFactor
        val d251 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 251).difficultyFactor
        val d501 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 501).difficultyFactor
        val d999 = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 999).difficultyFactor

        assertTrue(d1 < d251 && d251 < d501 && d501 < d999)

        val a1 = StageCatalog.getStageAtmosphere(1)
        val a2 = StageCatalog.getStageAtmosphere(2)
        val a3 = StageCatalog.getStageAtmosphere(3)
        assertNotEquals(a1.label, a2.label)
        assertNotEquals(a2.label, a3.label)
    }

    @Test
    fun deerRunGeneratorProducesDeterministicLayoutsWithCheckpointSafety() {
        val specA = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 10)
        val specB = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 10)
        val specOther = StageCatalog.getStageSpec(ArcadeGameId.DEER_RUNNER, 11)

        val runA = DeerRunLevelGenerator.generateStageSchedule(specA)
        val runB = DeerRunLevelGenerator.generateStageSchedule(specB)
        val runOther = DeerRunLevelGenerator.generateStageSchedule(specOther)

        assertEquals(runA, runB)
        assertTrue(runA.isNotEmpty())
        assertNotEquals(runA, runOther)

        runA.forEach { ev ->
            val onCheckpoint = specA.checkpointFractions.any { cp -> abs(ev.progressAt - cp) < 0.02f }
            if (onCheckpoint) {
                assertTrue(
                    "Checkpoint safe zone should hold orbs or shields, got ${ev.kind}",
                    ev.kind.name.contains("ORB") || ev.kind.name.contains("SHIELD")
                )
            }
        }
    }

    @Test
    fun allOtherGameGeneratorsAreDeterministicPerStage() {
        // Car Racing
        val car10a = StageCatalog.getStageSpec(ArcadeGameId.CAR_RACING, 10)
        val car10b = StageCatalog.getStageSpec(ArcadeGameId.CAR_RACING, 10)
        val car11 = StageCatalog.getStageSpec(ArcadeGameId.CAR_RACING, 11)
        assertEquals(CarRacingLevelGenerator.generateTrackCurves(car10a), CarRacingLevelGenerator.generateTrackCurves(car10b))
        assertNotEquals(CarRacingLevelGenerator.generateTrackCurves(car10a), CarRacingLevelGenerator.generateTrackCurves(car11))
        assertEquals(CarRacingLevelGenerator.generateRivalSpawns(car10a, 12), CarRacingLevelGenerator.generateRivalSpawns(car10b, 12))

        // Bubble Shooter
        val bub25a = StageCatalog.getStageSpec(ArcadeGameId.BUBBLE_SHOOTER, 25)
        val bub25b = StageCatalog.getStageSpec(ArcadeGameId.BUBBLE_SHOOTER, 25)
        val bub26 = StageCatalog.getStageSpec(ArcadeGameId.BUBBLE_SHOOTER, 26)
        assertEquals(BubbleShooterLevelGenerator.generateWaveGrid(bub25a, 0), BubbleShooterLevelGenerator.generateWaveGrid(bub25b, 0))
        assertNotEquals(BubbleShooterLevelGenerator.generateWaveGrid(bub25a, 0), BubbleShooterLevelGenerator.generateWaveGrid(bub26, 0))
        assertEquals(BubbleShooterLevelGenerator.pickDeterministicOrb(bub25a, 1, 4), BubbleShooterLevelGenerator.pickDeterministicOrb(bub25b, 1, 4))

        // Fruit Slice
        val fruit77a = StageCatalog.getStageSpec(ArcadeGameId.FRUIT_SLICE, 77)
        val fruit77b = StageCatalog.getStageSpec(ArcadeGameId.FRUIT_SLICE, 77)
        val fruit78 = StageCatalog.getStageSpec(ArcadeGameId.FRUIT_SLICE, 78)
        assertEquals(FruitSliceLevelGenerator.generateStageSchedule(fruit77a), FruitSliceLevelGenerator.generateStageSchedule(fruit77b))
        assertNotEquals(FruitSliceLevelGenerator.generateStageSchedule(fruit77a), FruitSliceLevelGenerator.generateStageSchedule(fruit78))

        // Ludo
        val ludo100a = StageCatalog.getStageSpec(ArcadeGameId.DEER_LUDO, 100)
        val ludo100b = StageCatalog.getStageSpec(ArcadeGameId.DEER_LUDO, 100)
        val rollsA = (1..15).map { LudoStageGenerator.rollDeterministicDie(ludo100a.deterministicSeed, it) }
        val rollsB = (1..15).map { LudoStageGenerator.rollDeterministicDie(ludo100b.deterministicSeed, it) }
        assertEquals(rollsA, rollsB)
        assertTrue(rollsA.all { it in 1..6 })

        // Shadow Ninja
        val ninja50a = StageCatalog.getStageSpec(ArcadeGameId.SHADOW_NINJA, 50)
        val ninja50b = StageCatalog.getStageSpec(ArcadeGameId.SHADOW_NINJA, 50)
        val ninja51 = StageCatalog.getStageSpec(ArcadeGameId.SHADOW_NINJA, 51)
        assertEquals(ShadowNinjaLevelGenerator.generateStageSchedule(ninja50a), ShadowNinjaLevelGenerator.generateStageSchedule(ninja50b))
        assertNotEquals(ShadowNinjaLevelGenerator.generateStageSchedule(ninja50a), ShadowNinjaLevelGenerator.generateStageSchedule(ninja51))

        // Scent Match & Royal Breaker
        val match15a = StageCatalog.getStageSpec(ArcadeGameId.SCENT_MATCH, 15)
        val match15b = StageCatalog.getStageSpec(ArcadeGameId.SCENT_MATCH, 15)
        val match16 = StageCatalog.getStageSpec(ArcadeGameId.SCENT_MATCH, 16)
        assertEquals(VaultAndBreakerGenerator.generateScentDeck(match15a, 0), VaultAndBreakerGenerator.generateScentDeck(match15b, 0))
        assertNotEquals(VaultAndBreakerGenerator.generateScentDeck(match15a, 0), VaultAndBreakerGenerator.generateScentDeck(match16, 0))

        val break200a = StageCatalog.getStageSpec(ArcadeGameId.ROYAL_BREAKER, 200)
        val break200b = StageCatalog.getStageSpec(ArcadeGameId.ROYAL_BREAKER, 200)
        assertEquals(VaultAndBreakerGenerator.generateBreakerWave(break200a, 1), VaultAndBreakerGenerator.generateBreakerWave(break200b, 1))

        // Lake Bridge Duo
        val bridge1a = StageCatalog.getStageSpec(ArcadeGameId.LAKE_BRIDGE_RUSH, 1)
        val bridge1b = StageCatalog.getStageSpec(ArcadeGameId.LAKE_BRIDGE_RUSH, 1)
        val bridge2 = StageCatalog.getStageSpec(ArcadeGameId.LAKE_BRIDGE_RUSH, 2)
        assertEquals(LakeBridgeLevelGenerator.generateStageSchedule(bridge1a), LakeBridgeLevelGenerator.generateStageSchedule(bridge1b))
        assertNotEquals(LakeBridgeLevelGenerator.generateStageSchedule(bridge1a), LakeBridgeLevelGenerator.generateStageSchedule(bridge2))

        // Royal Village Tycoon
        val vil1a = StageCatalog.getStageSpec(ArcadeGameId.ROYAL_VILLAGE, 1)
        val vil1b = StageCatalog.getStageSpec(ArcadeGameId.ROYAL_VILLAGE, 1)
        val vil2 = StageCatalog.getStageSpec(ArcadeGameId.ROYAL_VILLAGE, 2)
        assertEquals(RoyalVillageStageGenerator.generateStagePlan(vil1a), RoyalVillageStageGenerator.generateStagePlan(vil1b))
        assertNotEquals(RoyalVillageStageGenerator.generateStagePlan(vil1a), RoyalVillageStageGenerator.generateStagePlan(vil2))

        // DEER ARROWS
        val arr10a = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 10)
        val arr10b = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 10)
        val arr11 = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 11)
        assertEquals(
            DeerArrowsEngine.generateStage(10, arr10a.deterministicSeed),
            DeerArrowsEngine.generateStage(10, arr10b.deterministicSeed)
        )
        assertNotEquals(
            DeerArrowsEngine.generateStage(10, arr10a.deterministicSeed),
            DeerArrowsEngine.generateStage(11, arr11.deterministicSeed)
        )

        // DEER LAKE DUO
        val duo10a = StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 10)
        val duo10b = StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 10)
        val duo11 = StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 11)
        assertEquals(
            DeerLakeDuoEngine.generateStage(10, duo10a.deterministicSeed, duo10a.durationSec),
            DeerLakeDuoEngine.generateStage(10, duo10b.deterministicSeed, duo10b.durationSec)
        )
        assertNotEquals(
            DeerLakeDuoEngine.generateStage(10, duo10a.deterministicSeed, duo10a.durationSec),
            DeerLakeDuoEngine.generateStage(11, duo11.deterministicSeed, duo11.durationSec)
        )
    }
}
