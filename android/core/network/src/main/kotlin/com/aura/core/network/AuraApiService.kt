package com.aura.core.network

import com.aura.core.network.dto.ApiResponse
import com.aura.core.network.dto.AuthResponse
import com.aura.core.network.dto.LoginRequest
import com.aura.core.network.dto.LogoutRequest
import com.aura.core.network.dto.RefreshRequest
import com.aura.core.network.dto.RegisterRequest
import com.aura.core.network.dto.SongDto
import com.aura.core.network.dto.SongsListResponse
import com.aura.core.network.dto.TokenResponse
import com.aura.core.network.dto.UserDto
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for the AURA Server API (Section F of the architecture
 * doc). Every endpoint here maps 1:1 to a server route — the `data` layer
 * calls these and maps the DTOs to domain models.
 *
 * All data endpoints return the server's standard envelope:
 *   { "data": { ... } }
 *
 * Auth endpoints return:
 *   { "data": { "user": {...}, "accessToken": "...", "refreshToken": "..." } }
 */
interface AuraApiService {

    // ---- Auth (Section G) ----

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<AuthResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<AuthResponse>

    @POST("api/v1/auth/refresh")
    suspend fun refreshToken(@Body body: RefreshRequest): ApiResponse<TokenResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: LogoutRequest)

    // ---- Users ----

    @GET("api/v1/users/me")
    suspend fun getMe(): ApiResponse<UserDto>

    // ---- Songs ----

    @GET("api/v1/songs")
    suspend fun getSongs(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("genre") genre: String? = null,
        @Query("language") language: String? = null,
    ): ApiResponse<SongsListResponse>

    @GET("api/v1/songs/{id}")
    suspend fun getSong(@Path("id") id: String): ApiResponse<SongDto>

    @GET("api/v1/songs/{id}/stream-url")
    suspend fun getStreamUrl(@Path("id") id: String): ApiResponse<StreamUrlResponse>

    @GET("api/v1/songs/{id}/download-url")
    suspend fun getDownloadUrl(@Path("id") id: String): ApiResponse<DownloadUrlResponse>

    // ---- Artists ----

    @GET("api/v1/artists")
    suspend fun getArtists(): ApiResponse<ArtistsListResponse>

    @GET("api/v1/artists/{id}")
    suspend fun getArtist(@Path("id") id: String): ApiResponse<ArtistDto>

    // ---- Albums ----

    @GET("api/v1/albums")
    suspend fun getAlbums(): ApiResponse<AlbumsListResponse>

    @GET("api/v1/albums/{id}")
    suspend fun getAlbum(@Path("id") id: String): ApiResponse<AlbumDto>

    // ---- Likes ----

    @GET("api/v1/likes")
    suspend fun getLikedSongs(): ApiResponse<SongsListResponse>

    @POST("api/v1/likes/{songId}")
    suspend fun likeSong(@Path("songId") songId: String): ApiResponse<LikeActionResponse>

    @DELETE("api/v1/likes/{songId}")
    suspend fun unlikeSong(@Path("songId") songId: String): ApiResponse<LikeActionResponse>

    // ---- Playlists ----

    @GET("api/v1/playlists")
    suspend fun getPlaylists(): ApiResponse<PlaylistsResponse>

    @POST("api/v1/playlists")
    suspend fun createPlaylist(@Body request: CreatePlaylistRequest): ApiResponse<PlaylistDto>

    @GET("api/v1/playlists/{id}")
    suspend fun getPlaylistDetails(@Path("id") id: String): ApiResponse<PlaylistDetailsResponse>

    // ---- Admin ----

    @GET("api/v1/admin/stats")
    suspend fun getAdminStats(): ApiResponse<AdminStatsResponse>

    @Multipart
    @POST("api/v1/admin/songs")
    suspend fun uploadSong(
        @Part("title") title: RequestBody,
        @Part("artistId") artistId: RequestBody,
        @Part("genre") genre: RequestBody?,
        @Part("language") language: RequestBody?,
        @Part audio: MultipartBody.Part,
        @Part artwork: MultipartBody.Part? = null,
    ): ApiResponse<SongDto>

    // ---- Search ----

    @GET("api/v1/search")
    suspend fun search(
        @Query("q") query: String?,
        @Query("genre") genre: String?,
        @Query("language") language: String?,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<SearchResponse>

    // ---- Lyrics ----

    @GET("api/v1/songs/{id}/lyrics")
    suspend fun getLyrics(@Path("id") id: String): ApiResponse<LyricsResponse>

    @PUT("api/v1/songs/{id}/lyrics")
    suspend fun updateLyrics(
        @Path("id") id: String,
        @Body request: UpdateLyricsRequest,
    ): ApiResponse<LyricsResponse>

    // ---- Recommendations ----

    @GET("api/v1/recommendations/smart-shuffle")
    suspend fun getSmartShuffle(
        @Query("currentSongId") currentSongId: String? = null,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<SongsListResponse>
}

// Inline DTOs for artists/albums/likes/playlists/search/lyrics that are simple enough to not need their own file.

@kotlinx.serialization.Serializable
data class LyricsResponse(
    val songId: String,
    val lyricsFormat: String? = "LRC",
    val lyricsText: String? = null,
)

@kotlinx.serialization.Serializable
data class UpdateLyricsRequest(
    val lyricsText: String,
    val format: String = "LRC",
)

@kotlinx.serialization.Serializable
data class SearchResponse(
    val songs: List<SongDto> = emptyList(),
    val artists: List<ArtistDto> = emptyList(),
    val albums: List<AlbumDto> = emptyList(),
)

@kotlinx.serialization.Serializable
data class AdminStatsResponse(
    val totalSongs: Int,
    val totalArtists: Int,
    val totalAlbums: Int,
    val totalUsers: Int,
    val totalStorageBytes: Long,
    val storageProvider: String? = null,
    val awsBucket: String? = null,
    val awsKeysPresent: Boolean? = null,
)

@kotlinx.serialization.Serializable
data class StreamUrlResponse(val streamUrl: String)

@kotlinx.serialization.Serializable
data class DownloadUrlResponse(val downloadUrl: String)

@kotlinx.serialization.Serializable
data class LikeActionResponse(val liked: Boolean)

@kotlinx.serialization.Serializable
data class PlaylistDto(
    val id: String,
    val ownerUserId: String,
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = false,
    val createdAt: String? = null,
)

@kotlinx.serialization.Serializable
data class PlaylistsResponse(val playlists: List<PlaylistDto>)

@kotlinx.serialization.Serializable
data class CreatePlaylistRequest(
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = false,
)

@kotlinx.serialization.Serializable
data class PlaylistDetailsResponse(
    val playlist: PlaylistDto,
    val songs: List<SongDto>,
)

@kotlinx.serialization.Serializable
data class ArtistDto(
    val id: String,
    val name: String,
    val imageKey: String? = null,
    val createdAt: String? = null,
)

@kotlinx.serialization.Serializable
data class AlbumDto(
    val id: String,
    val title: String,
    val artistId: String,
    val artworkKey: String? = null,
    val releaseYear: Int? = null,
    val createdAt: String? = null,
)

@kotlinx.serialization.Serializable
data class ArtistsListResponse(val artists: List<ArtistDto>)

@kotlinx.serialization.Serializable
data class AlbumsListResponse(val albums: List<AlbumDto>)


