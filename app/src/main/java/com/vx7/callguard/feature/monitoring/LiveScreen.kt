package com.vx7.callguard.feature.monitoring

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.telecom.CallMonitor
import com.vx7.callguard.feature.conference.explain
import com.vx7.callguard.feature.participants.ParticipantCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class LiveViewModel @Inject constructor(monitor: CallMonitor) : ViewModel() {
    val state = monitor.state
}

@Composable
fun rememberNow(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1000)
            value = System.currentTimeMillis()
        }
    }
    return now
}

@Composable
fun LiveScreen(onBack: () -> Unit, model: LiveViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val state by model.state.collectAsStateWithLifecycle()
    val now = rememberNow()
    Screen("Live monitoring", onBack) {
        val classification = state.classification
        if (state.calls.isEmpty() || classification == null) {
            item { Note("No call in progress.") }
            return@Screen
        }
        item {
            SectionCard("Current evidence") {
                StatusBadge(classification.status)
                Text(explain(classification.status))
                classification.evidence.forEach { Note(it.description) }
                InfoRow("Highest in this call", state.sessionStatus.name)
            }
        }
        items(state.calls.size, key = { state.calls[it].id }) { i ->
            val call = state.calls[i]
            SectionCard(if (call.isConferenceParent) "Conference call" else call.number ?: "Number not available") {
                InfoRow("State", Format.label(call.phase.name))
                InfoRow("Direction", Format.label(call.direction.name))
                InfoRow("SIM", call.simSlot?.let { "Slot $it" } ?: call.simLabel ?: "Not reported")
                if (call.connectTime > 0) InfoRow("Connected for", Format.duration((now - call.connectTime).coerceAtLeast(0)))
                if (call.childIds.isNotEmpty()) InfoRow("Child calls", call.childIds.size.toString())
            }
        }
        items(state.participants.size) { ParticipantCard(state.participants.values.elementAt(it)) }
        item {
            Button({ context.startActivity(Intent(context, InCallActivity::class.java)) }, Modifier.fillMaxWidth()) { Text("Call controls") }
        }
    }
}
