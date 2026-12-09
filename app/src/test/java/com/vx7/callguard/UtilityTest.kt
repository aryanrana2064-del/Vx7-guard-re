package com.vx7.callguard

import com.vx7.callguard.core.security.BackupCodec
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.usecase.Analytics
import com.vx7.callguard.domain.usecase.CountryCodes
import org.junit.Assert.*
import org.junit.Test

class UtilityTest {
    private val session = CallSession(0, 100, 200, 50, "ENDED", 1, DetectionStatus.POSSIBLE)
    private val backup = listOf(
        BackupSession(
            session,
            listOf(CallEvent(EventType.CALL_STARTED, EvidenceType.CALL_STATE, Confidence.HIGH, 100, "x")),
            listOf(Participant("a", null, "+911234567890", NumberAvailability.AVAILABLE, ContactMatch.NOT_FOUND,
                VerificationStatus.NOT_VERIFIED, "Android Telecom", "+91 (India)"))
        )
    )

    @Test fun backupRoundTrip() =
        assertEquals(backup, BackupCodec.decrypt(BackupCodec.encrypt(backup, "secret-pass".toCharArray()), "secret-pass".toCharArray()))

    @Test(expected = Exception::class) fun wrongPassphraseFails() {
        BackupCodec.decrypt(BackupCodec.encrypt(backup, "secret-pass".toCharArray()), "other-pass".toCharArray())
    }

    @Test(expected = Exception::class) fun tamperedBackupFails() {
        val bytes = BackupCodec.encrypt(backup, "secret-pass".toCharArray())
        bytes[bytes.size - 1] = (bytes.last() + 1).toByte()
        BackupCodec.decrypt(bytes, "secret-pass".toCharArray())
    }

    @Test fun countryCodeNeverGuesses() {
        assertEquals("+91 (India)", CountryCodes.describe("+919876543210"))
        assertEquals("+977 (Nepal)", CountryCodes.describe("+9779812345678"))
        assertNull(CountryCodes.describe("09876543210"))
        assertNull(CountryCodes.describe(null))
    }

    @Test fun analyticsAndRetention() {
        val summary = Analytics.summarize(listOf(session, session.copy(duration = 0, detectionStatus = DetectionStatus.UNKNOWN)), 1)
        assertEquals(2, summary.totalCalls)
        assertEquals(1, summary.possible)
        assertEquals(50, summary.averageTalkMillis)
        assertNull(Analytics.retentionCutoff(1000, 0))
        assertEquals(0L, Analytics.retentionCutoff(86_400_000, 1))
    }
}
