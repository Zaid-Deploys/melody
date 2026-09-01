package com.aura.downloads

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.aura.core.database.dao.DownloadDao
import com.aura.core.database.entity.DownloadEntity
import com.aura.core.database.entity.DownloadStatus
import com.aura.core.network.AuraApiService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class DownloadWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DownloadWorkerEntryPoint {
        fun downloadDao(): DownloadDao
        fun auraApiService(): AuraApiService
        fun okHttpClient(): OkHttpClient
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            DownloadWorkerEntryPoint::class.java,
        )
        val downloadDao = entryPoint.downloadDao()
        val apiService = entryPoint.auraApiService()
        val okHttpClient = entryPoint.okHttpClient()

        val songId = inputData.getString(KEY_SONG_ID) ?: return@withContext Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: "Unknown Track"
        val artistName = inputData.getString(KEY_ARTIST_NAME) ?: "Unknown Artist"
        val artworkUrl = inputData.getString(KEY_ARTWORK_URL)

        val downloadsDir = File(applicationContext.filesDir, "downloads")
        if (!downloadsDir.exists()) downloadsDir.mkdirs()

        val localFile = File(downloadsDir, "aura_$songId.mp3")

        val initialEntity = DownloadEntity(
            songId = songId,
            title = title,
            artistName = artistName,
            artworkUrl = artworkUrl,
            localPath = localFile.absolutePath,
            status = DownloadStatus.DOWNLOADING,
        )
        downloadDao.insertOrUpdate(initialEntity)

        try {
            val downloadUrlResponse = apiService.getDownloadUrl(songId)
            val downloadUrl = downloadUrlResponse.data.downloadUrl

            val request = Request.Builder().url(downloadUrl).build()
            val response = okHttpClient.newCall(request).execute()

            if (!response.isSuccessful || response.body == null) {
                downloadDao.updateProgress(songId, DownloadStatus.FAILED, 0L)
                return@withContext Result.failure()
            }

            val body = response.body!!
            val totalBytes = body.contentLength()
            var downloadedBytes = 0L

            body.byteStream().use { inputStream ->
                FileOutputStream(localFile).use { outputStream ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    var lastUpdate = System.currentTimeMillis()

                    while (inputStream.read(buffer).also { read = it } != -1) {
                        outputStream.write(buffer, 0, read)
                        downloadedBytes += read

                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 500) { // Throttle DB writes
                            lastUpdate = now
                            downloadDao.updateProgress(songId, DownloadStatus.DOWNLOADING, downloadedBytes)
                            setProgress(workDataOf(KEY_PROGRESS to downloadedBytes))
                        }
                    }
                }
            }

            val completedEntity = initialEntity.copy(
                localPath = localFile.absolutePath,
                fileSizeBytes = if (totalBytes > 0) totalBytes else downloadedBytes,
                downloadedBytes = downloadedBytes,
                status = DownloadStatus.COMPLETED,
                downloadedAt = System.currentTimeMillis(),
            )
            downloadDao.insertOrUpdate(completedEntity)

            Result.success()
        } catch (e: Exception) {
            downloadDao.updateProgress(songId, DownloadStatus.FAILED, 0L)
            if (localFile.exists()) localFile.delete()
            Result.failure()
        }
    }

    companion object {
        const val KEY_SONG_ID = "KEY_SONG_ID"
        const val KEY_TITLE = "KEY_TITLE"
        const val KEY_ARTIST_NAME = "KEY_ARTIST_NAME"
        const val KEY_ARTWORK_URL = "KEY_ARTWORK_URL"
        const val KEY_PROGRESS = "KEY_PROGRESS"
    }
}
