package com.example.ui.games

import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold

enum class LudoAiDifficulty(val label: String) {
    EASY("Easy"),
    PRO("Pro"),
    MASTER("Master")
}

object LudoEngine {
    val SEAT_NAMES = listOf("Ruby Crown", "Electric Blue", "Royal Gold", "Emerald Reserve")
    val SEAT_COLORS = listOf(
        CrimsonError,
        ElectricBlue,
        LuxuryGold,
        EmeraldSuccess
    )

    // 52 outer track (col, row) coordinates on a 15x15 Ludo board
    val MAIN_TRACK: List<Pair<Int, Int>> = listOf(
        1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
        6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
        7 to 0,
        8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
        9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        14 to 7,
        14 to 8, 13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        7 to 14,
        6 to 14, 6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        0 to 7, 0 to 6
    )

    val START_TRACK_INDICES = listOf(0, 13, 26, 39)
    val SAFE_GLOBAL_INDICES = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val HOME_LANES: List<List<Pair<Int, Int>>> = listOf(
        listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7, 6 to 7),     // Seat 0
        listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5, 7 to 6),     // Seat 1
        listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7, 8 to 7), // Seat 2
        listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9, 7 to 8)  // Seat 3
    )

    val BASE_SPOTS: List<List<Pair<Float, Float>>> = listOf(
        listOf(1.6f to 1.6f, 3.4f to 1.6f, 1.6f to 3.4f, 3.4f to 3.4f),       // Seat 0 (Top-Left)
        listOf(10.6f to 1.6f, 12.4f to 1.6f, 10.6f to 3.4f, 12.4f to 3.4f),   // Seat 1 (Top-Right)
        listOf(10.6f to 10.6f, 12.4f to 10.6f, 10.6f to 12.4f, 12.4f to 12.4f), // Seat 2 (Bottom-Right)
        listOf(1.6f to 10.6f, 3.4f to 10.6f, 1.6f to 12.4f, 3.4f to 12.4f)    // Seat 3 (Bottom-Left)
    )

    fun globalTrackIndex(seat: Int, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (START_TRACK_INDICES[seat] + progress) % 52
    }

    fun tokenBoardCoord(seat: Int, localIdx: Int, progress: Int): Pair<Float, Float> {
        return when {
            progress < 0 -> BASE_SPOTS[seat][localIdx]
            progress in 0..50 -> {
                val cell = MAIN_TRACK[globalTrackIndex(seat, progress)!!]
                cell.first.toFloat() to cell.second.toFloat()
            }
            progress in 51..56 -> {
                val cell = HOME_LANES[seat][(progress - 51).coerceIn(0, 5)]
                cell.first.toFloat() to cell.second.toFloat()
            }
            else -> 7f to 7f
        }
    }

    fun movableTokenIndices(tokens: List<Int>, seat: Int, dice: Int): List<Int> {
        if (dice !in 1..6) return emptyList()
        val start = seat * 4
        return (0..3).filter { local ->
            val p = tokens[start + local]
            when {
                p == -1 -> dice == 6
                p in 0..55 -> p + dice <= 56
                else -> false
            }
        }
    }

    data class MoveOutcome(
        val nextTokens: List<Int>,
        val nextTurn: Int,
        val capturedAny: Boolean,
        val reachedHome: Boolean,
        val summary: String,
        val winnerSeat: Int?
    )

    fun activeSeatsForPlayerCount(playerCount: Int): List<Int> = when (playerCount.coerceIn(2, 4)) {
        2 -> listOf(0, 2) // Diagonal classic 2-player seats
        3 -> listOf(0, 1, 2)
        else -> listOf(0, 1, 2, 3)
    }

    fun applyMove(
        tokens: List<Int>,
        seat: Int,
        localTokenIdx: Int,
        dice: Int,
        activeSeats: List<Int>,
        tokensRequiredToWin: Int = 4,
        playerLabel: String = SEAT_NAMES[seat]
    ): MoveOutcome {
        val next = tokens.toMutableList()
        val absIdx = seat * 4 + localTokenIdx
        val oldP = next[absIdx]
        val newP = if (oldP == -1) 0 else oldP + dice
        next[absIdx] = newP

        var captured = false
        val newGlobal = globalTrackIndex(seat, newP)
        if (newGlobal != null && newGlobal !in SAFE_GLOBAL_INDICES) {
            for (otherSeat in activeSeats) {
                if (otherSeat == seat) continue
                for (t in 0..3) {
                    val otherIdx = otherSeat * 4 + t
                    val otherGlobal = globalTrackIndex(otherSeat, next[otherIdx])
                    if (otherGlobal == newGlobal) {
                        next[otherIdx] = -1
                        captured = true
                    }
                }
            }
        }

        val reachedHome = newP == 56
        val homeCount = (0..3).count { next[seat * 4 + it] == 56 }
        val won = homeCount >= tokensRequiredToWin.coerceIn(1, 4)

        val bonusTurn = dice == 6 || captured || reachedHome
        val nextTurn = if (bonusTurn || won) {
            seat
        } else {
            val pos = activeSeats.indexOf(seat)
            activeSeats[(pos + 1) % activeSeats.size]
        }

        val actionText = when {
            won -> "$playerLabel WINS with $homeCount tokens home!"
            captured -> "$playerLabel rolled $dice & CAPTURED a rival!"
            oldP == -1 -> "$playerLabel deployed a token on roll $dice"
            reachedHome -> "$playerLabel brought a token HOME!"
            else -> "$playerLabel rolled $dice & advanced"
        }

        return MoveOutcome(
            nextTokens = next,
            nextTurn = nextTurn,
            capturedAny = captured,
            reachedHome = reachedHome,
            summary = actionText,
            winnerSeat = if (won) seat else null
        )
    }

    private fun isThreatenedAtGlobal(
        globalIdx: Int,
        seat: Int,
        tokens: List<Int>,
        activeSeats: List<Int>
    ): Boolean {
        if (globalIdx in SAFE_GLOBAL_INDICES) return false
        for (otherSeat in activeSeats) {
            if (otherSeat == seat) continue
            for (t in 0..3) {
                val op = tokens[otherSeat * 4 + t]
                val og = globalTrackIndex(otherSeat, op) ?: continue
                val dist = (globalIdx - og + 52) % 52
                if (dist in 1..6) return true
            }
        }
        return false
    }

    fun pickAiMove(
        tokens: List<Int>,
        seat: Int,
        dice: Int,
        activeSeats: List<Int>,
        difficulty: LudoAiDifficulty
    ): Int? {
        val legal = movableTokenIndices(tokens, seat, dice)
        if (legal.isEmpty()) return null
        if (difficulty == LudoAiDifficulty.EASY) {
            return legal.random()
        }

        var bestChoice = legal.first()
        var bestScore = Int.MIN_VALUE
        for (local in legal) {
            val p = tokens[seat * 4 + local]
            val targetP = if (p == -1) 0 else p + dice
            var score = targetP

            // Deploy from base on 6
            if (p == -1) score += 110
            // Finish home
            if (targetP == 56) score += 260
            // Enter protected home stretch
            if (p <= 50 && targetP in 51..55) score += 120

            val curG = globalTrackIndex(seat, p)
            if (curG != null && isThreatenedAtGlobal(curG, seat, tokens, activeSeats)) {
                score += if (difficulty == LudoAiDifficulty.MASTER) 165 else 110
            }

            val g = globalTrackIndex(seat, targetP)
            if (g != null && g in SAFE_GLOBAL_INDICES) {
                score += 70
            }
            if (g != null && g !in SAFE_GLOBAL_INDICES) {
                for (otherSeat in activeSeats) {
                    if (otherSeat == seat) continue
                    for (t in 0..3) {
                        if (globalTrackIndex(otherSeat, tokens[otherSeat * 4 + t]) == g) {
                            score += if (difficulty == LudoAiDifficulty.MASTER) 280 else 190
                        }
                    }
                }
                if (difficulty == LudoAiDifficulty.MASTER && isThreatenedAtGlobal(g, seat, tokens, activeSeats)) {
                    score -= 90
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestChoice = local
            }
        }
        return bestChoice
    }
}
