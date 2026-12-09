package com.vx7.callguard.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CallDao {
    @Query("SELECT * FROM call_sessions ORDER BY startTime DESC") fun sessions(): Flow<List<CallSessionEntity>>
    @Query("SELECT * FROM call_sessions WHERE id = :id") fun session(id: Long): Flow<CallSessionEntity?>
    @Query("SELECT * FROM call_sessions") suspend fun allSessions(): List<CallSessionEntity>
    @Insert suspend fun insertSession(session: CallSessionEntity): Long
    @Update suspend fun updateSession(session: CallSessionEntity)
    @Query("UPDATE call_sessions SET endTime = startTime + duration, callState = 'INTERRUPTED' WHERE endTime IS NULL")
    suspend fun closeInterrupted()
    @Query("DELETE FROM call_sessions WHERE startTime < :cutoff AND endTime IS NOT NULL") suspend fun purgeSessions(cutoff: Long)
    @Query("DELETE FROM call_sessions") suspend fun deleteSessions()

    @Insert suspend fun insertEvents(events: List<CallEventEntity>)
    @Query("SELECT * FROM call_events WHERE sessionId = :sessionId ORDER BY timestamp, id") fun events(sessionId: Long): Flow<List<CallEventEntity>>
    @Query("SELECT * FROM call_events WHERE sessionId = :sessionId ORDER BY timestamp, id") suspend fun eventsNow(sessionId: Long): List<CallEventEntity>
    @Query("SELECT * FROM call_events ORDER BY timestamp DESC, id DESC LIMIT :limit") fun recentEvents(limit: Int): Flow<List<CallEventEntity>>
    @Query("SELECT COUNT(DISTINCT sessionId) FROM call_events WHERE eventType = 'MULTIPLE_CALLS'") fun multipleCallSessions(): Flow<Int>

    @Query("SELECT * FROM participants WHERE sessionId = :sessionId AND callId = :callId") suspend fun findParticipant(sessionId: Long, callId: String): ParticipantEntity?
    @Insert suspend fun insertParticipant(participant: ParticipantEntity): Long
    @Update suspend fun updateParticipant(participant: ParticipantEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMetadata(metadata: TelecomMetadataEntity)
    @Transaction @Query("SELECT * FROM participants WHERE sessionId = :sessionId ORDER BY id") fun participants(sessionId: Long): Flow<List<ParticipantWithMetadata>>
    @Transaction @Query("SELECT * FROM participants WHERE sessionId = :sessionId ORDER BY id") suspend fun participantsNow(sessionId: Long): List<ParticipantWithMetadata>
    @Transaction @Query("SELECT * FROM participants ORDER BY id DESC LIMIT 500") fun allParticipants(): Flow<List<ParticipantWithMetadata>>

    @Insert suspend fun insertNotification(notification: NotificationEntity)
    @Query("SELECT * FROM notification_history ORDER BY timestamp DESC LIMIT 500") fun notifications(): Flow<List<NotificationEntity>>
    @Query("DELETE FROM notification_history WHERE timestamp < :cutoff") suspend fun purgeNotifications(cutoff: Long)
    @Query("DELETE FROM notification_history") suspend fun deleteNotifications()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1") fun observe(): Flow<AppSettingsEntity?>
    @Query("SELECT * FROM app_settings WHERE id = 1") suspend fun get(): AppSettingsEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(settings: AppSettingsEntity)
}
