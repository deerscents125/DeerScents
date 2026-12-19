package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer
import com.example.data.model.RewardRedemption
import com.example.data.model.UserProfile
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.util.CsvExportHelper
import com.example.util.formatNumber
import com.example.util.formatPkr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminCoinAnalyticsTab(
    appSettings: AppSettings,
    users: List<UserProfile>,
    transfers: List<CoinTransfer>,
    purchaseRequests: List<CoinPurchaseRequest>,
    rewardRedemptions: List<RewardRedemption>,
    selectedCustomerTxs: List<CoinTransaction>,
    onInspectCustomerLedger: (String) -> Unit
) {
    val context = LocalContext.current
    val totalInCirculation = remember(users) { users.sumOf { it.effectiveTotalCoins() } }
    val totalIssued = remember(users) { users.sumOf { it.totalCoinsEarned + it.totalPurchasedCoins } }
    val totalSpent = remember(users) { users.sumOf { it.totalRedeemedCoins } }
    val totalTransferred = remember(transfers) { transfers.filter { it.status == "completed" }.sumOf { it.amount } }
    val totalBought = remember(purchaseRequests) {
        purchaseRequests.filter { it.status == "verified_credited" }.sumOf { it.coinsRequested }
    }
    val liabilityPkr = totalInCirculation * appSettings.coinValuePkr.coerceIn(1L, 100L)

    val nowMs = remember { System.currentTimeMillis() }
    val newWallets7d = remember(users, nowMs) {
        val cutoff = nowMs - 7L * 24L * 3600L * 1000L
        users.count { (it.createdAt?.toDate()?.time ?: 0L) >= cutoff }
    }
    val topHolders = remember(users) {
        users.sortedByDescending { it.effectiveTotalCoins() }.take(8)
    }

    // 7-day buckets for bar charts
    val dayFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }
    val dayKeyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val last7Days = remember {
        (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance(Locale.US)
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            dayKeyFmt.format(cal.time) to dayFmt.format(cal.time)
        }
    }

    val dailyTransfers = remember(transfers, last7Days) {
        last7Days.map { (key, label) ->
            val v = transfers.filter {
                it.status == "completed" && it.createdAt?.toDate()?.let(dayKeyFmt::format) == key
            }.sumOf { it.amount }
            label to v
        }
    }
    val dailyBought = remember(purchaseRequests, last7Days) {
        last7Days.map { (key, label) ->
            val v = purchaseRequests.filter {
                it.status == "verified_credited" && it.createdAt?.toDate()?.let(dayKeyFmt::format) == key
            }.sumOf { it.coinsRequested }
            label to v
        }
    }
    val dailySpent = remember(rewardRedemptions, last7Days) {
        last7Days.map { (key, label) ->
            val v = rewardRedemptions.filter {
                it.createdAt?.toDate()?.let(dayKeyFmt::format) == key
            }.sumOf { it.coinsSpent }
            label to v
        }
    }
    val dailyIssued = remember(users, selectedCustomerTxs, last7Days) {
        val txSumByDay = selectedCustomerTxs.filter { it.amount > 0L }.groupBy {
            it.createdAt?.toDate()?.let(dayKeyFmt::format).orEmpty()
        }.mapValues { (_, list) -> list.sumOf { it.amount } }
        last7Days.map { (key, label) ->
            val userEarn = users.filter { it.dailyCoinsDate == key }.sumOf { it.dailyCoinsEarned }
            label to maxOf(userEarn, txSumByDay[key] ?: 0L)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "20. Coin Economy Analytics",
                    style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                )
                Button(
                    onClick = {
                        val csv = CsvExportHelper.buildTransfersAndLedgerCsv(
                            transfers = transfers,
                            purchases = purchaseRequests,
                            transactions = selectedCustomerTxs
                        )
                        CsvExportHelper.shareTextReport(context, "Deer Scents Coin Economy Export (CSV)", csv)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.testTag("admin_export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV")
                }
            }
        }

        // Key Liability & Volume KPIs
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer),
                border = BorderStroke(1.dp, LuxuryGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Total Coins in Circulation (Outstanding Liability)",
                        style = MaterialTheme.typography.labelLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "${formatNumber(totalInCirculation)} Coins",
                        style = MaterialTheme.typography.headlineMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Ref. Store-Credit Liability: ${formatPkr(liabilityPkr)} • New Wallets (7d): $newWallets7d / ${users.size} total",
                        style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiMiniTile("Issued", formatNumber(totalIssued), EmeraldSuccess, Modifier.weight(1f))
                KpiMiniTile("Spent", formatNumber(totalSpent), WarmAmber, Modifier.weight(1f))
                KpiMiniTile("Transferred", formatNumber(totalTransferred), ElectricBlue, Modifier.weight(1f))
                KpiMiniTile("Bought", formatNumber(totalBought), RoyalBlue, Modifier.weight(1f))
            }
        }

        item { CoinMetricBarChart("Coins Issued / Day (7d)", dailyIssued, EmeraldSuccess) }
        item { CoinMetricBarChart("Coins Spent / Day (7d)", dailySpent, WarmAmber) }
        item { CoinMetricBarChart("Coins Transferred / Day (7d)", dailyTransfers, ElectricBlue) }
        item { CoinMetricBarChart("Coins Bought / Day (7d)", dailyBought, RoyalBlue) }

        item {
            Text(
                "Top Coin Holders (${topHolders.size})",
                style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
            )
        }
        itemsIndexed(topHolders, key = { _, u -> u.userId }) { idx, u ->
            Surface(
                onClick = { onInspectCustomerLedger(u.userId) },
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, SoftBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "#${idx + 1} ${u.displayName.ifBlank { u.deerId() }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "${u.deerId()} • ${u.vipLevel} • ${if (u.walletFrozen) "FROZEN" else "Active"}",
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                    Text(
                        "${formatNumber(u.effectiveTotalCoins())} Coins",
                        style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(color = accent, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun CoinMetricBarChart(
    title: String,
    points: List<Pair<String, Long>>,
    barColor: Color
) {
    val maxVal = (points.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                Text("Peak: ${formatNumber(points.maxOfOrNull { it.second } ?: 0L)}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count.toFloat()
                val barWidth = slotWidth * 0.56f
                val maxBarH = size.height - 10f
                points.forEachIndexed { idx, (_, value) ->
                    val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = maxOf(6f, maxBarH * ratio)
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = if (value > 0L) barColor else Color(0xFFE5E7EB),
                        topLeft = Offset(left, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                points.forEach { (label, _) ->
                    Text(label, style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                }
            }
        }
    }
}
