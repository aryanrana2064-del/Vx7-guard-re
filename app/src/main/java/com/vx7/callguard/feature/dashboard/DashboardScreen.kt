package com.vx7.callguard.feature.dashboard

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.core.telecom.CallMonitor
import com.vx7.callguard.domain.repository.CallRepository
import com.vx7.callguard.feature.history.SessionCard
import com.vx7.callguard.feature.monitoring.DialerActivity
import com.vx7.callguard.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(monitor: CallMonitor, repository: CallRepository) : ViewModel() {
    val live = monitor.state
    val sessions = repository.sessions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun DashboardScreen(open: (String) -> Unit, model: DashboardViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val live by model.live.collectAsStateWithLifecycle()
    val sessions by model.sessions.collectAsStateWithLifecycle()
    val isDialer = rememberOnResume { Permissions.isDefaultDialer(context) }

    Screen("VX7 Call Guard") {
        item {
            SectionCard(if (isDialer) "Monitoring ready" else "Monitoring inactive") {
                Note(
                    if (isDialer) "Calls are evaluated while VX7 is your phone app."
                    else "VX7 is not the default phone app, so Android provides no call details."
                )
                if (!isDialer) Button({ open(Routes.PERMISSIONS) }) { Text("Fix setup") }
                Button({ context.startActivity(Intent(context, DialerActivity::class.java)) }) { Text("Open dialer") }
            }
        }
        item {
            SectionCard("Live call") {
                if (live.calls.isEmpty()) Note("No call in progress.")
                else {
                    InfoRow("Visible calls", live.calls.size.toString())
                    StatusBadge(live.sessionStatus)
                }
                TextButton({ open(Routes.LIVE) }) { Text("Open live monitoring") }
            }
        }
        item {
            SectionCard("Explore") {
                NavRow(Icons.Outlined.People, "Participants", "Numbers and names Telecom exposed") { open(Routes.PARTICIPANTS) }
                NavRow(Icons.Outlined.Notifications, "Notifications", "Alert history") { open(Routes.NOTIFICATIONS) }
                NavRow(Icons.Outlined.SimCard, "SIM information", "Your own SIMs") { open(Routes.SIM) }
                NavRow(Icons.Outlined.MonitorHeart, "Diagnostics", "Monitoring health") { open(Routes.DIAGNOSTICS) }
            }
        }
        item { Text("Recent activity", style = MaterialTheme.typography.titleMedium) }
        if (sessions.isEmpty()) item { Note("No monitored calls yet.") }
        items(sessions.take(5).size) { i -> SessionCard(sessions[i], Modifier.clickable { open(Routes.conference(sessions[i].id)) }) }
    }
}
