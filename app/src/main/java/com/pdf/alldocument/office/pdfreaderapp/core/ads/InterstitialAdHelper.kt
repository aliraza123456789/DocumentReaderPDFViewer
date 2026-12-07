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

    private val loadedAds = mutableMapOf<String, InterstitialAd>()
    private val loadingAdUnits = mutableSetOf<String>()
    private var actionCounter = 0
    private var readerExitCounter = 0
    private var lastInterstitialShownTime = 0L
    var isPremiumUser = false

    private val loadedListeners = mutableMapOf<String, (InterstitialAd) -> Unit>()
    private val failedListeners = mutableMapOf<String, () -> Unit>()

    fun loadAd(context: Context, adUnitId: String? = null) {
        val targetId = adUnitId ?: AdMobManager.getInterstitialId(context)
        if (loadedAds.containsKey(targetId) || loadingAdUnits.contains(targetId) || isPremiumUser) {
            Log.d("AdDebug", "Interstitial.loadAd skipped ($targetId): loaded=${loadedAds.containsKey(targetId)}, loading=${loadingAdUnits.contains(targetId)}, isPremium=$isPremiumUser")
            return
        }

        if (!AdMobManager.isInitializedFlow.value) {
            Log.d(TAG, "loadAd skipped: MobileAds SDK not initialized yet.")
            Log.d("AdDebug", "Interstitial.loadAd skipped ($targetId): MobileAds SDK not initialized yet.")
            return
        }

        try {
            val consentManager = GoogleMobileAdsConsentManager.getInstance(context)
            if (!consentManager.canRequestAds) {
                Log.d(TAG, "loadAd skipped: consent not granted yet.")
                Log.d("AdDebug", "Interstitial.loadAd skipped ($targetId): canRequestAds=false")
                return
            }
        } catch (_: Exception) {}

        Log.d("AdDebug", "Interstitial.loadAd requesting: $targetId")
        loadingAdUnits.add(targetId)
        val adRequest = AdRequest.Builder(targetId).build()
        try {
            InterstitialAd.load(
                adRequest,
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        runOnMainThread {
                            loadedAds[targetId] = ad
                            loadingAdUnits.remove(targetId)
                            Log.d(TAG, "GMA Next-Gen InterstitialAd loaded successfully ($targetId).")
                            Log.d("AdDebug", "Interstitial.onAdLoaded SUCCESS ($targetId) | ${ad.getResponseInfo()}")
                            val listener = loadedListeners.remove(targetId)
                            failedListeners.remove(targetId)
                            listener?.invoke(ad)
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnMainThread {
                            loadedAds.remove(targetId)
                            loadingAdUnits.remove(targetId)
                            Log.e(TAG, "GMA Next-Gen InterstitialAd failed to load ($targetId): ${adError.message}")
                            Log.e("AdDebug", "Interstitial.onAdFailedToLoad ($targetId): ${adError.message} | $adError")
                            val listener = failedListeners.remove(targetId)
                            loadedListeners.remove(targetId)
                            listener?.invoke()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            runOnMainThread {
                loadedAds.remove(targetId)
                loadingAdUnits.remove(targetId)
                Log.e(TAG, "Failed to call InterstitialAd.load ($targetId)", e)
                val listener = failedListeners.remove(targetId)
                loadedListeners.remove(targetId)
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
        bypassCooldown: Boolean = false,
        onAdDismissed: () -> Unit = {}
    ) {
        val safeDismiss = {
            runOnMainThread { onAdDismissed() }
        }

        if (isPremiumUser || !AdMobManager.isAdEnabled(adKey) || AppOpenAdHelper.isAlreadyShowingAd) {
            Log.d("AdDebug", "Interstitial.showAd skipped ($adKey): isPremium=$isPremiumUser, enabled=${AdMobManager.isAdEnabled(adKey)}, appOpenShowing=${AppOpenAdHelper.isAlreadyShowingAd}")
            safeDismiss()
            return
        }

        val now = System.currentTimeMillis()
        if (!bypassCooldown && now - lastInterstitialShownTime < 20000L) {
            Log.d(TAG, "Skipping interstitial show: within 20s cooldown to prevent bad UX and policy issues.")
            Log.d("AdDebug", "Interstitial.showAd skipped ($adKey): within 20s cooldown (${(now - lastInterstitialShownTime) / 1000}s elapsed)")
            safeDismiss()
            return
        }

        actionCounter++
        if (actionCounter < frequencyEveryClicks) {
            safeDismiss()
            return
        }
        actionCounter = 0 // Reset counter

        val targetId = adUnitId ?: AdMobManager.getInterstitialId(activity)
        val ad = loadedAds.remove(targetId)
        if (ad != null) {
            Log.d("AdDebug", "Interstitial.showAd ($adKey, $targetId): calling ad.show(activity)")
            ad.adEventCallback = object : InterstitialAdEventCallback {
                override fun onAdDismissedFullScreenContent() {
                    runOnMainThread {
                        Log.d("AdDebug", "Interstitial.onAdDismissedFullScreenContent ($adKey, $targetId)")
                        AdMobManager.isInterstitialShowing = false
                        AppOpenAdHelper.isAlreadyShowingAd = false
                        AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                        if (!loadedAds.containsKey(targetId) && !loadingAdUnits.contains(targetId)) {
                            loadAd(activity, targetId)
                        }
                        safeDismiss()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    runOnMainThread {
                        Log.e("AdDebug", "Interstitial.onAdFailedToShow ($adKey, $targetId): ${fullScreenContentError.message} | $fullScreenContentError")
                        AdMobManager.isInterstitialShowing = false
                        AppOpenAdHelper.isAlreadyShowingAd = false
                        AppOpenAdHelper.lastInterstitialDismissedTime = System.currentTimeMillis()
                        loadAd(activity, targetId)
                        safeDismiss()
                    }
                }

                override fun onAdShowedFullScreenContent() {
                    runOnMainThread {
                        Log.d("AdDebug", "Interstitial.onAdShowedFullScreenContent ($adKey, $targetId) -> preloading next ad")
                        AdMobManager.isInterstitialShowing = true
                        AppOpenAdHelper.isAlreadyShowingAd = true
                        lastInterstitialShownTime = System.currentTimeMillis()
                        analyticsManager.logAdDisplay("interstitial", targetId)
                        loadAd(activity.applicationContext, targetId)
                    }
                }
            }
            runOnMainThread {
                ad.show(activity)
            }
        } else {
            Log.d("AdDebug", "Interstitial.showAd ($adKey, $targetId): NO loaded ad in cache, dismissing")
            loadAd(activity, targetId)
            safeDismiss()
        }
    }

    /**
     * Dedicated method for Splash screen:
     * If the ad is already loaded, shows immediately.
     * If still loading (or starts loading now), waits up to [maxWaitMs] (e.g. 3500ms) for the network response.
     * As soon as loaded, shows immediately.
     */
    fun showSplashAd(
        activity: Activity,
        adKey: String = AdMobManager.KEY_SPLASH_INTER,
        maxWaitMs: Long = 3500L,
        onDismiss: () -> Unit
    ) {
        val safeDismiss = {
            runOnMainThread { onDismiss() }
        }

        if (isPremiumUser || !AdMobManager.isAdEnabled(adKey)) {
            Log.d("AdDebug", "showSplashAd skipped ($adKey): isPremium=$isPremiumUser, enabled=${AdMobManager.isAdEnabled(adKey)}")
            safeDismiss()
            return
        }

        val targetId = AdMobManager.getInterstitialId(activity)
        Log.d("AdDebug", "showSplashAd called ($targetId): loaded=${loadedAds.containsKey(targetId)}, loading=${loadingAdUnits.contains(targetId)}")
        if (loadedAds.containsKey(targetId)) {
            showAd(activity, adKey, frequencyEveryClicks = 1, adUnitId = targetId, bypassCooldown = true, onAdDismissed = onDismiss)
            return
        }

        if (!loadingAdUnits.contains(targetId)) {
            loadAd(activity, targetId)
        }

        if (!loadingAdUnits.contains(targetId)) {
            Log.d("AdDebug", "showSplashAd: loadAd did not start loading (likely SDK/Consent not ready), dismissing splash")
            safeDismiss()
            return
        }

        var hasFinished = false
        val timeoutRunnable = Runnable {
            if (!hasFinished) {
                hasFinished = true
                loadedListeners.remove(targetId)
                failedListeners.remove(targetId)
                Log.d(TAG, "Splash ad wait timed out. Continuing navigation (ad stays cached for Home).")
                Log.d("AdDebug", "showSplashAd TIMED OUT after ${maxWaitMs}ms ($targetId)")
                safeDismiss()
            }
        }
        mainHandler.postDelayed(timeoutRunnable, maxWaitMs)

        loadedListeners[targetId] = {
            if (!hasFinished) {
                hasFinished = true
                mainHandler.removeCallbacks(timeoutRunnable)
                showAd(activity, adKey, frequencyEveryClicks = 1, adUnitId = targetId, bypassCooldown = true, onAdDismissed = onDismiss)
            }
        }

        failedListeners[targetId] = {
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
