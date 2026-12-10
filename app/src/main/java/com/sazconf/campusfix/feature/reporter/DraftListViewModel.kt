package com.sazconf.campusfix.feature.reporter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.ComplaintDraft
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DraftListUiState(
    val drafts: List<ComplaintDraft> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val submittingDraftId: Long? = null,
    val deletingDraftId: Long? = null,
    val hasCachedCategories: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class DraftListViewModel(
    private val draftRepository: DraftRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DraftListUiState(isLoading = true))
    val uiState: StateFlow<DraftListUiState> = _uiState.asStateFlow()

    fun loadDrafts(userId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val query = _uiState.value.searchQuery
            val drafts = if (query.isBlank()) {
                draftRepository.getDrafts(userId)
            } else {
                draftRepository.searchDrafts(userId, query)
            }
            val cachedCategories = categoryRepository.getCachedCategories()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    drafts = drafts,
                    hasCachedCategories = cachedCategories.isNotEmpty()
                )
            }
        }
    }

    fun onSearchQueryChange(userId: Int, query: String) {
        _uiState.update { it.copy(searchQuery = query, errorMessage = null) }
        viewModelScope.launch {
            val drafts = if (query.isBlank()) {
                draftRepository.getDrafts(userId)
            } else {
                draftRepository.searchDrafts(userId, query)
            }
            _uiState.update { it.copy(drafts = drafts) }
        }
    }

    fun deleteDraft(userId: Int, draftId: Long) {
        if (isActionInProgress()) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingDraftId = draftId, errorMessage = null, infoMessage = null) }
            when (val result = draftRepository.deleteDraft(userId, draftId)) {
                is Resource.Success -> {
                    val refreshed = queryCurrentDrafts(userId)
                    _uiState.update {
                        it.copy(
                            deletingDraftId = null,
                            drafts = refreshed,
                            infoMessage = "Draft deleted."
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            deletingDraftId = null,
                            errorMessage = result.message ?: "Failed to delete draft."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun submitDraft(userId: Int, draftId: Long) {
        if (isActionInProgress()) return
        viewModelScope.launch {
            _uiState.update { it.copy(submittingDraftId = draftId, errorMessage = null, infoMessage = null) }
            when (val result = draftRepository.submitDraft(userId, draftId)) {
                is Resource.Success -> {
                    val refreshed = queryCurrentDrafts(userId)
                    _uiState.update {
                        it.copy(
                            submittingDraftId = null,
                            drafts = refreshed,
                            infoMessage = "Draft submitted as complaint #${result.data?.id ?: ""}."
                        )
                    }
                }
                is Resource.Error -> {
                    // Draft and photo remain preserved per FR-017 / NFR-006
                    _uiState.update {
                        it.copy(
                            submittingDraftId = null,
                            errorMessage = result.message
                                ?: "Submission failed. Your draft and photo remain saved."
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

    private fun isActionInProgress(): Boolean {
        val state = _uiState.value
        return state.submittingDraftId != null || state.deletingDraftId != null
    }

    private suspend fun queryCurrentDrafts(userId: Int): List<ComplaintDraft> {
        val query = _uiState.value.searchQuery
        return if (query.isBlank()) {
            draftRepository.getDrafts(userId)
        } else {
            draftRepository.searchDrafts(userId, query)
        }
    }

    companion object {
        fun factory(
            draftRepository: DraftRepository,
            categoryRepository: CategoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DraftListViewModel(
                    draftRepository = draftRepository,
                    categoryRepository = categoryRepository
                ) as T
            }
        }
    }
}
