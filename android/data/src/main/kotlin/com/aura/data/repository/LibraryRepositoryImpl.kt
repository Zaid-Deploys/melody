package com.aura.data.repository

import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraApiBaseUrl
import com.aura.core.network.CreatePlaylistRequest
import com.aura.data.mapper.toDomain
import com.aura.domain.model.Playlist
import com.aura.domain.model.Song
import com.aura.domain.repository.LibraryRepository
import javax.inject.Inject

class LibraryRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
    private val baseUrl: AuraApiBaseUrl,
) : LibraryRepository {

    override suspend fun getLikedSongs(): Result<List<Song>> = runCatching {
        val response = apiService.getLikedSongs()
        response.data.songs.map { it.toDomain(baseUrl.value) }
    }

    override suspend fun likeSong(songId: String): Result<Boolean> = runCatching {
        val response = apiService.likeSong(songId)
        response.data.liked
    }

    override suspend fun unlikeSong(songId: String): Result<Boolean> = runCatching {
        val response = apiService.unlikeSong(songId)
        response.data.liked
    }

    override suspend fun getPlaylists(): Result<List<Playlist>> = runCatching {
        val response = apiService.getPlaylists()
        response.data.playlists.map { it.toDomain() }
    }

    override suspend fun createPlaylist(title: String, description: String?): Result<Playlist> = runCatching {
        val response = apiService.createPlaylist(CreatePlaylistRequest(title, description))
        response.data.toDomain()
    }

    override suspend fun getPlaylistDetails(id: String): Result<com.aura.domain.model.PlaylistDetails> = runCatching {
        val response = apiService.getPlaylistDetails(id)
        val playlist = response.data.playlist.toDomain(songCount = response.data.songs.size)
        val songs = response.data.songs.map { it.toDomain(baseUrl.value) }
        com.aura.domain.model.PlaylistDetails(playlist, songs)
    }
}

private fun com.aura.core.network.PlaylistDto.toDomain(songCount: Int = 0) = Playlist(
    id = id,
    ownerUserId = ownerUserId,
    title = title,
    description = description,
    isPublic = isPublic,
    songCount = songCount,
)
