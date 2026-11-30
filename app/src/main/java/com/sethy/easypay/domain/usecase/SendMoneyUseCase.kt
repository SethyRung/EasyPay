package com.sethy.easypay.domain.usecase

import com.sethy.easypay.data.model.Transaction
import com.sethy.easypay.data.repository.WalletRepository
import javax.inject.Inject

class SendMoneyUseCase @Inject constructor(
    private val walletRepository: WalletRepository
) {
    suspend fun getFeeMinor(): Result<Long> = walletRepository.getTransferFeeMinor()

    suspend operator fun invoke(
        recipientPhone: String,
        amount: Double,
        note: String? = null,
        idempotencyKey: String,
        expectedFeeMinor: Long? = null
    ): Result<Transaction> = walletRepository.createTransfer(recipientPhone, amount, note, idempotencyKey, expectedFeeMinor)
}
