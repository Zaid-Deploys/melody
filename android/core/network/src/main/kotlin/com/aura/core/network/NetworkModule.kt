package com.aura.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import javax.inject.Singleton

/**
 * The ONLY place the AURA API base URL is referenced (Section 28). Every
 * Retrofit service interface is built from the single `Retrofit` instance
 * provided here — nothing else in the app should construct its own client
 * or hardcode a URL.
 *
 * `AuraApiBaseUrl` is a plain string injected via BuildConfig from the app
 * module, so debug builds hit a local dev server and release builds hit the
 * real AURA server without any code change — and, later, the same mechanism
 * lets a user point their installed app at their own J7 Prime server instead
 * of AWS, if we choose to expose that as a setting.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuraAuthInterceptor,
        authenticator: AuraTokenAuthenticator,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(authenticator)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, baseUrl: AuraApiBaseUrl, json: Json): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl.value)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuraApiService(retrofit: Retrofit): AuraApiService {
        return retrofit.create(AuraApiService::class.java)
    }
}

/** Wrapper so Hilt can inject a plain base-URL string without ambiguity. */
data class AuraApiBaseUrl(val value: String)
