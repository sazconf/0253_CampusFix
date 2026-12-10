package com.sazconf.campusfix.domain.model

data class Complaint(
    val id: Int,
    val reporterId: Int? = null,
    val reporterName: String? = null,
    val createdByAdminId: Int? = null,
    val createdByAdminName: String? = null,
    val categoryId: Int,
    val categoryName: String,
    val categoryDescription: String? = null,
    val title: String,
    val description: String,
    val location: String,
    val hasPhoto: Boolean = false,
    val photoUrl: String? = null,
    val status: ComplaintStatus = ComplaintStatus.UNDER_REVIEW,
    val adminClosureRemark: String? = null,
    val assignment: Assignment? = null,
    val completionReports: List<CompletionReport> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = ""
)
