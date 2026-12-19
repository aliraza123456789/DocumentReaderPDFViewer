package com.pdf.alldocument.office.pdfreaderapp.core.ads

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.pdf.alldocument.office.pdfreaderapp.R
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdsTelemetryEntryPoint {
    fun analyticsManager(): AnalyticsManager
}

@Composable
private fun rememberAnalyticsManager(): AnalyticsManager {
    val context = LocalContext.current
    return remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AdsTelemetryEntryPoint::class.java
        ).analyticsManager()
    }
}

@Composable
fun BannerAdView(
    modifier: Modifier = Modifier,
    adUnitId: String? = null,
    adKey: String = AdMobManager.KEY_MAIN_BANNER
) {
    val isPremium by AdMobManager.isPremiumUserFlow.collectAsState()
    if (isPremium || !AdMobManager.isAdEnabled(adKey)) {
        android.util.Log.d("AdDebug", "BannerAdView skipped ($adKey): isPremium=$isPremium, enabled=${AdMobManager.isAdEnabled(adKey)}")
        return
    }

    val context = LocalContext.current
    val targetId = adUnitId ?: AdMobManager.getBannerId(context)
    val analyticsManager = rememberAnalyticsManager()
    val isAdsInitialized by AdMobManager.isInitializedFlow.collectAsState()
    val canRequest = try {
        GoogleMobileAdsConsentManager.getInstance(context).canRequestAds
    } catch (_: Exception) {
        true
    }
    if (!isAdsInitialized || !canRequest) {
        android.util.Log.d("AdDebug", "BannerAdView skipped ($targetId): isAdsInitialized=$isAdsInitialized, canRequest=$canRequest")
        return
    }

    val adSize = remember(context) {
        val metrics = context.resources.displayMetrics
        val widthDp = (metrics.widthPixels / metrics.density).toInt().coerceAtLeast(320)
        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
    }

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        onRelease = { adView ->
            adView.destroy()
        },
        factory = {
            AdView(context).apply {
                var isDetached = false

                addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) {
                        isDetached = false
                    }

                    override fun onViewDetachedFromWindow(v: View) {
                        isDetached = true
                    }
                })

                val requestStartMs = System.currentTimeMillis()
                analyticsManager.logAdRequested("banner", targetId)
                android.util.Log.d("AdDebug", "BannerAdView.loadAd requesting adaptive(${adSize.width}x${adSize.height}): $targetId")
                val bannerRequest = BannerAdRequest.Builder(targetId, adSize).build()
                loadAd(
                    bannerRequest,
                    object : AdLoadCallback<BannerAd> {
                        override fun onAdLoaded(ad: BannerAd) {
                            if (isDetached) {
                                ad.destroy()
                                return
                            }
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            val source = AdMobManager.getAdSourceName(ad.getResponseInfo())
                            analyticsManager.logAdLoaded("banner", targetId, latencyMs, source)
                            ad.adEventCallback = object : BannerAdEventCallback {
                                override fun onAdImpression() {
                                    analyticsManager.logAdImpression("banner", targetId, source)
                                }

                                override fun onAdClicked() {
                                    analyticsManager.logAdClicked("banner", targetId, source)
                                }
                            }
                            android.util.Log.d("AdDebug", "BannerAdView.onAdLoaded SUCCESS ($targetId) source=$source")
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            val latencyMs = System.currentTimeMillis() - requestStartMs
                            analyticsManager.logAdLoadFailed("banner", targetId, latencyMs, adError.code.name)
                            android.util.Log.e("AdDebug", "BannerAdView.onAdFailedToLoad ($targetId): ${adError.message} | $adError")
                        }
                    }
                )
            }
        }
    )
}

/**
 * Professional Native Ad Composable inflating the clean XML banner layout,
 * with proper asset view bindings (headline, body/advertiser, icon, CTA)
 * ensuring 100% compliant AdMob impressions and clicks using GMA Next-Gen SDK.
 */
enum class NativeAdStyle {
    MEDIUM,
    SMALL,
    HORIZONTAL_MEDIA,
    FEED
}

private val mainHandler = Handler(Looper.getMainLooper())

/**
 * Lightweight cache for unshown [NativeAd] instances so ads that finish loading
 * after a screen is left (or before rendering) are reused instead of wasted.
 */
private object NativeAdCache {
    private const val MAX_AGE_MS = 45 * 60 * 1000L
    private const val MAX_PER_UNIT = 3

    private data class CachedEntry(val ad: NativeAd, val loadedAtMs: Long)

    private val entries = mutableMapOf<String, ArrayDeque<CachedEntry>>()

    @Synchronized
    fun take(adUnitId: String): NativeAd? {
        val queue = entries[adUnitId] ?: return null
        val now = System.currentTimeMillis()
        while (queue.isNotEmpty()) {
            val entry = queue.removeFirst()
            if (now - entry.loadedAtMs < MAX_AGE_MS) {
                return entry.ad
            } else {
                mainHandler.post { entry.ad.destroy() }
            }
        }
        return null
    }

    @Synchronized
    fun put(adUnitId: String, ad: NativeAd) {
        val queue = entries.getOrPut(adUnitId) { ArrayDeque() }
        if (queue.any { it.ad === ad }) return
        while (queue.size >= MAX_PER_UNIT) {
            val oldest = queue.removeFirst()
            mainHandler.post { oldest.ad.destroy() }
        }
        queue.addLast(CachedEntry(ad, System.currentTimeMillis()))
    }
}

/**
 * Professional Native Ad Composable supporting Medium, Small, Feed & Horizontal Media styles,
 * with proper asset view bindings (headline, body/advertiser, icon, media view, CTA)
 * ensuring 100% compliant AdMob impressions and clicks using GMA Next-Gen SDK.
 */
@Composable
fun NativeAdCard(
    modifier: Modifier = Modifier,
    adUnitId: String? = null,
    adKey: String = AdMobManager.KEY_FILE_READER_NATIVE,
    style: NativeAdStyle = NativeAdStyle.MEDIUM
) {
    val isPremium by AdMobManager.isPremiumUserFlow.collectAsState()
    if (isPremium || !AdMobManager.isAdEnabled(adKey)) return

    val context = LocalContext.current
    val targetId = adUnitId ?: AdMobManager.getNativeId(context)
    val analyticsManager = rememberAnalyticsManager()
    val isAdsInitialized by AdMobManager.isInitializedFlow.collectAsState()
    val canRequest = try {
        GoogleMobileAdsConsentManager.getInstance(context).canRequestAds
    } catch (_: Exception) {
        true
    }
    var currentNativeAd by remember(targetId) { mutableStateOf<NativeAd?>(null) }
    val hasBeenBound = remember(targetId) { mutableStateOf(false) }

    DisposableEffect(targetId, isAdsInitialized, canRequest) {
        var isDisposed = false
        val cached = NativeAdCache.take(targetId)

        fun attachTelemetry(ad: NativeAd) {
            val source = AdMobManager.getAdSourceName(ad.getResponseInfo())
            ad.adEventCallback = object : NativeAdEventCallback {
                override fun onAdImpression() {
                    analyticsManager.logAdImpression("native", targetId, source)
                }

                override fun onAdClicked() {
                    analyticsManager.logAdClicked("native", targetId, source)
                }
            }
        }

        fun loadSingleNativeAd() {
            if (isDisposed) return
            val requestStartMs = System.currentTimeMillis()
            analyticsManager.logAdRequested("native", targetId)
            android.util.Log.d("AdDebug", "NativeAdCard ($targetId): requesting NativeAd")
            val request = NativeAdRequest.Builder(
                targetId,
                listOf(com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd.NativeAdType.NATIVE)
            ).build()
            try {
                NativeAdLoader.load(
                    request,
                    object : NativeAdLoaderCallback {
                        override fun onNativeAdLoaded(nativeAd: NativeAd) {
                            mainHandler.post {
                                val latencyMs = System.currentTimeMillis() - requestStartMs
                                val source = AdMobManager.getAdSourceName(nativeAd.getResponseInfo())
                                analyticsManager.logAdLoaded("native", targetId, latencyMs, source)
                                attachTelemetry(nativeAd)
                                if (isDisposed) {
                                    // Save unshown ad for next screen instead of wasting the matched request
                                    NativeAdCache.put(targetId, nativeAd)
                                    return@post
                                }
                                currentNativeAd?.destroy()
                                hasBeenBound.value = false
                                currentNativeAd = nativeAd
                                android.util.Log.d("NativeAdCard", "Native ad loaded successfully on screen: headline=${nativeAd.headline}")
                                android.util.Log.d("AdDebug", "NativeAdCard.onNativeAdLoaded SUCCESS ($targetId) source=$source: headline=${nativeAd.headline}")
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            mainHandler.post {
                                val latencyMs = System.currentTimeMillis() - requestStartMs
                                analyticsManager.logAdLoadFailed("native", targetId, latencyMs, adError.code.name)
                                if (!isDisposed) {
                                    currentNativeAd = null
                                }
                                android.util.Log.e("NativeAdCard", "Native ad failed to load: ${adError.message}")
                                android.util.Log.e("AdDebug", "NativeAdCard.onAdFailedToLoad ($targetId): ${adError.message} | $adError")
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                currentNativeAd = null
                android.util.Log.e("NativeAdCard", "Failed to load NativeAd", e)
                android.util.Log.e("AdDebug", "NativeAdCard exception ($targetId): ${e.message}", e)
            }
        }

        if (cached != null) {
            android.util.Log.d("AdDebug", "NativeAdCard ($targetId): using cached ad")
            attachTelemetry(cached)
            hasBeenBound.value = false
            currentNativeAd = cached
        } else if (isAdsInitialized && canRequest) {
            loadSingleNativeAd()
        } else {
            android.util.Log.d("AdDebug", "NativeAdCard ($targetId) skipped: isAdsInitialized=$isAdsInitialized, canRequest=$canRequest")
        }

        onDispose {
            isDisposed = true
            val ad = currentNativeAd
            currentNativeAd = null
            if (ad != null) {
                if (hasBeenBound.value) {
                    ad.destroy()
                } else {
                    NativeAdCache.put(targetId, ad)
                }
            }
        }
    }

    val loadedAd = currentNativeAd
    if (loadedAd != null) {
        if (style == NativeAdStyle.FEED) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        val inflater = LayoutInflater.from(ctx)
                        val nativeAdView = inflater.inflate(
                            R.layout.layout_native_ad_feed,
                            null,
                            false
                        ) as NativeAdView
                        nativeAdView.tag = loadedAd
                        hasBeenBound.value = true
                        populateNativeView(loadedAd, nativeAdView)
                        nativeAdView
                    },
                    update = { adView ->
                        if (adView.tag !== loadedAd) {
                            adView.tag = loadedAd
                            hasBeenBound.value = true
                            populateNativeView(loadedAd, adView)
                        }
                    }
                )
            }
        } else {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        val layoutId = when (style) {
                            NativeAdStyle.HORIZONTAL_MEDIA -> R.layout.layout_native_ad_horizontal_media
                            NativeAdStyle.MEDIUM -> R.layout.layout_native_ad_view_medium
                            NativeAdStyle.SMALL -> R.layout.lyt_native_small_banner
                            NativeAdStyle.FEED -> R.layout.layout_native_ad_feed
                        }
                        val inflater = LayoutInflater.from(ctx)
                        val nativeAdView = inflater.inflate(
                            layoutId,
                            null,
                            false
                        ) as NativeAdView
                        nativeAdView.tag = loadedAd
                        hasBeenBound.value = true
                        populateNativeView(loadedAd, nativeAdView)
                        nativeAdView
                    },
                    update = { adView ->
                        if (adView.tag !== loadedAd) {
                            adView.tag = loadedAd
                            hasBeenBound.value = true
                            populateNativeView(loadedAd, adView)
                        }
                    }
                )
            }
        }
    }
}

/**
 * In-Feed Native Ad Card matching the document list feed item design:
 * soft lavender container, rounded corners, ad icon, AD tag, headline, body description,
 * and purple gradient CTA button.
 */
@Composable
fun FeedNativeAdCard(
    modifier: Modifier = Modifier,
    adUnitId: String? = null,
    adKey: String = AdMobManager.KEY_FILE_READER_NATIVE
) {
    NativeAdCard(
        modifier = modifier,
        adUnitId = adUnitId,
        adKey = adKey,
        style = NativeAdStyle.FEED
    )
}

/**
 * Direct View binding for a pre-loaded NativeAd in feed format.
 */
@Composable
fun FeedNativeAdView(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                val inflater = LayoutInflater.from(ctx)
                val nativeAdView = inflater.inflate(
                    R.layout.layout_native_ad_feed,
                    null,
                    false
                ) as NativeAdView
                nativeAdView.tag = nativeAd
                populateNativeView(nativeAd, nativeAdView)
                nativeAdView
            },
            update = { adView ->
                if (adView.tag !== nativeAd) {
                    adView.tag = nativeAd
                    populateNativeView(nativeAd, adView)
                }
            }
        )
    }
}

/**
 * In-feed sponsored Native Ad slot for LazyColumn / LazyVerticalGrid.
 * Loads a real AdMob Native Ad per slot and renders [FeedNativeAdView] once loaded.
 * Renders nothing while loading or if an ad fails to load (never shows a fake placeholder ad).
 */
@Composable
fun FeedNativeAdItem(
    slotIndex: Int,
    adsMap: MutableMap<Int, NativeAd>,
    modifier: Modifier = Modifier,
    adUnitId: String? = null,
    adKey: String = AdMobManager.KEY_FILE_READER_NATIVE
) {
    val isPremium by AdMobManager.isPremiumUserFlow.collectAsState()
    if (isPremium || !AdMobManager.isAdEnabled(adKey)) return

    val context = LocalContext.current
    val targetId = adUnitId ?: AdMobManager.getNativeId(context)
    val analyticsManager = rememberAnalyticsManager()
    val isAdsInitialized by AdMobManager.isInitializedFlow.collectAsState()
    val canRequest = try {
        GoogleMobileAdsConsentManager.getInstance(context).canRequestAds
    } catch (_: Exception) {
        true
    }
    var isLoading by remember(slotIndex) { mutableStateOf(false) }

    LaunchedEffect(slotIndex, isAdsInitialized, canRequest) {
        if (isAdsInitialized && canRequest && !adsMap.containsKey(slotIndex) && !isLoading) {
            val cached = NativeAdCache.take(targetId)
            if (cached != null) {
                val source = AdMobManager.getAdSourceName(cached.getResponseInfo())
                cached.adEventCallback = object : NativeAdEventCallback {
                    override fun onAdImpression() {
                        analyticsManager.logAdImpression("native_feed", targetId, source)
                    }

                    override fun onAdClicked() {
                        analyticsManager.logAdClicked("native_feed", targetId, source)
                    }
                }
                adsMap[slotIndex] = cached
                return@LaunchedEffect
            }

            isLoading = true
            val requestStartMs = System.currentTimeMillis()
            analyticsManager.logAdRequested("native_feed", targetId)
            val request = NativeAdRequest.Builder(
                targetId,
                listOf(NativeAd.NativeAdType.NATIVE)
            ).build()
            try {
                NativeAdLoader.load(
                    request,
                    object : NativeAdLoaderCallback {
                        override fun onNativeAdLoaded(nativeAd: NativeAd) {
                            mainHandler.post {
                                isLoading = false
                                val latencyMs = System.currentTimeMillis() - requestStartMs
                                val source = AdMobManager.getAdSourceName(nativeAd.getResponseInfo())
                                analyticsManager.logAdLoaded("native_feed", targetId, latencyMs, source)
                                nativeAd.adEventCallback = object : NativeAdEventCallback {
                                    override fun onAdImpression() {
                                        analyticsManager.logAdImpression("native_feed", targetId, source)
                                    }

                                    override fun onAdClicked() {
                                        analyticsManager.logAdClicked("native_feed", targetId, source)
                                    }
                                }
                                adsMap[slotIndex]?.destroy()
                                adsMap[slotIndex] = nativeAd
                                android.util.Log.d(
                                    "FeedNativeAd",
                                    "Feed Native Ad loaded for slot $slotIndex (source=$source): ${nativeAd.headline}"
                                )
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            mainHandler.post {
                                isLoading = false
                                val latencyMs = System.currentTimeMillis() - requestStartMs
                                analyticsManager.logAdLoadFailed("native_feed", targetId, latencyMs, adError.code.name)
                                android.util.Log.e(
                                    "FeedNativeAd",
                                    "Feed Native Ad failed for slot $slotIndex: ${adError.message}"
                                )
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                isLoading = false
                android.util.Log.e("FeedNativeAd", "Failed to load Feed Native Ad", e)
            }
        }
    }

    val nativeAd = adsMap[slotIndex]
    if (nativeAd != null) {
        FeedNativeAdView(
            nativeAd = nativeAd,
            modifier = modifier
        )
    }
}

/**
 * Helper shortcut to explicitly invoke Medium Native Ad.
 */
@Composable
fun MediumNativeAdCard(
    modifier: Modifier = Modifier,
    adUnitId: String? = null,
    adKey: String = AdMobManager.KEY_FILE_READER_NATIVE
) {
    NativeAdCard(
        modifier = modifier,
        adUnitId = adUnitId,
        adKey = adKey,
        style = NativeAdStyle.MEDIUM
    )
}

fun populateNativeView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
    val headlineView = nativeAdView.findViewById<TextView>(R.id.tv_primary)
    val secondaryView = nativeAdView.findViewById<TextView>(R.id.tv_secondary)
    val bodyView = nativeAdView.findViewById<TextView>(R.id.tv_body)
    val iconView = nativeAdView.findViewById<ImageView>(R.id.iv_icon)
    val ctaButton = nativeAdView.findViewById<TextView>(R.id.btn_cta)
    val mediaView = nativeAdView.findViewById<com.google.android.libraries.ads.mobile.sdk.nativead.MediaView>(R.id.media_view)

    headlineView?.text = nativeAd.headline
    nativeAdView.headlineView = headlineView

    val advertiserOrStore = nativeAd.advertiser ?: nativeAd.store ?: ""
    val body = nativeAd.body ?: ""

    if (bodyView != null) {
        secondaryView?.text = advertiserOrStore
        secondaryView?.visibility = if (advertiserOrStore.isNotBlank()) View.VISIBLE else View.GONE
        bodyView.text = body
        bodyView.visibility = if (body.isNotBlank()) View.VISIBLE else View.GONE
        nativeAdView.bodyView = bodyView
    } else {
        // Single description field: prefer body pitch, fallback to advertiser
        val desc = body.ifBlank { advertiserOrStore }
        if (desc.isNotBlank()) {
            secondaryView?.text = desc
            secondaryView?.visibility = View.VISIBLE
            nativeAdView.bodyView = secondaryView
        } else {
            secondaryView?.visibility = View.GONE
        }
    }

    if (nativeAd.icon != null) {
        iconView?.setImageDrawable(nativeAd.icon?.drawable)
        iconView?.visibility = View.VISIBLE
        nativeAdView.iconView = iconView
    } else {
        iconView?.setImageResource(R.mipmap.ic_launcher)
        iconView?.visibility = View.VISIBLE
    }

    val ctaText = if (!nativeAd.callToAction.isNullOrBlank()) nativeAd.callToAction else "Install"
    ctaButton?.text = ctaText
    ctaButton?.visibility = View.VISIBLE
    nativeAdView.callToActionView = ctaButton

    nativeAdView.registerNativeAd(nativeAd, mediaView)
}
