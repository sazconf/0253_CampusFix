package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.model.ReworkRequestResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult

interface ComplaintRepository {
    suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary>

    suspend fun getAdminDashboard(): Resource<AdminDashboardSummary>

    suspend fun getComplaints(
        search: String? = null,
        status: ComplaintStatus? = null,
        categoryId: Int? = null,
        page: Int = 1,
        perPage: Int = 50
    ): Resource<List<Complaint>>

    suspend fun submitComplaint(
        categoryId: Int,
        title: String,
        description: String,
        location: String,
        localPhotoPath: String? = null
    ): Resource<Complaint>

    suspend fun updateComplaint(
        complaintId: Int,
        categoryId: Int? = null,
        title: String? = null,
        description: String? = null,
        location: String? = null
    ): Resource<Complaint>

    suspend fun deleteComplaint(complaintId: Int): Resource<Unit>

    suspend fun assignTechnician(
        complaintId: Int,
        technicianId: Int
    ): Resource<TechnicianAssignmentResult>

    suspend fun updateComplaintStatus(
        complaintId: Int,
        status: ComplaintStatus,
        remark: String? = null
    ): Resource<Complaint>

    suspend fun requestRework(
        complaintId: Int,
        remark: String
    ): Resource<ReworkRequestResult>

    suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint>

    suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>>

    suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>>

    suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray>

    suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray>
}
