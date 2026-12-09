package com.vx7.callguard.domain.usecase

import com.vx7.callguard.domain.model.*

data class TrackerUpdate(
    val started: Boolean,
    val events: List<CallEvent>,
    val classification: Classification,
    val sessionStatus: DetectionStatus,
    val statusRaised: Boolean,
    val multipleCallsBegan: Boolean,
    val ended: Boolean,
    val startTime: Long,
    val talkTime: Long,
    val callState: String,
    val simSlot: Int?
)

/**
 * Turns successive Telecom snapshots into a timeline. A session lasts from the first visible
 * call until no live call remains. Not thread safe: call from one thread.
 */
class SessionTracker {
    private var previous: Map<String, CallSnapshot> = emptyMap()
    private var active = false
    private var startTime = 0L
    private var connectedSince: Long? = null
    private var talkTime = 0L
    private var best = DetectionStatus.UNKNOWN
    private var lastStatus: DetectionStatus? = null
    private var simSlot: Int? = null
    private var hadMultiple = false

    fun update(calls: List<CallSnapshot>, now: Long): TrackerUpdate? {
        val live = calls.filter { it.isLive }.associateBy { it.id }
        if (!active && live.isEmpty()) return null

        val started = !active
        if (started) {
            reset()
            active = true
            startTime = now
        }
        val events = mutableListOf<CallEvent>()
        fun event(type: EventType, text: String, evidence: EvidenceType = EvidenceType.CALL_STATE, confidence: Confidence = Confidence.HIGH) {
            events += CallEvent(type, evidence, confidence, now, text)
        }

        for ((id, call) in live) {
            val old = previous[id]
            if (old == null) {
                event(EventType.CALL_STARTED, "${call.direction.name.lowercase().replaceFirstChar { it.uppercase() }} call visible (${call.phase})")
                val othersConnected = previous.values.any { it.id != id && (it.phase == CallPhase.ACTIVE || it.phase == CallPhase.HOLDING) }
                if (call.phase == CallPhase.RINGING && othersConnected) event(EventType.CALL_WAITING, "A second incoming call is waiting")
            } else if (old.phase != call.phase) {
                when {
                    call.phase == CallPhase.HOLDING -> event(EventType.HELD, "Call put on hold")
                    old.phase == CallPhase.HOLDING && call.phase == CallPhase.ACTIVE -> event(EventType.RESUMED, "Call resumed")
                    else -> event(EventType.STATE_CHANGED, "Call state ${old.phase} -> ${call.phase}")
                }
            }
            val oldChildren = old?.childIds?.size ?: 0
            if (call.childIds.size > oldChildren) {
                event(EventType.CONFERENCE_MERGED, "Conference now has ${call.childIds.size} child call(s)", EvidenceType.MULTIPLE_CHILD_CALLS)
            } else if (call.childIds.size < oldChildren) {
                event(EventType.CONFERENCE_SPLIT, "A call left the conference; ${call.childIds.size} child call(s) remain", EvidenceType.MULTIPLE_CHILD_CALLS)
            }
        }
        for (id in previous.keys - live.keys) {
            val old = previous.getValue(id)
            if (old.childIds.isNotEmpty()) event(EventType.CONFERENCE_SPLIT, "Conference call object ended", EvidenceType.MULTIPLE_CHILD_CALLS)
            event(EventType.CALL_REMOVED, "A call ended")
        }

        // Children of a conference are not separate "multiple calls".
        val topLevel = live.values.count { it.parentId == null }
        val multipleBegan = topLevel > 1 && !hadMultiple
        if (multipleBegan) event(EventType.MULTIPLE_CALLS, "$topLevel separate calls are visible", EvidenceType.MULTIPLE_CALLS_ONLY)
        hadMultiple = topLevel > 1

        val classification = ConferenceClassifier.classify(live.values.toList())
        var raised = false
        if (live.isNotEmpty()) {
            if (classification.status != lastStatus) {
                val main = classification.evidence.first()
                event(EventType.CLASSIFICATION, "${classification.status}: ${main.description}", main.type, classification.confidence)
                lastStatus = classification.status
            }
            if (classification.status.rank > best.rank) {
                best = classification.status
                raised = best == DetectionStatus.POSSIBLE || best == DetectionStatus.CONFIRMED
            }
        }

        if (simSlot == null) simSlot = live.values.firstNotNullOfOrNull { it.simSlot }

        val isTalking = live.values.any { it.phase == CallPhase.ACTIVE || it.phase == CallPhase.HOLDING }
        val since = connectedSince
        if (isTalking && since == null) connectedSince = now
        if (!isTalking && since != null) {
            talkTime += now - since
            connectedSince = null
        }
        val total = talkTime + (connectedSince?.let { now - it } ?: 0L)

        val ended = live.isEmpty()
        if (ended) {
            event(EventType.CALL_ENDED, "Monitoring session ended")
            active = false
        }
        previous = live
        val state = if (ended) "ENDED" else live.values.map { it.phase.name }.distinct().sorted().joinToString("+")
        return TrackerUpdate(started, events, classification, best, raised, multipleBegan, ended, startTime, total, state, simSlot)
    }

    private fun reset() {
        previous = emptyMap()
        connectedSince = null
        talkTime = 0
        best = DetectionStatus.UNKNOWN
        lastStatus = null
        simSlot = null
        hadMultiple = false
    }
}
