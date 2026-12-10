package com.example.aethervpn.core

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TunnelState { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

data class TunnelStatus(
    val state: TunnelState = TunnelState.DISCONNECTED,
    val message: String? = null,
    val connectedAtMillis: Long? = null,
)

data class TunnelConfig(
    val profileId: String,
    val displayName: String,
    val endpoint: String,
    val parameters: Map<String, String> = emptyMap(),
)

/**
 * Bridge contract between the app and the Aether core.
 *
 * Every implementation must follow these rules:
 *  1. start() publishes CONNECTING synchronously, before it returns.
 *  2. The core must NOT close tunFd. The VPN service owns the descriptor.
 *  3. stop() is idempotent and publishes DISCONNECTED.
 *  4. Failures are published as ERROR with a readable message. Never throw across this boundary.
 */
interface AetherCore {
    val name: String
    val status: StateFlow<TunnelStatus>
    val logs: SharedFlow<String>

    fun start(config: TunnelConfig, tunFd: Int)
    fun stop()

    /** Publishes ERROR for failures outside the core, such as VPN permission or interface setup. */
    fun failWith(message: String)

    /**
     * Lets the core exclude its outbound sockets from the tunnel via VpnService.protect(fd).
     * Required for real tunnels, otherwise the tunnel's own traffic loops back into it.
     */
    fun setSocketProtector(protector: (Int) -> Boolean) {}
}

object AetherCoreFactory {
    /** Swap this for the real Aether implementation. */
    fun create(): AetherCore = SimulatedAetherCore()
}

fun timestamp(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
