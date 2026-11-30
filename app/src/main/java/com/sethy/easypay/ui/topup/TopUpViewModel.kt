package com.sethy.easypay.ui.topup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethy.easypay.data.source.TopUp
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.TopUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val decimalAmount = Regex("""(?:[0-9]+(?:\.[0-9]{0,2})?|\.[0-9]{1,2})""")

// Leave enough precision to round-trip cents through the wallet API's Double amount.
private const val MAX_EXACT_CENTS = 1L shl 51

data class TopUpUiState(
    val isLoading: Boolean = false,
    val isBalanceLoading: Boolean = true,
    val balance: Double? = null,
    val amountInput: String = "",
    val errorMessage: String? = null,
    val completedTopUp: TopUp? = null
) {
    private val normalizedAmount = amountInput.trim().replace(',', '.')
    private val parsedAmount = if (decimalAmount.matches(normalizedAmount)) {
        normalizedAmount.toBigDecimalOrNull()
    } else {
        null
    }
    val amountError = when {
        normalizedAmount.isEmpty() -> null
        parsedAmount == null -> "Enter a dollar amount with up to 2 decimal places."
        parsedAmount.signum() <= 0 -> "Enter an amount greater than \$0."
        parsedAmount.movePointRight(2) > MAX_EXACT_CENTS.toBigDecimal() -> "Enter a smaller amount."
        else -> null
    }
    val amountMajor = parsedAmount?.takeIf { amountError == null }?.toDouble()
}

sealed interface TopUpEvent {
    data class AmountChanged(val input: String) : TopUpEvent
    data object Confirm : TopUpEvent
}

@HiltViewModel
class TopUpViewModel @Inject constructor(
    getBalance: GetBalanceUseCase,
    private val topUpUseCase: TopUpUseCase
) : ViewModel() {

    val presetAmounts = listOf(10, 25, 50, 100)

    private val _state = MutableStateFlow(TopUpUiState())
    val state: StateFlow<TopUpUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val balance = getBalance().getOrNull()
            _state.update { it.copy(balance = balance, isBalanceLoading = false) }
        }
    }

    fun onEvent(event: TopUpEvent) {
        val current = _state.value
        if (current.isLoading || current.completedTopUp != null) return

        when (event) {
            is TopUpEvent.AmountChanged -> {
                _state.update { it.copy(amountInput = event.input, errorMessage = null) }
            }
            TopUpEvent.Confirm -> confirm(current.amountMajor ?: return)
        }
    }

    private fun confirm(amount: Double) {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            topUpUseCase(amountMajor = amount)
                .onSuccess { topUp ->
                    _state.update { it.copy(isLoading = false, completedTopUp = topUp) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Top up failed")
                    }
                }
        }
    }
}
