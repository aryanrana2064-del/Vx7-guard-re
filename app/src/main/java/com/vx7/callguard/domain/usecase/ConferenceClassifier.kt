package com.vx7.callguard.domain.usecase

import com.vx7.callguard.domain.model.*

/**
 * Evidence-based classification. Only information exposed by Android Telecom on THIS device
 * is used. NORMAL means "no conference evidence is visible here"; it cannot rule out a
 * conference created on the remote party's phone or inside the carrier network.
 */
object ConferenceClassifier {

    fun classify(calls: List<CallSnapshot>): Classification {
        val live = calls.filter { it.isLive }

        val confirmed = mutableListOf<Evidence>()
        val possible = mutableListOf<Evidence>()
        for (call in live) {
            val children = live.count { it.parentId == call.id || it.id in call.childIds }
            if (call.hasConferenceProperty && !call.hasGenericConferenceProperty) {
                confirmed += Evidence(EvidenceType.CONFERENCE_PROPERTY, "Telecom reports PROPERTY_CONFERENCE on a call")
            }
            if (children >= 2) {
                confirmed += Evidence(EvidenceType.MULTIPLE_CHILD_CALLS, "A call has $children child calls")
            }
            if (call.hasGenericConferenceProperty) {
                possible += Evidence(
                    EvidenceType.GENERIC_CONFERENCE_PROPERTY,
                    "Telecom reports a generic conference without participant management"
                )
            }
            if (children == 1 && !call.hasConferenceProperty) {
                possible += Evidence(EvidenceType.SINGLE_CHILD_CALL, "A call has one child call and no conference property")
            }
        }

        if (confirmed.isNotEmpty()) {
            return Classification(DetectionStatus.CONFIRMED, Confidence.HIGH, confirmed + possible)
        }
        if (possible.isNotEmpty()) {
            val generic = possible.any { it.type == EvidenceType.GENERIC_CONFERENCE_PROPERTY }
            return Classification(DetectionStatus.POSSIBLE, if (generic) Confidence.MEDIUM else Confidence.LOW, possible)
        }

        val connected = live.filter { it.phase == CallPhase.ACTIVE || it.phase == CallPhase.HOLDING }
        if (connected.isEmpty()) {
            return Classification(
                DetectionStatus.UNKNOWN, Confidence.NONE,
                listOf(Evidence(EvidenceType.NO_CONNECTED_CALL, "No connected call to evaluate"))
            )
        }
        val evidence = mutableListOf(
            Evidence(
                EvidenceType.NO_CONFERENCE_EVIDENCE,
                "No conference evidence is exposed to this device. A remote-side conference may still be invisible."
            )
        )
        if (live.size > 1) {
            evidence += Evidence(EvidenceType.MULTIPLE_CALLS_ONLY, "Several separate calls are visible; that alone is not a conference")
        }
        return Classification(DetectionStatus.NORMAL, Confidence.LOW, evidence)
    }
}
