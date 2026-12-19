package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WalletDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val referralCode: String = "",
    val walletFrozen: Boolean = false,
    val accountRestricted: Boolean = false,
    val vipLevel: String = "Bronze",
    val maskedEmail: String = "",
    val createdAtMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinPackage(
    @DocumentId val id: String = "",
    val title: String = "",
    val pricePkr: Long = 100L,
    val coinsAmount: Long = 100L,
    val bonusCoins: Long = 0L,
    val badgeText: String = "",
    val sortOrder: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinPurchaseRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val packageId: String = "",
    val packageTitle: String = "",
    val provider: String = "JAZZCASH",
    val amountPkr: Long = 100L,
    val coinsRequested: Long = 100L,
    val idempotencyKey: String = "",
    val providerReference: String? = null,
    val senderPhone: String = "",
    val screenshotDataUrl: String? = null,
    val paymentNote: String = "",
    val status: String = "pending_manual_approval",
    val verificationNote: String = "Pending admin payment confirmation",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransfer(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderDeerId: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientDeerId: String = "",
    val coinType: String = "REWARD",
    val amount: Long = 0L,
    val feeAmount: Long = 0L,
    val feePercentApplied: Long = 0L,
    val netReceivedAmount: Long = 0L,
    val note: String = "",
    val idempotencyKey: String = "",
    val status: String = "completed",
    val suspiciousFlag: Boolean = false,
    val suspiciousReason: String? = null,
    val disputeStatus: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveNetAmount(): Long = if (netReceivedAmount > 0L) netReceivedAmount else (amount - feeAmount).coerceAtLeast(0L)
}

data class TransferReceipt(
    val transferId: String,
    val senderName: String,
    val senderDeerId: String,
    val recipientName: String,
    val recipientDeerId: String,
    val coinType: String,
    val grossAmount: Long,
    val feeAmount: Long,
    val feePercent: Long,
    val netReceived: Long,
    val remainingBalance: Long,
    val note: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class WalletLevelInfo(
    val name: String,
    val badgeColorHex: Long,
    val minThreshold: Long,
    val nextLevelName: String?,
    val nextThreshold: Long?,
    val bonusEarnPercent: Int,
    val feeDiscountPercent: Int,
    val perkSummary: String
) {
    fun progressToNext(lifetimeEarned: Long): Float {
        val next = nextThreshold ?: return 1f
        val span = (next - minThreshold).coerceAtLeast(1L)
        return ((lifetimeEarned - minThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

data class FraudAnomaly(
    val key: String,
    val userId: String,
    val userName: String,
    val category: String,
    val severity: String,
    val summary: String
)

@Keep
@IgnoreExtraProperties
data class RewardCatalogItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val rewardType: String = "PERFUME_DISCOUNT",
    val coinsCost: Long = 100L,
    val discountPkr: Long = 0L,
    val minVipLevel: String = "Bronze",
    val stockCount: Long = 100L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiscountCoupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val discountPkr: Long = 0L,
    val discountPercent: Long = 0L,
    val minOrderPkr: Long = 0L,
    val maxUses: Long = 100L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardRedemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val rewardType: String = "PERFUME_DISCOUNT",
    val coinsSpent: Long = 0L,
    val voucherCode: String = "",
    val shippingAddress: String? = null,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SuspiciousActivityReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val category: String = "TRANSFER_VELOCITY",
    val severity: String = "MEDIUM",
    val details: String = "",
    val relatedDocId: String? = null,
    val status: String = "open",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletDispute(
    @DocumentId val id: String = "",
    val transferId: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val counterPartyUid: String = "",
    val amount: Long = 0L,
    val coinType: String = "PURCHASED",
    val reason: String = "",
    val status: String = "open",
    val adminResolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PaymentProviderId(val id: String, val displayName: String) {
    JAZZCASH("JAZZCASH", "JazzCash"),
    EASYPAISA("EASYPAISA", "Easypaisa")
}

data class PaymentGatewayAvailability(
    val provider: PaymentProviderId,
    val merchantApproved: Boolean,
    val serverVerifierReady: Boolean,
    val statusLabel: String
)

interface PaymentVerificationGateway {
    fun checkAvailability(
        provider: PaymentProviderId,
        settings: AppSettings
    ): PaymentGatewayAvailability
}

object DefaultPaymentVerificationGateway : PaymentVerificationGateway {
    override fun checkAvailability(
        provider: PaymentProviderId,
        settings: AppSettings
    ): PaymentGatewayAvailability {
        val approved = when (provider) {
            PaymentProviderId.JAZZCASH -> settings.jazzCashMerchantApproved
            PaymentProviderId.EASYPAISA -> settings.easypaisaMerchantApproved
        }
        val ready = settings.coinBuyingEnabled && approved && settings.serverPaymentVerifierConfigured
        val label = when {
            !approved -> "Disabled — ${provider.displayName} Merchant Approval Required"
            !settings.serverPaymentVerifierConfigured -> "Disabled — Trusted Server Webhook Not Configured"
            !settings.coinBuyingEnabled -> "Disabled by Super Admin Master Switch"
            else -> "Pending Server Verification"
        }
        return PaymentGatewayAvailability(
            provider = provider,
            merchantApproved = approved,
            serverVerifierReady = ready,
            statusLabel = label
        )
    }
}

object DeerCoinEconomyDefaults {
    fun defaultCoinPackages(): List<CoinPackage> = listOf(
        CoinPackage(
            id = "pkg_500",
            title = "Amber Starter Pack",
            pricePkr = 500L,
            coinsAmount = 500L,
            bonusCoins = 25L,
            badgeText = "+5% Bonus",
            sortOrder = 1L,
            active = true
        ),
        CoinPackage(
            id = "pkg_1000",
            title = "Royal Sapphire Pack",
            pricePkr = 950L,
            coinsAmount = 1000L,
            bonusCoins = 100L,
            badgeText = "POPULAR • +100",
            sortOrder = 2L,
            active = true
        ),
        CoinPackage(
            id = "pkg_5000",
            title = "Obsidian Crown Pack",
            pricePkr = 4500L,
            coinsAmount = 5000L,
            bonusCoins = 750L,
            badgeText = "BEST VALUE • +750",
            sortOrder = 3L,
            active = true
        ),
        CoinPackage(
            id = "pkg_10000",
            title = "Imperial Vault Pack",
            pricePkr = 8500L,
            coinsAmount = 10000L,
            bonusCoins = 2000L,
            badgeText = "VIP • +2,000",
            sortOrder = 4L,
            active = true
        )
    )

    fun defaultRewardCatalog(): List<RewardCatalogItem> = listOf(
        RewardCatalogItem(
            id = "reward_free_delivery",
            title = "Free Nationwide Delivery",
            description = "Waive shipping charges across Pakistan on any DEER SCENTS perfume order.",
            rewardType = "FREE_DELIVERY",
            coinsCost = 150L,
            discountPkr = 250L,
            minVipLevel = "Bronze",
            stockCount = 500L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_discount_250",
            title = "PKR 250 Perfume Discount Voucher",
            description = "Apply a PKR 250 store-credit discount toward any signature fragrance.",
            rewardType = "PERFUME_DISCOUNT",
            coinsCost = 250L,
            discountPkr = 250L,
            minVipLevel = "Bronze",
            stockCount = 500L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_shopping_500",
            title = "PKR 500 DEER SCENTS Shopping Voucher",
            description = "Redeem loyalty coins for an exclusive boutique store credit.",
            rewardType = "SHOPPING_VOUCHER",
            coinsCost = 500L,
            discountPkr = 500L,
            minVipLevel = "Silver",
            stockCount = 250L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_coin_only_oud",
            title = "Limited Edition Obsidian Oud (10ml)",
            description = "Coins-only collector travel extrait — not sold for cash.",
            rewardType = "SPECIAL_PERFUME_GIFT",
            coinsCost = 1800L,
            discountPkr = 1800L,
            minVipLevel = "Gold",
            stockCount = 40L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_vip_royal_reserve",
            title = "Royal Reserve Private Flacon (50ml)",
            description = "Ultra-limited Royal/Imperial edition bottle unlocked exclusively with Deer Coins.",
            rewardType = "VIP_REWARD",
            coinsCost = 3500L,
            discountPkr = 3500L,
            minVipLevel = "Royal",
            stockCount = 15L,
            active = true
        )
    )

    fun allLevels(settings: AppSettings): List<WalletLevelInfo> = listOf(
        WalletLevelInfo(
            name = "Bronze",
            badgeColorHex = 0xFFCD7F32,
            minThreshold = 0L,
            nextLevelName = "Silver",
            nextThreshold = settings.vipSilverThreshold,
            bonusEarnPercent = 0,
            feeDiscountPercent = 0,
            perkSummary = "Free Delivery & Discount Redemptions"
        ),
        WalletLevelInfo(
            name = "Silver",
            badgeColorHex = 0xFFC0C0C0,
            minThreshold = settings.vipSilverThreshold,
            nextLevelName = "Gold",
            nextThreshold = settings.vipGoldThreshold,
            bonusEarnPercent = 5,
            feeDiscountPercent = 10,
            perkSummary = "+5% Earn Bonus • Boutique Vouchers"
        ),
        WalletLevelInfo(
            name = "Gold",
            badgeColorHex = 0xFFD4AF37,
            minThreshold = settings.vipGoldThreshold,
            nextLevelName = "Royal",
            nextThreshold = settings.vipRoyalThreshold,
            bonusEarnPercent = 10,
            feeDiscountPercent = 25,
            perkSummary = "+10% Earn Bonus • Coin-Only Drops"
        ),
        WalletLevelInfo(
            name = "Royal",
            badgeColorHex = 0xFF4169E1,
            minThreshold = settings.vipRoyalThreshold,
            nextLevelName = "Imperial",
            nextThreshold = settings.vipImperialThreshold,
            bonusEarnPercent = 15,
            feeDiscountPercent = 50,
            perkSummary = "+15% Earn Bonus • Private Flacons"
        ),
        WalletLevelInfo(
            name = "Imperial",
            badgeColorHex = 0xFFF3D478,
            minThreshold = settings.vipImperialThreshold,
            nextLevelName = null,
            nextThreshold = null,
            bonusEarnPercent = 25,
            feeDiscountPercent = 100,
            perkSummary = "+25% Earn Bonus • Zero Transfer Fee"
        )
    )

    fun levelRank(level: String): Int = when (level) {
        "Silver" -> 1
        "Gold" -> 2
        "Platinum", "Royal" -> 3
        "Imperial" -> 4
        else -> 0
    }

    fun computeVipLevel(lifetimeEarnedCoins: Long, settings: AppSettings): String = when {
        lifetimeEarnedCoins >= settings.vipImperialThreshold -> "Imperial"
        lifetimeEarnedCoins >= settings.vipRoyalThreshold -> "Royal"
        lifetimeEarnedCoins >= settings.vipGoldThreshold -> "Gold"
        lifetimeEarnedCoins >= settings.vipSilverThreshold -> "Silver"
        else -> "Bronze"
    }

    fun resolveLevelInfo(lifetimeEarnedCoins: Long, settings: AppSettings): WalletLevelInfo {
        val name = computeVipLevel(lifetimeEarnedCoins, settings)
        return allLevels(settings).firstOrNull { it.name == name } ?: allLevels(settings).first()
    }

    fun buildReferralCode(uid: String): String {
        val clean = uid.replace(Regex("[^a-zA-Z0-9]"), "").uppercase()
        val suffix = clean.take(6).ifEmpty { "DEER01" }
        return "DS-$suffix"
    }

    fun maskEmail(email: String?): String {
        val raw = email?.trim().orEmpty()
        if (raw.isBlank() || !raw.contains("@")) return "Verified Member"
        val parts = raw.split("@", limit = 2)
        val local = parts[0]
        val domain = parts[1]
        val maskedLocal = when {
            local.length <= 2 -> "${local.first()}*"
            else -> "${local.first()}***${local.last()}"
        }
        return "$maskedLocal@$domain"
    }

    fun computeTransferFee(amount: Long, feePercent: Long): Pair<Long, Long> {
        val safePct = feePercent.coerceIn(0L, 25L)
        val fee = (amount * safePct) / 100L
        val net = (amount - fee).coerceAtLeast(0L)
        return fee to net
    }
}
