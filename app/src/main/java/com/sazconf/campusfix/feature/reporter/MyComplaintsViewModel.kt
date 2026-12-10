package com.sazconf.campusfix.feature.reporter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyComplaintsUiState(
    val complaints: List<Complaint> = emptyList(),
    val categories: List<ComplaintCategory> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: ComplaintStatus? = null,
    val selectedCategoryId: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedStatus != null || selectedCategoryId != null
}

/**
 * Drives Reporter's My Complaints list with combined AND filtering
 * across keyword, canonical status, and category (FR-019).
 */
class MyComplaintsViewModel(
    private val complaintRepository: ComplaintRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyComplaintsUiState(isLoading = true))
    val uiState: StateFlow<MyComplaintsUiState> = _uiState.asStateFlow()

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val current = _uiState.value

            val categoriesDeferred = async { categoryRepository.getCategories(forceRefresh = true) }
            val complaintsDeferred = async {
                complaintRepository.getComplaints(
                    search = current.searchQuery,
                    status = current.selectedStatus,
                    categoryId = current.selectedCategoryId
                )
            }

            val categoriesResult = categoriesDeferred.await()
            val complaintsResult = complaintsDeferred.await()

            val categories = (categoriesResult as? Resource.Success)?.data?.categories
                ?: _uiState.value.categories

            when (complaintsResult) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            categories = categories,
                            complaints = complaintsResult.data.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            categories = categories,
                            errorMessage = complaintsResult.message ?: "Unable to load complaints."
                        )
                    }
                }
                is Resource.Loading -> Unit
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
        viewModelScope.launch {
            val current = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (
                val result = complaintRepository.getComplaints(
                    search = current.searchQuery,
                    status = current.selectedStatus,
                    categoryId = current.selectedCategoryId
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
                            errorMessage = result.message ?: "Unable to retrieve complaints."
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
            categoryRepository: CategoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MyComplaintsViewModel(
                    complaintRepository = complaintRepository,
                    categoryRepository = categoryRepository
                ) as T
            }
        }
    }
}
