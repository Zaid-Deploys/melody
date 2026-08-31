package com.aura.app.di

import com.aura.app.BuildConfig
import com.aura.core.network.AuraApiBaseUrl
import com.aura.core.network.AuraTokenProvider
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
 * AuraTokenProvider is a stub until Phase 7 auth screen is wired — it
 * returns null (no token), which means requests hit the server without auth.
 * This is fine for initial bring-up since we'll be testing against a dev
 * server where we can register/login first.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideBaseUrl(): AuraApiBaseUrl = AuraApiBaseUrl(BuildConfig.AURA_API_BASE_URL)

    @Provides
    @Singleton
    fun provideTokenProvider(): AuraTokenProvider = object : AuraTokenProvider {
        // Returns null until the auth flow is implemented and persists tokens.
        // The AuraAuthInterceptor handles null gracefully (sends the request
        // without an Authorization header).
        override fun currentAccessToken(): String? = null
    }
}
