package com.aura.domain.model

data class Artist(
    val id: String,
    val name: String,
    val imageUrl: String? = null,
)

data class Album(
    val id: String,
    val title: String,
    val artistId: String,
    val artworkUrl: String? = null,
    val releaseYear: Int? = null,
)

data class SearchResult(
    val songs: List<Song> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
)
