package com.aura.domain.model

/**
 * Domain-level User — mirrors the server's `users` table (Section E) but
 * stripped of password hashes and internal timestamps. Network DTOs and Room
 * entities map onto this; feature modules never see anything heavier.
 */
data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
)

enum class UserRole {
    USER, ADMIN;

    companion object {
        fun fromString(value: String): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: USER
    }
}
