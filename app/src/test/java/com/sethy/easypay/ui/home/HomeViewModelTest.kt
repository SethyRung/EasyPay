package com.sethy.easypay.ui.home

import app.cash.turbine.test
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.TransactionStatus
import com.sethy.easypay.data.model.TransactionType
import com.sethy.easypay.data.model.User
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.GetTransactionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): HomeViewModel {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        return HomeViewModel(getBalance, getTransactions, mock(), mock())
    }

    private val testTransactions = listOf(
        Transaction(
            id = "tx-1",
            recipientName = "Charlie Davis",
            amount = 50.0,
            type = TransactionType.SENT,
            status = TransactionStatus.COMPLETED
        ),
        Transaction(
            id = "tx-2",
            recipientName = "Dana Lee",
            amount = 25.0,
            type = TransactionType.RECEIVED,
            status = TransactionStatus.COMPLETED
        )
    )

    @Test
    fun initial_load_sets_loading_true_then_false() = runTest {
        val vm = createViewModel()

        assertTrue(vm.state.value.isLoading)

        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun load_populates_wallet_and_user() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        val getCurrentUser: GetCurrentUserUseCase = mock()
        val user = User(id = "user-1", name = "Charlie Davis", email = "charlie@example.test")
        whenever(getBalance()).thenReturn(Result.success(1_250.75))
        whenever(getTransactions()).thenReturn(Result.success(testTransactions))
        whenever(getCurrentUser()).thenReturn(Result.success(user))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), getCurrentUser)
        advanceUntilIdle()

        assertEquals(1_250.75, vm.state.value.balance)
        assertEquals(testTransactions, vm.state.value.transactions)
        assertEquals(user, vm.state.value.user)
        assertFalse(vm.state.value.balanceRefreshFailed)
        assertNull(vm.state.value.transactionsError)
    }

    @Test
    fun initial_balance_failure_leaves_balance_unknown() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance()).thenReturn(Result.failure(Exception("Network error")))
        whenever(getTransactions()).thenReturn(Result.success(testTransactions))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()

        assertNull(vm.state.value.balance)
        assertTrue(vm.state.value.balanceRefreshFailed)
        assertEquals(testTransactions, vm.state.value.transactions)
        assertNull(vm.state.value.transactionsError)
    }

    @Test
    fun failed_refresh_keeps_last_balance_until_next_success() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance())
            .thenReturn(Result.success(1_250.75))
            .thenReturn(Result.failure(Exception("Network error")))
            .thenReturn(Result.success(0.0))
        whenever(getTransactions())
            .thenReturn(Result.success(testTransactions))
            .thenReturn(Result.success(emptyList()))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()
        assertEquals(1_250.75, vm.state.value.balance)

        vm.onEvent(HomeEvent.Refresh)
        advanceUntilIdle()
        assertEquals(1_250.75, vm.state.value.balance)
        assertTrue(vm.state.value.balanceRefreshFailed)

        vm.onEvent(HomeEvent.Refresh)
        advanceUntilIdle()
        assertEquals(0.0, vm.state.value.balance)
        assertFalse(vm.state.value.balanceRefreshFailed)
    }

    @Test
    fun send_money_click_opens_send_money() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(0.0))
        whenever(getTransactions()).thenReturn(Result.success(emptyList()))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()

        vm.effect.test {
            vm.onEvent(HomeEvent.SendMoneyClick)
            advanceUntilIdle()
            assertEquals(HomeEffect.NavigateToSendMoney, awaitItem())
        }
    }

    @Test
    fun store_click_opens_store() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(0.0))
        whenever(getTransactions()).thenReturn(Result.success(emptyList()))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()

        vm.effect.test {
            vm.onEvent(HomeEvent.StoreClick)
            advanceUntilIdle()
            assertEquals(HomeEffect.NavigateToStore, awaitItem())
        }
    }

    @Test
    fun transaction_click_opens_transaction_detail() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(0.0))
        whenever(getTransactions()).thenReturn(Result.success(testTransactions))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()

        vm.effect.test {
            vm.onEvent(HomeEvent.TransactionClick("tx-1"))
            advanceUntilIdle()
            assertEquals(HomeEffect.NavigateToTransactionDetail("tx-1"), awaitItem())
        }
    }

    @Test
    fun transactions_failure_keeps_the_fetched_balance() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getTransactions: GetTransactionsUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(1_250.75))
        whenever(getTransactions()).thenReturn(Result.failure(Exception("Network error")))

        val vm = HomeViewModel(getBalance, getTransactions, mock(), mock())
        advanceUntilIdle()
        assertEquals(1_250.75, vm.state.value.balance)
        assertFalse(vm.state.value.balanceRefreshFailed)
        assertEquals("Network error", vm.state.value.transactionsError)
    }
}
