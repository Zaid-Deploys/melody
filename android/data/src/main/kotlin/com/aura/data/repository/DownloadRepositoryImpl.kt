package com.aura.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.aura.core.database.dao.DownloadDao
import com.aura.core.database.entity.DownloadEntity
import com.aura.core.database.entity.DownloadStatus
import com.aura.domain.model.DownloadItem
import com.aura.domain.model.DownloadState
import com.aura.domain.model.Song
import com.aura.domain.repository.DownloadRepository
import com.aura.downloads.DownloadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject

class DownloadRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadDao: DownloadDao,
) : DownloadRepository {

    private val workManager = WorkManager.getInstance(context)

    override fun getCompletedDownloads(): Flow<List<DownloadItem>> {
        return downloadDao.getCompletedDownloads().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getDownloadState(songId: String): Flow<DownloadItem?> {
        return downloadDao.getDownload(songId).map { it?.toDomain() }
    }

    override suspend fun isSongDownloaded(songId: String): Boolean {
        val entity = downloadDao.getDownloadSync(songId)
        if (entity != null && entity.status == DownloadStatus.COMPLETED) {
            val file = File(entity.localPath)
            return file.exists()
        }
        return false
    }

    override suspend fun getLocalPath(songId: String): String? {
        val entity = downloadDao.getDownloadSync(songId)
        if (entity != null && entity.status == DownloadStatus.COMPLETED) {
            val file = File(entity.localPath)
            if (file.exists()) return entity.localPath
        }
        return null
    }

    override suspend fun downloadSong(song: Song) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val inputData = workDataOf(
            DownloadWorker.KEY_SONG_ID to song.id,
            DownloadWorker.KEY_TITLE to song.title,
            DownloadWorker.KEY_ARTIST_NAME to song.artistName,
            DownloadWorker.KEY_ARTWORK_URL to song.artworkUrl,
        )

        val workRequest = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(constraints)
            .setInputData(inputData)
            .addTag("download_${song.id}")
            .build()

        workManager.enqueue(workRequest)
    }

    override suspend fun deleteDownload(songId: String) {
        val entity = downloadDao.getDownloadSync(songId)
        if (entity != null) {
            val file = File(entity.localPath)
            if (file.exists()) file.delete()
            downloadDao.deleteDownload(songId)
        }
    }
}

private fun DownloadEntity.toDomain() = DownloadItem(
    songId = songId,
    title = title,
    artistName = artistName,
    artworkUrl = artworkUrl,
    localPath = localPath,
    fileSizeBytes = fileSizeBytes,
    downloadedBytes = downloadedBytes,
    status = when (status) {
        DownloadStatus.ENQUEUED -> DownloadState.ENQUEUED
        DownloadStatus.DOWNLOADING -> DownloadState.DOWNLOADING
        DownloadStatus.COMPLETED -> DownloadState.COMPLETED
        DownloadStatus.FAILED -> DownloadState.FAILED
        DownloadStatus.PAUSED -> DownloadState.PAUSED
    },
    downloadedAt = downloadedAt,
)
