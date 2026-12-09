package com.vx7.callguard.data.repository

import com.vx7.callguard.data.local.AppSettingsEntity
import com.vx7.callguard.data.local.SettingsDao
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(private val dao: SettingsDao) : SettingsRepository {
    private val mutex = Mutex()

    override val settings = dao.observe().map { it?.toDomain() ?: AppSettings() }

    override suspend fun current() = dao.get()?.toDomain() ?: AppSettings()

    override suspend fun update(transform: (AppSettings) -> AppSettings) = mutex.withLock {
        dao.put(transform(current()).toEntity())
    }

    private fun AppSettingsEntity.toDomain() = AppSettings(
        notificationsEnabled, vibrationEnabled, soundEnabled, silentMode, callStatusAlerts,
        enumValueOf<VibrationStyle>(vibrationStyle), enumValueOf<ThemeMode>(darkMode), biometricLock, retentionDays, onboardingDone
    )

    private fun AppSettings.toEntity() = AppSettingsEntity(
        1, notificationsEnabled, vibrationEnabled, soundEnabled, silentMode, callStatusAlerts,
        vibrationStyle.name, themeMode.name, biometricLock, retentionDays, onboardingDone
    )
}
