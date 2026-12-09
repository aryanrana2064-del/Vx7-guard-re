package com.vx7.callguard.domain.model

enum class DetectionStatus(val rank: Int) { UNKNOWN(0), NORMAL(1), POSSIBLE(2), CONFIRMED(3) }

enum class Confidence { NONE, LOW, MEDIUM, HIGH }

enum class CallPhase { NEW, SELECT_ACCOUNT, DIALING, RINGING, ACTIVE, HOLDING, DISCONNECTING, DISCONNECTED, OTHER }

enum class CallDirection { INCOMING, OUTGOING, UNKNOWN }

enum class NumberAvailability { AVAILABLE, RESTRICTED, PAYPHONE, NOT_PROVIDED }

enum class VerificationStatus { PASSED, FAILED, NOT_VERIFIED, NOT_SUPPORTED }

enum class ContactMatch { MATCHED, NOT_FOUND, PERMISSION_MISSING, NO_NUMBER }

enum class EvidenceType {
    CONFERENCE_PROPERTY,
    GENERIC_CONFERENCE_PROPERTY,
    MULTIPLE_CHILD_CALLS,
    SINGLE_CHILD_CALL,
    MULTIPLE_CALLS_ONLY,
    NO_CONFERENCE_EVIDENCE,
    NO_CONNECTED_CALL,
    CALL_STATE
}

enum class EventType {
    CALL_STARTED, STATE_CHANGED, CALL_WAITING, MULTIPLE_CALLS, HELD, RESUMED,
    CONFERENCE_MERGED, CONFERENCE_SPLIT, PARTICIPANT_AVAILABLE, CLASSIFICATION, CALL_REMOVED, CALL_ENDED
}

/** Immutable view of one call, built only from values Android Telecom exposes. */
data class CallSnapshot(
    val id: String,
    val phase: CallPhase,
    val direction: CallDirection = CallDirection.UNKNOWN,
    val parentId: String? = null,
    val childIds: List<String> = emptyList(),
    val hasConferenceProperty: Boolean = false,
    val hasGenericConferenceProperty: Boolean = false,
    val number: String? = null,
    val numberAvailability: NumberAvailability = NumberAvailability.NOT_PROVIDED,
    val networkName: String? = null,
    val verification: VerificationStatus = VerificationStatus.NOT_SUPPORTED,
    val simSlot: Int? = null,
    val simLabel: String? = null,
    val connectTime: Long = 0L,
    val canHold: Boolean = false,
    val canMerge: Boolean = false,
    val canSwap: Boolean = false,
    val canSplit: Boolean = false
) {
    val isConferenceParent: Boolean
        get() = hasConferenceProperty || hasGenericConferenceProperty || childIds.isNotEmpty()
    val isLive: Boolean
        get() = phase != CallPhase.DISCONNECTED && phase != CallPhase.DISCONNECTING
}

data class Evidence(val type: EvidenceType, val description: String)

data class Classification(
    val status: DetectionStatus,
    val confidence: Confidence,
    val evidence: List<Evidence>
)

data class CallEvent(
    val type: EventType,
    val evidence: EvidenceType,
    val confidence: Confidence,
    val timestamp: Long,
    val description: String
)

data class Participant(
    val callId: String,
    val displayName: String?,
    val phoneNumber: String?,
    val numberAvailability: NumberAvailability,
    val contactMatch: ContactMatch,
    val verification: VerificationStatus,
    val infoSource: String,
    val countryCode: String?,
    val id: Long = 0,
    val sessionId: Long = 0
)

data class CallSession(
    val id: Long,
    val startTime: Long,
    val endTime: Long?,
    val duration: Long,
    val callState: String,
    val simSlot: Int?,
    val detectionStatus: DetectionStatus
)

data class StoredEvent(val id: Long, val sessionId: Long, val event: CallEvent)

data class NotificationRecord(val id: Long, val sessionId: Long?, val title: String, val message: String, val timestamp: Long)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class VibrationStyle(val pattern: LongArray) {
    SHORT(longArrayOf(0, 200)),
    DOUBLE(longArrayOf(0, 200, 150, 200)),
    LONG(longArrayOf(0, 700))
}

data class AppSettings(
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val silentMode: Boolean = false,
    val callStatusAlerts: Boolean = false,
    val vibrationStyle: VibrationStyle = VibrationStyle.DOUBLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricLock: Boolean = false,
    val retentionDays: Int = 90,
    val onboardingDone: Boolean = false
)
