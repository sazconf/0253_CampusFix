package com.sazconf.campusfix.feature.reporter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ComplaintDetailUiState(
    val isLoading: Boolean = false,
    val complaint: Complaint? = null,
    val history: List<ComplaintStatusHistory> = emptyList(),
    val completionReports: List<CompletionReport> = emptyList(),
    val complaintPhotoBytes: ByteArray? = null,
    val isLoadingComplaintPhoto: Boolean = false,
    val complaintPhotoError: String? = null,
    val completionPhotoBytes: Map<Int, ByteArray> = emptyMap(),
    val loadingCompletionPhotoIds: Set<Int> = emptySet(),
    val errorMessage: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ComplaintDetailUiState) return false
        return isLoading == other.isLoading &&
            complaint == other.complaint &&
            history == other.history &&
            completionReports == other.completionReports &&
            complaintPhotoBytes.contentEquals(other.complaintPhotoBytes) &&
            isLoadingComplaintPhoto == other.isLoadingComplaintPhoto &&
            complaintPhotoError == other.complaintPhotoError &&
            completionPhotoBytes.keys == other.completionPhotoBytes.keys &&
            completionPhotoBytes.all { (k, v) -> v.contentEquals(other.completionPhotoBytes[k]) } &&
            loadingCompletionPhotoIds == other.loadingCompletionPhotoIds &&
            errorMessage == other.errorMessage
    }

    override fun hashCode(): Int {
        var result = isLoading.hashCode()
        result = 31 * result + (complaint?.hashCode() ?: 0)
        result = 31 * result + history.hashCode()
        result = 31 * result + completionReports.hashCode()
        result = 31 * result + (complaintPhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + isLoadingComplaintPhoto.hashCode()
        result = 31 * result + (complaintPhotoError?.hashCode() ?: 0)
        result = 31 * result + completionPhotoBytes.entries.fold(0) { acc, (k, v) ->
            acc xor (k.hashCode() * 31 + v.contentHashCode())
        }
        result = 31 * result + loadingCompletionPhotoIds.hashCode()
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        return result
    }
}

class ComplaintDetailViewModel(
    private val complaintRepository: ComplaintRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ComplaintDetailUiState(isLoading = true))
    val uiState: StateFlow<ComplaintDetailUiState> = _uiState.asStateFlow()

    fun loadComplaint(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    complaintPhotoError = null
                )
            }

            val detailDeferred = async { complaintRepository.getComplaintDetail(complaintId) }
            val historyDeferred = async { complaintRepository.getComplaintHistory(complaintId) }
            val reportsDeferred = async { complaintRepository.getCompletionReports(complaintId) }

            val detailResult = detailDeferred.await()
            val historyResult = historyDeferred.await()
            val reportsResult = reportsDeferred.await()

            when (detailResult) {
                is Resource.Success -> {
                    val complaint = detailResult.data
                    val reports = (reportsResult as? Resource.Success)?.data
                        ?: complaint?.completionReports.orEmpty()
                    val history = (historyResult as? Resource.Success)?.data.orEmpty()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            complaint = complaint,
                            history = history,
                            completionReports = reports,
                            errorMessage = null
                        )
                    }

                    if (complaint != null && complaint.hasPhoto) {
                        loadComplaintPhoto(complaint.id)
                    }
                    reports.forEach { report ->
                        loadCompletionReportPhoto(report.id)
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = detailResult.message ?: "Unable to load complaint details."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun loadComplaintPhoto(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComplaintPhoto = true, complaintPhotoError = null) }
            when (val result = complaintRepository.fetchComplaintPhotoBytes(complaintId)) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingComplaintPhoto = false,
                            complaintPhotoBytes = result.data,
                            complaintPhotoError = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingComplaintPhoto = false,
                            complaintPhotoError = result.message ?: "Unable to load photo."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun loadCompletionReportPhoto(reportId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingCompletionPhotoIds = it.loadingCompletionPhotoIds + reportId) }
            when (val result = complaintRepository.fetchCompletionReportPhotoBytes(reportId)) {
                is Resource.Success -> {
                    val bytes = result.data
                    _uiState.update { state ->
                        state.copy(
                            loadingCompletionPhotoIds = state.loadingCompletionPhotoIds - reportId,
                            completionPhotoBytes = if (bytes != null) {
                                state.completionPhotoBytes + (reportId to bytes)
                            } else {
                                state.completionPhotoBytes
                            }
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update { state ->
                        state.copy(loadingCompletionPhotoIds = state.loadingCompletionPhotoIds - reportId)
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        fun factory(complaintRepository: ComplaintRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ComplaintDetailViewModel(complaintRepository) as T
                }
            }
    }
}
