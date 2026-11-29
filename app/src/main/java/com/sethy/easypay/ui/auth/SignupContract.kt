package com.sethy.easypay.ui.auth

data class SignupUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val passwordStrength: PasswordStrength = PasswordStrength.WEAK,
    val passwordRequirements: PasswordRequirements = PasswordRequirements(),
    val termsAccepted: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface SignupEvent {
    data class NameChanged(val name: String) : SignupEvent
    data class EmailChanged(val email: String) : SignupEvent
    data class PhoneChanged(val phone: String) : SignupEvent
    data class PasswordChanged(val password: String) : SignupEvent
    data class ConfirmPasswordChanged(val confirmPassword: String) : SignupEvent
    data class TermsAcceptedChanged(val accepted: Boolean) : SignupEvent
    data object Submit : SignupEvent
    data object DismissError : SignupEvent
}

sealed interface SignupEffect {
    data object NavigateToHome : SignupEffect
    data class ShowError(val message: String) : SignupEffect
}

enum class PasswordStrength {
    WEAK, MEDIUM, STRONG
}

data class PasswordRequirements(
    val minLength: Boolean = false,
    val hasUppercase: Boolean = false,
    val hasLowercase: Boolean = false,
    val hasNumber: Boolean = false
) {
    fun allMet(): Boolean = minLength && hasUppercase && hasLowercase && hasNumber
}
