package com.aura.core.network

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_auth")

/**
 * DataStore-backed token storage (Section G). Implements [AuraTokenProvider]
 * so the auth interceptor can grab the current access token synchronously,
 * and exposes suspend functions for the auth repository to persist/clear
 * tokens after login/logout/refresh.
 *
 * Tokens are stored in Preferences DataStore — for a personal music platform
 * with ~5 users, this is appropriate. EncryptedSharedPreferences would add
 * complexity without meaningful security benefit here (the attacker model
 * is "someone with ADB access to an unlocked phone", at which point they
 * already own the device).
 */
@Singleton
class AuraTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : AuraTokenProvider {

    private val dataStore get() = context.authDataStore

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val USER_ROLE = stringPreferencesKey("user_role")
    }

    // -- AuraTokenProvider (called synchronously by the interceptor) --

    override fun currentAccessToken(): String? = runBlocking {
        dataStore.data.first()[Keys.ACCESS_TOKEN]
    }

    // -- Suspend functions for AuthRepositoryImpl --

    fun currentRefreshToken(): String? = runBlocking {
        dataStore.data.first()[Keys.REFRESH_TOKEN]
    }

    /** Observe whether a session exists (used by the auth guard). */
    val hasSession: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ACCESS_TOKEN] != null
    }

    /** Read cached user info without a network call. */
    data class CachedUser(
        val id: String,
        val email: String,
        val displayName: String,
        val role: String,
    )

    val cachedUser: Flow<CachedUser?> = dataStore.data.map { prefs ->
        val id = prefs[Keys.USER_ID] ?: return@map null
        CachedUser(
            id = id,
            email = prefs[Keys.USER_EMAIL] ?: "",
            displayName = prefs[Keys.USER_DISPLAY_NAME] ?: "",
            role = prefs[Keys.USER_ROLE] ?: "USER",
        )
    }

    /** Persist tokens + user info after login/register. */
    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        email: String,
        displayName: String,
        role: String,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_EMAIL] = email
            prefs[Keys.USER_DISPLAY_NAME] = displayName
            prefs[Keys.USER_ROLE] = role
        }
    }

    /** Update only tokens after a refresh (user info doesn't change). */
    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    /** Clear everything on logout. */
    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }
}
