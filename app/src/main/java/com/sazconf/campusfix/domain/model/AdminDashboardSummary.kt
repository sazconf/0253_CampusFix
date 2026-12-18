package com.sazconf.campusfix.domain.model

data class AdminUserCounts(
    val totalEligibleUsers: Int = 0,
    val reporters: Int = 0,
    val technicians: Int = 0,
    val activeUsers: Int = 0
)

data class AdminDashboardSummary(
    val counts: ReporterComplaintCounts = ReporterComplaintCounts(),
    val users: AdminUserCounts = AdminUserCounts(),
    val recentComplaints: List<Complaint> = emptyList()
)

data class TechnicianAssignmentResult(
    val complaint: Complaint,
    val reassigned: Boolean
)

data class ReworkRequestResult(
    val completionReport: CompletionReport,
    val complaintStatus: ComplaintStatus
)

data class SoftDeleteUserResult(
    val userId: Int,
    val deletedAt: String
)
