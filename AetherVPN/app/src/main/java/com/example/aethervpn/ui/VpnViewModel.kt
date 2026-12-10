package com.example.aethervpn.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aethervpn.core.AetherCore
import com.example.aethervpn.core.TunnelStatus
import com.example.aethervpn.core.timestamp
import com.example.aethervpn.data.ProfileRepository
import com.example.aethervpn.data.VpnProfile
import com.example.aethervpn.service.TunnelController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VpnUiState(
    val status: TunnelStatus = TunnelStatus(),
    val profiles: List<VpnProfile> = ProfileRepository.profiles,
    val selected: VpnProfile = ProfileRepository.profiles.first(),
    val unlockedIds: Set<String> = emptySet(),
    val logs: List<String> = emptyList(),
    val sheetOpen: Boolean = false,
    val logsExpanded: Boolean = false,
)

class VpnViewModel(application: Application) : AndroidViewModel(application) {

    private val core: AetherCore = TunnelController.core
    private val _ui = MutableStateFlow(VpnUiState())
    val uiState: StateFlow<VpnUiState> = _ui.asStateFlow()

    /** Profile IDs the user tapped while locked. The screen answers with an App Open ad. */
    private val _unlockRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val unlockRequests: SharedFlow<String> = _unlockRequests.asSharedFlow()

    init {
        viewModelScope.launch {
            core.status.collect { status -> _ui.update { it.copy(status = status) } }
        }
        viewModelScope.launch {
            core.logs.collect { line -> appendLog(line) }
        }
    }

    fun connectNow() {
        val profile = _ui.value.selected
        addAppLog("Connecting to ${profile.name}")
        TunnelController.connect(getApplication(), profile)
    }

    fun disconnect() {
        // Disconnect is never gated by ads.
        addAppLog("Disconnect requested")
        TunnelController.disconnect(getApplication())
    }

    fun openProfiles() = _ui.update { it.copy(sheetOpen = true) }

    fun dismissProfiles() = _ui.update { it.copy(sheetOpen = false) }

    fun toggleLogs() = _ui.update { it.copy(logsExpanded = !it.logsExpanded) }

    fun selectProfile(profile: VpnProfile) {
        val current = _ui.value
        if (profile.id == current.selected.id) {
            dismissProfiles()
            return
        }
        if (profile.premium && profile.id !in current.unlockedIds) {
            _unlockRequests.tryEmit(profile.id)
            return
        }
        applySelection(profile)
    }

    /** Called after the App Open ad for a locked server has been dismissed. */
    fun onUnlockAdFinished(profileId: String) {
        _ui.update { it.copy(unlockedIds = it.unlockedIds + profileId) }
        ProfileRepository.profiles.firstOrNull { it.id == profileId }?.let { applySelection(it) }
    }

    fun onUnlockUnavailable() {
        addAppLog("Premium server ad not ready. Try again shortly.")
    }

    fun addAppLog(message: String) = appendLog("${timestamp()} [app] $message")

    private fun applySelection(profile: VpnProfile) {
        val live = _ui.value.status.state.let { state ->
            state == com.example.aethervpn.core.TunnelState.CONNECTED ||
                state == com.example.aethervpn.core.TunnelState.CONNECTING
        }
        _ui.update { it.copy(selected = profile, sheetOpen = false) }
        addAppLog("Server set to ${profile.name}")
        if (live) {
            TunnelController.disconnect(getApplication())
            TunnelController.connect(getApplication(), profile)
        }
    }

    private fun appendLog(line: String) {
        _ui.update { it.copy(logs = (it.logs + line).takeLast(MAX_LOGS)) }
    }

    private companion object {
        const val MAX_LOGS = 200
    }
}
