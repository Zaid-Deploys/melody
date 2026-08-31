package com.aura.core.common

/**
 * Shared result wrapper. Repositories in `data/` return this instead of
 * throwing, so every feature module handles the ONLINE / OFFLINE /
 * SERVER_UNAVAILABLE distinction from Section 25 the same way instead of
 * each screen inventing its own error handling.
 */
sealed interface AuraResult<out T> {
    data class Success<T>(val data: T) : AuraResult<T>
    data class Error(val reason: AuraErrorReason, val message: String? = null) : AuraResult<Nothing>
}

enum class AuraErrorReason {
    NO_INTERNET,
    SERVER_UNAVAILABLE,
    UNAUTHORIZED,
    NOT_FOUND,
    UNKNOWN,
}
