package com.sazconf.campusfix.domain.model

data class CompletionReport(
    val id: Int,
    val complaintId: Int,
    val technicianId: Int,
    val technicianName: String?,
    val photoUrl: String,
    val remark: String,
    val submittedAt: String,
    val reviewStatus: ReviewStatus,
    val reviewRemark: String?,
    val reviewedByAdminId: Int?,
    val reviewedByAdminName: String?,
    val reviewedAt: String?
)
