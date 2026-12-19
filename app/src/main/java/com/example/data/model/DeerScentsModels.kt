package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val description: String = "",
    val category: String = "Signature",
    val bottleSize: String = "50ml",
    val sizeOptions: List<String> = listOf("50ml"),
    val fragranceNotes: List<String> = emptyList(),
    val pricePkr: Long? = null,
    val salePricePkr: Long? = null,
    val stockCount: Long? = null,
    val imageKey: String = "megamare",
    val imageUrl: String? = null,
    val imageUrls: List<String> = emptyList(),
    val featured: Boolean = false,
    val newArrival: Boolean = false,
    val bestSeller: Boolean = false,
    val archived: Boolean = false,
    val offerTag: String? = null,
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isOnSale(): Boolean {
        val reg = pricePkr ?: return false
        val sale = salePricePkr ?: return false
        return sale > 0L && reg > 0L && sale < reg
    }

    fun effectivePricePkr(): Long? {
        val sale = salePricePkr?.takeIf { it > 0L }
        val reg = pricePkr?.takeIf { it > 0L }
        return when {
            sale != null && reg != null && sale < reg -> sale
            reg != null -> reg
            sale != null -> sale
            else -> null
        }
    }

    fun discountPercent(): Int {
        if (!isOnSale()) return 0
        val reg = pricePkr ?: return 0
        val sale = salePricePkr ?: return 0
        return (((reg - sale) * 100.0) / reg).toInt().coerceIn(1, 99)
    }

    fun galleryUrls(): List<String> {
        val merged = buildList {
            imageUrls.filter { it.isNotBlank() }.forEach { add(it) }
            if (!imageUrl.isNullOrBlank() && imageUrl !in this) add(0, imageUrl)
        }
        return merged.distinct().take(10)
    }
}

@Keep
@IgnoreExtraProperties
data class ProductCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpecialOffer(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val promoCode: String? = null,
    val discountPercent: Long? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val shippingAddress: String? = null,
    val deerCoins: Long = 0L,
    val purchasedCoins: Long = 0L,
    val rewardCoins: Long = 0L,
    val totalCoinsEarned: Long = 0L,
    val totalPurchasedCoins: Long = 0L,
    val totalRedeemedCoins: Long = 0L,
    val eligibleGiftCoins: Long = 0L,
    val dailyCoinsEarned: Long = 0L,
    val dailyCoinsDate: String? = null,
    val gamesPlayed: Long = 0L,
    val totalPlaytimeSec: Long = 0L,
    val wishlistIds: List<String> = emptyList(),
    val lastDailyCheckIn: String? = null,
    val lastAwardedStageKey: String? = null,
    val lastWeeklyClaimKey: String? = null,
    val referralCode: String = "",
    val referredByUid: String? = null,
    val referralClaimed: Boolean = false,
    val walletFrozen: Boolean = false,
    val accountRestricted: Boolean = false,
    val restrictionReason: String? = null,
    val suspiciousFlag: Boolean = false,
    val suspiciousReason: String? = null,
    val vipLevel: String = "Bronze",
    val transfersSentToday: Long = 0L,
    val transfersAmountToday: Long = 0L,
    val transfersDate: String? = null,
    val megaDeerChampionUnlocked: Boolean = false,
    // Luxury Wallet v2 fields (all defaulted for safe migration)
    val dailyStreakCount: Long = 0L,
    val lastStreakDate: String? = null,
    val walletPinHash: String? = null,
    val walletPinSalt: String? = null,
    val referralRewardPaidToReferrer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePurchasedCoins(): Long = purchasedCoins.coerceAtLeast(0L)

    fun effectiveRewardCoins(): Long {
        return if (rewardCoins == 0L && purchasedCoins == 0L && deerCoins > 0L) {
            deerCoins
        } else {
            rewardCoins.coerceAtLeast(0L)
        }
    }

    fun effectiveTotalCoins(): Long {
        val split = effectivePurchasedCoins() + effectiveRewardCoins()
        return maxOf(deerCoins, split).coerceAtLeast(0L)
    }

    fun hasWalletPin(): Boolean = !walletPinHash.isNullOrBlank() && !walletPinSalt.isNullOrBlank()

    fun deerId(): String = referralCode.takeIf { it.isNotBlank() }
        ?: DeerCoinEconomyDefaults.buildReferralCode(userId)

    fun maskedEmail(): String = DeerCoinEconomyDefaults.maskEmail(email)
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val bottleSize: String = "50ml",
    val pricePkr: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "megamare",
    val imageUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameStat(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val highScore: Long = 0L,
    val unlockedStage: Long = 1L,
    val completedStages: Long = 0L,
    val playsCount: Long = 0L,
    val totalPlaytimeSec: Long = 0L,
    val dailyMissionCompletedDate: String? = null,
    val totalCoinsFromGame: Long = 0L,
    val achievements: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val txType: String = "EARN",
    val coinType: String = "REWARD",
    val source: String = "",
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val shippingAddress: String = "",
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val subtotalPkr: Long = 0L,
    val coinsRedeemed: Long = 0L,
    val discountPkr: Long = 0L,
    val totalPkr: Long = 0L,
    val status: String = "pending",
    val paymentStatus: String = "Cash on Delivery",
    val channel: String = "IN_APP",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftRedemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val shippingAddress: String = "",
    val perfumeId: String = "",
    val perfumeName: String = "",
    val coinsSpent: Long = 5000L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameConfig(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val enabled: Boolean = true,
    val difficultyMultiplier: Double = 1.0,
    val baseCoinReward: Long = 1L,
    val dailyMissionText: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val gameId: String = "car_racing",
    val targetStage: Long = 50L,
    val prizeDescription: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val bannerEnabled: Boolean = true,
    val interstitialEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val interstitialFrequency: Long = 3L,
    val dailyCoinCap: Long = 250L,
    val adMobAppId: String = "ca-app-pub-3940256099942544~3347511713",
    val bannerAdUnitId: String = "ca-app-pub-3940256099942544/6300978111",
    val interstitialAdUnitId: String = "ca-app-pub-3940256099942544/1033173712",
    val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
    val testMode: Boolean = true,
    val liveAdsVerified: Boolean = false,
    val giftPerfumeId: String? = null,
    val giftPerfumeName: String? = null,
    val giftCoinThreshold: Long = 5000L,
    val whatsappCatalogUrl: String = "https://wa.me/c/923153858444",
    val supportPhone: String = "+92 315 3858444",
    val shopAnnouncement: String = "",
    // Master Control Switches
    val coinEarningEnabled: Boolean = true,
    val coinBuyingEnabled: Boolean = true,
    val coinTransfersEnabled: Boolean = true,
    val allowRewardCoinTransfers: Boolean = true,
    val allowPurchasedCoinTransfers: Boolean = true,
    val coinRedemptionEnabled: Boolean = true,
    val cashWithdrawalEnabled: Boolean = false,
    // Payment Provider Merchant Readiness Flags
    val jazzCashMerchantApproved: Boolean = false,
    val easypaisaMerchantApproved: Boolean = false,
    val serverPaymentVerifierConfigured: Boolean = false,
    val manualPaymentsEnabled: Boolean = true,
    val easypaisaNumber: String = "0315-3858444",
    val jazzCashNumber: String = "0315-3858444",
    val paymentAccountName: String = "DEER SCENTS",
    // Admin-Controlled Reward Amounts & Limits
    val coinValuePkr: Long = 1L,
    val dailyLoginRewardCoins: Long = 5L,
    val dailyStreakBonusCoins: Long = 5L,
    val challengeWinRewardCoins: Long = 10L,
    val weeklyCompetitionRewardCoins: Long = 50L,
    val weeklyDoubleCoinsActive: Boolean = false,
    val coinEarnMultiplier: Double = 1.0,
    val perfumePurchaseRewardCoins: Long = 25L,
    val specialEventRewardCoins: Long = 20L,
    val specialEventTitle: String = "DEER SCENTS Festive Bonus",
    val specialEventActive: Boolean = false,
    val referralRewardCoins: Long = 30L,
    val referralGamesRequired: Long = 3L,
    val minTransferCoins: Long = 1L,
    val dailyTransferLimitCoins: Long = 500L,
    val maxSingleTransferCoins: Long = 250L,
    val maxTransfersPerDay: Long = 5L,
    val transferFeePercent: Long = 0L,
    val minAccountAgeHours: Long = 0L,
    val vipSilverThreshold: Long = 500L,
    val vipGoldThreshold: Long = 2000L,
    val vipPlatinumThreshold: Long = 5000L,
    val vipRoyalThreshold: Long = 10000L,
    val vipImperialThreshold: Long = 25000L,
    val deerArrowsHintCostCoins: Long = 5L,
    val deerArrowsFreeHintsPerDay: Long = 3L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUserRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val roleLabel: String = "Manager",
    val permissions: List<String> = listOf("catalog", "orders"),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnerPinMeta(
    @DocumentId val id: String = "",
    val initialized: Boolean = false,
    val kdfSalt: String = "",
    val attemptCount: Long = 0L,
    val failedAttempts: Long = 0L,
    val lastAttemptAt: Timestamp? = null,
    val lockedUntil: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSessionState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionNonce: Long = 0L,
    val unlocked: Boolean = false,
    val verifierProof: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LudoRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUserId: String = "",
    val status: String = "waiting",
    val privateRoom: Boolean = false,
    val maxPlayers: Long = 4L,
    val playerUids: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    val turnIndex: Long = 0L,
    val diceValue: Long = 0L,
    val hasRolled: Boolean = false,
    val tokens: List<Long> = List(16) { -1L },
    val lastMoveText: String = "",
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val totalScore: Long = 0L,
    val totalStagesCleared: Long = 0L,
    val gamesPlayed: Long = 0L,
    val totalPlaytimeSec: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetPath: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ArcadeGameId(
    val id: String,
    val title: String,
    val subtitle: String,
    val genre: String,
    val dailyChallengeText: String,
    val coinRewardLabel: String,
    val maxRewardCoins: Int,
    val totalStages: Int,
    val isExpansion: Boolean,
    val isFeaturedInArcade: Boolean,
    val tutorialTip: String
) {
    CAR_RACING(
        id = "car_racing",
        title = "DEER SCENTS GT RACING",
        subtitle = "DEER SCENTS 3D Perspective Racing • Drift, Nitro & 1,000 Championships",
        genre = "3D Racing",
        dailyChallengeText = "Finish Top 2 in any DEER SCENTS Grand Prix stage",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Drag left/right or tap STEER to overtake rival racers. Hold DRIFT into apex corners to charge NITRO and overtake the DEER SCENTS Championship Boss."
    ),
    BUBBLE_SHOOTER(
        id = "bubble_shooter",
        title = "DEER SCENTS BUBBLE POP",
        subtitle = "DEER SCENTS Competitive Orb Tactics • Bomb Combos & 1,000 Puzzles",
        genre = "Tactical Puzzle",
        dailyChallengeText = "Pop 25+ DEER SCENTS orbs in a single stage",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Aim bank shots off side walls to reach upper clusters. Match 3+ DEER SCENTS orbs; dropping unanchored clusters triggers massive bonus chains."
    ),
    FRUIT_SLICE(
        id = "fruit_slice",
        title = "DEER SCENTS FRUIT SLICE",
        subtitle = "DEER SCENTS Precision Blade Mastery • Combos & Boss Waves",
        genre = "Precision Action",
        dailyChallengeText = "Slice 20 fruits in DEER SCENTS Arena without hitting a bomb",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Swipe across 3+ fruits in a single clean arc for DEER SCENTS Critical Blitz combos. Avoid spiked Obsidian Bombs—one hit ends the streak."
    ),
    ENDLESS_RUNNER(
        id = "endless_runner",
        title = "DEER SCENTS SKY RUNNER",
        subtitle = "DEER SCENTS High-Speed 3-Lane Gauntlet • Missions & 1,000 Stages",
        genre = "Velocity Runner",
        dailyChallengeText = "Complete a DEER SCENTS distance & perfume orb extraction mission",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Swipe Left/Right to switch lanes, Swipe Up to vault low barriers, and Swipe Down to slide under laser gates."
    ),
    DEER_LUDO(
        id = "deer_ludo",
        title = "DEER SCENTS LUDO",
        subtitle = "DEER SCENTS Crown Board • 2–4 Players, AI & Live Online Rooms",
        genre = "Crown Board",
        dailyChallengeText = "Win 1 DEER SCENTS AI, Local, or Online Multiplayer Ludo match",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Roll 6 to deploy a DEER SCENTS token from yard and earn a bonus roll. Landing on enemy tokens sends them home; star tiles are safe zones."
    ),
    SHADOW_NINJA(
        id = "shadow_ninja",
        title = "DEER SCENTS SHADOW NINJA",
        subtitle = "DEER SCENTS Precision Steel & Boss Citadels • 1,000 Stages",
        genre = "Combat Platformer",
        dailyChallengeText = "Defeat DEER SCENTS Citadel waves & vanquish the Stage Boss",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Time your Slash and Shuriken strikes while jumping over sweeping blades. Every 10th stage brings a Special Gauntlet; every 100th a DEER SCENTS Grand Boss."
    ),
    SCENT_MATCH(
        id = "scent_match",
        title = "DEER SCENTS MATCH",
        subtitle = "DEER SCENTS Perfume & Accord Memory Vault • 1,000 Stages",
        genre = "Strategy Puzzle",
        dailyChallengeText = "Clear multi-round DEER SCENTS accord vaults with checkpoints",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Memorize DEER SCENTS fragrance accord positions rapidly across progressive rounds and checkpoints to stack streak multipliers."
    ),
    DEER_RUNNER(
        id = "deer_runner",
        title = "DEER SCENTS STAG RUN",
        subtitle = "DEER SCENTS Royal Stag 3-Lane Dash • Checkpoints & 1,000 Stages",
        genre = "Signature Runner",
        dailyChallengeText = "Clear checkpoints & finish the 1,000-stage DEER SCENTS Stag Run",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Swipe or tap Left, Jump, Slide, and Right to clear deterministic hazards, save checkpoints, and reach the DEER SCENTS finish line."
    ),
    ROYAL_BREAKER(
        id = "royal_breaker",
        title = "DEER SCENTS BREAKER",
        subtitle = "DEER SCENTS Crystal Matrix • Checkpoints & 1,000 Stages",
        genre = "Arcade Classic",
        dailyChallengeText = "Clear multi-wave DEER SCENTS crystal matrices across checkpoints",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Angle the paddle edge to steepen rebound trajectories into DEER SCENTS crystal waves. Each checkpoint advances to the next wave."
    ),
    DEER_SERPENT(
        id = "deer_serpent",
        title = "DEER SCENTS SERPENT",
        subtitle = "DEER SCENTS 3D Serpent Royale • Collect Perfumes & Survive the Ring",
        genre = "3D Arena",
        dailyChallengeText = "Collect DEER SCENTS perfumes and win the Serpent Royale arena",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Drag to steer and hold BOOST to surge ahead. Collect fruit and DEER SCENTS perfume bottles, swallow smaller serpents, and stay inside the closing ring."
    ),
    LAKE_BRIDGE_RUSH(
        id = "lake_bridge_rush",
        title = "DEER SCENTS LAKE BRIDGE",
        subtitle = "DEER SCENTS 3D Co-Op Bridge Runner • Reflective Lake & 1,000 Stages",
        genre = "Co-Op Runner",
        dailyChallengeText = "Cross the DEER SCENTS lake bridge with P1 & P2 and extract Royal Chests",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Guide P1 & P2 over shimmering DEER SCENTS lake bridges. Jump missing planks, dodge rolling logs & crosswinds, and toggle Tandem Control!"
    ),
    ROYAL_VILLAGE(
        id = "royal_village",
        title = "DEER SCENTS VILLAGE",
        subtitle = "DEER SCENTS Luxury Settlement Tycoon • Harvest, Craft & 1,000 Orders",
        genre = "Village Tycoon",
        dailyChallengeText = "Manage DEER SCENTS villagers, build huts & farms, and fulfill stage quotas",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Assign villagers to Wheat Farms, Campfire & DEER SCENTS Fragrance Workshops. Tap plots to build Huts, Watchtowers, and fulfill stage quotas."
    ),
    DEER_ARROWS(
        id = "deer_arrows",
        title = "DEER ARROWS",
        subtitle = "Obsidian & Gold Arrow Escape Puzzle • 1,000 Guaranteed-Solvable Stages",
        genre = "Logic Puzzle",
        dailyChallengeText = "Solve a DEER ARROWS puzzle stage without losing all hearts",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Tap arrows whose head ray is clear to slide them out of the obsidian board. Clear blockers to unlock golden padlocks, tap sapphire arrows to rotate, and use daily free hints wisely."
    ),
    DEER_LAKE_DUO(
        id = "deer_lake_duo",
        title = "DEER LAKE DUO",
        subtitle = "2-Player Mountain Lake Co-Op Dock Run • 1,000 Scenic Stages",
        genre = "Co-Op Adventure",
        dailyChallengeText = "Cross a DEER LAKE DUO dock stage together or with an AI partner",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1000,
        isExpansion = true,
        isFeaturedInArcade = true,
        tutorialTip = "Split screen: P1 controls the left half, P2 the right half (or enable Solo AI Partner). Jump missing planks, slide under low branches, open Co-Op Gates together, and tap HELP if a partner splashes!"
    ),
    ESSENCE_CATCH(
        id = "essence_catch",
        title = "DEER SCENTS ESSENCE CATCH",
        subtitle = "DEER SCENTS Legacy Archive Mode (Retired from Main Arcade)",
        genre = "Legacy Archive",
        dailyChallengeText = "Reach 250 pts in a single DEER SCENTS wave",
        coinRewardLabel = "+1 Coin / Stage",
        maxRewardCoins = 1,
        totalStages = 1,
        isExpansion = false,
        isFeaturedInArcade = false,
        tutorialTip = "Legacy DEER SCENTS reflex mode retained for backwards compatibility."
    )
}

data class NinjaStageInfo(
    val stageNumber: Int,
    val name: String,
    val missionGoal: String,
    val targetKills: Int,
    val bossName: String,
    val bossHp: Int
)

val SHADOW_NINJA_STAGES = listOf(
    NinjaStageInfo(
        stageNumber = 1,
        name = "Moonlit Courtyard",
        missionGoal = "Defeat 5 Shadow Guards & Vanquish Sentinel",
        targetKills = 5,
        bossName = "Shadow Sentinel",
        bossHp = 6
    ),
    NinjaStageInfo(
        stageNumber = 2,
        name = "Royal Fragrance Vault",
        missionGoal = "Defeat 7 Guards & Vanquish Warden",
        targetKills = 7,
        bossName = "Vault Warden",
        bossHp = 9
    ),
    NinjaStageInfo(
        stageNumber = 3,
        name = "Obsidian Citadel",
        missionGoal = "Defeat 9 Elite Guards & Vanquish Shogun",
        targetKills = 9,
        bossName = "Obsidian Shogun",
        bossHp = 12
    )
)
