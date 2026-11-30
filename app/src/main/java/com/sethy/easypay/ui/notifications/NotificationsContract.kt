package com.sethy.easypay.ui.notifications

import com.sethy.easypay.data.model.Notification
import com.sethy.easypay.data.model.NotificationType

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val transientErrorMessage: String? = null,
    val selectedTab: NotificationTab = NotificationTab.ALERTS,
    val notifications: List<Notification> = emptyList()
)

enum class NotificationTab(val label: String, val types: Set<NotificationType>) {
    ALERTS("My Alerts", setOf(NotificationType.ALERT)),
    TRANSACTIONS("Transactions", setOf(NotificationType.RECEIPT)),
    ANNOUNCEMENTS("Announcements", setOf(NotificationType.INFO, NotificationType.PROMO))
}

sealed interface NotificationsEvent {
    data object Load : NotificationsEvent
    data class TabSelected(val tab: NotificationTab) : NotificationsEvent
    data class NotificationClicked(val id: String) : NotificationsEvent
    data object MarkAllRead : NotificationsEvent
    data object DismissError : NotificationsEvent
    data object DismissTransientError : NotificationsEvent
}

sealed interface NotificationsEffect {
    data class NavigateToTransactionDetail(val id: String) : NotificationsEffect
}
