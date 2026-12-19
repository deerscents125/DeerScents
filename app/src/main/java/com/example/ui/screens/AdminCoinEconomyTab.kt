package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.UserProfile
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.util.formatNumber
import com.example.util.formatPkr

@Composable
fun AdminCoinEconomyTab(
    appSettings: AppSettings,
    users: List<UserProfile>,
    coinPackages: List<CoinPackage>,
    purchaseRequests: List<CoinPurchaseRequest>,
    onSaveAppSettings: (AppSettings) -> Unit,
    onAdjustCustomerCoinsByType: (uid: String, coinType: String, delta: Long, reason: String) -> Unit,
    onSetUserGovernance: (uid: String, frozen: Boolean, restricted: Boolean, reason: String) -> Unit,
    onUpsertCoinPackage: (id: String?, title: String, pricePkr: Long, coinsAmount: Long, bonus: Long, badge: String, sort: Long, active: Boolean) -> Unit,
    onDeleteCoinPackage: (String) -> Unit,
    onProcessPurchaseRequest: (requestId: String, approve: Boolean, providerRef: String, note: String) -> Unit
) {
    var earningOn by remember(appSettings.coinEarningEnabled) { mutableStateOf(appSettings.coinEarningEnabled) }
    var buyingOn by remember(appSettings.coinBuyingEnabled) { mutableStateOf(appSettings.coinBuyingEnabled) }
    var transfersOn by remember(appSettings.coinTransfersEnabled) { mutableStateOf(appSettings.coinTransfersEnabled) }
    var purchasedTransferOn by remember(appSettings.allowPurchasedCoinTransfers) { mutableStateOf(appSettings.allowPurchasedCoinTransfers) }
    var rewardTransferOn by remember(appSettings.allowRewardCoinTransfers) { mutableStateOf(appSettings.allowRewardCoinTransfers) }
    var redemptionOn by remember(appSettings.coinRedemptionEnabled) { mutableStateOf(appSettings.coinRedemptionEnabled) }
    var jazzCashApproved by remember(appSettings.jazzCashMerchantApproved) { mutableStateOf(appSettings.jazzCashMerchantApproved) }
    var easypaisaApproved by remember(appSettings.easypaisaMerchantApproved) { mutableStateOf(appSettings.easypaisaMerchantApproved) }
    var serverVerifierReady by remember(appSettings.serverPaymentVerifierConfigured) { mutableStateOf(appSettings.serverPaymentVerifierConfigured) }

    var dailyLoginText by remember(appSettings.dailyLoginRewardCoins) { mutableStateOf(appSettings.dailyLoginRewardCoins.toString()) }
    var dailyStreakText by remember(appSettings.dailyStreakBonusCoins) { mutableStateOf(appSettings.dailyStreakBonusCoins.toString()) }
    var challengeText by remember(appSettings.challengeWinRewardCoins) { mutableStateOf(appSettings.challengeWinRewardCoins.toString()) }
    var weeklyText by remember(appSettings.weeklyCompetitionRewardCoins) { mutableStateOf(appSettings.weeklyCompetitionRewardCoins.toString()) }
    var purchaseBonusText by remember(appSettings.perfumePurchaseRewardCoins) { mutableStateOf(appSettings.perfumePurchaseRewardCoins.toString()) }
    var referralText by remember(appSettings.referralRewardCoins) { mutableStateOf(appSettings.referralRewardCoins.toString()) }
    var referralGamesText by remember(appSettings.referralGamesRequired) { mutableStateOf(appSettings.referralGamesRequired.toString()) }
    var dailyCapText by remember(appSettings.dailyCoinCap) { mutableStateOf(appSettings.dailyCoinCap.toString()) }
    var coinValueText by remember(appSettings.coinValuePkr) { mutableStateOf(appSettings.coinValuePkr.toString()) }
    var multiplierText by remember(appSettings.coinEarnMultiplier) { mutableStateOf(appSettings.coinEarnMultiplier.toString()) }
    var weeklyDoubleOn by remember(appSettings.weeklyDoubleCoinsActive) { mutableStateOf(appSettings.weeklyDoubleCoinsActive) }
    var specialTitle by remember(appSettings.specialEventTitle) { mutableStateOf(appSettings.specialEventTitle) }
    var specialCoinsText by remember(appSettings.specialEventRewardCoins) { mutableStateOf(appSettings.specialEventRewardCoins.toString()) }
    var specialActive by remember(appSettings.specialEventActive) { mutableStateOf(appSettings.specialEventActive) }

    var manualPaymentsOn by remember(appSettings.manualPaymentsEnabled) { mutableStateOf(appSettings.manualPaymentsEnabled) }
    var easypaisaNum by remember(appSettings.easypaisaNumber) { mutableStateOf(appSettings.easypaisaNumber) }
    var jazzCashNum by remember(appSettings.jazzCashNumber) { mutableStateOf(appSettings.jazzCashNumber) }
    var paymentName by remember(appSettings.paymentAccountName) { mutableStateOf(appSettings.paymentAccountName) }

    var selectedUid by remember { mutableStateOf(users.firstOrNull()?.userId) }
    val activeUser = users.firstOrNull { it.userId == selectedUid } ?: users.firstOrNull()
    var adjustCoinType by remember { mutableStateOf("REWARD") }
    var adjustDeltaText by remember { mutableStateOf("") }
    var adjustReason by remember { mutableStateOf("") }
    var govReason by remember { mutableStateOf("") }

    var showPackageDialog by remember { mutableStateOf(false) }
    var editingPkg by remember { mutableStateOf<CoinPackage?>(null) }
    var verifyTarget by remember { mutableStateOf<CoinPurchaseRequest?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "17. Master Control & DEER COIN Economy",
                style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
            )
        }

        // Master Control Switches
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Super Admin Master Control Switches", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    SwitchRow("Coin Earning (Games & Promos)", earningOn) { earningOn = it }
                    SwitchRow("Coin Buying (Coin Shop)", buyingOn) { buyingOn = it }
                    SwitchRow("User-to-User Transfers (Global)", transfersOn) { transfersOn = it }
                    SwitchRow("Allow Purchased Coin Transfers", purchasedTransferOn) { purchasedTransferOn = it }
                    SwitchRow("Allow Reward Coin Transfers", rewardTransferOn) { rewardTransferOn = it }
                    SwitchRow("Coin Redemption (Shop & Gifts)", redemptionOn) { redemptionOn = it }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cash Withdrawal (Locked OFF)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = CrimsonError))
                            Text("Disabled until legal approval & regulated payment partner.", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                        }
                        Switch(checked = false, onCheckedChange = {}, enabled = false, modifier = Modifier.testTag("admin_cash_withdrawal_switch"))
                    }
                    SwitchRow("Manual EasyPaisa / JazzCash Payments", manualPaymentsOn) { manualPaymentsOn = it }
                    SwitchRow("JazzCash Merchant Approved", jazzCashApproved) { jazzCashApproved = it }
                    SwitchRow("Easypaisa Merchant Approved", easypaisaApproved) { easypaisaApproved = it }
                    SwitchRow("Trusted Server Payment Verifier Active", serverVerifierReady) { serverVerifierReady = it }
                    OutlinedTextField(value = easypaisaNum, onValueChange = { easypaisaNum = it }, label = { Text("EasyPaisa Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jazzCashNum, onValueChange = { jazzCashNum = it }, label = { Text("JazzCash Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = paymentName, onValueChange = { paymentName = it }, label = { Text("Payment Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    coinEarningEnabled = earningOn,
                                    coinBuyingEnabled = buyingOn,
                                    coinTransfersEnabled = transfersOn,
                                    allowPurchasedCoinTransfers = purchasedTransferOn,
                                    allowRewardCoinTransfers = rewardTransferOn,
                                    coinRedemptionEnabled = redemptionOn,
                                    cashWithdrawalEnabled = false,
                                    manualPaymentsEnabled = manualPaymentsOn,
                                    easypaisaNumber = easypaisaNum.trim(),
                                    jazzCashNumber = jazzCashNum.trim(),
                                    paymentAccountName = paymentName.trim().ifBlank { "DEER SCENTS" },
                                    jazzCashMerchantApproved = jazzCashApproved,
                                    easypaisaMerchantApproved = easypaisaApproved,
                                    serverPaymentVerifierConfigured = serverVerifierReady
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth().testTag("save_master_controls_button")
                    ) { Text("Save Master Control Switches") }
                }
            }
        }

        // Reward Rates & Daily Limits
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reward Rates & Daily Limits", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(dailyLoginText, { dailyLoginText = it }, "Daily Login", Modifier.weight(1f))
                        NumField(dailyStreakText, { dailyStreakText = it }, "Streak Bonus", Modifier.weight(1f))
                        NumField(challengeText, { challengeText = it }, "Challenge Win", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(weeklyText, { weeklyText = it }, "Weekly Comp", Modifier.weight(1f))
                        NumField(purchaseBonusText, { purchaseBonusText = it }, "Perfume Order", Modifier.weight(1f))
                        NumField(dailyCapText, { dailyCapText = it }, "Daily Game Cap", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(referralText, { referralText = it }, "Referral Coins", Modifier.weight(1f))
                        NumField(referralGamesText, { referralGamesText = it }, "Ref Games Req", Modifier.weight(1f))
                        NumField(coinValueText, { coinValueText = it }, "1 Coin = PKR", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = multiplierText, onValueChange = { multiplierText = it }, label = { Text("Earn Multiplier") }, singleLine = true, modifier = Modifier.weight(1f))
                        NumField(specialCoinsText, { specialCoinsText = it }, "Event Coins", Modifier.weight(1f))
                    }
                    OutlinedTextField(value = specialTitle, onValueChange = { specialTitle = it }, label = { Text("Special Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SwitchRow("Weekly Double-Coin Event Active", weeklyDoubleOn) { weeklyDoubleOn = it }
                    SwitchRow("Special Event Active", specialActive) { specialActive = it }
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    dailyLoginRewardCoins = (dailyLoginText.toLongOrNull() ?: 5L).coerceIn(0L, 500L),
                                    dailyStreakBonusCoins = (dailyStreakText.toLongOrNull() ?: 5L).coerceIn(0L, 500L),
                                    challengeWinRewardCoins = (challengeText.toLongOrNull() ?: 10L).coerceIn(0L, 500L),
                                    weeklyCompetitionRewardCoins = (weeklyText.toLongOrNull() ?: 50L).coerceIn(0L, 1000L),
                                    perfumePurchaseRewardCoins = (purchaseBonusText.toLongOrNull() ?: 25L).coerceIn(0L, 1000L),
                                    referralRewardCoins = (referralText.toLongOrNull() ?: 30L).coerceIn(0L, 500L),
                                    referralGamesRequired = (referralGamesText.toLongOrNull() ?: 3L).coerceIn(1L, 50L),
                                    dailyCoinCap = (dailyCapText.toLongOrNull() ?: 250L).coerceIn(10L, 5000L),
                                    coinValuePkr = (coinValueText.toLongOrNull() ?: 1L).coerceIn(1L, 100L),
                                    coinEarnMultiplier = (multiplierText.toDoubleOrNull() ?: 1.0).coerceIn(1.0, 5.0),
                                    weeklyDoubleCoinsActive = weeklyDoubleOn,
                                    specialEventTitle = specialTitle.trim(),
                                    specialEventRewardCoins = (specialCoinsText.toLongOrNull() ?: 20L).coerceIn(0L, 1000L),
                                    specialEventActive = specialActive
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Reward Configuration") }
                }
            }
        }

        // Typed Wallet Adjustment & Freeze/Restrict Controls
        if (activeUser != null) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Typed Coin Adjustment & Wallet Governance", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(users, key = { it.userId }) { u ->
                                FilterChip(
                                    selected = u.userId == activeUser.userId,
                                    onClick = { selectedUid = u.userId },
                                    label = { Text("${u.displayName} (${u.effectiveTotalCoins()})") }
                                )
                            }
                        }
                        Text(
                            text = "Purchased: ${formatNumber(activeUser.effectivePurchasedCoins())} • Reward: ${formatNumber(activeUser.effectiveRewardCoins())} • Tier: ${activeUser.vipLevel}",
                            style = MaterialTheme.typography.bodySmall.copy(color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("REWARD", "PURCHASED").forEach { ct ->
                                FilterChip(selected = adjustCoinType == ct, onClick = { adjustCoinType = ct }, label = { Text(ct) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = adjustDeltaText,
                                onValueChange = { adjustDeltaText = it.filter { c -> c.isDigit() || c == '-' } },
                                label = { Text("Delta (+/-)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = adjustReason,
                                onValueChange = { adjustReason = it },
                                label = { Text("Audit Reason*") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                        Button(
                            onClick = {
                                val delta = adjustDeltaText.toLongOrNull() ?: 0L
                                if (delta != 0L) {
                                    onAdjustCustomerCoinsByType(activeUser.userId, adjustCoinType, delta, adjustReason)
                                    adjustDeltaText = ""; adjustReason = ""
                                }
                            },
                            enabled = (adjustDeltaText.toLongOrNull() ?: 0L) != 0L && adjustReason.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Credit / Debit $adjustCoinType Coins") }

                        OutlinedTextField(value = govReason, onValueChange = { govReason = it }, label = { Text("Freeze / Restriction Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSetUserGovernance(activeUser.userId, !activeUser.walletFrozen, activeUser.accountRestricted, govReason) },
                                border = BorderStroke(1.dp, if (activeUser.walletFrozen) EmeraldSuccess else CrimsonError),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (activeUser.walletFrozen) "Unfreeze Wallet" else "Freeze Wallet", color = if (activeUser.walletFrozen) EmeraldSuccess else CrimsonError)
                            }
                            OutlinedButton(
                                onClick = { onSetUserGovernance(activeUser.userId, activeUser.walletFrozen, !activeUser.accountRestricted, govReason) },
                                border = BorderStroke(1.dp, if (activeUser.accountRestricted) EmeraldSuccess else WarmAmber),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (activeUser.accountRestricted) "Lift Restriction" else "Restrict Account", color = if (activeUser.accountRestricted) EmeraldSuccess else WarmAmber)
                            }
                        }
                    }
                }
            }
        }

        // Coin Packages & Purchase Requests
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Coin Packages (${coinPackages.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                Button(onClick = { editingPkg = null; showPackageDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("+ Add Package")
                }
            }
        }
        items(coinPackages, key = { it.id }) { pkg ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${pkg.title} (${if (pkg.active) "Active" else "Paused"})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${formatPkr(pkg.pricePkr)} -> ${formatNumber(pkg.coinsAmount)} + ${pkg.bonusCoins} bonus", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    }
                    TextButton(onClick = { editingPkg = pkg; showPackageDialog = true }) { Text("Edit") }
                    IconButton(onClick = { onDeleteCoinPackage(pkg.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete package", tint = CrimsonError)
                    }
                }
            }
        }

        item {
            Text("Purchase Verification Queue (${purchaseRequests.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        items(purchaseRequests, key = { it.id }) { req ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${req.userName} • ${req.provider}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue))
                    }
                    Text("${req.packageTitle}: ${formatPkr(req.amountPkr)} -> ${formatNumber(req.coinsRequested)} Coins", style = MaterialTheme.typography.bodySmall)
                    if (req.senderPhone.isNotBlank()) {
                        Text("Sender: ${req.senderPhone} • Ref: ${req.providerReference ?: "Screenshot"}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                    }
                    if (req.status == "pending_manual_approval" || req.status == "pending_server_verification") {
                        Button(onClick = { verifyTarget = req }, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                            Text("Review Payment / Approve")
                        }
                    }
                }
            }
        }
    }

    if (showPackageDialog) {
        var title by remember(editingPkg) { mutableStateOf(editingPkg?.title ?: "") }
        var priceText by remember(editingPkg) { mutableStateOf(editingPkg?.pricePkr?.toString() ?: "100") }
        var coinsText by remember(editingPkg) { mutableStateOf(editingPkg?.coinsAmount?.toString() ?: "100") }
        var bonusText by remember(editingPkg) { mutableStateOf(editingPkg?.bonusCoins?.toString() ?: "0") }
        var badge by remember(editingPkg) { mutableStateOf(editingPkg?.badgeText ?: "") }
        var active by remember(editingPkg) { mutableStateOf(editingPkg?.active ?: true) }
        AlertDialog(
            onDismissRequest = { showPackageDialog = false },
            title = { Text(if (editingPkg == null) "Create Coin Package" else "Edit Coin Package") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Package Title*") }, singleLine = true)
                    NumField(priceText, { priceText = it }, "Price (PKR)*", Modifier.fillMaxWidth())
                    NumField(coinsText, { coinsText = it }, "Base Coins*", Modifier.fillMaxWidth())
                    NumField(bonusText, { bonusText = it }, "Bonus Coins", Modifier.fillMaxWidth())
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge Label") }, singleLine = true)
                    SwitchRow("Package Active", active) { active = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertCoinPackage(
                            editingPkg?.id, title,
                            priceText.toLongOrNull() ?: 100L,
                            coinsText.toLongOrNull() ?: 100L,
                            bonusText.toLongOrNull() ?: 0L,
                            badge,
                            editingPkg?.sortOrder ?: (coinPackages.size + 1L),
                            active
                        )
                        showPackageDialog = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPackageDialog = false }) { Text("Cancel") } }
        )
    }

    verifyTarget?.let { req ->
        var providerRef by remember(req.id) { mutableStateOf(req.providerReference.orEmpty()) }
        var note by remember(req.id) { mutableStateOf("") }
        val proofBitmap = remember(req.screenshotDataUrl) {
            req.screenshotDataUrl?.substringAfter("base64,", "")?.takeIf { it.isNotEmpty() }?.let { b64 ->
                runCatching {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
        }
        AlertDialog(
            onDismissRequest = { verifyTarget = null },
            title = { Text("Review ${req.provider} Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${req.userName} • ${formatPkr(req.amountPkr)} -> ${req.coinsRequested} Purchased Coins", style = MaterialTheme.typography.bodySmall)
                    if (req.senderPhone.isNotBlank()) Text("Sender Phone: ${req.senderPhone}", style = MaterialTheme.typography.labelSmall)
                    proofBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = "Customer payment screenshot",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        )
                    }
                    OutlinedTextField(value = providerRef, onValueChange = { providerRef = it }, label = { Text("Transaction Ref ID (optional if screenshot verified)") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Admin Verification Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProcessPurchaseRequest(req.id, true, providerRef.ifBlank { "MANUAL_APPROVED" }, note)
                        verifyTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) { Text("Approve & Credit") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onProcessPurchaseRequest(req.id, false, providerRef, note.ifBlank { "Rejected by Admin" }); verifyTarget = null }) {
                        Text("Reject", color = CrimsonError)
                    }
                    TextButton(onClick = { verifyTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NumField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
