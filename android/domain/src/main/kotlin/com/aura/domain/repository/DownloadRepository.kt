package com.aura.domain.repository

import com.aura.domain.model.DownloadItem
import com.aura.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {
    fun getCompletedDownloads(): Flow<List<DownloadItem>>
    fun getDownloadState(songId: String): Flow<DownloadItem?>
    suspend fun isSongDownloaded(songId: String): Boolean
    suspend fun getLocalPath(songId: String): String?
    suspend fun downloadSong(song: Song)
    suspend fun deleteDownload(songId: String)
}
