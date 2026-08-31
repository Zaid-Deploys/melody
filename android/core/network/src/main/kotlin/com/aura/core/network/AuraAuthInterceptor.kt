package com.aura.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Attaches the current access token to every outgoing request.
 *
 * Full implementation (reading the token from encrypted storage, triggering
 * a refresh on 401, retrying the original request) lands in Phase 4 once
 * the auth endpoints exist server-side. Wiring the interceptor into the
 * OkHttp pipeline now means Phase 4 only has to fill in this class's body.
 */
class AuraAuthInterceptor @Inject constructor(
    private val tokenProvider: AuraTokenProvider,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenProvider.currentAccessToken()
        val authorized = if (token != null) {
            request.newBuilder().addHeader("Authorization", "Bearer $token").build()
        } else {
            request
        }
        return chain.proceed(authorized)
    }
}

/** Implemented in Phase 4 against encrypted DataStore. */
interface AuraTokenProvider {
    fun currentAccessToken(): String?
}
