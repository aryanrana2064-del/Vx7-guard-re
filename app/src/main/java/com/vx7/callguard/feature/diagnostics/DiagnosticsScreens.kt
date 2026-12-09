package com.vx7.callguard.feature.diagnostics

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.core.telecom.CallMonitor
import com.vx7.callguard.core.telecom.SimInfoProvider
import com.vx7.callguard.domain.model.DetectionStatus
import com.vx7.callguard.domain.repository.CallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(monitor: CallMonitor, repository: CallRepository, val sims: SimInfoProvider) : ViewModel() {
    val live = monitor.state
    val observed = repository.sessions().map { list -> list.size to list.count { it.detectionStatus == DetectionStatus.CONFIRMED } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)
}

private fun yesNo(value: Boolean) = if (value) "Yes" else "No"

@Composable
fun SimScreen(onBack: () -> Unit, model: DiagnosticsViewModel = hiltViewModel()) {
    val sims = rememberOnResume { model.sims.activeSims() }
    Screen("SIM information", onBack) {
        if (sims.isEmpty()) item { Note("No SIM details available. Check that a SIM is inserted and phone state permission is granted.") }
        items(sims.size) { i ->
            val sim = sims[i]
            SectionCard("SIM slot ${sim.slot}") {
                InfoRow("Name", sim.displayName.ifBlank { "Not reported" })
                InfoRow("Operator", sim.carrier.ifBlank { "Not reported" })
                InfoRow("SIM country", sim.countryIso.ifBlank { "Not reported" })
                InfoRow("Source", "Android SubscriptionManager")
                InfoRow("Read at", Format.dateTime(System.currentTimeMillis()))
            }
        }
        item { Note("These are your own SIMs. A SIM's operator or original circle is not anyone's current location, and numbers may be ported.") }
    }
}

@Composable
fun CompatibilityScreen(onBack: () -> Unit, model: DiagnosticsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val observed by model.observed.collectAsStateWithLifecycle()
    Screen("Device compatibility", onBack) {
        item {
            SectionCard("This device") {
                InfoRow("Model", "${Build.MANUFACTURER} ${Build.MODEL}")
                InfoRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                InfoRow("Telephony hardware", yesNo(context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)))
                InfoRow("Dialer role offered", yesNo(Permissions.dialerRoleAvailable(context)))
                InfoRow("Active SIMs", model.sims.activeSims().size.toString())
                InfoRow("Number verification", if (Build.VERSION.SDK_INT >= 30) "API available" else "Needs Android 11+")
                InfoRow("SIM slot per call", if (Build.VERSION.SDK_INT >= 30) "API available" else "Label only")
            }
        }
        item {
            SectionCard("Observed here") {
                InfoRow("Calls monitored", observed.first.toString())
                InfoRow("Confirmed conferences", observed.second.toString())
                Note(
                    if (observed.second > 0) "This device and carrier have exposed a conference at least once."
                    else "Not yet observed. To test, merge two calls yourself and check the result."
                )
            }
        }
        item { Note("Conference visibility depends on the phone maker, Android version and carrier. A conference created by the other party is usually not exposed.") }
    }
}

@Composable
fun DiagnosticsScreen(onBack: () -> Unit, open: () -> Unit, model: DiagnosticsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val live by model.live.collectAsStateWithLifecycle()
    val tick = rememberOnResume { System.nanoTime() }
    val checks = remember(tick) {
        listOf("Default phone app" to Permissions.isDefaultDialer(context)) +
            Permissions.runtime.map { it.title to Permissions.granted(context, it.permission) } +
            listOf(
                "Notifications enabled" to Permissions.notificationsAllowed(context),
                "Battery optimisation exempt" to Permissions.ignoringBatteryOptimizations(context)
            )
    }
    Screen("Monitoring diagnostics", onBack) {
        item { SectionCard("Checks") { checks.forEach { InfoRow(it.first, yesNo(it.second)) } } }
        item {
            SectionCard("Telecom service") {
                InfoRow("Bound now", yesNo(live.serviceConnected))
                InfoRow("Last call event", live.lastTelecomEvent?.let(Format::dateTime) ?: "None since app start")
                InfoRow("Recording error", live.lastError ?: "None")
                Note("Android binds the service only while a call exists, so 'No' is normal when idle.")
            }
        }
        item { Button(open) { Text("Permission setup") } }
        item {
            OutlinedButton({ context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) { Text("Battery settings") }
        }
    }
}
