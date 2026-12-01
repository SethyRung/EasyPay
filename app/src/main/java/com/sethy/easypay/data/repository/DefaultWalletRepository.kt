package com.sethy.easypay.data.repository

import com.sethy.easypay.data.auth.AuthSessionNotifier
import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.model.User
import com.sethy.easypay.data.source.BillPayment
import com.sethy.easypay.data.source.TopUp
import com.sethy.easypay.data.source.WalletDataSource
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class DefaultWalletRepository @Inject constructor(
    private val dataSource: Provider<WalletDataSource>,
    authSessionNotifier: AuthSessionNotifier
) : BaseRepository(authSessionNotifier), WalletRepository {

    private val walletDataSource get() = dataSource.get()

    override suspend fun getCurrentUser(): Result<User> = walletDataSource.getUser()

    override suspend fun getBalance(): Result<Double> = walletDataSource.getBalance()

    override suspend fun getTransferFeeMinor(): Result<Long> = walletDataSource.getTransferFeeMinor()

    override suspend fun getTransactions(
        limit: Int,
        offset: Int
    ): Result<List<Transaction>> = walletDataSource.getTransactions(limit, offset)

    override suspend fun getTransfer(id: String): Result<Transaction> =
        walletDataSource.getTransfer(id)

    override suspend fun createTransfer(
        recipientPhone: String,
        amount: Double,
        note: String?,
        idempotencyKey: String,
        expectedFeeMinor: Long?
    ): Result<Transaction> = walletDataSource.createTransfer(
        recipientPhone = recipientPhone,
        amount = amount,
        idempotencyKey = idempotencyKey,
        note = note,
        expectedFeeMinor = expectedFeeMinor
    )

    override suspend fun payBill(
        billerCode: String,
        accountNumber: String,
        amount: Double,
        note: String?,
        requestId: String?,
        orderId: String?
    ): Result<BillPayment> =
        walletDataSource.payBill(billerCode, accountNumber, amount, note, requestId, orderId)

    override suspend fun topUp(amount: Double, note: String?): Result<TopUp> =
        walletDataSource.topUp(amount, note)
}
