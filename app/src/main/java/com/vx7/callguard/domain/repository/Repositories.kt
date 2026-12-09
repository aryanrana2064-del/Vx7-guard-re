package com.vx7.callguard.domain.repository

import com.vx7.callguard.domain.model.*
import kotlinx.coroutines.flow.Flow

interface CallRepository {
    fun sessions(): Flow<List<CallSession>>
    fun session(id: Long): Flow<CallSession?>
    fun events(sessionId: Long): Flow<List<StoredEvent>>
    fun recentEvents(limit: Int): Flow<List<StoredEvent>>
    fun participants(sessionId: Long): Flow<List<Participant>>
    fun allParticipants(): Flow<List<Participant>>
    fun multipleCallSessionCount(): Flow<Int>
    fun notifications(): Flow<List<NotificationRecord>>

    suspend fun createSession(session: CallSession): Long
    suspend fun updateSession(session: CallSession)
    suspend fun addEvents(sessionId: Long, events: List<CallEvent>)
    suspend fun saveParticipant(sessionId: Long, participant: Participant): Boolean
    suspend fun addNotification(sessionId: Long?, title: String, message: String, timestamp: Long)
    suspend fun closeInterruptedSessions()
    suspend fun purgeBefore(cutoff: Long)
    suspend fun deleteAll()
    suspend fun exportBackup(): List<BackupSession>
    suspend fun importBackup(data: List<BackupSession>): Int
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun current(): AppSettings
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
