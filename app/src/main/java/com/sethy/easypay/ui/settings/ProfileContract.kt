package com.sethy.easypay.ui.settings

import com.sethy.easypay.data.model.User

data class ProfileUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val user: User? = null,
    val showLogoutDialog: Boolean = false
)

sealed interface ProfileEvent {
    data object Load : ProfileEvent
    data object EditProfile : ProfileEvent
    data object LogoutClicked : ProfileEvent
    data object ConfirmLogout : ProfileEvent
    data object DismissLogout : ProfileEvent
    data object Back : ProfileEvent
    data object DismissError : ProfileEvent
}

sealed interface ProfileEffect {
    data object NavigateToLogin : ProfileEffect
    data class ShowError(val message: String) : ProfileEffect
    data object NavigateBack : ProfileEffect
}
