package com.sethy.easypay.data.repository

import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.dto.ApiResponse
import com.sethy.easypay.data.dto.ApiResponseCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException

abstract class BaseRepository(private val authSessionNotifier: AuthSessionNotifier) {

    protected suspend fun <T> safeApiCall(
        authenticated: Boolean = true,
        apiCall: suspend () -> ApiResponse<T>
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val response = apiCall()
            if (response.status.code == "SUCCESS") {
                val data = response.data
                if (data != null) {
                    Result.success(data)
                } else {
                    Result.failure(
                        ApiException(
                            message = "Server returned a successful response with no data",
                            code = response.status.code
                        )
                    )
                }
            } else {
                Result.failure(apiFailure(response.status.message, response.status.code, authenticated))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(httpFailure(e, authenticated))
        } catch (e: IOException) {
            Result.failure(NetworkException("No internet connection. Please check your network.", e))
        } catch (e: Exception) {
            Result.failure(UnexpectedException(e.message ?: "An unexpected error occurred", e))
        }
    }

    protected fun httpFailure(
        error: HttpException,
        authenticated: Boolean = true,
        fallbackMessage: String = "Request failed (HTTP ${error.code()})"
    ): ApiException {
        val status = runCatching {
            error.response()?.errorBody()?.string()
                ?.let { errorJson.decodeFromString<ApiResponse<JsonElement>>(it).status }
        }.getOrNull()
        val code = when {
            error.code() == 401 -> ApiResponseCode.Unauthorized.value
            status != null -> status.code
            else -> "HTTP_${error.code()}"
        }
        return apiFailure(status?.message ?: fallbackMessage, code, authenticated, error)
    }

    protected fun apiFailure(
        message: String,
        code: String,
        authenticated: Boolean = true,
        cause: Throwable? = null
    ): ApiException {
        if (authenticated && code == ApiResponseCode.Unauthorized.value) {
            authSessionNotifier.notifyExpired()
        }
        return ApiException(message, code, cause)
    }

    class ApiException(
        message: String,
        val code: String,
        cause: Throwable? = null
    ) : Exception(message, cause)

    class NetworkException(
        message: String,
        cause: Throwable? = null
    ) : Exception(message, cause)

    class UnexpectedException(
        message: String,
        cause: Throwable? = null
    ) : Exception(message, cause)

    private companion object {
        val errorJson = Json { ignoreUnknownKeys = true }
    }
}
