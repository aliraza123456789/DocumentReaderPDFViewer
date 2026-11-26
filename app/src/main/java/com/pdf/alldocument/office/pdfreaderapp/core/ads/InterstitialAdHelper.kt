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
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterstitialAdHelper @Inject constructor(
    private val analyticsManager: AnalyticsManager
) {

    companion object {
        private const val TAG = "InterstitialAdHelper"
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private var interstitialAd: InterstitialAd? = null
    private var isAdLoading = false
    private var actionCounter = 0
    private var readerExitCounter = 0
    private var lastInterstitialShownTime = 0L
    var isPremiumUser = false

    private var onAdLoadedListener: ((InterstitialAd) -> Unit)? = null
    private var onAdFailedListener: (() -> Unit)? = null

    fun loadAd(context: Context, adUnitId: String? = null) {
        if (interstitialAd != null || isAdLoading || isPremiumUser) return
        
        try {
            val consentManager = GoogleMobileAdsConsentManager.getInstance(context)
            if (!consentManager.canRequestAds) {
                Log.d(TAG, "loadAd skipped: consent not granted yet.")
                return
            }
        } catch (_: Exception) {}

        val targetId = adUnitId ?: AdMobManager.getInterstitialId(context)
        isAdLoading = true
        val adRequest = AdRequest.Builder(targetId).build()
        try {
            InterstitialAd.load(
                adRequest,
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        runOnMainThread {
                            interstitialAd = ad
                            isAdLoading = false
                            Log.d(TAG, "GMA Next-Gen InterstitialAd loaded successfully.")
                            val listener = onAdLoadedListener
                            onAdLoadedListener = null
                            onAdFailedListener = null
                            listener?.invoke(ad)
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnMainThread {
                            interstitialAd = null
                            isAdLoading = false
                            Log.e(TAG, "GMA Next-Gen InterstitialAd failed to load: ${adError.message}")
                            val listener = onAdFailedListener
                            onAdLoadedListener = null
                            onAdFailedListener = null
                            listener?.invoke()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            runOnMainThread {
                interstitialAd = null
                isAdLoading = false
                Log.e(TAG, "Failed to call InterstitialAd.load", e)
                val listener = onAdFailedListener
                onAdLoadedListener = null
                onAdFailedListener = null
                listener?.invoke()
            }
        }
    }

    /**
     * Shows an Interstitial Ad with optional frequency capping (e.g. every Nth user click).
     * @param frequencyEveryClicks Default 1 (shows on every call if loaded). Set to 2 to show every 2nd action.
     */
    fun showAd(
        activity: Activity,
        adKey: String = AdMobManager.KEY_ALL_INTERNAL_INTER,
        frequencyEveryClicks: Int = 1,
        adUnitId: String? = null,
        onAdDismissed: () -> Unit = {}
    ) {
        val safeDismiss = {
            runOnMainThread { onAdDismissed() }
        }

        if (isPremiumUser || !AdMobManager.isAdEnabled(adKey) || AppOpenAdHelper.isAlreadyShowingAd) {
            safeDismiss()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownTime < 15000L) {
            Log.d(TAG, "Skipping interstitial show: within 15s cooldown to prevent bad UX and policy issues.")
            safeDismiss()
            return
        }

        actionCounter++
        if (actionCounter < frequencyEveryClicks) {
            safeDismiss()
            return
        }
        actionCounter = 0 // Reset counter

        val ad = interstitialAd
        if (ad != null) {
            ad.adEventCallback = object : InterstitialAdEventCallback {
                override fun onAdDismissedFullScreenContent() {
                    runOnMainThread {
                        interstitialAd = null
                        AdMobManager.isInterstitialShowing = false
                        AppOpenAdHelper.isAlreadyShowingAd = false
                        AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                        loadAd(activity)
                        safeDismiss()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    runOnMainThread {
                        interstitialAd = null
                        AdMobManager.isInterstitialShowing = false
                        AppOpenAdHelper.isAlreadyShowingAd = false
                        AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                        loadAd(activity)
                        safeDismiss()
                    }
                }

                override fun onAdShowedFullScreenContent() {
                    runOnMainThread {
                        AdMobManager.isInterstitialShowing = true
                        AppOpenAdHelper.isAlreadyShowingAd = true
                        lastInterstitialShownTime = System.currentTimeMillis()
                        analyticsManager.logAdDisplay("interstitial", adUnitId ?: AdMobManager.getInterstitialId(activity))
                    }
                }
            }
            runOnMainThread {
                ad.show(activity)
            }
        } else {
            loadAd(activity)
            safeDismiss()
        }
    }

    /**
     * Dedicated method for Splash screen:
     * If the ad is already loaded, shows immediately.
     * If still loading, waits up to [maxWaitMs] (e.g. 2500ms) for the network response.
     * As soon as loaded, shows immediately.
     */
    fun showSplashAd(
        activity: Activity,
        adKey: String = AdMobManager.KEY_SPLASH_INTER,
        maxWaitMs: Long = 2500L,
        onDismiss: () -> Unit
    ) {
        val safeDismiss = {
            runOnMainThread { onDismiss() }
        }

        if (isPremiumUser || !AdMobManager.isAdEnabled(adKey)) {
            safeDismiss()
            return
        }

        if (interstitialAd != null) {
            showAd(activity, adKey, frequencyEveryClicks = 1, onAdDismissed = onDismiss)
            return
        }

        if (!isAdLoading) {
            loadAd(activity)
            safeDismiss()
            return
        }

        var hasFinished = false
        val timeoutRunnable = Runnable {
            if (!hasFinished) {
                hasFinished = true
                onAdLoadedListener = null
                onAdFailedListener = null
                Log.d(TAG, "Splash ad wait timed out. Continuing navigation.")
                safeDismiss()
            }
        }
        mainHandler.postDelayed(timeoutRunnable, maxWaitMs)

        onAdLoadedListener = {
            if (!hasFinished) {
                hasFinished = true
                mainHandler.removeCallbacks(timeoutRunnable)
                showAd(activity, adKey, frequencyEveryClicks = 1, onAdDismissed = onDismiss)
            }
        }

        onAdFailedListener = {
            if (!hasFinished) {
                hasFinished = true
                mainHandler.removeCallbacks(timeoutRunnable)
                safeDismiss()
            }
        }
    }

    /**
     * Shows an Interstitial Ad when the user exits the Document / PDF Viewer.
     * Enforces smart frequency capping:
     * - Only shows if user read for at least 5 seconds or on every 2nd back press.
     * - Uses dedicated Reader Exit Ad Unit ID.
     */
    fun showReaderExitAd(
        activity: Activity,
        readingDurationMs: Long = 0L,
        onDismiss: () -> Unit
    ) {
        val safeDismiss = {
            runOnMainThread { onDismiss() }
        }

        if (isPremiumUser || !AdMobManager.isAdEnabled(AdMobManager.KEY_READER_EXIT_INTER)) {
            safeDismiss()
            return
        }

        readerExitCounter++
        // If user was just quickly flashing through (< 5s) and not on 2nd cycle, skip to prevent annoyance
        if (readingDurationMs < 5000L && readerExitCounter % 2 != 0) {
            safeDismiss()
            return
        }

        showAd(
            activity = activity,
            adKey = AdMobManager.KEY_READER_EXIT_INTER,
            frequencyEveryClicks = 1,
            adUnitId = AdMobManager.getReaderExitInterstitialId(activity),
            onAdDismissed = onDismiss
        )
    }
}
