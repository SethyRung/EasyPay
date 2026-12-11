package com.sethy.easypay.bridge

import com.sethy.easypay.BuildConfig
import com.sethy.easypay.data.api.AuthApi
import com.sethy.easypay.data.api.NotificationApi
import com.sethy.easypay.data.api.WalletApi
import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.auth.OfflineReviewSession
import com.sethy.easypay.data.dto.ApiResponse
import com.sethy.easypay.data.dto.BridgeIssueData
import com.sethy.easypay.data.dto.Status
import com.sethy.easypay.data.repository.BaseRepository
import com.sethy.easypay.data.source.RemoteWalletDataSource
import com.sethy.easypay.data.source.WalletDataSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.net.URLEncoder
import javax.inject.Provider

@OptIn(ExperimentalCoroutinesApi::class)
class StoreEntryBridgeTest {

    private val glitchHost = "https://glitch.example.com"

    private fun createBridge(
        dataSource: WalletDataSource = mock(),
        host: String = glitchHost,
        isOfflineReview: Boolean = false
    ): StoreEntryBridge {
        val offlineReview: OfflineReviewSession = mock()
        whenever(offlineReview.isActive).thenReturn(MutableStateFlow(isOfflineReview))
        return StoreEntryBridge(Provider { dataSource }, host, offlineReview)
    }

    @Test
    fun offline_review_opens_hosted_store_without_requesting_ticket() = runTest {
        val dataSource: WalletDataSource = mock()
        val handle = createBridge(dataSource, isOfflineReview = true).openStore().getOrThrow()

        assertEquals(BuildConfig.OFFLINE_REVIEW_STORE_URL, handle.consumeUrl)
        assertTrue(handle.postBody.isEmpty())
        verifyNoInteractions(dataSource)
    }

    @Test
    fun openStore_returns_consume_handle_pointing_at_bridge_consume() = runTest {
        val dataSource: WalletDataSource = mock()
        whenever(dataSource.issueBridgeTicket()).thenReturn(Result.success("abc"))

        val result = createBridge(dataSource).openStore()

        assertTrue("expected success, got $result", result.isSuccess)
        val handle = result.getOrNull()
        assertEquals("$glitchHost/api/bridge/consume", handle?.consumeUrl)
        assertEquals("ticket=abc", String(handle?.postBody ?: ByteArray(0)))
        verify(dataSource).issueBridgeTicket()
    }

    @Test
    fun openStore_url_encodes_special_characters_in_ticket() = runTest {
        val dataSource: WalletDataSource = mock()
        val raw = "abc/def+def="
        whenever(dataSource.issueBridgeTicket()).thenReturn(Result.success(raw))

        val handle = createBridge(dataSource).openStore().getOrThrow()

        val expected = "ticket=" + URLEncoder.encode(raw, "UTF-8")
        assertEquals(expected, String(handle.postBody))
        // Regression guard: assert the body was not double-encoded (which would
        // turn '%' into '%25' inside the encoded value).
        val doubleEncoded =
            raw.any { ch -> ch.code > 0x7F || ch in "/+=" } &&
                String(handle.postBody).contains("%25")
        assertFalse("body must not be double-URL-encoded", doubleEncoded)
    }

    @Test
    fun openStore_propagates_backend_status_message_on_api_failure() = runTest {
        val dataSource: WalletDataSource = mock()
        whenever(dataSource.issueBridgeTicket()).thenReturn(
            Result.failure(BaseRepository.ApiException("Store temporarily unavailable", "SERVICE_UNAVAILABLE"))
        )

        val result = createBridge(dataSource).openStore()

        assertTrue("expected failure, got $result", result.isFailure)
        assertEquals("Store temporarily unavailable", result.exceptionOrNull()?.message)
    }

    @Test
    fun openStore_triggers_session_expiry_and_surfaces_status_message_on_unauthorized() = runTest {
        val walletApi: WalletApi = mock()
        val notificationApi: NotificationApi = mock()
        val authApi: AuthApi = mock()
        val notifier = AuthSessionNotifier()
        val dataSource = RemoteWalletDataSource(walletApi, notificationApi, authApi, notifier)
        whenever(walletApi.bridgeIssue()).thenReturn(
            ApiResponse<BridgeIssueData>(
                status = Status(
                    code = "UNAUTHORIZED",
                    message = "Session expired, please log in again",
                    requestId = "req-unauth",
                    requestTime = 0L
                ),
                data = null,
                meta = null
            )
        )

        var expired = false
        val job = launch { notifier.events.collect { expired = true } }
        advanceUntilIdle()

        val result = createBridge(dataSource).openStore()
        advanceUntilIdle()

        assertTrue("expected failure on UNAUTHORIZED", result.isFailure)
        assertEquals("Session expired, please log in again", result.exceptionOrNull()?.message)
        assertTrue("AuthSessionNotifier should emit on UNAUTHORIZED", expired)
        job.cancel()
    }
}
