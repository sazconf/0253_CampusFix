package com.sazconf.campusfix.data.repository

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.remote.dto.AdminDashboardDto
import com.sazconf.campusfix.data.remote.dto.ApiResponse
import com.sazconf.campusfix.data.remote.dto.AssignTechnicianDataDto
import com.sazconf.campusfix.data.remote.dto.AssignTechnicianRequest
import com.sazconf.campusfix.data.remote.dto.AuthSessionDataDto
import com.sazconf.campusfix.data.remote.dto.CategoryDto
import com.sazconf.campusfix.data.remote.dto.ComplaintDto
import com.sazconf.campusfix.data.remote.dto.ComplaintEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.ComplaintStatusHistoryDto
import com.sazconf.campusfix.data.remote.dto.CompletionReportDto
import com.sazconf.campusfix.data.remote.dto.CompletionReportEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.CreateUserRequest
import com.sazconf.campusfix.data.remote.dto.DeleteComplaintDataDto
import com.sazconf.campusfix.data.remote.dto.LoginRequest
import com.sazconf.campusfix.data.remote.dto.LogoutRequest
import com.sazconf.campusfix.data.remote.dto.NotificationDto
import com.sazconf.campusfix.data.remote.dto.NotificationEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.RefreshTokenRequest
import com.sazconf.campusfix.data.remote.dto.RegisterDataDto
import com.sazconf.campusfix.data.remote.dto.RegisterRequest
import com.sazconf.campusfix.data.remote.dto.ReporterDashboardDto
import com.sazconf.campusfix.data.remote.dto.RequestReworkRequest
import com.sazconf.campusfix.data.remote.dto.ReworkDataDto
import com.sazconf.campusfix.data.remote.dto.SoftDeleteUserDataDto
import com.sazconf.campusfix.data.remote.dto.TechnicianDashboardCountsDto
import com.sazconf.campusfix.data.remote.dto.TechnicianDashboardDto
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintRequest
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintStatusRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserStatusRequest
import com.sazconf.campusfix.data.remote.dto.UserDto
import com.sazconf.campusfix.data.remote.dto.UserEnvelopeDto
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ReviewStatus
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Response
import java.io.File

class TechnicianRepositoryTest {

    @Test
    fun getTechnicianDashboard_mapsCountsAndRecentTasks() = runTest {
        val fakeApi = FakeTechnicianApiService()
        val repository = TechnicianRepositoryImpl(fakeApi, MapPhotoStorage())

        val result = repository.getTechnicianDashboard()
        assertTrue(result is Resource.Success)
        val summary = (result as Resource.Success).data!!
        assertEquals(3, summary.counts.activeAssignedTasks)
        assertEquals(7, summary.counts.completedTasks)
        assertEquals(1, summary.counts.closedTasks)
        assertEquals(10, summary.counts.totalReportsSubmitted)
        assertEquals(2, summary.counts.pendingReports)
        assertEquals(7, summary.counts.approvedReports)
        assertEquals(1, summary.counts.reworkRequested)
        assertEquals(1, summary.recentTasks.size)
        assertEquals(ComplaintStatus.ASSIGNED_IN_PROGRESS, summary.recentTasks.first().status)
    }

    @Test
    fun getAssignedTasks_trimsSearchKeywordAndOmitsBlankQuery() = runTest {
        val fakeApi = FakeTechnicianApiService()
        val repository = TechnicianRepositoryImpl(fakeApi, MapPhotoStorage())

        val blankResult = repository.getAssignedTasks(search = "   ", page = 1, perPage = 50)
        assertTrue(blankResult is Resource.Success)
        assertNull(fakeApi.lastTasksSearch)

        val keywordResult = repository.getAssignedTasks(search = "  Projector  ", page = 1, perPage = 50)
        assertTrue(keywordResult is Resource.Success)
        assertEquals("Projector", fakeApi.lastTasksSearch)
        assertEquals(1, (keywordResult as Resource.Success).data!!.size)
    }

    @Test
    fun submitCompletionReport_validatesInputsAndUploadsMultipartProof() = runTest {
        val fakeApi = FakeTechnicianApiService()
        val tempPhoto = File.createTempFile("campusfix_completion_", ".jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()))
            deleteOnExit()
        }
        val photoStorage = MapPhotoStorage(mapOf(tempPhoto.absolutePath to tempPhoto))
        val repository = TechnicianRepositoryImpl(fakeApi, photoStorage)

        // Blank or too-short remark fails before hitting API
        val badRemark = repository.submitCompletionReport(
            complaintId = 14,
            remark = " ",
            localPhotoPath = tempPhoto.absolutePath
        )
        assertTrue(badRemark is Resource.Error)

        // Missing/unresolvable photo fails before hitting API
        val missingPhoto = repository.submitCompletionReport(
            complaintId = 14,
            remark = "Replaced lamp ballast",
            localPhotoPath = "/nonexistent/photo.jpg"
        )
        assertTrue(missingPhoto is Resource.Error)

        // Valid remark + existing photo uploads multipart and returns PENDING CompletionReport
        val success = repository.submitCompletionReport(
            complaintId = 14,
            remark = "  Replaced lamp ballast and verified lighting.  ",
            localPhotoPath = tempPhoto.absolutePath
        )
        assertTrue(success is Resource.Success)
        val report = (success as Resource.Success).data!!
        assertEquals(14, report.complaintId)
        assertEquals(ReviewStatus.PENDING, report.reviewStatus)
        assertNotNull(fakeApi.lastUploadedPhotoPart)
        assertEquals(14, fakeApi.lastUploadedComplaintId)
    }

    @Test
    fun submitCompletionReport_surfacesApiValidationErrors() = runTest {
        val fakeApi = FakeTechnicianApiService(failCompletionUpload = true)
        val tempPhoto = File.createTempFile("campusfix_err_", ".png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
            deleteOnExit()
        }
        val repository = TechnicianRepositoryImpl(
            fakeApi,
            MapPhotoStorage(mapOf(tempPhoto.absolutePath to tempPhoto))
        )

        val result = repository.submitCompletionReport(
            complaintId = 14,
            remark = "Fixed fixture",
            localPhotoPath = tempPhoto.absolutePath
        )
        assertTrue(result is Resource.Error)
        assertTrue(result.message!!.contains("photo"))
    }

    private class MapPhotoStorage(
        private val files: Map<String, File> = emptyMap()
    ) : LocalPhotoStorage {
        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Error("Unused")
        override suspend fun deletePhoto(localPath: String?): Boolean = false
        override fun resolveExistingFile(localPath: String?): File? = files[localPath]
        override fun isManagedPath(localPath: String?): Boolean = localPath in files
    }

    private class FakeTechnicianApiService(
        private val failCompletionUpload: Boolean = false
    ) : ApiService {
        var lastTasksSearch: String? = "INITIAL"
        var lastUploadedComplaintId: Int? = null
        var lastUploadedPhotoPart: MultipartBody.Part? = null

        private fun sampleTaskDto(id: Int = 14) = ComplaintDto(
            id = id,
            reporterId = 2,
            reporterName = "Ahmad Student",
            categoryId = 1,
            category = CategoryDto(1, "Electrical Problems", "Lights and power"),
            title = "Broken Classroom Projector",
            description = "Projector lamp flickers during lectures",
            location = "Building A - Room 101",
            hasPhoto = true,
            status = "ASSIGNED_IN_PROGRESS"
        )

        override suspend fun getTechnicianDashboard(): Response<ApiResponse<TechnicianDashboardDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "OK",
                    data = TechnicianDashboardDto(
                        role = "TECHNICIAN",
                        counts = TechnicianDashboardCountsDto(
                            activeAssignedTasks = 3,
                            completedTasks = 7,
                            closedTasks = 1,
                            totalReportsSubmitted = 10,
                            pendingReports = 2,
                            approvedReports = 7,
                            reworkRequested = 1
                        ),
                        recentTasks = listOf(sampleTaskDto())
                    )
                )
            )

        override suspend fun getTechnicianTasks(
            search: String?,
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<ComplaintDto>>> {
            lastTasksSearch = search
            return Response.success(
                ApiResponse(
                    success = true,
                    message = "OK",
                    data = listOf(sampleTaskDto())
                )
            )
        }

        override suspend fun submitCompletionReport(
            id: Int,
            remark: RequestBody,
            photo: MultipartBody.Part
        ): Response<ApiResponse<CompletionReportEnvelopeDto>> {
            lastUploadedComplaintId = id
            lastUploadedPhotoPart = photo
            if (failCompletionUpload) {
                val errorJson = """{"success":false,"message":"Completion photo is required"}"""
                return Response.error(
                    422,
                    errorJson.toResponseBody("application/json".toMediaType())
                )
            }
            return Response.success(
                201,
                ApiResponse(
                    success = true,
                    message = "Completion report submitted",
                    data = CompletionReportEnvelopeDto(
                        completionReport = CompletionReportDto(
                            id = 55,
                            complaintId = id,
                            technicianId = 4,
                            technicianName = "Budi Tech",
                            remark = "Replaced lamp ballast and verified lighting.",
                            submittedAt = "2026-12-27 14:30:00",
                            reviewStatus = "PENDING"
                        )
                    )
                )
            )
        }

        override suspend fun register(request: RegisterRequest): Response<ApiResponse<RegisterDataDto>> = error("Unused")
        override suspend fun login(request: LoginRequest): Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun refresh(request: RefreshTokenRequest): Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override fun refreshCall(request: RefreshTokenRequest): Call<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun logout(request: LogoutRequest): Response<ApiResponse<Unit>> = error("Unused")
        override suspend fun getCategories(): Response<ApiResponse<List<CategoryDto>>> = error("Unused")
        override suspend fun getComplaints(search: String?, status: String?, categoryId: Int?, page: Int, perPage: Int): Response<ApiResponse<List<ComplaintDto>>> = error("Unused")
        override suspend fun createComplaint(categoryId: RequestBody, title: RequestBody, description: RequestBody, location: RequestBody, photo: MultipartBody.Part?): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun getComplaintDetail(id: Int): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun updateComplaint(id: Int, request: UpdateComplaintRequest): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun deleteComplaint(id: Int): Response<ApiResponse<DeleteComplaintDataDto>> = error("Unused")
        override suspend fun assignTechnician(id: Int, request: AssignTechnicianRequest): Response<ApiResponse<AssignTechnicianDataDto>> = error("Unused")
        override suspend fun updateComplaintStatus(id: Int, request: UpdateComplaintStatusRequest): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun requestRework(id: Int, request: RequestReworkRequest): Response<ApiResponse<ReworkDataDto>> = error("Unused")
        override suspend fun getComplaintHistory(id: Int): Response<ApiResponse<List<ComplaintStatusHistoryDto>>> = error("Unused")
        override suspend fun getCompletionReports(id: Int): Response<ApiResponse<List<CompletionReportDto>>> = error("Unused")
        override suspend fun getComplaintPhoto(id: Int): Response<ResponseBody> = error("Unused")
        override suspend fun getCompletionReportPhoto(id: Int): Response<ResponseBody> = error("Unused")
        override suspend fun getReporterDashboard(): Response<ApiResponse<ReporterDashboardDto>> = error("Unused")
        override suspend fun getAdminDashboard(): Response<ApiResponse<AdminDashboardDto>> = error("Unused")
        override suspend fun getNotifications(page: Int, perPage: Int): Response<ApiResponse<List<NotificationDto>>> = error("Unused")
        override suspend fun markNotificationRead(id: Int): Response<ApiResponse<NotificationEnvelopeDto>> = error("Unused")
        override suspend fun getUsers(search: String?, role: String?, page: Int, perPage: Int): Response<ApiResponse<List<UserDto>>> = error("Unused")
        override suspend fun createUser(request: CreateUserRequest): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun getUser(id: Int): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun updateUser(id: Int, request: UpdateUserRequest): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun updateUserStatus(id: Int, request: UpdateUserStatusRequest): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun deleteUser(id: Int): Response<ApiResponse<SoftDeleteUserDataDto>> = error("Unused")
    }
}
