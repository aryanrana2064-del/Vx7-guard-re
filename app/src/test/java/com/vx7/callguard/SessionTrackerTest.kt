package com.vx7.callguard

import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.usecase.SessionTracker
import org.junit.Assert.*
import org.junit.Test

class SessionTrackerTest {
    private fun call(id: String, phase: CallPhase) = CallSnapshot(id, phase)

    @Test fun emptyInputDoesNotStartSession() = assertNull(SessionTracker().update(emptyList(), 0))

    @Test fun measuresTalkTimeAndEndsSession() {
        val tracker = SessionTracker()
        assertTrue(tracker.update(listOf(call("a", CallPhase.DIALING)), 1_000)!!.started)
        tracker.update(listOf(call("a", CallPhase.ACTIVE)), 4_000)
        val end = tracker.update(emptyList(), 14_000)!!
        assertTrue(end.ended)
        assertEquals(10_000, end.talkTime)
        assertEquals(DetectionStatus.NORMAL, end.sessionStatus)
    }

    @Test fun neverConnectedStaysUnknown() {
        val tracker = SessionTracker()
        tracker.update(listOf(call("a", CallPhase.RINGING)), 0)
        assertEquals(DetectionStatus.UNKNOWN, tracker.update(emptyList(), 5)!!.sessionStatus)
    }

    @Test fun detectsWaitingHoldAndResume() {
        val tracker = SessionTracker()
        tracker.update(listOf(call("a", CallPhase.ACTIVE)), 0)
        val waiting = tracker.update(listOf(call("a", CallPhase.ACTIVE), call("b", CallPhase.RINGING)), 1)!!
        assertTrue(waiting.events.any { it.type == EventType.CALL_WAITING })
        assertTrue(waiting.multipleCallsBegan)
        val held = tracker.update(listOf(call("a", CallPhase.HOLDING), call("b", CallPhase.ACTIVE)), 2)!!
        assertTrue(held.events.any { it.type == EventType.HELD })
        val resumed = tracker.update(listOf(call("a", CallPhase.ACTIVE)), 3)!!
        assertTrue(resumed.events.any { it.type == EventType.RESUMED })
    }

    @Test fun mergeRaisesStatusOnceAndSplitKeepsHistory() {
        val tracker = SessionTracker()
        tracker.update(listOf(call("a", CallPhase.ACTIVE), call("b", CallPhase.HOLDING)), 0)
        val merged = listOf(
            call("p", CallPhase.ACTIVE).copy(hasConferenceProperty = true, childIds = listOf("a", "b")),
            call("a", CallPhase.ACTIVE).copy(parentId = "p"),
            call("b", CallPhase.ACTIVE).copy(parentId = "p")
        )
        val first = tracker.update(merged, 1)!!
        assertTrue(first.statusRaised)
        assertTrue(first.events.any { it.type == EventType.CONFERENCE_MERGED })
        assertFalse(tracker.update(merged, 2)!!.statusRaised)
        val split = tracker.update(listOf(call("a", CallPhase.ACTIVE), call("b", CallPhase.HOLDING)), 3)!!
        assertTrue(split.events.any { it.type == EventType.CONFERENCE_SPLIT })
        assertEquals(DetectionStatus.CONFIRMED, split.sessionStatus)
    }

    @Test fun nextSessionStartsClean() {
        val tracker = SessionTracker()
        tracker.update(listOf(call("a", CallPhase.ACTIVE).copy(hasConferenceProperty = true)), 0)
        tracker.update(emptyList(), 1)
        assertEquals(DetectionStatus.NORMAL, tracker.update(listOf(call("b", CallPhase.ACTIVE)), 2)!!.sessionStatus)
    }
}
