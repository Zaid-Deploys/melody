package com.aura.data.di

import com.aura.domain.repository.DownloadRepository
import com.aura.domain.repository.SongRepository
import com.aura.domain.usecase.GetSongUseCase
import com.aura.domain.usecase.GetStreamUrlUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides use cases that wrap repositories. Kept in the `data` module
 * because the `domain` module is pure Kotlin (no Hilt/Android dependencies),
 * so use case classes there cannot carry [@Inject] constructors.
 */
@Module
@InstallIn(SingletonComponent::class)
object PlaybackUseCasesModule {

    @Provides
    @Singleton
    fun provideGetStreamUrlUseCase(
        songRepo: SongRepository,
        downloadRepo: DownloadRepository,
    ): GetStreamUrlUseCase = GetStreamUrlUseCase(songRepo, downloadRepo)

    @Provides
    @Singleton
    fun provideGetSongUseCase(repo: SongRepository): GetSongUseCase =
        GetSongUseCase(repo)
}
