package com.aura.domain.repository

import com.aura.domain.model.AdminStats
import com.aura.domain.model.Song
import java.io.File

interface AdminRepository {
    suspend fun getAdminStats(): Result<AdminStats>
    suspend fun uploadSong(
        title: String,
        artistId: String,
        genre: String?,
        language: String?,
        audioFile: File,
        artworkFile: File? = null,
    ): Result<Song>
}
