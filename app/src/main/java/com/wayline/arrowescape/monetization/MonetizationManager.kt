package com.wayline.arrowescape.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.wayline.arrowescape.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Strict, player-first monetization policy.
 * Never shows ads during active gameplay or animations.
 */
object AdConfig {
    val rewardedUnitId: String = BuildConfig.ADMOB_REWARDED_ID
    val interstitialUnitId: String = BuildConfig.ADMOB_INTERSTITIAL_ID
    val useTestAds: Boolean = BuildConfig.USE_TEST_ADS

    const val MIN_LEVELS_BETWEEN_INTERSTITIALS = 3
    const val MIN_SECONDS_BETWEEN_INTERSTITIALS = 120L
}

interface MonetizationManager {
    fun initialize()
    fun canShowInterstitial(adsRemoved: Boolean): Boolean
    fun maybeShowInterstitial(activity: Activity?, adsRemoved: Boolean, onDismiss: () -> Unit)
    fun showRewardedAd(
        activity: Activity?,
        reasonLabel: String,
        onRewarded: () -> Unit,
        onUnavailable: () -> Unit
    )
    fun recordLevelCompleted()
}

class AdMobMonetizationManager(private val context: Context) : MonetizationManager {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var levelsSinceInterstitial = 0
    private var lastInterstitialShownAt = 0L
    private var initialized = false

    override fun initialize() {
        if (initialized) return
        initialized = true
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                MobileAds.initialize(context) {
                    loadInterstitial()
                    loadRewarded()
                }
            }
        }
    }

    override fun recordLevelCompleted() {
        levelsSinceInterstitial++
    }

    override fun canShowInterstitial(adsRemoved: Boolean): Boolean {
        if (adsRemoved) return false
        val elapsedSec = (System.currentTimeMillis() - lastInterstitialShownAt) / 1000L
        return levelsSinceInterstitial >= AdConfig.MIN_LEVELS_BETWEEN_INTERSTITIALS &&
            elapsedSec >= AdConfig.MIN_SECONDS_BETWEEN_INTERSTITIALS
    }

    override fun maybeShowInterstitial(activity: Activity?, adsRemoved: Boolean, onDismiss: () -> Unit) {
        if (activity == null || !canShowInterstitial(adsRemoved)) {
            onDismiss()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial()
            onDismiss()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitial()
                onDismiss()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                loadInterstitial()
                onDismiss()
            }
        }
        levelsSinceInterstitial = 0
        lastInterstitialShownAt = System.currentTimeMillis()
        ad.show(activity)
    }

    override fun showRewardedAd(
        activity: Activity?,
        reasonLabel: String,
        onRewarded: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            loadRewarded()
            onUnavailable()
            return
        }
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewarded()
                if (rewardEarned) onRewarded() else onUnavailable()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadRewarded()
                onUnavailable()
            }
        }
        ad.show(activity) {
            rewardEarned = true
        }
    }

    private fun loadInterstitial() {
        runCatching {
            InterstitialAd.load(
                context,
                AdConfig.interstitialUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        }
    }

    private fun loadRewarded() {
        runCatching {
            RewardedAd.load(
                context,
                AdConfig.rewardedUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                    }
                }
            )
        }
    }
}
