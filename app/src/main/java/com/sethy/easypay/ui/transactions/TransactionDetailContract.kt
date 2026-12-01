package com.sethy.easypay.ui.transactions

import com.sethy.easypay.data.model.Transaction

data class TransactionDetailUiState(
    val transactionId: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val transaction: Transaction? = null
)
