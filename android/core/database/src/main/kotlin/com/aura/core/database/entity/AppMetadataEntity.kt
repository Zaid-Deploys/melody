package com.aura.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Small key-value table for local app metadata (e.g. last sync time, active
 * storage provider echoed from the server, schema version markers). Room
 * requires at least one real entity to be declared, so this genuinely-useful
 * table — rather than a placeholder — is what satisfies that while the real
 * song/download/like/history/queue entities land in Phase 3/7 as their
 * corresponding server resources are built out.
 */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val key: String,
    val value: String,
)
