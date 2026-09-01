package com.aura.domain.repository

import com.aura.domain.model.SearchResult

interface SearchRepository {
    suspend fun search(
        query: String?,
        genre: String? = null,
        language: String? = null,
    ): Result<SearchResult>
}
