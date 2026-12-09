package com.vx7.callguard.feature.monitoring

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.telecom.*
import com.vx7.callguard.domain.model.CallPhase
import com.vx7.callguard.domain.model.CallSnapshot
import com.vx7.callguard.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import javax.inject.Inject

/** The call screen a default dialer must provide. Usable over the lock screen. */
@AndroidEntryPoint
class InCallActivity : ComponentActivity() {
    @Inject lateinit var controller: CallController
    @Inject lateinit var monitor: CallMonitor
    @Inject lateinit var sims: SimInfoProvider
    @Inject lateinit var settings: SettingsRepository
    private var proximity: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val power = getSystemService(PowerManager::class.java)
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximity = power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "vx7:incall")
        }
        setContent {
            val prefs by settings.settings.collectAsStateWithLifecycle(null)
            val state by monitor.state.collectAsStateWithLifecycle()
            CallGuardTheme(prefs?.themeMode) {
                LaunchedEffect(state.calls.isEmpty()) {
                    if (state.calls.isEmpty()) {
                        delay(1200)
                        finish()
                    }
                }
                Surface(Modifier.fillMaxSize()) { CallScreen(state) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        proximity?.let { if (!it.isHeld) it.acquire(60 * 60 * 1000L) }
    }

    override fun onPause() {
        proximity?.let { if (it.isHeld) it.release() }
        super.onPause()
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun CallScreen(state: MonitorState) {
        val audio by controller.audio.collectAsStateWithLifecycle()
        val now = rememberNow()
        var keypad by remember { mutableStateOf(false) }
        var typed by remember { mutableStateOf("") }
        val top = state.calls.filter { it.parentId == null }

        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (top.isEmpty()) Text("Call ended", style = MaterialTheme.typography.titleLarge)
            state.classification?.let { StatusBadge(it.status) }
            top.forEach { call -> CallCard(call, state, now) }

            val active = top.firstOrNull { it.phase == CallPhase.ACTIVE } ?: top.firstOrNull { it.phase == CallPhase.DIALING }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(audio.muted, { controller.setMuted(!audio.muted) }, { Text("Mute") })
                FilterChip(audio.speaker, { controller.setSpeaker(!audio.speaker) }, { Text("Speaker") })
                FilterChip(keypad, { keypad = !keypad }, { Text("Keypad") })
                AssistChip({ startActivity(Intent(this@InCallActivity, DialerActivity::class.java)) }, { Text("Add call") })
            }
            if (audio.bluetoothActive) Note("Audio is on Bluetooth")
            if (keypad && active != null) {
                Text(typed, style = MaterialTheme.typography.titleLarge)
                Keypad { digit ->
                    typed += digit
                    controller.dtmf(active.id, digit)
                }
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun CallCard(call: CallSnapshot, state: MonitorState, now: Long) {
        SectionCard {
            val person = state.participants[call.id]
            Text(
                if (call.isConferenceParent) "Conference" else person?.displayName ?: call.number ?: "Number not available",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold
            )
            if (person?.displayName != null && call.number != null) Note(call.number)
            Text(Format.label(call.phase.name))
            if (call.connectTime > 0 && call.phase != CallPhase.RINGING) Note(Format.duration((now - call.connectTime).coerceAtLeast(0)))
            call.simLabel?.let { Note(it) }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (call.phase) {
                    CallPhase.RINGING -> {
                        Button({ controller.answer(call.id) }) { Text("Answer") }
                        EndButton("Decline") { controller.reject(call.id) }
                    }
                    CallPhase.SELECT_ACCOUNT -> {
                        val accounts = remember { sims.accounts() }
                        if (accounts.isEmpty()) Note("Grant phone state permission to choose a SIM.")
                        accounts.forEach { a -> Button({ controller.selectAccount(call.id, a.handle) }) { Text(a.label) } }
                        EndButton("Cancel") { controller.hangUp(call.id) }
                    }
                    else -> {
                        if (call.phase == CallPhase.HOLDING) OutlinedButton({ controller.unhold(call.id) }) { Text("Resume") }
                        else if (call.canHold && call.phase == CallPhase.ACTIVE) OutlinedButton({ controller.hold(call.id) }) { Text("Hold") }
                        if (call.canMerge) OutlinedButton({ controller.merge(call) }) { Text("Merge") }
                        if (call.canSwap) OutlinedButton({ controller.swap(call.id) }) { Text("Swap") }
                        EndButton("End") { controller.hangUp(call.id) }
                    }
                }
            }
            state.calls.filter { it.parentId == call.id }.forEach { child ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(state.participants[child.id]?.displayName ?: child.number ?: "Number not available", Modifier.weight(1f))
                    if (child.canSplit) TextButton({ controller.split(child.id) }) { Text("Split") }
                    TextButton({ controller.hangUp(child.id) }) { Text("Remove") }
                }
            }
        }
    }

    @Composable
    private fun EndButton(text: String, onClick: () -> Unit) {
        Button(onClick, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(text) }
    }
}
