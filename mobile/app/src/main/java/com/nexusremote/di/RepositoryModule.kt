package com.nexusremote.di

import com.nexusremote.data.repositories.FileRepositoryImpl
import com.nexusremote.data.repositories.InputAndScreenRepositoryImpl
import com.nexusremote.data.repositories.PairingRepositoryImpl
import com.nexusremote.data.repositories.RemoteSessionRepositoryImpl
import com.nexusremote.data.repositories.SystemControlRepositoryImpl
import com.nexusremote.domain.repositories.FileRepository
import com.nexusremote.domain.repositories.InputAndScreenRepository
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPairingRepository(impl: PairingRepositoryImpl): PairingRepository

    @Binds
    @Singleton
    abstract fun bindRemoteSessionRepository(impl: RemoteSessionRepositoryImpl): RemoteSessionRepository

    @Binds
    @Singleton
    abstract fun bindInputAndScreenRepository(impl: InputAndScreenRepositoryImpl): InputAndScreenRepository

    @Binds
    @Singleton
    abstract fun bindFileRepository(impl: FileRepositoryImpl): FileRepository

    @Binds
    @Singleton
    abstract fun bindSystemControlRepository(impl: SystemControlRepositoryImpl): SystemControlRepository
}
