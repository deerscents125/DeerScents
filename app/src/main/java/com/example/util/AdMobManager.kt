package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import com.example.data.model.AppSettings
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdMobManager {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var sessionRoundsCompleted = 0
    private var activeInterstitialUnitId = TEST_INTERSTITIAL_UNIT_ID
    private var activeRewardedUnitId = TEST_REWARDED_UNIT_ID

    var isSdkInitialized by mutableStateOf(false)
        private set
    var lastErrorMessage by mutableStateOf<String?>(null)
        private set

    var bannerImpressions by mutableIntStateOf(0)
        private set
    var interstitialShownCount by mutableIntStateOf(0)
        private set
    var rewardedShownCount by mutableIntStateOf(0)
        private set

    fun resolveBannerUnitId(appSettings: AppSettings): String {
        val candidate = appSettings.bannerAdUnitId.trim()
        return if (!appSettings.testMode && appSettings.liveAdsVerified && candidate.startsWith("ca-app-pub-")) {
            candidate
        } else {
            TEST_BANNER_UNIT_ID
        }
    }

    fun resolveInterstitialUnitId(appSettings: AppSettings): String {
        val candidate = appSettings.interstitialAdUnitId.trim()
        return if (!appSettings.testMode && appSettings.liveAdsVerified && candidate.startsWith("ca-app-pub-")) {
            candidate
        } else {
            TEST_INTERSTITIAL_UNIT_ID
        }
    }

    fun resolveRewardedUnitId(appSettings: AppSettings): String {
        val candidate = appSettings.rewardedAdUnitId.trim()
        return if (!appSettings.testMode && appSettings.liveAdsVerified && candidate.startsWith("ca-app-pub-")) {
            candidate
        } else {
            TEST_REWARDED_UNIT_ID
        }
    }

    fun hasAnyAdsEnabled(appSettings: AppSettings): Boolean =
        appSettings.bannerEnabled || appSettings.interstitialEnabled || appSettings.rewardedEnabled

    private fun isWebViewSupported(context: Context): Boolean = runCatching {
        context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_WEBVIEW)
    }.getOrDefault(true)

    fun initialize(context: Context, appSettings: AppSettings = AppSettings()) {
        activeInterstitialUnitId = resolveInterstitialUnitId(appSettings)
        activeRewardedUnitId = resolveRewardedUnitId(appSettings)
        if (initialized || !hasAnyAdsEnabled(appSettings)) return
        val appContext = context.applicationContext
        if (!isWebViewSupported(appContext)) {
            lastErrorMessage = "WebView unavailable on this device"
            return
        }
        initialized = true
        Thread {
            try {
                MobileAds.initialize(appContext) {
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        isSdkInitialized = true
                        if (appSettings.interstitialEnabled) {
                            preloadInterstitial(appContext, appSettings)
                        }
                        if (appSettings.rewardedEnabled) {
                            preloadRewarded(appContext, appSettings)
                        }
                    }
                }
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    lastErrorMessage = e.message
                }
                Log.w("AdMobManager", "MobileAds init skipped: ${e.message}")
            }
        }.start()
    }

    fun applySettings(context: Context, appSettings: AppSettings) {
        val nextInterstitial = resolveInterstitialUnitId(appSettings)
        val nextRewarded = resolveRewardedUnitId(appSettings)
        if (nextInterstitial != activeInterstitialUnitId) {
            activeInterstitialUnitId = nextInterstitial
            interstitialAd = null
            if (isSdkInitialized && appSettings.interstitialEnabled) {
                preloadInterstitial(context.applicationContext, appSettings)
            }
        }
        if (nextRewarded != activeRewardedUnitId) {
            activeRewardedUnitId = nextRewarded
            rewardedAd = null
            if (isSdkInitialized && appSettings.rewardedEnabled) {
                preloadRewarded(context.applicationContext, appSettings)
            }
        }
    }

    fun preloadInterstitial(context: Context, appSettings: AppSettings = AppSettings()) {
        val unitId = resolveInterstitialUnitId(appSettings)
        activeInterstitialUnitId = unitId
        try {
            InterstitialAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        interstitialAd = null
                        lastErrorMessage = "Interstitial: ${err.message}"
                        Log.w("AdMobManager", "Interstitial load failed: ${err.message}")
                    }
                }
            )
        } catch (e: Exception) {
            lastErrorMessage = e.message
            Log.w("AdMobManager", "Interstitial load skipped: ${e.message}")
        }
    }

    fun preloadRewarded(context: Context, appSettings: AppSettings = AppSettings()) {
        val unitId = resolveRewardedUnitId(appSettings)
        activeRewardedUnitId = unitId
        try {
            RewardedAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        rewardedAd = null
                        lastErrorMessage = "Rewarded: ${err.message}"
                        Log.w("AdMobManager", "Rewarded load failed: ${err.message}")
                    }
                }
            )
        } catch (e: Exception) {
            lastErrorMessage = e.message
            Log.w("AdMobManager", "Rewarded load skipped: ${e.message}")
        }
    }

    fun maybeShowInterstitialAfterRound(
        context: Context,
        appSettings: AppSettings
    ) {
        maybeShowInterstitialAfterRound(
            context = context,
            enabled = appSettings.interstitialEnabled,
            frequency = appSettings.interstitialFrequency.toInt(),
            appSettings = appSettings
        )
    }

    fun maybeShowInterstitialAfterRound(
        context: Context,
        enabled: Boolean,
        frequency: Int,
        appSettings: AppSettings = AppSettings()
    ) {
        if (!enabled) return
        sessionRoundsCompleted++
        val safeFreq = frequency.coerceAtLeast(1)
        if (sessionRoundsCompleted % safeFreq != 0) return
        val activity = context.findActivity() ?: return
        val ad = interstitialAd ?: run {
            preloadInterstitial(context, appSettings)
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preloadInterstitial(context, appSettings)
            }
        }
        interstitialShownCount++
        ad.show(activity)
    }

    /**
     * Grants strictly IN-GAME perks only (extra life, +5 shots, turbo boost).
     * Never grants Deer Coins or perfume discounts.
     */
    fun showRewardedInGamePerk(
        context: Context,
        enabled: Boolean,
        onInGamePerkGranted: () -> Unit,
        onUnavailable: () -> Unit = {},
        appSettings: AppSettings = AppSettings()
    ) {
        if (!enabled) {
            onUnavailable()
            return
        }
        val activity = context.findActivity()
        val ad = rewardedAd
        if (activity == null || ad == null) {
            preloadRewarded(context, appSettings)
            onUnavailable()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preloadRewarded(context, appSettings)
            }
        }
        rewardedShownCount++
        ad.show(activity) {
            onInGamePerkGranted()
        }
    }

    fun recordBannerRender() {
        bannerImpressions++
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AdMobBannerBar(
    enabled: Boolean,
    appSettings: AppSettings = AppSettings(),
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    var readyToAttach by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(220L)
        readyToAttach = true
    }
    if (!readyToAttach || !AdMobManager.isSdkInitialized) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp)
        )
        return
    }
    val context = LocalContext.current
    val unitId = AdMobManager.resolveBannerUnitId(appSettings)
    val adView = remember(context, unitId) {
        runCatching {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = unitId
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }
    if (adView == null) return
    DisposableEffect(adView) {
        AdMobManager.recordBannerRender()
        onDispose { runCatching { adView.destroy() } }
    }
    AndroidView(
        factory = { adView },
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    )
}
