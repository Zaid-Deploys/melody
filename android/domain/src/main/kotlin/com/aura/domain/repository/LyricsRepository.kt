package com.aura.domain.repository

import com.aura.domain.model.Lyrics

interface LyricsRepository {
    suspend fun getLyrics(songId: String): Result<Lyrics>
    suspend fun updateLyrics(songId: String, rawText: String, format: String = "LRC"): Result<Lyrics>
}
