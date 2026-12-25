package com.sazconf.campusfix.feature.technician

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TechnicianTaskDetailUiState(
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
    val canSubmitCompletionReport: Boolean
        get() = complaint?.status == ComplaintStatus.ASSIGNED_IN_PROGRESS

    val hasPendingReport: Boolean
        get() = completionReports.any { it.reviewStatus == ReviewStatus.PENDING }

    val latestReworkReport: CompletionReport?
        get() {
            if (hasPendingReport) return null
            return completionReports
                .filter { it.reviewStatus == ReviewStatus.REWORK_REQUESTED }
                .maxByOrNull { it.id }
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TechnicianTaskDetailUiState) return false
        if (isLoading != other.isLoading) return false
        if (complaint != other.complaint) return false
        if (history != other.history) return false
        if (completionReports != other.completionReports) return false
        if (!complaintPhotoBytes.contentEquals(other.complaintPhotoBytes)) return false
        if (isLoadingComplaintPhoto != other.isLoadingComplaintPhoto) return false
        if (complaintPhotoError != other.complaintPhotoError) return false
        if (completionPhotoBytes.keys != other.completionPhotoBytes.keys) return false
        if (completionPhotoBytes.any { (k, v) -> !v.contentEquals(other.completionPhotoBytes[k]) }) {
            return false
        }
        if (loadingCompletionPhotoIds != other.loadingCompletionPhotoIds) return false
        if (errorMessage != other.errorMessage) return false
        return true
    }

    override fun hashCode(): Int {
        var result = isLoading.hashCode()
        result = 31 * result + (complaint?.hashCode() ?: 0)
        result = 31 * result + history.hashCode()
        result = 31 * result + completionReports.hashCode()
        result = 31 * result + (complaintPhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + isLoadingComplaintPhoto.hashCode()
        result = 31 * result + (complaintPhotoError?.hashCode() ?: 0)
        result = 31 * result + completionPhotoBytes.entries.fold(0) { acc, entry ->
            31 * acc + entry.key.hashCode() + entry.value.contentHashCode()
        }
        result = 31 * result + loadingCompletionPhotoIds.hashCode()
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        return result
    }
}

class TechnicianTaskDetailViewModel(
    private val complaintRepository: ComplaintRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechnicianTaskDetailUiState())
    val uiState: StateFlow<TechnicianTaskDetailUiState> = _uiState.asStateFlow()

    fun loadTask(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val detailDeferred = async { complaintRepository.getComplaintDetail(complaintId) }
            val historyDeferred = async { complaintRepository.getComplaintHistory(complaintId) }
            val reportsDeferred = async { complaintRepository.getCompletionReports(complaintId) }

            val detailResult = detailDeferred.await()
            val historyResult = historyDeferred.await()
            val reportsResult = reportsDeferred.await()

            when (detailResult) {
                is Resource.Success -> {
                    val complaint = detailResult.data
                    val reports = when (reportsResult) {
                        is Resource.Success -> reportsResult.data.orEmpty()
                        else -> complaint?.completionReports.orEmpty()
                    }
                    val history = when (historyResult) {
                        is Resource.Success -> historyResult.data.orEmpty()
                        else -> emptyList()
                    }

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
                            errorMessage = detailResult.message ?: "Failed to load task details."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun loadComplaintPhoto(complaintId: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingComplaintPhoto = true, complaintPhotoError = null)
            }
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
            _uiState.update {
                it.copy(loadingCompletionPhotoIds = it.loadingCompletionPhotoIds + reportId)
            }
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
                else -> {
                    _uiState.update {
                        it.copy(loadingCompletionPhotoIds = it.loadingCompletionPhotoIds - reportId)
                    }
                }
            }
        }
    }

    companion object {
        fun factory(
            complaintRepository: ComplaintRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TechnicianTaskDetailViewModel(
                    complaintRepository = complaintRepository
                ) as T
            }
        }
    }
}
