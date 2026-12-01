package com.sethy.easypay.ui.transactions

import androidx.lifecycle.ViewModel
import com.sethy.easypay.domain.usecase.GetTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val getTransaction: GetTransactionUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(TransactionDetailUiState())
    val state: StateFlow<TransactionDetailUiState> = _state.asStateFlow()

    internal suspend fun load(transactionId: String) {
        val request = TransactionDetailUiState(transactionId = transactionId)
        _state.value = request
        if (transactionId.isBlank()) {
            _state.value = request.copy(
                isLoading = false,
                errorMessage = "Invalid transaction id"
            )
            return
        }

        val result = getTransaction(transactionId)
        currentCoroutineContext().ensureActive()
        _state.value = result.fold(
            onSuccess = { request.copy(isLoading = false, transaction = it) },
            onFailure = { request.copy(isLoading = false, errorMessage = it.message ?: "Failed to load transaction") }
        )
    }
}
