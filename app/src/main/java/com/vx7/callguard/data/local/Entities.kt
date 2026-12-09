package com.vx7.callguard.data.local

import androidx.room.*

@Entity(tableName = "call_sessions", indices = [Index("startTime"), Index("detectionStatus")])
data class CallSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long?,
    val duration: Long,
    val callState: String,
    val simSlot: Int?,
    val detectionStatus: String
)

@Entity(
    tableName = "call_events",
    foreignKeys = [ForeignKey(entity = CallSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("timestamp"), Index("eventType")]
)
data class CallEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val eventType: String,
    val evidenceType: String,
    val confidence: String,
    val timestamp: Long,
    val description: String
)

/** displayName and phoneNumber hold Android Keystore encrypted text. */
@Entity(
    tableName = "participants",
    foreignKeys = [ForeignKey(entity = CallSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index(value = ["sessionId", "callId"], unique = true)]
)
data class ParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val callId: String,
    val displayName: String?,
    val phoneNumber: String?,
    val numberAvailability: String,
    val contactMatchStatus: String,
    val verificationStatus: String,
    val infoSource: String
)

@Entity(
    tableName = "telecom_metadata",
    foreignKeys = [ForeignKey(entity = ParticipantEntity::class, parentColumns = ["id"], childColumns = ["participantId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["participantId"], unique = true)]
)
data class TelecomMetadataEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val participantId: Long,
    val operator: String?,
    val countryCode: String?,
    val circle: String?,
    val source: String,
    val verifiedAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val notificationsEnabled: Boolean,
    val vibrationEnabled: Boolean,
    val soundEnabled: Boolean,
    val silentMode: Boolean,
    val callStatusAlerts: Boolean,
    val vibrationStyle: String,
    val darkMode: String,
    val biometricLock: Boolean,
    val retentionDays: Int,
    val onboardingDone: Boolean
)

@Entity(tableName = "notification_history", indices = [Index("timestamp")])
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long?,
    val title: String,
    val message: String,
    val timestamp: Long
)

data class ParticipantWithMetadata(
    @Embedded val participant: ParticipantEntity,
    @Relation(parentColumn = "id", entityColumn = "participantId") val metadata: TelecomMetadataEntity?
)
