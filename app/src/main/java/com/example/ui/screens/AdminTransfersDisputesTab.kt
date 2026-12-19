package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransfer
import com.example.data.model.FraudAnomaly
import com.example.data.model.SuspiciousActivityReport
import com.example.data.model.UserProfile
import com.example.data.model.WalletDispute
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.util.formatTimestamp

@Composable
fun AdminTransfersDisputesTab(
    appSettings: AppSettings,
    transfers: List<CoinTransfer>,
    suspiciousActivities: List<SuspiciousActivityReport>,
    disputes: List<WalletDispute>,
    onSaveAppSettings: (AppSettings) -> Unit,
    onReviewSuspiciousActivity: (reportId: String, userId: String, status: String, note: String, clearFlag: Boolean) -> Unit,
    onResolveDispute: (disputeId: String, transferId: String, reverseCoins: Boolean, note: String) -> Unit,
    fraudAnomalies: List<FraudAnomaly> = emptyList(),
    users: List<UserProfile> = emptyList(),
    onFreezeUserWallet: (userId: String, freeze: Boolean, reason: String) -> Unit = { _, _, _ -> }
) {
    var minTransferText by remember(appSettings.minTransferCoins) { mutableStateOf(appSettings.minTransferCoins.toString()) }
    var dailyLimitText by remember(appSettings.dailyTransferLimitCoins) { mutableStateOf(appSettings.dailyTransferLimitCoins.toString()) }
    var maxSingleText by remember(appSettings.maxSingleTransferCoins) { mutableStateOf(appSettings.maxSingleTransferCoins.toString()) }
    var maxCountText by remember(appSettings.maxTransfersPerDay) { mutableStateOf(appSettings.maxTransfersPerDay.toString()) }
    var feePctText by remember(appSettings.transferFeePercent) { mutableStateOf(appSettings.transferFeePercent.toString()) }
    var minAgeHoursText by remember(appSettings.minAccountAgeHours) { mutableStateOf(appSettings.minAccountAgeHours.toString()) }

    var activeDispute by remember { mutableStateOf<WalletDispute?>(null) }
    var disputeNote by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("18. Transfer Limits, Fraud & Disputes", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Configure Transfer Limits, Fee & Safety", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minTransferText,
                            onValueChange = { minTransferText = it.filter { c -> c.isDigit() } },
                            label = { Text("Min Tx") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxSingleText,
                            onValueChange = { maxSingleText = it.filter { c -> c.isDigit() } },
                            label = { Text("Max Single") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dailyLimitText,
                            onValueChange = { dailyLimitText = it.filter { c -> c.isDigit() } },
                            label = { Text("Daily Cap") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = maxCountText,
                            onValueChange = { maxCountText = it.filter { c -> c.isDigit() } },
                            label = { Text("Max/Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = feePctText,
                            onValueChange = { feePctText = it.filter { c -> c.isDigit() } },
                            label = { Text("Fee %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minAgeHoursText,
                            onValueChange = { minAgeHoursText = it.filter { c -> c.isDigit() } },
                            label = { Text("Min Age Hr") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    minTransferCoins = (minTransferText.toLongOrNull() ?: 1L).coerceIn(1L, 10_000L),
                                    maxSingleTransferCoins = (maxSingleText.toLongOrNull() ?: 250L).coerceIn(1L, 50_000L),
                                    dailyTransferLimitCoins = (dailyLimitText.toLongOrNull() ?: 500L).coerceIn(1L, 100_000L),
                                    maxTransfersPerDay = (maxCountText.toLongOrNull() ?: 5L).coerceIn(1L, 100L),
                                    transferFeePercent = (feePctText.toLongOrNull() ?: 0L).coerceIn(0L, 25L),
                                    minAccountAgeHours = (minAgeHoursText.toLongOrNull() ?: 0L).coerceIn(0L, 720L)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Transfer Limits & Fee") }
                }
            }
        }

        // Live Fraud Panel (velocity, circular A<->B, fan-in)
        item {
            Text(
                "Live Fraud Anomaly Detection (${fraudAnomalies.size})",
                style = MaterialTheme.typography.titleMedium.copy(color = CrimsonError, fontWeight = FontWeight.Bold)
            )
        }
        if (fraudAnomalies.isEmpty()) {
            item {
                Text("No abnormal earn/send loops or fan-in clusters detected.", style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSuccess))
            }
        } else {
            items(fraudAnomalies, key = { it.key }) { anom ->
                val targetUser = users.firstOrNull { it.userId == anom.userId }
                val alreadyFrozen = targetUser?.walletFrozen == true
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, if (anom.severity == "HIGH") CrimsonError else WarmAmber)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${anom.userName} • ${anom.category}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(anom.severity, style = MaterialTheme.typography.labelSmall.copy(color = if (anom.severity == "HIGH") CrimsonError else WarmAmber, fontWeight = FontWeight.Bold))
                        }
                        Text(anom.summary, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = { onFreezeUserWallet(anom.userId, !alreadyFrozen, "Fraud panel: ${anom.category}") },
                            colors = ButtonDefaults.buttonColors(containerColor = if (alreadyFrozen) EmeraldSuccess else CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (alreadyFrozen) "Unfreeze Wallet" else "One-Tap Freeze Wallet")
                        }
                    }
                }
            }
        }

        // Open Disputes
        item {
            Text("Transfer Disputes (${disputes.size})", style = MaterialTheme.typography.titleMedium.copy(color = CrimsonError, fontWeight = FontWeight.Bold))
        }
        if (disputes.isEmpty()) {
            item { Text("No transfer disputes submitted.", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)) }
        } else {
            items(disputes, key = { it.id }) { d ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, if (d.status == "open") CrimsonError else SoftBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${d.reporterName} • ${d.amount} ${d.coinType}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(d.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = if (d.status == "open") CrimsonError else EmeraldSuccess))
                        }
                        Text(d.reason, style = MaterialTheme.typography.bodySmall)
                        if (d.adminResolutionNote.isNotBlank()) Text("Note: ${d.adminResolutionNote}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                        if (d.status == "open") {
                            Button(onClick = { activeDispute = d; disputeNote = "" }, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                                Text("Review & Resolve Dispute")
                            }
                        }
                    }
                }
            }
        }

        // Suspicious Activities
        item {
            Text("Suspicious Activity Alerts (${suspiciousActivities.size})", style = MaterialTheme.typography.titleMedium.copy(color = WarmAmber, fontWeight = FontWeight.Bold))
        }
        if (suspiciousActivities.isEmpty()) {
            item { Text("No suspicious activity reports flagged.", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)) }
        } else {
            items(suspiciousActivities, key = { it.id }) { sar ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sar.userName} (${sar.severity})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(sar.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = WarmAmber))
                        }
                        Text("${sar.category}: ${sar.details}", style = MaterialTheme.typography.bodySmall)
                        if (sar.status == "open") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onReviewSuspiciousActivity(sar.id, sar.userId, "reviewed", "Verified by Super Admin", true) }) {
                                    Text("Clear Flag")
                                }
                                Button(onClick = { onReviewSuspiciousActivity(sar.id, sar.userId, "actioned", "Flagged under review", false) }, colors = ButtonDefaults.buttonColors(containerColor = WarmAmber)) {
                                    Text("Keep Flagged")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Transfers
        item {
            Text("Recent User-to-User Transfers (${transfers.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        items(transfers, key = { it.id }) { tr ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tr.senderName} -> ${tr.recipientName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${tr.amount} ${tr.coinType}", style = MaterialTheme.typography.titleSmall.copy(color = ElectricBlue, fontWeight = FontWeight.Bold))
                    }
                    Text("${tr.status.uppercase()} • ${formatTimestamp(tr.createdAt)}${if (tr.suspiciousFlag) " • SUSPICIOUS" else ""}", style = MaterialTheme.typography.labelSmall.copy(color = if (tr.suspiciousFlag) CrimsonError else InkSecondary))
                }
            }
        }
    }

    activeDispute?.let { d ->
        AlertDialog(
            onDismissRequest = { activeDispute = null },
            title = { Text("Resolve Transfer Dispute") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${d.amount} ${d.coinType} Coins • Reason: ${d.reason}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = disputeNote, onValueChange = { disputeNote = it }, label = { Text("Resolution Note") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onResolveDispute(d.id, d.transferId, true, disputeNote.ifBlank { "Reversed by Super Admin" }); activeDispute = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Reverse Coins") }
            },
            dismissButton = {
                Row {
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = { onResolveDispute(d.id, d.transferId, false, disputeNote.ifBlank { "Upheld by Super Admin" }); activeDispute = null },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                    ) { Text("Uphold") }
                    TextButton(onClick = { activeDispute = null }) { Text("Cancel") }
                }
            }
        )
    }
}
