package com.aura.domain.model

data class Playlist(
    val id: String,
    val ownerUserId: String,
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = false,
    val songCount: Int = 0,
)
