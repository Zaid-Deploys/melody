package com.aura.core.network.dto

import kotlinx.serialization.Serializable

/**
 * Wire-format DTO for the server's song representation. Field names match
 * the server's JSON output exactly (snake_case from Drizzle is camelCase
 * in the JSON layer thanks to Express/Drizzle defaults).
 *
 * This type lives in `core:network` and never leaks into `domain` or
 * `feature` modules — `data/` maps it to domain.Song.
 */
@Serializable
data class SongDto(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String? = null,
    val albumId: String? = null,

    val genre: String? = null,
    val language: String? = null,
    val durationMs: Int,
    val fileKey: String,
    val artworkKey: String? = null,
    val lyricsKey: String? = null,
    val lyricsFormat: String? = null,
    val fileFormat: String,
    val fileSizeBytes: Long,
    val bitrate: Int? = null,
    val sampleRate: Int? = null,
    val releaseYear: Int? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class SongsListResponse(
    val songs: List<SongDto>,
    val nextCursor: String? = null,
)
