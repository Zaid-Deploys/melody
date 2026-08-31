package com.aura.data.di

import com.aura.data.repository.SongRepositoryImpl
import com.aura.domain.repository.SongRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt module that wires data-layer implementations to domain-layer
 * interfaces. Feature modules depend on the interfaces; this module
 * tells Hilt which concrete class to inject.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindSongRepository(impl: SongRepositoryImpl): SongRepository
}
