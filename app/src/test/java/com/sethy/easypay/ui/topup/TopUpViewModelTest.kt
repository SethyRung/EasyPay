package com.sethy.easypay.ui.topup

import com.sethy.easypay.data.source.TopUp
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.TopUpUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class TopUpViewModelTest {
    private val getBalance: GetBalanceUseCase = mock()
    private val topUp: TopUpUseCase = mock()

    @Before
    fun set_up() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tear_down() {
        Dispatchers.resetMain()
    }

    @Test
    fun rejects_invalid_amounts_without_submitting() = runTest {
        whenever(getBalance()).thenReturn(Result.success(240.0))
        val viewModel = TopUpViewModel(getBalance, topUp)

        listOf("0.00", "-1", "0.001", "1e2", "999999999999999999999").forEach { amount ->
            viewModel.onEvent(TopUpEvent.AmountChanged(amount))
            viewModel.onEvent(TopUpEvent.Confirm)
            assertNotNull(viewModel.state.value.amountError)
            assertNull(viewModel.state.value.amountMajor)
        }
        advanceUntilIdle()
        verifyNoInteractions(topUp)
    }

    @Test
    fun retries_a_failed_top_up_once_and_keeps_the_confirmed_receipt() = runTest {
        val receipt = TopUp("tx", "wallet", 26509, 2510)
        whenever(getBalance()).thenReturn(Result.success(240.0))
        whenever(topUp(25.10, null))
            .thenReturn(Result.failure(IllegalStateException("Try again")))
            .thenReturn(Result.success(receipt))
        val viewModel = TopUpViewModel(getBalance, topUp)
        viewModel.onEvent(TopUpEvent.AmountChanged("25,10"))

        repeat(2) { viewModel.onEvent(TopUpEvent.Confirm) }
        advanceUntilIdle()
        assertEquals("Try again", viewModel.state.value.errorMessage)
        assertEquals("25,10", viewModel.state.value.amountInput)

        repeat(2) { viewModel.onEvent(TopUpEvent.Confirm) }
        advanceUntilIdle()
        viewModel.onEvent(TopUpEvent.Confirm)
        advanceUntilIdle()

        assertEquals(receipt, viewModel.state.value.completedTopUp)
        assertNull(viewModel.state.value.errorMessage)
        verify(topUp, times(2)).invoke(25.10, null)
    }
}
