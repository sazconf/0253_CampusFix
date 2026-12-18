package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ReworkRequestResult
import com.sazconf.campusfix.domain.model.SoftDeleteUserResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult

data class UpdateComplaintRequest(
    @SerializedName("category_id") val categoryId: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("location") val location: String? = null
)

data class DeleteComplaintDataDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("deleted") val deleted: Boolean = true
)

data class AssignTechnicianRequest(
    @SerializedName("technician_id") val technicianId: Int
)

data class AssignTechnicianDataDto(
    @SerializedName("complaint") val complaint: ComplaintDto? = null,
    @SerializedName("reassigned") val reassigned: Boolean = false
) {
    fun toDomain(): TechnicianAssignmentResult? {
        val domainComplaint = complaint?.toDomain() ?: return null
        return TechnicianAssignmentResult(
            complaint = domainComplaint,
            reassigned = reassigned
        )
    }
}

data class UpdateComplaintStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("remark") val remark: String? = null
)

data class RequestReworkRequest(
    @SerializedName("remark") val remark: String
)

data class ReworkDataDto(
    @SerializedName("completion_report") val completionReport: CompletionReportDto? = null,
    @SerializedName("complaint_status") val complaintStatus: String? = null
) {
    fun toDomain(): ReworkRequestResult? {
        val report = completionReport?.toDomain() ?: return null
        return ReworkRequestResult(
            completionReport = report,
            complaintStatus = ComplaintStatus.fromApiValue(complaintStatus)
        )
    }
}

data class CreateUserRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("role") val role: String
)

data class UpdateUserRequest(
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("role") val role: String? = null
)

data class UpdateUserStatusRequest(
    @SerializedName("is_active") val isActive: Boolean
)

data class UserEnvelopeDto(
    @SerializedName("user") val user: UserDto? = null
)

data class SoftDeleteUserDataDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("deleted_at") val deletedAt: String = ""
) {
    fun toDomain(): SoftDeleteUserResult = SoftDeleteUserResult(
        userId = id,
        deletedAt = deletedAt
    )
}
