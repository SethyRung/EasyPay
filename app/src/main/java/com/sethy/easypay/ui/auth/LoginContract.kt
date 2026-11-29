package com.sethy.easypay.ui.auth

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val emailTouched: Boolean = false,
    val passwordTouched: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface LoginEvent {
    data class EmailChanged(val email: String) : LoginEvent
    data class PasswordChanged(val password: String) : LoginEvent
    data object EmailTouched : LoginEvent
    data object PasswordTouched : LoginEvent
    data object Submit : LoginEvent
    data object DismissError : LoginEvent
}

sealed interface LoginEffect {
    data object NavigateToHome : LoginEffect
    data class ShowError(val message: String) : LoginEffect
}
