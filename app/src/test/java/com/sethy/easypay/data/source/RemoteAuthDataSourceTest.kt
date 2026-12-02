package com.sethy.easypay.data.source

import com.sethy.easypay.data.api.AuthApi
import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.dto.ActionResponse
import com.sethy.easypay.data.dto.ApiResponse
import com.sethy.easypay.data.dto.Status
import com.sethy.easypay.data.repository.BaseRepository
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import retrofit2.Response
import java.io.IOException

class RemoteAuthDataSourceTest {

    private val authApi: AuthApi = mock()

    private fun createDataSource() = RemoteAuthDataSource(authApi, AuthSessionNotifier())

    @Test
    fun logout_accepts_successful_action_response() = runTest {
        val envelope = ApiResponse(Status("SUCCESS", "Success", "r", 0), ActionResponse(true))
        whenever(authApi.signOut()).thenReturn(Response.success(envelope))

        val result = createDataSource().logout()

        assertTrue(result.isSuccess)
    }

    @Test
    fun logout_classifies_http_401_as_unauthorized() = runTest {
        val errorBody = "Unauthorized".toResponseBody("application/json".toMediaType())
        whenever(authApi.signOut()).thenReturn(Response.error(401, errorBody))

        val result = createDataSource().logout()

        assertTrue("expected failure, got $result", result.isFailure)
        val ex = result.exceptionOrNull()
        assertNotNull(ex)
        assertTrue("expected ApiException, got ${ex!!::class.simpleName}", ex is BaseRepository.ApiException)
        assertEquals("UNAUTHORIZED", (ex as BaseRepository.ApiException).code)
    }

    @Test
    fun logout_surfaces_envelope_message_and_code() = runTest {
        val errorBody = """
            {"status":{"code":"UNAUTHORIZED","message":"Session expired","requestId":"r","requestTime":0},"data":null,"meta":null}
        """.trimIndent().toResponseBody("application/json".toMediaType())
        whenever(authApi.signOut()).thenReturn(Response.error(401, errorBody))

        val result = createDataSource().logout()

        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as BaseRepository.ApiException
        assertEquals("UNAUTHORIZED", ex.code)
        assertEquals("Session expired", ex.message)
    }

    @Test
    fun logout_falls_back_to_http_status_for_invalid_envelopes() = runTest {
        val errorBody = "not json".toResponseBody("application/json".toMediaType())
        whenever(authApi.signOut()).thenReturn(Response.error(500, errorBody))

        val result = createDataSource().logout()

        val ex = result.exceptionOrNull() as BaseRepository.ApiException
        assertEquals("HTTP_500", ex.code)
        assertTrue(ex.message!!.contains("500"))
    }

    @Test
    fun `logout returns failure with NetworkException on IOException`() = runTest {
        whenever(authApi.signOut()).thenAnswer { throw IOException("connection refused") }

        val result = createDataSource().logout()

        assertTrue("expected failure, got $result", result.isFailure)
        val ex = result.exceptionOrNull()
        assertNotNull(ex)
        assertTrue("expected NetworkException, got ${ex!!::class.simpleName}", ex is BaseRepository.NetworkException)
    }

    @Test
    fun `logout propagates unexpected exceptions instead of swallowing them`() = runTest {
        whenever(authApi.signOut()).thenThrow(IllegalStateException("boom"))

        val thrown = runCatching { createDataSource().logout() }

        assertTrue("expected exception to propagate", thrown.isFailure)
        assertTrue(thrown.exceptionOrNull() is IllegalStateException)
    }
}
