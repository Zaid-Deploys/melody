package com.aura.data.repository

import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraTokenStore
import com.aura.core.network.dto.LoginRequest
import com.aura.core.network.dto.LogoutRequest
import com.aura.core.network.dto.RegisterRequest
import com.aura.core.network.dto.toUserFacingMessage
import com.aura.data.mapper.toDomain
import com.aura.domain.model.AuthState
import com.aura.domain.model.User
import com.aura.domain.model.UserRole
import com.aura.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete auth implementation — bridges the AURA API and DataStore token
 * persistence with the domain layer contract. Feature modules only see
 * [AuthRepository]; this class is bound via Hilt in DataModule.
 *
 * Login / register both follow the same pattern:
 * 1. Call the server endpoint
 * 2. Persist tokens + user info in AuraTokenStore
 * 3. Return the domain User
 *
 * The [authState] Flow is derived from the token store, so the navigation
 * guard and UI automatically recompose on session changes.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuraApiService,
    private val tokenStore: AuraTokenStore,
) : AuthRepository {

    override val authState: Flow<AuthState> = tokenStore.cachedUser.map { cached ->
        if (cached != null) {
            AuthState.Authenticated(
                User(
                    id = cached.id,
                    email = cached.email,
                    displayName = cached.displayName,
                    role = UserRole.fromString(cached.role),
                )
            )
        } else {
            AuthState.Unauthenticated
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        displayName: String,
    ): Result<User> = runCatching {
        val response = api.register(RegisterRequest(email, password, displayName))
        val auth = response.data
        tokenStore.saveSession(
            accessToken = auth.accessToken,
            refreshToken = auth.refreshToken,
            userId = auth.user.id,
            email = auth.user.email,
            displayName = auth.user.displayName,
            role = auth.user.role,
        )
        auth.user.toDomain()
    }.recoverCatching { throw Exception(it.toUserFacingMessage()) }

    override suspend fun login(email: String, password: String): Result<User> = runCatching {
        val response = api.login(LoginRequest(email, password))
        val auth = response.data
        tokenStore.saveSession(
            accessToken = auth.accessToken,
            refreshToken = auth.refreshToken,
            userId = auth.user.id,
            email = auth.user.email,
            displayName = auth.user.displayName,
            role = auth.user.role,
        )
        auth.user.toDomain()
    }.recoverCatching { throw Exception(it.toUserFacingMessage()) }

    override suspend fun logout() {
        try {
            val refreshToken = tokenStore.currentRefreshToken()
            if (refreshToken != null) {
                api.logout(LogoutRequest(refreshToken))
            }
        } catch (_: Exception) {
            // Best-effort server-side logout — clear locally regardless.
        } finally {
            tokenStore.clearSession()
        }
    }
}

