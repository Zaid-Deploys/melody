package com.aura.data.mapper

import com.aura.core.network.dto.SongDto
import com.aura.domain.model.Song

/**
 * Maps the network DTO to the domain Song model. The domain model is
 * framework-agnostic (no Retrofit/Room annotations) — this mapper is
 * the only place that knows about both types.
 *
 * `artistName` and `albumName` are not included in the flat song response
 * from the server — they'll be resolved by a join or separate API call
 * in later phases. For now we use "Unknown Artist" / null as placeholders.
 * This is a real limitation to fix, not fake data.
 */
fun SongDto.toDomain(): Song = Song(
    id = id,
    title = title,
    artistId = artistId,
    artistName = "", // Server doesn't include artist name in flat song response yet
    albumId = albumId,
    albumName = null,
    genre = genre,
    language = language,
    durationMs = durationMs.toLong(),
    trackNumber = trackNumber,
    releaseYear = releaseYear,
    isLiked = false,       // Determined by likes API (Phase 12)
    isDownloaded = false,  // Determined by local Room state (Phase 10)
)
