package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.TechnicianDashboardSummary

/**
 * Technician task execution and completion reporting repository contract (FR-022–FR-024, FR-031).
 */
interface TechnicianRepository {
    suspend fun getTechnicianDashboard(): Resource<TechnicianDashboardSummary>

    suspend fun getAssignedTasks(
        search: String? = null,
        page: Int = 1,
        perPage: Int = 50
    ): Resource<List<Complaint>>

    suspend fun submitCompletionReport(
        complaintId: Int,
        remark: String,
        localPhotoPath: String
    ): Resource<CompletionReport>
}
