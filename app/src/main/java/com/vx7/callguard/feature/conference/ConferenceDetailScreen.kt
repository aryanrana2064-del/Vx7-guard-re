package com.vx7.callguard.feature.conference

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vx7.callguard.core.common.*
import com.vx7.callguard.domain.model.DetectionStatus
import com.vx7.callguard.domain.model.EventType
import com.vx7.callguard.feature.history.SessionViewModel
import com.vx7.callguard.feature.participants.ParticipantCard

fun explain(status: DetectionStatus) = when (status) {
    DetectionStatus.CONFIRMED -> "Android Telecom on this phone exposed a conference."
    DetectionStatus.POSSIBLE -> "Some conference-related evidence appeared, but it is not conclusive."
    DetectionStatus.NORMAL -> "No conference evidence was visible on this phone. A conference created on the other side can be completely invisible here."
    DetectionStatus.UNKNOWN -> "No connected call could be evaluated."
}

@Composable
fun ConferenceDetailScreen(onBack: () -> Unit, onTimeline: () -> Unit, model: SessionViewModel = hiltViewModel()) {
    val session by model.session.collectAsStateWithLifecycle()
    val events by model.events.collectAsStateWithLifecycle()
    val participants by model.participants.collectAsStateWithLifecycle()
    Screen("Detection details", onBack) {
        val s = session
        if (s == null) {
            item { Note("This record is not available.") }
            return@Screen
        }
        item {
            SectionCard("Highest classification in this call") {
                StatusBadge(s.detectionStatus)
                Text(explain(s.detectionStatus))
                InfoRow("Started", Format.dateTime(s.startTime))
                InfoRow("Ended", s.endTime?.let(Format::dateTime) ?: "In progress")
                InfoRow("Talk time", Format.duration(s.duration))
            }
        }
        item {
            SectionCard("Classification evidence") {
                val evidence = events.filter { it.event.type == EventType.CLASSIFICATION || it.event.type == EventType.CONFERENCE_MERGED || it.event.type == EventType.CONFERENCE_SPLIT }
                if (evidence.isEmpty()) Note("No evidence recorded.")
                evidence.forEach {
                    Text(it.event.description)
                    Note("${Format.time(it.event.timestamp)} · confidence ${it.event.confidence.name.lowercase()}")
                }
            }
        }
        item { Button(onTimeline, Modifier.fillMaxWidth()) { Text("Full event timeline") } }
        items(participants.size) { ParticipantCard(participants[it]) }
    }
}
