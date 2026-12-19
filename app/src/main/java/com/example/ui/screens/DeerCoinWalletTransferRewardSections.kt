package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransfer
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DiscountCoupon
import com.example.data.model.GiftRedemption
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.data.model.WalletDispute
import com.example.ui.components.DeerCoinIcon
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.WarmAmber
import com.example.util.formatNumber
import com.example.util.formatPkr
import com.example.util.formatTimestamp

@Composable
fun WalletTransferTab(
    currentUserId: String,
    profile: UserProfile?,
    appSettings: AppSettings,
    transfers: List<CoinTransfer>,
    disputes: List<WalletDispute>,
    onLookupRecipient: (String, (Result<WalletDirectoryEntry>) -> Unit) -> Unit,
    onSendTransfer: (recipient: WalletDirectoryEntry, coinType: String, amount: Long, note: String, onDone: (Result<String>) -> Unit) -> Unit,
    onSubmitDispute: (transfer: CoinTransfer, reason: String, onDone: () -> Unit) -> Unit,
    onNotify: (String) -> Unit,
    onOpenReceiveSheet: (() -> Unit)? = null,
    onOpenSendSheet: (() -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    val myCode = profile?.referralCode?.takeIf { it.isNotBlank() }
        ?: DeerCoinEconomyDefaults.buildReferralCode(currentUserId)
    val transfersEnabled = appSettings.coinTransfersEnabled &&
        (appSettings.allowPurchasedCoinTransfers || appSettings.allowRewardCoinTransfers)
    val walletBlocked = profile?.walletFrozen == true || profile?.accountRestricted == true

    var queryText by remember { mutableStateOf("") }
    var foundRecipient by remember { mutableStateOf<WalletDirectoryEntry?>(null) }
    var lookupError by remember { mutableStateOf<String?>(null) }
    var selectedCoinType by remember(appSettings) {
        mutableStateOf(if (appSettings.allowPurchasedCoinTransfers) "PURCHASED" else "REWARD")
    }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var disputeTarget by remember { mutableStateOf<CoinTransfer?>(null) }
    var disputeReason by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Receive Coins Identity Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Receive DEER COINS", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                Text("Share your User ID or Referral Code with verified DEER SCENTS members:", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianBlack, border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Receive Code: $myCode", style = MaterialTheme.typography.labelLarge.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                            Text("UID: $currentUserId", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.65f)), maxLines = 1)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(myCode))
                            onNotify("Copied Receive Code $myCode")
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy receive code", tint = LuxuryGold)
                        }
                    }
                }
            }
        }

        if (onOpenReceiveSheet != null || onOpenSendSheet != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                onOpenSendSheet?.let { openSend ->
                    Button(
                        onClick = openSend,
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send (PIN/QR)", fontWeight = FontWeight.Bold)
                    }
                }
                onOpenReceiveSheet?.let { openRecv ->
                    OutlinedButton(
                        onClick = openRecv,
                        border = BorderStroke(1.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("My QR Code", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Legal Coin-Type Transfer Gating Banner
        if (!transfersEnabled) {
            WalletStatusBanner(
                text = "User-to-user coin transfers are currently paused by Admin.",
                accent = WarmAmber
            )
        } else {
            WalletStatusBanner(
                text = "Limits: Min ${appSettings.minTransferCoins} • Max ${appSettings.maxSingleTransferCoins}/tx • Daily ${appSettings.dailyTransferLimitCoins} • ${appSettings.maxTransfersPerDay}/day • Fee ${appSettings.transferFeePercent}%.",
                accent = ElectricCyan
            )
        }

        // Send Coins Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Send DEER COINS", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = queryText,
                        onValueChange = { queryText = it; lookupError = null },
                        label = { Text("Recipient UID or Code (DS-...)") },
                        singleLine = true,
                        colors = darkGoldFieldColors(),
                        modifier = Modifier.weight(1f).testTag("transfer_search_input")
                    )
                    Button(
                        onClick = {
                            onLookupRecipient(queryText) { res ->
                                res.onSuccess { foundRecipient = it; lookupError = null }
                                    .onFailure { foundRecipient = null; lookupError = it.message }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        modifier = Modifier.height(52.dp).testTag("transfer_lookup_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search member")
                    }
                }
                if (!lookupError.isNullOrBlank()) {
                    Text(lookupError ?: "", style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError))
                }
                foundRecipient?.let { rec ->
                    Surface(shape = RoundedCornerShape(10.dp), color = ObsidianBlack, border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Verified Recipient: ${rec.displayName}", style = MaterialTheme.typography.labelLarge.copy(color = EmeraldSuccess, fontWeight = FontWeight.Bold))
                            Text("Code: ${rec.referralCode} • Tier: ${rec.vipLevel}", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (appSettings.allowPurchasedCoinTransfers) {
                        FilterChip(
                            selected = selectedCoinType == "PURCHASED",
                            onClick = { selectedCoinType = "PURCHASED" },
                            label = { Text("Purchased (${profile?.effectivePurchasedCoins() ?: 0L})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = RoyalBlueDeep)
                        )
                    }
                    if (appSettings.allowRewardCoinTransfers) {
                        FilterChip(
                            selected = selectedCoinType == "REWARD",
                            onClick = { selectedCoinType = "REWARD" },
                            label = { Text("Reward (${profile?.effectiveRewardCoins() ?: 0L})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = RoyalBlueDeep)
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Coins to Send") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = darkGoldFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(120) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = darkGoldFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val parsedAmt = amountText.toLongOrNull() ?: 0L
                val canSend = transfersEnabled && !walletBlocked && foundRecipient != null && parsedAmt >= 1L
                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = canSend,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuxuryGold,
                        contentColor = RoyalBlueDeep,
                        disabledContainerColor = PureWhite.copy(alpha = 0.1f),
                        disabledContentColor = PureWhite.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("transfer_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Review & Send Coins", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Transfer History & Disputes
        Text("Transfer History (${transfers.size})", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
        if (transfers.isEmpty()) {
            Text("No user-to-user coin transfers yet.", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.65f)))
        } else {
            transfers.forEach { tr ->
                val outgoing = tr.senderUid == currentUserId
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface, border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.15f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (outgoing) "To ${tr.recipientName}" else "From ${tr.senderName}",
                                style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${if (outgoing) "-" else "+"}${tr.amount} ${tr.coinType}",
                                style = MaterialTheme.typography.titleSmall.copy(color = if (outgoing) CrimsonError else EmeraldSuccess, fontWeight = FontWeight.Bold)
                            )
                        }
                        if (tr.note.isNotBlank()) Text("Note: ${tr.note}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${tr.status.uppercase()} • Dispute: ${tr.disputeStatus} • ${formatTimestamp(tr.createdAt)}", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.65f)))
                            if (tr.disputeStatus == "none") {
                                TextButton(onClick = { disputeTarget = tr; disputeReason = "" }) {
                                    Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Dispute", color = WarmAmber, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (disputes.isNotEmpty()) {
            Text("My Transfer Disputes (${disputes.size})", style = MaterialTheme.typography.titleSmall.copy(color = WarmAmber, fontWeight = FontWeight.Bold))
            disputes.forEach { d ->
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface, border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${d.amount} ${d.coinType} Coins • ${d.status.uppercase()}", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                        Text(d.reason, style = MaterialTheme.typography.bodySmall.copy(color = PureWhite))
                        if (d.adminResolutionNote.isNotBlank()) Text("Admin Note: ${d.adminResolutionNote}", style = MaterialTheme.typography.labelSmall.copy(color = EmeraldSuccess))
                    }
                }
            }
        }
    }

    if (showConfirmDialog && foundRecipient != null) {
        val rec = foundRecipient!!
        val amt = amountText.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Deer Coin Transfer") },
            text = { Text("Send $amt $selectedCoinType Deer Coins to ${rec.displayName} (${rec.referralCode})? This atomic transfer is recorded on the immutable ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        onSendTransfer(rec, selectedCoinType, amt, noteText) { res ->
                            if (res.isSuccess) {
                                amountText = ""
                                noteText = ""
                            }
                        }
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep)
                ) { Text("Confirm Transfer") }
            },
            dismissButton = { TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") } }
        )
    }

    disputeTarget?.let { tr ->
        AlertDialog(
            onDismissRequest = { disputeTarget = null },
            title = { Text("Report Transfer Dispute") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transfer ${tr.amount} ${tr.coinType} Coins • ${tr.recipientName}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = disputeReason, onValueChange = { disputeReason = it }, label = { Text("Describe issue (min 5 chars)*") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitDispute(tr, disputeReason) { disputeTarget = null; disputeReason = "" }
                    },
                    enabled = disputeReason.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Submit Dispute") }
            },
            dismissButton = { TextButton(onClick = { disputeTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun WalletRewardsTab(
    profile: UserProfile?,
    appSettings: AppSettings,
    rewardCatalog: List<RewardCatalogItem>,
    discountCoupons: List<DiscountCoupon>,
    rewardRedemptions: List<RewardRedemption>,
    giftRedemptions: List<GiftRedemption>,
    onRedeemCatalogReward: (RewardCatalogItem, String) -> Unit,
    onOpenGiftClaimDialog: () -> Unit
) {
    val rewardCoins = profile?.effectiveRewardCoins() ?: 0L
    val giftEligible = profile?.eligibleGiftCoins ?: 0L
    val giftThreshold = appSettings.giftCoinThreshold.coerceAtLeast(5000L)
    val giftPerfumeId = appSettings.giftPerfumeId
    val giftPerfumeName = appSettings.giftPerfumeName ?: "Admin-Selected Luxury Perfume"
    val canClaimGift = appSettings.coinRedemptionEnabled &&
        profile?.walletFrozen != true &&
        giftEligible >= giftThreshold &&
        rewardCoins >= giftThreshold &&
        !giftPerfumeId.isNullOrBlank()

    var pendingPhysicalReward by remember { mutableStateOf<RewardCatalogItem?>(null) }
    var shippingInput by remember(profile?.shippingAddress) { mutableStateOf(profile?.shippingAddress ?: "") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // MEGA DEER CHAMPION Achievement Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.5.dp, LuxuryGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(26.dp))
                    Text("MEGA DEER CHAMPION", style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                }
                Text(
                    text = "${formatNumber(giftEligible)} / ${formatNumber(giftThreshold)} Qualifying Game Reward Coins",
                    style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                )
                LinearProgressIndicator(
                    progress = { (giftEligible.toFloat() / giftThreshold.toFloat()).coerceIn(0f, 1f) },
                    color = LuxuryGold,
                    trackColor = ObsidianBlack,
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text("Featured Gift: $giftPerfumeName", style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold))
                Text(
                    text = "Only verified game reward coins count toward Mega Deer Champion — purchased coins are strictly excluded. Subject to published competition rules and stock availability.",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.74f))
                )
                Button(
                    onClick = onOpenGiftClaimDialog,
                    enabled = canClaimGift,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuxuryGold,
                        contentColor = RoyalBlueDeep,
                        disabledContainerColor = PureWhite.copy(alpha = 0.1f),
                        disabledContentColor = PureWhite.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("claim_gift_perfume_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !appSettings.coinRedemptionEnabled -> "Redemptions Paused by Admin"
                            giftPerfumeId.isNullOrBlank() -> "Awaiting Admin Gift Perfume Selection"
                            canClaimGift -> "Claim Gift: $giftPerfumeName"
                            else -> "Need ${formatNumber((giftThreshold - giftEligible).coerceAtLeast(0L))} More Game Coins"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Redeemable Rewards Catalog (Promotional Reward Coins Only)
        Text("Redeem Promotional Coins", style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
        rewardCatalog.filter { it.active }.forEach { reward ->
            val canAfford = appSettings.coinRedemptionEnabled && profile?.walletFrozen != true && rewardCoins >= reward.coinsCost && reward.stockCount > 0L
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(reward.title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DeerCoinIcon(size = 16.dp, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("${formatNumber(reward.coinsCost)} Coins", style = MaterialTheme.typography.labelLarge.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                        }
                    }
                    Text(reward.description, style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                    Text("Tier: ${reward.minVipLevel}+ • Stock: ${reward.stockCount}", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                    Button(
                        onClick = {
                            if (reward.rewardType in listOf("SPECIAL_PERFUME_GIFT", "VIP_REWARD")) {
                                pendingPhysicalReward = reward
                            } else {
                                onRedeemCatalogReward(reward, profile?.shippingAddress ?: "")
                            }
                        },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Redeem (${formatNumber(reward.coinsCost)} Reward Coins)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (discountCoupons.any { it.active }) {
            Text("Active DEER SCENTS Coupons", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
            discountCoupons.filter { it.active }.forEach { coupon ->
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface, border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = EmeraldSuccess)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${coupon.code} — ${coupon.title}", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            val desc = buildString {
                                if (coupon.discountPkr > 0L) append("${formatPkr(coupon.discountPkr)} off")
                                if (coupon.discountPercent > 0L) append("${if (isNotEmpty()) " / " else ""}${coupon.discountPercent}% off")
                                if (coupon.minOrderPkr > 0L) append(" • Min Order ${formatPkr(coupon.minOrderPkr)}")
                            }
                            Text(desc, style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold))
                        }
                    }
                }
            }
        }

        if (rewardRedemptions.isNotEmpty() || giftRedemptions.isNotEmpty()) {
            Text("My Unlocked Vouchers & Gift Claims", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
            rewardRedemptions.forEach { r ->
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface, border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(r.rewardTitle, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite))
                            Text(r.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold))
                        }
                        Text("Voucher Code: ${r.voucherCode} • ${formatNumber(r.coinsSpent)} Coins", style = MaterialTheme.typography.labelMedium.copy(color = EmeraldSuccess, fontWeight = FontWeight.Bold))
                    }
                }
            }
            giftRedemptions.forEach { req ->
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface, border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.perfumeName, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            Text("${formatNumber(req.coinsSpent)} Coins • ${formatTimestamp(req.createdAt)}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.65f)))
                        }
                        Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Cash Withdrawal Section (Permanently Disabled Pending Legal & Regulated Payment Partner)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = PureWhite.copy(alpha = 0.55f))
                    Text("Cash Withdrawal", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Filled.Lock, contentDescription = "Disabled", tint = CrimsonError, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "DISABLED — Cash withdrawals remain unavailable until legal approval and an authorized regulated payment partner integration are completed. Promotional coins are not guaranteed cash.",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f))
                )
                Button(
                    onClick = {},
                    enabled = false,
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = PureWhite.copy(alpha = 0.08f), disabledContentColor = PureWhite.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("withdrawal_disabled_button")
                ) {
                    Text("Cash Withdrawal Unavailable")
                }
            }
        }
    }

    pendingPhysicalReward?.let { reward ->
        AlertDialog(
            onDismissRequest = { pendingPhysicalReward = null },
            title = { Text("Confirm Reward Delivery Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Redeem ${reward.coinsCost} Promotional Coins for ${reward.title}.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = shippingInput, onValueChange = { shippingInput = it }, label = { Text("Shipping Address*") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRedeemCatalogReward(reward, shippingInput)
                        pendingPhysicalReward = null
                    },
                    enabled = shippingInput.trim().length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueDeep)
                ) { Text("Confirm Redemption") }
            },
            dismissButton = { TextButton(onClick = { pendingPhysicalReward = null }) { Text("Cancel") } }
        )
    }
}
