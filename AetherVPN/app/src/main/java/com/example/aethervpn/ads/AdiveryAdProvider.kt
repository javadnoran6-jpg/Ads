package com.example.aethervpn.ads

import android.app.Activity
import android.app.Application
import com.adivery.sdk.Adivery

/**
 * Adivery implementation of [AdProvider] for App Open ads.
 * Every SDK call is wrapped in try/catch so a failing ad request never crashes the app.
 */
class AdiveryAdProvider(private val placementId: String) : AdProvider {

    private var appContext: Application? = null
    private var sdkReady = false
    private var prepared = false

    override val isInitialized: Boolean
        get() = sdkReady

    override fun initialize(application: Application, onResult: (success: Boolean) -> Unit) {
        val ok = try {
            Adivery.configure(application, AdiveryConfig.APP_ID)
            true
        } catch (t: Throwable) {
            false
        }
        appContext = application
        sdkReady = ok
        onResult(ok)
    }

    override fun prepareAppOpen() {
        val context = appContext ?: return
        if (!sdkReady) return
        prepared = try {
            Adivery.prepareAppOpenAd(context, placementId)
            true
        } catch (t: Throwable) {
            false
        }
    }

    override fun isAppOpenReady(): Boolean = sdkReady && prepared

    override fun showAppOpen(activity: Activity): Boolean {
        if (!isAppOpenReady()) return false
        return try {
            Adivery.showAppOpenAd(activity, placementId)
            prepared = false
            true
        } catch (t: Throwable) {
            false
        }
    }
}
