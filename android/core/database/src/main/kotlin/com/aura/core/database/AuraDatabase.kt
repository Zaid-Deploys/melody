package com.aura.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aura.core.database.entity.AppMetadataEntity

/**
 * Local Room database — Section 23 of the spec. Holds cached song metadata,
 * download status, likes, history, queue, playback state, and settings.
 * NEVER stores audio binaries directly (those live in app-scoped file
 * storage; Room only stores the local file path once a download completes).
 *
 * Entities (SongEntity, DownloadEntity, LikeEntity, HistoryEntity,
 * QueueEntity, PlaylistEntity) and their DAOs are added in Phase 3/7 as the
 * corresponding server resources land — AppMetadataEntity is a genuinely
 * useful key-value table (not a placeholder) that satisfies Room's
 * requirement for at least one real entity in the meantime.
 */
@Database(entities = [AppMetadataEntity::class], version = 1, exportSchema = false)
abstract class AuraDatabase : RoomDatabase()
