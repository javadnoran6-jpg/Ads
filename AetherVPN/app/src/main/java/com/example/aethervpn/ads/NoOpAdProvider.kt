package com.example.aethervpn.ads

import android.app.Activity
import android.app.Application

/** Fallback used when the Adivery App ID is not set. Every call is a safe no-op. */
class NoOpAdProvider : AdProvider {
    override val isInitialized: Boolean = false

    override fun initialize(application: Application, onResult: (success: Boolean) -> Unit) = onResult(false)

    override fun prepareAppOpen() = Unit

    override fun isAppOpenReady(): Boolean = false

    override fun showAppOpen(activity: Activity): Boolean = false
}
