package com.pdf.alldocument.office.pdfreaderapp.core.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RewardedAdHelper @Inject constructor(
    private val analyticsManager: AnalyticsManager
) {
    companion object {
        private const val TAG = "RewardedAdHelper"
        private const val AD_TTL_MS = 55 * 60 * 1000L
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var rewardedAd: RewardedAd? = null
    private var loadedAtMs: Long = 0L
    private var isAdLoading = false
    private val pendingLoadedCallbacks = mutableListOf<() -> Unit>()
    private val pendingFailedCallbacks = mutableListOf<() -> Unit>()

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun getValidRewardedAd(): RewardedAd? {
        val current = rewardedAd ?: return null
        if (System.currentTimeMillis() - loadedAtMs >= AD_TTL_MS) {
            rewardedAd = null
            return null
        }
        return current
    }

    private fun notifyLoaded() {
        val callbacks = pendingLoadedCallbacks.toList()
        pendingLoadedCallbacks.clear()
        pendingFailedCallbacks.clear()
        callbacks.forEach { it() }
    }

    private fun notifyFailed() {
        val callbacks = pendingFailedCallbacks.toList()
        pendingLoadedCallbacks.clear()
        pendingFailedCallbacks.clear()
        callbacks.forEach { it() }
    }

    fun loadAd(context: Context, onLoaded: (() -> Unit)? = null, onFailed: (() -> Unit)? = null) {
        if (getValidRewardedAd() != null) {
            onLoaded?.let { runOnMainThread(it) }
            return
        }
        if (isAdLoading) {
            onLoaded?.let { pendingLoadedCallbacks.add(it) }
            onFailed?.let { pendingFailedCallbacks.add(it) }
            return
        }

        if (!AdMobManager.isInitializedFlow.value || AdMobManager.isPremiumUser) {
            Log.d(TAG, "loadAd skipped: SDK not initialized or user is premium.")
            onFailed?.let { runOnMainThread(it) }
            return
        }

        try {
            val consentManager = GoogleMobileAdsConsentManager.getInstance(context)
            if (!consentManager.canRequestAds) {
                Log.d(TAG, "loadAd skipped: consent not granted yet.")
                onFailed?.let { runOnMainThread(it) }
                return
            }
        } catch (_: Exception) {}

        isAdLoading = true
        onLoaded?.let { pendingLoadedCallbacks.add(it) }
        onFailed?.let { pendingFailedCallbacks.add(it) }

        val targetId = AdMobManager.getRewardedId(context)
        val requestStartMs = System.currentTimeMillis()
        analyticsManager.logAdRequested("rewarded", targetId)
        val adRequest = AdRequest.Builder(targetId).build()
        try {
            RewardedAd.load(
                adRequest,
                object : AdLoadCallback<RewardedAd> {
                    override fun onAdLoaded(ad: RewardedAd) {
                        runOnMainThread {
                            rewardedAd = ad
                            loadedAtMs = System.currentTimeMillis()
                            isAdLoading = false
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            val source = AdMobManager.getAdSourceName(ad.getResponseInfo())
                            analyticsManager.logAdLoaded("rewarded", targetId, latencyMs, source)
                            Log.d(TAG, "RewardedAd loaded successfully (source=$source).")
                            notifyLoaded()
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnMainThread {
                            rewardedAd = null
                            isAdLoading = false
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            analyticsManager.logAdLoadFailed("rewarded", targetId, latencyMs, adError.code.name)
                            Log.e(TAG, "RewardedAd failed to load: ${adError.message}")
                            notifyFailed()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            runOnMainThread {
                isAdLoading = false
                Log.e(TAG, "Exception loading RewardedAd: ${e.message}")
                notifyFailed()
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdUnavailable: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit = {}
    ) {
        val currentAd = getValidRewardedAd()
        if (currentAd != null) {
            presentAd(activity, currentAd, onRewardEarned, onAdUnavailable, onAdDismissedWithoutReward)
            return
        }

        // Attempt one on-demand load before giving up
        loadAd(
            context = activity,
            onLoaded = {
                val loadedAd = getValidRewardedAd()
                if (loadedAd != null && !activity.isFinishing && !activity.isDestroyed) {
                    presentAd(activity, loadedAd, onRewardEarned, onAdUnavailable, onAdDismissedWithoutReward)
                } else {
                    onAdUnavailable()
                }
            },
            onFailed = {
                onAdUnavailable()
            }
        )
    }

    private fun presentAd(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onAdUnavailable: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit
    ) {
        var rewardGranted = false
        val targetId = AdMobManager.getRewardedId(activity)
        val adSource = AdMobManager.getAdSourceName(ad.getResponseInfo())
        AdMobManager.isInterstitialShowing = true
        AppOpenAdHelper.isAlreadyShowingAd = true

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                runOnMainThread {
                    AdMobManager.isInterstitialShowing = true
                    AppOpenAdHelper.isAlreadyShowingAd = true
                }
            }

            override fun onAdImpression() {
                analyticsManager.logAdImpression("rewarded", targetId, adSource)
            }

            override fun onAdClicked() {
                analyticsManager.logAdClicked("rewarded", targetId, adSource)
            }

            override fun onAdDismissedFullScreenContent() {
                runOnMainThread {
                    AdMobManager.isInterstitialShowing = false
                    AppOpenAdHelper.isAlreadyShowingAd = false
                    AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                    rewardedAd = null
                    if (rewardGranted) {
                        onRewardEarned()
                    } else {
                        onAdDismissedWithoutReward()
                    }
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                runOnMainThread {
                    AdMobManager.isInterstitialShowing = false
                    AppOpenAdHelper.isAlreadyShowingAd = false
                    AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                    rewardedAd = null
                    analyticsManager.logAdShowFailed("rewarded", targetId, fullScreenContentError.code.name)
                    Log.e(TAG, "RewardedAd failed to show: ${fullScreenContentError.message}")
                    onAdUnavailable()
                }
            }
        }

        ad.show(activity, OnUserEarnedRewardListener {
            rewardGranted = true
            analyticsManager.logAdDisplay("rewarded", targetId)
            analyticsManager.logAdRewardEarned(targetId, adSource)
        })
    }
}
