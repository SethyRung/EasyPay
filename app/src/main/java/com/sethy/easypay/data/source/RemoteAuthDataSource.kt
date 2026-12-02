package com.sethy.easypay.data.source

import com.sethy.easypay.data.api.AuthApi
import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.dto.ApiResponseCode
import com.sethy.easypay.data.dto.LoginRequest
import com.sethy.easypay.data.dto.RegisterRequest
import com.sethy.easypay.data.dto.requireSession
import com.sethy.easypay.data.mapper.toAuthResult
import com.sethy.easypay.data.mapper.toUser
import com.sethy.easypay.data.repository.BaseRepository
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAuthDataSource @Inject constructor(
    private val authApi: AuthApi,
    authSessionNotifier: AuthSessionNotifier
) : BaseRepository(authSessionNotifier), AuthDataSource {

    override suspend fun login(email: String, password: String): Result<AuthResult> = safeApiCall(authenticated = false) {
        authApi.signIn(LoginRequest(email, password))
    }.map { it.toAuthResult() }

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Result<AuthResult> = safeApiCall(authenticated = false) {
        authApi.signUp(RegisterRequest(email, phone, name, password))
    }.map { it.toAuthResult() }

    override suspend fun logout(): Result<Unit> = try {
        val response = authApi.signOut()
        if (!response.isSuccessful) throw HttpException(response)
        val envelope = response.body()
        when {
            response.code() == 204 || response.code() == 205 -> Result.success(Unit)
            envelope != null && envelope.status.code != ApiResponseCode.Success.value ->
                Result.failure(apiFailure(envelope.status.message, envelope.status.code))
            envelope?.data?.success == true -> Result.success(Unit)
            else -> Result.failure(ApiException("Server did not confirm logout", ApiResponseCode.Error.value))
        }
    } catch (e: HttpException) {
        Result.failure(httpFailure(e, fallbackMessage = "Logout failed (HTTP ${e.code()})"))
    } catch (e: IOException) {
        Result.failure(
            NetworkException("Logout failed: ${e.message ?: "network error"}", e)
        )
    }

    override suspend fun getSession(): Result<com.sethy.easypay.data.model.User> = safeApiCall {
        authApi.getSession().requireSession()
    }.map { it.user.toUser() }
}
