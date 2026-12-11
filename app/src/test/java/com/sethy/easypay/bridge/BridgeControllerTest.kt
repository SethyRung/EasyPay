package com.sethy.easypay.bridge

import app.cash.turbine.test
import com.sethy.easypay.data.repository.BaseRepository
import com.sethy.easypay.data.source.BillPayment
import com.sethy.easypay.data.source.TopUp
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.PayBillUseCase
import com.sethy.easypay.domain.usecase.TopUpUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import top.sunhy.component.jsbridge.BridgeHandler
import top.sunhy.component.jsbridge.IBridgeHandler

@OptIn(ExperimentalCoroutinesApi::class)
class BridgeControllerTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createController(
        handler: IBridgeHandler = mock(),
        payBill: PayBillUseCase = mock(),
        topUp: TopUpUseCase = mock(),
        getBalance: GetBalanceUseCase = mock()
    ): BridgeController {
        val getCurrentUser: GetCurrentUserUseCase = mock()
        return BridgeController(
            getCurrentUser,
            getBalance,
            payBill,
            topUp,
            BridgeHandlerFactory { handler }
        )
    }

    @Test
    fun initial_status_is_Initializing() = runTest {
        val controller = createController()
        assertEquals(BridgeStatus.Initializing, controller.status.value)
    }

    @Test
    fun markOffline_transitions_status_to_Offline() = runTest {
        val controller = createController()

        controller.markOffline("Glitch dev server is down")

        val status = controller.status.value
        assertTrue(status is BridgeStatus.Offline)
        assertEquals("Glitch dev server is down", (status as BridgeStatus.Offline).reason)
    }

    @Test
    fun detached_resets_status_to_Initializing() = runTest {
        val controller = createController()

        controller.markOffline("connection lost")
        controller.detach()

        assertEquals(BridgeStatus.Initializing, controller.status.value)
    }

    @Test
    fun attach_then_detach_round_trip_returns_to_Initializing() = runTest {
        val handler: IBridgeHandler = mock()
        val controller = createController(handler = handler)

        controller.markOffline("manual")
        controller.attach(mock())
        assertEquals(BridgeStatus.Online, controller.status.value)
        controller.detach()
        assertEquals(BridgeStatus.Initializing, controller.status.value)
    }

    @Test
    fun exit_requires_readiness_and_the_current_request_id() = runTest {
        val handler: IBridgeHandler = mock()
        val controller = createController(handler)
        controller.attach(mock())

        val ready = argumentCaptor<BridgeHandler>()
        val close = argumentCaptor<BridgeHandler>()
        verify(handler).registerBridger(eq(BridgeController.EXIT_READY), ready.capture())
        verify(handler).registerBridger(eq(BridgeController.CLOSE), close.capture())

        controller.closeRequests.test {
            assertFalse(controller.requestExit(BridgeExitAction.Close, canGoBack = false))
            ready.firstValue("{}", null)

            val requests = argumentCaptor<Map<String, Any>>()
            assertTrue(controller.requestExit(BridgeExitAction.Back, canGoBack = true))
            assertTrue(controller.requestExit(BridgeExitAction.Close, canGoBack = false))
            verify(handler, times(2)).callBridger(
                eq(BridgeController.REQUEST_EXIT),
                requests.capture(),
                isNull()
            )
            assertEquals(listOf("back", "close"), requests.allValues.map { it["action"] })
            assertEquals(listOf(true, false), requests.allValues.map { it["canGoBack"] })

            val stale = JSONObject(requests.firstValue).toString()
            val current = JSONObject(requests.lastValue).toString()
            close.firstValue(stale, null)
            expectNoEvents()
            close.firstValue(current, null)
            assertEquals(Unit, awaitItem())
            close.firstValue(current, null)
            expectNoEvents()

            controller.onDocumentStarted()
            assertFalse(controller.requestExit(BridgeExitAction.Back, canGoBack = false))
        }
    }

    @Test
    fun cancel_finishes_checkout_once() = runTest {
        val checkout = openCheckout()
        checkout.controller.declinePayment()
        checkout.controller.dismissPaymentSheet()

        assertEquals(listOf("USER_CANCELLED"), checkout.responses)
        assertEquals(null, checkout.controller.pendingPayment.value)
        assertEquals(PaymentSheetState.Hidden, checkout.controller.paymentSheetState.value)
    }

    @Test
    fun top_up_requires_approval_and_sends_one_result_for_duplicate_taps() = runTest {
        val payBill: PayBillUseCase = mock()
        val topUp: TopUpUseCase = mock()
        val getBalance: GetBalanceUseCase = mock()
        whenever(payBill(eq("glitch-store"), eq("order"), eq(24.99), eq("order"), any(), eq("order")))
            .thenReturn(
                Result.failure(
                    BaseRepository.ApiException(
                        "Insufficient balance",
                        "INSUFFICIENT_BALANCE"
                    )
                ),
                Result.success(BillPayment("tx", "wallet", 501L, 2499L))
            )
        whenever(getBalance()).thenReturn(Result.success(10.0))
        whenever(topUp(20.0)).thenReturn(Result.success(TopUp("top-up", "wallet", 3000L, 2000L)))
        val checkout = openCheckout(payBill, topUp, getBalance)
        val controller = checkout.controller

        controller.confirmPayment()
        controller.confirmPayment()
        advanceUntilIdle()
        assertTrue(controller.paymentSheetState.value is PaymentSheetState.InsufficientFunds)
        assertTrue(checkout.responses.isEmpty())

        controller.topUpPayment(20.0)
        controller.topUpPayment(20.0)
        advanceUntilIdle()
        val review = controller.paymentSheetState.value as PaymentSheetState.Confirming
        assertEquals(30.0, review.balance)
        assertTrue(checkout.responses.isEmpty())
        verify(topUp).invoke(20.0)

        controller.confirmPayment()
        controller.confirmPayment()
        advanceUntilIdle()
        assertTrue(controller.paymentSheetState.value is PaymentSheetState.Success)
        assertEquals(listOf("SUCCESS"), checkout.responses)
        controller.dismissPaymentSheet()
        assertEquals(PaymentSheetState.Hidden, controller.paymentSheetState.value)

        val requestIds = argumentCaptor<String>()
        verify(payBill, times(2)).invoke(
            eq("glitch-store"), eq("order"), eq(24.99), eq("order"), requestIds.capture(), eq("order")
        )
        assertEquals(1, requestIds.allValues.distinct().size)
    }

    @Test
    fun unknown_outcome_remains_pending_without_resubmission() = runTest {
        val payBill: PayBillUseCase = mock()
        whenever(payBill(eq("glitch-store"), eq("order"), eq(24.99), eq("order"), any(), eq("order")))
            .thenReturn(Result.failure(BaseRepository.NetworkException("Disconnected")))
        val checkout = openCheckout(payBill = payBill)

        checkout.controller.confirmPayment()
        advanceUntilIdle()
        assertTrue(checkout.controller.paymentSheetState.value is PaymentSheetState.Pending)
        checkout.controller.confirmPayment()
        checkout.controller.declinePayment()
        advanceUntilIdle()

        verify(payBill).invoke(
            eq("glitch-store"),
            eq("order"),
            eq(24.99),
            eq("order"),
            any(),
            eq("order")
        )
        assertTrue(checkout.responses.isEmpty())
        assertTrue(checkout.controller.pendingPayment.value != null)
    }

    private data class Checkout(
        val controller: BridgeController,
        val responses: MutableList<String>
    )

    private fun openCheckout(
        payBill: PayBillUseCase = mock(),
        topUp: TopUpUseCase = mock(),
        getBalance: GetBalanceUseCase = mock()
    ): Checkout {
        val handler: IBridgeHandler = mock()
        val controller = createController(handler, payBill, topUp, getBalance)
        controller.attach(mock())
        val requestPayment = argumentCaptor<BridgeHandler>()
        verify(handler).registerBridger(
            eq(BridgeController.REQUEST_PAYMENT),
            requestPayment.capture()
        )
        val responses = mutableListOf<String>()
        requestPayment.firstValue("""{"externalReference":"order","total":"24.99"}""") {
            responses += JSONObject(it as String).getJSONObject("status").getString("code")
        }
        return Checkout(controller, responses)
    }

    @Test
    fun eventLog_starts_empty() = runTest {
        val controller = createController()
        assertEquals(0, controller.eventLog.value.size)
        assertEquals(null, controller.sessionStartedAt.value)
    }

    @Test
    fun eventLog_remains_empty_when_handler_not_invoked() = runTest {
        // The handler isn't fired just by attach() — only when web actually calls the bridge.
        val handler: IBridgeHandler = mock()
        val controller = createController(handler)
        controller.attach(mock())
        assertEquals(0, controller.eventLog.value.size)
        assertEquals(BridgeStatus.Online, controller.status.value)
    }

    @Test
    fun detach_clears_event_log_and_session_timestamp() = runTest {
        val handler: IBridgeHandler = mock()
        val controller = createController(handler)
        controller.attach(mock())
        // simulate that something was recorded
        controller.markOffline("manual")
        controller.detach()
        assertEquals(0, controller.eventLog.value.size)
        assertEquals(null, controller.sessionStartedAt.value)
    }
}
