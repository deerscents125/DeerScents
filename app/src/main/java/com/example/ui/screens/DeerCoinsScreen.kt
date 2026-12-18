package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer
import com.example.data.model.DiscountCoupon
import com.example.data.model.GameStat
import com.example.data.model.GiftRedemption
import com.example.data.model.Order
import com.example.data.model.PaymentProviderId
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.data.model.WalletDispute
import com.example.ui.components.DEER_SCENTS_ALL_PERFUME_SHOWCASE
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsAllPerfumesCornerRibbon
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsSideCornerPerfumeBadge
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.util.WhatsAppHelper
import com.example.util.formatNumber
import com.example.util.formatPkr
import com.example.util.formatTimestamp

private val WALLET_TABS = listOf("Earn", "Buy", "Transfer", "Rewards", "Ledger")

@Composable
fun DeerCoinsScreen(
    currentUserId: String,
    profile: UserProfile?,
    gameStats: List<GameStat>,
    transactions: List<CoinTransaction>,
    giftRedemptions: List<GiftRedemption>,
    orders: List<Order>,
    appSettings: AppSettings,
    coinPackages: List<CoinPackage>,
    rewardCatalog: List<RewardCatalogItem>,
    discountCoupons: List<DiscountCoupon>,
    claimedRewardKeys: Set<String>,
    purchaseRequests: List<CoinPurchaseRequest>,
    transfers: List<CoinTransfer>,
    rewardRedemptions: List<RewardRedemption>,
    disputes: List<WalletDispute>,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onNavigateGames: () -> Unit,
    onNavigateShop: () -> Unit,
    onOpenProduct: (String) -> Unit = {},
    onClaimPerfumeGift: (
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        perfumeId: String,
        perfumeName: String,
        coinsRequired: Long
    ) -> Unit,
    onClaimPromotionalReward: (claimType: String, referenceId: String?) -> Unit,
    onClaimReferralCode: (code: String, onDone: () -> Unit) -> Unit,
    onLookupRecipient: (String, (Result<WalletDirectoryEntry>) -> Unit) -> Unit,
    onSendTransfer: (WalletDirectoryEntry, String, Long, String, (Result<String>) -> Unit) -> Unit,
    onSubmitPurchaseIntent: (CoinPackage, PaymentProviderId) -> Unit,
    onRedeemCatalogReward: (RewardCatalogItem, String) -> Unit,
    onSubmitDispute: (CoinTransfer, String, () -> Unit) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalCoins = profile?.effectiveTotalCoins() ?: 0L
    val purchasedCoins = profile?.effectivePurchasedCoins() ?: 0L
    val rewardCoins = profile?.effectiveRewardCoins() ?: 0L
    val coinRate = appSettings.coinValuePkr.coerceIn(1L, 100L)
    val vipTier = profile?.vipLevel?.ifBlank { "Bronze" } ?: "Bronze"
    val giftThreshold = appSettings.giftCoinThreshold.coerceAtLeast(5000L)
    val giftPerfumeId = appSettings.giftPerfumeId
    val giftPerfumeName = appSettings.giftPerfumeName ?: "Admin-Selected Luxury Perfume"
    val featuredGames = ArcadeGameId.entries.filter { it.isFeaturedInArcade }
    val deliveredOrders = remember(orders) { orders.filter { it.status == "delivered" } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showClaimDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Black-and-Gold Deer Scents Wallet Hero
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(ObsidianBlack, ObsidianSurface, ObsidianBlack)))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        DeerCoinIcon(size = 56.dp, contentDescription = "DEER SCENTS Gold Deer Coin")
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "DEER COIN WALLET",
                                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
                                )
                                Surface(color = LuxuryGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "VIP $vipTier",
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${formatNumber(totalCoins)} Coins",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "1 Deer Coin = $coinRate PKR Ref • Checkout Value: ${formatPkr(totalCoins * coinRate)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright.copy(alpha = 0.85f))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DEER_SCENTS_ALL_PERFUME_SHOWCASE.take(2).forEach { entry ->
                            DeerScentsSideCornerPerfumeBadge(
                                entry = entry,
                                size = 34.dp,
                                showLabel = false,
                                onClick = { entry.productId?.let(onOpenProduct) }
                            )
                        }
                    }
                }

                // Split Balances: Purchased vs Promotional Reward Coins
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SplitBalancePill(
                        label = "Purchased Coins",
                        value = purchasedCoins,
                        subtitle = "Verified Top-Ups",
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    SplitBalancePill(
                        label = "Reward Coins",
                        value = rewardCoins,
                        subtitle = "Promo / Not Cash",
                        accent = LuxuryGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (profile?.walletFrozen == true || profile?.accountRestricted == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrimsonError.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, CrimsonError),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (profile.walletFrozen) {
                                    "Wallet Frozen by Super Admin${profile.restrictionReason?.let { ": $it" } ?: ""}"
                                } else {
                                    "Account Restricted${profile.restrictionReason?.let { ": $it" } ?: ""}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onNavigateGames,
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("coins_play_earn_button")
                    ) {
                        Text("Play & Earn", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onNavigateShop,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = LuxuryGoldBright),
                        border = BorderStroke(1.dp, LuxuryGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("coins_redeem_shop_button")
                    ) {
                        Text("Redeem in Shop", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Wallet Sub-Navigation Tabs
        item {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianSurface,
                contentColor = LuxuryGoldBright,
                edgePadding = 12.dp
            ) {
                WALLET_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                color = if (selectedTab == idx) LuxuryGold else PureWhite.copy(alpha = 0.7f),
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("wallet_tab_${label.lowercase()}")
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                when (selectedTab) {
                    0 -> WalletEarnTab(
                        profile = profile,
                        appSettings = appSettings,
                        claimedRewardKeys = claimedRewardKeys,
                        deliveredOrders = deliveredOrders,
                        gameStats = gameStats,
                        featuredGames = featuredGames,
                        onClaimPromotionalReward = onClaimPromotionalReward,
                        onClaimReferralCode = onClaimReferralCode,
                        onLaunchGame = onLaunchGame,
                        onNotify = onNotify
                    )
                    1 -> WalletBuyTab(
                        appSettings = appSettings,
                        packages = coinPackages,
                        purchaseRequests = purchaseRequests,
                        walletFrozen = profile?.walletFrozen == true || profile?.accountRestricted == true,
                        onSubmitPurchaseIntent = onSubmitPurchaseIntent
                    )
                    2 -> WalletTransferTab(
                        currentUserId = currentUserId,
                        profile = profile,
                        appSettings = appSettings,
                        transfers = transfers,
                        disputes = disputes,
                        onLookupRecipient = onLookupRecipient,
                        onSendTransfer = onSendTransfer,
                        onSubmitDispute = onSubmitDispute,
                        onNotify = onNotify
                    )
                    3 -> WalletRewardsTab(
                        profile = profile,
                        appSettings = appSettings,
                        rewardCatalog = rewardCatalog,
                        discountCoupons = discountCoupons,
                        rewardRedemptions = rewardRedemptions,
                        giftRedemptions = giftRedemptions,
                        onRedeemCatalogReward = onRedeemCatalogReward,
                        onOpenGiftClaimDialog = { showClaimDialog = true }
                    )
                    4 -> {
                        Text(
                            text = "Immutable DEER COIN Transaction Ledger (${transactions.size})",
                            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(6.dp))
                        if (transactions.isEmpty()) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DeerCoinIcon(size = 28.dp, contentDescription = null)
                                    Text(
                                        text = "Claim Daily Login or clear any Arcade stage to record your first ledger entry.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.78f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 4 && transactions.isNotEmpty()) {
            items(transactions, key = { it.id }) { tx ->
                val isEarn = tx.amount >= 0L
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeerCoinIcon(size = 28.dp, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite))
                            Text(
                                text = "${tx.txType} • ${tx.coinType} • ${formatTimestamp(tx.createdAt)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.65f))
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isEarn) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = if (isEarn) EmeraldSuccess else CrimsonError,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (tx.amount >= 0L) "+${tx.amount}" else "${tx.amount}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (isEarn) EmeraldSuccess else CrimsonError,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            DeerScentsAllPerfumesCornerRibbon(
                onSelectPerfume = onOpenProduct,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            DeerScentsFooter(onOpenSupport = { WhatsAppHelper.openSupport(context) })
        }
    }

    if (showClaimDialog && !giftPerfumeId.isNullOrBlank()) {
        var cName by remember { mutableStateOf(profile?.displayName ?: "") }
        var cPhone by remember { mutableStateOf(profile?.phone ?: "") }
        var cAddress by remember { mutableStateOf(profile?.shippingAddress ?: "") }
        AlertDialog(
            onDismissRequest = { showClaimDialog = false },
            title = { Text("Claim MEGA DEER CHAMPION Perfume") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Redeem ${formatNumber(giftThreshold)} Game Reward Coins for $giftPerfumeName.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Full Name*") }, singleLine = true)
                    OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text("Phone Number*") }, singleLine = true)
                    OutlinedTextField(value = cAddress, onValueChange = { cAddress = it }, label = { Text("Delivery Address*") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClaimPerfumeGift(cName, cPhone, cAddress, giftPerfumeId, giftPerfumeName, giftThreshold)
                        showClaimDialog = false
                    },
                    enabled = cName.trim().length >= 2 && cPhone.trim().length >= 6 && cAddress.trim().length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) { Text("Submit Gift Claim") }
            },
            dismissButton = { TextButton(onClick = { showClaimDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SplitBalancePill(
    label: String,
    value: Long,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = accent, fontWeight = FontWeight.Bold))
            Text("${formatNumber(value)} Coins", style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.62f)))
        }
    }
}
