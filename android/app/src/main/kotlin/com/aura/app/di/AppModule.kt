package com.aura.app.di

import com.aura.app.BuildConfig
import com.aura.core.network.AuraApiBaseUrl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * App-level Hilt bindings that bridge BuildConfig values into the DI graph.
 *
 * AuraApiBaseUrl comes from the app module's buildConfigField — debug builds
 * hit the local dev server (10.0.2.2:4000), release builds hit the real
 * AURA server. This is the single config point from Section 28.
 *
 * AuraTokenProvider is now bound in DataModule (via AuraTokenStore) — the
 * stub that was here is no longer needed.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideBaseUrl(): AuraApiBaseUrl = AuraApiBaseUrl(BuildConfig.AURA_API_BASE_URL)
}

