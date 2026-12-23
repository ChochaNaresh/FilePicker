package com.nareshchocha.filepicker

import android.app.Application
import android.os.Build
import android.os.StrictMode
import com.nareshchocha.filepicker.ads.AppOpenAdManager

class FilePickerApp : Application() {
    /**
     * Created up front but only started once ads may be requested — either from
     * the persisted consent flag on cold start or after the Activity's UMP flow
     * completes (see [com.nareshchocha.filepicker.ads.ConsentManager]).
     * RootActivity owns the full init sequence (initialize → loadInterstitial → start).
     */
    lateinit var appOpenAdManager: AppOpenAdManager
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) enableStrictModeChecks()
        appOpenAdManager = AppOpenAdManager(this)
    }

    /**
     * Debug only: logs any intent that relies on an implicit URI grant
     * (ACTION_SEND, ACTION_IMAGE_CAPTURE, ACTION_VIDEO_CAPTURE with EXTRA_OUTPUT).
     * Apps targeting Android 18 (API 38) no longer get those grants automatically.
     * Filter logcat for "StrictMode" to see violations.
     */
    private fun enableStrictModeChecks() {
        if (Build.VERSION.SDK_INT < API_ANDROID_17) return
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy
                .Builder()
                .detectImplicitUriPermissionGrant()
                .penaltyLog()
                .build()
        )
    }

    private companion object {
        const val API_ANDROID_17 = 37
    }
}
