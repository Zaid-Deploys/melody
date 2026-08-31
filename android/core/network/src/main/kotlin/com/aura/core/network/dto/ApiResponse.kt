package com.aura.core.network.dto

import kotlinx.serialization.Serializable

/**
 * The server wraps every successful response in { "data": T }.
 * Errors come back as { "error": { "message": "...", "code": "..." } }
 * and are handled at the OkHttp/Retrofit level before this is reached.
 */
@Serializable
data class ApiResponse<T>(val data: T)
