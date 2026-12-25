package com.sazconf.campusfix.feature.technician

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.Assignment
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.NotificationItem
import com.sazconf.campusfix.domain.model.NotificationsPage
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.model.ReviewStatus
import com.sazconf.campusfix.domain.model.ReworkRequestResult
import com.sazconf.campusfix.domain.model.TechnicianAssignmentResult
import com.sazconf.campusfix.domain.model.TechnicianDashboardSummary
import com.sazconf.campusfix.domain.model.TechnicianTaskCounts
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.NotificationRepository
import com.sazconf.campusfix.domain.repository.TechnicianRepository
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
class TechnicianViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun technicianDashboardViewModel_loadsSummaryCountsAndUnreadAlerts() = runTest {
        val techRepo = FakeTechnicianRepository()
        val notifRepo = FakeNotificationRepository(unread = 3)

        val viewModel = TechnicianDashboardViewModel(techRepo, notifRepo)
        viewModel.loadDashboard()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.summary.counts.activeAssignedTasks)
        assertEquals(5, state.summary.counts.completedTasks)
        assertEquals(1, state.summary.counts.reworkRequested)
        assertEquals(1, state.summary.recentTasks.size)
        assertEquals(3, state.unreadNotificationsCount)
        assertNull(state.errorMessage)
    }

    @Test
    fun technicianTasksViewModel_searchesAndClearsKeywordOnly() = runTest {
        val techRepo = FakeTechnicianRepository()
        val viewModel = TechnicianTasksViewModel(techRepo)

        viewModel.loadTasks()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.tasks.size)
        assertFalse(viewModel.uiState.value.hasActiveSearch)

        viewModel.onSearchQueryChange("Light")
        assertTrue(viewModel.uiState.value.hasActiveSearch)
        viewModel.applySearch()
        advanceUntilIdle()
        assertEquals("Light", techRepo.lastSearch)
        assertEquals(1, viewModel.uiState.value.tasks.size)

        viewModel.clearSearch()
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals("", techRepo.lastSearch)
        assertEquals(2, viewModel.uiState.value.tasks.size)
    }

    @Test
    fun technicianTaskDetailViewModel_loadsPhotosHistoryAndReworkHighlight() = runTest {
        val complaintRepo = FakeTechnicianComplaintRepository(
            reports = listOf(
                CompletionReport(
                    id = 31,
                    complaintId = 14,
                    technicianId = 4,
                    technicianName = "Budi Tech",
                    photoUrl = "/api/v1/completion-reports/31/photo",
                    remark = "Replaced tube light",
                    submittedAt = "2026-12-26 10:00:00",
                    reviewStatus = ReviewStatus.REWORK_REQUESTED,
                    reviewRemark = "Still flickers on startup; check starter.",
                    reviewedByAdminId = 1,
                    reviewedByAdminName = "Campus Admin",
                    reviewedAt = "2026-12-26 11:00:00"
                )
            )
        )
        val viewModel = TechnicianTaskDetailViewModel(complaintRepo)

        viewModel.loadTask(14)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.complaint)
        assertTrue(state.canSubmitCompletionReport)
        assertFalse(state.hasPendingReport)
        assertEquals(31, state.latestReworkReport?.id)
        assertEquals("Still flickers on startup; check starter.", state.latestReworkReport?.reviewRemark)
        assertNotNull(state.complaintPhotoBytes)
        assertTrue(31 in state.completionPhotoBytes)
        assertEquals(1, state.history.size)

        // When a newer PENDING report exists, rework highlight is cleared
        complaintRepo.reports = complaintRepo.reports + CompletionReport(
            id = 32,
            complaintId = 14,
            technicianId = 4,
            technicianName = "Budi Tech",
            photoUrl = "/api/v1/completion-reports/32/photo",
            remark = "Replaced starter and re-tested.",
            submittedAt = "2026-12-27 09:00:00",
            reviewStatus = ReviewStatus.PENDING,
            reviewRemark = null,
            reviewedByAdminId = null,
            reviewedByAdminName = null,
            reviewedAt = null
        )
        viewModel.loadTask(14)
        advanceUntilIdle()

        val updatedState = viewModel.uiState.value
        assertTrue(updatedState.hasPendingReport)
        assertNull(updatedState.latestReworkReport)
        assertEquals(2, updatedState.completionReports.size)
    }

    @Test
    fun submitCompletionReportViewModel_enforcesValidationAndCleansUpTempPhotoOnSuccess() = runTest {
        val techRepo = FakeTechnicianRepository()
        val photoStorage = RecordingPhotoStorage()
        val viewModel = SubmitCompletionReportViewModel(techRepo, photoStorage)

        viewModel.initialize(complaintId = 14, complaintTitle = "Broken Classroom Light")

        // Empty submission flags both mandatory photo and remark
        viewModel.submitReport()
        assertNotNull(viewModel.uiState.value.photoError)
        assertNotNull(viewModel.uiState.value.remarkError)
        assertEquals(0, techRepo.submitCallCount)

        // Attach local completion photo and enter remark
        viewModel.attachLocalPhotoPath("/tmp/tech_proof_1.jpg")
        advanceUntilIdle()
        assertEquals("/tmp/tech_proof_1.jpg", viewModel.uiState.value.photoPath)
        assertNull(viewModel.uiState.value.photoError)

        viewModel.onRemarkChange("Replaced ballast and tested classroom lights.")

        // Failed API submission keeps temp photo intact and surfaces error
        techRepo.shouldFailSubmit = true
        viewModel.submitReport()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.submittedReport)
        assertEquals("/tmp/tech_proof_1.jpg", viewModel.uiState.value.photoPath)
        assertTrue(photoStorage.deletedPaths.isEmpty())

        // Successful API submission clears local temp photo and sets submittedReport
        techRepo.shouldFailSubmit = false
        viewModel.submitReport()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.submittedReport)
        assertNull(viewModel.uiState.value.photoPath)
        assertTrue("/tmp/tech_proof_1.jpg" in photoStorage.deletedPaths)

        viewModel.consumeSubmission()
        assertNull(viewModel.uiState.value.submittedReport)
    }

    @Test
    fun submitCompletionReportViewModel_replaceRemoveAndDiscardDeleteTempPhotos() = runTest {
        val techRepo = FakeTechnicianRepository()
        val photoStorage = RecordingPhotoStorage()
        val viewModel = SubmitCompletionReportViewModel(techRepo, photoStorage)

        viewModel.attachLocalPhotoPath("/tmp/tech_proof_1.jpg")
        advanceUntilIdle()
        // Replacing photo cleans up the previous photo file
        viewModel.attachLocalPhotoPath("/tmp/tech_proof_2.jpg")
        advanceUntilIdle()
        assertEquals("/tmp/tech_proof_2.jpg", viewModel.uiState.value.photoPath)
        assertTrue("/tmp/tech_proof_1.jpg" in photoStorage.deletedPaths)

        // Explicit removal deletes the current photo file
        viewModel.removePhoto()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.photoPath)
        assertTrue("/tmp/tech_proof_2.jpg" in photoStorage.deletedPaths)

        // Cancel/discard cleans up any remaining unsaved photo
        viewModel.attachLocalPhotoPath("/tmp/tech_proof_3.jpg")
        advanceUntilIdle()
        viewModel.discardUnsavedPhoto()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.photoPath)
        assertTrue("/tmp/tech_proof_3.jpg" in photoStorage.deletedPaths)
    }

    private class RecordingPhotoStorage : LocalPhotoStorage {
        val deletedPaths = mutableListOf<String>()

        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Success("/tmp/tech_proof_uri.jpg")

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

    private class FakeTechnicianRepository : TechnicianRepository {
        var lastSearch: String? = null
        var shouldFailSubmit: Boolean = false
        var submitCallCount: Int = 0

        private val allTasks = listOf(
            Complaint(
                id = 14,
                categoryId = 1,
                categoryName = "Electrical Problems",
                title = "Broken Classroom Light",
                description = "Light does not turn on",
                location = "Building A - Room 101",
                hasPhoto = true,
                status = ComplaintStatus.ASSIGNED_IN_PROGRESS
            ),
            Complaint(
                id = 15,
                categoryId = 2,
                categoryName = "Plumbing & Water",
                title = "Leaking Sink Faucet",
                description = "Water dripping continuously",
                location = "Building B - Floor 2",
                hasPhoto = false,
                status = ComplaintStatus.ASSIGNED_IN_PROGRESS
            )
        )

        override suspend fun getTechnicianDashboard(): Resource<TechnicianDashboardSummary> =
            Resource.Success(
                TechnicianDashboardSummary(
                    counts = TechnicianTaskCounts(
                        activeAssignedTasks = 2,
                        completedTasks = 5,
                        closedTasks = 1,
                        totalReportsSubmitted = 7,
                        pendingReports = 1,
                        approvedReports = 5,
                        reworkRequested = 1
                    ),
                    recentTasks = listOf(allTasks.first())
                )
            )

        override suspend fun getAssignedTasks(
            search: String?,
            page: Int,
            perPage: Int
        ): Resource<List<Complaint>> {
            lastSearch = search
            val needle = search?.trim().orEmpty()
            val filtered = if (needle.isEmpty()) {
                allTasks
            } else {
                allTasks.filter {
                    it.title.contains(needle, ignoreCase = true) ||
                        it.location.contains(needle, ignoreCase = true)
                }
            }
            return Resource.Success(filtered)
        }

        override suspend fun submitCompletionReport(
            complaintId: Int,
            remark: String,
            localPhotoPath: String
        ): Resource<CompletionReport> {
            submitCallCount += 1
            if (shouldFailSubmit) {
                return Resource.Error("Network error while uploading completion proof.")
            }
            return Resource.Success(
                CompletionReport(
                    id = 88,
                    complaintId = complaintId,
                    technicianId = 4,
                    technicianName = "Budi Tech",
                    photoUrl = "/api/v1/completion-reports/88/photo",
                    remark = remark,
                    submittedAt = "2026-12-27 15:00:00",
                    reviewStatus = ReviewStatus.PENDING,
                    reviewRemark = null,
                    reviewedByAdminId = null,
                    reviewedByAdminName = null,
                    reviewedAt = null
                )
            )
        }
    }

    private class FakeTechnicianComplaintRepository(
        var reports: List<CompletionReport>
    ) : ComplaintRepository {
        override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> =
            Resource.Success(
                Complaint(
                    id = complaintId,
                    reporterId = 2,
                    reporterName = "Ahmad Student",
                    categoryId = 1,
                    categoryName = "Electrical Problems",
                    title = "Broken Classroom Light",
                    description = "Light does not turn on",
                    location = "Building A - Room 101",
                    hasPhoto = true,
                    status = ComplaintStatus.ASSIGNED_IN_PROGRESS,
                    assignment = Assignment(
                        id = 5,
                        technicianId = 4,
                        technicianName = "Budi Tech",
                        technicianEmail = "budi@umy.ac.id",
                        assignedByAdminId = 1,
                        assignedAt = "2026-12-26 08:00:00"
                    ),
                    completionReports = reports
                )
            )

        override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> =
            Resource.Success(
                listOf(
                    ComplaintStatusHistory(
                        id = 1,
                        complaintId = complaintId,
                        changedByUserId = 1,
                        changedByName = "Campus Admin",
                        changedByRole = UserRole.ADMIN,
                        oldStatus = ComplaintStatus.UNDER_REVIEW,
                        newStatus = ComplaintStatus.ASSIGNED_IN_PROGRESS,
                        remark = "Assigned to Budi Tech",
                        createdAt = "2026-12-26 08:00:00"
                    )
                )
            )

        override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> =
            Resource.Success(reports)

        override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
            Resource.Success(byteArrayOf(1, 2, 3))

        override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
            Resource.Success(byteArrayOf(4, 5, 6))

        override suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary> = Resource.Error("Unused")
        override suspend fun getAdminDashboard(): Resource<AdminDashboardSummary> = Resource.Error("Unused")
        override suspend fun getComplaints(search: String?, status: ComplaintStatus?, categoryId: Int?, page: Int, perPage: Int): Resource<List<Complaint>> = Resource.Success(emptyList())
        override suspend fun submitComplaint(categoryId: Int, title: String, description: String, location: String, localPhotoPath: String?): Resource<Complaint> = Resource.Error("Unused")
        override suspend fun updateComplaint(complaintId: Int, categoryId: Int?, title: String?, description: String?, location: String?): Resource<Complaint> = Resource.Error("Unused")
        override suspend fun deleteComplaint(complaintId: Int): Resource<Unit> = Resource.Error("Unused")
        override suspend fun assignTechnician(complaintId: Int, technicianId: Int): Resource<TechnicianAssignmentResult> = Resource.Error("Unused")
        override suspend fun updateComplaintStatus(complaintId: Int, status: ComplaintStatus, remark: String?): Resource<Complaint> = Resource.Error("Unused")
        override suspend fun requestRework(complaintId: Int, remark: String): Resource<ReworkRequestResult> = Resource.Error("Unused")
    }

    private class FakeNotificationRepository(private val unread: Int) : NotificationRepository {
        override suspend fun getNotifications(page: Int, perPage: Int): Resource<NotificationsPage> =
            Resource.Success(
                NotificationsPage(
                    notifications = emptyList(),
                    unreadCount = unread
                )
            )

        override suspend fun markAsRead(notificationId: Int): Resource<NotificationItem> =
            Resource.Error("Unused")
    }
}
