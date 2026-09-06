package com.aura.data.repository

import com.aura.core.network.AuraApiService
import com.aura.core.network.AuraApiBaseUrl
import com.aura.data.mapper.toDomain
import com.aura.domain.model.Song
import com.aura.domain.repository.RecommendationRepository
import javax.inject.Inject

class RecommendationRepositoryImpl @Inject constructor(
    private val apiService: AuraApiService,
    private val baseUrl: AuraApiBaseUrl,
) : RecommendationRepository {

    override suspend fun getSmartShuffleRecommendations(
        currentSongId: String?,
        limit: Int,
    ): Result<List<Song>> = runCatching {
        val response = apiService.getSmartShuffle(currentSongId, limit)
        response.data.songs.map { it.toDomain(baseUrl.value) }
    }
}
