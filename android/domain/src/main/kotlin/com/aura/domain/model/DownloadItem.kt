package com.aura.domain.model

enum class DownloadState {
    ENQUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    PAUSED,
}

data class DownloadItem(
    val songId: String,
    val title: String,
    val artistName: String,
    val artworkUrl: String? = null,
    val localPath: String,
    val fileSizeBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: DownloadState = DownloadState.ENQUEUED,
    val downloadedAt: Long = System.currentTimeMillis(),
)
