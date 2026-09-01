package com.aura.domain.repository

import com.aura.domain.model.Song

interface RecommendationRepository {
    suspend fun getSmartShuffleRecommendations(
        currentSongId: String? = null,
        limit: Int = 20,
    ): Result<List<Song>>
}
