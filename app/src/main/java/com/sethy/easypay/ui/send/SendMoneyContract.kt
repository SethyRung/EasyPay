package com.sethy.easypay.ui.send

import kotlin.math.roundToLong

data class SendMoneyUiState(
    val amount: String = "0",
    val recipientPhone: String? = null,
    val balance: Double? = null,
    val isBalanceLoading: Boolean = true,
    val isLoading: Boolean = false,
    val feeMinor: Long? = null,
    val isFeeLoading: Boolean = true,
    val isAwaitingRetry: Boolean = false,
    val errorMessage: String? = null
) {
    val amountMinor: Long
        get() = ((amount.toDoubleOrNull() ?: 0.0) * 100).roundToLong()

    val canSend: Boolean
        get() = !isLoading && (!isFeeLoading || isAwaitingRetry) && recipientPhone != null && feeMinor != null && amountMinor > 0
}

sealed interface SendMoneyEvent {
    data class KeypadKeyClicked(val key: String) : SendMoneyEvent
    data class RecipientSelected(val phone: String) : SendMoneyEvent
    data object RefreshFee : SendMoneyEvent
    data object Send : SendMoneyEvent
}

data class TransferCompleted(
    val recipientPhone: String,
    val amount: Double,
    val feeMinor: Long,
    val totalDebitMinor: Long
)

private val RecipientPhone = Regex("(?:\\+[1-9][0-9]{6,14}|[0-9]{7,15})")

internal fun transferPhoneNumber(input: String): String? {
    val phone = input.filterNot { it.isWhitespace() || it in "-()" }
    return phone.takeIf { RecipientPhone.matches(it) }
}
