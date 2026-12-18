package com.sazconf.campusfix.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminComplaintsUiState(
    val isLoading: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val complaints: List<Complaint> = emptyList(),
    val categories: List<ComplaintCategory> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: ComplaintStatus? = null,
    val selectedCategoryId: Int? = null,
    val deletingComplaintId: Int? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedStatus != null || selectedCategoryId != null
}

class AdminComplaintsViewModel(
    private val complaintRepository: ComplaintRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminComplaintsUiState())
    val uiState: StateFlow<AdminComplaintsUiState> = _uiState.asStateFlow()

    fun loadInitial() {
        loadCategories()
        refreshComplaints()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true) }
            when (val result = categoryRepository.getCategories(forceRefresh = false)) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            categories = result.data?.categories.orEmpty()
                        )
                    }
                }
                else -> {
                    val cached = categoryRepository.getCachedCategories()
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            categories = cached
                        )
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun applySearch() {
        refreshComplaints()
    }

    fun onStatusFilterSelected(status: ComplaintStatus?) {
        _uiState.update { it.copy(selectedStatus = status) }
        refreshComplaints()
    }

    fun onCategoryFilterSelected(categoryId: Int?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
        refreshComplaints()
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedStatus = null,
                selectedCategoryId = null
            )
        }
        refreshComplaints()
    }

    fun refreshComplaints() {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (
                val result = complaintRepository.getComplaints(
                    search = current.searchQuery,
                    status = current.selectedStatus,
                    categoryId = current.selectedCategoryId,
                    page = 1,
                    perPage = 100
                )
            ) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            complaints = result.data.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message ?: "Failed to load complaints."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteComplaint(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    deletingComplaintId = complaintId,
                    errorMessage = null,
                    infoMessage = null
                )
            }
            when (val result = complaintRepository.deleteComplaint(complaintId)) {
                is Resource.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            deletingComplaintId = null,
                            complaints = state.complaints.filterNot { it.id == complaintId },
                            infoMessage = "Complaint #$complaintId permanently deleted."
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            deletingComplaintId = null,
                            errorMessage = result.message ?: "Failed to delete complaint."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    companion object {
        fun factory(
            complaintRepository: ComplaintRepository,
            categoryRepository: CategoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminComplaintsViewModel(
                    complaintRepository = complaintRepository,
                    categoryRepository = categoryRepository
                ) as T
            }
        }
    }
}
