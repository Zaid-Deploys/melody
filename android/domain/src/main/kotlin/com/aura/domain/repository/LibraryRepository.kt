package com.aura.domain.repository

import com.aura.domain.model.Playlist
import com.aura.domain.model.PlaylistDetails
import com.aura.domain.model.Song

interface LibraryRepository {
    suspend fun getLikedSongs(): Result<List<Song>>
    suspend fun likeSong(songId: String): Result<Boolean>
    suspend fun unlikeSong(songId: String): Result<Boolean>
    suspend fun getPlaylists(): Result<List<Playlist>>
    suspend fun createPlaylist(title: String, description: String?): Result<Playlist>
    suspend fun getPlaylistDetails(id: String): Result<PlaylistDetails>
}
