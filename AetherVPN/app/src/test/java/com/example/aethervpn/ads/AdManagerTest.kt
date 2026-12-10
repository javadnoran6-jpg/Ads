package com.example.aethervpn.ads

import android.app.Activity
import android.app.Application
import com.example.aethervpn.core.TunnelState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeProvider(
    override val isInitialized: Boolean,
    private val ready: Boolean,
) : AdProvider {
    override fun initialize(application: Application, onResult: (success: Boolean) -> Unit) = onResult(true)
    override fun prepareAppOpen() = Unit
    override fun isAppOpenReady(): Boolean = ready
    override fun showAppOpen(activity: Activity): Boolean = false
}

class AdManagerTest {

    @Test
    fun uninitializedProviderNeverShows() {
        val manager = AdManager(FakeProvider(isInitialized = false, ready = true))
        assertFalse(manager.canShowAppOpen(TunnelState.DISCONNECTED))
    }

    @Test
    fun neverShowsDuringConnectingOrError() {
        val manager = AdManager(FakeProvider(isInitialized = true, ready = true))
        assertFalse(manager.canShowAppOpen(TunnelState.CONNECTING))
        assertFalse(manager.canShowAppOpen(TunnelState.ERROR))
    }

    @Test
    fun showsWhenIdleAndReady() {
        val manager = AdManager(FakeProvider(isInitialized = true, ready = true))
        assertTrue(manager.canShowAppOpen(TunnelState.CONNECTED))
        assertTrue(manager.canShowAppOpen(TunnelState.DISCONNECTED))
    }

    @Test
    fun skipsWhenNotReady() {
        val manager = AdManager(FakeProvider(isInitialized = true, ready = false))
        assertFalse(manager.canShowAppOpen(TunnelState.CONNECTED))
    }
}
