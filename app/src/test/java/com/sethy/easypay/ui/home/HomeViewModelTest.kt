package com.sethy.easypay.ui.home

import app.cash.turbine.test
import com.sethy.easypay.data.model.User
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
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

    @Test
    fun initial_load_sets_loading_true_then_false() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(0.0))
        val vm = HomeViewModel(getBalance, mock(), mock())

        assertTrue(vm.state.value.isLoading)

        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun load_populates_wallet_and_user() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        val getCurrentUser: GetCurrentUserUseCase = mock()
        val user = User(id = "user-1", name = "Charlie Davis", email = "charlie@example.test")
        whenever(getBalance()).thenReturn(Result.success(1_250.75))
        whenever(getCurrentUser()).thenReturn(Result.success(user))

        val vm = HomeViewModel(getBalance, mock(), getCurrentUser)
        advanceUntilIdle()

        assertEquals(1_250.75, vm.state.value.balance)
        assertEquals(user, vm.state.value.user)
        assertFalse(vm.state.value.balanceRefreshFailed)
    }

    @Test
    fun initial_balance_failure_leaves_balance_unknown() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        whenever(getBalance()).thenReturn(Result.failure(Exception("Network error")))

        val vm = HomeViewModel(getBalance, mock(), mock())
        advanceUntilIdle()

        assertNull(vm.state.value.balance)
        assertTrue(vm.state.value.balanceRefreshFailed)
    }

    @Test
    fun failed_refresh_keeps_last_balance_until_next_success() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        whenever(getBalance())
            .thenReturn(Result.success(1_250.75))
            .thenReturn(Result.failure(Exception("Network error")))
            .thenReturn(Result.success(0.0))
        val vm = HomeViewModel(getBalance, mock(), mock())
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
        whenever(getBalance()).thenReturn(Result.success(0.0))

        val vm = HomeViewModel(getBalance, mock(), mock())
        advanceUntilIdle()

        vm.effect.test {
            vm.onEvent(HomeEvent.SendMoneyClick)
            advanceUntilIdle()
            assertEquals(HomeEffect.NavigateToSendMoney, awaitItem())
        }
    }

    @Test
    fun mini_apps_click_opens_directory() = runTest {
        val getBalance: GetBalanceUseCase = mock()
        whenever(getBalance()).thenReturn(Result.success(0.0))

        val vm = HomeViewModel(getBalance, mock(), mock())
        advanceUntilIdle()

        vm.effect.test {
            vm.onEvent(HomeEvent.MiniAppsClick)
            advanceUntilIdle()
            assertEquals(HomeEffect.NavigateToMiniApps, awaitItem())
        }
    }
}
