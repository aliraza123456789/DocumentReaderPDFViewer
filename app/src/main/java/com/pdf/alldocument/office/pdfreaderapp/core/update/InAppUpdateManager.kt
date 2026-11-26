package com.pdf.alldocument.office.pdfreaderapp.core.update

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InAppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    private val _isUpdateDownloaded = MutableStateFlow(false)
    val isUpdateDownloaded: StateFlow<Boolean> = _isUpdateDownloaded.asStateFlow()

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> {
                Log.d(TAG, "Update downloaded successfully.")
                _isUpdateDownloaded.value = true
            }
            InstallStatus.FAILED -> {
                Log.e(TAG, "Update download failed with error: ${state.installErrorCode()}")
            }
            InstallStatus.CANCELED -> {
                Log.d(TAG, "Update download canceled by user.")
            }
            InstallStatus.DOWNLOADING -> {
                Log.d(TAG, "Downloading update: ${state.bytesDownloaded()} / ${state.totalBytesToDownload()}")
            }
            else -> Unit
        }
    }

    init {
        appUpdateManager.registerListener(installStateUpdatedListener)
    }

    /**
     * Checks for updates from Google Play Store.
     * Uses FLEXIBLE update by default so user can continue using the app while update downloads.
     */
    fun checkForUpdate(activity: Activity, onUpdateAvailable: (() -> Unit)? = null) {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                onUpdateAvailable?.invoke()
                try {
                    appUpdateManager.startUpdateFlow(
                        appUpdateInfo,
                        activity,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start in-app update flow", e)
                }
            }
        }.addOnFailureListener { e ->
            Log.d(TAG, "Check for update failed or unavailable: ${e.message}")
        }
    }

    /**
     * Checks if an update was already downloaded when the app resumes.
     */
    fun onResume(activity: Activity) {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                _isUpdateDownloaded.value = true
            }
        }.addOnFailureListener { e ->
            Log.d(TAG, "Failed to check update info onResume: ${e.message}")
        }
    }

    /**
     * Completes flexible update by restarting the app.
     */
    fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    /**
     * Unregisters the listener to prevent memory leaks.
     */
    fun onDestroy() {
        try {
            appUpdateManager.unregisterListener(installStateUpdatedListener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister installStateUpdatedListener", e)
        }
    }

    companion object {
        private const val TAG = "InAppUpdateManager"
    }
}
