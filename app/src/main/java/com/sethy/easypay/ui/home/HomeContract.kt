package com.sethy.easypay.ui.home

import com.sethy.easypay.data.model.User

data class HomeUiState(
    val isLoading: Boolean = true,
    val balance: Double? = null,
    val balanceRefreshFailed: Boolean = false,
    val user: User? = null
)

sealed interface HomeEvent {
    data object Refresh : HomeEvent
    data object MiniAppsClick : HomeEvent
    data object SendMoneyClick : HomeEvent
}

sealed interface HomeEffect {
    data object NavigateToMiniApps : HomeEffect
    data object NavigateToSendMoney : HomeEffect
}
