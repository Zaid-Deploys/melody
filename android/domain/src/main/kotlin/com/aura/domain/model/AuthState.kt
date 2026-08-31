package com.aura.domain.model

/**
 * Observable auth state — the app's navigation guard and per-screen UI both
 * key off this to decide whether to show the auth flow or the main app shell.
 *
 * This is emitted as a Flow from AuthRepository so the UI recomposes
 * automatically on login/logout without manual invalidation.
 */
sealed interface AuthState {
    /** Initial state while DataStore is being read on cold start. */
    data object Loading : AuthState

    /** A valid session exists. */
    data class Authenticated(val user: User) : AuthState

    /** No session — show login/register flow. */
    data object Unauthenticated : AuthState
}
