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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DefaultPaymentVerificationGateway
import com.example.data.model.GameStat
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Order
import com.example.data.model.PaymentProviderId
import com.example.data.model.UserProfile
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
import com.example.util.todayDateKey
import java.util.Calendar
import java.util.Locale

private fun currentWeekClaimKey(): String {
    val cal = Calendar.getInstance(Locale.US)
    return "weekly_comp_${cal.get(Calendar.YEAR)}_W${cal.get(Calendar.WEEK_OF_YEAR)}"
}

@Composable
fun WalletEarnTab(
    profile: UserProfile?,
    appSettings: AppSettings,
    claimedRewardKeys: Set<String>,
    deliveredOrders: List<Order>,
    gameStats: List<GameStat>,
    featuredGames: List<ArcadeGameId>,
    onClaimPromotionalReward: (claimType: String, referenceId: String?) -> Unit,
    onClaimReferralCode: (code: String, onDone: () -> Unit) -> Unit,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onNotify: (String) -> Unit,
    leaderboard: List<LeaderboardEntry> = emptyList(),
    onClaimTwoSidedReferral: (() -> Unit) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val today = todayDateKey()
    val weekKey = remember { currentWeekClaimKey() }
    val statsMap = remember(gameStats) { gameStats.associateBy { it.gameId } }
    val walletBlocked = profile?.walletFrozen == true || profile?.accountRestricted == true || !appSettings.coinEarningEnabled
    val myCode = profile?.referralCode?.takeIf { it.isNotBlank() }
        ?: DeerCoinEconomyDefaults.buildReferralCode(profile?.userId ?: "")
    var referralInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        if (!appSettings.coinEarningEnabled) {
            WalletStatusBanner(
                text = "Promotional coin earning is currently paused by Super Admin.",
                accent = WarmAmber
            )
        }

        // Promotional Notice (Never represent promo coins as cash)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Promotional Reward Coins are virtual loyalty credits (1 Coin = ${appSettings.coinValuePkr} PKR reference discount in DEER SCENTS) and are not guaranteed cash.",
                style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright),
                modifier = Modifier.padding(12.dp)
            )
        }

        // Daily Streak & Weekly Double-Coin Event Highlights
        if (appSettings.weeklyDoubleCoinsActive || appSettings.coinEarnMultiplier > 1.0) {
            WalletStatusBanner(
                text = "WEEKLY EVENT ACTIVE • ${if (appSettings.weeklyDoubleCoinsActive) "2x Double Coins" else "${appSettings.coinEarnMultiplier}x Multiplier"} live across featured rewards!",
                accent = ElectricCyan
            )
        }

        val streakDays = profile?.dailyStreakCount ?: 0L
        PromoEarnCard(
            icon = Icons.Filled.EventAvailable,
            title = if (streakDays > 0L) "Daily Login Bonus • Day $streakDays Streak" else "Daily Login Bonus",
            subtitle = "+${appSettings.dailyLoginRewardCoins} Coins/day (+${appSettings.dailyStreakBonusCoins} streak bonus starting Day 2)",
            claimed = "daily_login_$today" in claimedRewardKeys,
            enabled = !walletBlocked && appSettings.dailyLoginRewardCoins > 0L,
            buttonLabel = "Claim +${appSettings.dailyLoginRewardCoins} Coins",
            tag = "claim_daily_login_button",
            onClick = { onClaimPromotionalReward("DAILY_LOGIN", null) }
        )

        val playedAny = (profile?.gamesPlayed ?: 0L) > 0L
        PromoEarnCard(
            icon = Icons.Filled.EmojiEvents,
            title = "Challenge Victory Bonus",
            subtitle = if (playedAny) "+${appSettings.challengeWinRewardCoins} Coins for clearing daily arcade challenges"
            else "Complete 1 arcade round today to unlock (+${appSettings.challengeWinRewardCoins} Coins)",
            claimed = "challenge_$today" in claimedRewardKeys,
            enabled = !walletBlocked && playedAny && appSettings.challengeWinRewardCoins > 0L,
            buttonLabel = if (playedAny) "Claim +${appSettings.challengeWinRewardCoins} Coins" else "Play 1 Game First",
            tag = "claim_challenge_button",
            onClick = { onClaimPromotionalReward("CHALLENGE", null) }
        )

        val eligibleWeekly = (profile?.gamesPlayed ?: 0L) >= 3L
        PromoEarnCard(
            icon = Icons.Filled.Stars,
            title = "Weekly Competition Reward",
            subtitle = if (eligibleWeekly) "+${appSettings.weeklyCompetitionRewardCoins} Coins for weekly arcade competitors"
            else "Play at least 3 arcade games to qualify (+${appSettings.weeklyCompetitionRewardCoins} Coins)",
            claimed = weekKey in claimedRewardKeys,
            enabled = !walletBlocked && eligibleWeekly && appSettings.weeklyCompetitionRewardCoins > 0L,
            buttonLabel = if (eligibleWeekly) "Claim +${appSettings.weeklyCompetitionRewardCoins} Coins" else "Play 3 Games First",
            tag = "claim_weekly_comp_button",
            onClick = { onClaimPromotionalReward("WEEKLY_COMP", null) }
        )

        if (appSettings.specialEventActive) {
            PromoEarnCard(
                icon = Icons.Filled.Celebration,
                title = appSettings.specialEventTitle.ifBlank { "Special DEER SCENTS Event" },
                subtitle = "Limited-time promotional reward (+${appSettings.specialEventRewardCoins} Coins)",
                claimed = "special_event_$today" in claimedRewardKeys,
                enabled = !walletBlocked && appSettings.specialEventRewardCoins > 0L,
                buttonLabel = "Claim Event +${appSettings.specialEventRewardCoins} Coins",
                tag = "claim_special_event_button",
                onClick = { onClaimPromotionalReward("SPECIAL_EVENT", null) }
            )
        }

        // Delivered Perfume Purchases Reward
        val claimableOrder = deliveredOrders.firstOrNull { "purchase_bonus_${it.id}" !in claimedRewardKeys }
        PromoEarnCard(
            icon = Icons.Filled.ShoppingBag,
            title = "Perfume Purchase Bonus",
            subtitle = if (claimableOrder != null) {
                "Delivered Order #${claimableOrder.id.takeLast(6).uppercase()} qualifies for +${appSettings.perfumePurchaseRewardCoins} Coins"
            } else {
                "Earn +${appSettings.perfumePurchaseRewardCoins} Promotional Coins after any order is delivered"
            },
            claimed = deliveredOrders.isNotEmpty() && claimableOrder == null,
            enabled = !walletBlocked && claimableOrder != null && appSettings.perfumePurchaseRewardCoins > 0L,
            buttonLabel = if (claimableOrder != null) "Claim +${appSettings.perfumePurchaseRewardCoins} Order Bonus" else "Delivered Order Required",
            tag = "claim_purchase_bonus_button",
            onClick = { claimableOrder?.let { onClaimPromotionalReward("PURCHASE_BONUS", it.id) } }
        )

        // Referral Rewards Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = LuxuryGold)
                    Text(
                        text = "Referral Rewards (+${appSettings.referralRewardCoins} Coins)",
                        style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Your Referral & Receive Code", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.7f)))
                            Text(myCode, style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(myCode))
                            onNotify("Copied code $myCode")
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy referral code", tint = LuxuryGold)
                        }
                    }
                }
                if (profile?.referralClaimed == true) {
                    val reqGames = appSettings.referralGamesRequired.coerceAtLeast(1L)
                    val curGames = profile.gamesPlayed
                    Text(
                        text = "Referral welcome reward claimed! Progress for friend's +${appSettings.referralRewardCoins} bonus: $curGames / $reqGames games.",
                        style = MaterialTheme.typography.bodySmall.copy(color = EmeraldSuccess)
                    )
                    if (!profile.referralRewardPaidToReferrer && !profile.referredByUid.isNullOrBlank()) {
                        Button(
                            onClick = { onClaimTwoSidedReferral {} },
                            enabled = !walletBlocked && curGames >= reqGames,
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                            modifier = Modifier.fillMaxWidth().testTag("claim_two_sided_referral_button")
                        ) {
                            Text(
                                text = if (curGames >= reqGames) "Send +${appSettings.referralRewardCoins} Bonus to Friend" else "Play ${reqGames - curGames} More Game(s)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (profile.referralRewardPaidToReferrer) {
                        Text("Friend's milestone bonus delivered!", style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright))
                    }
                } else {
                    OutlinedTextField(
                        value = referralInput,
                        onValueChange = { referralInput = it.uppercase(Locale.US) },
                        label = { Text("Enter Friend's Deer ID (e.g. DS-ABC123)") },
                        singleLine = true,
                        colors = darkGoldFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("referral_code_input")
                    )
                    Button(
                        onClick = { onClaimReferralCode(referralInput) { referralInput = "" } },
                        enabled = !walletBlocked && referralInput.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        modifier = Modifier.fillMaxWidth().testTag("claim_referral_button")
                    ) {
                        Text("Claim +${appSettings.referralRewardCoins} Referral Coins", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Monthly Leaderboard Preview
        if (leaderboard.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = LuxuryGold)
                        Text("Monthly Leaderboard (Top 5)", style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                    }
                    leaderboard.take(5).forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}  ${entry.displayName.ifBlank { "Champion" }}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (idx == 0) LuxuryGoldBright else PureWhite,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                            Text(
                                text = "${formatNumber(entry.totalScore)} pts • ${entry.gamesPlayed} games",
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                            )
                        }
                    }
                }
            }
        }

        // Arcade Stage Progress List (existing 12 games preserved)
        Text(
            text = "Arcade Games — Stage Coin Progress",
            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(top = 4.dp)
        )
        featuredGames.forEach { game ->
            val stat = statsMap[game.id]
            val cleared = stat?.completedStages ?: 0L
            val doneToday = stat?.dailyMissionCompletedDate == today
            Surface(
                onClick = { onLaunchGame(game) },
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, if (doneToday) LuxuryGold else PureWhite.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (cleared > 0L) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (cleared > 0L) EmeraldSuccess else LuxuryGold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(game.title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                        Text(
                            text = "Unique Stages: $cleared / ${game.totalStages} • Earned: ${stat?.totalCoinsFromGame ?: 0L} Coins",
                            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f))
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DeerCoinIcon(size = 16.dp, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("+1/Stage", style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
fun WalletBuyTab(
    appSettings: AppSettings,
    packages: List<CoinPackage>,
    purchaseRequests: List<CoinPurchaseRequest>,
    walletFrozen: Boolean,
    onSubmitPurchaseIntent: (CoinPackage, PaymentProviderId) -> Unit,
    onOpenManualBuy: (CoinPackage) -> Unit = {}
) {
    var selectedProvider by remember { mutableStateOf(PaymentProviderId.EASYPAISA) }
    val availability = remember(selectedProvider, appSettings) {
        DefaultPaymentVerificationGateway.checkAvailability(selectedProvider, appSettings)
    }
    val canBuyManual = appSettings.coinBuyingEnabled && appSettings.manualPaymentsEnabled && !walletFrozen

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Payment Confirmation Info Card (Spark Plan Manual Flow + Play Billing Roadmap)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, if (canBuyManual || availability.serverVerifierReady) EmeraldSuccess else WarmAmber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = LuxuryGold)
                    Text(
                        text = "Buy Deer Coins • Store Credit Packs",
                        style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = if (canBuyManual) {
                        "Manual EasyPaisa / JazzCash confirmation is active: send payment, attach screenshot or Txn ID, and Admin approves to credit your wallet."
                    } else {
                        "Coin purchases are currently paused by Admin."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f))
                )
                Text(
                    text = "Closed-loop store credit only (NO cash value). Google Play Billing will replace manual payment review later.",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PaymentProviderId.entries.forEach { provider ->
                        val active = selectedProvider == provider
                        OutlinedButton(
                            onClick = { selectedProvider = provider },
                            border = BorderStroke(1.dp, if (active) LuxuryGold else PureWhite.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) LuxuryGold.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (active) LuxuryGoldBright else PureWhite
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(provider.displayName, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        val activePackages = packages.filter { it.active }.sortedBy { it.sortOrder }
        activePackages.forEach { pkg ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        DeerCoinIcon(size = 40.dp, contentDescription = null)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(pkg.title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            Text(
                                text = "${formatNumber(pkg.coinsAmount + pkg.bonusCoins)} Deer Coins",
                                style = MaterialTheme.typography.bodyMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                            )
                            if (pkg.badgeText.isNotBlank()) {
                                Surface(color = LuxuryGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = pkg.badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (canBuyManual) onOpenManualBuy(pkg)
                            else if (availability.serverVerifierReady) onSubmitPurchaseIntent(pkg, selectedProvider)
                        },
                        enabled = (canBuyManual || availability.serverVerifierReady) && !walletFrozen,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LuxuryGold,
                            contentColor = RoyalBlueDeep,
                            disabledContainerColor = PureWhite.copy(alpha = 0.1f),
                            disabledContentColor = PureWhite.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("buy_pkg_${pkg.id}")
                    ) {
                        if (!canBuyManual && !availability.serverVerifierReady) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paused")
                        } else {
                            Text(formatPkr(pkg.pricePkr), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (purchaseRequests.isNotEmpty()) {
            Text(
                text = "Purchase Verification Requests (${purchaseRequests.size})",
                style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
            )
            purchaseRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${req.packageTitle} (${req.provider})", style = MaterialTheme.typography.titleSmall.copy(color = PureWhite))
                            Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold))
                        }
                        Text("${formatPkr(req.amountPkr)} -> ${formatNumber(req.coinsRequested)} Coins • ${formatTimestamp(req.createdAt)}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f)))
                        Text(req.verificationNote, style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoEarnCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    claimed: Boolean,
    enabled: Boolean,
    buttonLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, if (claimed) EmeraldSuccess.copy(alpha = 0.5f) else LuxuryGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = if (claimed) EmeraldSuccess else LuxuryGold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.74f)))
                }
            }
            Button(
                onClick = onClick,
                enabled = !claimed && enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuxuryGold,
                    contentColor = RoyalBlueDeep,
                    disabledContainerColor = PureWhite.copy(alpha = 0.1f),
                    disabledContentColor = if (claimed) EmeraldSuccess else PureWhite.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth().testTag(tag)
            ) {
                Text(if (claimed) "Claimed" else buttonLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun WalletStatusBanner(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
fun darkGoldFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LuxuryGold,
    unfocusedBorderColor = PureWhite.copy(alpha = 0.3f),
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    focusedLabelColor = LuxuryGold,
    unfocusedLabelColor = PureWhite.copy(alpha = 0.7f),
    cursorColor = LuxuryGold
)
