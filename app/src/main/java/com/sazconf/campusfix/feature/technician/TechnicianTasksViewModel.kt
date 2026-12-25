package com.sazconf.campusfix.feature.technician

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.repository.TechnicianRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TechnicianTasksUiState(
    val isLoading: Boolean = false,
    val tasks: List<Complaint> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null
) {
    val hasActiveSearch: Boolean
        get() = searchQuery.isNotBlank()
}

/**
 * Manages Technician assigned task listing with keyword search only
 * (category filtering is excluded for Technician UI in v2.0 per SRS / Sequence 12).
 */
class TechnicianTasksViewModel(
    private val technicianRepository: TechnicianRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechnicianTasksUiState())
    val uiState: StateFlow<TechnicianTasksUiState> = _uiState.asStateFlow()

    fun loadTasks() {
        val currentQuery = _uiState.value.searchQuery
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (
                val result = technicianRepository.getAssignedTasks(
                    search = currentQuery,
                    page = 1,
                    perPage = 100
                )
            ) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            tasks = result.data.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message ?: "Unable to load assigned tasks."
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
        loadTasks()
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "") }
        loadTasks()
    }

    companion object {
        fun factory(
            technicianRepository: TechnicianRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TechnicianTasksViewModel(technicianRepository = technicianRepository) as T
            }
        }
    }
}
