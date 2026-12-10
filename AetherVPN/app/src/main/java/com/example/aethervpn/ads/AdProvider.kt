package com.example.aethervpn.ads

import android.app.Activity
import android.app.Application

/**
 * SDK-agnostic ad interface. The rest of the app depends only on this, so the ad network can change
 * without touching UI or policy code. Every method must be safe to call before initialization,
 * and implementations must never throw.
 */
interface AdProvider {
    val isInitialized: Boolean

    /** Initializes the SDK. onResult is called exactly once with the outcome. */
    fun initialize(application: Application, onResult: (success: Boolean) -> Unit)

    /** Requests an App Open ad for the configured placement. */
    fun prepareAppOpen()

    fun isAppOpenReady(): Boolean

    /** Returns true only if an App Open ad was actually presented. */
    fun showAppOpen(activity: Activity): Boolean
}
