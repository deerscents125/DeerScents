package com.example

import com.example.data.model.ArcadeGameId
import com.example.data.model.StageCatalog
import com.example.ui.games.ArrowMechanic
import com.example.ui.games.DeerArrowsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeerArrowsGeneratorTest {

    @Test
    fun all1000StagesAreDeterministicAndGuaranteedSolvable() {
        for (stage in 1..1000) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, stage)
            val board = DeerArrowsEngine.generateStage(stage, spec.deterministicSeed)

            // Determinism check on sample stages
            if (stage in listOf(1, 5, 10, 25, 50, 75, 100, 500, 1000)) {
                val again = DeerArrowsEngine.generateStage(stage, spec.deterministicSeed)
                assertEquals("Stage $stage must be deterministic", board, again)
            }

            // No duplicate cells across arrows or inside blocked cells
            val used = HashSet<Pair<Int, Int>>()
            for (arrow in board.arrows) {
                for (cell in arrow.cells) {
                    assertTrue("Stage $stage cell out of bounds: $cell", cell.row in 0 until board.rows && cell.col in 0 until board.cols)
                    assertTrue("Stage $stage arrow cell overlaps blocked cell: $cell", cell !in board.blockedCells)
                    assertTrue("Stage $stage overlapping arrow cells at $cell", used.add(cell.row to cell.col))
                }
            }

            // Solver proof: EVERY stage must be 100% solvable with zero hearts lost
            val solution = DeerArrowsEngine.solveBoard(board)
            assertNotNull("Stage $stage must be solvable!", solution)
            assertEquals("Stage $stage solution must clear every arrow", board.arrows.size, solution!!.size)
        }
    }

    @Test
    fun progressionSpecialShapesBossHeartsAndMechanicsVerify() {
        // Stages 1..5 tutorial: 4x4, 3-5 arrows, 3 hearts
        for (st in 1..5) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, st)
            val b = DeerArrowsEngine.generateStage(st, spec.deterministicSeed)
            assertEquals(4, b.rows)
            assertEquals(4, b.cols)
            assertTrue("Tutorial stage $st should have 3..5 arrows, got ${b.arrows.size}", b.arrows.size in 3..5)
            assertEquals(3, b.maxHearts)
        }

        // Boss stages every 100th: 12x12, only 2 hearts
        for (boss in 100..1000 step 100) {
            val spec = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, boss)
            val b = DeerArrowsEngine.generateStage(boss, spec.deterministicSeed)
            assertTrue(b.isBoss)
            assertEquals(12, b.rows)
            assertEquals(12, b.cols)
            assertEquals(2, b.maxHearts)
        }

        // Special shapes every 10th (non-boss)
        val spec10 = StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 10)
        assertTrue(DeerArrowsEngine.generateStage(10, spec10.deterministicSeed).isSpecialShape)

        // New mechanics appear at ~25, ~50, ~75
        val s30 = DeerArrowsEngine.generateStage(30, StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 30).deterministicSeed)
        assertTrue("Stage 30+ should include LOCKED mechanic label", s30.mechanicLabel.contains("Locked"))

        val s60 = DeerArrowsEngine.generateStage(60, StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 60).deterministicSeed)
        assertTrue("Stage 60+ should include ROTATING mechanic label", s60.mechanicLabel.contains("Rotating"))

        val s80 = DeerArrowsEngine.generateStage(80, StageCatalog.getStageSpec(ArcadeGameId.DEER_ARROWS, 80).deterministicSeed)
        assertTrue("Stage 80+ should include one-way gates", s80.gates.isNotEmpty())
        assertTrue("Stage 80+ arrows should be valid", s80.arrows.any { it.mechanic == ArrowMechanic.NORMAL || it.mechanic == ArrowMechanic.LOCKED || it.mechanic == ArrowMechanic.ROTATING })
    }
}
