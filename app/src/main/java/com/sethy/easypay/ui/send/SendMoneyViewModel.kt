package com.sethy.easypay.ui.send

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethy.easypay.data.dto.ApiResponseCode
import com.sethy.easypay.data.local.PendingTransfer
import com.sethy.easypay.data.local.PendingTransferStore
import com.sethy.easypay.data.repository.BaseRepository.ApiException
import com.sethy.easypay.domain.usecase.GetBalanceUseCase
import com.sethy.easypay.domain.usecase.GetCurrentUserUseCase
import com.sethy.easypay.domain.usecase.SendMoneyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToLong

@HiltViewModel
class SendMoneyViewModel @Inject constructor(
    private val sendMoneyUseCase: SendMoneyUseCase,
    private val getBalance: GetBalanceUseCase,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val attempts: PendingTransferStore
) : ViewModel() {

    private var userId: String? = null
    private var pendingAttempt: PendingTransfer? = null
    private val _state = MutableStateFlow(SendMoneyUiState())
    val state: StateFlow<SendMoneyUiState> = _state.asStateFlow()

    private val _effect = Channel<TransferCompleted>(Channel.BUFFERED)
    val effect: Flow<TransferCompleted> = _effect.receiveAsFlow()

    init {
        loadTransferDetails()
        viewModelScope.launch {
            val balance = getBalance().getOrNull()
            _state.update { it.copy(balance = balance, isBalanceLoading = false) }
        }
    }

    private fun loadTransferDetails() {
        _state.update { it.copy(isFeeLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val account = userId ?: getCurrentUser().getOrNull()?.id
            if (account == null) {
                _state.update { it.copy(isFeeLoading = false, errorMessage = "Unable to load your account.") }
                return@launch
            }
            val pending = try {
                attempts.read(account)
            } catch (_: IOException) {
                _state.update { it.copy(isFeeLoading = false, errorMessage = "Unable to check for a pending transfer.") }
                return@launch
            }
            userId = account
            if (pending != null) {
                showPending(pending)
            } else {
                refreshFee()
            }
        }
    }

    private suspend fun refreshFee() {
        val fee = sendMoneyUseCase.getFeeMinor().getOrNull()?.takeIf { it >= 0 }
        _state.update { it.copy(feeMinor = fee, isFeeLoading = false) }
    }

    fun onEvent(event: SendMoneyEvent) {
        if (_state.value.isLoading || (_state.value.isAwaitingRetry && event != SendMoneyEvent.Send)) return

        when (event) {
            is SendMoneyEvent.KeypadKeyClicked -> applyKey(event.key)
            is SendMoneyEvent.RecipientSelected -> {
                val phone = transferPhoneNumber(event.phone) ?: return
                _state.update { it.copy(recipientPhone = phone, errorMessage = null) }
            }
            SendMoneyEvent.RefreshFee -> if (!_state.value.isFeeLoading) loadTransferDetails()
            SendMoneyEvent.Send -> sendMoney()
        }
    }

    private fun applyKey(key: String) {
        _state.update { it.copy(amount = applyAmountKey(it.amount, key), errorMessage = null) }
    }

    private fun sendMoney() {
        val current = _state.value
        val account = userId ?: return
        val recipient = current.recipientPhone ?: return
        val amount = current.amount.toDoubleOrNull() ?: return
        val fee = current.feeMinor ?: return
        if (!current.canSend) return

        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val requested = pendingAttempt ?: PendingTransfer(UUID.randomUUID().toString(), recipient, current.amount, fee)
            val attempt = try {
                attempts.save(account, requested)
            } catch (_: IOException) {
                _state.update { it.copy(isLoading = false, errorMessage = "Unable to save the transfer. Try again.") }
                return@launch
            }
            if (attempt != requested) {
                showPending(attempt)
                return@launch
            }
            pendingAttempt = attempt
            sendMoneyUseCase(recipient, amount, idempotencyKey = attempt.key, expectedFeeMinor = fee)
                .onSuccess { transaction ->
                    if (!clearAttempt(account, attempt)) return@launch
                    _effect.send(
                        TransferCompleted(
                            recipient,
                            transaction.amount,
                            transaction.feeMinor,
                            transaction.totalDebitMinor
                                ?: (transaction.amount * 100).roundToLong() + transaction.feeMinor
                        )
                    )
                }
                .onFailure { error ->
                    if (isRejected(error)) {
                        if (!clearAttempt(account, attempt)) return@launch
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isAwaitingRetry = false,
                                isFeeLoading = true,
                                errorMessage = error.message ?: "Transfer failed"
                            )
                        }
                        refreshFee()
                    } else {
                        showPending(attempt)
                    }
                }
        }
    }

    private suspend fun clearAttempt(account: String, attempt: PendingTransfer): Boolean = try {
        attempts.clear(account, attempt.key)
        pendingAttempt = null
        true
    } catch (_: IOException) {
        showPending(attempt)
        false
    }

    private fun showPending(attempt: PendingTransfer) {
        pendingAttempt = attempt
        _state.update {
            it.copy(
                amount = attempt.amount,
                recipientPhone = attempt.recipient,
                feeMinor = attempt.feeMinor,
                isFeeLoading = false,
                isLoading = false,
                isAwaitingRetry = true,
                errorMessage = "Transfer status is unknown. Retry to check the same transfer."
            )
        }
    }

    private fun isRejected(error: Throwable): Boolean = when (error) {
        is ApiException -> when (ApiResponseCode.fromValue(error.code)) {
            ApiResponseCode.NotFound, ApiResponseCode.ValidationError, ApiResponseCode.InvalidRequest,
            ApiResponseCode.InsufficientBalance -> true
            else -> false
        }
        is IllegalStateException, is IllegalArgumentException -> true
        else -> ((error as? HttpException) ?: (error.cause as? HttpException))?.code() in listOf(400, 404, 422)
    }

    private fun applyAmountKey(amount: String, key: String): String = when (key) {
        "⌫" -> if (amount.length > 1) amount.dropLast(1) else "0"
        "." -> if (amount.contains(".")) amount else "$amount."
        else -> {
            val decimalLength = amount.substringAfter('.', "").length
            when {
                key.length != 1 || key[0] !in '0'..'9' -> amount
                amount == "0" -> key
                '.' in amount -> if (decimalLength >= 2) amount else amount + key
                amount.length >= 8 -> amount
                else -> amount + key
            }
        }
    }
}
