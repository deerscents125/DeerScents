package com.example

import com.example.data.model.ArcadeGameId
import com.example.data.model.StageCatalog
import com.example.ui.games.DeerLakeDuoEngine
import com.example.ui.games.DuoMechanic
import com.example.ui.games.DuoObstacleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeerLakeDuoGeneratorTest {

    @Test
    fun all1000StagesAreCompletableWithinJumpSlideAndSpacingLimits() {
        for (stage in 1..1000) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, stage)
            val layout = DeerLakeDuoEngine.generateStage(stage, spec.deterministicSeed, spec.durationSec)

            assertTrue(
                "Stage $stage failed jump/boost/slide/spacing completability check",
                DeerLakeDuoEngine.isStageCompletable(layout)
            )
            assertTrue("Stage $stage should spawn Deer Drops", layout.drops.isNotEmpty())
            assertTrue("Stage $stage should include checkpoints", layout.checkpointsMeters.size >= 2)
        }
    }

    @Test
    fun tutorialSpecialCoopBossPikeAndMechanicsProgressionVerify() {
        // Tutorial stages 1..5 have helpful onboarding prompts
        for (st in 1..5) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, st)
            val layout = DeerLakeDuoEngine.generateStage(st, spec.deterministicSeed, spec.durationSec)
            assertNotNull("Tutorial stage $st should have prompt", layout.tutorialPrompt)
        }

        // Stage 4 explicitly introduces Co-Op Gate
        val s4 = DeerLakeDuoEngine.generateStage(4, StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 4).deterministicSeed)
        assertTrue(s4.obstacles.any { it.kind == DuoObstacleKind.COOP_GATE })

        // Every 10th non-boss stage is special co-op with a team gate or boost gap
        val s10 = DeerLakeDuoEngine.generateStage(10, StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 10).deterministicSeed)
        assertTrue(s10.isSpecialCoop)
        assertTrue(s10.obstacles.any { it.kind == DuoObstacleKind.COOP_GATE || it.kind == DuoObstacleKind.BOOST_GAP })

        // Every 100th stage is a boss chase with 3 checkpoints
        val s100 = DeerLakeDuoEngine.generateStage(100, StageCatalog.getStageSpec(ArcadeGameId.DEER_LAKE_DUO, 100).deterministicSeed)
        assertTrue(s100.isBossPike)
        assertNotNull(s100.bossTitle)
        assertEquals(3, s100.checkpointsMeters.size)

        // New mechanic cycles every 25 stages starting at stage 25
        val mechanicsSeen = listOf(25, 50, 75, 100, 125).map { DeerLakeDuoEngine.mechanicForStage(it) }.toSet()
        assertTrue("Expected distinct mechanics across 25..125, got $mechanicsSeen", mechanicsSeen.size >= 4)
        assertNotEquals(DuoMechanic.CLEAR, DeerLakeDuoEngine.mechanicForStage(25))
    }
}
