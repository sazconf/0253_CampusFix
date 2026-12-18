package com.sazconf.campusfix.feature.admin

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.feature.reporter.ComplaintValidator
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminComplaintFormAction {
    CREATED,
    UPDATED
}

data class AdminComplaintFormUiState(
    val editingComplaintId: Int? = null,
    val title: String = "",
    val selectedCategoryId: Int? = null,
    val selectedCategoryName: String? = null,
    val description: String = "",
    val location: String = "",
    val photoPath: String? = null,
    val existingHasPhoto: Boolean = false,
    val existingPhotoBytes: ByteArray? = null,
    val isLoadingExistingPhoto: Boolean = false,
    val categories: List<ComplaintCategory> = emptyList(),
    val isLoadingCategories: Boolean = false,
    val isLoadingComplaint: Boolean = false,
    val isProcessingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val titleError: String? = null,
    val categoryError: String? = null,
    val descriptionError: String? = null,
    val locationError: String? = null,
    val photoError: String? = null,
    val errorMessage: String? = null,
    val completedAction: AdminComplaintFormAction? = null
) {
    val isEditMode: Boolean get() = editingComplaintId != null
    val isBusy: Boolean get() = isLoadingComplaint || isSaving || isProcessingPhoto

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdminComplaintFormUiState) return false
        return editingComplaintId == other.editingComplaintId &&
            title == other.title &&
            selectedCategoryId == other.selectedCategoryId &&
            selectedCategoryName == other.selectedCategoryName &&
            description == other.description &&
            location == other.location &&
            photoPath == other.photoPath &&
            existingHasPhoto == other.existingHasPhoto &&
            existingPhotoBytes.contentEquals(other.existingPhotoBytes) &&
            isLoadingExistingPhoto == other.isLoadingExistingPhoto &&
            categories == other.categories &&
            isLoadingCategories == other.isLoadingCategories &&
            isLoadingComplaint == other.isLoadingComplaint &&
            isProcessingPhoto == other.isProcessingPhoto &&
            isSaving == other.isSaving &&
            titleError == other.titleError &&
            categoryError == other.categoryError &&
            descriptionError == other.descriptionError &&
            locationError == other.locationError &&
            photoError == other.photoError &&
            errorMessage == other.errorMessage &&
            completedAction == other.completedAction
    }

    override fun hashCode(): Int {
        var result = editingComplaintId ?: 0
        result = 31 * result + title.hashCode()
        result = 31 * result + (selectedCategoryId ?: 0)
        result = 31 * result + (selectedCategoryName?.hashCode() ?: 0)
        result = 31 * result + description.hashCode()
        result = 31 * result + location.hashCode()
        result = 31 * result + (photoPath?.hashCode() ?: 0)
        result = 31 * result + existingHasPhoto.hashCode()
        result = 31 * result + (existingPhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + isLoadingExistingPhoto.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + isLoadingCategories.hashCode()
        result = 31 * result + isLoadingComplaint.hashCode()
        result = 31 * result + isProcessingPhoto.hashCode()
        result = 31 * result + isSaving.hashCode()
        result = 31 * result + (titleError?.hashCode() ?: 0)
        result = 31 * result + (categoryError?.hashCode() ?: 0)
        result = 31 * result + (descriptionError?.hashCode() ?: 0)
        result = 31 * result + (locationError?.hashCode() ?: 0)
        result = 31 * result + (photoError?.hashCode() ?: 0)
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + (completedAction?.hashCode() ?: 0)
        return result
    }
}

/**
 * Handles Admin Create Complaint (FR-020: without requiring a Reporter, with optional photo)
 * and Admin Edit Complaint (PATCH /complaints/{id}: title, category, description, location).
 */
class AdminComplaintFormViewModel(
    private val categoryRepository: CategoryRepository,
    private val complaintRepository: ComplaintRepository,
    private val localPhotoStorage: LocalPhotoStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminComplaintFormUiState())
    val uiState: StateFlow<AdminComplaintFormUiState> = _uiState.asStateFlow()

    private var initializedForId: Int? = Int.MIN_VALUE

    fun initialize(complaintId: Int?) {
        if (initializedForId == complaintId && _uiState.value.categories.isNotEmpty()) {
            return
        }
        initializedForId = complaintId
        _uiState.value = AdminComplaintFormUiState(editingComplaintId = complaintId)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingCategories = true,
                    isLoadingComplaint = complaintId != null,
                    errorMessage = null
                )
            }

            val categoriesDeferred = async { categoryRepository.getCategories(forceRefresh = true) }
            val complaintDeferred = if (complaintId != null) {
                async { complaintRepository.getComplaintDetail(complaintId) }
            } else {
                null
            }

            val categoriesResult = categoriesDeferred.await()
            val categories = when (categoriesResult) {
                is Resource.Success -> categoriesResult.data?.categories.orEmpty()
                else -> categoryRepository.getCachedCategories()
            }

            _uiState.update {
                it.copy(
                    isLoadingCategories = false,
                    categories = categories
                )
            }

            if (complaintDeferred != null) {
                when (val detailResult = complaintDeferred.await()) {
                    is Resource.Success -> {
                        val complaint = detailResult.data
                        if (complaint != null) {
                            _uiState.update {
                                it.copy(
                                    isLoadingComplaint = false,
                                    title = complaint.title,
                                    selectedCategoryId = complaint.categoryId,
                                    selectedCategoryName = complaint.categoryName,
                                    description = complaint.description,
                                    location = complaint.location,
                                    existingHasPhoto = complaint.hasPhoto
                                )
                            }
                            if (complaint.hasPhoto) {
                                loadExistingComplaintPhoto(complaint.id)
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoadingComplaint = false,
                                    errorMessage = "Complaint not found."
                                )
                            }
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingComplaint = false,
                                errorMessage = detailResult.message ?: "Failed to load complaint details."
                            )
                        }
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    private fun loadExistingComplaintPhoto(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingExistingPhoto = true) }
            when (val photoResult = complaintRepository.fetchComplaintPhotoBytes(complaintId)) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingExistingPhoto = false,
                            existingPhotoBytes = photoResult.data
                        )
                    }
                }
                else -> {
                    _uiState.update { it.copy(isLoadingExistingPhoto = false) }
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null, errorMessage = null) }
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

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, descriptionError = null, errorMessage = null) }
    }

    fun onLocationChange(value: String) {
        _uiState.update { it.copy(location = value, locationError = null, errorMessage = null) }
    }

    fun attachPhotoFromUri(uri: Uri) {
        if (_uiState.value.isEditMode) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPhoto = true, photoError = null) }
            val previousPath = _uiState.value.photoPath
            when (val result = localPhotoStorage.persistFromContentUri(uri)) {
                is Resource.Success -> {
                    val savedPath = result.data
                    if (!previousPath.isNullOrBlank() && previousPath != savedPath) {
                        localPhotoStorage.deletePhoto(previousPath)
                    }
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            photoPath = savedPath,
                            photoError = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            photoError = result.message ?: "Unable to attach photo."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun removePhoto() {
        val currentPath = _uiState.value.photoPath
        _uiState.update { it.copy(photoPath = null, photoError = null) }
        if (!currentPath.isNullOrBlank()) {
            viewModelScope.launch { localPhotoStorage.deletePhoto(currentPath) }
        }
    }

    fun discardUnsavedPhoto() {
        val currentPath = _uiState.value.photoPath
        if (!currentPath.isNullOrBlank()) {
            viewModelScope.launch { localPhotoStorage.deletePhoto(currentPath) }
            _uiState.update { it.copy(photoPath = null) }
        }
    }

    fun saveComplaint() {
        val state = _uiState.value
        val titleError = ComplaintValidator.validateTitle(state.title)
        val categoryError = ComplaintValidator.validateCategory(state.selectedCategoryId)
        val descriptionError = ComplaintValidator.validateDescription(state.description)
        val locationError = ComplaintValidator.validateLocation(state.location)

        if (titleError != null || categoryError != null || descriptionError != null || locationError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    categoryError = categoryError,
                    descriptionError = descriptionError,
                    locationError = locationError
                )
            }
            return
        }

        val categoryId = state.selectedCategoryId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val editingId = state.editingComplaintId
            if (editingId == null) {
                when (
                    val result = complaintRepository.submitComplaint(
                        categoryId = categoryId,
                        title = state.title.trim(),
                        description = state.description.trim(),
                        location = state.location.trim(),
                        localPhotoPath = state.photoPath
                    )
                ) {
                    is Resource.Success -> {
                        if (!state.photoPath.isNullOrBlank()) {
                            localPhotoStorage.deletePhoto(state.photoPath)
                        }
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                photoPath = null,
                                completedAction = AdminComplaintFormAction.CREATED
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = result.message ?: "Failed to create complaint."
                            )
                        }
                    }
                    is Resource.Loading -> Unit
                }
            } else {
                when (
                    val result = complaintRepository.updateComplaint(
                        complaintId = editingId,
                        categoryId = categoryId,
                        title = state.title.trim(),
                        description = state.description.trim(),
                        location = state.location.trim()
                    )
                ) {
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                completedAction = AdminComplaintFormAction.UPDATED
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = result.message ?: "Failed to update complaint."
                            )
                        }
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    fun consumeCompletion() {
        _uiState.update { it.copy(completedAction = null) }
    }

    companion object {
        fun factory(
            categoryRepository: CategoryRepository,
            complaintRepository: ComplaintRepository,
            localPhotoStorage: LocalPhotoStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminComplaintFormViewModel(
                    categoryRepository = categoryRepository,
                    complaintRepository = complaintRepository,
                    localPhotoStorage = localPhotoStorage
                ) as T
            }
        }
    }
}
