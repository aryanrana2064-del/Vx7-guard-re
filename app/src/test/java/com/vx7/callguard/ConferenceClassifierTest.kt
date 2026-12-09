package com.vx7.callguard

import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.usecase.ConferenceClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

class ConferenceClassifierTest {
    private fun call(id: String, phase: CallPhase = CallPhase.ACTIVE) = CallSnapshot(id, phase)
    private fun status(vararg calls: CallSnapshot) = ConferenceClassifier.classify(calls.toList()).status

    @Test fun noCallsIsUnknown() = assertEquals(DetectionStatus.UNKNOWN, status())

    @Test fun ringingOnlyIsUnknown() = assertEquals(DetectionStatus.UNKNOWN, status(call("a", CallPhase.RINGING)))

    @Test fun singleActiveCallIsNormal() = assertEquals(DetectionStatus.NORMAL, status(call("a")))

    @Test fun twoSeparateCallsAreNotAConference() =
        assertEquals(DetectionStatus.NORMAL, status(call("a"), call("b", CallPhase.HOLDING)))

    @Test fun conferencePropertyIsConfirmed() =
        assertEquals(DetectionStatus.CONFIRMED, status(call("a").copy(hasConferenceProperty = true)))

    @Test fun twoChildrenAreConfirmed() = assertEquals(
        DetectionStatus.CONFIRMED,
        status(call("p").copy(childIds = listOf("a", "b")), call("a").copy(parentId = "p"), call("b").copy(parentId = "p"))
    )

    @Test fun genericConferenceIsOnlyPossible() = assertEquals(
        DetectionStatus.POSSIBLE,
        status(call("a").copy(hasConferenceProperty = true, hasGenericConferenceProperty = true))
    )

    @Test fun singleChildIsPossible() = assertEquals(
        DetectionStatus.POSSIBLE,
        status(call("p").copy(childIds = listOf("a")), call("a").copy(parentId = "p"))
    )

    @Test fun disconnectedConferenceIsIgnored() = assertEquals(
        DetectionStatus.UNKNOWN,
        status(call("a", CallPhase.DISCONNECTED).copy(hasConferenceProperty = true))
    )
}
