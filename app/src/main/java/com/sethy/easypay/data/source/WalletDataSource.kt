package com.sethy.easypay.data.source

import com.sethy.easypay.data.model.Notification
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.User

data class BillPayment(
    val transactionId: String,
    val walletId: String,
    val balanceAfterMinor: Long,
    val amountMinor: Long
)

data class TopUp(
    val transactionId: String,
    val walletId: String,
    val balanceAfterMinor: Long,
    val amountMinor: Long
)

interface WalletDataSource {
    fun setCurrentUser(user: User)
    suspend fun getUser(): Result<User>
    suspend fun getBalance(): Result<Double>
    suspend fun getTransferFeeMinor(): Result<Long>
    suspend fun getTransactions(limit: Int, offset: Int): Result<List<Transaction>>
    suspend fun getTransfer(id: String): Result<Transaction>
    suspend fun createTransfer(
        recipientPhone: String,
        amount: Double,
        idempotencyKey: String,
        note: String?,
        expectedFeeMinor: Long? = null
    ): Result<Transaction>
    suspend fun payBill(
        billerCode: String,
        accountNumber: String,
        amount: Double,
        note: String?,
        requestId: String? = null,
        orderId: String? = null
    ): Result<BillPayment>
    suspend fun topUp(amount: Double, note: String?): Result<TopUp>
    suspend fun getNotifications(): Result<List<Notification>>
    suspend fun markNotificationRead(id: String): Result<Unit>
    suspend fun issueBridgeTicket(): Result<String>
}
