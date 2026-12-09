package com.vx7.callguard.core.telecom

import android.util.Log
import com.vx7.callguard.core.notifications.AlertNotifier
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.repository.CallRepository
import com.vx7.callguard.domain.repository.SettingsRepository
import com.vx7.callguard.domain.usecase.Analytics
import com.vx7.callguard.domain.usecase.CountryCodes
import com.vx7.callguard.domain.usecase.SessionTracker
import com.vx7.callguard.domain.usecase.TrackerUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class MonitorState(
    val calls: List<CallSnapshot> = emptyList(),
    val participants: Map<String, Participant> = emptyMap(),
    val classification: Classification? = null,
    val sessionStatus: DetectionStatus = DetectionStatus.UNKNOWN,
    val serviceConnected: Boolean = false,
    val lastTelecomEvent: Long? = null,
    val lastError: String? = null
)

/**
 * Single consumer of Telecom snapshots: publishes live state, then persists and notifies on one
 * background coroutine so that database writes keep the order in which Telecom reported them.
 */
@Singleton
class CallMonitor @Inject constructor(
    private val calls: CallRepository,
    private val settings: SettingsRepository,
    private val contacts: ContactLookup,
    private val notifier: AlertNotifier
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tracker = SessionTracker()
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val mutableState = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = mutableState

    private var sessionId = 0L
    private val participants = mutableMapOf<String, Participant>()

    init {
        scope.launch {
            for (task in queue) {
                try {
                    task()
                } catch (e: Exception) {
                    Log.e("CallMonitor", "Could not record call data", e)
                    mutableState.update { it.copy(lastError = e.javaClass.simpleName + ": " + e.message) }
                }
            }
        }
        queue.trySend {
            calls.closeInterruptedSessions()
            applyRetention()
        }
    }

    fun setServiceConnected(connected: Boolean) {
        mutableState.update { it.copy(serviceConnected = connected) }
    }

    /** Must be called on the main thread. */
    fun onSnapshot(snapshot: List<CallSnapshot>) {
        val now = System.currentTimeMillis()
        val update = tracker.update(snapshot, now) ?: return
        mutableState.update {
            it.copy(
                calls = snapshot.filter { call -> call.isLive },
                participants = if (update.ended || update.started) emptyMap() else it.participants,
                classification = if (update.ended) null else update.classification,
                sessionStatus = if (update.ended) DetectionStatus.UNKNOWN else update.sessionStatus,
                lastTelecomEvent = now
            )
        }
        queue.trySend { record(snapshot, update, now) }
    }

    private suspend fun record(snapshot: List<CallSnapshot>, update: TrackerUpdate, now: Long) {
        val session = CallSession(
            id = 0, startTime = update.startTime, endTime = if (update.ended) now else null, duration = update.talkTime,
            callState = update.callState, simSlot = update.simSlot, detectionStatus = update.sessionStatus
        )
        if (update.started) {
            participants.clear()
            sessionId = calls.createSession(session)
        } else {
            calls.updateSession(session.copy(id = sessionId))
        }
        calls.addEvents(sessionId, update.events)

        // A conference parent is a container, not a person.
        for (call in snapshot.filter { it.isLive && !it.isConferenceParent }) {
            val participant = describe(call)
            if (participants[call.id] == participant) continue
            participants[call.id] = participant
            if (calls.saveParticipant(sessionId, participant)) {
                val text = if (participant.phoneNumber != null) "Participant number provided by Telecom"
                else "Participant visible; number ${participant.numberAvailability.name.lowercase().replace('_', ' ')}"
                calls.addEvents(sessionId, listOf(CallEvent(EventType.PARTICIPANT_AVAILABLE, EvidenceType.CALL_STATE, Confidence.HIGH, now, text)))
            }
        }
        val seen = participants.toMap()
        if (!update.ended) mutableState.update { if (it.calls.isEmpty()) it else it.copy(participants = seen) }

        alert(update, now)
        if (update.ended) applyRetention()
    }

    private fun describe(call: CallSnapshot): Participant {
        val (match, contactName) = contacts.lookup(call.number)
        val source = buildList {
            add("Android Telecom")
            if (contactName != null) add("device contacts")
            else if (call.networkName != null) add("network caller name")
        }.joinToString(" + ")
        return Participant(
            callId = call.id, displayName = contactName ?: call.networkName, phoneNumber = call.number,
            numberAvailability = call.numberAvailability, contactMatch = match, verification = call.verification,
            infoSource = source, countryCode = CountryCodes.describe(call.number)
        )
    }

    private suspend fun alert(update: TrackerUpdate, now: Long) {
        val prefs = settings.current()
        suspend fun send(title: String, message: String) {
            calls.addNotification(sessionId, title, message, now)
            if (prefs.notificationsEnabled) notifier.alert(title, message, sessionId, prefs)
        }
        if (update.statusRaised) {
            if (update.sessionStatus == DetectionStatus.CONFIRMED) {
                send("Conference confirmed", update.classification.evidence.first().description)
            } else {
                send("Possible conference", update.classification.evidence.first().description)
            }
        }
        if (update.multipleCallsBegan) send("Multiple calls", "More than one separate call is visible. This alone is not a conference.")
        if (prefs.callStatusAlerts) {
            val changes = update.events.filter {
                it.type == EventType.CALL_WAITING || it.type == EventType.HELD || it.type == EventType.RESUMED || it.type == EventType.CALL_ENDED
            }
            changes.forEach { send("Call status", it.description) }
        }
    }

    private suspend fun applyRetention() {
        Analytics.retentionCutoff(System.currentTimeMillis(), settings.current().retentionDays)?.let { calls.purgeBefore(it) }
    }
}
