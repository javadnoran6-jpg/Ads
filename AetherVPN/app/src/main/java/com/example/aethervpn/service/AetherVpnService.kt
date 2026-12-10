package com.example.aethervpn.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.aethervpn.core.TunnelConfig
import com.example.aethervpn.core.TunnelState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AetherVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tunnel: ParcelFileDescriptor? = null
    private var watchJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("VPN status")
                .build()
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> handleConnect(intent)
            ACTION_DISCONNECT -> {
                releaseTunnel(stopCore = true)
                finishService()
            }
        }
        return START_NOT_STICKY
    }

    override fun onRevoke() {
        releaseTunnel(stopCore = true)
        finishService()
    }

    override fun onDestroy() {
        releaseTunnel(stopCore = true)
        TunnelController.core.setSocketProtector { false }
        scope.cancel()
        super.onDestroy()
    }

    private fun handleConnect(intent: Intent) {
        val profileId = intent.getStringExtra(EXTRA_PROFILE_ID).orEmpty()
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty().ifBlank { "Aether" }
        val endpoint = intent.getStringExtra(EXTRA_ENDPOINT).orEmpty()

        // Must be called promptly after startForegroundService().
        promoteToForeground(name)

        releaseTunnel(stopCore = true)

        val core = TunnelController.core
        val descriptor = establishInterface(name)
        if (descriptor == null) {
            core.failWith("Android refused the VPN interface. Check that VPN permission is granted.")
            finishService()
            return
        }

        tunnel = descriptor
        core.setSocketProtector { fd -> protect(fd) }
        core.start(
            TunnelConfig(
                profileId = profileId,
                displayName = name,
                endpoint = endpoint,
                parameters = mapOf("mtu" to "1500"),
            ),
            descriptor.fd,
        )

        // The core can fail or drop on its own. Release the interface and stop the service when it does.
        watchJob = scope.launch {
            core.status.collect { status ->
                if (status.state == TunnelState.ERROR || status.state == TunnelState.DISCONNECTED) {
                    releaseTunnel(stopCore = false)
                    finishService()
                }
            }
        }
    }

    private fun promoteToForeground(profileName: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_online)
            .setContentTitle("Aether VPN")
            .setContentText("Securing traffic via $profileName")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun establishInterface(session: String): ParcelFileDescriptor? {
        val ownPackage = packageName
        return try {
            Builder()
                .setSession(session)
                .setMtu(1500)
                .addAddress("10.8.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .setBlocking(false)
                .apply {
                    // Keeps this app's own traffic (including ad SDK requests) off the tunnel.
                    runCatching { addDisallowedApplication(ownPackage) }
                }
                .establish()
        } catch (t: Throwable) {
            null
        }
    }

    private fun releaseTunnel(stopCore: Boolean) {
        watchJob?.cancel()
        watchJob = null
        if (stopCore) TunnelController.core.stop()
        tunnel?.let { runCatching { it.close() } }
        tunnel = null
    }

    private fun finishService() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_CONNECT = "com.example.aethervpn.action.CONNECT"
        const val ACTION_DISCONNECT = "com.example.aethervpn.action.DISCONNECT"
        const val EXTRA_PROFILE_ID = "profile_id"
        const val EXTRA_NAME = "profile_name"
        const val EXTRA_ENDPOINT = "endpoint"

        private const val CHANNEL_ID = "aether_vpn_status"
        private const val NOTIFICATION_ID = 1001
    }
}
