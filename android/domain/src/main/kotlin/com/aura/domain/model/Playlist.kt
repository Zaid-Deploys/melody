package com.aura.domain.model

data class Playlist(
    val id: String,
    val ownerUserId: String,
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = false,
    val songCount: Int = 0,
)

data class PlaylistDetails(
    val playlist: Playlist,
    val songs: List<Song> = emptyList(),
)
