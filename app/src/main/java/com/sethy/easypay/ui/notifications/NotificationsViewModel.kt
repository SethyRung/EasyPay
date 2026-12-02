package com.sethy.easypay.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethy.easypay.data.model.NotificationType
import com.sethy.easypay.domain.usecase.GetNotificationsUseCase
import com.sethy.easypay.domain.usecase.MarkNotificationReadUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val getNotifications: GetNotificationsUseCase,
    private val markNotificationRead: MarkNotificationReadUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    private val _effect = Channel<NotificationsEffect>(Channel.BUFFERED)
    val effect: Flow<NotificationsEffect> = _effect.receiveAsFlow()

    fun onEvent(event: NotificationsEvent) {
        when (event) {
            NotificationsEvent.Load -> load()
            is NotificationsEvent.TabSelected -> {
                _state.value = _state.value.copy(selectedTab = event.tab)
            }
            is NotificationsEvent.NotificationClicked -> {
                val notification = _state.value.notifications.firstOrNull { it.id == event.id } ?: return
                if (!notification.isRead) viewModelScope.launch { markAsRead(notification.id) }
                val receiptId = notification.receiptId
                if (notification.type == NotificationType.RECEIPT && notification.receiptType == "TRANSFER" && !receiptId.isNullOrBlank()) {
                    viewModelScope.launch { _effect.send(NotificationsEffect.NavigateToTransactionDetail(receiptId)) }
                }
            }
            NotificationsEvent.MarkAllRead -> markAllAsRead()
            NotificationsEvent.DismissError -> {
                _state.value = _state.value.copy(errorMessage = null)
            }
            NotificationsEvent.DismissTransientError -> {
                _state.value = _state.value.copy(transientErrorMessage = null)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            getNotifications()
                .onSuccess { notifications ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        notifications = notifications
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load notifications"
                    )
                }
        }
    }

    private suspend fun markAsRead(id: String) {
        markNotificationRead(id)
            .onSuccess {
                val updated = _state.value.notifications.map {
                    if (it.id == id) it.copy(isRead = true) else it
                }
                _state.value = _state.value.copy(notifications = updated)
            }
            .onFailure { error ->
                _state.value = _state.value.copy(
                    transientErrorMessage = error.message ?: "Failed to mark read"
                )
            }
    }

    private fun markAllAsRead() {
        viewModelScope.launch {
            _state.value.notifications
                .filter { !it.isRead }
                .forEach { markAsRead(it.id) }
        }
    }
}
