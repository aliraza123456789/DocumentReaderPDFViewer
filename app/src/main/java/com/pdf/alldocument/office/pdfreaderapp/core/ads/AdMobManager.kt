package com.pdf.alldocument.office.pdfreaderapp.core.ads

import android.content.Context
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdMobManager @Inject constructor(
    private val analyticsManager: AnalyticsManager
) {

    companion object {
        private const val TAG = "AdMobManager"

        fun getAdSourceName(responseInfo: ResponseInfo?): String {
            val loaded = responseInfo?.loadedAdSourceResponseInfo
            return loaded?.name?.takeIf { it.isNotBlank() }
                ?: loaded?.adapterClassName?.substringAfterLast('.')
                ?: responseInfo?.adapterClassName?.substringAfterLast('.')
                ?: "unknown"
        }

        fun getAppId(context: Context): String =
            context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.app_Id)

        fun getBannerId(context: Context): String =
            context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.banner_Id)

        fun getNativeId(context: Context): String =
            context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.native_id)

        fun getInterstitialId(context: Context): String =
            context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.interstitial_Id)

        fun getAppOpenId(context: Context): String =
            context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.appopen_Id)

        fun getRewardedId(context: Context): String =
            try { context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.rewarded_id) } catch (_: Exception) {
                context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.rewarded_interstitial_id)
            }

        fun getSplashInterstitialId(context: Context): String =
            try { context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.splash_interstitial_id) } catch (_: Exception) { getInterstitialId(context) }

        fun getReaderExitInterstitialId(context: Context): String =
            try { context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.reader_exit_interstitial_id) } catch (_: Exception) { getInterstitialId(context) }

        fun getToolsNativeId(context: Context): String =
            try { context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.tools_native_id) } catch (_: Exception) { getNativeId(context) }

        fun getExitDialogNativeId(context: Context): String =
            try { context.getString(com.pdf.alldocument.office.pdfreaderapp.R.string.exit_dialog_native_id) } catch (_: Exception) { getNativeId(context) }

        // Tracks whether an interstitial ad is currently showing on screen.
        // Prevents App Open Ad overlap.
        @Volatile
        var isInterstitialShowing: Boolean = false

        // Remote Config Keys (Matching source structure)
        const val REMOTE_CONFIG_KEY = "APPSTAN_ADS"
        const val KEY_APP_OPEN = "APP_OPEN"
        const val KEY_SPLASH_INTER = "SPLASH_INTER"
        const val KEY_LANGUAGE_INTER = "LANGUAGE_INTER"
        const val KEY_INTRO_INTER = "INTRO_INTER"
        const val KEY_ALL_INTER = "ALL_INTER"
        const val KEY_PDF_INTER = "PDF_INTER"
        const val KEY_WORD_INTER = "WORD_INTER"
        const val KEY_EXCEL_INTER = "EXCEL_INTER"
        const val KEY_POWER_POINT_INTER = "POWER_POINT_INTER"
        const val KEY_ALL_INTERNAL_INTER = "ALL_INTERNAL_INTER"
        const val KEY_PDF_INTERNAL_INTER = "PDF_INTERNAL_INTER"
        const val KEY_FILE_READER_NATIVE = "FILE_READER_NATIVE"
        const val KEY_MAIN_BANNER = "MAIN_BANNER"
        const val KEY_INTERNAL_BANNER = "INTERNAL_BANNER"
        const val KEY_READER_EXIT_INTER = "READER_EXIT_INTER"
        const val KEY_TOOLS_NATIVE = "TOOLS_NATIVE"
        const val KEY_EXIT_DIALOG_NATIVE = "EXIT_DIALOG_NATIVE"

        // In-memory cache for remote ad values
        private val adValues = HashMap<String, String>().apply {
            put(KEY_APP_OPEN, "true")
            put(KEY_SPLASH_INTER, "true")
            put(KEY_LANGUAGE_INTER, "true")
            put(KEY_INTRO_INTER, "true")
            put(KEY_ALL_INTER, "true")
            put(KEY_PDF_INTER, "true")
            put(KEY_WORD_INTER, "true")
            put(KEY_EXCEL_INTER, "true")
            put(KEY_POWER_POINT_INTER, "true")
            put(KEY_ALL_INTERNAL_INTER, "true")
            put(KEY_PDF_INTERNAL_INTER, "true")
            put(KEY_FILE_READER_NATIVE, "true")
            put(KEY_MAIN_BANNER, "true")
            put(KEY_INTERNAL_BANNER, "true")
            put(KEY_READER_EXIT_INTER, "true")
            put(KEY_TOOLS_NATIVE, "true")
            put(KEY_EXIT_DIALOG_NATIVE, "true")
        }

        private val _isPremiumUserFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isPremiumUserFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _isPremiumUserFlow

        var isPremiumUser: Boolean
            get() = _isPremiumUserFlow.value
            set(value) {
                _isPremiumUserFlow.value = value
            }

        fun isAdEnabled(key: String, defaultValue: Boolean = true): Boolean {
            if (isPremiumUser) return false
            val value = adValues[key] ?: return defaultValue
            return value.equals("true", ignoreCase = true)
        }

        // Native Ad preloading is completely disabled.
        // Ads are requested and rendered on-demand in their respective activities/screens.
        fun consumePreloadedNativeAd(): com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd? = null

        private val _isInitializedFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isInitializedFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _isInitializedFlow
    }

    @Volatile
    var isInitialized = false
        private set

    @Volatile
    private var isInitializing = false

    private val initLock = Any()
    private val pendingInitCallbacks = mutableListOf<() -> Unit>()
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun initialize(context: Context, onComplete: (() -> Unit)? = null) {
        val shouldStartInit: Boolean
        synchronized(initLock) {
            if (isInitialized) {
                Log.d("AdDebug", "AdMobManager.initialize: already initialized, invoking onComplete")
                onComplete?.let { mainHandler.post(it) }
                return
            }
            if (onComplete != null) {
                pendingInitCallbacks.add(onComplete)
            }
            if (isInitializing) {
                Log.d("AdDebug", "AdMobManager.initialize: already in progress, queued callback")
                return
            }
            isInitializing = true
            shouldStartInit = true
        }

        if (!shouldStartInit) return

        val appContext = context.applicationContext
        try {
            val appId = getAppId(appContext)
            Log.d("AdDebug", "AdMobManager.initialize: starting with appId=$appId")
            val config = com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig.Builder(appId).build()
            MobileAds.initialize(
                appContext,
                config,
                object : com.google.android.libraries.ads.mobile.sdk.initialization.OnAdapterInitializationCompleteListener {
                    override fun onAdapterInitializationComplete(status: com.google.android.libraries.ads.mobile.sdk.initialization.InitializationStatus) {
                        val callbacksToRun: List<() -> Unit>
                        synchronized(initLock) {
                            isInitialized = true
                            isInitializing = false
                            _isInitializedFlow.value = true
                            callbacksToRun = pendingInitCallbacks.toList()
                            pendingInitCallbacks.clear()
                        }
                        Log.d(TAG, "GMA MobileAds initialized successfully: $status")
                        Log.d("AdDebug", "AdMobManager.initialize: COMPLETE, adapters=${status.adapterStatusMap.size}, callbacks=${callbacksToRun.size}")
                        status.adapterStatusMap.forEach { (adapterClass, adapterStatus) ->
                            Log.d(TAG, "Mediation Adapter: $adapterClass, State: ${adapterStatus.initializationState}, Description: ${adapterStatus.description}")
                            Log.d("AdDebug", "Adapter: $adapterClass -> ${adapterStatus.initializationState} (${adapterStatus.description})")
                            analyticsManager.logAdapterInit(
                                adapterName = adapterClass.substringAfterLast('.'),
                                state = adapterStatus.initializationState.name
                            )
                        }
                        mainHandler.post {
                            callbacksToRun.forEach { it.invoke() }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            val callbacksToRun: List<() -> Unit>
            synchronized(initLock) {
                isInitializing = false
                callbacksToRun = pendingInitCallbacks.toList()
                pendingInitCallbacks.clear()
            }
            Log.e(TAG, "Failed to initialize Next-Gen MobileAds", e)
            Log.e("AdDebug", "AdMobManager.initialize: EXCEPTION ${e.message}", e)
            mainHandler.post {
                callbacksToRun.forEach { it.invoke() }
            }
        }
        fetchRemoteConfig()
    }

    private fun fetchRemoteConfig() {
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
                Log.d("AdDebug", "RemoteConfig fetchAndActivate: isSuccessful=${task.isSuccessful}, error=${task.exception?.message}")
                if (task.isSuccessful) {
                    val jsonString = remoteConfig.getString(REMOTE_CONFIG_KEY)
                    Log.d("AdDebug", "RemoteConfig [$REMOTE_CONFIG_KEY]: '${jsonString.take(300)}'")
                    if (jsonString.isNotBlank()) {
                        parseRemoteConfigJson(jsonString)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching Remote Config: ${e.message}")
            Log.e("AdDebug", "RemoteConfig exception: ${e.message}")
        }
    }

    private fun parseRemoteConfigJson(jsonString: String) {
        try {
            val jsonObject = JSONObject(jsonString)
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                adValues[key] = jsonObject.optString(key, "true")
            }
            Log.d(TAG, "Remote ad values updated: $adValues")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse remote config JSON", e)
        }
    }
}
