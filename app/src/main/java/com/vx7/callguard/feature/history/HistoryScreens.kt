package com.vx7.callguard.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.domain.model.CallSession
import com.vx7.callguard.domain.model.DetectionStatus
import com.vx7.callguard.domain.repository.CallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(repository: CallRepository) : ViewModel() {
    val sessions = repository.sessions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@HiltViewModel
class SessionViewModel @Inject constructor(handle: SavedStateHandle, repository: CallRepository) : ViewModel() {
    private val id: Long = checkNotNull(handle.get<Long>("sessionId"))
    private val sharing = SharingStarted.WhileSubscribed(5000)
    val session = repository.session(id).stateIn(viewModelScope, sharing, null)
    val events = repository.events(id).stateIn(viewModelScope, sharing, emptyList())
    val participants = repository.participants(id).stateIn(viewModelScope, sharing, emptyList())
}

@Composable
fun SessionCard(session: CallSession, modifier: Modifier = Modifier) {
    Box(modifier) {
        SectionCard(Format.dateTime(session.startTime)) {
            InfoRow("Talk time", Format.duration(session.duration))
            InfoRow("State", Format.label(session.callState))
            InfoRow("SIM", session.simSlot?.let { "Slot $it" } ?: "Not reported")
            StatusBadge(session.detectionStatus)
        }
    }
}

@Composable
fun HistoryScreen(onSession: (Long) -> Unit, model: HistoryViewModel = hiltViewModel()) {
    val sessions by model.sessions.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<DetectionStatus?>(null) }
    val shown = sessions.filter { filter == null || it.detectionStatus == filter }
    Screen("Call history") {
        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(filter == null, { filter = null }, { Text("All") })
                DetectionStatus.entries.forEach { s -> FilterChip(filter == s, { filter = s }, { Text(Format.label(s.name)) }) }
            }
        }
        if (shown.isEmpty()) item { Note("No records.") }
        items(shown.size, key = { shown[it].id }) { i -> SessionCard(shown[i], Modifier.clickable { onSession(shown[i].id) }) }
    }
}

@Composable
fun TimelineScreen(onBack: () -> Unit, model: SessionViewModel = hiltViewModel()) {
    val events by model.events.collectAsStateWithLifecycle()
    Screen("Event timeline", onBack) {
        if (events.isEmpty()) item { Note("No events.") }
        items(events.size, key = { events[it].id }) { i ->
            val e = events[i].event
            SectionCard(Format.label(e.type.name)) {
                Text(e.description)
                Note("${Format.time(e.timestamp)} · ${Format.label(e.evidence.name)} · confidence ${e.confidence.name.lowercase()}")
            }
        }
    }
}
