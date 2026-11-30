package com.sethy.easypay.ui.send

import app.cash.turbine.test
import com.sethy.easypay.data.local.PendingTransfer
import com.sethy.easypay.data.local.PendingTransferStore
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.TransactionType
import com.sethy.easypay.data.model.User
import com.sethy.easypay.data.repository.BaseRepository.ApiException
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.SendMoneyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SendMoneyViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val sendMoney: SendMoneyUseCase = mock()
    private val getBalance: GetBalanceUseCase = mock()
    private val getCurrentUser: GetCurrentUserUseCase = mock()
    private val user = User("sender-1", "Sender", "sender@example.com")

    @get:Rule
    val files = TemporaryFolder()

    private fun viewModel(store: PendingTransferStore = PendingTransferStore(files.root)) =
        SendMoneyViewModel(sendMoney, getBalance, getCurrentUser, store)

    @Before
    fun set_up() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tear_down() {
        Dispatchers.resetMain()
    }

    @Test
    fun needs_a_registered_number_a_quote_and_a_positive_amount() = runTest {
        whenever(getCurrentUser()).thenReturn(Result.success(user))
        whenever(getBalance()).thenReturn(Result.success(947.0))
        whenever(sendMoney.getFeeMinor()).thenReturn(Result.success(200L))
        val viewModel = viewModel()
        viewModel.state.first { !it.isFeeLoading && !it.isBalanceLoading }

        assertEquals(947.0, viewModel.state.value.balance)
        assertNull(viewModel.state.value.recipientPhone)

        viewModel.onEvent(SendMoneyEvent.RecipientSelected("020 5550 104"))
        assertEquals("0205550104", viewModel.state.value.recipientPhone)
        assertFalse(viewModel.state.value.canSend)
        viewModel.onEvent(SendMoneyEvent.RecipientSelected("not a phone"))
        listOf("1.001", "1,234", "100000000", "-5", "1e2").forEach { input ->
            viewModel.onEvent(SendMoneyEvent.AmountChanged(input))
            assertFalse(viewModel.state.value.canSend)
            assertTrue(viewModel.state.value.amountError != null)
        }
        viewModel.onEvent(SendMoneyEvent.AmountChanged(".05"))
        assertEquals(5L, viewModel.state.value.amountMinor)
        assertTrue(viewModel.state.value.canSend)

        viewModel.onEvent(SendMoneyEvent.AmountChanged(""))
        viewModel.onEvent(SendMoneyEvent.RecipientSelected("+1 (202) 555-0104"))
        assertEquals("+12025550104", viewModel.state.value.recipientPhone)
        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun sends_to_the_latest_selected_recipient_once_and_uses_the_confirmed_amount() = runTest {
        val recipient = "+12025550104"
        whenever(getCurrentUser()).thenReturn(Result.success(user))
        whenever(getBalance()).thenReturn(Result.success(947.0))
        whenever(sendMoney(eq(recipient), eq(25.10), isNull(), any(), eq(200L))).thenReturn(
            Result.success(
                Transaction(
                    id = "transfer-1",
                    recipientName = "user-17",
                    amount = 24.99,
                    type = TransactionType.SENT,
                    feeMinor = 200
                )
            )
        )
        whenever(sendMoney.getFeeMinor()).thenReturn(Result.success(200L))
        val viewModel = viewModel()
        viewModel.state.first { !it.isFeeLoading }
        viewModel.onEvent(SendMoneyEvent.RecipientSelected("+12025550103"))
        viewModel.onEvent(SendMoneyEvent.RecipientSelected("+1 202 555 0104"))
        viewModel.onEvent(SendMoneyEvent.AmountChanged("25,10"))
        assertTrue(viewModel.state.value.canSend)

        viewModel.effect.test {
            viewModel.onEvent(SendMoneyEvent.Send)
            viewModel.onEvent(SendMoneyEvent.Send)
            assertEquals(TransferCompleted(recipient, 24.99, 200, 2699), awaitItem())
            expectNoEvents()
        }
        verify(sendMoney).invoke(eq(recipient), eq(25.10), isNull(), any(), eq(200L))
    }

    @Test
    fun rejected_transfer_keeps_the_form_editable_and_refreshes_the_fee() = runTest {
        val recipient = "+12025550104"
        whenever(getCurrentUser()).thenReturn(Result.success(user))
        whenever(getBalance()).thenReturn(Result.failure(IllegalStateException("Network error")))
        whenever(sendMoney(eq(recipient), eq(1.0), isNull(), any(), eq(200L))).thenReturn(
            Result.failure(ApiException("The transfer fee changed", "VALIDATION_ERROR"))
        )
        whenever(sendMoney.getFeeMinor()).thenReturn(Result.success(200L))
            .thenReturn(Result.success(250L))
        val store = PendingTransferStore(files.root)
        val viewModel = viewModel(store)
        viewModel.state.first { !it.isFeeLoading && !it.isBalanceLoading }
        viewModel.onEvent(SendMoneyEvent.RecipientSelected(recipient))
        viewModel.onEvent(SendMoneyEvent.AmountChanged("1"))
        viewModel.onEvent(SendMoneyEvent.Send)

        val state = viewModel.state.first { it.feeMinor == 250L && !it.isFeeLoading }
        assertFalse(state.isBalanceLoading)
        assertNull(state.balance)
        assertEquals(recipient, state.recipientPhone)
        assertEquals("1", state.amount)
        assertEquals("The transfer fee changed", state.errorMessage)
        assertFalse(state.isAwaitingRetry)
        assertTrue(state.canSend)
        assertNull(store.read(user.id))
    }

    @Test
    fun retry_after_lost_response_recovers_the_original_attempt_from_disk() = runTest {
        val recipient = "+12025550104"
        whenever(getCurrentUser()).thenReturn(Result.success(user))
        whenever(getBalance()).thenReturn(Result.success(947.0))
        whenever(sendMoney.getFeeMinor()).thenReturn(Result.success(200L))
        val receipt = Transaction("tx-1", recipient, 1.0, TransactionType.SENT, feeMinor = 200, totalDebitMinor = 300)
        whenever(sendMoney(eq(recipient), eq(1.0), isNull(), any(), eq(200L)))
            .thenReturn(Result.failure(IOException("Response lost")))
            .thenReturn(Result.success(receipt))
        val first = viewModel()
        first.state.first { !it.isFeeLoading }
        first.onEvent(SendMoneyEvent.RecipientSelected(recipient))
        first.onEvent(SendMoneyEvent.AmountChanged("1"))
        first.onEvent(SendMoneyEvent.Send)
        first.state.first { it.isAwaitingRetry }

        val store = PendingTransferStore(files.root)
        val keys = argumentCaptor<String>()
        verify(sendMoney).invoke(eq(recipient), eq(1.0), isNull(), keys.capture(), eq(200L))
        assertEquals(PendingTransfer(keys.firstValue, recipient, "1", 200), store.read(user.id))
        assertNull(store.read("other-account"))

        val restored = viewModel(store)
        restored.state.first { it.isAwaitingRetry }
        restored.onEvent(SendMoneyEvent.AmountChanged("2"))
        restored.effect.test {
            restored.onEvent(SendMoneyEvent.Send)
            assertEquals(TransferCompleted(recipient, 1.0, 200, 300), awaitItem())
        }
        val retriedKeys = argumentCaptor<String>()
        verify(sendMoney, times(2)).invoke(eq(recipient), eq(1.0), isNull(), retriedKeys.capture(), eq(200L))
        assertEquals(retriedKeys.firstValue, retriedKeys.lastValue)
        assertNull(store.read(user.id))
    }

    @Test
    fun does_not_submit_when_the_attempt_cannot_be_saved() = runTest {
        whenever(getCurrentUser()).thenReturn(Result.success(user))
        whenever(getBalance()).thenReturn(Result.success(947.0))
        whenever(sendMoney.getFeeMinor()).thenReturn(Result.success(200L))
        val directory = files.newFolder()
        val viewModel = viewModel(PendingTransferStore(directory))
        viewModel.state.first { !it.isFeeLoading }
        assertTrue(directory.delete())

        viewModel.onEvent(SendMoneyEvent.RecipientSelected("+12025550104"))
        viewModel.onEvent(SendMoneyEvent.AmountChanged("1"))
        viewModel.onEvent(SendMoneyEvent.Send)
        val state = viewModel.state.first { it.errorMessage != null }

        assertTrue(state.canSend)
        verify(sendMoney).getFeeMinor()
        verifyNoMoreInteractions(sendMoney)
    }
}
