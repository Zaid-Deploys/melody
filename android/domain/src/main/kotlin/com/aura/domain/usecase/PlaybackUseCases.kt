package com.aura.domain.usecase

import com.aura.domain.model.Song
import com.aura.domain.repository.SongRepository

/**
 * Use cases consumed by PlayerViewModel. Wrapping SongRepository calls here
 * keeps the ViewModel lean and the domain layer the single source of
 * repository-interaction logic.
 *
 * Both use cases are deliberately thin wrappers — their value is the
 * inversion of dependency (ViewModel depends on use case, not on the
 * concrete repository implementation that lives in `data/`).
 *
 * Note: the `domain` module is pure Kotlin (no Android/Hilt dependencies).
 * Hilt injects these use cases at the feature layer because `feature:playerscreen`
 * depends on both `domain` and the Hilt-enabled `data` module (via the app graph).
 */
class GetStreamUrlUseCase(
    private val songRepository: SongRepository,
) {
    /** Returns a playable URL for [songId], or a failure if streaming isn't
     *  available (e.g. server unreachable, Phase 9 endpoint not yet live). */
    suspend operator fun invoke(songId: String): Result<String> =
        songRepository.getStreamUrl(songId)
}

class GetSongUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(songId: String): Result<Song> =
        songRepository.getSong(songId)
}
