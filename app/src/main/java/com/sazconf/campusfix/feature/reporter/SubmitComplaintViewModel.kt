package com.sazconf.campusfix.feature.reporter

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.repository.CategoryRepositoryImpl
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SubmitCompletedAction {
    DRAFT_SAVED,
    COMPLAINT_SUBMITTED
}

data class SubmitComplaintUiState(
    val editingDraftId: Long? = null,
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val selectedCategoryId: Int? = null,
    val selectedCategoryName: String? = null,
    val photoPath: String? = null,
    val categories: List<ComplaintCategory> = emptyList(),
    val isCategoriesFromCache: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val isLoadingDraft: Boolean = false,
    val categoriesUnavailableMessage: String? = null,
    val titleError: String? = null,
    val categoryError: String? = null,
    val descriptionError: String? = null,
    val locationError: String? = null,
    val photoError: String? = null,
    val isProcessingPhoto: Boolean = false,
    val isSavingDraft: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val completedAction: SubmitCompletedAction? = null,
    val submittedComplaintId: Int? = null
) {
    /**
     * FR-015: If opened offline before any category sync has succeeded,
     * creating or saving a new draft is blocked with a clear internet-required message.
     */
    val isNewDraftBlockedWithoutCategories: Boolean
        get() = editingDraftId == null && !isLoadingCategories && categories.isEmpty()

    val isBusy: Boolean
        get() = isLoadingCategories || isLoadingDraft || isProcessingPhoto || isSavingDraft || isSubmitting
}

class SubmitComplaintViewModel(
    private val categoryRepository: CategoryRepository,
    private val complaintRepository: ComplaintRepository,
    private val draftRepository: DraftRepository,
    private val localPhotoStorage: LocalPhotoStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubmitComplaintUiState())
    val uiState: StateFlow<SubmitComplaintUiState> = _uiState.asStateFlow()

    private var originalDraftPhotoPath: String? = null
    private var unsavedTempPhotoPath: String? = null
    private var initializedKey: String? = null

    fun initialize(userId: Int, draftId: Long?) {
        val key = "$userId:${draftId ?: "new"}"
        if (initializedKey == key) return
        initializedKey = key

        viewModelScope.launch {
            _uiState.update {
                SubmitComplaintUiState(
                    editingDraftId = draftId,
                    isLoadingCategories = true,
                    isLoadingDraft = draftId != null
                )
            }

            loadCategoriesInternal()

            if (draftId != null) {
                val draft = draftRepository.getDraftById(userId, draftId)
                if (draft != null) {
                    originalDraftPhotoPath = draft.photoUri
                    val resolvedCategoryName = _uiState.value.categories
                        .firstOrNull { it.id == draft.categoryId }?.name
                        ?: draft.categoryName
                    _uiState.update {
                        it.copy(
                            isLoadingDraft = false,
                            title = draft.title,
                            description = draft.description,
                            location = draft.location,
                            selectedCategoryId = draft.categoryId,
                            selectedCategoryName = resolvedCategoryName,
                            photoPath = draft.photoUri
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingDraft = false,
                            errorMessage = "Draft could not be found for your account."
                        )
                    }
                }
            }
        }
    }

    fun retryLoadCategories() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingCategories = true,
                    categoriesUnavailableMessage = null,
                    errorMessage = null
                )
            }
            loadCategoriesInternal()
        }
    }

    private suspend fun loadCategoriesInternal() {
        when (val result = categoryRepository.getCategories(forceRefresh = true)) {
            is Resource.Success -> {
                val loaded = result.data?.categories.orEmpty()
                val isFromCache = result.data?.isFromCache ?: false
                _uiState.update { current ->
                    val resolvedName = current.selectedCategoryId?.let { id ->
                        loaded.firstOrNull { it.id == id }?.name ?: current.selectedCategoryName
                    }
                    current.copy(
                        isLoadingCategories = false,
                        categories = loaded,
                        isCategoriesFromCache = isFromCache,
                        selectedCategoryName = resolvedName,
                        categoriesUnavailableMessage = if (loaded.isEmpty()) {
                            CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE
                        } else {
                            null
                        }
                    )
                }
            }
            is Resource.Error -> {
                _uiState.update {
                    it.copy(
                        isLoadingCategories = false,
                        categories = emptyList(),
                        isCategoriesFromCache = false,
                        categoriesUnavailableMessage = result.message
                            ?: CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE
                    )
                }
            }
            is Resource.Loading -> Unit
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null, errorMessage = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, descriptionError = null, errorMessage = null) }
    }

    fun onLocationChange(value: String) {
        _uiState.update { it.copy(location = value, locationError = null, errorMessage = null) }
    }

    fun onCategorySelected(category: ComplaintCategory) {
        _uiState.update {
            it.copy(
                selectedCategoryId = category.id,
                selectedCategoryName = category.name,
                categoryError = null,
                errorMessage = null
            )
        }
    }

    fun attachPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPhoto = true, photoError = null, errorMessage = null) }
            when (val result = localPhotoStorage.persistFromContentUri(uri)) {
                is Resource.Success -> {
                    val newPath = result.data
                    val previousTemp = unsavedTempPhotoPath
                    if (!previousTemp.isNullOrBlank() && previousTemp != originalDraftPhotoPath && previousTemp != newPath) {
                        localPhotoStorage.deletePhoto(previousTemp)
                    }
                    unsavedTempPhotoPath = newPath
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            photoPath = newPath,
                            photoError = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            photoError = result.message ?: "Failed to attach photo."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun attachLocalPhotoPathForTest(path: String?) {
        unsavedTempPhotoPath = path
        _uiState.update { it.copy(photoPath = path, photoError = null) }
    }

    fun removePhoto() {
        viewModelScope.launch {
            val currentPath = _uiState.value.photoPath
            if (!currentPath.isNullOrBlank() && currentPath == unsavedTempPhotoPath && currentPath != originalDraftPhotoPath) {
                localPhotoStorage.deletePhoto(currentPath)
                unsavedTempPhotoPath = null
            }
            _uiState.update { it.copy(photoPath = null, photoError = null) }
        }
    }

    fun saveAsDraft(userId: Int) {
        val current = _uiState.value
        if (current.isBusy) return

        // FR-015: Block creating/saving a new draft offline before first category sync
        if (current.editingDraftId == null && current.categories.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = current.categoriesUnavailableMessage
                        ?: CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE
                )
            }
            return
        }

        if (!validateFields(current)) return

        val categoryId = current.selectedCategoryId ?: return
        val categoryName = current.selectedCategoryName
            ?: current.categories.firstOrNull { it.id == categoryId }?.name

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingDraft = true, errorMessage = null, successMessage = null) }

            val result = if (current.editingDraftId == null) {
                draftRepository.createDraft(
                    userId = userId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    title = current.title,
                    description = current.description,
                    location = current.location,
                    photoUri = current.photoPath
                )
            } else {
                draftRepository.updateDraft(
                    userId = userId,
                    draftId = current.editingDraftId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    title = current.title,
                    description = current.description,
                    location = current.location,
                    photoUri = current.photoPath
                )
            }

            when (result) {
                is Resource.Success -> {
                    originalDraftPhotoPath = result.data?.photoUri
                    unsavedTempPhotoPath = null
                    _uiState.update {
                        it.copy(
                            isSavingDraft = false,
                            editingDraftId = result.data?.id ?: it.editingDraftId,
                            successMessage = if (current.editingDraftId == null) {
                                "Draft saved locally."
                            } else {
                                "Draft updated."
                            },
                            completedAction = SubmitCompletedAction.DRAFT_SAVED
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingDraft = false,
                            errorMessage = result.message ?: "Unable to save draft."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun submitComplaint(userId: Int) {
        val current = _uiState.value
        if (current.isBusy) return

        if (current.editingDraftId == null && current.categories.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = current.categoriesUnavailableMessage
                        ?: CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE
                )
            }
            return
        }

        if (!validateFields(current)) return

        val categoryId = current.selectedCategoryId ?: return
        val categoryName = current.selectedCategoryName
            ?: current.categories.firstOrNull { it.id == categoryId }?.name

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }

            if (current.editingDraftId != null) {
                // Persist any edits to the draft first so failure preserves the latest user data & photo (FR-017)
                val updateResult = draftRepository.updateDraft(
                    userId = userId,
                    draftId = current.editingDraftId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    title = current.title,
                    description = current.description,
                    location = current.location,
                    photoUri = current.photoPath
                )
                if (updateResult is Resource.Error) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = updateResult.message ?: "Unable to prepare draft for submission."
                        )
                    }
                    return@launch
                }
                originalDraftPhotoPath = current.photoPath
                unsavedTempPhotoPath = null

                when (val submitResult = draftRepository.submitDraft(userId, current.editingDraftId)) {
                    is Resource.Success -> {
                        originalDraftPhotoPath = null
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                successMessage = "Complaint submitted successfully.",
                                completedAction = SubmitCompletedAction.COMPLAINT_SUBMITTED,
                                submittedComplaintId = submitResult.data?.id
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = submitResult.message
                                    ?: "Submission failed. Your draft and photo remain saved."
                            )
                        }
                    }
                    is Resource.Loading -> Unit
                }
            } else {
                when (
                    val submitResult = complaintRepository.submitComplaint(
                        categoryId = categoryId,
                        title = current.title,
                        description = current.description,
                        location = current.location,
                        localPhotoPath = current.photoPath
                    )
                ) {
                    is Resource.Success -> {
                        // Clean up the temporary local copy after successful upload
                        if (!current.photoPath.isNullOrBlank()) {
                            localPhotoStorage.deletePhoto(current.photoPath)
                        }
                        unsavedTempPhotoPath = null
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                successMessage = "Complaint submitted successfully.",
                                completedAction = SubmitCompletedAction.COMPLAINT_SUBMITTED,
                                submittedComplaintId = submitResult.data?.id
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = submitResult.message ?: "Failed to submit complaint."
                            )
                        }
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    fun discardUnsavedPhoto() {
        val temp = unsavedTempPhotoPath
        if (!temp.isNullOrBlank() && temp != originalDraftPhotoPath) {
            viewModelScope.launch {
                localPhotoStorage.deletePhoto(temp)
                unsavedTempPhotoPath = null
            }
        }
    }

    fun consumeCompletion() {
        _uiState.update { it.copy(completedAction = null) }
    }

    private fun validateFields(current: SubmitComplaintUiState): Boolean {
        val titleError = ComplaintValidator.validateTitle(current.title)
        val categoryError = ComplaintValidator.validateCategory(current.selectedCategoryId)
        val descriptionError = ComplaintValidator.validateDescription(current.description)
        val locationError = ComplaintValidator.validateLocation(current.location)

        if (titleError != null || categoryError != null || descriptionError != null || locationError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    categoryError = categoryError,
                    descriptionError = descriptionError,
                    locationError = locationError
                )
            }
            return false
        }
        return true
    }

    companion object {
        fun factory(
            categoryRepository: CategoryRepository,
            complaintRepository: ComplaintRepository,
            draftRepository: DraftRepository,
            localPhotoStorage: LocalPhotoStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SubmitComplaintViewModel(
                    categoryRepository = categoryRepository,
                    complaintRepository = complaintRepository,
                    draftRepository = draftRepository,
                    localPhotoStorage = localPhotoStorage
                ) as T
            }
        }
    }
}
