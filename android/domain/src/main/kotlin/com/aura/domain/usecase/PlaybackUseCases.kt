package com.aura.domain.usecase

import com.aura.domain.model.Song
import com.aura.domain.repository.DownloadRepository
import com.aura.domain.repository.SongRepository

/**
 * Use cases consumed by PlayerViewModel. Wrapping repository calls here
 * keeps the ViewModel lean and the domain layer the single source of
 * resolution logic.
 *
 * Section I of architecture spec — Playback resolution order:
 * 1. Room says DOWNLOADED and file exists on disk -> play local file
 * 2. Else, network available                        -> stream from server
 * 3. Else                                            -> failure
 */
class GetStreamUrlUseCase(
    private val songRepository: SongRepository,
    private val downloadRepository: DownloadRepository,
) {
    suspend operator fun invoke(songId: String): Result<String> {
        val localPath = downloadRepository.getLocalPath(songId)
        if (!localPath.isNullOrEmpty()) {
            val file = java.io.File(localPath)
            if (file.exists()) {
                return Result.success("file://$localPath")
            }
        }
        return songRepository.getStreamUrl(songId)
    }
}

class GetSongUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(songId: String): Result<Song> =
        songRepository.getSong(songId)
}
