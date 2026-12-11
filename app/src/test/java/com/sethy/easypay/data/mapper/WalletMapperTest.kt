package com.sethy.easypay.data.mapper

import com.sethy.easypay.data.dto.TransferReceiptDto
import com.sethy.easypay.data.model.TransactionStatus
import com.sethy.easypay.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class WalletMapperTest {

    private fun receipt(
        senderUserId: String = "sender-1",
        recipientUserId: String = "recipient-2",
        status: String = "completed"
    ) = TransferReceiptDto(
        id = "tr-1",
        senderUserId = senderUserId,
        recipientUserId = recipientUserId,
        amountMinor = 2500,
        amount = 25.0,
        feeMinor = 100,
        fee = 1.0,
        totalDebitMinor = 2600,
        totalDebit = 26.0,
        status = status,
        idempotencyKey = "idem-1",
        note = "Lunch",
        createdAt = "2026-07-16T10:00:00Z",
        senderBalanceBeforeMinor = 10000,
        senderBalanceAfterMinor = 7400,
        recipientBalanceBeforeMinor = 0,
        recipientBalanceAfterMinor = 2500
    )

    @Test
    fun transfer_receipt_maps_sent_for_sender() {
        val tx = receipt().toTransaction(currentUserId = "sender-1")
        assertEquals(TransactionType.SENT, tx.type)
    }

    @Test
    fun transfer_receipt_maps_received_for_recipient() {
        val tx = receipt().toTransaction(currentUserId = "recipient-2")
        assertEquals(TransactionType.RECEIVED, tx.type)
    }

    @Test
    fun transfer_receipt_defaults_to_sent_when_current_user_id_is_null() {
        val tx = receipt().toTransaction(currentUserId = null)
        assertEquals(TransactionType.SENT, tx.type)
    }

    @Test
    fun transfer_receipt_maps_sent_when_sender_equals_recipient() {
        val tx = receipt(senderUserId = "u-1", recipientUserId = "u-1").toTransaction(currentUserId = "u-1")
        assertEquals(TransactionType.SENT, tx.type)
    }

    @Test
    fun transfer_receipt_maps_status_values() {
        assertEquals(TransactionStatus.COMPLETED, receipt(status = "completed").toTransaction().status)
        assertEquals(TransactionStatus.PENDING, receipt(status = "pending").toTransaction().status)
        assertEquals(TransactionStatus.FAILED, receipt(status = "FAILED").toTransaction().status)
    }
}
