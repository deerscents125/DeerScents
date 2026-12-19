package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.GameConfig
import com.example.data.model.Tournament
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder

@Composable
fun AdminGamesConfigTab(
    gameConfigs: List<GameConfig>,
    onSaveGameConfig: (
        gameId: String,
        enabled: Boolean,
        difficultyMultiplier: Double,
        baseCoinReward: Long,
        dailyMissionText: String
    ) -> Unit,
    appSettings: AppSettings = AppSettings(),
    onSaveAppSettings: (AppSettings) -> Unit = {}
) {
    val cfgMap = gameConfigs.associateBy { it.gameId }
    var hintCostText by remember(appSettings.deerArrowsHintCostCoins) {
        mutableStateOf(appSettings.deerArrowsHintCostCoins.toString())
    }
    var freeHintsText by remember(appSettings.deerArrowsFreeHintsPerDay) {
        mutableStateOf(appSettings.deerArrowsFreeHintsPerDay.toString())
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "8. Games Management (${ArcadeGameId.entries.size} Engines)",
                style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Enable/disable games, tune difficulty scaling (0.5x–2.5x), and customize daily missions. Note: Every unique stage cleared awards strictly +1 Deer Coin per policy.",
                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DEER ARROWS • Hint Economy",
                        style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hintCostText,
                            onValueChange = { hintCostText = it.filter { c -> c.isDigit() } },
                            label = { Text("Hint Cost (Coins)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = freeHintsText,
                            onValueChange = { freeHintsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Free Hints / Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    deerArrowsHintCostCoins = (hintCostText.toLongOrNull() ?: 5L).coerceIn(1L, 500L),
                                    deerArrowsFreeHintsPerDay = (freeHintsText.toLongOrNull() ?: 3L).coerceIn(0L, 20L)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save DEER ARROWS Hint Settings") }
                }
            }
        }
        items(ArcadeGameId.entries, key = { it.id }) { game ->
            val existing = cfgMap[game.id]
            var enabled by remember(game.id, existing) { mutableStateOf(existing?.enabled ?: true) }
            var diffText by remember(game.id, existing) { mutableStateOf((existing?.difficultyMultiplier ?: 1.0).toString()) }
            var missionText by remember(game.id, existing) { mutableStateOf(existing?.dailyMissionText ?: game.dailyChallengeText) }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                border = BorderStroke(1.dp, SoftBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.title + if (!game.isFeaturedInArcade) " [Retired Hub]" else "",
                                style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                            )
                            Text("${game.totalStages} Stages • ${game.genre} • +1 Coin / Unique Stage", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                        }
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(
                        value = diffText,
                        onValueChange = { diffText = it },
                        label = { Text("Difficulty Multiplier (0.5–2.5)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = missionText,
                        onValueChange = { missionText = it },
                        label = { Text("Daily Mission Prompt") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveGameConfig(
                                game.id,
                                enabled,
                                (diffText.toDoubleOrNull() ?: 1.0).coerceIn(0.5, 2.5),
                                1L,
                                missionText
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save ${game.title} Config") }
                }
            }
        }
    }
}

@Composable
fun AdminLevelsTournamentsSection(
    tournaments: List<Tournament>,
    onUpsertTournament: (id: String?, title: String, gameId: String, targetStage: Long, prize: String, active: Boolean) -> Unit,
    onDeleteTournament: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedGameId by remember { mutableStateOf(ArcadeGameId.CAR_RACING.id) }
    var targetStageText by remember { mutableStateOf("50") }
    var prizeText by remember { mutableStateOf("Royal Crown Fragrance Trophy") }
    var active by remember { mutableStateOf(true) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("9. Game Levels, Challenges & Tournaments", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1,000-Stage Architecture", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text("• Standard Stages: Progressive difficulty across 10 chapters (100 stages each).\n• Every 50th Stage: Special Championship Challenge.\n• Every 100th Stage: Grand Boss Arena.\n• Training Mode: Zero coins, reduced pressure.\n• Ranked Mode: +1 Deer Coin per unique completed stage.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Launch New Championship Tournament", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tournament Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ArcadeGameId.entries.filter { it.isFeaturedInArcade }) { g ->
                            FilterChip(selected = selectedGameId == g.id, onClick = { selectedGameId = g.id }, label = { Text(g.title) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = targetStageText,
                            onValueChange = { targetStageText = it.filter { c -> c.isDigit() } },
                            label = { Text("Target Stage (1–1000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Live")
                            Switch(checked = active, onCheckedChange = { active = it })
                        }
                    }
                    OutlinedTextField(value = prizeText, onValueChange = { prizeText = it }, label = { Text("Prize Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpsertTournament(null, title, selectedGameId, (targetStageText.toLongOrNull() ?: 50L).coerceIn(1L, 1000L), prizeText, active)
                            title = ""
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Tournament to Games Hub") }
                }
            }
        }
        items(tournaments, key = { it.id }) { t ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                        Text("Game: ${t.gameId} • Target Stage ${t.targetStage} • Active: ${t.active}", style = MaterialTheme.typography.bodySmall)
                        Text("Prize: ${t.prizeDescription}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    }
                    IconButton(onClick = { onDeleteTournament(t.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete tournament", tint = CrimsonError)
                    }
                }
            }
        }
    }
}
