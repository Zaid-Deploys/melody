package com.aura.data.repository

import com.aura.core.common.LrcParser
import com.aura.core.network.AuraApiService
import com.aura.core.network.UpdateLyricsRequest
import com.aura.domain.model.Lyrics
import com.aura.domain.repository.LyricsRepository
import javax.inject.Inject

class LyricsRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
) : LyricsRepository {

    override suspend fun getLyrics(songId: String): Result<Lyrics> = runCatching {
        val response = apiService.getLyrics(songId)
        val data = response.data
        val rawText = data.lyricsText ?: ""
        val format = data.lyricsFormat ?: "LRC"
        val syncedLines = if (format.equals("LRC", ignoreCase = true)) {
            LrcParser.parse(rawText)
        } else {
            emptyList()
        }

        Lyrics(
            songId = data.songId,
            format = format,
            rawText = rawText,
            syncedLines = syncedLines,
        )
    }

    override suspend fun updateLyrics(
        songId: String,
        rawText: String,
        format: String,
    ): Result<Lyrics> = runCatching {
        val response = apiService.updateLyrics(
            id = songId,
            request = UpdateLyricsRequest(lyricsText = rawText, format = format),
        )
        val data = response.data
        val text = data.lyricsText ?: ""
        val fmt = data.lyricsFormat ?: format
        val syncedLines = if (fmt.equals("LRC", ignoreCase = true)) {
            LrcParser.parse(text)
        } else {
            emptyList()
        }

        Lyrics(
            songId = data.songId,
            format = fmt,
            rawText = text,
            syncedLines = syncedLines,
        )
    }
}
