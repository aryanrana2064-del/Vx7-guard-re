package com.vx7.callguard.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.vx7.callguard.data.local.*

@Database(
    entities = [CallSessionEntity::class, CallEventEntity::class, ParticipantEntity::class,
        TelecomMetadataEntity::class, AppSettingsEntity::class, NotificationEntity::class],
    version = 1,
    exportSchema = true
)
abstract class CallGuardDatabase : RoomDatabase() {
    abstract fun callDao(): CallDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "vx7_call_guard.db"

        /**
         * Version 1 is the first schema. Every later version must add its Migration here.
         * Destructive fallback is deliberately not enabled, so user history is never silently wiped.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()
    }
}
