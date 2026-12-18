package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LudoRoom
import com.example.data.model.StageCatalog
import com.example.data.model.StageSpec
import com.example.data.model.StageTier
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaBg
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random

private enum class LudoMode { OFFLINE_AI, ONLINE_MULTIPLAYER }

internal object LudoStageGenerator {
    fun rollDeterministicDie(stageSeed: Long, rollStep: Int): Int {
        val rng = Random(stageSeed xor (rollStep.toLong() * 2654435761L))
        return rng.nextInt(1, 7)
    }
}

@Composable
fun DeerLudoGame(
    stageSpec: StageSpec,
    runKey: Int,
    currentUserId: String,
    openRooms: List<LudoRoom>,
    myRooms: List<LudoRoom>,
    activeOnlineRoom: LudoRoom?,
    onCreateOnlineRoom: (privateRoom: Boolean, maxPlayers: Int) -> Unit,
    onJoinRoomByCode: (String) -> Unit,
    onJoinRoomById: (String) -> Unit,
    onStartOnlineRoom: (String) -> Unit,
    onUpdateOnlineRoomMove: (
        roomId: String,
        status: String,
        turnIndex: Int,
        diceValue: Int,
        hasRolled: Boolean,
        tokens: List<Int>,
        lastMoveText: String,
        winnerUid: String?
    ) -> Unit,
    onLeaveOnlineRoom: () -> Unit,
    onScoreChanged: (Long) -> Unit,
    onGameFinished: (GameSessionOutcome) -> Unit
) {
    val scope = rememberCoroutineScope()
    val atmosphere = remember(stageSpec) {
        StageCatalog.getStageAtmosphere(stageSpec.stageNumber, stageSpec.scenery)
    }
    var mode by remember(runKey) { mutableStateOf(LudoMode.OFFLINE_AI) }

    val defaultPlayers = (stageSpec.secondaryLimitValue + 1).coerceIn(2, 4)
    val defaultDiff = when {
        stageSpec.tier == StageTier.BOSS_100 || stageSpec.stageNumber >= 10 -> LudoAiDifficulty.MASTER
        stageSpec.stageNumber >= 2 -> LudoAiDifficulty.PRO
        else -> LudoAiDifficulty.EASY
    }
    var offlinePlayerCount by remember(runKey) { mutableIntStateOf(defaultPlayers) }
    var aiDifficulty by remember(runKey) { mutableStateOf(defaultDiff) }
    var tokens by remember(runKey) { mutableStateOf(List(16) { -1 }) }
    var activeSeats by remember(runKey) { mutableStateOf(LudoEngine.activeSeatsForPlayerCount(defaultPlayers)) }
    var turnSeat by remember(runKey) { mutableIntStateOf(0) }
    var diceValue by remember(runKey) { mutableIntStateOf(0) }
    var isRollingVisual by remember(runKey) { mutableStateOf(false) }
    var hasRolled by remember(runKey) { mutableStateOf(false) }
    var statusText by remember(runKey) { mutableStateOf("${stageSpec.title} • ${atmosphere.label}") }
    var capturesCount by remember(runKey) { mutableIntStateOf(0) }
    var rollCounter by remember(runKey) { mutableIntStateOf(0) }
    var savedTokenCheckpoints by remember(runKey) { mutableIntStateOf(0) }
    var finished by remember(runKey) { mutableStateOf(false) }
    var elapsedSec by remember(runKey) { mutableIntStateOf(0) }

    val tokensGoal = stageSpec.targetGoalValue.coerceIn(1, 4)

    fun resetOffline(count: Int) {
        offlinePlayerCount = count
        activeSeats = LudoEngine.activeSeatsForPlayerCount(count)
        tokens = List(16) { -1 }
        turnSeat = activeSeats.first()
        diceValue = 0
        hasRolled = false
        isRollingVisual = false
        capturesCount = 0
        savedTokenCheckpoints = 0
        statusText = "Match vs ${count - 1} AI (${aiDifficulty.label}) — Your turn!"
    }

    fun executeOfflineTokenMove(localIdx: Int) {
        val outcome = LudoEngine.applyMove(
            tokens = tokens,
            seat = turnSeat,
            localTokenIdx = localIdx,
            dice = diceValue,
            activeSeats = activeSeats,
            tokensRequiredToWin = tokensGoal,
            playerLabel = if (turnSeat == 0) "You" else "${LudoEngine.SEAT_NAMES[turnSeat]} AI"
        )
        tokens = outcome.nextTokens
        if (outcome.capturedAny && turnSeat == 0) capturesCount++
        val homeNow = (0..3).count { tokens[it] == 56 }
        if (homeNow > savedTokenCheckpoints) {
            savedTokenCheckpoints = homeNow
            statusText = "CHECKPOINT $homeNow/$tokensGoal HOME! ${outcome.summary}"
        } else {
            statusText = outcome.summary
        }
        hasRolled = false
        val score = (homeNow * 180L) +
            ((0..3).sumOf { tokens[it].coerceAtLeast(0) } * 3L) +
            (capturesCount * 90L)
        onScoreChanged(score)

        if (outcome.winnerSeat != null && !finished) {
            finished = true
            val humanWon = outcome.winnerSeat == 0
            val nextStage = if (humanWon) (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages) else stageSpec.stageNumber
            onGameFinished(
                GameSessionOutcome(
                    score = score + (if (humanWon) 450L else 50L),
                    coinsEarned = if (humanWon) 1L else 0L,
                    victory = humanWon,
                    nextUnlockedStage = nextStage.toLong(),
                    dailyMissionCompleted = humanWon,
                    summaryText = "${atmosphere.label}: ${outcome.summary}",
                    completedStageNumber = if (humanWon) stageSpec.stageNumber.toLong() else 0L,
                    playtimeSec = elapsedSec.toLong().coerceAtLeast(5L)
                )
            )
        } else {
            turnSeat = outcome.nextTurn
        }
    }

    LaunchedEffect(runKey, mode) {
        if (mode == LudoMode.OFFLINE_AI) {
            while (!finished && mode == LudoMode.OFFLINE_AI) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    LaunchedEffect(turnSeat, hasRolled, mode, finished, runKey) {
        if (mode != LudoMode.OFFLINE_AI || finished) return@LaunchedEffect
        if (turnSeat != 0) {
            delay(380L)
            rollCounter++
            val roll = LudoStageGenerator.rollDeterministicDie(stageSpec.deterministicSeed, rollCounter)
            diceValue = roll
            val choice = LudoEngine.pickAiMove(tokens, turnSeat, roll, activeSeats, aiDifficulty)
            delay(360L)
            if (choice != null) {
                executeOfflineTokenMove(choice)
            } else {
                statusText = "${LudoEngine.SEAT_NAMES[turnSeat]} AI rolled $roll (no legal move)"
                val pos = activeSeats.indexOf(turnSeat)
                turnSeat = activeSeats[(pos + 1) % activeSeats.size]
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(atmosphere.skyTop, GamingArenaBg)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GamingArenaCard)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = mode == LudoMode.OFFLINE_AI,
                onClick = {
                    onLeaveOnlineRoom()
                    mode = LudoMode.OFFLINE_AI
                },
                label = { Text("Offline AI (Stage ${stageSpec.stageNumber})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue,
                    selectedLabelColor = PureWhite,
                    labelColor = PureWhite.copy(alpha = 0.75f)
                )
            )
            FilterChip(
                selected = mode == LudoMode.ONLINE_MULTIPLAYER,
                onClick = { mode = LudoMode.ONLINE_MULTIPLAYER },
                label = { Text("Online Rooms") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LuxuryGold,
                    selectedLabelColor = RoyalBlueDeep,
                    labelColor = PureWhite.copy(alpha = 0.75f)
                ),
                modifier = Modifier.testTag("ludo_online_mode_chip")
            )
        }

        if (mode == LudoMode.OFFLINE_AI) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoyalBlueDeep)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = offlinePlayerCount == count,
                            onClick = { resetOffline(count) },
                            label = { Text("${count}P") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = PureWhite,
                                labelColor = PureWhite.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LudoAiDifficulty.entries.forEach { d ->
                        FilterChip(
                            selected = aiDifficulty == d,
                            onClick = { aiDifficulty = d },
                            label = { Text(d.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuxuryGold,
                                selectedLabelColor = RoyalBlueDeep,
                                labelColor = PureWhite.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
            }

            Text(
                text = "${atmosphere.label} • CP $savedTokenCheckpoints/$tokensGoal • $statusText",
                style = MaterialTheme.typography.bodySmall.copy(color = atmosphere.accentColor, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            val legalMoves = if (turnSeat == 0 && hasRolled) LudoEngine.movableTokenIndices(tokens, 0, diceValue) else emptyList()
            LudoBoardCanvas(
                tokens = tokens,
                activeSeats = activeSeats,
                highlightedSeat = if (turnSeat == 0 && hasRolled) 0 else -1,
                legalTokenIndices = legalMoves,
                onTokenTapped = { localIdx ->
                    if (turnSeat == 0 && hasRolled && localIdx in legalMoves) {
                        executeOfflineTokenMove(localIdx)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GamingArenaCard)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (turnSeat == 0) "YOUR TURN (RUBY)" else "${LudoEngine.SEAT_NAMES[turnSeat]} AI...",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (turnSeat == 0) LuxuryGoldBright else ElectricCyan
                        )
                    )
                    Text(
                        text = "Goal: $tokensGoal tokens home • Roll 6 to deploy",
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.75f))
                    )
                }
                Button(
                    onClick = {
                        if (turnSeat == 0 && !hasRolled && !isRollingVisual && !finished) {
                            isRollingVisual = true
                            scope.launch {
                                repeat(4) { step ->
                                    diceValue = ((step * 2 + 1) % 6) + 1
                                    delay(55L)
                                }
                                rollCounter++
                                val roll = LudoStageGenerator.rollDeterministicDie(stageSpec.deterministicSeed, rollCounter)
                                diceValue = roll
                                isRollingVisual = false
                                val legal = LudoEngine.movableTokenIndices(tokens, 0, roll)
                                when {
                                    legal.isEmpty() -> {
                                        statusText = "You rolled $roll — no legal move."
                                        val pos = activeSeats.indexOf(0)
                                        turnSeat = activeSeats[(pos + 1) % activeSeats.size]
                                    }
                                    legal.size == 1 -> {
                                        hasRolled = true
                                        executeOfflineTokenMove(legal.first())
                                    }
                                    else -> {
                                        hasRolled = true
                                        statusText = "Rolled $roll! Tap a glowing Ruby token to move."
                                    }
                                }
                            }
                        }
                    },
                    enabled = turnSeat == 0 && !hasRolled && !isRollingVisual && !finished,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("ludo_roll_dice_button")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = LuxuryGoldBright)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (diceValue > 0) "ROLL ($diceValue)" else "ROLL DICE",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            OnlineLudoSection(
                currentUserId = currentUserId,
                openRooms = openRooms,
                myRooms = myRooms,
                activeRoom = activeOnlineRoom,
                onCreateRoom = onCreateOnlineRoom,
                onJoinByCode = onJoinRoomByCode,
                onJoinById = onJoinRoomById,
                onStartMatch = onStartOnlineRoom,
                onUpdateMove = onUpdateOnlineRoomMove,
                onLeaveRoom = onLeaveOnlineRoom,
                onOnlineMatchFinished = { won, score ->
                    val nextStage = if (won) (stageSpec.stageNumber + 1).coerceAtMost(stageSpec.game.totalStages) else stageSpec.stageNumber
                    onGameFinished(
                        GameSessionOutcome(
                            score = score,
                            coinsEarned = if (won) 1L else 0L,
                            victory = won,
                            nextUnlockedStage = nextStage.toLong(),
                            dailyMissionCompleted = won,
                            summaryText = if (won) "Online Multiplayer Victory!" else "Online match finished.",
                            completedStageNumber = if (won) stageSpec.stageNumber.toLong() else 0L,
                            playtimeSec = 60L
                        )
                    )
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OnlineLudoSection(
    currentUserId: String,
    openRooms: List<LudoRoom>,
    myRooms: List<LudoRoom>,
    activeRoom: LudoRoom?,
    onCreateRoom: (privateRoom: Boolean, maxPlayers: Int) -> Unit,
    onJoinByCode: (String) -> Unit,
    onJoinById: (String) -> Unit,
    onStartMatch: (String) -> Unit,
    onUpdateMove: (
        roomId: String,
        status: String,
        turnIndex: Int,
        diceValue: Int,
        hasRolled: Boolean,
        tokens: List<Int>,
        lastMoveText: String,
        winnerUid: String?
    ) -> Unit,
    onLeaveRoom: () -> Unit,
    onOnlineMatchFinished: (won: Boolean, score: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var roomCodeInput by remember { mutableStateOf("") }
    var selectedMaxPlayers by remember { mutableIntStateOf(2) }
    var reportedWinner by remember(activeRoom?.id) { mutableStateOf(false) }

    LaunchedEffect(activeRoom?.winnerUid) {
        val room = activeRoom
        if (room != null && room.status == "finished" && room.winnerUid != null && !reportedWinner) {
            reportedWinner = true
            onOnlineMatchFinished(room.winnerUid == currentUserId, if (room.winnerUid == currentUserId) 800L else 150L)
        }
    }

    if (activeRoom == null) {
        LazyColumn(
            modifier = modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = GamingArenaCard),
                    border = BorderStroke(1.dp, ElectricBlue)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Real-Time Online Ludo Matchmaking",
                            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGold)
                        )
                        Text(
                            text = "Real players only — synced live via Cloud Firestore.",
                            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { count ->
                                FilterChip(
                                    selected = selectedMaxPlayers == count,
                                    onClick = { selectedMaxPlayers = count },
                                    label = { Text("$count Players") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue,
                                        selectedLabelColor = PureWhite,
                                        labelColor = PureWhite.copy(alpha = 0.75f)
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCreateRoom(false, selectedMaxPlayers) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ludo_create_public_room")
                            ) {
                                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Public Room", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onCreateRoom(true, selectedMaxPlayers) },
                                border = BorderStroke(1.dp, LuxuryGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ludo_create_private_room")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Private Code", maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { roomCodeInput = it.uppercase().take(8) },
                                label = { Text("Enter Room Code") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = LuxuryGold.copy(alpha = 0.6f),
                                    focusedLabelColor = ElectricCyan,
                                    unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onJoinByCode(roomCodeInput) },
                                enabled = roomCodeInput.length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Join", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (myRooms.isNotEmpty()) {
                item {
                    Text(
                        text = "Your Active Tables (Reconnect)",
                        style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGold)
                    )
                }
                items(myRooms, key = { "my_${it.id}" }) { room ->
                    Surface(
                        onClick = { onJoinById(room.id) },
                        color = GamingArenaCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LuxuryGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Code: ${room.roomCode} (${room.status.uppercase()})", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite))
                                Text(room.playerNames.joinToString(", "), style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan))
                            }
                            Text("REJOIN", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold))
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Open Public Matchmaking (${openRooms.size})",
                    style = MaterialTheme.typography.titleSmall.copy(color = ElectricCyan)
                )
            }
            if (openRooms.isEmpty()) {
                item {
                    Text(
                        text = "No open public tables waiting right now. Tap Public Room above to host one and share code!",
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f))
                    )
                }
            } else {
                items(openRooms, key = { "open_${it.id}" }) { room ->
                    Surface(
                        onClick = { onJoinById(room.id) },
                        color = GamingArenaCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Group, contentDescription = null, tint = ElectricCyan)
                                Column {
                                    Text("Table ${room.roomCode}", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite))
                                    Text("${room.playerUids.size}/${room.maxPlayers} players: ${room.playerNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.75f)))
                                }
                            }
                            Text("JOIN", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    } else {
        val activeSeats = LudoEngine.activeSeatsForPlayerCount(activeRoom.playerUids.size.coerceAtLeast(2))
        val mySlotIdx = activeRoom.playerUids.indexOf(currentUserId)
        val mySeat = if (mySlotIdx >= 0 && mySlotIdx < activeSeats.size) activeSeats[mySlotIdx] else 0
        val currentTurnSlot = activeRoom.turnIndex.toInt().coerceIn(0, activeSeats.lastIndex)
        val currentTurnSeat = activeSeats[currentTurnSlot]
        val isMyTurn = activeRoom.status == "playing" && currentTurnSeat == mySeat
        val intTokens = activeRoom.tokens.map { it.toInt() }.let { if (it.size == 16) it else List(16) { -1 } }
        val legalMoves = if (isMyTurn && activeRoom.hasRolled) {
            LudoEngine.movableTokenIndices(intTokens, mySeat, activeRoom.diceValue.toInt())
        } else emptyList()

        fun performOnlineMove(localIdx: Int, rolledDice: Int) {
            val myName = activeRoom.playerNames.getOrNull(mySlotIdx) ?: "Player"
            val outcome = LudoEngine.applyMove(
                tokens = intTokens,
                seat = mySeat,
                localTokenIdx = localIdx,
                dice = rolledDice,
                activeSeats = activeSeats,
                tokensRequiredToWin = 4,
                playerLabel = myName
            )
            val nextSlot = activeSeats.indexOf(outcome.nextTurn).coerceAtLeast(0)
            val winnerUid = if (outcome.winnerSeat != null) currentUserId else null
            onUpdateMove(
                activeRoom.id,
                if (winnerUid != null) "finished" else "playing",
                nextSlot,
                rolledDice,
                false,
                outcome.nextTokens,
                outcome.summary,
                winnerUid
            )
        }

        Column(modifier = modifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoyalBlueDeep)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Room ${activeRoom.roomCode} • ${activeRoom.status.uppercase()}",
                        style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGold)
                    )
                    Text(
                        text = activeRoom.lastMoveText,
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.85f))
                    )
                }
                if (activeRoom.status == "waiting" && activeRoom.hostUserId == currentUserId && activeRoom.playerUids.size >= 2) {
                    Button(
                        onClick = { onStartMatch(activeRoom.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("START", fontWeight = FontWeight.Bold) }
                } else {
                    OutlinedButton(
                        onClick = onLeaveRoom,
                        border = BorderStroke(1.dp, LuxuryGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Lobby") }
                }
            }

            if (activeRoom.status == "waiting") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GamingArenaCard),
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Share Room Code: ${activeRoom.roomCode}",
                            style = MaterialTheme.typography.headlineMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Waiting for real players (${activeRoom.playerUids.size}/${activeRoom.maxPlayers})...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite)
                        )
                        activeRoom.playerNames.forEachIndexed { idx, name ->
                            Text(
                                text = "• Seat ${idx + 1}: $name",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                            )
                        }
                    }
                }
            } else {
                LudoBoardCanvas(
                    tokens = intTokens,
                    activeSeats = activeSeats,
                    highlightedSeat = if (isMyTurn && activeRoom.hasRolled) mySeat else -1,
                    legalTokenIndices = legalMoves,
                    onTokenTapped = { localIdx ->
                        if (isMyTurn && activeRoom.hasRolled && localIdx in legalMoves) {
                            performOnlineMove(localIdx, activeRoom.diceValue.toInt())
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GamingArenaCard)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val turnOwnerName = activeRoom.playerNames.getOrNull(currentTurnSlot) ?: "Player"
                    Text(
                        text = if (isMyTurn) "YOUR TURN!" else "Waiting for $turnOwnerName...",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = if (isMyTurn) LuxuryGold else ElectricCyan
                        )
                    )
                    Button(
                        onClick = {
                            if (isMyTurn && !activeRoom.hasRolled) {
                                val roll = Random.nextInt(1, 7)
                                val legal = LudoEngine.movableTokenIndices(intTokens, mySeat, roll)
                                val myName = activeRoom.playerNames.getOrNull(mySlotIdx) ?: "Player"
                                when {
                                    legal.isEmpty() -> {
                                        val nextSlot = (currentTurnSlot + 1) % activeSeats.size
                                        onUpdateMove(
                                            activeRoom.id, "playing", nextSlot, roll, false,
                                            intTokens, "$myName rolled $roll (no legal move)", null
                                        )
                                    }
                                    legal.size == 1 -> performOnlineMove(legal.first(), roll)
                                    else -> {
                                        onUpdateMove(
                                            activeRoom.id, "playing", currentTurnSlot, roll, true,
                                            intTokens, "$myName rolled $roll — choosing token", null
                                        )
                                    }
                                }
                            }
                        },
                        enabled = isMyTurn && !activeRoom.hasRolled,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, tint = LuxuryGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ROLL (${activeRoom.diceValue})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoBoardCanvas(
    tokens: List<Int>,
    activeSeats: List<Int>,
    highlightedSeat: Int,
    legalTokenIndices: List<Int>,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .pointerInput(tokens, highlightedSeat, legalTokenIndices) {
                    detectTapGestures { tap ->
                        if (highlightedSeat < 0 || legalTokenIndices.isEmpty()) return@detectTapGestures
                        val cell = size.width / 15f
                        var closestIdx = -1
                        var bestDist = Float.MAX_VALUE
                        for (local in legalTokenIndices) {
                            val p = tokens[highlightedSeat * 4 + local]
                            val (cx, cy) = LudoEngine.tokenBoardCoord(highlightedSeat, local, p)
                            val px = (cx + 0.5f) * cell
                            val py = (cy + 0.5f) * cell
                            val d = hypot(tap.x - px, tap.y - py)
                            if (d < cell * 1.4f && d < bestDist) {
                                bestDist = d
                                closestIdx = local
                            }
                        }
                        if (closestIdx >= 0) {
                            onTokenTapped(closestIdx)
                        }
                    }
                }
        ) {
            val boardSize = size.minDimension
            val cell = boardSize / 15f

            drawRoundRect(
                color = Color(0xFFF6F7FB),
                size = Size(boardSize, boardSize),
                cornerRadius = CornerRadius(18f, 18f)
            )

            fun drawHomeYard(col: Int, row: Int, color: Color, seat: Int) {
                drawRect(color = color, topLeft = Offset(col * cell, row * cell), size = Size(cell * 6f, cell * 6f))
                drawRoundRect(
                    color = PureWhite,
                    topLeft = Offset((col + 0.85f) * cell, (row + 0.85f) * cell),
                    size = Size(cell * 4.3f, cell * 4.3f),
                    cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f)
                )
                LudoEngine.BASE_SPOTS[seat].forEach { (bx, by) ->
                    drawCircle(
                        color = color.copy(alpha = 0.25f),
                        radius = cell * 0.46f,
                        center = Offset((bx + 0.5f) * cell, (by + 0.5f) * cell)
                    )
                    drawCircle(
                        color = color,
                        radius = cell * 0.46f,
                        center = Offset((bx + 0.5f) * cell, (by + 0.5f) * cell),
                        style = Stroke(width = 2.5f)
                    )
                }
            }
            drawHomeYard(0, 0, LudoEngine.SEAT_COLORS[0], 0)
            drawHomeYard(9, 0, LudoEngine.SEAT_COLORS[1], 1)
            drawHomeYard(9, 9, LudoEngine.SEAT_COLORS[2], 2)
            drawHomeYard(0, 9, LudoEngine.SEAT_COLORS[3], 3)

            LudoEngine.MAIN_TRACK.forEachIndexed { idx, (c, r) ->
                val fill = when (idx) {
                    0 -> LudoEngine.SEAT_COLORS[0].copy(alpha = 0.88f)
                    13 -> LudoEngine.SEAT_COLORS[1].copy(alpha = 0.88f)
                    26 -> LudoEngine.SEAT_COLORS[2].copy(alpha = 0.88f)
                    39 -> LudoEngine.SEAT_COLORS[3].copy(alpha = 0.88f)
                    in LudoEngine.SAFE_GLOBAL_INDICES -> RoyalBlue.copy(alpha = 0.16f)
                    else -> PureWhite
                }
                drawRect(color = fill, topLeft = Offset(c * cell, r * cell), size = Size(cell, cell))
                drawRect(
                    color = Color(0xFFB0BEC5),
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell),
                    style = Stroke(width = 1.5f)
                )
                if (idx in LudoEngine.SAFE_GLOBAL_INDICES) {
                    drawCircle(
                        color = if (idx in LudoEngine.START_TRACK_INDICES) PureWhite else RoyalBlue,
                        radius = cell * 0.22f,
                        center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell)
                    )
                }
            }

            LudoEngine.HOME_LANES.forEachIndexed { seat, lane ->
                val colr = LudoEngine.SEAT_COLORS[seat].copy(alpha = 0.85f)
                lane.forEach { (c, r) ->
                    drawRect(color = colr, topLeft = Offset(c * cell, r * cell), size = Size(cell, cell))
                    drawRect(
                        color = Color(0xFF78909C),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell),
                        style = Stroke(width = 1.5f)
                    )
                }
            }

            // 4-Triangle Royal Center Home
            val cx = 7.5f * cell
            val cy = 7.5f * cell
            val tl = Offset(6f * cell, 6f * cell)
            val tr = Offset(9f * cell, 6f * cell)
            val br = Offset(9f * cell, 9f * cell)
            val bl = Offset(6f * cell, 9f * cell)
            drawPath(Path().apply { moveTo(tl.x, tl.y); lineTo(bl.x, bl.y); lineTo(cx, cy); close() }, LudoEngine.SEAT_COLORS[0])
            drawPath(Path().apply { moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(cx, cy); close() }, LudoEngine.SEAT_COLORS[1])
            drawPath(Path().apply { moveTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(cx, cy); close() }, LudoEngine.SEAT_COLORS[2])
            drawPath(Path().apply { moveTo(bl.x, bl.y); lineTo(br.x, br.y); lineTo(cx, cy); close() }, LudoEngine.SEAT_COLORS[3])
            drawCircle(color = RoyalBlueDeep, radius = cell * 0.58f, center = Offset(cx, cy))
            drawCircle(color = LuxuryGoldBright, radius = cell * 0.44f, center = Offset(cx, cy))

            // 3D glossy tokens
            activeSeats.forEach { seat ->
                val baseColor = LudoEngine.SEAT_COLORS[seat]
                for (t in 0..3) {
                    val prog = tokens[seat * 4 + t]
                    val (tx, ty) = LudoEngine.tokenBoardCoord(seat, t, prog)
                    val offsetSpread = if (prog in 0..56) (t - 1.5f) * cell * 0.08f else 0f
                    val center = Offset((tx + 0.5f) * cell + offsetSpread, (ty + 0.5f) * cell + offsetSpread)
                    val isLegal = seat == highlightedSeat && t in legalTokenIndices
                    if (isLegal) {
                        drawCircle(color = ElectricCyan.copy(alpha = 0.45f), radius = cell * 0.48f, center = center)
                        drawCircle(color = ElectricCyan, radius = cell * 0.42f, center = center, style = Stroke(width = 3f))
                    }
                    drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = cell * 0.34f, center = Offset(center.x + 1.5f, center.y + 3f))
                    drawCircle(color = RoyalBlueDeep, radius = cell * 0.34f, center = center)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(PureWhite.copy(alpha = 0.65f), baseColor),
                            center = Offset(center.x - cell * 0.09f, center.y - cell * 0.09f),
                            radius = cell * 0.36f
                        ),
                        radius = cell * 0.28f,
                        center = center
                    )
                    drawCircle(color = PureWhite.copy(alpha = 0.7f), radius = cell * 0.08f, center = Offset(center.x - cell * 0.09f, center.y - cell * 0.09f))
                }
            }
        }
    }
}
