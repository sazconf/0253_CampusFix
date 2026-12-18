package com.sazconf.campusfix.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.UserRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminComplaintDetailUiState(
    val isLoading: Boolean = false,
    val complaint: Complaint? = null,
    val history: List<ComplaintStatusHistory> = emptyList(),
    val completionReports: List<CompletionReport> = emptyList(),
    val complaintPhotoBytes: ByteArray? = null,
    val isLoadingComplaintPhoto: Boolean = false,
    val complaintPhotoError: String? = null,
    val completionPhotoBytes: Map<Int, ByteArray> = emptyMap(),
    val loadingCompletionPhotoIds: Set<Int> = emptySet(),
    val activeTechnicians: List<User> = emptyList(),
    val isLoadingTechnicians: Boolean = false,
    val isMutating: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
) {
    val canModifyWorkflow: Boolean
        get() = complaint?.status?.isTerminal == false

    val hasPendingCompletionReport: Boolean
        get() = completionReports.any { it.reviewStatus == ReviewStatus.PENDING }

    val canMarkCompleted: Boolean
        get() = complaint?.status == ComplaintStatus.ASSIGNED_IN_PROGRESS && hasPendingCompletionReport

    val canRequestRework: Boolean
        get() = complaint?.status == ComplaintStatus.ASSIGNED_IN_PROGRESS && hasPendingCompletionReport

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdminComplaintDetailUiState) return false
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
        if (activeTechnicians != other.activeTechnicians) return false
        if (isLoadingTechnicians != other.isLoadingTechnicians) return false
        if (isMutating != other.isMutating) return false
        if (isDeleted != other.isDeleted) return false
        if (errorMessage != other.errorMessage) return false
        if (infoMessage != other.infoMessage) return false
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
        result = 31 * result + activeTechnicians.hashCode()
        result = 31 * result + isLoadingTechnicians.hashCode()
        result = 31 * result + isMutating.hashCode()
        result = 31 * result + isDeleted.hashCode()
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + (infoMessage?.hashCode() ?: 0)
        return result
    }
}

class AdminComplaintDetailViewModel(
    private val complaintRepository: ComplaintRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminComplaintDetailUiState())
    val uiState: StateFlow<AdminComplaintDetailUiState> = _uiState.asStateFlow()

    fun loadComplaint(complaintId: Int, preserveInfoMessage: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    infoMessage = if (preserveInfoMessage) it.infoMessage else null
                )
            }

            val detailDeferred = async { complaintRepository.getComplaintDetail(complaintId) }
            val historyDeferred = async { complaintRepository.getComplaintHistory(complaintId) }
            val reportsDeferred = async { complaintRepository.getCompletionReports(complaintId) }
            val techniciansDeferred = async {
                userRepository.getUsers(role = UserRole.TECHNICIAN, page = 1, perPage = 100)
            }

            val detailResult = detailDeferred.await()
            val historyResult = historyDeferred.await()
            val reportsResult = reportsDeferred.await()
            val techniciansResult = techniciansDeferred.await()

            val activeTechnicians = when (techniciansResult) {
                is Resource.Success -> techniciansResult.data.orEmpty().filter {
                    it.role == UserRole.TECHNICIAN && it.isActive
                }
                else -> _uiState.value.activeTechnicians
            }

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
                            activeTechnicians = activeTechnicians,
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
                            activeTechnicians = activeTechnicians,
                            errorMessage = detailResult.message ?: "Failed to load complaint details."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun refreshActiveTechnicians() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTechnicians = true) }
            when (val result = userRepository.getUsers(role = UserRole.TECHNICIAN, page = 1, perPage = 100)) {
                is Resource.Success -> {
                    val active = result.data.orEmpty().filter {
                        it.role == UserRole.TECHNICIAN && it.isActive
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingTechnicians = false,
                            activeTechnicians = active
                        )
                    }
                }
                else -> {
                    _uiState.update { it.copy(isLoadingTechnicians = false) }
                }
            }
        }
    }

    fun assignTechnician(technicianId: Int) {
        val complaint = _uiState.value.complaint ?: return
        if (complaint.status.isTerminal) {
            _uiState.update {
                it.copy(errorMessage = TERMINAL_IMMUTABLE_MESSAGE)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, infoMessage = null) }
            when (val result = complaintRepository.assignTechnician(complaint.id, technicianId)) {
                is Resource.Success -> {
                    val data = result.data
                    val notice = if (data?.reassigned == true) {
                        "Technician reassigned successfully."
                    } else {
                        "Technician assigned. Complaint is now Assigned - In Progress."
                    }
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            complaint = data?.complaint ?: it.complaint,
                            infoMessage = notice
                        )
                    }
                    loadComplaint(complaint.id, preserveInfoMessage = true)
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = result.message ?: "Failed to assign technician."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun approveAndMarkCompleted(remark: String? = null) {
        val state = _uiState.value
        val complaint = state.complaint ?: return
        if (complaint.status.isTerminal) {
            _uiState.update { it.copy(errorMessage = TERMINAL_IMMUTABLE_MESSAGE) }
            return
        }
        if (complaint.status != ComplaintStatus.ASSIGNED_IN_PROGRESS || !state.hasPendingCompletionReport) {
            _uiState.update { it.copy(errorMessage = COMPLETED_REQUIRES_REPORT_MESSAGE) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, infoMessage = null) }
            when (
                val result = complaintRepository.updateComplaintStatus(
                    complaintId = complaint.id,
                    status = ComplaintStatus.COMPLETED,
                    remark = remark
                )
            ) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            complaint = result.data ?: it.complaint,
                            infoMessage = "Completion report approved. Complaint marked as Completed."
                        )
                    }
                    loadComplaint(complaint.id, preserveInfoMessage = true)
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = result.message ?: "Failed to mark complaint as Completed."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun requestRework(remark: String) {
        val state = _uiState.value
        val complaint = state.complaint ?: return
        if (complaint.status.isTerminal) {
            _uiState.update { it.copy(errorMessage = TERMINAL_IMMUTABLE_MESSAGE) }
            return
        }
        if (complaint.status != ComplaintStatus.ASSIGNED_IN_PROGRESS || !state.hasPendingCompletionReport) {
            _uiState.update { it.copy(errorMessage = REWORK_REQUIRES_REPORT_MESSAGE) }
            return
        }
        val remarkError = AdminValidator.validateReworkRemark(remark)
        if (remarkError != null) {
            _uiState.update { it.copy(errorMessage = remarkError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, infoMessage = null) }
            when (val result = complaintRepository.requestRework(complaint.id, remark.trim())) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            infoMessage = "Rework requested. Technician has been notified and status remains Assigned - In Progress."
                        )
                    }
                    loadComplaint(complaint.id, preserveInfoMessage = true)
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = result.message ?: "Failed to request rework."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun closeComplaint(remark: String) {
        val complaint = _uiState.value.complaint ?: return
        if (complaint.status.isTerminal) {
            _uiState.update { it.copy(errorMessage = TERMINAL_IMMUTABLE_MESSAGE) }
            return
        }
        val remarkError = AdminValidator.validateClosureRemark(remark)
        if (remarkError != null) {
            _uiState.update { it.copy(errorMessage = remarkError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, infoMessage = null) }
            when (
                val result = complaintRepository.updateComplaintStatus(
                    complaintId = complaint.id,
                    status = ComplaintStatus.CLOSED,
                    remark = remark.trim()
                )
            ) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            complaint = result.data ?: it.complaint,
                            infoMessage = "Complaint has been closed."
                        )
                    }
                    loadComplaint(complaint.id, preserveInfoMessage = true)
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = result.message ?: "Failed to close complaint."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteComplaint() {
        val complaint = _uiState.value.complaint ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, infoMessage = null) }
            when (val result = complaintRepository.deleteComplaint(complaint.id)) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            isDeleted = true
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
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
        const val TERMINAL_IMMUTABLE_MESSAGE =
            "Completed and Closed complaints are terminal and cannot be modified or reassigned."
        const val COMPLETED_REQUIRES_REPORT_MESSAGE =
            "A pending technician completion report is required before marking this complaint as Completed."
        const val REWORK_REQUIRES_REPORT_MESSAGE =
            "A pending technician completion report is required before requesting rework."

        fun factory(
            complaintRepository: ComplaintRepository,
            userRepository: UserRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminComplaintDetailViewModel(
                    complaintRepository = complaintRepository,
                    userRepository = userRepository
                ) as T
            }
        }
    }
}
