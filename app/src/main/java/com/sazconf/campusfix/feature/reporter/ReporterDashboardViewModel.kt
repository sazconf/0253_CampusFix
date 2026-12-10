package com.sazconf.campusfix.feature.reporter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReporterDashboardUiState(
    val isLoading: Boolean = false,
    val summary: ReporterDashboardSummary = ReporterDashboardSummary(),
    val draftCount: Int = 0,
    val unreadNotificationsCount: Int = 0,
    val errorMessage: String? = null
)

class ReporterDashboardViewModel(
    private val complaintRepository: ComplaintRepository,
    private val draftRepository: DraftRepository,
    private val categoryRepository: CategoryRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReporterDashboardUiState(isLoading = true))
    val uiState: StateFlow<ReporterDashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard(userId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val dashboardDeferred = async { complaintRepository.getReporterDashboard() }
            val draftsDeferred = async { draftRepository.getDrafts(userId) }
            val notificationsDeferred = async { notificationRepository.getNotifications(page = 1, perPage = 1) }
            // Warm up local SQLite category cache opportunistically when online
            val categoriesDeferred = async { categoryRepository.getCategories(forceRefresh = true) }

            val dashboardResult = dashboardDeferred.await()
            val localDrafts = draftsDeferred.await()
            val notificationsResult = notificationsDeferred.await()
            categoriesDeferred.await()

            val unreadCount = (notificationsResult as? Resource.Success)?.data?.unreadCount
                ?: _uiState.value.unreadNotificationsCount

            when (dashboardResult) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            summary = dashboardResult.data ?: ReporterDashboardSummary(),
                            draftCount = localDrafts.size,
                            unreadNotificationsCount = unreadCount,
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            draftCount = localDrafts.size,
                            unreadNotificationsCount = unreadCount,
                            errorMessage = dashboardResult.message ?: "Unable to load dashboard summary."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun refreshLocalDraftCount(userId: Int) {
        viewModelScope.launch {
            val drafts = draftRepository.getDrafts(userId)
            _uiState.update { it.copy(draftCount = drafts.size) }
        }
    }

    companion object {
        fun factory(
            complaintRepository: ComplaintRepository,
            draftRepository: DraftRepository,
            categoryRepository: CategoryRepository,
            notificationRepository: NotificationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ReporterDashboardViewModel(
                    complaintRepository = complaintRepository,
                    draftRepository = draftRepository,
                    categoryRepository = categoryRepository,
                    notificationRepository = notificationRepository
                ) as T
            }
        }
    }
}
