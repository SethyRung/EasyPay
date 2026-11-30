package com.sethy.easypay.ui.send

data class SendMoneyUiState(
    val amount: String = "",
    val recipientPhone: String? = null,
    val balance: Double? = null,
    val isBalanceLoading: Boolean = true,
    val isLoading: Boolean = false,
    val feeMinor: Long? = null,
    val isFeeLoading: Boolean = true,
    val isAwaitingRetry: Boolean = false,
    val errorMessage: String? = null
) {
    private val normalizedAmount = amount.trim().replace(',', '.')
    private val parsedAmount = normalizedAmount.takeIf(TransferAmount::matches)?.toBigDecimalOrNull()
    val amountMinor = parsedAmount?.movePointRight(2)?.longValueExact() ?: 0L
    val amountError = if (parsedAmount == null && normalizedAmount.isNotEmpty() && normalizedAmount != ".") {
        "Enter up to 8 digits before the decimal and 2 after."
    } else {
        null
    }

    val canSend: Boolean
        get() = !isLoading && (!isFeeLoading || isAwaitingRetry) && recipientPhone != null && feeMinor != null && amountMinor > 0
}

sealed interface SendMoneyEvent {
    data class AmountChanged(val input: String) : SendMoneyEvent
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
private val TransferAmount = Regex("""(?:[0-9]{1,8}(?:\.[0-9]{0,2})?|\.[0-9]{1,2})""")

internal fun transferPhoneNumber(input: String): String? {
    val phone = input.filterNot { it.isWhitespace() || it in "-()" }
    return phone.takeIf { RecipientPhone.matches(it) }
}
