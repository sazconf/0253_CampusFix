package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary

interface ComplaintRepository {
    suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary>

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

    suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint>

    suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>>

    suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>>

    suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray>

    suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray>
}
