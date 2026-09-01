package com.aura.data.repository

import com.aura.core.network.AlbumDto
import com.aura.core.network.ArtistDto
import com.aura.core.network.AuraApiService
import com.aura.data.mapper.toDomain
import com.aura.domain.model.Album
import com.aura.domain.model.Artist
import com.aura.domain.model.SearchResult
import com.aura.domain.repository.SearchRepository
import javax.inject.Inject

class SearchRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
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
            songs = response.data.songs.map { it.toDomain() },
            artists = response.data.artists.map { it.toDomain() },
            albums = response.data.albums.map { it.toDomain() },
        )
    }
}

private fun ArtistDto.toDomain() = Artist(
    id = id,
    name = name,
    imageUrl = imageKey,
)

private fun AlbumDto.toDomain() = Album(
    id = id,
    title = title,
    artistId = artistId,
    artworkUrl = artworkKey,
    releaseYear = releaseYear,
)
