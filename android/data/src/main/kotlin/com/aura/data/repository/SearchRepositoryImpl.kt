package com.aura.data.repository

import com.aura.core.network.AlbumDto
import com.aura.core.network.ArtistDto
import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraApiBaseUrl
import com.aura.data.mapper.toDomain
import com.aura.domain.model.Album
import com.aura.domain.model.Artist
import com.aura.domain.model.SearchResult
import com.aura.domain.repository.SearchRepository
import javax.inject.Inject

class SearchRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
    private val baseUrl: AuraApiBaseUrl,
) : SearchRepository {

    override suspend fun search(
        query: String?,
        genre: String?,
        language: String?,
    ): Result<SearchResult> = runCatching {
        val response = apiService.search(
            query = query?.ifBlank { null },
            genre = genre?.ifBlank { null },
            language = language?.ifBlank { null },
        )

        SearchResult(
            songs = response.data.songs.map { it.toDomain(baseUrl.value) },
            artists = response.data.artists.map { it.toDomain(baseUrl.value) },
            albums = response.data.albums.map { it.toDomain(baseUrl.value) },
        )
    }

    override suspend fun getArtists(): Result<List<Artist>> = runCatching {
        val response = apiService.getArtists()
        response.data.artists.map { it.toDomain(baseUrl.value) }
    }
}

private fun ArtistDto.toDomain(baseUrl: String) = Artist(
    id = id,
    name = name,
    imageUrl = if (imageKey != null) "${baseUrl.removeSuffix("/")}/api/v1/artists/$id/image" else null,
)

private fun AlbumDto.toDomain(baseUrl: String) = Album(
    id = id,
    title = title,
    artistId = artistId,
    artworkUrl = if (artworkKey != null) "${baseUrl.removeSuffix("/")}/api/v1/albums/$id/artwork" else null,
    releaseYear = releaseYear,
)
