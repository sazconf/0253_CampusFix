package com.sazconf.campusfix.feature.technician

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.TechnicianDashboardSummary
import com.sazconf.campusfix.domain.repository.NotificationRepository
import com.sazconf.campusfix.domain.repository.TechnicianRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TechnicianDashboardUiState(
    val isLoading: Boolean = false,
    val summary: TechnicianDashboardSummary = TechnicianDashboardSummary(),
    val unreadNotificationsCount: Int = 0,
    val errorMessage: String? = null
)

class TechnicianDashboardViewModel(
    private val technicianRepository: TechnicianRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechnicianDashboardUiState())
    val uiState: StateFlow<TechnicianDashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val dashboardDeferred = async { technicianRepository.getTechnicianDashboard() }
            val notificationsDeferred = async {
                notificationRepository.getNotifications(page = 1, perPage = 50)
            }

            val dashboardResult = dashboardDeferred.await()
            val notificationsResult = notificationsDeferred.await()

            val unreadCount = when (notificationsResult) {
                is Resource.Success -> notificationsResult.data?.unreadCount ?: 0
                else -> _uiState.value.unreadNotificationsCount
            }

            when (dashboardResult) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            summary = dashboardResult.data ?: TechnicianDashboardSummary(),
                            unreadNotificationsCount = unreadCount,
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            unreadNotificationsCount = unreadCount,
                            errorMessage = dashboardResult.message ?: "Unable to load technician dashboard."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        fun factory(
            technicianRepository: TechnicianRepository,
            notificationRepository: NotificationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TechnicianDashboardViewModel(
                    technicianRepository = technicianRepository,
                    notificationRepository = notificationRepository
                ) as T
            }
        }
    }
}
