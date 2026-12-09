package com.vx7.callguard.data.repository

import androidx.room.withTransaction
import com.vx7.callguard.core.database.CallGuardDatabase
import com.vx7.callguard.core.security.FieldCipher
import com.vx7.callguard.data.local.*
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.repository.CallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallRepositoryImpl @Inject constructor(
    private val db: CallGuardDatabase,
    private val cipher: FieldCipher
) : CallRepository {
    private val dao = db.callDao()

    override fun sessions() = dao.sessions().map { list -> list.map { it.toDomain() } }
    override fun session(id: Long) = dao.session(id).map { it?.toDomain() }
    override fun events(sessionId: Long) = dao.events(sessionId).map { list -> list.map { it.toStored() } }
    override fun recentEvents(limit: Int) = dao.recentEvents(limit).map { list -> list.map { it.toStored() } }
    override fun participants(sessionId: Long): Flow<List<Participant>> =
        dao.participants(sessionId).map { list -> list.map { it.toDomain() } }.flowOn(Dispatchers.Default)
    override fun allParticipants(): Flow<List<Participant>> =
        dao.allParticipants().map { list -> list.map { it.toDomain() } }.flowOn(Dispatchers.Default)
    override fun multipleCallSessionCount() = dao.multipleCallSessions()
    override fun notifications() = dao.notifications().map { list ->
        list.map { NotificationRecord(it.id, it.sessionId, it.title, it.message, it.timestamp) }
    }

    override suspend fun createSession(session: CallSession) = dao.insertSession(session.toEntity())
    override suspend fun updateSession(session: CallSession) = dao.updateSession(session.toEntity())

    override suspend fun addEvents(sessionId: Long, events: List<CallEvent>) {
        if (events.isNotEmpty()) dao.insertEvents(events.map { it.toEntity(sessionId) })
    }

    /** Inserts or updates a participant. Returns true when it was seen for the first time. */
    override suspend fun saveParticipant(sessionId: Long, participant: Participant): Boolean = withContext(Dispatchers.Default) {
        db.withTransaction {
            val existing = dao.findParticipant(sessionId, participant.callId)
            val entity = ParticipantEntity(
                id = existing?.id ?: 0,
                sessionId = sessionId,
                callId = participant.callId,
                displayName = cipher.encrypt(participant.displayName),
                phoneNumber = cipher.encrypt(participant.phoneNumber),
                numberAvailability = participant.numberAvailability.name,
                contactMatchStatus = participant.contactMatch.name,
                verificationStatus = participant.verification.name,
                infoSource = participant.infoSource
            )
            val id = if (existing == null) dao.insertParticipant(entity) else entity.id.also { dao.updateParticipant(entity) }
            if (participant.countryCode != null) {
                dao.insertMetadata(
                    TelecomMetadataEntity(
                        participantId = id, operator = null, countryCode = participant.countryCode, circle = null,
                        source = "ITU E.164 prefix of the number shown by Telecom", verifiedAt = System.currentTimeMillis()
                    )
                )
            }
            existing == null
        }
    }

    override suspend fun addNotification(sessionId: Long?, title: String, message: String, timestamp: Long) =
        dao.insertNotification(NotificationEntity(sessionId = sessionId, title = title, message = message, timestamp = timestamp))

    override suspend fun closeInterruptedSessions() = dao.closeInterrupted()

    override suspend fun purgeBefore(cutoff: Long) {
        dao.purgeSessions(cutoff)
        dao.purgeNotifications(cutoff)
    }

    override suspend fun deleteAll() {
        db.withTransaction {
            dao.deleteSessions()
            dao.deleteNotifications()
        }
    }

    override suspend fun exportBackup(): List<BackupSession> = withContext(Dispatchers.Default) {
        dao.allSessions().map { s ->
            BackupSession(
                s.toDomain(),
                dao.eventsNow(s.id).map { it.toStored().event },
                dao.participantsNow(s.id).map { it.toDomain() }
            )
        }
    }

    /** Merges a backup; sessions with an already-present start time are skipped. */
    override suspend fun importBackup(data: List<BackupSession>): Int = db.withTransaction {
        val known = dao.allSessions().map { it.startTime }.toHashSet()
        var added = 0
        for (item in data) {
            if (!known.add(item.session.startTime)) continue
            val id = createSession(item.session.copy(id = 0))
            addEvents(id, item.events)
            item.participants.forEach { saveParticipant(id, it) }
            added++
        }
        added
    }

    private fun CallSessionEntity.toDomain() =
        CallSession(id, startTime, endTime, duration, callState, simSlot, enumValueOf<DetectionStatus>(detectionStatus))

    private fun CallSession.toEntity() =
        CallSessionEntity(id, startTime, endTime, duration, callState, simSlot, detectionStatus.name)

    private fun CallEvent.toEntity(sessionId: Long) = CallEventEntity(
        sessionId = sessionId, eventType = type.name, evidenceType = evidence.name,
        confidence = confidence.name, timestamp = timestamp, description = description
    )

    private fun CallEventEntity.toStored() = StoredEvent(
        id, sessionId, CallEvent(enumValueOf<EventType>(eventType), enumValueOf<EvidenceType>(evidenceType),
            enumValueOf<Confidence>(confidence), timestamp, description)
    )

    private fun ParticipantWithMetadata.toDomain() = with(participant) {
        Participant(
            callId = callId,
            displayName = cipher.decrypt(displayName),
            phoneNumber = cipher.decrypt(phoneNumber),
            numberAvailability = enumValueOf<NumberAvailability>(numberAvailability),
            contactMatch = enumValueOf<ContactMatch>(contactMatchStatus),
            verification = enumValueOf<VerificationStatus>(verificationStatus),
            infoSource = infoSource,
            countryCode = metadata?.countryCode,
            id = id,
            sessionId = sessionId
        )
    }
}
