package com.aura.domain.model

data class LrcLine(
    val timestampMs: Long,
    val text: String,
)

data class Lyrics(
    val songId: String,
    val format: String,
    val rawText: String,
    val syncedLines: List<LrcLine> = emptyList(),
)
