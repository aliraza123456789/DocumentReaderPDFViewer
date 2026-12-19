package com.pdf.alldocument.office.pdfreaderapp.core.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppOpenAdHelper @Inject constructor(
    private val analyticsManager: AnalyticsManager
) : Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    companion object {
        private const val TAG = "AppOpenAdHelper"
        private const val MIN_SHOW_INTERVAL_MS = 60_000L
        var isAlreadyShowingAd = false
        var lastInterstitialDismissedTime: Long = 0L
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private var appOpenAd: AppOpenAd? = null
    private var isAdLoading = false
    private var isAdRequested = false
    private var currentActivity: Activity? = null
    private var loadTime: Long = 0
    private var lastShownTimeMs: Long = 0L
    private var suppressUntilMs: Long = 0L
    private var pendingShowTimestamp: Long = 0L
    var isShowingAd = false
    var isPremiumUser = false

    fun suppressBriefly(durationMs: Long = 30_000L) {
        suppressUntilMs = System.currentTimeMillis() + durationMs
    }

    fun init(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)

        // Respect Remote Config switch, Premium status, and Interstitial state
        if (isPremiumUser || !AdMobManager.isAdEnabled(AdMobManager.KEY_APP_OPEN)) {
            Log.d(TAG, "App open ad disabled by config or premium status.")
            return
        }

        val now = System.currentTimeMillis()
        if (now < suppressUntilMs || (now - lastShownTimeMs < MIN_SHOW_INTERVAL_MS)) {
            Log.d(TAG, "Skipping App Open ad: suppressed or within 60s cooldown.")
            return
        }

        // Never show App Open Ad while an Interstitial Ad is showing or was just dismissed
        if (AdMobManager.isInterstitialShowing || isAlreadyShowingAd || (now - lastInterstitialDismissedTime < 3000L)) {
            Log.d(TAG, "Skipping App Open ad because Interstitial/another ad is currently visible or recently closed.")
            return
        }

        val activity = currentActivity
        if (activity != null) {
            pendingShowTimestamp = 0L
            showAdIfAvailable(activity)
        } else {
            // ProcessLifecycleOwner.onStart may fire just before onActivityStarted; retry once activity attaches.
            pendingShowTimestamp = now
        }
    }

    fun loadAd(context: android.content.Context) {
        if (appOpenAd != null && !wasLoadTimeLessThan4HoursAgo()) {
            appOpenAd = null
            isAdRequested = false
        }

        if (!AdMobManager.isInitializedFlow.value) {
            Log.d(TAG, "loadAd skipped: MobileAds SDK not initialized yet.")
            Log.d("AdDebug", "AppOpen.loadAd skipped: MobileAds SDK not initialized yet.")
            return
        }

        try {
            val consentManager = GoogleMobileAdsConsentManager.getInstance(context)
            if (!consentManager.canRequestAds) {
                Log.d(TAG, "loadAd skipped: consent not granted yet.")
                Log.d("AdDebug", "AppOpen.loadAd skipped: canRequestAds=false")
                return
            }
        } catch (_: Exception) {}

        // Enforce rule: second request must NEVER be sent until the loaded ad is actually shown.
        if (isAdLoading || (isAdRequested && appOpenAd != null) || isPremiumUser || !AdMobManager.isAdEnabled(AdMobManager.KEY_APP_OPEN)) {
            Log.d(TAG, "loadAd skipped: isAdLoading=$isAdLoading, isAdRequested=$isAdRequested, hasAd=${appOpenAd != null}")
            Log.d("AdDebug", "AppOpen.loadAd skipped: loading=$isAdLoading, hasAd=${appOpenAd != null}, isPremium=$isPremiumUser, enabled=${AdMobManager.isAdEnabled(AdMobManager.KEY_APP_OPEN)}")
            return
        }

        isAdLoading = true
        isAdRequested = true
        val targetId = AdMobManager.getAppOpenId(context)
        val requestStartMs = System.currentTimeMillis()
        analyticsManager.logAdRequested("app_open", targetId)
        Log.d("AdDebug", "AppOpen.loadAd requesting: $targetId")
        val request = AdRequest.Builder(targetId).build()
        try {
            AppOpenAd.load(
                request,
                object : AdLoadCallback<AppOpenAd> {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        mainHandler.post {
                            appOpenAd = ad
                            isAdLoading = false
                            loadTime = Date().time
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            val source = AdMobManager.getAdSourceName(ad.getResponseInfo())
                            analyticsManager.logAdLoaded("app_open", targetId, latencyMs, source)
                            Log.d(TAG, "GMA Next-Gen AppOpenAd loaded successfully.")
                            Log.d("AdDebug", "AppOpen.onAdLoaded SUCCESS ($targetId) source=$source")
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            appOpenAd = null
                            isAdLoading = false
                            isAdRequested = false // Reset only on load failure to allow retry
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            analyticsManager.logAdLoadFailed("app_open", targetId, latencyMs, adError.code.name)
                            Log.e(TAG, "GMA Next-Gen AppOpenAd failed to load: ${adError.message}")
                            Log.e("AdDebug", "AppOpen.onAdFailedToLoad ($targetId): ${adError.message} | $adError")
                        }
                    }
                }
            )
        } catch (e: Exception) {
            mainHandler.post {
                appOpenAd = null
                isAdLoading = false
                isAdRequested = false
                Log.e(TAG, "Failed to call AppOpenAd.load", e)
            }
        }
    }

    private fun wasLoadTimeLessThan4HoursAgo(): Boolean {
        val numHours = 4
        val dateDifference: Long = Date().time - loadTime
        val numMilliSecondsPerHour: Long = 3600000
        return dateDifference < numMilliSecondsPerHour * numHours
    }

    fun isAdAvailable(): Boolean {
        if (appOpenAd != null && !wasLoadTimeLessThan4HoursAgo()) {
            appOpenAd = null
            isAdRequested = false
        }
        return appOpenAd != null
    }

    fun showAdIfAvailable(activity: Activity, onDismiss: () -> Unit = {}) {
        val safeDismiss = {
            runOnMainThread { onDismiss() }
        }

        val now = System.currentTimeMillis()
        if (isShowingAd || isAlreadyShowingAd || isPremiumUser || AdMobManager.isInterstitialShowing ||
            now < suppressUntilMs || (now - lastShownTimeMs < MIN_SHOW_INTERVAL_MS)
        ) {
            safeDismiss()
            return
        }

        if (!isAdAvailable()) {
            if (!isAdRequested && !isAdLoading && appOpenAd == null) {
                loadAd(activity)
            }
            safeDismiss()
            return
        }

        val ad = appOpenAd
        if (ad != null) {
            val adUnitId = AdMobManager.getAppOpenId(activity)
            val adSource = AdMobManager.getAdSourceName(ad.getResponseInfo())
            ad.adEventCallback = object : AppOpenAdEventCallback {
                override fun onAdDismissedFullScreenContent() {
                    runOnMainThread {
                        appOpenAd = null
                        isShowingAd = false
                        isAlreadyShowingAd = false
                        // Avoid eager reload on dismiss; next load happens on next warm-start miss
                        // or Home entry so exiting users do not waste preloaded impressions.
                        isAdRequested = false
                        safeDismiss()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    runOnMainThread {
                        appOpenAd = null
                        isShowingAd = false
                        isAlreadyShowingAd = false
                        isAdRequested = false
                        analyticsManager.logAdShowFailed("app_open", adUnitId, fullScreenContentError.code.name)
                        safeDismiss()
                    }
                }

                override fun onAdShowedFullScreenContent() {
                    runOnMainThread {
                        isShowingAd = true
                        isAlreadyShowingAd = true
                        lastShownTimeMs = System.currentTimeMillis()
                        analyticsManager.logAdDisplay("app_open", adUnitId)
                    }
                }

                override fun onAdImpression() {
                    analyticsManager.logAdImpression("app_open", adUnitId, adSource)
                }

                override fun onAdClicked() {
                    analyticsManager.logAdClicked("app_open", adUnitId, adSource)
                }
            }
            runOnMainThread {
                ad.show(activity)
            }
        } else {
            safeDismiss()
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {
        if (!isShowingAd && !AdMobManager.isInterstitialShowing) {
            currentActivity = activity
        }
        if (pendingShowTimestamp != 0L) {
            val isFresh = System.currentTimeMillis() - pendingShowTimestamp < 1500L
            pendingShowTimestamp = 0L
            if (isFresh && !isPremiumUser && AdMobManager.isAdEnabled(AdMobManager.KEY_APP_OPEN) &&
                !AdMobManager.isInterstitialShowing && !isAlreadyShowingAd &&
                (System.currentTimeMillis() - lastInterstitialDismissedTime >= 3000L)
            ) {
                showAdIfAvailable(activity)
            }
        }
    }
    override fun onActivityResumed(activity: Activity) {
        if (!isShowingAd && !AdMobManager.isInterstitialShowing) {
            currentActivity = activity
        }
    }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity == activity) {
            currentActivity = null
        }
    }
}
