package com.aura.data.repository

import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraApiBaseUrl
import com.aura.core.network.dto.toUserFacingMessage
import com.aura.data.mapper.toDomain
import com.aura.domain.model.AdminStats
import com.aura.domain.model.Song
import com.aura.domain.repository.AdminRepository
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject

class AdminRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
    private val baseUrl: AuraApiBaseUrl,
) : AdminRepository {

    override suspend fun getAdminStats(): Result<AdminStats> = runCatching {
        try {
            val response = apiService.getAdminStats()
            AdminStats(
                totalSongs = response.data.totalSongs,
                totalArtists = response.data.totalArtists,
                totalAlbums = response.data.totalAlbums,
                totalUsers = response.data.totalUsers,
                totalStorageBytes = response.data.totalStorageBytes,
                storageProvider = response.data.storageProvider ?: "unknown",
                awsBucket = response.data.awsBucket,
                awsKeysPresent = response.data.awsKeysPresent ?: false,
            )
        } catch (e: Throwable) {
            throw Exception(e.toUserFacingMessage())
        }
    }

    override suspend fun uploadSong(
        title: String,
        artistId: String,
        genre: String?,
        language: String?,
        audioFile: File,
        artworkFile: File?,
    ): Result<Song> = runCatching {
        try {
            val titleBody = title.toRequestBody("text/plain".toMediaTypeOrNull())
            val artistIdBody = artistId.toRequestBody("text/plain".toMediaTypeOrNull())
            val genreBody = genre?.toRequestBody("text/plain".toMediaTypeOrNull())
            val languageBody = language?.toRequestBody("text/plain".toMediaTypeOrNull())

            val fileReqBody = audioFile.asRequestBody("audio/*".toMediaTypeOrNull())
            val audioPart = MultipartBody.Part.createFormData("audio", audioFile.name, fileReqBody)

            val artworkPart = artworkFile?.let { file ->
                val artworkReqBody = file.asRequestBody("image/*".toMediaTypeOrNull())
                MultipartBody.Part.createFormData("artwork", file.name, artworkReqBody)
            }

            val response = apiService.uploadSong(
                title = titleBody,
                artistId = artistIdBody,
                genre = genreBody,
                language = languageBody,
                audio = audioPart,
                artwork = artworkPart,
            )

            response.data.toDomain(baseUrl.value)
        } catch (e: Throwable) {
            throw Exception(e.toUserFacingMessage())
        }
    }
}
