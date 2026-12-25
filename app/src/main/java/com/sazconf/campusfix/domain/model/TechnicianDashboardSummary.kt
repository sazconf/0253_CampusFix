package com.sazconf.campusfix.domain.model

data class TechnicianTaskCounts(
    val activeAssignedTasks: Int = 0,
    val completedTasks: Int = 0,
    val closedTasks: Int = 0,
    val totalReportsSubmitted: Int = 0,
    val pendingReports: Int = 0,
    val approvedReports: Int = 0,
    val reworkRequested: Int = 0
)

data class TechnicianDashboardSummary(
    val counts: TechnicianTaskCounts = TechnicianTaskCounts(),
    val recentTasks: List<Complaint> = emptyList()
)
