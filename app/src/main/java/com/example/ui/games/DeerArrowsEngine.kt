package com.example.ui.games

import kotlin.math.min
import kotlin.random.Random

/**
 * Pure Kotlin deterministic engine & guaranteed-solvable level generator for DEER ARROWS.
 * Builds puzzles in reverse removal order so every single one of the 1,000 stages
 * is mathematically guaranteed to have a valid escape sequence.
 */
enum class ArrowDir(val dr: Int, val dc: Int) {
    UP(-1, 0),
    RIGHT(0, 1),
    DOWN(1, 0),
    LEFT(0, -1);

    fun clockwise(): ArrowDir = when (this) {
        UP -> RIGHT
        RIGHT -> DOWN
        DOWN -> LEFT
        LEFT -> UP
    }

    fun opposite(): ArrowDir = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

data class ArrowCell(val row: Int, val col: Int)

enum class ArrowMechanic {
    NORMAL,
    LOCKED,
    ROTATING
}

data class ArrowGate(
    val row: Int,
    val col: Int,
    val allowedDir: ArrowDir
)

/**
 * @param cells Ordered from tail (index 0) to head (last index).
 * @param headDir Direction the arrow head currently points and slides out toward.
 * @param escapeDir For ROTATING arrows, the heading aligned with the open escape ray.
 * @param unlockedByArrowId If LOCKED, unlocks automatically once this arrow exits the board.
 */
data class ArrowPiece(
    val id: Int,
    val cells: List<ArrowCell>,
    val headDir: ArrowDir,
    val mechanic: ArrowMechanic = ArrowMechanic.NORMAL,
    val escapeDir: ArrowDir = headDir,
    val unlockedByArrowId: Int? = null,
    val colorVariant: Int = 0
) {
    val head: ArrowCell get() = cells.last()
}

data class ArrowStageBoard(
    val stageNumber: Int,
    val rows: Int,
    val cols: Int,
    val blockedCells: Set<ArrowCell>,
    val gates: List<ArrowGate>,
    val arrows: List<ArrowPiece>,
    val maxHearts: Int,
    val isBoss: Boolean,
    val isSpecialShape: Boolean,
    val shapeLabel: String,
    val mechanicLabel: String,
    val solutionOrder: List<Int>
)

sealed interface ArrowTapResult {
    data class Escaped(val arrow: ArrowPiece, val unlockedIds: List<Int>) : ArrowTapResult
    data class Rotated(val updatedArrow: ArrowPiece) : ArrowTapResult
    data class Blocked(val arrow: ArrowPiece, val reason: String) : ArrowTapResult
    data class Locked(val arrow: ArrowPiece, val blockerId: Int?) : ArrowTapResult
}

object DeerArrowsEngine {

    /**
     * Checks whether the arrow's head ray to the outside of the board is clear of
     * blocked cells, opposing one-way gates, and all other remaining arrows.
     */
    fun canEscape(
        arrow: ArrowPiece,
        remaining: List<ArrowPiece>,
        rows: Int,
        cols: Int,
        blockedCells: Set<ArrowCell>,
        gates: List<ArrowGate>
    ): Boolean {
        if (arrow.mechanic == ArrowMechanic.LOCKED && arrow.unlockedByArrowId != null) {
            if (remaining.any { it.id == arrow.unlockedByArrowId }) return false
        }
        val occupied = HashSet<ArrowCell>()
        for (other in remaining) {
            if (other.id == arrow.id) continue
            occupied.addAll(other.cells)
        }
        return isRayClear(arrow.head, arrow.headDir, rows, cols, occupied, blockedCells, gates)
    }

    fun isRayClear(
        head: ArrowCell,
        dir: ArrowDir,
        rows: Int,
        cols: Int,
        occupied: Set<ArrowCell>,
        blockedCells: Set<ArrowCell>,
        gates: List<ArrowGate>
    ): Boolean {
        val gateMap = gates.associateBy { ArrowCell(it.row, it.col) }
        var r = head.row + dir.dr
        var c = head.col + dir.dc
        while (r in 0 until rows && c in 0 until cols) {
            val pt = ArrowCell(r, c)
            if (pt in blockedCells || pt in occupied) return false
            val gate = gateMap[pt]
            if (gate != null && gate.allowedDir != dir) return false
            r += dir.dr
            c += dir.dc
        }
        return true
    }

    /**
     * Processes a player tap on an arrow and returns the updated board list + outcome.
     */
    fun applyTap(
        board: ArrowStageBoard,
        remaining: List<ArrowPiece>,
        arrowId: Int
    ): Pair<List<ArrowPiece>, ArrowTapResult> {
        val arrow = remaining.firstOrNull { it.id == arrowId }
            ?: return remaining to ArrowTapResult.Blocked(
                ArrowPiece(-1, listOf(ArrowCell(0, 0)), ArrowDir.UP),
                "Missing arrow"
            )

        if (arrow.mechanic == ArrowMechanic.LOCKED && arrow.unlockedByArrowId != null &&
            remaining.any { it.id == arrow.unlockedByArrowId }
        ) {
            return remaining to ArrowTapResult.Locked(arrow, arrow.unlockedByArrowId)
        }

        if (canEscape(arrow, remaining, board.rows, board.cols, board.blockedCells, board.gates)) {
            val nextList = remaining
                .filterNot { it.id == arrowId }
                .map { other ->
                    if (other.unlockedByArrowId == arrowId) {
                        other.copy(mechanic = ArrowMechanic.NORMAL, unlockedByArrowId = null)
                    } else {
                        other
                    }
                }
            val unlocked = remaining
                .filter { it.unlockedByArrowId == arrowId }
                .map { it.id }
            return nextList to ArrowTapResult.Escaped(arrow, unlocked)
        }

        // Rotating arrows pivot 90° clockwise on tap (no heart lost) until facing their clear exit ray
        if (arrow.mechanic == ArrowMechanic.ROTATING && arrow.headDir != arrow.escapeDir) {
            val rotated = arrow.copy(headDir = arrow.headDir.clockwise())
            val nextList = remaining.map { if (it.id == arrowId) rotated else it }
            return nextList to ArrowTapResult.Rotated(rotated)
        }

        // If a rotating arrow happens to point at a blocked ray (e.g. player needs another move first)
        return remaining to ArrowTapResult.Blocked(arrow, "Path blocked by another arrow or obstacle")
    }

    /**
     * Finds the first safely escapable arrow (or a rotating arrow that can be turned toward exit) for Hint.
     */
    fun findHintArrowId(board: ArrowStageBoard, remaining: List<ArrowPiece>): Int? {
        // Prefer immediately escapable unlocked arrow
        for (a in remaining) {
            if (a.mechanic != ArrowMechanic.LOCKED &&
                canEscape(a, remaining, board.rows, board.cols, board.blockedCells, board.gates)
            ) {
                return a.id
            }
        }
        // Otherwise suggest a rotating arrow whose escape ray is already clear once rotated
        val gateMap = board.gates.associateBy { ArrowCell(it.row, it.col) }
        for (a in remaining) {
            if (a.mechanic == ArrowMechanic.ROTATING && a.headDir != a.escapeDir) {
                val occupied = HashSet<ArrowCell>()
                remaining.forEach { if (it.id != a.id) occupied.addAll(it.cells) }
                if (isRayClear(a.head, a.escapeDir, board.rows, board.cols, occupied, board.blockedCells, board.gates)) {
                    val gate = gateMap[a.head]
                    if (gate == null || gate.allowedDir == a.escapeDir) {
                        return a.id
                    }
                }
            }
        }
        return remaining.firstOrNull()?.id
    }

    /**
     * Greedy exact solver proving a stage board can be completely cleared without losing any hearts.
     * Returns the removal sequence of arrow IDs, or null if unsolvable.
     */
    fun solveBoard(board: ArrowStageBoard): List<Int>? {
        var remaining = board.arrows
        val sequence = mutableListOf<Int>()
        var safetySteps = remaining.size * 6 + 16
        while (remaining.isNotEmpty() && safetySteps-- > 0) {
            // Try immediate escape first
            val escapable = remaining.firstOrNull { a ->
                a.mechanic != ArrowMechanic.LOCKED &&
                    canEscape(a, remaining, board.rows, board.cols, board.blockedCells, board.gates)
            }
            if (escapable != null) {
                val (next, result) = applyTap(board, remaining, escapable.id)
                if (result is ArrowTapResult.Escaped) {
                    remaining = next
                    sequence.add(escapable.id)
                    continue
                }
            }
            // Try rotating an unlocked rotating arrow whose escape ray is clear
            val rotatable = remaining.firstOrNull { a ->
                if (a.mechanic != ArrowMechanic.ROTATING || a.headDir == a.escapeDir) return@firstOrNull false
                val occupied = HashSet<ArrowCell>()
                remaining.forEach { if (it.id != a.id) occupied.addAll(it.cells) }
                isRayClear(a.head, a.escapeDir, board.rows, board.cols, occupied, board.blockedCells, board.gates)
            } ?: return null

            // Rotate until aligned and escape
            var current = remaining
            var escaped = false
            repeat(4) {
                if (escaped) return@repeat
                val (next, res) = applyTap(board, current, rotatable.id)
                current = next
                if (res is ArrowTapResult.Escaped) {
                    escaped = true
                    sequence.add(rotatable.id)
                }
            }
            if (!escaped) return null
            remaining = current
        }
        return if (remaining.isEmpty()) sequence else null
    }

    /**
     * Deterministic reverse-removal level generator for stages 1..1000.
     *
     * Because we place each arrow in the order *it will be removed from the end* (i.e., first placed
     * arrow goes onto an empty board, second placed arrow must have a clear exit past the first,
     * and so on), removing the arrows in reverse placement order is mathematically guaranteed
     * to clear the board 100% of the time with zero hearts lost.
     */
    fun generateStage(stageNumber: Int, seed: Long): ArrowStageBoard {
        val stage = stageNumber.coerceIn(1, 1000)
        val rng = Random(seed)
        val isBoss = stage % 100 == 0
        val isSpecialShape = !isBoss && stage % 10 == 0
        val maxHearts = if (isBoss) 2 else 3

        val (rows, cols) = when {
            stage <= 5 -> 4 to 4
            isBoss -> 12 to 12
            isSpecialShape -> when {
                stage <= 40 -> 7 to 7
                stage <= 150 -> 8 to 8
                stage <= 400 -> 9 to 9
                stage <= 700 -> 10 to 10
                else -> 11 to 11
            }
            stage <= 15 -> 5 to 5
            stage <= 40 -> 6 to 6
            stage <= 90 -> 7 to 7
            stage <= 180 -> 8 to 8
            stage <= 320 -> 9 to 9
            stage <= 550 -> 10 to 10
            stage <= 800 -> 11 to 11
            else -> 12 to 12
        }

        val shapeMask = buildShapeMask(stage, rows, cols, isSpecialShape, isBoss)
        val shapeLabel = shapeMask.label
        val blocked = shapeMask.blocked.toMutableSet()

        // Add subtle interior stone blocks on non-tutorial stages (respecting minimum free space)
        if (stage >= 12 && !isSpecialShape) {
            val extraBlocks = ((stage - 10) / 140).coerceIn(1, if (isBoss) 8 else 5)
            repeat(extraBlocks * 3) {
                if (blocked.size >= shapeMask.blocked.size + extraBlocks) return@repeat
                val r = rng.nextInt(1, rows - 1)
                val c = rng.nextInt(1, cols - 1)
                blocked.add(ArrowCell(r, c))
            }
        }

        // Optional one-way gate mechanic starting Stage 75+
        val gates = mutableListOf<ArrowGate>()
        val gatesEnabled = stage >= 75
        if (gatesEnabled) {
            val gateCount = when {
                isBoss -> 3
                stage >= 350 -> 2
                else -> 1
            }
            val occupiedGatePts = HashSet<ArrowCell>()
            repeat(gateCount * 8) {
                if (gates.size >= gateCount) return@repeat
                val r = rng.nextInt(1, rows - 1)
                val c = rng.nextInt(1, cols - 1)
                val pt = ArrowCell(r, c)
                if (pt !in blocked && pt !in occupiedGatePts) {
                    val dir = ArrowDir.entries[rng.nextInt(ArrowDir.entries.size)]
                    gates.add(ArrowGate(r, c, dir))
                    occupiedGatePts.add(pt)
                }
            }
        }

        val targetArrows = when (stage) {
            1 -> 3
            2 -> 4
            3 -> 4
            4 -> 5
            5 -> 5
            else -> {
                val capacity = rows * cols - blocked.size
                val base = when {
                    isBoss -> (capacity * 0.24).toInt().coerceIn(22, 34)
                    isSpecialShape -> (capacity * 0.26).toInt().coerceIn(8, 26)
                    else -> (5 + stage / 32).coerceIn(6, (capacity * 0.25).toInt().coerceAtLeast(8))
                }
                min(base, 36)
            }
        }

        val allowBent = stage >= 6
        val maxLen = when {
            stage <= 5 -> 2
            stage <= 20 -> 2
            stage <= 80 -> 3
            stage <= 250 -> 4
            stage <= 600 -> 5
            else -> 6
        }

        val lockedEnabled = stage >= 25
        val rotatingEnabled = stage >= 50

        val gatePts = gates.map { ArrowCell(it.row, it.col) }.toSet()
        val occupied = HashSet<ArrowCell>()
        val placedInRemovalBackOrder = mutableListOf<ArrowPiece>()

        val dirs = ArrowDir.entries.toList()
        var attempts = 0
        val maxAttempts = targetArrows * 140

        while (placedInRemovalBackOrder.size < targetArrows && attempts < maxAttempts) {
            attempts++
            val headR = rng.nextInt(0, rows)
            val headC = rng.nextInt(0, cols)
            val head = ArrowCell(headR, headC)
            if (head in blocked || head in occupied || head in gatePts) continue

            // Find directions whose escape ray from this head is clear of all *previously placed*
            // arrows (which leave AFTER this arrow — wait: let's be precise!).
            // Reverse construction:
            //   Piece #0 is placed FIRST -> it leaves LAST (nothing blocks it on empty board).
            //   Piece #k is placed on top of Pieces #0..#(k-1) -> it leaves FIRST among #0..#k.
            //   Therefore ray from Piece #k's head must be clear of #0..#(k-1), blocked, and opposing gates!
            val validHeadDirs = dirs.filter { dir ->
                isRayClear(head, dir, rows, cols, occupied, blocked, gates)
            }
            if (validHeadDirs.isEmpty()) continue

            val escapeDir = validHeadDirs[rng.nextInt(validHeadDirs.size)]
            val desiredLen = if (stage <= 5) {
                if (rng.nextFloat() < 0.5f) 1 else 2
            } else {
                rng.nextInt(2, maxLen + 1)
            }

            // Build tail cells behind the head so the arrow body never enters its own exit ray
            val bodyCells = mutableListOf(head)
            val backDir = escapeDir.opposite()
            val canBend = allowBent && rng.nextFloat() < (0.35f + (stage / 1200f).coerceAtMost(0.45f))

            var cur = head
            var prevStepDir = backDir
            for (step in 1 until desiredLen) {
                val candidateDirs = if (!canBend || step == 1) {
                    listOf(backDir)
                } else {
                    val turns = listOf(prevStepDir, prevStepDir.clockwise(), prevStepDir.clockwise().clockwise().clockwise())
                    turns.shuffled(rng)
                }
                val nextCell = candidateDirs.firstNotNullOfOrNull { d ->
                    val nr = cur.row + d.dr
                    val nc = cur.col + d.dc
                    val pt = ArrowCell(nr, nc)
                    if (nr in 0 until rows && nc in 0 until cols &&
                        pt !in blocked && pt !in occupied && pt !in gatePts && pt !in bodyCells
                    ) {
                        prevStepDir = d
                        pt
                    } else null
                } ?: break
                bodyCells.add(nextCell)
                cur = nextCell
            }

            // Reverse body so cells are ordered tail -> head
            val tailToHead = bodyCells.reversed()

            // Verify ray doesn't hit any cell of its own body
            val selfSet = tailToHead.dropLast(1).toSet()
            if (!isRayClear(head, escapeDir, rows, cols, occupied + selfSet, blocked, gates)) continue

            val pieceId = placedInRemovalBackOrder.size + 1
            // Guarantee dependency fairness:
            //  - If LOCKED, it can ONLY depend on a piece placed *later* (higher index), which exits *earlier*.
            //  - Wait: we assign LOCKED links AFTER all arrows are placed so the blocker is always earlier in solutionOrder!
            val mechanic = when {
                rotatingEnabled && rng.nextFloat() < (if (isBoss) 0.24f else 0.16f) -> ArrowMechanic.ROTATING
                else -> ArrowMechanic.NORMAL
            }
            val startDir = if (mechanic == ArrowMechanic.ROTATING) {
                val offset = rng.nextInt(1, 4)
                var d = escapeDir
                repeat(offset) { d = d.clockwise() }
                d
            } else {
                escapeDir
            }

            val piece = ArrowPiece(
                id = pieceId,
                cells = tailToHead,
                headDir = startDir,
                mechanic = mechanic,
                escapeDir = escapeDir,
                colorVariant = (pieceId + stage) % 3
            )
            placedInRemovalBackOrder.add(piece)
            occupied.addAll(tailToHead)
        }

        // Solution order is the exact reverse of placement order (last placed leaves first)
        val solutionOrder = placedInRemovalBackOrder.reversed().map { it.id }

        // Attach LOCKED dependencies strictly to an arrow that appears EARLIER in solutionOrder
        val arrowsMutable = placedInRemovalBackOrder.toMutableList()
        if (lockedEnabled && solutionOrder.size >= 4) {
            val lockCount = when {
                isBoss -> 4
                stage >= 200 -> 2
                else -> 1
            }
            var assigned = 0
            for (solIdx in 2 until solutionOrder.size) {
                if (assigned >= lockCount) break
                val targetId = solutionOrder[solIdx]
                val targetIdx = arrowsMutable.indexOfFirst { it.id == targetId }
                if (targetIdx < 0) continue
                if (arrowsMutable[targetIdx].mechanic == ArrowMechanic.NORMAL &&
                    rng.nextFloat() < 0.55f
                ) {
                    val blockerId = solutionOrder[(solIdx - 1).coerceAtLeast(0)]
                    arrowsMutable[targetIdx] = arrowsMutable[targetIdx].copy(
                        mechanic = ArrowMechanic.LOCKED,
                        unlockedByArrowId = blockerId
                    )
                    assigned++
                }
            }
        }

        val mechanicLabel = buildList {
            if (stage <= 5) add("Tutorial")
            if (allowBent && stage > 5) add("Bent Arrows")
            if (lockedEnabled) add("Locked Arrows")
            if (rotatingEnabled) add("Rotating Arrows")
            if (gatesEnabled) add("One-Way Gates")
            if (isBoss) add("Boss (2 Hearts)")
            if (isSpecialShape) add(shapeLabel)
        }.ifEmpty { listOf("Classic Escape") }.joinToString(" • ")

        return ArrowStageBoard(
            stageNumber = stage,
            rows = rows,
            cols = cols,
            blockedCells = blocked,
            gates = gates,
            arrows = arrowsMutable,
            maxHearts = maxHearts,
            isBoss = isBoss,
            isSpecialShape = isSpecialShape,
            shapeLabel = shapeLabel,
            mechanicLabel = mechanicLabel,
            solutionOrder = solutionOrder
        )
    }

    private data class ShapeMask(val label: String, val blocked: Set<ArrowCell>)

    private fun buildShapeMask(
        stage: Int,
        rows: Int,
        cols: Int,
        isSpecialShape: Boolean,
        isBoss: Boolean
    ): ShapeMask {
        if (isBoss) {
            // Royal corner cutouts forming an octagonal citadel arena
            val pts = mutableSetOf<ArrowCell>()
            pts.add(ArrowCell(0, 0))
            pts.add(ArrowCell(0, cols - 1))
            pts.add(ArrowCell(rows - 1, 0))
            pts.add(ArrowCell(rows - 1, cols - 1))
            return ShapeMask("Imperial Boss Citadel", pts)
        }
        if (!isSpecialShape) return ShapeMask("Royal Obsidian Grid", emptySet())

        val pts = mutableSetOf<ArrowCell>()
        val midC = cols / 2
        when ((stage / 10) % 4) {
            1 -> {
                // Perfume Bottle silhouette (narrow shoulders at top corners)
                for (c in 0 until cols) {
                    if (c < midC - 1 || c > midC + (if (cols % 2 == 0) 0 else 1)) {
                        pts.add(ArrowCell(0, c))
                    }
                }
                pts.add(ArrowCell(1, 0))
                pts.add(ArrowCell(1, cols - 1))
                return ShapeMask("Flacon Bottle Shape", pts)
            }
            2 -> {
                // Deer Head / Antler Crest (carved bottom sides + center brow notch)
                pts.add(ArrowCell(rows - 1, 0))
                pts.add(ArrowCell(rows - 1, cols - 1))
                if (rows >= 7) {
                    pts.add(ArrowCell(rows - 2, 0))
                    pts.add(ArrowCell(rows - 2, cols - 1))
                }
                pts.add(ArrowCell(0, midC))
                return ShapeMask("Royal Stag Crest", pts)
            }
            3 -> {
                // Diamond Gem frame (corners carved)
                pts.add(ArrowCell(0, 0)); pts.add(ArrowCell(0, 1))
                pts.add(ArrowCell(1, 0))
                pts.add(ArrowCell(0, cols - 1)); pts.add(ArrowCell(0, cols - 2))
                pts.add(ArrowCell(1, cols - 1))
                pts.add(ArrowCell(rows - 1, 0)); pts.add(ArrowCell(rows - 1, cols - 1))
                return ShapeMask("Sapphire Diamond", pts)
            }
            else -> {
                // Crown outline (notches between peaks)
                if (cols >= 7) {
                    pts.add(ArrowCell(0, 1))
                    pts.add(ArrowCell(0, cols - 2))
                }
                pts.add(ArrowCell(rows - 1, 0))
                pts.add(ArrowCell(rows - 1, cols - 1))
                return ShapeMask("Imperial Crown", pts)
            }
        }
    }
}
