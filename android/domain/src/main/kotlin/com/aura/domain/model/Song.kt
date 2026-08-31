package com.aura.domain.model

/**
 * Domain-level Song — mirrors the server's `songs` table (Section E of the
 * architecture doc) but contains no network/DB annotations. `data/` maps
 * the network DTO and the Room entity onto this type in both directions.
 */
data class Song(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String?,
    val albumName: String?,
    val genre: String?,
    val language: String?,
    val durationMs: Long,
    val trackNumber: Int?,
    val releaseYear: Int?,
    val isLiked: Boolean,
    val isDownloaded: Boolean,
)
