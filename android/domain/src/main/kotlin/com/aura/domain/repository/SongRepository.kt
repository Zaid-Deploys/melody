package com.aura.domain.repository

import com.aura.domain.model.Song

/**
 * Feature modules depend on this interface, never on the concrete
 * implementation in `data/`. This is what lets `feature:library` be unit
 * tested with a fake repository and what keeps Retrofit/Room out of every
 * ViewModel.
 */
interface SongRepository {
    suspend fun getSongs(cursor: String?, limit: Int): Result<List<Song>>
    suspend fun getSong(id: String): Result<Song>

    /**
     * Returns a playable URL, already resolved for whichever
     * StorageProvider the server is currently using (AWS or J7). Callers
     * never know or care which.
     */
    suspend fun getStreamUrl(id: String): Result<String>

    suspend fun toggleLike(id: String, shouldLike: Boolean): Result<Boolean>
}
