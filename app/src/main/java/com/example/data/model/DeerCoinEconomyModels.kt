package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class BootstrapStatus(
    @DocumentId val id: String = "",
    val claimed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SuperAdminRecord(
    @DocumentId val id: String = "",
    val superAdminUid: String = "",
    val email: String = "",
    val roleLabel: String = "Super Admin",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
    val status: String = "pending_server_verification",
    val verificationNote: String = "Pending server-side provider verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransfer(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val coinType: String = "PURCHASED",
    val amount: Long = 0L,
    val note: String = "",
    val idempotencyKey: String = "",
    val status: String = "completed",
    val suspiciousFlag: Boolean = false,
    val suspiciousReason: String? = null,
    val disputeStatus: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
            id = "pkg_100",
            title = "Starter Stag Pack",
            pricePkr = 100L,
            coinsAmount = 100L,
            bonusCoins = 0L,
            badgeText = "Rs. 100 = 100 Coins",
            sortOrder = 1L,
            active = true
        ),
        CoinPackage(
            id = "pkg_500",
            title = "Silver Trail Pack",
            pricePkr = 500L,
            coinsAmount = 500L,
            bonusCoins = 0L,
            badgeText = "Rs. 500 = 500 Coins",
            sortOrder = 2L,
            active = true
        ),
        CoinPackage(
            id = "pkg_1000",
            title = "Royal Gold Pack",
            pricePkr = 1000L,
            coinsAmount = 1000L,
            bonusCoins = 0L,
            badgeText = "Rs. 1,000 = 1,000 Coins",
            sortOrder = 3L,
            active = true
        ),
        CoinPackage(
            id = "pkg_5000",
            title = "Crown Vault Pack",
            pricePkr = 5000L,
            coinsAmount = 5000L,
            bonusCoins = 0L,
            badgeText = "Rs. 5,000 = 5,000 Coins",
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
            description = "Apply a PKR 250 promotional credit toward signature fragrances.",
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
            description = "Redeem promotional reward coins for an exclusive boutique voucher.",
            rewardType = "SHOPPING_VOUCHER",
            coinsCost = 500L,
            discountPkr = 500L,
            minVipLevel = "Silver",
            stockCount = 250L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_vip_tester",
            title = "VIP Collector Discovery Kit",
            description = "Special Gold+ VIP perfume discovery gift set subject to stock availability.",
            rewardType = "VIP_REWARD",
            coinsCost = 1500L,
            discountPkr = 1500L,
            minVipLevel = "Gold",
            stockCount = 50L,
            active = true
        ),
        RewardCatalogItem(
            id = "reward_special_gift_mini",
            title = "Special Signature Miniature Gift",
            description = "Collector mini edition DEER SCENTS gift (excludes purchased coins for Mega Deer Champion).",
            rewardType = "SPECIAL_PERFUME_GIFT",
            coinsCost = 2500L,
            discountPkr = 2500L,
            minVipLevel = "Platinum",
            stockCount = 25L,
            active = true
        )
    )

    fun computeVipLevel(lifetimeEarnedCoins: Long, settings: AppSettings): String = when {
        lifetimeEarnedCoins >= settings.vipPlatinumThreshold -> "Platinum"
        lifetimeEarnedCoins >= settings.vipGoldThreshold -> "Gold"
        lifetimeEarnedCoins >= settings.vipSilverThreshold -> "Silver"
        else -> "Bronze"
    }

    fun buildReferralCode(uid: String): String {
        val clean = uid.replace(Regex("[^a-zA-Z0-9]"), "").uppercase()
        val suffix = clean.take(6).ifEmpty { "DEER01" }
        return "DS-$suffix"
    }
}
