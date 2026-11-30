package com.sethy.easypay.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethy.easypay.BuildConfig
import com.sethy.easypay.data.source.MockWalletDataSource
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.GetTransactionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Provider

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getBalance: GetBalanceUseCase,
    private val getTransactions: GetTransactionsUseCase,
    private val mockWallet: Provider<MockWalletDataSource>,
    private val getCurrentUser: GetCurrentUserUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _effect = Channel<HomeEffect>(Channel.BUFFERED)
    val effect: Flow<HomeEffect> = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load()
        viewModelScope.launch {
            getCurrentUser().getOrNull()?.let { user ->
                _state.update { it.copy(user = user) }
            }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.Refresh -> load()
            HomeEvent.StoreClick -> viewModelScope.launch {
                _effect.send(HomeEffect.NavigateToStore)
            }
            HomeEvent.SendMoneyClick -> viewModelScope.launch {
                _effect.send(HomeEffect.NavigateToSendMoney)
            }
            is HomeEvent.TransactionClick -> viewModelScope.launch {
                _effect.send(HomeEffect.NavigateToTransactionDetail(event.id))
            }
        }
    }

    fun resetDemo() {
        if (BuildConfig.DEBUG) load(reset = true)
    }

    private fun load(reset: Boolean = false) {
        if (reset) loadJob?.cancel() else if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, transactionsError = null) }
            if (reset) mockWallet.get().resetDemo()

            val balanceDeferred = async { getBalance() }
            val transactionsDeferred = async { getTransactions() }

            val balanceResult = balanceDeferred.await()
            val transactionsResult = transactionsDeferred.await()

            _state.update { current ->
                current.copy(
                    isLoading = false,
                    balance = balanceResult.getOrNull() ?: current.balance,
                    balanceRefreshFailed = balanceResult.isFailure,
                    transactions = transactionsResult.getOrNull().orEmpty(),
                    transactionsError = transactionsResult.exceptionOrNull()?.let {
                        it.message ?: "Recent activity unavailable"
                    }
                )
            }
        }
    }
}
