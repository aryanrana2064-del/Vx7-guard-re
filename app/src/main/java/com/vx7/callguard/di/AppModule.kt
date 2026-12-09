package com.vx7.callguard.di

import android.content.Context
import androidx.room.Room
import com.vx7.callguard.core.database.CallGuardDatabase
import com.vx7.callguard.data.local.SettingsDao
import com.vx7.callguard.data.repository.CallRepositoryImpl
import com.vx7.callguard.data.repository.SettingsRepositoryImpl
import com.vx7.callguard.domain.repository.CallRepository
import com.vx7.callguard.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): CallGuardDatabase =
        Room.databaseBuilder(context, CallGuardDatabase::class.java, CallGuardDatabase.NAME)
            .addMigrations(*CallGuardDatabase.MIGRATIONS)
            .build()

    @Provides
    fun settingsDao(db: CallGuardDatabase): SettingsDao = db.settingsDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun calls(impl: CallRepositoryImpl): CallRepository
    @Binds abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
}
