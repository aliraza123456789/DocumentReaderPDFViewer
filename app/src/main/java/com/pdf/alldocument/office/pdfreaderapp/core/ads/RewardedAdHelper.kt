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
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var rewardedAd: RewardedAd? = null
    private var isAdLoading = false

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun loadAd(context: Context, onLoaded: (() -> Unit)? = null, onFailed: (() -> Unit)? = null) {
        if (rewardedAd != null) {
            onLoaded?.invoke()
            return
        }
        if (isAdLoading) return

        try {
            val consentManager = GoogleMobileAdsConsentManager.getInstance(context)
            if (!consentManager.canRequestAds) {
                Log.d(TAG, "loadAd skipped: consent not granted yet.")
                onFailed?.invoke()
                return
            }
        } catch (_: Exception) {}

        isAdLoading = true
        val adRequest = AdRequest.Builder(AdMobManager.getRewardedId(context)).build()
        try {
            RewardedAd.load(
                adRequest,
                object : AdLoadCallback<RewardedAd> {
                    override fun onAdLoaded(ad: RewardedAd) {
                        runOnMainThread {
                            rewardedAd = ad
                            isAdLoading = false
                            Log.d(TAG, "RewardedAd loaded successfully.")
                            onLoaded?.invoke()
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnMainThread {
                            rewardedAd = null
                            isAdLoading = false
                            Log.e(TAG, "RewardedAd failed to load: ${adError.message}")
                            onFailed?.invoke()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            runOnMainThread {
                isAdLoading = false
                Log.e(TAG, "Exception loading RewardedAd: ${e.message}")
                onFailed?.invoke()
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdUnavailable: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit = {}
    ) {
        val currentAd = rewardedAd
        if (currentAd != null) {
            presentAd(activity, currentAd, onRewardEarned, onAdUnavailable, onAdDismissedWithoutReward)
            return
        }

        // Attempt one on-demand load before giving up
        loadAd(
            context = activity,
            onLoaded = {
                val loadedAd = rewardedAd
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
        AdMobManager.isInterstitialShowing = true
        AppOpenAdHelper.isAlreadyShowingAd = true

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                runOnMainThread {
                    AdMobManager.isInterstitialShowing = true
                    AppOpenAdHelper.isAlreadyShowingAd = true
                }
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
                    Log.e(TAG, "RewardedAd failed to show: ${fullScreenContentError.message}")
                    onAdUnavailable()
                }
            }
        }

        ad.show(activity, OnUserEarnedRewardListener {
            rewardGranted = true
            analyticsManager.logAdDisplay("rewarded", AdMobManager.getRewardedId(activity))
        })
    }
}
