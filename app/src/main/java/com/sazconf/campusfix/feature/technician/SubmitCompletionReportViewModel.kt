package com.sazconf.campusfix.feature.technician

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.repository.TechnicianRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubmitCompletionReportUiState(
    val complaintId: Int = 0,
    val complaintTitle: String = "",
    val remark: String = "",
    val photoPath: String? = null,
    val isProcessingPhoto: Boolean = false,
    val isSubmitting: Boolean = false,
    val remarkError: String? = null,
    val photoError: String? = null,
    val errorMessage: String? = null,
    val submittedReport: CompletionReport? = null
) {
    val isBusy: Boolean
        get() = isProcessingPhoto || isSubmitting
}

class SubmitCompletionReportViewModel(
    private val technicianRepository: TechnicianRepository,
    private val localPhotoStorage: LocalPhotoStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubmitCompletionReportUiState())
    val uiState: StateFlow<SubmitCompletionReportUiState> = _uiState.asStateFlow()

    fun initialize(complaintId: Int, complaintTitle: String) {
        if (_uiState.value.complaintId == complaintId && _uiState.value.complaintTitle.isNotBlank()) {
            return
        }
        _uiState.update {
            it.copy(
                complaintId = complaintId,
                complaintTitle = complaintTitle
            )
        }
    }

    fun onRemarkChange(value: String) {
        _uiState.update { it.copy(remark = value, remarkError = null, errorMessage = null) }
    }

    fun attachPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPhoto = true, photoError = null, errorMessage = null) }
            when (val result = localPhotoStorage.persistFromContentUri(uri)) {
                is Resource.Success -> {
                    val savedPath = result.data
                    if (savedPath != null) {
                        applyAttachedPhotoPath(savedPath)
                    } else {
                        _uiState.update {
                            it.copy(
                                isProcessingPhoto = false,
                                photoError = "Unable to read selected photo."
                            )
                        }
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            photoError = result.message ?: "Unable to read selected photo."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    internal fun attachLocalPhotoPath(savedPath: String) {
        viewModelScope.launch {
            applyAttachedPhotoPath(savedPath)
        }
    }

    private suspend fun applyAttachedPhotoPath(savedPath: String) {
        val previousPath = _uiState.value.photoPath
        if (!previousPath.isNullOrBlank() && previousPath != savedPath) {
            localPhotoStorage.deletePhoto(previousPath)
        }
        _uiState.update {
            it.copy(
                isProcessingPhoto = false,
                photoPath = savedPath,
                photoError = null,
                errorMessage = null
            )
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

    fun submitReport() {
        val state = _uiState.value
        val photoError = TechnicianValidator.validateCompletionPhoto(state.photoPath)
        val remarkError = TechnicianValidator.validateCompletionRemark(state.remark)

        if (photoError != null || remarkError != null) {
            _uiState.update {
                it.copy(
                    photoError = photoError,
                    remarkError = remarkError
                )
            }
            return
        }

        val validPhotoPath = state.photoPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (
                val result = technicianRepository.submitCompletionReport(
                    complaintId = state.complaintId,
                    remark = state.remark.trim(),
                    localPhotoPath = validPhotoPath
                )
            ) {
                is Resource.Success -> {
                    localPhotoStorage.deletePhoto(validPhotoPath)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            photoPath = null,
                            submittedReport = result.data
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = result.message ?: "Failed to submit completion report."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun consumeSubmission() {
        _uiState.update { it.copy(submittedReport = null) }
    }

    companion object {
        fun factory(
            technicianRepository: TechnicianRepository,
            localPhotoStorage: LocalPhotoStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SubmitCompletionReportViewModel(
                    technicianRepository = technicianRepository,
                    localPhotoStorage = localPhotoStorage
                ) as T
            }
        }
    }
}
