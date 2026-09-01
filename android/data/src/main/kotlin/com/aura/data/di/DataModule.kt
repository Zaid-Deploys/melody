package com.aura.data.di

import com.aura.core.network.AuraTokenProvider
import com.aura.core.network.AuraTokenStore
import com.aura.data.repository.AuthRepositoryImpl
import com.aura.data.repository.SongRepositoryImpl
import com.aura.domain.repository.AuthRepository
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

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindDownloadRepository(impl: com.aura.data.repository.DownloadRepositoryImpl): com.aura.domain.repository.DownloadRepository

    @Binds
    abstract fun bindLibraryRepository(impl: com.aura.data.repository.LibraryRepositoryImpl): com.aura.domain.repository.LibraryRepository

    @Binds
    abstract fun bindAdminRepository(impl: com.aura.data.repository.AdminRepositoryImpl): com.aura.domain.repository.AdminRepository

    @Binds
    abstract fun bindSearchRepository(impl: com.aura.data.repository.SearchRepositoryImpl): com.aura.domain.repository.SearchRepository

    @Binds
    abstract fun bindLyricsRepository(impl: com.aura.data.repository.LyricsRepositoryImpl): com.aura.domain.repository.LyricsRepository

    @Binds
    abstract fun bindRecommendationRepository(impl: com.aura.data.repository.RecommendationRepositoryImpl): com.aura.domain.repository.RecommendationRepository

    /** AuraTokenStore implements AuraTokenProvider — interceptor gets real tokens now. */
    @Binds
    abstract fun bindTokenProvider(impl: AuraTokenStore): AuraTokenProvider
}
