package com.sazconf.campusfix.domain.model

data class ReporterComplaintCounts(
    val total: Int = 0,
    val underReview: Int = 0,
    val assignedInProgress: Int = 0,
    val completed: Int = 0,
    val closed: Int = 0
)

data class ReporterDashboardSummary(
    val counts: ReporterComplaintCounts = ReporterComplaintCounts(),
    val recentComplaints: List<Complaint> = emptyList()
)
