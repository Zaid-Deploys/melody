package com.aura.domain.repository

import com.aura.domain.model.AuthState
import com.aura.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Auth contract — feature:auth depends on this interface, `data/` provides
 * the concrete implementation that talks to the AURA API and persists tokens
 * in DataStore. This keeps Retrofit and DataStore out of the feature module.
 */
interface AuthRepository {

    /** Continuous stream of auth state changes (login, logout, token expiry). */
    val authState: Flow<AuthState>

    /** Email + password registration (Section G). */
    suspend fun register(email: String, password: String, displayName: String): Result<User>

    /** Email + password login. */
    suspend fun login(email: String, password: String): Result<User>

    /** Revokes the current refresh token and clears local session. */
    suspend fun logout()
}
