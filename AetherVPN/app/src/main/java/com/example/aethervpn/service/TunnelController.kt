package com.example.aethervpn.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.aethervpn.core.AetherCore
import com.example.aethervpn.core.AetherCoreFactory
import com.example.aethervpn.data.VpnProfile

/**
 * App-facing facade. The UI calls this instead of touching the service or the core directly.
 * The service and the UI share one process-wide core instance.
 */
object TunnelController {

    val core: AetherCore by lazy { AetherCoreFactory.create() }

    fun connect(context: Context, profile: VpnProfile) {
        val intent = Intent(context, AetherVpnService::class.java)
            .setAction(AetherVpnService.ACTION_CONNECT)
            .putExtra(AetherVpnService.EXTRA_PROFILE_ID, profile.id)
            .putExtra(AetherVpnService.EXTRA_NAME, profile.name)
            .putExtra(AetherVpnService.EXTRA_ENDPOINT, profile.endpoint)

        runCatching { ContextCompat.startForegroundService(context, intent) }
            .onFailure { core.failWith("Could not start the VPN service: ${it.message}") }
    }

    fun disconnect(context: Context) {
        val intent = Intent(context, AetherVpnService::class.java)
            .setAction(AetherVpnService.ACTION_DISCONNECT)

        runCatching { context.startService(intent) }
            .onFailure { core.stop() }
    }
}
