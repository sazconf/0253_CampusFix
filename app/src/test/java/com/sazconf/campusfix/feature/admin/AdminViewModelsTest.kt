package com.sazconf.campusfix.feature.admin

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.AdminUserCounts
import com.sazconf.campusfix.domain.model.Assignment
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.NotificationItem
import com.sazconf.campusfix.domain.model.NotificationsPage
import com.sazconf.campusfix.domain.model.ReporterComplaintCounts
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.model.ReworkRequestResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleCategories = listOf(
        ComplaintCategory(1, "Electrical Problems", "Lights and power"),
        ComplaintCategory(2, "Plumbing & Water", "Pipes and sinks")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun adminDashboardViewModel_loadsSummaryCountsUsersAndUnreadAlerts() = runTest {
        val complaintRepo = FakeAdminComplaintRepository()
        val categoryRepo = FakeCategoryRepository(sampleCategories)
        val notificationRepo = FakeNotificationRepository(unread = 4)

        val viewModel = AdminDashboardViewModel(complaintRepo, categoryRepo, notificationRepo)
        viewModel.loadDashboard()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(20, state.summary.counts.total)
        assertEquals(5, state.summary.counts.underReview)
        assertEquals(10, state.summary.users.totalEligibleUsers)
        assertEquals(4, state.unreadNotificationsCount)
        assertNull(state.errorMessage)
    }

    @Test
    fun adminComplaintsViewModel_appliesCombinedAndFiltersAndDeletesComplaint() = runTest {
        val complaintRepo = FakeAdminComplaintRepository()
        val categoryRepo = FakeCategoryRepository(sampleCategories)
        val viewModel = AdminComplaintsViewModel(complaintRepo, categoryRepo)

        viewModel.loadInitial()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.complaints.size)

        viewModel.onSearchQueryChange("Broken")
        viewModel.onStatusFilterSelected(ComplaintStatus.UNDER_REVIEW)
        viewModel.onCategoryFilterSelected(1)
        advanceUntilIdle()

        assertEquals("Broken", complaintRepo.lastSearch)
        assertEquals(ComplaintStatus.UNDER_REVIEW, complaintRepo.lastStatus)
        assertEquals(1, complaintRepo.lastCategoryId)
        assertTrue(viewModel.uiState.value.hasActiveFilters)

        viewModel.deleteComplaint(complaintId = 10)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.complaints.size)
        assertNotNull(viewModel.uiState.value.infoMessage)
    }

    @Test
    fun adminComplaintFormViewModel_supportsCreateWithoutReporterAndEdit() = runTest {
        val complaintRepo = FakeAdminComplaintRepository()
        val categoryRepo = FakeCategoryRepository(sampleCategories)
        val photoStorage = NoOpPhotoStorage()

        val createVm = AdminComplaintFormViewModel(categoryRepo, complaintRepo, photoStorage)
        createVm.initialize(complaintId = null)
        advanceUntilIdle()

        // Validation blocks empty form
        createVm.saveComplaint()
        assertNotNull(createVm.uiState.value.titleError)
        assertNotNull(createVm.uiState.value.categoryError)

        createVm.onTitleChange("Broken Corridor Lamp")
        createVm.onCategorySelected(sampleCategories[0])
        createVm.onDescriptionChange("Lamp does not turn on at night")
        createVm.onLocationChange("Building A - Floor 2")
        createVm.saveComplaint()
        advanceUntilIdle()

        assertEquals(AdminComplaintFormAction.CREATED, createVm.uiState.value.completedAction)
        assertEquals(1, complaintRepo.createCalls)

        // Edit mode pre-populates and submits PATCH
        val editVm = AdminComplaintFormViewModel(categoryRepo, complaintRepo, photoStorage)
        editVm.initialize(complaintId = 10)
        advanceUntilIdle()

        assertTrue(editVm.uiState.value.isEditMode)
        assertEquals("Broken Classroom Light", editVm.uiState.value.title)

        editVm.onTitleChange("Broken Classroom Light (Updated)")
        editVm.saveComplaint()
        advanceUntilIdle()

        assertEquals(AdminComplaintFormAction.UPDATED, editVm.uiState.value.completedAction)
        assertEquals(1, complaintRepo.updateCalls)
    }

    private class FakeCategoryRepository(
        private val categories: List<ComplaintCategory>
    ) : CategoryRepository {
        override suspend fun getCategories(forceRefresh: Boolean): Resource<CategoryLoadResult> =
            Resource.Success(CategoryLoadResult(categories, isFromCache = false))

        override suspend fun getCachedCategories(): List<ComplaintCategory> = categories
    }

    private class FakeNotificationRepository(
        private val unread: Int
    ) : NotificationRepository {
        override suspend fun getNotifications(page: Int, perPage: Int): Resource<NotificationsPage> =
            Resource.Success(NotificationsPage(emptyList(), unreadCount = unread))

        override suspend fun markAsRead(notificationId: Int): Resource<NotificationItem> =
            Resource.Error("Unused")
    }

    private class NoOpPhotoStorage : LocalPhotoStorage {
        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Success("/tmp/admin_photo.jpg")

        override suspend fun deletePhoto(localPath: String?): Boolean = true
        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = true
    }

    private class FakeAdminComplaintRepository : ComplaintRepository {
        var lastSearch: String? = null
        var lastStatus: ComplaintStatus? = null
        var lastCategoryId: Int? = null
        var createCalls = 0
        var updateCalls = 0

        private var activeComplaint = Complaint(
            id = 10,
            reporterId = 2,
            reporterName = "Ahmad Reporter",
            categoryId = 1,
            categoryName = "Electrical Problems",
            title = "Broken Classroom Light",
            description = "Light does not turn on",
            location = "Building A - Room 101",
            hasPhoto = false,
            status = ComplaintStatus.UNDER_REVIEW
        )

        private val secondComplaint = Complaint(
            id = 11,
            reporterId = null,
            createdByAdminId = 1,
            createdByAdminName = "Campus Admin",
            categoryId = 2,
            categoryName = "Plumbing & Water",
            title = "Leaking Pipe",
            description = "Corridor pipe leaking",
            location = "Building B - Floor 1",
            hasPhoto = false,
            status = ComplaintStatus.ASSIGNED_IN_PROGRESS
        )

        override suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary> =
            Resource.Success(ReporterDashboardSummary())

        override suspend fun getAdminDashboard(): Resource<AdminDashboardSummary> =
            Resource.Success(
                AdminDashboardSummary(
                    counts = ReporterComplaintCounts(
                        total = 20,
                        underReview = 5,
                        assignedInProgress = 7,
                        completed = 5,
                        closed = 3
                    ),
                    users = AdminUserCounts(
                        totalEligibleUsers = 10,
                        reporters = 7,
                        technicians = 3,
                        activeUsers = 9
                    ),
                    recentComplaints = listOf(activeComplaint, secondComplaint)
                )
            )

        override suspend fun getComplaints(
            search: String?,
            status: ComplaintStatus?,
            categoryId: Int?,
            page: Int,
            perPage: Int
        ): Resource<List<Complaint>> {
            lastSearch = search
            lastStatus = status
            lastCategoryId = categoryId
            return Resource.Success(listOf(activeComplaint, secondComplaint))
        }

        override suspend fun submitComplaint(
            categoryId: Int,
            title: String,
            description: String,
            location: String,
            localPhotoPath: String?
        ): Resource<Complaint> {
            createCalls++
            return Resource.Success(
                Complaint(
                    id = 99,
                    reporterId = null,
                    createdByAdminId = 1,
                    categoryId = categoryId,
                    categoryName = "Electrical Problems",
                    title = title,
                    description = description,
                    location = location,
                    status = ComplaintStatus.UNDER_REVIEW
                )
            )
        }

        override suspend fun updateComplaint(
            complaintId: Int,
            categoryId: Int?,
            title: String?,
            description: String?,
            location: String?
        ): Resource<Complaint> {
            updateCalls++
            activeComplaint = activeComplaint.copy(
                categoryId = categoryId ?: activeComplaint.categoryId,
                title = title ?: activeComplaint.title,
                description = description ?: activeComplaint.description,
                location = location ?: activeComplaint.location
            )
            return Resource.Success(activeComplaint)
        }

        override suspend fun deleteComplaint(complaintId: Int): Resource<Unit> =
            Resource.Success(Unit)

        override suspend fun assignTechnician(
            complaintId: Int,
            technicianId: Int
        ): Resource<TechnicianAssignmentResult> =
            Resource.Success(
                TechnicianAssignmentResult(
                    activeComplaint.copy(
                        status = ComplaintStatus.ASSIGNED_IN_PROGRESS,
                        assignment = Assignment(
                            id = 1,
                            technicianId = technicianId,
                            technicianName = "Budi Technician",
                            technicianEmail = "budi@umy.ac.id",
                            assignedByAdminId = 1,
                            assignedAt = "2026-12-27 10:00:00"
                        )
                    ),
                    false
                )
            )

        override suspend fun updateComplaintStatus(
            complaintId: Int,
            status: ComplaintStatus,
            remark: String?
        ): Resource<Complaint> = Resource.Success(activeComplaint.copy(status = status))

        override suspend fun requestRework(
            complaintId: Int,
            remark: String
        ): Resource<ReworkRequestResult> = Resource.Success(
            ReworkRequestResult(
                CompletionReport(
                    id = 50,
                    complaintId = complaintId,
                    technicianId = 3,
                    technicianName = "Budi Technician",
                    photoUrl = "/api/v1/completion-reports/50/photo",
                    remark = "Replaced light",
                    submittedAt = "2026-12-27 11:00:00",
                    reviewStatus = ReviewStatus.REWORK_REQUESTED,
                    reviewRemark = remark,
                    reviewedByAdminId = 1,
                    reviewedByAdminName = "Campus Admin",
                    reviewedAt = "2026-12-27 11:30:00"
                ),
                ComplaintStatus.ASSIGNED_IN_PROGRESS
            )
        )

        override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> =
            Resource.Success(activeComplaint)

        override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> =
            Resource.Success(emptyList())

        override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> =
            Resource.Success(emptyList())

        override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
            Resource.Error("No photo")

        override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
            Resource.Error("No photo")
    }
}
