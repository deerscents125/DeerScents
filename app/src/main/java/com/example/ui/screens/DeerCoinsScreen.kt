package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DiscountCoupon
import com.example.data.model.GameStat
import com.example.data.model.GiftRedemption
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Order
import com.example.data.model.PaymentProviderId
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.TransferReceipt
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.data.model.WalletDispute
import com.example.ui.components.AnimatedCoinBalanceText
import com.example.ui.components.ClosedLoopTermsSheet
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsAllPerfumesCornerRibbon
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.GoldParticleBurstOverlay
import com.example.ui.components.WalletEmptyState
import com.example.ui.components.WalletSkeletonLoader
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WALLET_TABS = listOf("History", "Earn", "Buy", "Redeem", "Transfer")
private val HISTORY_FILTERS = listOf("All", "Earned", "Spent", "Sent", "Received", "Bought")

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
    leaderboard: List<LeaderboardEntry> = emptyList(),
    onEnsureWalletSynced: (UserProfile?) -> Unit = {},
    onVerifyPin: (String) -> Boolean = { false },
    onCreatePin: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(IllegalStateException("Not wired"))) },
    onSendTransferReceipt: (WalletDirectoryEntry, String, Long, String, (Result<TransferReceipt>) -> Unit) -> Unit = { r, ct, a, n, cb ->
        onSendTransfer(r, ct, a, n) { res ->
            cb(res.map { id ->
                TransferReceipt(
                    transferId = id,
                    senderName = profile?.displayName ?: "You",
                    senderDeerId = profile?.deerId() ?: DeerCoinEconomyDefaults.buildReferralCode(currentUserId),
                    recipientName = r.displayName,
                    recipientDeerId = r.referralCode,
                    coinType = ct,
                    grossAmount = a,
                    feeAmount = 0L,
                    feePercent = 0L,
                    netReceived = a,
                    remainingBalance = (profile?.effectiveTotalCoins() ?: a) - a,
                    note = n
                )
            })
        }
    },
    onSubmitManualPurchase: (CoinPackage, PaymentProviderId, String, String, String, String?, (Result<String>) -> Unit) -> Unit = { _, _, _, _, _, _, cb ->
        cb(Result.failure(IllegalStateException("Manual purchase not wired")))
    },
    onClaimTwoSidedReferral: (() -> Unit) -> Unit = {},
    celebrationTrigger: Int = 0,
    celebrationLabel: String? = null,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(profile?.userId, profile?.displayName, profile?.vipLevel) {
        onEnsureWalletSynced(profile)
    }

    val totalCoins = profile?.effectiveTotalCoins() ?: 0L
    val purchasedCoins = profile?.effectivePurchasedCoins() ?: 0L
    val rewardCoins = profile?.effectiveRewardCoins() ?: 0L
    val lifetimeEarned = profile?.totalCoinsEarned ?: totalCoins
    val coinRate = appSettings.coinValuePkr.coerceIn(1L, 100L)
    val levelInfo = remember(lifetimeEarned, appSettings) {
        DeerCoinEconomyDefaults.resolveLevelInfo(lifetimeEarned, appSettings)
    }
    val levelProgress by animateFloatAsState(
        targetValue = levelInfo.progressToNext(lifetimeEarned),
        animationSpec = tween(durationMillis = 700),
        label = "level_progress"
    )
    val giftThreshold = appSettings.giftCoinThreshold.coerceAtLeast(5000L)
    val giftPerfumeId = appSettings.giftPerfumeId
    val giftPerfumeName = appSettings.giftPerfumeName ?: "Admin-Selected Luxury Perfume"
    val featuredGames = ArcadeGameId.entries.filter { it.isFeaturedInArcade }
    val deliveredOrders = remember(orders) { orders.filter { it.status == "delivered" } }

    // Today's Earned / Spent computed from ledger
    val todayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayStr = remember { todayFmt.format(Date()) }
    val (todayEarned, todaySpent) = remember(transactions, todayStr) {
        var e = 0L
        var s = 0L
        transactions.forEach { tx ->
            val d = tx.createdAt?.toDate()
            if (d != null && todayFmt.format(d) == todayStr) {
                if (tx.amount > 0L) e += tx.amount else s += -tx.amount
            }
        }
        e to s
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var historyFilter by remember { mutableStateOf("All") }
    var historySearch by remember { mutableStateOf("") }
    var showReceiveSheet by remember { mutableStateOf(false) }
    var showSendSheet by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }
    var manualBuyPkg by remember { mutableStateOf<CoinPackage?>(null) }
    var showClaimDialog by remember { mutableStateOf(false) }

    val filteredTransactions = remember(transactions, historyFilter, historySearch) {
        val q = historySearch.trim().lowercase(Locale.US)
        transactions.filter { tx ->
            val matchesFilter = when (historyFilter) {
                "Earned" -> tx.txType == "EARN" || (tx.txType == "ADMIN_ADJUST" && tx.amount > 0L)
                "Spent" -> tx.txType == "REDEEM" || (tx.txType == "ADMIN_ADJUST" && tx.amount < 0L)
                "Sent" -> tx.txType == "TRANSFER_OUT"
                "Received" -> tx.txType == "TRANSFER_IN"
                "Bought" -> tx.txType == "PURCHASE"
                else -> true
            }
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase(Locale.US).contains(q) ||
                tx.txType.lowercase(Locale.US).contains(q) ||
                (tx.referenceId?.lowercase(Locale.US)?.contains(q) == true)
            matchesFilter && matchesSearch
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianBlack)) {
        if (isLoading && profile == null) {
            WalletSkeletonLoader()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Luxury Obsidian / Sapphire / Gold Wallet Hero
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianBlack, RoyalBlue.copy(alpha = 0.72f), ObsidianBlack)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DeerCoinIcon(size = 42.dp, contentDescription = "Deer Coin")
                                Column {
                                    Text(
                                        text = "DEER COIN WALLET",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = LuxuryGoldBright,
                                            letterSpacing = 1.4.sp
                                        )
                                    )
                                    Text(
                                        text = "ID: ${profile?.deerId() ?: DeerCoinEconomyDefaults.buildReferralCode(currentUserId)}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PureWhite.copy(alpha = 0.78f)
                                        )
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(levelInfo.badgeColorHex).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Color(levelInfo.badgeColorHex))
                            ) {
                                Text(
                                    text = "${levelInfo.name.uppercase()} LEVEL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = LuxuryGoldBright,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Balance & Ref Value
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            AnimatedCoinBalanceText(coins = totalCoins)
                            Text(
                                text = "Store Credit Ref: ${formatPkr(totalCoins * coinRate)} • 1 Coin = $coinRate PKR discount",
                                style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright.copy(alpha = 0.86f))
                            )
                        }

                        // Level Progress Bar + Perks
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = levelInfo.perkSummary,
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                                    )
                                    Text(
                                        text = if (levelInfo.nextLevelName != null && levelInfo.nextThreshold != null) {
                                            "${formatNumber(lifetimeEarned)} / ${formatNumber(levelInfo.nextThreshold)} → ${levelInfo.nextLevelName}"
                                        } else {
                                            "MAX TIER"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.72f))
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { levelProgress },
                                    color = LuxuryGold,
                                    trackColor = ObsidianSurface,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }

                        // Today's Earned / Spent + Split Balances
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricMiniCard(
                                icon = Icons.Filled.TrendingUp,
                                label = "Today Earned",
                                value = "+${formatNumber(todayEarned)}",
                                accent = EmeraldSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            MetricMiniCard(
                                icon = Icons.Filled.TrendingDown,
                                label = "Today Spent",
                                value = "-${formatNumber(todaySpent)}",
                                accent = WarmAmberColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SplitBalancePill(
                                label = "Purchased",
                                value = purchasedCoins,
                                subtitle = "Top-Up Credit",
                                accent = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            SplitBalancePill(
                                label = "Reward",
                                value = rewardCoins,
                                subtitle = "Games & Promos",
                                accent = LuxuryGold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 4 Primary Action Buttons: Send, Receive, Buy Coins, Redeem
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WalletActionTile(
                                icon = Icons.AutoMirrored.Filled.Send,
                                label = "Send",
                                accent = LuxuryGoldBright,
                                tag = "wallet_action_send",
                                onClick = { showSendSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            WalletActionTile(
                                icon = Icons.Filled.QrCode2,
                                label = "Receive",
                                accent = ElectricCyan,
                                tag = "wallet_action_receive",
                                onClick = { showReceiveSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            WalletActionTile(
                                icon = Icons.Filled.ShoppingBag,
                                label = "Buy Coins",
                                accent = EmeraldSuccess,
                                tag = "wallet_action_buy",
                                onClick = { selectedTab = 2 },
                                modifier = Modifier.weight(1f)
                            )
                            WalletActionTile(
                                icon = Icons.Filled.CardGiftcard,
                                label = "Redeem",
                                accent = LuxuryGold,
                                tag = "wallet_action_redeem",
                                onClick = { selectedTab = 3 },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Closed-Loop Disclaimer Banner (Urdu + English friendly)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable { showTermsSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = "Terms", tint = LuxuryGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Closed-loop store credit only • NO cash value • Cannot be withdrawn. Tap for Terms.",
                                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, lineHeight = 16.sp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (profile?.walletFrozen == true || profile?.accountRestricted == true) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonError.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, CrimsonError),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (profile.walletFrozen) {
                                            "Wallet Frozen by Admin${profile.restrictionReason?.let { ": $it" } ?: ""}"
                                        } else {
                                            "Account Restricted${profile.restrictionReason?.let { ": $it" } ?: ""}"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Navigation Tabs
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
                                        color = if (selectedTab == idx) LuxuryGold else PureWhite.copy(alpha = 0.72f),
                                        fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.testTag("wallet_tab_${label.lowercase()}")
                            )
                        }
                    }
                }

                // Tab Content
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (selectedTab) {
                            0 -> {
                                Text(
                                    text = "Transaction History (${filteredTransactions.size})",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = CormorantGaramondFamily,
                                        fontSize = 22.sp,
                                        color = LuxuryGoldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                OutlinedTextField(
                                    value = historySearch,
                                    onValueChange = { historySearch = it },
                                    placeholder = { Text("Search title, type, reference...") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = LuxuryGold) },
                                    singleLine = true,
                                    colors = darkGoldFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("wallet_history_search")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HISTORY_FILTERS.forEach { f ->
                                        FilterChip(
                                            selected = historyFilter == f,
                                            onClick = { historyFilter = f },
                                            label = { Text(f) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = LuxuryGold,
                                                selectedLabelColor = RoyalBlueDeep,
                                                labelColor = PureWhite.copy(alpha = 0.85f)
                                            ),
                                            modifier = Modifier.testTag("wallet_filter_${f.lowercase()}")
                                        )
                                    }
                                }
                                if (filteredTransactions.isEmpty()) {
                                    WalletEmptyState(
                                        icon = Icons.Filled.ReceiptLong,
                                        title = "No matching transactions",
                                        subtitle = "Claim your Daily Login bonus, play an Arcade game, or send/receive Deer Coins to populate your immutable ledger.",
                                        actionLabel = "Play & Earn",
                                        onAction = onNavigateGames
                                    )
                                }
                            }
                            1 -> WalletEarnTab(
                                profile = profile,
                                appSettings = appSettings,
                                claimedRewardKeys = claimedRewardKeys,
                                deliveredOrders = deliveredOrders,
                                gameStats = gameStats,
                                featuredGames = featuredGames,
                                leaderboard = leaderboard,
                                onClaimPromotionalReward = onClaimPromotionalReward,
                                onClaimReferralCode = onClaimReferralCode,
                                onClaimTwoSidedReferral = onClaimTwoSidedReferral,
                                onLaunchGame = onLaunchGame,
                                onNotify = onNotify
                            )
                            2 -> WalletBuyTab(
                                appSettings = appSettings,
                                packages = coinPackages,
                                purchaseRequests = purchaseRequests,
                                walletFrozen = profile?.walletFrozen == true || profile?.accountRestricted == true,
                                onSubmitPurchaseIntent = onSubmitPurchaseIntent,
                                onOpenManualBuy = { manualBuyPkg = it }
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
                            4 -> WalletTransferTab(
                                currentUserId = currentUserId,
                                profile = profile,
                                appSettings = appSettings,
                                transfers = transfers,
                                disputes = disputes,
                                onLookupRecipient = onLookupRecipient,
                                onSendTransfer = onSendTransfer,
                                onSubmitDispute = onSubmitDispute,
                                onOpenReceiveSheet = { showReceiveSheet = true },
                                onOpenSendSheet = { showSendSheet = true },
                                onNotify = onNotify
                            )
                        }
                    }
                }

                // Immutable Transaction Rows
                if (selectedTab == 0 && filteredTransactions.isNotEmpty()) {
                    items(filteredTransactions, key = { it.id }) { tx ->
                        val isPositive = tx.amount >= 0L
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.24f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background((if (isPositive) EmeraldSuccess else CrimsonError).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPositive) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                        contentDescription = null,
                                        tint = if (isPositive) EmeraldSuccess else CrimsonError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${tx.txType.replace("_", " ")} • ${tx.coinType} • COMPLETED",
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright.copy(alpha = 0.85f))
                                    )
                                    Text(
                                        text = formatTimestamp(tx.createdAt),
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.6f))
                                    )
                                }
                                Text(
                                    text = if (isPositive) "+${tx.amount}" else "${tx.amount}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (isPositive) EmeraldSuccess else CrimsonError,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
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
        }

        GoldParticleBurstOverlay(
            triggerKey = celebrationTrigger,
            label = celebrationLabel
        )
    }

    if (showReceiveSheet) {
        ReceiveCoinsSheet(
            currentUserId = currentUserId,
            profile = profile,
            onDismiss = { showReceiveSheet = false },
            onNotify = onNotify
        )
    }

    if (showSendSheet) {
        SendCoinsSheet(
            profile = profile,
            appSettings = appSettings,
            onLookupRecipient = onLookupRecipient,
            onVerifyPin = onVerifyPin,
            onCreatePin = onCreatePin,
            onSendTransfer = onSendTransferReceipt,
            onDismiss = { showSendSheet = false },
            onNotify = onNotify
        )
    }

    manualBuyPkg?.let { pkg ->
        ManualBuyCoinSheet(
            pkg = pkg,
            appSettings = appSettings,
            onSubmitManualPurchase = onSubmitManualPurchase,
            onDismiss = { manualBuyPkg = null },
            onNotify = onNotify
        )
    }

    if (showTermsSheet) {
        ClosedLoopTermsSheet(onDismiss = { showTermsSheet = false })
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

private val WarmAmberColor = Color(0xFFF59E0B)

@Composable
private fun WalletActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.height(74.dp).testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBlack.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.68f)))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun SplitBalancePill(
    label: String,
    value: Long,
    subtitle: String,
    accent: Color,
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
            Text(
                text = "${formatNumber(value)} Coins",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.62f)))
        }
    }
}
