package com.nexusremote.di

import android.content.Context
import androidx.room.Room
import com.nexusremote.data.local.ActivityLogDao
import com.nexusremote.data.local.NexusDatabase
import com.nexusremote.data.local.PairedComputerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideNexusDatabase(@ApplicationContext context: Context): NexusDatabase {
        return Room.databaseBuilder(
            context,
            NexusDatabase::class.java,
            "nexus_mobile.db",
        ).build()
    }

    @Provides
    fun providePairedComputerDao(db: NexusDatabase): PairedComputerDao = db.pairedComputerDao()

    @Provides
    fun provideActivityLogDao(db: NexusDatabase): ActivityLogDao = db.activityLogDao()
}
