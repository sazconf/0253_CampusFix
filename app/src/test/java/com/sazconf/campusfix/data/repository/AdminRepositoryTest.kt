package com.sazconf.campusfix.data.repository

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.remote.dto.AdminDashboardDto
import com.sazconf.campusfix.data.remote.dto.AdminUserCountsDto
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
import com.sazconf.campusfix.data.remote.dto.ReporterDashboardCountsDto
import com.sazconf.campusfix.data.remote.dto.ReporterDashboardDto
import com.sazconf.campusfix.data.remote.dto.RequestReworkRequest
import com.sazconf.campusfix.data.remote.dto.ReworkDataDto
import com.sazconf.campusfix.data.remote.dto.SoftDeleteUserDataDto
import com.sazconf.campusfix.data.remote.dto.TechnicianDashboardDto
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintRequest
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintStatusRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserStatusRequest
import com.sazconf.campusfix.data.remote.dto.UserDto
import com.sazconf.campusfix.data.remote.dto.UserEnvelopeDto
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.model.UserRole
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Response
import java.io.File

class AdminRepositoryTest {

    @Test
    fun userRepository_enforcesAdminRoleExclusionsAndUsesStatusEndpoint() = runTest {
        val fakeApi = FakeAdminApiService()
        val repository = UserRepositoryImpl(fakeApi)

        // Listing or creating/promoting ADMIN is strictly blocked client-side before hitting API
        val listAdmin = repository.getUsers(role = UserRole.ADMIN)
        assertTrue(listAdmin is Resource.Error)
        assertEquals(UserRepositoryImpl.ADMIN_ROLE_FORBIDDEN_MESSAGE, listAdmin.message)

        val createAdmin = repository.createUser("Root", "root@umy.ac.id", "password123", UserRole.ADMIN)
        assertTrue(createAdmin is Resource.Error)
        assertEquals(UserRepositoryImpl.ADMIN_CREATE_FORBIDDEN_MESSAGE, createAdmin.message)

        val promoteAdmin = repository.updateUser(userId = 2, role = UserRole.ADMIN)
        assertTrue(promoteAdmin is Resource.Error)
        assertEquals(UserRepositoryImpl.ADMIN_PROMOTE_FORBIDDEN_MESSAGE, promoteAdmin.message)

        // getUsers defensively filters out any ADMIN accounts
        val listUsers = repository.getUsers(search = "umy") as Resource.Success
        val fetchedUsers = listUsers.data!!
        assertEquals(2, fetchedUsers.size)
        assertTrue(fetchedUsers.none { it.role == UserRole.ADMIN })

        // Toggle active status uses dedicated PATCH /users/{id}/status endpoint
        val disableResult = repository.updateUserStatus(userId = 3, isActive = false) as Resource.Success
        assertFalse(disableResult.data!!.isActive)
        assertEquals(false, fakeApi.lastStatusUpdate?.isActive)

        // Soft delete maps deleted_at properly
        val deleteResult = repository.softDeleteUser(userId = 3) as Resource.Success
        val deleteData = deleteResult.data!!
        assertEquals(3, deleteData.userId)
        assertEquals("2026-12-27 12:00:00", deleteData.deletedAt)
    }

    @Test
    fun complaintRepository_handlesAdminDashboardWorkflowAndCruds() = runTest {
        val fakeApi = FakeAdminApiService()
        val repository = ComplaintRepositoryImpl(fakeApi, NoOpPhotoStorage())

        val dashboard = (repository.getAdminDashboard() as Resource.Success).data!!
        assertEquals(18, dashboard.counts.total)
        assertEquals(12, dashboard.users.totalEligibleUsers)
        assertEquals(4, dashboard.users.technicians)

        val emptyPatch = repository.updateComplaint(complaintId = 10)
        assertTrue(emptyPatch is Resource.Error)

        val updated = (repository.updateComplaint(
            complaintId = 10,
            title = "Updated Broken AC",
            location = "Building B - Room 202"
        ) as Resource.Success).data!!
        assertEquals("Updated Broken AC", updated.title)

        val assigned = (repository.assignTechnician(complaintId = 10, technicianId = 4) as Resource.Success).data!!
        assertTrue(assigned.reassigned)
        assertEquals(ComplaintStatus.ASSIGNED_IN_PROGRESS, assigned.complaint.status)

        val blankRework = repository.requestRework(complaintId = 10, remark = "   ")
        assertTrue(blankRework is Resource.Error)

        val rework = (repository.requestRework(complaintId = 10, remark = "Still leaking") as Resource.Success).data!!
        assertEquals(ReviewStatus.REWORK_REQUESTED, rework.completionReport.reviewStatus)
        assertEquals(ComplaintStatus.ASSIGNED_IN_PROGRESS, rework.complaintStatus)

        val closed = repository.updateComplaintStatus(
            complaintId = 10,
            status = ComplaintStatus.CLOSED,
            remark = "Duplicate report"
        ) as Resource.Success
        assertEquals(ComplaintStatus.CLOSED, closed.data!!.status)
        assertEquals("Duplicate report", fakeApi.lastStatusRequest?.remark)

        val deleted = repository.deleteComplaint(complaintId = 10)
        assertTrue(deleted is Resource.Success)
    }

    private class NoOpPhotoStorage : LocalPhotoStorage {
        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Error("Unused")
        override suspend fun deletePhoto(localPath: String?): Boolean = false
        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = false
    }

    private class FakeAdminApiService : ApiService {
        var lastStatusUpdate: UpdateUserStatusRequest? = null
        var lastStatusRequest: UpdateComplaintStatusRequest? = null

        private fun sampleComplaintDto(
            id: Int = 10,
            title: String = "Broken AC",
            status: String = "ASSIGNED_IN_PROGRESS"
        ) = ComplaintDto(
            id = id,
            reporterId = null,
            createdByAdminId = 1,
            createdByAdminName = "Campus Admin",
            categoryId = 1,
            category = CategoryDto(1, "Electrical Problems", "Lights and power"),
            title = title,
            description = "AC not cooling",
            location = "Building B - Room 202",
            hasPhoto = false,
            status = status
        )

        override suspend fun getAdminDashboard(): Response<ApiResponse<AdminDashboardDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "OK",
                    data = AdminDashboardDto(
                        role = "ADMIN",
                        counts = ReporterDashboardCountsDto(
                            total = 18,
                            underReview = 5,
                            assignedInProgress = 6,
                            completed = 4,
                            closed = 3
                        ),
                        users = AdminUserCountsDto(
                            totalEligibleUsers = 12,
                            reporters = 8,
                            technicians = 4,
                            activeUsers = 11
                        ),
                        recentComplaints = listOf(sampleComplaintDto())
                    )
                )
            )

        override suspend fun updateComplaint(
            id: Int,
            request: UpdateComplaintRequest
        ): Response<ApiResponse<ComplaintEnvelopeDto>> = Response.success(
            ApiResponse(
                success = true,
                message = "Updated",
                data = ComplaintEnvelopeDto(
                    sampleComplaintDto(id = id, title = request.title ?: "Broken AC")
                )
            )
        )

        override suspend fun deleteComplaint(id: Int): Response<ApiResponse<DeleteComplaintDataDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "Deleted",
                    data = DeleteComplaintDataDto(id = id, deleted = true)
                )
            )

        override suspend fun assignTechnician(
            id: Int,
            request: AssignTechnicianRequest
        ): Response<ApiResponse<AssignTechnicianDataDto>> = Response.success(
            ApiResponse(
                success = true,
                message = "Assigned",
                data = AssignTechnicianDataDto(
                    complaint = sampleComplaintDto(id = id, status = "ASSIGNED_IN_PROGRESS"),
                    reassigned = true
                )
            )
        )

        override suspend fun updateComplaintStatus(
            id: Int,
            request: UpdateComplaintStatusRequest
        ): Response<ApiResponse<ComplaintEnvelopeDto>> {
            lastStatusRequest = request
            return Response.success(
                ApiResponse(
                    success = true,
                    message = "Status updated",
                    data = ComplaintEnvelopeDto(
                        sampleComplaintDto(id = id, status = request.status)
                    )
                )
            )
        }

        override suspend fun requestRework(
            id: Int,
            request: RequestReworkRequest
        ): Response<ApiResponse<ReworkDataDto>> = Response.success(
            ApiResponse(
                success = true,
                message = "Rework requested",
                data = ReworkDataDto(
                    completionReport = CompletionReportDto(
                        id = 77,
                        complaintId = id,
                        technicianId = 4,
                        technicianName = "Budi Tech",
                        remark = "Fixed unit",
                        submittedAt = "2026-12-27 10:00:00",
                        reviewStatus = "REWORK_REQUESTED",
                        reviewRemark = request.remark
                    ),
                    complaintStatus = "ASSIGNED_IN_PROGRESS"
                )
            )
        )

        override suspend fun getUsers(
            search: String?,
            role: String?,
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<UserDto>>> = Response.success(
            ApiResponse(
                success = true,
                message = "OK",
                data = listOf(
                    UserDto(1, "Admin One", "admin@umy.ac.id", "ADMIN", true),
                    UserDto(2, "Ahmad Reporter", "ahmad@umy.ac.id", "REPORTER", true),
                    UserDto(3, "Budi Tech", "budi@umy.ac.id", "TECHNICIAN", true)
                )
            )
        )

        override suspend fun createUser(request: CreateUserRequest): Response<ApiResponse<UserEnvelopeDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "Created",
                    data = UserEnvelopeDto(
                        UserDto(99, request.name, request.email, request.role, true)
                    )
                )
            )

        override suspend fun getUser(id: Int): Response<ApiResponse<UserEnvelopeDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "OK",
                    data = UserEnvelopeDto(
                        UserDto(id, "Budi Tech", "budi@umy.ac.id", "TECHNICIAN", true)
                    )
                )
            )

        override suspend fun updateUser(
            id: Int,
            request: UpdateUserRequest
        ): Response<ApiResponse<UserEnvelopeDto>> = Response.success(
            ApiResponse(
                success = true,
                message = "Updated",
                data = UserEnvelopeDto(
                    UserDto(
                        id = id,
                        name = request.name ?: "Budi Tech",
                        email = request.email ?: "budi@umy.ac.id",
                        role = request.role ?: "TECHNICIAN",
                        isActive = true
                    )
                )
            )
        )

        override suspend fun updateUserStatus(
            id: Int,
            request: UpdateUserStatusRequest
        ): Response<ApiResponse<UserEnvelopeDto>> {
            lastStatusUpdate = request
            return Response.success(
                ApiResponse(
                    success = true,
                    message = "Status updated",
                    data = UserEnvelopeDto(
                        UserDto(id, "Budi Tech", "budi@umy.ac.id", "TECHNICIAN", request.isActive)
                    )
                )
            )
        }

        override suspend fun deleteUser(id: Int): Response<ApiResponse<SoftDeleteUserDataDto>> =
            Response.success(
                ApiResponse(
                    success = true,
                    message = "Deleted",
                    data = SoftDeleteUserDataDto(id = id, deletedAt = "2026-12-27 12:00:00")
                )
            )

        override suspend fun register(request: RegisterRequest): Response<ApiResponse<RegisterDataDto>> = error("Unused")
        override suspend fun login(request: LoginRequest): Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun refresh(request: RefreshTokenRequest): Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override fun refreshCall(request: RefreshTokenRequest): Call<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun logout(request: LogoutRequest): Response<ApiResponse<Unit>> = error("Unused")
        override suspend fun getCategories(): Response<ApiResponse<List<CategoryDto>>> = error("Unused")
        override suspend fun getComplaints(search: String?, status: String?, categoryId: Int?, page: Int, perPage: Int): Response<ApiResponse<List<ComplaintDto>>> = error("Unused")
        override suspend fun createComplaint(categoryId: RequestBody, title: RequestBody, description: RequestBody, location: RequestBody, photo: MultipartBody.Part?): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun getComplaintDetail(id: Int): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun getComplaintHistory(id: Int): Response<ApiResponse<List<ComplaintStatusHistoryDto>>> = error("Unused")
        override suspend fun getCompletionReports(id: Int): Response<ApiResponse<List<CompletionReportDto>>> = error("Unused")
        override suspend fun getComplaintPhoto(id: Int): Response<ResponseBody> = error("Unused")
        override suspend fun getCompletionReportPhoto(id: Int): Response<ResponseBody> = error("Unused")
        override suspend fun getReporterDashboard(): Response<ApiResponse<ReporterDashboardDto>> = error("Unused")
        override suspend fun getTechnicianDashboard(): Response<ApiResponse<TechnicianDashboardDto>> = error("Unused")
        override suspend fun getTechnicianTasks(search: String?, page: Int, perPage: Int): Response<ApiResponse<List<ComplaintDto>>> = error("Unused")
        override suspend fun submitCompletionReport(id: Int, remark: RequestBody, photo: MultipartBody.Part): Response<ApiResponse<CompletionReportEnvelopeDto>> = error("Unused")
        override suspend fun getNotifications(page: Int, perPage: Int): Response<ApiResponse<List<NotificationDto>>> = error("Unused")
        override suspend fun markNotificationRead(id: Int): Response<ApiResponse<NotificationEnvelopeDto>> = error("Unused")
    }
}
