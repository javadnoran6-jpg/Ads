package com.example.aethervpn.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aethervpn.ads.AdRegistry
import com.example.aethervpn.core.TunnelState
import com.example.aethervpn.core.TunnelStatus
import com.example.aethervpn.service.TunnelController
import com.example.aethervpn.ui.components.ConnectOrb
import com.example.aethervpn.ui.components.LogsCard
import com.example.aethervpn.ui.components.ProfileSelectorCard
import com.example.aethervpn.ui.components.ProfileSheet
import com.example.aethervpn.ui.components.SessionTimer
import com.example.aethervpn.ui.components.StatusPill
import com.example.aethervpn.ui.components.stateColor
import com.example.aethervpn.ui.glass.AmbientBackground
import com.example.aethervpn.ui.glass.GlassCard

@Composable
fun VpnScreen(viewModel: VpnViewModel = viewModel()) {
    val ui by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val latestState by rememberUpdatedState(ui.status.state)
    val accent by animateColorAsState(
        targetValue = stateColor(ui.status.state),
        animationSpec = tween(durationMillis = 700),
        label = "accent",
    )

    val vpnPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.connectNow()
        } else {
            viewModel.addAppLog("VPN permission was declined")
        }
    }

    // Ad requests run here because they need an Activity. Nothing in this loop blocks user input.
    LaunchedEffect(viewModel) {
        viewModel.unlockRequests.collect { profileId ->
            val shown = activity != null && AdRegistry.manager.tryShowAppOpen(
                activity = activity,
                state = latestState,
                onFinished = { viewModel.onUnlockAdFinished(profileId) },
            )
            if (!shown) viewModel.onUnlockUnavailable()
        }
    }

    val onToggle: () -> Unit = {
        when (ui.status.state) {
            TunnelState.CONNECTING, TunnelState.CONNECTED -> viewModel.disconnect()
            TunnelState.DISCONNECTED, TunnelState.ERROR -> {
                val prepare = VpnService.prepare(context)
                if (prepare != null) vpnPermission.launch(prepare) else viewModel.connectNow()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground(accent = accent)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AETHER",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp,
                    color = Color.White,
                )
                Text(
                    text = "Secure tunnel · ${TunnelController.core.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }

            Spacer(Modifier.height(24.dp))

            ConnectOrb(state = ui.status.state, color = accent, onClick = onToggle)

            Spacer(Modifier.height(12.dp))
            StatusPill(state = ui.status.state)
            Spacer(Modifier.height(10.dp))
            SessionTimer(connectedAtMillis = ui.status.connectedAtMillis)
            Spacer(Modifier.height(20.dp))

            StatusCard(status = ui.status, onRetry = onToggle)

            Spacer(Modifier.height(14.dp))

            ProfileSelectorCard(
                profile = ui.selected,
                onClick = viewModel::openProfiles,
            )

            Spacer(Modifier.height(14.dp))

            LogsCard(
                logs = ui.logs,
                expanded = ui.logsExpanded,
                onToggle = viewModel::toggleLogs,
            )
        }

        if (ui.sheetOpen) {
            ProfileSheet(
                profiles = ui.profiles,
                selectedId = ui.selected.id,
                unlockedIds = ui.unlockedIds,
                onSelect = viewModel::selectProfile,
                onDismiss = viewModel::dismissProfiles,
            )
        }
    }
}

@Composable
private fun StatusCard(status: TunnelStatus, onRetry: () -> Unit) {
    val color = stateColor(status.state)
    GlassCard(modifier = Modifier.fillMaxWidth(), glow = color) {
        Text(
            text = headline(status.state),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = status.message ?: defaultMessage(status.state),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.75f),
        )
        if (status.state == TunnelState.ERROR) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Retry connection",
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.2f))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                color = color,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private fun headline(state: TunnelState): String = when (state) {
    TunnelState.DISCONNECTED -> "Not protected"
    TunnelState.CONNECTING -> "Connecting…"
    TunnelState.CONNECTED -> "Protected"
    TunnelState.ERROR -> "Connection failed"
}

private fun defaultMessage(state: TunnelState): String = when (state) {
    TunnelState.DISCONNECTED -> "Tap connect to secure your traffic."
    TunnelState.CONNECTING -> "Negotiating the secure tunnel."
    TunnelState.CONNECTED -> "Your traffic is encrypted."
    TunnelState.ERROR -> "Something went wrong. Check diagnostics for details."
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
