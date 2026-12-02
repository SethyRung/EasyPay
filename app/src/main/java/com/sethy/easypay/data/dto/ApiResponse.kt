package com.sethy.easypay.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val status: Status,
    val data: T? = null,
    val meta: Meta? = null
)

@Serializable
data class ActionResponse(val success: Boolean)

@Serializable
data class Status(
    val code: String,
    val message: String,
    val requestId: String,
    val requestTime: Long
)

enum class ApiResponseCode(val value: String) {
    Success("SUCCESS"),
    Error("ERROR"),
    NotFound("NOT_FOUND"),
    ValidationError("VALIDATION_ERROR"),
    Unauthorized("UNAUTHORIZED"),
    Forbidden("FORBIDDEN"),
    InvalidRequest("INVALID_REQUEST"),
    InternalError("INTERNAL_ERROR"),
    InsufficientBalance("INSUFFICIENT_BALANCE"),
    PaymentDeclined("PAYMENT_DECLINED"),
    UserCancelled("USER_CANCELLED"),
    DuplicateRequest("DUPLICATE_REQUEST");

    companion object {
        fun fromValue(value: String): ApiResponseCode? =
            entries.find { it.value == value }
    }
}

@Serializable
data class Meta(
    val total: Int,
    val limit: Int,
    val offset: Int
)
