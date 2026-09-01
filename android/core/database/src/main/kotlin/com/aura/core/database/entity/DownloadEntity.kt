package com.aura.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DownloadStatus {
    ENQUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    PAUSED,
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artistName: String,
    val artworkUrl: String? = null,
    val localPath: String,
    val fileSizeBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.ENQUEUED,
    val downloadedAt: Long = System.currentTimeMillis(),
)
