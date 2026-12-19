package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.DiscountCoupon
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.util.formatNumber
import com.example.util.formatPkr

@Composable
fun AdminRewardsVipTab(
    appSettings: AppSettings,
    rewardCatalog: List<RewardCatalogItem>,
    discountCoupons: List<DiscountCoupon>,
    rewardRedemptions: List<RewardRedemption>,
    onSaveAppSettings: (AppSettings) -> Unit,
    onUpsertRewardItem: (id: String?, title: String, desc: String, type: String, cost: Long, discountPkr: Long, vip: String, stock: Long, active: Boolean) -> Unit,
    onUpsertCoupon: (id: String?, code: String, title: String, discountPkr: Long, discountPct: Long, minOrder: Long, maxUses: Long, active: Boolean) -> Unit,
    onUpdateRewardRedemptionStatus: (id: String, status: String) -> Unit
) {
    var silverText by remember(appSettings.vipSilverThreshold) { mutableStateOf(appSettings.vipSilverThreshold.toString()) }
    var goldText by remember(appSettings.vipGoldThreshold) { mutableStateOf(appSettings.vipGoldThreshold.toString()) }
    var platinumText by remember(appSettings.vipPlatinumThreshold) { mutableStateOf(appSettings.vipPlatinumThreshold.toString()) }
    var royalText by remember(appSettings.vipRoyalThreshold) { mutableStateOf(appSettings.vipRoyalThreshold.toString()) }
    var imperialText by remember(appSettings.vipImperialThreshold) { mutableStateOf(appSettings.vipImperialThreshold.toString()) }

    var showRewardDialog by remember { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<RewardCatalogItem?>(null) }
    var showCouponDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("19. Rewards Catalog, Coupons & VIP Tiers", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }

        // VIP Tiers Configuration
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Loyalty Level Lifetime Earned Thresholds", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = silverText,
                            onValueChange = { silverText = it.filter { c -> c.isDigit() } },
                            label = { Text("Silver") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goldText,
                            onValueChange = { goldText = it.filter { c -> c.isDigit() } },
                            label = { Text("Gold") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = royalText,
                            onValueChange = { royalText = it.filter { c -> c.isDigit() } },
                            label = { Text("Royal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = imperialText,
                            onValueChange = { imperialText = it.filter { c -> c.isDigit() } },
                            label = { Text("Imperial") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = platinumText,
                            onValueChange = { platinumText = it.filter { c -> c.isDigit() } },
                            label = { Text("Legacy Plat.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    vipSilverThreshold = (silverText.toLongOrNull() ?: 500L).coerceAtLeast(100L),
                                    vipGoldThreshold = (goldText.toLongOrNull() ?: 2000L).coerceAtLeast(200L),
                                    vipPlatinumThreshold = (platinumText.toLongOrNull() ?: 5000L).coerceAtLeast(500L),
                                    vipRoyalThreshold = (royalText.toLongOrNull() ?: 10000L).coerceAtLeast(1000L),
                                    vipImperialThreshold = (imperialText.toLongOrNull() ?: 25000L).coerceAtLeast(2000L)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Level Thresholds") }
                }
            }
        }

        // Perfume Rewards Catalog
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Perfume Rewards (${rewardCatalog.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                Button(onClick = { editingReward = null; showRewardDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("+ Add Reward")
                }
            }
        }
        items(rewardCatalog, key = { it.id }) { r ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${r.title} (${if (r.active) "Active" else "Paused"})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${r.rewardType} • ${formatNumber(r.coinsCost)} Coins • VIP ${r.minVipLevel}+ • Stock ${r.stockCount}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    }
                    TextButton(onClick = { editingReward = r; showRewardDialog = true }) { Text("Edit") }
                }
            }
        }

        // Discount Coupons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Discount Coupons (${discountCoupons.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                Button(onClick = { showCouponDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                    Text("+ Create Coupon")
                }
            }
        }
        items(discountCoupons, key = { it.id }) { c ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${c.code} — ${c.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("${formatPkr(c.discountPkr)} / ${c.discountPercent}% off • Min ${formatPkr(c.minOrderPkr)} • Uses ${c.usedCount}/${c.maxUses}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                }
            }
        }

        // Reward Redemption Fulfillment Queue
        item {
            Text("Voucher & Reward Claims (${rewardRedemptions.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        items(rewardRedemptions, key = { it.id }) { rr ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${rr.userName} • ${rr.rewardTitle} (${rr.voucherCode})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("pending", "approved", "fulfilled", "rejected")) { st ->
                            FilterChip(selected = rr.status == st, onClick = { onUpdateRewardRedemptionStatus(rr.id, st) }, label = { Text(st) })
                        }
                    }
                }
            }
        }
    }

    if (showRewardDialog) {
        var title by remember(editingReward) { mutableStateOf(editingReward?.title ?: "") }
        var desc by remember(editingReward) { mutableStateOf(editingReward?.description ?: "") }
        var type by remember(editingReward) { mutableStateOf(editingReward?.rewardType ?: "PERFUME_DISCOUNT") }
        var costText by remember(editingReward) { mutableStateOf(editingReward?.coinsCost?.toString() ?: "250") }
        var discountText by remember(editingReward) { mutableStateOf(editingReward?.discountPkr?.toString() ?: "250") }
        var vip by remember(editingReward) { mutableStateOf(editingReward?.minVipLevel ?: "Bronze") }
        var stockText by remember(editingReward) { mutableStateOf(editingReward?.stockCount?.toString() ?: "100") }
        var active by remember(editingReward) { mutableStateOf(editingReward?.active ?: true) }
        AlertDialog(
            onDismissRequest = { showRewardDialog = false },
            title = { Text(if (editingReward == null) "Add Perfume Reward" else "Edit Reward") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title*") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("PERFUME_DISCOUNT", "FREE_DELIVERY", "SPECIAL_PERFUME_GIFT", "SHOPPING_VOUCHER", "VIP_REWARD")) { rt ->
                            FilterChip(selected = type == rt, onClick = { type = rt }, label = { Text(rt) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = costText, onValueChange = { costText = it.filter { c -> c.isDigit() } }, label = { Text("Coins Cost") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = stockText, onValueChange = { stockText = it.filter { c -> c.isDigit() } }, label = { Text("Stock") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = discountText, onValueChange = { discountText = it.filter { c -> c.isDigit() } }, label = { Text("Discount Value PKR") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Bronze", "Silver", "Gold", "Royal", "Imperial")) { tier ->
                            FilterChip(selected = vip == tier, onClick = { vip = tier }, label = { Text(tier) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Reward Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertRewardItem(
                            editingReward?.id, title, desc, type,
                            costText.toLongOrNull() ?: 250L,
                            discountText.toLongOrNull() ?: 0L,
                            vip,
                            stockText.toLongOrNull() ?: 100L,
                            active
                        )
                        showRewardDialog = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) { Text("Save Reward") }
            },
            dismissButton = { TextButton(onClick = { showRewardDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCouponDialog) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var discountPkr by remember { mutableStateOf("200") }
        var discountPct by remember { mutableStateOf("0") }
        var minOrder by remember { mutableStateOf("1000") }
        var maxUses by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showCouponDialog = false },
            title = { Text("Create DEER SCENTS Discount Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Coupon Code*") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Coupon Title*") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = discountPkr, onValueChange = { discountPkr = it.filter { c -> c.isDigit() } }, label = { Text("PKR Off") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = discountPct, onValueChange = { discountPct = it.filter { c -> c.isDigit() } }, label = { Text("% Off") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter { c -> c.isDigit() } }, label = { Text("Min Order PKR") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxUses, onValueChange = { maxUses = it.filter { c -> c.isDigit() } }, label = { Text("Max Uses") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertCoupon(
                            null, code, title,
                            discountPkr.toLongOrNull() ?: 0L,
                            discountPct.toLongOrNull() ?: 0L,
                            minOrder.toLongOrNull() ?: 0L,
                            maxUses.toLongOrNull() ?: 100L,
                            true
                        )
                        showCouponDialog = false
                    },
                    enabled = code.trim().length >= 3 && title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) { Text("Publish Coupon") }
            },
            dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
        )
    }
}
