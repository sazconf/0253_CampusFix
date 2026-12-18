package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.AdminUserCounts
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

data class AdminUserCountsDto(
    @SerializedName("total_eligible_users") val totalEligibleUsers: Int = 0,
    @SerializedName("reporters") val reporters: Int = 0,
    @SerializedName("technicians") val technicians: Int = 0,
    @SerializedName("active_users") val activeUsers: Int = 0
) {
    fun toDomain(): AdminUserCounts = AdminUserCounts(
        totalEligibleUsers = totalEligibleUsers,
        reporters = reporters,
        technicians = technicians,
        activeUsers = activeUsers
    )
}

data class AdminDashboardDto(
    @SerializedName("role") val role: String? = null,
    @SerializedName("counts") val counts: ReporterDashboardCountsDto? = null,
    @SerializedName("users") val users: AdminUserCountsDto? = null,
    @SerializedName("recent_complaints") val recentComplaints: List<ComplaintDto>? = null
) {
    fun toDomain(): AdminDashboardSummary = AdminDashboardSummary(
        counts = counts?.toDomain() ?: ReporterComplaintCounts(),
        users = users?.toDomain() ?: AdminUserCounts(),
        recentComplaints = recentComplaints?.map { it.toDomain() } ?: emptyList()
    )
}
