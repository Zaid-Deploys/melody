package com.aura.data.mapper

import com.aura.core.network.dto.UserDto
import com.aura.domain.model.User
import com.aura.domain.model.UserRole

/**
 * Maps the network-layer [UserDto] to the domain-level [User].
 * Keeps serialization details out of the domain module.
 */
fun UserDto.toDomain(): User = User(
    id = id,
    email = email,
    displayName = displayName,
    role = UserRole.fromString(role),
)
