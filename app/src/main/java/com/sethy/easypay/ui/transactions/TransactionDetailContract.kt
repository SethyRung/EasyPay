package com.sethy.easypay.ui.transactions

import com.sethy.easypay.data.model.Transaction

data class TransactionDetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val transaction: Transaction? = null
)

sealed interface TransactionDetailEvent {
    data object Load : TransactionDetailEvent
    data object Refresh : TransactionDetailEvent
    data object ShareReceipt : TransactionDetailEvent
    data object ReportIssue : TransactionDetailEvent
    data object Back : TransactionDetailEvent
    data object DismissError : TransactionDetailEvent
}

sealed interface TransactionDetailEffect {
    data object NavigateBack : TransactionDetailEffect
    data class ShowError(val message: String) : TransactionDetailEffect
    data object ShareReceipt : TransactionDetailEffect
}
