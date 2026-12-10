package com.example.aethervpn.ads

import android.util.Log

/** The single wiring point for the ad network. Uses Adivery once an App ID is set, otherwise a no-op. */
object AdRegistry {

    val manager: AdManager by lazy {
        AdManager(
            provider = createProvider(),
            onEvent = { Log.d(TAG, it) },
        )
    }

    private fun createProvider(): AdProvider =
        if (AdiveryConfig.APP_ID.isBlank()) {
            NoOpAdProvider()
        } else {
            AdiveryAdProvider(AdiveryConfig.APP_OPEN_PLACEMENT_ID)
        }

    private const val TAG = "AetherAds"
}
