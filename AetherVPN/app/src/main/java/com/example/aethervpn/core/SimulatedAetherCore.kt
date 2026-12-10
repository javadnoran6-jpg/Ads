package com.example.aethervpn.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Default core used until the real Aether binding is wired in.
 * Endpoints containing "fail" simulate a handshake error, which is useful for testing the error UI.
 */
class SimulatedAetherCore(private val handshakeDelayMs: Long = 1_500L) : AetherCore {

    override val name: String = "Aether (simulated)"

    private val _status = MutableStateFlow(TunnelStatus())
    override val status: StateFlow<TunnelStatus> = _status.asStateFlow()

    private val _logs = MutableSharedFlow<String>(extraBufferCapacity = 128)
    override val logs: SharedFlow<String> = _logs.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    override fun start(config: TunnelConfig, tunFd: Int) {
        job?.cancel()
        _status.value = TunnelStatus(TunnelState.CONNECTING, "Negotiating with ${config.endpoint}")
        emit("connect ${config.displayName} via ${config.endpoint} (fd=$tunFd)")
        job = scope.launch {
            delay(handshakeDelayMs)
            if (config.endpoint.contains("fail", ignoreCase = true)) {
                setError("Handshake rejected by ${config.endpoint}")
                return@launch
            }
            _status.value = TunnelStatus(
                state = TunnelState.CONNECTED,
                message = "Traffic is encrypted",
                connectedAtMillis = System.currentTimeMillis(),
            )
            emit("tunnel established")
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        if (_status.value.state != TunnelState.DISCONNECTED) emit("tunnel closed")
        _status.value = TunnelStatus(TunnelState.DISCONNECTED)
    }

    override fun failWith(message: String) {
        job?.cancel()
        job = null
        setError(message)
    }

    private fun setError(message: String) {
        _status.value = TunnelStatus(TunnelState.ERROR, message)
        emit("error: $message")
    }

    private fun emit(line: String) {
        _logs.tryEmit("${timestamp()}  $line")
    }
}
