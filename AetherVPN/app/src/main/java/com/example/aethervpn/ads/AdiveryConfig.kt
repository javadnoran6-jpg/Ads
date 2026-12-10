package com.example.aethervpn.ads

/**
 * Adivery credentials.
 *
 * APP_ID: paste your Adivery App ID between the quotes. While it is blank, the SDK is never
 * initialized and the app uses the no-op provider, so nothing crashes and no ads show.
 *
 * APP_OPEN_PLACEMENT_ID: App Open / Return-to-App placement used by AdManager.
 */
object AdiveryConfig {
    const val APP_ID: String = ""
    const val APP_OPEN_PLACEMENT_ID: String = "D5061cd0-eeba-462e-8ed9-c1864beb8d70"
}
