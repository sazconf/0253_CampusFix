package com.sazconf.campusfix.data.repository

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.CategoryLocalDataSource
import com.sazconf.campusfix.data.local.DraftLocalDataSource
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
import com.sazconf.campusfix.data.remote.dto.TechnicianDashboardDto
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintRequest
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintStatusRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserStatusRequest
import com.sazconf.campusfix.data.remote.dto.UserDto
import com.sazconf.campusfix.data.remote.dto.UserEnvelopeDto
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintDraft
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.model.ReworkRequestResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Response
import java.io.File
import java.io.IOException

class DraftAndCategoryRepositoryTest {

    @Test
    fun categoryRepository_cachesRemoteCategoriesAndFallsBackOffline() = runTest {
        val localCategories = InMemoryCategoryLocalDataSource()
        val fakeApi = StubCategoriesApiService(
            remoteCategories = listOf(
                CategoryDto(1, "Electrical Problems", "Lights and power"),
                CategoryDto(2, "Plumbing & Water", "Pipes and faucets")
            )
        )
        val repository = CategoryRepositoryImpl(fakeApi, localCategories)

        // First call online caches categories
        val onlineResult = repository.getCategories(forceRefresh = true)
        assertTrue(onlineResult is Resource.Success)
        val onlineData = (onlineResult as Resource.Success).data!!
        assertEquals(2, onlineData.categories.size)
        assertFalse(onlineData.isFromCache)
        assertEquals(2, localCategories.getAllCategories().size)

        // Subsequent call offline serves cached categories
        fakeApi.throwNetworkError = true
        val offlineResult = repository.getCategories(forceRefresh = true)
        assertTrue(offlineResult is Resource.Success)
        val offlineData = (offlineResult as Resource.Success).data!!
        assertEquals(2, offlineData.categories.size)
        assertTrue(offlineData.isFromCache)
    }

    @Test
    fun categoryRepository_returnsOfflineErrorWhenNoCacheExistsBeforeFirstSync() = runTest {
        val localCategories = InMemoryCategoryLocalDataSource()
        val fakeApi = StubCategoriesApiService(throwNetworkError = true)
        val repository = CategoryRepositoryImpl(fakeApi, localCategories)

        val result = repository.getCategories(forceRefresh = true)
        assertTrue(result is Resource.Error)
        assertEquals(CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE, result.message)
    }

    @Test
    fun draftRepository_enforcesStrictPerUserIsolationAndFullCruds() = runTest {
        val draftStore = InMemoryDraftLocalDataSource()
        val categoryStore = InMemoryCategoryLocalDataSource().apply {
            replaceCategories(
                listOf(
                    ComplaintCategory(1, "Electrical Problems", "Lights"),
                    ComplaintCategory(2, "Plumbing & Water", "Pipes")
                )
            )
        }
        val photoStorage = FakePhotoStorage()
        val complaintRepo = StubComplaintRepository()
        val repository = DraftRepositoryImpl(draftStore, categoryStore, complaintRepo, photoStorage)

        val createdA = repository.createDraft(
            userId = 10,
            categoryId = 1,
            categoryName = "Electrical Problems",
            title = "Broken Classroom Light",
            description = "Light does not turn on",
            location = "Building A - Room 101",
            photoUri = "/app/draft_photos/a1.jpg"
        ) as Resource.Success

        val createdB = repository.createDraft(
            userId = 20,
            categoryId = 2,
            categoryName = "Plumbing & Water",
            title = "Leaking Sink",
            description = "Water dripping continuously",
            location = "Building B - Floor 2",
            photoUri = "/app/draft_photos/b1.jpg"
        ) as Resource.Success

        val draftA = createdA.data!!
        val draftB = createdB.data!!

        // User 10 sees only their own drafts; cannot access or delete User 20's draft (OI-07)
        assertEquals(listOf(draftA.id), repository.getDrafts(10).map { it.id })
        assertNull(repository.getDraftById(userId = 10, draftId = draftB.id))
        assertTrue(repository.deleteDraft(userId = 10, draftId = draftB.id) is Resource.Error)

        // Search works across title, description, location, and category name
        assertEquals(1, repository.searchDrafts(10, "Electrical").size)
        assertEquals(1, repository.searchDrafts(10, "Room 101").size)
        assertEquals(0, repository.searchDrafts(10, "Leaking").size)

        // Update draft replaces photo and deletes old photo file
        val updatedResult = repository.updateDraft(
            userId = 10,
            draftId = draftA.id,
            categoryId = 2,
            categoryName = "Plumbing & Water",
            title = "Updated Classroom Issue",
            description = "Updated description",
            location = "Building A - Room 102",
            photoUri = "/app/draft_photos/a2.jpg"
        )
        assertTrue(updatedResult is Resource.Success)
        assertTrue("/app/draft_photos/a1.jpg" in photoStorage.deletedPaths)

        // Delete removes draft and cleans up its local photo
        val deleteResult = repository.deleteDraft(userId = 10, draftId = draftA.id)
        assertTrue(deleteResult is Resource.Success)
        assertTrue(repository.getDrafts(10).isEmpty())
        assertTrue("/app/draft_photos/a2.jpg" in photoStorage.deletedPaths)
    }

    @Test
    fun draftRepository_submitDraftPreservesOnFailureAndDeletesOnSuccess() = runTest {
        val draftStore = InMemoryDraftLocalDataSource()
        val categoryStore = InMemoryCategoryLocalDataSource()
        val photoStorage = FakePhotoStorage()
        val complaintRepo = StubComplaintRepository(shouldFailSubmit = true)
        val repository = DraftRepositoryImpl(draftStore, categoryStore, complaintRepo, photoStorage)

        val draft = (repository.createDraft(
            userId = 7,
            categoryId = 3,
            categoryName = "Furniture & Fixtures",
            title = "Damaged Desk",
            description = "Desk leg is broken",
            location = "Building C - Room 201",
            photoUri = "/app/draft_photos/desk.jpg"
        ) as Resource.Success).data!!

        // Network/API failure preserves draft, categoryId, and photo (FR-017 / NFR-006)
        val failedSubmit = repository.submitDraft(userId = 7, draftId = draft.id)
        assertTrue(failedSubmit is Resource.Error)
        val preserved = repository.getDraftById(userId = 7, draftId = draft.id)
        assertNotNull(preserved)
        assertEquals(3, preserved!!.categoryId)
        assertEquals("/app/draft_photos/desk.jpg", preserved.photoUri)
        assertFalse("/app/draft_photos/desk.jpg" in photoStorage.deletedPaths)

        // Confirmed API success deletes local draft and local photo
        complaintRepo.shouldFailSubmit = false
        val successSubmit = repository.submitDraft(userId = 7, draftId = draft.id)
        assertTrue(successSubmit is Resource.Success)
        assertNull(repository.getDraftById(userId = 7, draftId = draft.id))
        assertTrue("/app/draft_photos/desk.jpg" in photoStorage.deletedPaths)
    }

    private class InMemoryCategoryLocalDataSource : CategoryLocalDataSource {
        private var items: List<ComplaintCategory> = emptyList()

        override suspend fun getAllCategories(): List<ComplaintCategory> = items

        override suspend fun replaceCategories(categories: List<ComplaintCategory>) {
            items = categories.toList()
        }

        override suspend fun getCategoryById(id: Int): ComplaintCategory? =
            items.firstOrNull { it.id == id }
    }

    private class InMemoryDraftLocalDataSource : DraftLocalDataSource {
        private var nextId = 1L
        private val items = mutableListOf<ComplaintDraft>()

        override suspend fun insert(draft: ComplaintDraft): ComplaintDraft {
            val saved = draft.copy(id = nextId++)
            items.add(saved)
            return saved
        }

        override suspend fun getAllByUser(userId: Int): List<ComplaintDraft> =
            items.filter { it.userId == userId }.sortedByDescending { it.updatedAt }

        override suspend fun searchByUser(userId: Int, keyword: String): List<ComplaintDraft> {
            val needle = keyword.trim().lowercase()
            if (needle.isEmpty()) return getAllByUser(userId)
            return items.filter {
                it.userId == userId && (
                    it.title.lowercase().contains(needle) ||
                        it.description.lowercase().contains(needle) ||
                        it.location.lowercase().contains(needle) ||
                        (it.categoryName?.lowercase()?.contains(needle) == true)
                    )
            }
        }

        override suspend fun getByIdForUser(userId: Int, draftId: Long): ComplaintDraft? =
            items.firstOrNull { it.userId == userId && it.id == draftId }

        override suspend fun updateForUser(draft: ComplaintDraft): Boolean {
            val idx = items.indexOfFirst { it.id == draft.id && it.userId == draft.userId }
            if (idx == -1) return false
            items[idx] = draft
            return true
        }

        override suspend fun deleteForUser(userId: Int, draftId: Long): Boolean =
            items.removeIf { it.id == draftId && it.userId == userId }
    }

    private class FakePhotoStorage : LocalPhotoStorage {
        val deletedPaths = mutableListOf<String>()

        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Success("/app/draft_photos/mock.jpg")

        override suspend fun deletePhoto(localPath: String?): Boolean {
            if (!localPath.isNullOrBlank()) {
                deletedPaths.add(localPath)
                return true
            }
            return false
        }

        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = true
    }

    private class StubComplaintRepository(
        var shouldFailSubmit: Boolean = false
    ) : ComplaintRepository {
        override suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary> =
            Resource.Success(ReporterDashboardSummary())

        override suspend fun getAdminDashboard(): Resource<AdminDashboardSummary> =
            Resource.Success(AdminDashboardSummary())

        override suspend fun getComplaints(
            search: String?,
            status: ComplaintStatus?,
            categoryId: Int?,
            page: Int,
            perPage: Int
        ): Resource<List<Complaint>> = Resource.Success(emptyList())

        override suspend fun submitComplaint(
            categoryId: Int,
            title: String,
            description: String,
            location: String,
            localPhotoPath: String?
        ): Resource<Complaint> {
            return if (shouldFailSubmit) {
                Resource.Error("Unable to reach CampusFix server.")
            } else {
                Resource.Success(
                    Complaint(
                        id = 101,
                        categoryId = categoryId,
                        categoryName = "Category #$categoryId",
                        title = title,
                        description = description,
                        location = location,
                        status = ComplaintStatus.UNDER_REVIEW
                    )
                )
            }
        }

        override suspend fun updateComplaint(
            complaintId: Int,
            categoryId: Int?,
            title: String?,
            description: String?,
            location: String?
        ): Resource<Complaint> = Resource.Error("Not stubbed")

        override suspend fun deleteComplaint(complaintId: Int): Resource<Unit> =
            Resource.Error("Not stubbed")

        override suspend fun assignTechnician(
            complaintId: Int,
            technicianId: Int
        ): Resource<TechnicianAssignmentResult> = Resource.Error("Not stubbed")

        override suspend fun updateComplaintStatus(
            complaintId: Int,
            status: ComplaintStatus,
            remark: String?
        ): Resource<Complaint> = Resource.Error("Not stubbed")

        override suspend fun requestRework(
            complaintId: Int,
            remark: String
        ): Resource<ReworkRequestResult> = Resource.Error("Not stubbed")

        override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> =
            Resource.Error("Not stubbed")

        override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> =
            Resource.Success(emptyList())

        override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> =
            Resource.Success(emptyList())

        override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
            Resource.Error("Not stubbed")

        override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
            Resource.Error("Not stubbed")
    }

    private class StubCategoriesApiService(
        private val remoteCategories: List<CategoryDto> = emptyList(),
        var throwNetworkError: Boolean = false
    ) : ApiService {
        override suspend fun getCategories(): Response<ApiResponse<List<CategoryDto>>> {
            if (throwNetworkError) throw IOException("No network")
            return Response.success(
                ApiResponse(success = true, message = "OK", data = remoteCategories)
            )
        }

        override suspend fun register(request: RegisterRequest): Response<ApiResponse<RegisterDataDto>> =
            error("Unused")

        override suspend fun login(request: LoginRequest): Response<ApiResponse<AuthSessionDataDto>> =
            error("Unused")

        override suspend fun refresh(request: RefreshTokenRequest): Response<ApiResponse<AuthSessionDataDto>> =
            error("Unused")

        override fun refreshCall(request: RefreshTokenRequest): Call<ApiResponse<AuthSessionDataDto>> =
            error("Unused")

        override suspend fun logout(request: LogoutRequest): Response<ApiResponse<Unit>> =
            error("Unused")

        override suspend fun getComplaints(
            search: String?,
            status: String?,
            categoryId: Int?,
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<ComplaintDto>>> = error("Unused")

        override suspend fun createComplaint(
            categoryId: RequestBody,
            title: RequestBody,
            description: RequestBody,
            location: RequestBody,
            photo: MultipartBody.Part?
        ): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")

        override suspend fun getComplaintDetail(id: Int): Response<ApiResponse<ComplaintEnvelopeDto>> =
            error("Unused")

        override suspend fun updateComplaint(
            id: Int,
            request: UpdateComplaintRequest
        ): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")

        override suspend fun deleteComplaint(id: Int): Response<ApiResponse<DeleteComplaintDataDto>> =
            error("Unused")

        override suspend fun assignTechnician(
            id: Int,
            request: AssignTechnicianRequest
        ): Response<ApiResponse<AssignTechnicianDataDto>> = error("Unused")

        override suspend fun updateComplaintStatus(
            id: Int,
            request: UpdateComplaintStatusRequest
        ): Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")

        override suspend fun requestRework(
            id: Int,
            request: RequestReworkRequest
        ): Response<ApiResponse<ReworkDataDto>> = error("Unused")

        override suspend fun getComplaintHistory(id: Int): Response<ApiResponse<List<ComplaintStatusHistoryDto>>> =
            error("Unused")

        override suspend fun getCompletionReports(id: Int): Response<ApiResponse<List<CompletionReportDto>>> =
            error("Unused")

        override suspend fun getComplaintPhoto(id: Int): Response<ResponseBody> = error("Unused")

        override suspend fun getCompletionReportPhoto(id: Int): Response<ResponseBody> = error("Unused")

        override suspend fun getReporterDashboard(): Response<ApiResponse<ReporterDashboardDto>> =
            error("Unused")

        override suspend fun getAdminDashboard(): Response<ApiResponse<AdminDashboardDto>> =
            error("Unused")

        override suspend fun getTechnicianDashboard(): Response<ApiResponse<TechnicianDashboardDto>> =
            error("Unused")

        override suspend fun getTechnicianTasks(
            search: String?,
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<ComplaintDto>>> = error("Unused")

        override suspend fun submitCompletionReport(
            id: Int,
            remark: RequestBody,
            photo: MultipartBody.Part
        ): Response<ApiResponse<CompletionReportEnvelopeDto>> = error("Unused")

        override suspend fun getNotifications(
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<NotificationDto>>> = error("Unused")

        override suspend fun markNotificationRead(id: Int): Response<ApiResponse<NotificationEnvelopeDto>> =
            error("Unused")

        override suspend fun getUsers(
            search: String?,
            role: String?,
            page: Int,
            perPage: Int
        ): Response<ApiResponse<List<UserDto>>> = error("Unused")

        override suspend fun createUser(request: CreateUserRequest): Response<ApiResponse<UserEnvelopeDto>> =
            error("Unused")

        override suspend fun getUser(id: Int): Response<ApiResponse<UserEnvelopeDto>> =
            error("Unused")

        override suspend fun updateUser(
            id: Int,
            request: UpdateUserRequest
        ): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")

        override suspend fun updateUserStatus(
            id: Int,
            request: UpdateUserStatusRequest
        ): Response<ApiResponse<UserEnvelopeDto>> = error("Unused")

        override suspend fun deleteUser(id: Int): Response<ApiResponse<SoftDeleteUserDataDto>> =
            error("Unused")
    }
}
