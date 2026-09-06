package com.aura.core.network

import android.util.Log
import com.aura.core.network.dto.ApiResponse
import com.aura.core.network.dto.RefreshRequest
import com.aura.core.network.dto.TokenResponse
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles 401 Unauthorized responses by attempting to refresh the JWT access token
 * using the stored refresh token. If successful, updates storage and retries the
 * original request seamlessly. If refresh fails, clears session.
 */
@Singleton
class AuraTokenAuthenticator @Inject constructor(
    private val tokenStore: AuraTokenStore,
    private val baseUrl: AuraApiBaseUrl,
    private val json: Json,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Stop retry loop if we've tried multiple times
        if (responseCount(response) >= 3) {
            Log.w("AuraAuth", "Exceeded max refresh retries. Clearing session.")
            runBlocking { tokenStore.clearSession() }
            return null
        }

        // Do not attempt token refresh for auth endpoints themselves
        val path = response.request.url.encodedPath
        if (path.contains("/auth/login") || path.contains("/auth/register") || path.contains("/auth/refresh")) {
            return null
        }

        val refreshToken = tokenStore.currentRefreshToken() ?: run {
            Log.w("AuraAuth", "No refresh token available. Clearing session.")
            runBlocking { tokenStore.clearSession() }
            return null
        }

        synchronized(this) {
            val currentToken = tokenStore.currentAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

            // If token was already refreshed by another concurrent request, retry with currentToken
            if (!currentToken.isNull_or_empty() && currentToken != requestToken) {
                Log.d("AuraAuth", "Token already refreshed by another thread. Retrying with new token.")
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            Log.d("AuraAuth", "Access token expired (401). Requesting new access token via refresh token...")

            val refreshBody = json.encodeToString(RefreshRequest(refreshToken))
                .toRequestBody("application/json".toMediaType())

            val refreshUrl = "${baseUrl.value.trimEnd('/')}/api/v1/auth/refresh"
            val refreshRequest = Request.Builder()
                .url(refreshUrl)
                .post(refreshBody)
                .build()

            // Standalone client to avoid interceptor recursion
            val rawClient = OkHttpClient()
            val refreshResponse = try {
                rawClient.newCall(refreshRequest).execute()
            } catch (e: Exception) {
                Log.e("AuraAuth", "Network error while attempting token refresh: ${e.message}")
                return null
            }

            if (refreshResponse.isSuccessful && refreshResponse.body != null) {
                return try {
                    val bodyString = refreshResponse.body!!.string()
                    val apiResponse = json.decodeFromString<ApiResponse<TokenResponse>>(bodyString)
                    val newAccessToken = apiResponse.data.accessToken
                    val newRefreshToken = apiResponse.data.refreshToken

                    Log.d("AuraAuth", "Token refresh successful! Updating token store...")
                    runBlocking {
                        tokenStore.updateTokens(newAccessToken, newRefreshToken)
                    }

                    response.request.newBuilder()
                        .header("Authorization", "Bearer $newAccessToken")
                        .build()
                } catch (e: Exception) {
                    Log.e("AuraAuth", "Failed to parse token refresh response: ${e.message}")
                    runBlocking { tokenStore.clearSession() }
                    null
                }
            } else {
                Log.w("AuraAuth", "Token refresh failed with HTTP ${refreshResponse.code}. Session expired.")
                runBlocking { tokenStore.clearSession() }
                return null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private fun String?.isNull_or_empty(): Boolean = this == null || this.trim().isEmpty()
}
