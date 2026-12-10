package com.sazconf.campusfix.feature.reporter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.NotificationItem
import com.sazconf.campusfix.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val markingReadIds: Set<Int> = emptySet(),
    val errorMessage: String? = null
)

/**
 * Fetches user-scoped notifications on screen entry or explicit manual refresh
 * and marks notifications as read (FR-030; no background polling).
 */
class NotificationsViewModel(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState(isLoading = true))
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = notificationRepository.getNotifications()) {
                is Resource.Success -> {
                    val page = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notifications = page?.notifications.orEmpty(),
                            unreadCount = page?.unreadCount ?: 0,
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message ?: "Unable to load notifications."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun markAsRead(notificationId: Int) {
        if (notificationId in _uiState.value.markingReadIds) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    markingReadIds = it.markingReadIds + notificationId,
                    errorMessage = null
                )
            }
            when (val result = notificationRepository.markAsRead(notificationId)) {
                is Resource.Success -> {
                    val updated = result.data
                    _uiState.update { state ->
                        val nextList = state.notifications.map { item ->
                            if (item.id == notificationId) {
                                updated ?: item.copy(isRead = true)
                            } else {
                                item
                            }
                        }
                        state.copy(
                            notifications = nextList,
                            unreadCount = nextList.count { !it.isRead },
                            markingReadIds = state.markingReadIds - notificationId
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            markingReadIds = state.markingReadIds - notificationId,
                            errorMessage = result.message ?: "Unable to mark notification as read."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        fun factory(notificationRepository: NotificationRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NotificationsViewModel(notificationRepository) as T
                }
            }
    }
}
