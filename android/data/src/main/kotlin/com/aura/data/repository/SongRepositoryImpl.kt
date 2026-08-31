package com.aura.data.repository

import com.aura.core.network.AuraApiService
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
) : SongRepository {

    override suspend fun getSongs(cursor: String?, limit: Int): Result<List<Song>> {
        return try {
            val response = api.getSongs(cursor = cursor, limit = limit)
            val songs = response.data.songs.map { it.toDomain() }
            Result.success(songs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSong(id: String): Result<Song> {
        return try {
            val response = api.getSong(id)
            Result.success(response.data.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getStreamUrl(id: String): Result<String> {
        // Stream URL endpoint doesn't exist server-side yet (Phase 9).
        // Return a placeholder error until then.
        return Result.failure(UnsupportedOperationException("Streaming not implemented yet (Phase 9)"))
    }
}
