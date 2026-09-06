package com.aura.data.repository

import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraApiBaseUrl
import com.aura.core.network.AuraTokenProvider
import com.aura.data.mapper.toDomain

import com.aura.domain.model.Song
import com.aura.domain.repository.SongRepository
import javax.inject.Inject

/**
 * Concrete implementation of SongRepository. Calls the AURA server API
 * via Retrofit and maps the response DTOs to domain models.
 *
 * Feature modules never see this class directly — they depend on the
 * SongRepository interface from `domain/`, and Hilt wires this in via
 * DataModule.
 */
class SongRepositoryImpl @Inject constructor(
    private val api: AuraApiService,
    private val tokenProvider: AuraTokenProvider,
    private val baseUrl: AuraApiBaseUrl,
) : SongRepository {

    override suspend fun getSongs(cursor: String?, limit: Int): Result<List<Song>> {
        return try {
            val response = api.getSongs(cursor = cursor, limit = limit)
            val songs = response.data.songs.map { it.toDomain(baseUrl.value) }
            Result.success(songs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSong(id: String): Result<Song> {
        return try {
            val response = api.getSong(id)
            Result.success(response.data.toDomain(baseUrl.value))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getStreamUrl(id: String): Result<String> {
        return try {
            val response = api.getStreamUrl(id)
            var rawUrl = response.data.streamUrl

            // Ensure absolute URL for ExoPlayer
            if (!rawUrl.startsWith("http") && !rawUrl.startsWith("file")) {
                val base = baseUrl.value.removeSuffix("/")
                val path = if (rawUrl.startsWith("/")) rawUrl else "/$rawUrl"
                rawUrl = "$base$path"
            }

            val isAwsS3Url = rawUrl.contains("amazonaws.com") || rawUrl.contains("X-Amz-Signature")
            val token = tokenProvider.currentAccessToken()
            val finalUrl = if (!isAwsS3Url && !token.isNullOrEmpty() && !rawUrl.contains("token=")) {
                if (rawUrl.contains("?")) "$rawUrl&token=$token" else "$rawUrl?token=$token"
            } else {
                rawUrl
            }
            Result.success(finalUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun toggleLike(id: String, shouldLike: Boolean): Result<Boolean> {
        return try {
            val response = if (shouldLike) {
                api.likeSong(id)
            } else {
                api.unlikeSong(id)
            }
            Result.success(response.data.liked)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

