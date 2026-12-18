package com.sazconf.campusfix.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val isLoading: Boolean = false,
    val summary: AdminDashboardSummary = AdminDashboardSummary(),
    val unreadNotificationsCount: Int = 0,
    val errorMessage: String? = null
)

class AdminDashboardViewModel(
    private val complaintRepository: ComplaintRepository,
    private val categoryRepository: CategoryRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val dashboardDeferred = async { complaintRepository.getAdminDashboard() }
            val notificationsDeferred = async { notificationRepository.getNotifications(page = 1, perPage = 50) }
            val categoriesDeferred = async { categoryRepository.getCategories(forceRefresh = true) }

            val dashboardResult = dashboardDeferred.await()
            val notificationsResult = notificationsDeferred.await()
            categoriesDeferred.await()

            val unreadCount = when (notificationsResult) {
                is Resource.Success -> notificationsResult.data?.unreadCount ?: 0
                else -> _uiState.value.unreadNotificationsCount
            }

            when (dashboardResult) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            summary = dashboardResult.data ?: AdminDashboardSummary(),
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
                            errorMessage = dashboardResult.message ?: "Unable to load admin dashboard."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        fun factory(
            complaintRepository: ComplaintRepository,
            categoryRepository: CategoryRepository,
            notificationRepository: NotificationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminDashboardViewModel(
                    complaintRepository = complaintRepository,
                    categoryRepository = categoryRepository,
                    notificationRepository = notificationRepository
                ) as T
            }
        }
    }
}
