package com.example.aethervpn.ads

import android.app.Activity
import android.app.Application
import com.example.aethervpn.core.TunnelState

/**
 * Policy layer for App Open ads.
 *
 * Rules:
 *  - Never while CONNECTING or in ERROR, so tunnel transitions and troubleshooting are never covered.
 *  - Never while another ad is on screen.
 *  - At least [minIntervalMs] between ads, and at most [maxPerSession] per app session.
 *  - An ad that never reports back is released after [AD_TIMEOUT_MS], so ads cannot get stuck.
 *  - Every method returns a safe default instead of throwing.
 */
class AdManager(
    private val provider: AdProvider,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val minIntervalMs: Long = 4 * 60_000L,
    private val maxPerSession: Int = 10,
    private val onEvent: (String) -> Unit = {},
) {
    private var initStarted = false
    private var lastShownAt = 0L
    private var shownCount = 0
    private var pendingFinish: (() -> Unit)? = null
    private var shownAt = 0L

    fun initialize(application: Application) {
        if (initStarted) return
        initStarted = true
        safe(Unit) {
            provider.initialize(application) { ok ->
                onEvent("sdk init ${if (ok) "ok" else "not started"}")
                if (ok) safe(Unit) { provider.prepareAppOpen() }
            }
        }
    }

    fun canShowAppOpen(state: TunnelState): Boolean {
        if (!provider.isInitialized) return false
        if (isBusy()) return false
        if (state == TunnelState.CONNECTING || state == TunnelState.ERROR) return false
        if (shownCount >= maxPerSession) return false
        if (clock() - lastShownAt < minIntervalMs) return false
        return safe(false) { provider.isAppOpenReady() }
    }

    /**
     * Shows an App Open ad if the policy allows it. Returns true only if an ad was presented.
     * [onFinished] runs once after the ad closes and the host activity resumes.
     * When this returns false, [onFinished] is never called.
     */
    fun tryShowAppOpen(
        activity: Activity,
        state: TunnelState,
        onFinished: () -> Unit,
    ): Boolean {
        if (!canShowAppOpen(state)) return false
        val shown = safe(false) { provider.showAppOpen(activity) }
        if (!shown) return false
        pendingFinish = onFinished
        shownAt = clock()
        lastShownAt = shownAt
        shownCount++
        onEvent("app open shown")
        return true
    }

    /** Called by the application when any activity resumes. Closes out an ad once it has been dismissed. */
    fun onHostResumed() {
        val finish = pendingFinish ?: return
        if (clock() - shownAt < MIN_AD_VIEW_MS) return
        pendingFinish = null
        safe(Unit) { provider.prepareAppOpen() }
        safe(Unit) { finish() }
    }

    private fun isBusy(): Boolean {
        if (pendingFinish == null) return false
        if (clock() - shownAt < AD_TIMEOUT_MS) return true
        pendingFinish = null
        return false
    }

    private inline fun <T> safe(default: T, block: () -> T): T =
        try {
            block()
        } catch (t: Throwable) {
            onEvent("ad error: ${t.javaClass.simpleName}")
            default
        }

    private companion object {
        const val MIN_AD_VIEW_MS = 1_000L
        const val AD_TIMEOUT_MS = 120_000L
    }
}
