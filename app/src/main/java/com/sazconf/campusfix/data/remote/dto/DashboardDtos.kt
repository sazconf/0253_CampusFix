package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.sazconf.campusfix.domain.model.ReporterComplaintCounts
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary

data class ReporterDashboardCountsDto(
    @SerializedName("total") val total: Int = 0,
    @SerializedName("under_review") val underReview: Int = 0,
    @SerializedName("assigned_in_progress") val assignedInProgress: Int = 0,
    @SerializedName("completed") val completed: Int = 0,
    @SerializedName("closed") val closed: Int = 0
) {
    fun toDomain(): ReporterComplaintCounts = ReporterComplaintCounts(
        total = total,
        underReview = underReview,
        assignedInProgress = assignedInProgress,
        completed = completed,
        closed = closed
    )
}

data class ReporterDashboardDto(
    @SerializedName("role") val role: String? = null,
    @SerializedName("counts") val counts: ReporterDashboardCountsDto? = null,
    @SerializedName("recent_complaints") val recentComplaints: List<ComplaintDto>? = null
) {
    fun toDomain(): ReporterDashboardSummary = ReporterDashboardSummary(
        counts = counts?.toDomain() ?: ReporterComplaintCounts(),
        recentComplaints = recentComplaints?.map { it.toDomain() } ?: emptyList()
    )
}
