package com.sethy.easypay.ui.home

import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.User

data class HomeUiState(
    val isLoading: Boolean = true,
    val balance: Double? = null,
    val balanceRefreshFailed: Boolean = false,
    val transactions: List<Transaction> = emptyList(),
    val transactionsError: String? = null,
    val user: User? = null
)

sealed interface HomeEvent {
    data object Refresh : HomeEvent
    data object StoreClick : HomeEvent
    data object SendMoneyClick : HomeEvent
    data class TransactionClick(val id: String) : HomeEvent
}

sealed interface HomeEffect {
    data object NavigateToStore : HomeEffect
    data object NavigateToSendMoney : HomeEffect
    data class NavigateToTransactionDetail(val id: String) : HomeEffect
}
