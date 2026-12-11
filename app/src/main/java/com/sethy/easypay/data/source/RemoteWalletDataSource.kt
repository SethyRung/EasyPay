package com.sethy.easypay.data.source

import com.sethy.easypay.data.api.AuthApi
import com.sethy.easypay.data.api.NotificationApi
import com.sethy.easypay.data.api.WalletApi
import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.dto.ApiResponseCode
import com.sethy.easypay.data.dto.BillPaymentRequest
import com.sethy.easypay.data.dto.CreateTransferDto
import com.sethy.easypay.data.dto.TopUpRequest
import com.sethy.easypay.data.dto.requireSession
import com.sethy.easypay.data.mapper.toBalance
import com.sethy.easypay.data.mapper.toBillPayment
import com.sethy.easypay.data.mapper.toNotification
import com.sethy.easypay.data.mapper.toTopUp
import com.sethy.easypay.data.mapper.toTransaction
import com.sethy.easypay.data.mapper.toUser
import com.sethy.easypay.data.model.Notification
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.User
import com.sethy.easypay.data.repository.BaseRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteWalletDataSource @Inject constructor(
    private val walletApi: WalletApi,
    private val notificationApi: NotificationApi,
    private val authApi: AuthApi,
    authSessionNotifier: AuthSessionNotifier
) : BaseRepository(authSessionNotifier), WalletDataSource {

    @Volatile
    private var currentUserId: String? = null

    override fun setCurrentUser(user: User) {
        currentUserId = user.id
    }

    override suspend fun getUser(): Result<User> = safeApiCall {
        authApi.getSession().requireSession()
    }.map { it.user.toUser() }.onSuccess { currentUserId = it.id }

    override suspend fun getBalance(): Result<Double> = safeApiCall {
        walletApi.getBalance()
    }.map { it.toBalance() }

    override suspend fun getTransactions(limit: Int, offset: Int): Result<List<Transaction>> = safeApiCall {
        walletApi.getTransactions(limit, offset)
    }.map { response ->
        response.transactions.map { it.toTransaction() }
    }

    override suspend fun getTransfer(id: String): Result<Transaction> = safeApiCall {
        walletApi.getTransfer(id)
    }.map { receipt ->
        val userId = currentUserId ?: getUser().getOrNull()?.id
        receipt.toTransaction(currentUserId = userId)
    }

    override suspend fun getTransferFeeMinor(): Result<Long> = safeApiCall {
        walletApi.getTransferFee()
    }.map { it.feeMinor }

    override suspend fun createTransfer(
        recipientPhone: String,
        amount: Double,
        idempotencyKey: String,
        note: String?,
        expectedFeeMinor: Long?
    ): Result<Transaction> = safeApiCall {
        walletApi.createTransfer(CreateTransferDto(recipientPhone, amount, idempotencyKey, note, expectedFeeMinor))
    }.map { it.toTransaction() }

    override suspend fun payBill(
        billerCode: String,
        accountNumber: String,
        amount: Double,
        note: String?,
        requestId: String?,
        orderId: String?
    ): Result<BillPayment> = safeApiCall {
        walletApi.payBill(
            BillPaymentRequest(
                billerCode,
                accountNumber,
                amount,
                note,
                requestId,
                orderId
            )
        )
    }.map { it.toBillPayment() }

    override suspend fun topUp(amount: Double, note: String?): Result<TopUp> = safeApiCall {
        walletApi.topUp(TopUpRequest(amount, note))
    }.map { it.toTopUp() }

    override suspend fun getNotifications(): Result<List<Notification>> = safeApiCall {
        notificationApi.getNotifications()
    }.map { response ->
        response.map { it.toNotification() }
    }

    override suspend fun markNotificationRead(id: String): Result<Unit> = safeApiCall {
        notificationApi.markAsRead(id)
    }.mapCatching {
        if (!it.success) throw ApiException("Server did not mark the notification as read", ApiResponseCode.Error.value)
    }

    override suspend fun issueBridgeTicket(): Result<String> = safeApiCall {
        walletApi.bridgeIssue()
    }.map { it.ticket }
}
