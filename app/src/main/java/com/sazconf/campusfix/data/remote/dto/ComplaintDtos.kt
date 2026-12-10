package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.sazconf.campusfix.domain.model.Assignment
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.model.UserRole

data class CategoryDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("description") val description: String? = null
) {
    fun toDomain(): ComplaintCategory = ComplaintCategory(
        id = id,
        name = name,
        description = description.orEmpty()
    )
}

data class AssignmentDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("technician_id") val technicianId: Int = 0,
    @SerializedName("technician_name") val technicianName: String? = null,
    @SerializedName("technician_email") val technicianEmail: String? = null,
    @SerializedName("assigned_by_admin_id") val assignedByAdminId: Int = 0,
    @SerializedName("assigned_at") val assignedAt: String = ""
) {
    fun toDomain(): Assignment = Assignment(
        id = id,
        technicianId = technicianId,
        technicianName = technicianName,
        technicianEmail = technicianEmail,
        assignedByAdminId = assignedByAdminId,
        assignedAt = assignedAt
    )
}

data class CompletionReportDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("complaint_id") val complaintId: Int = 0,
    @SerializedName("technician_id") val technicianId: Int = 0,
    @SerializedName("technician_name") val technicianName: String? = null,
    @SerializedName("photo_url") val photoUrl: String = "",
    @SerializedName("remark") val remark: String = "",
    @SerializedName("submitted_at") val submittedAt: String = "",
    @SerializedName("review_status") val reviewStatus: String = "PENDING",
    @SerializedName("review_remark") val reviewRemark: String? = null,
    @SerializedName("reviewed_by_admin_id") val reviewedByAdminId: Int? = null,
    @SerializedName("reviewed_by_admin_name") val reviewedByAdminName: String? = null,
    @SerializedName("reviewed_at") val reviewedAt: String? = null
) {
    fun toDomain(): CompletionReport = CompletionReport(
        id = id,
        complaintId = complaintId,
        technicianId = technicianId,
        technicianName = technicianName,
        photoUrl = photoUrl,
        remark = remark,
        submittedAt = submittedAt,
        reviewStatus = ReviewStatus.fromApiValue(reviewStatus),
        reviewRemark = reviewRemark,
        reviewedByAdminId = reviewedByAdminId,
        reviewedByAdminName = reviewedByAdminName,
        reviewedAt = reviewedAt
    )
}

data class StatusHistoryActorDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("role") val role: String? = null
)

data class ComplaintStatusHistoryDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("complaint_id") val complaintId: Int = 0,
    @SerializedName("changed_by_user_id") val changedByUserId: Int = 0,
    @SerializedName("changed_by") val changedBy: StatusHistoryActorDto? = null,
    @SerializedName("old_status") val oldStatus: String? = null,
    @SerializedName("new_status") val newStatus: String = "",
    @SerializedName("remark") val remark: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
) {
    fun toDomain(): ComplaintStatusHistory = ComplaintStatusHistory(
        id = id,
        complaintId = complaintId,
        changedByUserId = changedByUserId,
        changedByName = changedBy?.name?.takeIf { it.isNotBlank() } ?: "System",
        changedByRole = UserRole.fromApiValue(changedBy?.role),
        oldStatus = ComplaintStatus.fromApiValueOrNull(oldStatus),
        newStatus = ComplaintStatus.fromApiValue(newStatus),
        remark = remark,
        createdAt = createdAt
    )
}

data class ComplaintDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("reporter_id") val reporterId: Int? = null,
    @SerializedName("reporter_name") val reporterName: String? = null,
    @SerializedName("created_by_admin_id") val createdByAdminId: Int? = null,
    @SerializedName("created_by_admin_name") val createdByAdminName: String? = null,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("category") val category: CategoryDto? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("location") val location: String = "",
    @SerializedName("has_photo") val hasPhoto: Boolean = false,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("status") val status: String = "UNDER_REVIEW",
    @SerializedName("admin_closure_remark") val adminClosureRemark: String? = null,
    @SerializedName("assignment") val assignment: AssignmentDto? = null,
    @SerializedName("completion_reports") val completionReports: List<CompletionReportDto>? = null,
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("updated_at") val updatedAt: String = ""
) {
    fun toDomain(): Complaint = Complaint(
        id = id,
        reporterId = reporterId,
        reporterName = reporterName,
        createdByAdminId = createdByAdminId,
        createdByAdminName = createdByAdminName,
        categoryId = categoryId,
        categoryName = category?.name?.takeIf { it.isNotBlank() } ?: "Category #$categoryId",
        categoryDescription = category?.description,
        title = title,
        description = description,
        location = location,
        hasPhoto = hasPhoto,
        photoUrl = photoUrl,
        status = ComplaintStatus.fromApiValue(status),
        adminClosureRemark = adminClosureRemark,
        assignment = assignment?.toDomain(),
        completionReports = completionReports?.map { it.toDomain() } ?: emptyList(),
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

data class ComplaintEnvelopeDto(
    @SerializedName("complaint") val complaint: ComplaintDto? = null
)
