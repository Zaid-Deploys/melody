package com.aura.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aura.core.database.dao.DownloadDao
import com.aura.core.database.entity.AppMetadataEntity
import com.aura.core.database.entity.DownloadEntity

/**
 * Local Room database — Section 23 of the spec. Holds cached song metadata,
 * download status, likes, history, queue, playback state, and settings.
 * NEVER stores audio binaries directly (those live in app-scoped file
 * storage; Room only stores the local file path once a download completes).
 */
@Database(
    entities = [
        AppMetadataEntity::class,
        DownloadEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AuraDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
}

