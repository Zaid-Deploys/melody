package com.aura.domain.model

data class AdminStats(
    val totalSongs: Int = 0,
    val totalArtists: Int = 0,
    val totalAlbums: Int = 0,
    val totalUsers: Int = 0,
    val totalStorageBytes: Long = 0L,
    val storageProvider: String = "unknown",
    val awsBucket: String? = null,
    val awsKeysPresent: Boolean = false,
)
