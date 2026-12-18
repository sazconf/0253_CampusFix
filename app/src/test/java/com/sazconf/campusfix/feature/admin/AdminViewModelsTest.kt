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
import com.sazconf.campusfix.domain.model.SoftDeleteUserResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import com.sazconf.campusfix.domain.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun adminComplaintDetailViewModel_enforcesWorkflowRulesAndTerminalImmutability() = runTest {
        val complaintRepo = FakeAdminComplaintRepository()
        val userRepo = FakeAdminUserRepository()
        val viewModel = AdminComplaintDetailViewModel(complaintRepo, userRepo)

        viewModel.loadComplaint(complaintId = 10)
        advanceUntilIdle()

        // Only active technicians appear in assignment list (inactive technician excluded)
        assertEquals(1, viewModel.uiState.value.activeTechnicians.size)
        assertEquals(3, viewModel.uiState.value.activeTechnicians.first().id)

        // Assign technician succeeds on UNDER_REVIEW
        viewModel.assignTechnician(technicianId = 3)
        advanceUntilIdle()
        assertEquals(1, complaintRepo.assignCalls)
        assertEquals(ComplaintStatus.ASSIGNED_IN_PROGRESS, viewModel.uiState.value.complaint?.status)

        // Cannot mark Completed before a pending completion report exists
        viewModel.approveAndMarkCompleted("Good job")
        advanceUntilIdle()
        assertEquals(AdminComplaintDetailViewModel.COMPLETED_REQUIRES_REPORT_MESSAGE, viewModel.uiState.value.errorMessage)
        assertEquals(0, complaintRepo.statusUpdateCalls)

        // Once a pending completion report exists, rework requires non-empty remark
        complaintRepo.pendingReport = true
        viewModel.loadComplaint(complaintId = 10)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canMarkCompleted)

        viewModel.requestRework("")
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(0, complaintRepo.reworkCalls)

        viewModel.requestRework("Light still flickers; please re-test.")
        advanceUntilIdle()
        assertEquals(1, complaintRepo.reworkCalls)

        // Approve & mark Completed transitions to terminal status
        complaintRepo.pendingReport = true
        viewModel.loadComplaint(complaintId = 10)
        advanceUntilIdle()
        viewModel.approveAndMarkCompleted("Verified fixed")
        advanceUntilIdle()
        assertEquals(ComplaintStatus.COMPLETED, viewModel.uiState.value.complaint?.status)
        assertFalse(viewModel.uiState.value.canModifyWorkflow)

        // Terminal status blocks further assignment, closure, or rework
        val assignBefore = complaintRepo.assignCalls
        viewModel.assignTechnician(technicianId = 3)
        assertEquals(assignBefore, complaintRepo.assignCalls)
        assertEquals(AdminComplaintDetailViewModel.TERMINAL_IMMUTABLE_MESSAGE, viewModel.uiState.value.errorMessage)

        val statusBefore = complaintRepo.statusUpdateCalls
        viewModel.closeComplaint("Trying to close completed")
        assertEquals(statusBefore, complaintRepo.statusUpdateCalls)
        assertEquals(AdminComplaintDetailViewModel.TERMINAL_IMMUTABLE_MESSAGE, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun adminComplaintDetailViewModel_requiresMandatoryClosureRemarkAndSupportsDelete() = runTest {
        val complaintRepo = FakeAdminComplaintRepository()
        val userRepo = FakeAdminUserRepository()
        val viewModel = AdminComplaintDetailViewModel(complaintRepo, userRepo)

        viewModel.loadComplaint(complaintId = 10)
        advanceUntilIdle()

        viewModel.closeComplaint(" ")
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(0, complaintRepo.statusUpdateCalls)

        viewModel.closeComplaint("Duplicate of complaint #4")
        advanceUntilIdle()
        assertEquals(1, complaintRepo.statusUpdateCalls)
        assertEquals(ComplaintStatus.CLOSED, viewModel.uiState.value.complaint?.status)

        viewModel.deleteComplaint()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun adminUsersViewModel_managesReporterAndTechnicianAccountsWithoutAdminEscalation() = runTest {
        val userRepo = FakeAdminUserRepository()
        val viewModel = AdminUsersViewModel(userRepo)

        viewModel.loadUsers()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.users.size)

        // Attempting to create an ADMIN is blocked by validation
        viewModel.createUser("Rogue Admin", "rogue@umy.ac.id", "password123", UserRole.ADMIN)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.formErrorMessage)
        assertEquals(0, userRepo.createCalls)

        // Creating a TECHNICIAN succeeds
        viewModel.createUser("Siti Tech", "siti@umy.ac.id", "password123", UserRole.TECHNICIAN)
        advanceUntilIdle()
        assertEquals(1, userRepo.createCalls)
        assertNull(viewModel.uiState.value.formErrorMessage)
        assertEquals(1, viewModel.uiState.value.lastSavedNonce)

        // Role switch REPORTER -> TECHNICIAN succeeds, while promotion to ADMIN is blocked
        viewModel.updateUser(2, "Ahmad Reporter", "ahmad@umy.ac.id", UserRole.ADMIN)
        assertNotNull(viewModel.uiState.value.formErrorMessage)

        viewModel.updateUser(2, "Ahmad Technician", "ahmad@umy.ac.id", UserRole.TECHNICIAN)
        advanceUntilIdle()
        assertEquals(1, userRepo.updateCalls)

        // Disable active user revokes tokens and flips isActive to false
        val target = viewModel.uiState.value.users.first { it.id == 3 }
        viewModel.toggleUserActiveStatus(target)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.users.first { it.id == 3 }.isActive)

        // Soft delete removes user from active list
        val toDelete = viewModel.uiState.value.users.first { it.id == 3 }
        viewModel.softDeleteUser(toDelete)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.users.none { it.id == 3 })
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
        var assignCalls = 0
        var statusUpdateCalls = 0
        var reworkCalls = 0
        var pendingReport = false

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
        ): Resource<TechnicianAssignmentResult> {
            assignCalls++
            val reassigned = activeComplaint.assignment != null
            activeComplaint = activeComplaint.copy(
                status = ComplaintStatus.ASSIGNED_IN_PROGRESS,
                assignment = Assignment(
                    id = 1,
                    technicianId = technicianId,
                    technicianName = "Budi Technician",
                    technicianEmail = "budi@umy.ac.id",
                    assignedByAdminId = 1,
                    assignedAt = "2026-12-27 10:00:00"
                )
            )
            return Resource.Success(TechnicianAssignmentResult(activeComplaint, reassigned))
        }

        override suspend fun updateComplaintStatus(
            complaintId: Int,
            status: ComplaintStatus,
            remark: String?
        ): Resource<Complaint> {
            statusUpdateCalls++
            activeComplaint = activeComplaint.copy(
                status = status,
                adminClosureRemark = if (status == ComplaintStatus.CLOSED) remark else activeComplaint.adminClosureRemark
            )
            if (status == ComplaintStatus.COMPLETED) {
                pendingReport = false
            }
            return Resource.Success(activeComplaint)
        }

        override suspend fun requestRework(
            complaintId: Int,
            remark: String
        ): Resource<ReworkRequestResult> {
            reworkCalls++
            pendingReport = false
            val report = CompletionReport(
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
            )
            return Resource.Success(ReworkRequestResult(report, ComplaintStatus.ASSIGNED_IN_PROGRESS))
        }

        override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> =
            Resource.Success(activeComplaint)

        override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> =
            Resource.Success(emptyList())

        override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> {
            val list = if (pendingReport) {
                listOf(
                    CompletionReport(
                        id = 50,
                        complaintId = complaintId,
                        technicianId = 3,
                        technicianName = "Budi Technician",
                        photoUrl = "/api/v1/completion-reports/50/photo",
                        remark = "Replaced lamp ballast",
                        submittedAt = "2026-12-27 11:00:00",
                        reviewStatus = ReviewStatus.PENDING,
                        reviewRemark = null,
                        reviewedByAdminId = null,
                        reviewedByAdminName = null,
                        reviewedAt = null
                    )
                )
            } else {
                emptyList()
            }
            return Resource.Success(list)
        }

        override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
            Resource.Error("No photo")

        override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
            Resource.Success(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
    }

    private class FakeAdminUserRepository : UserRepository {
        var createCalls = 0
        var updateCalls = 0

        private val users = mutableListOf(
            User(2, "Ahmad Reporter", "ahmad@umy.ac.id", UserRole.REPORTER, isActive = true),
            User(3, "Budi Technician", "budi@umy.ac.id", UserRole.TECHNICIAN, isActive = true),
            User(4, "Inactive Tech", "inactive@umy.ac.id", UserRole.TECHNICIAN, isActive = false)
        )

        override suspend fun getUsers(
            search: String?,
            role: UserRole?,
            page: Int,
            perPage: Int
        ): Resource<List<User>> {
            val filtered = users.filter { user ->
                val matchesRole = role == null || user.role == role
                val matchesSearch = search.isNullOrBlank() ||
                    user.name.contains(search, ignoreCase = true) ||
                    user.email.contains(search, ignoreCase = true)
                matchesRole && matchesSearch
            }
            return Resource.Success(filtered)
        }

        override suspend fun getUser(userId: Int): Resource<User> =
            users.firstOrNull { it.id == userId }?.let { Resource.Success(it) }
                ?: Resource.Error("Not found")

        override suspend fun createUser(
            name: String,
            email: String,
            password: String,
            role: UserRole
        ): Resource<User> {
            createCalls++
            val created = User(users.maxOf { it.id } + 1, name, email, role, isActive = true)
            users.add(created)
            return Resource.Success(created)
        }

        override suspend fun updateUser(
            userId: Int,
            name: String?,
            email: String?,
            role: UserRole?
        ): Resource<User> {
            updateCalls++
            val idx = users.indexOfFirst { it.id == userId }
            if (idx == -1) return Resource.Error("Not found")
            val updated = users[idx].copy(
                name = name ?: users[idx].name,
                email = email ?: users[idx].email,
                role = role ?: users[idx].role
            )
            users[idx] = updated
            return Resource.Success(updated)
        }

        override suspend fun updateUserStatus(userId: Int, isActive: Boolean): Resource<User> {
            val idx = users.indexOfFirst { it.id == userId }
            if (idx == -1) return Resource.Error("Not found")
            val updated = users[idx].copy(isActive = isActive)
            users[idx] = updated
            return Resource.Success(updated)
        }

        override suspend fun softDeleteUser(userId: Int): Resource<SoftDeleteUserResult> {
            users.removeIf { it.id == userId }
            return Resource.Success(SoftDeleteUserResult(userId, "2026-12-27 12:00:00"))
        }
    }
}
