package com.example

import com.example.data.model.AppSettings
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DefaultPaymentVerificationGateway
import com.example.data.model.PaymentProviderId
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinEconomyTest {

    @Test
    fun splitBalancesAndLegacyFallbackStayConsistent() {
        val split = UserProfile(
            userId = "u1",
            deerCoins = 650L,
            purchasedCoins = 500L,
            rewardCoins = 150L,
            eligibleGiftCoins = 150L
        )
        assertEquals(500L, split.effectivePurchasedCoins())
        assertEquals(150L, split.effectiveRewardCoins())
        assertEquals(650L, split.effectiveTotalCoins())

        val legacy = UserProfile(
            userId = "u2",
            deerCoins = 42L,
            purchasedCoins = 0L,
            rewardCoins = 0L
        )
        assertEquals(0L, legacy.effectivePurchasedCoins())
        assertEquals(42L, legacy.effectiveRewardCoins())
        assertEquals(42L, legacy.effectiveTotalCoins())
    }

    @Test
    fun paymentGatewaysStayDisabledUntilMerchantAndServerVerifierReady() {
        val defaultSettings = AppSettings()
        val jazzDefault = DefaultPaymentVerificationGateway.checkAvailability(PaymentProviderId.JAZZCASH, defaultSettings)
        val easyDefault = DefaultPaymentVerificationGateway.checkAvailability(PaymentProviderId.EASYPAISA, defaultSettings)

        assertFalse(jazzDefault.serverVerifierReady)
        assertFalse(easyDefault.serverVerifierReady)
        assertFalse(defaultSettings.cashWithdrawalEnabled)
        assertEquals(1L, defaultSettings.coinValuePkr)

        val approvedWithoutWebhook = defaultSettings.copy(
            coinBuyingEnabled = true,
            jazzCashMerchantApproved = true,
            serverPaymentVerifierConfigured = false
        )
        assertFalse(
            DefaultPaymentVerificationGateway.checkAvailability(PaymentProviderId.JAZZCASH, approvedWithoutWebhook).serverVerifierReady
        )

        val fullyReady = approvedWithoutWebhook.copy(serverPaymentVerifierConfigured = true)
        assertTrue(
            DefaultPaymentVerificationGateway.checkAvailability(PaymentProviderId.JAZZCASH, fullyReady).serverVerifierReady
        )
        assertFalse(
            DefaultPaymentVerificationGateway.checkAvailability(PaymentProviderId.EASYPAISA, fullyReady).serverVerifierReady
        )
    }

    @Test
    fun defaultCoinPackagesMatchRequiredPkrToCoinRatio() {
        val packages = DeerCoinEconomyDefaults.defaultCoinPackages()
        assertEquals(listOf(100L, 500L, 1000L, 5000L), packages.map { it.pricePkr })
        assertEquals(listOf(100L, 500L, 1000L, 5000L), packages.map { it.coinsAmount })
    }

    @Test
    fun vipTiersAndReferralCodeFormatCorrectly() {
        val settings = AppSettings()
        assertEquals("Bronze", DeerCoinEconomyDefaults.computeVipLevel(0L, settings))
        assertEquals("Silver", DeerCoinEconomyDefaults.computeVipLevel(500L, settings))
        assertEquals("Gold", DeerCoinEconomyDefaults.computeVipLevel(2000L, settings))
        assertEquals("Platinum", DeerCoinEconomyDefaults.computeVipLevel(5000L, settings))

        assertEquals("DS-ALICE1", DeerCoinEconomyDefaults.buildReferralCode("alice_123456"))
    }
}
