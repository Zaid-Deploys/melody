package com.aura.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * The server wraps every successful response in { "data": T }.
 * Errors come back as { "error": { "message": "...", "code": "...", "details": ... } }
 */
@Serializable
data class ApiResponse<T>(val data: T)

@Serializable
data class ApiErrorResponse(
    val error: ApiErrorDetail? = null,
)

@Serializable
data class ApiErrorDetail(
    val message: String? = null,
    val code: String? = null,
    val details: ApiErrorValidationDetails? = null,
)

@Serializable
data class ApiErrorValidationDetails(
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    val formErrors: List<String> = emptyList(),
)

/**
 * Parses HTTP error response body from Retrofit's [HttpException] into a human-readable message.
 */
fun Throwable.toUserFacingMessage(): String {
    if (this is HttpException) {
        try {
            val errorBody = response()?.errorBody()?.string()
            if (!errorBody.isNullOrBlank()) {
                val json = Json { ignoreUnknownKeys = true }
                val parsed = json.decodeFromString<ApiErrorResponse>(errorBody)
                val detail = parsed.error
                if (detail != null) {
                    val fieldError = detail.details?.fieldErrors?.values?.firstOrNull()?.firstOrNull()
                    if (!fieldError.isNullOrBlank()) {
                        return fieldError
                    }
                    if (!detail.message.isNullOrBlank()) {
                        return detail.message
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback if error body parsing fails
        }
    }
    return message ?: "An unexpected error occurred"
}
