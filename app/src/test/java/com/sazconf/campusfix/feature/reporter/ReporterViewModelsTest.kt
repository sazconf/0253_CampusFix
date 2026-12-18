package com.sazconf.campusfix.feature.reporter

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.repository.CategoryRepositoryImpl
import com.sazconf.campusfix.domain.model.AdminDashboardSummary
import com.sazconf.campusfix.domain.model.Assignment
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintDraft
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
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ReporterViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleCategories = listOf(
        ComplaintCategory(1, "Electrical Problems", "Lights and outlets"),
        ComplaintCategory(2, "Plumbing & Water", "Leaking pipes and water supply"),
        ComplaintCategory(3, "Furniture & Fixtures", "Desks, chairs, doors")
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
    fun submitComplaintViewModel_blocksNewDraftOfflineBeforeFirstCategorySync() = runTest {
        val categoryRepo = FakeCategoryRepository(
            result = Resource.Error(CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE)
        )
        val complaintRepo = FakeComplaintRepository()
        val draftRepo = FakeDraftRepository()
        val photoStorage = NoOpPhotoStorage()

        val viewModel = SubmitComplaintViewModel(categoryRepo, complaintRepo, draftRepo, photoStorage)
        viewModel.initialize(userId = 1, draftId = null)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isNewDraftBlockedWithoutCategories)

        viewModel.onTitleChange("Broken Light")
        viewModel.onDescriptionChange("Light is completely out")
        viewModel.onLocationChange("Building A - Room 101")
        viewModel.saveAsDraft(userId = 1)
        advanceUntilIdle()

        assertEquals(0, draftRepo.createCalls)
        assertEquals(CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun submitComplaintViewModel_allowsOfflineDraftWhenCategoriesAreCached() = runTest {
        val categoryRepo = FakeCategoryRepository(
            result = Resource.Success(CategoryLoadResult(sampleCategories, isFromCache = true)),
            cached = sampleCategories
        )
        val complaintRepo = FakeComplaintRepository()
        val draftRepo = FakeDraftRepository()
        val photoStorage = NoOpPhotoStorage()

        val viewModel = SubmitComplaintViewModel(categoryRepo, complaintRepo, draftRepo, photoStorage)
        viewModel.initialize(userId = 5, draftId = null)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isNewDraftBlockedWithoutCategories)
        assertTrue(viewModel.uiState.value.isCategoriesFromCache)

        viewModel.onTitleChange("Broken Projector")
        viewModel.onCategorySelected(sampleCategories[0])
        viewModel.onDescriptionChange("Projector power indicator blinks red")
        viewModel.onLocationChange("Building D - Room 302")
        viewModel.saveAsDraft(userId = 5)
        advanceUntilIdle()

        assertEquals(1, draftRepo.createCalls)
        assertEquals(SubmitCompletedAction.DRAFT_SAVED, viewModel.uiState.value.completedAction)
    }

    @Test
    fun draftListViewModel_listsExistingDraftsOfflineEvenWithoutCachedCategories() = runTest {
        val existingDraft = ComplaintDraft(
            id = 42L,
            userId = 5,
            categoryId = 2,
            categoryName = "Plumbing & Water",
            title = "Leaking Pipe",
            description = "Corridor floor wet",
            location = "Building B - Floor 2",
            photoUri = null,
            createdAt = 1000L,
            updatedAt = 2000L
        )
        val draftRepo = FakeDraftRepository(initialDrafts = mutableListOf(existingDraft))
        val categoryRepo = FakeCategoryRepository(cached = emptyList())

        val viewModel = DraftListViewModel(draftRepo, categoryRepo)
        viewModel.loadDrafts(userId = 5)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.drafts.size)
        assertFalse(viewModel.uiState.value.hasCachedCategories)

        viewModel.onSearchQueryChange(userId = 5, query = "Plumbing")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.drafts.size)

        viewModel.submitDraft(userId = 5, draftId = 42L)
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.drafts.size)
        assertNotNull(viewModel.uiState.value.infoMessage)
    }

    @Test
    fun myComplaintsViewModel_passesCombinedAndFiltersToRepository() = runTest {
        val categoryRepo = FakeCategoryRepository(
            result = Resource.Success(CategoryLoadResult(sampleCategories, isFromCache = false))
        )
        val complaintRepo = FakeComplaintRepository()
        val viewModel = MyComplaintsViewModel(complaintRepo, categoryRepo)

        viewModel.loadInitial()
        advanceUntilIdle()

        viewModel.onSearchQueryChange("Light")
        viewModel.onStatusFilterSelected(ComplaintStatus.ASSIGNED_IN_PROGRESS)
        viewModel.onCategoryFilterSelected(1)
        advanceUntilIdle()

        assertEquals("Light", complaintRepo.lastSearch)
        assertEquals(ComplaintStatus.ASSIGNED_IN_PROGRESS, complaintRepo.lastStatus)
        assertEquals(1, complaintRepo.lastCategoryId)
        assertTrue(viewModel.uiState.value.hasActiveFilters)

        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals("", complaintRepo.lastSearch)
        assertNull(complaintRepo.lastStatus)
        assertNull(complaintRepo.lastCategoryId)
        assertFalse(viewModel.uiState.value.hasActiveFilters)
    }

    @Test
    fun reporterDashboardViewModel_loadsAllFiveStatusCountsAndLocalDrafts() = runTest {
        val complaintRepo = FakeComplaintRepository(
            dashboardSummary = ReporterDashboardSummary(
                counts = ReporterComplaintCounts(
                    total = 14,
                    underReview = 4,
                    assignedInProgress = 3,
                    completed = 5,
                    closed = 2
                ),
                recentComplaints = listOf(sampleComplaint(id = 1))
            )
        )
        val draftRepo = FakeDraftRepository(
            initialDrafts = mutableListOf(
                ComplaintDraft(1L, 9, 1, "Electrical Problems", "Draft 1", "Desc", "Room 1", null, 1L, 1L),
                ComplaintDraft(2L, 9, 2, "Plumbing & Water", "Draft 2", "Desc", "Room 2", null, 2L, 2L)
            )
        )
        val categoryRepo = FakeCategoryRepository(
            result = Resource.Success(CategoryLoadResult(sampleCategories, isFromCache = false))
        )
        val notificationRepo = FakeNotificationRepository(unread = 3)

        val viewModel = ReporterDashboardViewModel(complaintRepo, draftRepo, categoryRepo, notificationRepo)
        viewModel.loadDashboard(userId = 9)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(14, state.summary.counts.total)
        assertEquals(2, state.summary.counts.closed)
        assertEquals(2, state.draftCount)
        assertEquals(3, state.unreadNotificationsCount)
        assertEquals(1, state.summary.recentComplaints.size)
    }

    @Test
    fun complaintDetailViewModel_loadsComplaintHistoryReportsAndAuthenticatedPhotos() = runTest {
        val complaintRepo = FakeComplaintRepository()
        val viewModel = ComplaintDetailViewModel(complaintRepo)

        viewModel.loadComplaint(complaintId = 55)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.complaint)
        assertEquals(1, state.history.size)
        assertEquals(1, state.completionReports.size)
        assertNotNull(state.complaintPhotoBytes)
        assertNotNull(state.completionPhotoBytes[900])
    }

    @Test
    fun notificationsViewModel_loadsAndMarksNotificationAsRead() = runTest {
        val notificationRepo = FakeNotificationRepository(unread = 1)
        val viewModel = NotificationsViewModel(notificationRepo)

        viewModel.loadNotifications()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.unreadCount)
        assertFalse(viewModel.uiState.value.notifications.first().isRead)

        viewModel.markAsRead(notificationId = 501)
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.unreadCount)
        assertTrue(viewModel.uiState.value.notifications.first().isRead)
    }

    private fun sampleComplaint(id: Int) = Complaint(
        id = id,
        reporterId = 9,
        categoryId = 1,
        categoryName = "Electrical Problems",
        title = "Broken Classroom Light",
        description = "Light is not working",
        location = "Building A - Room 101",
        hasPhoto = true,
        photoUrl = "/api/v1/complaints/$id/photo",
        status = ComplaintStatus.ASSIGNED_IN_PROGRESS,
        assignment = Assignment(
            id = 12,
            technicianId = 3,
            technicianName = "Budi Technician",
            technicianEmail = "budi@umy.ac.id",
            assignedByAdminId = 1,
            assignedAt = "2026-12-01 10:00:00"
        ),
        createdAt = "2026-12-01 09:00:00",
        updatedAt = "2026-12-01 10:00:00"
    )

    private class FakeCategoryRepository(
        private val result: Resource<CategoryLoadResult> = Resource.Success(CategoryLoadResult(emptyList(), false)),
        private val cached: List<ComplaintCategory> = emptyList()
    ) : CategoryRepository {
        override suspend fun getCategories(forceRefresh: Boolean): Resource<CategoryLoadResult> = result
        override suspend fun getCachedCategories(): List<ComplaintCategory> = cached
    }

    private inner class FakeComplaintRepository(
        private val dashboardSummary: ReporterDashboardSummary = ReporterDashboardSummary()
    ) : ComplaintRepository {
        var lastSearch: String? = null
        var lastStatus: ComplaintStatus? = null
        var lastCategoryId: Int? = null

        override suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary> =
            Resource.Success(dashboardSummary)

        override suspend fun getAdminDashboard(): Resource<AdminDashboardSummary> =
            Resource.Success(AdminDashboardSummary())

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
            return Resource.Success(listOf(sampleComplaint(id = 1)))
        }

        override suspend fun submitComplaint(
            categoryId: Int,
            title: String,
            description: String,
            location: String,
            localPhotoPath: String?
        ): Resource<Complaint> = Resource.Success(sampleComplaint(id = 99))

        override suspend fun updateComplaint(
            complaintId: Int,
            categoryId: Int?,
            title: String?,
            description: String?,
            location: String?
        ): Resource<Complaint> = Resource.Success(sampleComplaint(id = complaintId))

        override suspend fun deleteComplaint(complaintId: Int): Resource<Unit> =
            Resource.Success(Unit)

        override suspend fun assignTechnician(
            complaintId: Int,
            technicianId: Int
        ): Resource<TechnicianAssignmentResult> =
            Resource.Success(TechnicianAssignmentResult(sampleComplaint(id = complaintId), false))

        override suspend fun updateComplaintStatus(
            complaintId: Int,
            status: ComplaintStatus,
            remark: String?
        ): Resource<Complaint> = Resource.Success(sampleComplaint(id = complaintId).copy(status = status))

        override suspend fun requestRework(
            complaintId: Int,
            remark: String
        ): Resource<ReworkRequestResult> = Resource.Error("Not stubbed")

        override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> =
            Resource.Success(sampleComplaint(id = complaintId))

        override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> =
            Resource.Success(
                listOf(
                    ComplaintStatusHistory(
                        id = 1,
                        complaintId = complaintId,
                        changedByUserId = 9,
                        changedByName = "Ahmad",
                        changedByRole = UserRole.REPORTER,
                        oldStatus = null,
                        newStatus = ComplaintStatus.UNDER_REVIEW,
                        remark = null,
                        createdAt = "2026-12-01 09:00:00"
                    )
                )
            )

        override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> =
            Resource.Success(
                listOf(
                    CompletionReport(
                        id = 900,
                        complaintId = complaintId,
                        technicianId = 3,
                        technicianName = "Budi Technician",
                        photoUrl = "/api/v1/completion-reports/900/photo",
                        remark = "Replaced light bulb",
                        submittedAt = "2026-12-01 12:00:00",
                        reviewStatus = ReviewStatus.PENDING,
                        reviewRemark = null,
                        reviewedByAdminId = null,
                        reviewedByAdminName = null,
                        reviewedAt = null
                    )
                )
            )

        override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
            Resource.Success(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))

        override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
            Resource.Success(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
    }

    private class FakeDraftRepository(
        private val initialDrafts: MutableList<ComplaintDraft> = mutableListOf()
    ) : DraftRepository {
        var createCalls = 0
        private var nextId = 100L

        override suspend fun getDrafts(userId: Int): List<ComplaintDraft> =
            initialDrafts.filter { it.userId == userId }

        override suspend fun searchDrafts(userId: Int, keyword: String): List<ComplaintDraft> =
            initialDrafts.filter {
                it.userId == userId && (
                    it.title.contains(keyword, ignoreCase = true) ||
                        (it.categoryName?.contains(keyword, ignoreCase = true) == true)
                    )
            }

        override suspend fun getDraftById(userId: Int, draftId: Long): ComplaintDraft? =
            initialDrafts.firstOrNull { it.userId == userId && it.id == draftId }

        override suspend fun createDraft(
            userId: Int,
            categoryId: Int,
            categoryName: String?,
            title: String,
            description: String,
            location: String,
            photoUri: String?
        ): Resource<ComplaintDraft> {
            createCalls++
            val draft = ComplaintDraft(
                id = nextId++,
                userId = userId,
                categoryId = categoryId,
                categoryName = categoryName,
                title = title,
                description = description,
                location = location,
                photoUri = photoUri,
                createdAt = 1L,
                updatedAt = 1L
            )
            initialDrafts.add(draft)
            return Resource.Success(draft)
        }

        override suspend fun updateDraft(
            userId: Int,
            draftId: Long,
            categoryId: Int,
            categoryName: String?,
            title: String,
            description: String,
            location: String,
            photoUri: String?
        ): Resource<ComplaintDraft> {
            val idx = initialDrafts.indexOfFirst { it.userId == userId && it.id == draftId }
            if (idx == -1) return Resource.Error("Not found")
            val updated = initialDrafts[idx].copy(
                categoryId = categoryId,
                categoryName = categoryName,
                title = title,
                description = description,
                location = location,
                photoUri = photoUri
            )
            initialDrafts[idx] = updated
            return Resource.Success(updated)
        }

        override suspend fun deleteDraft(userId: Int, draftId: Long): Resource<Unit> {
            initialDrafts.removeIf { it.userId == userId && it.id == draftId }
            return Resource.Success(Unit)
        }

        override suspend fun submitDraft(userId: Int, draftId: Long): Resource<Complaint> {
            val draft = initialDrafts.firstOrNull { it.userId == userId && it.id == draftId }
                ?: return Resource.Error("Draft not found")
            initialDrafts.removeIf { it.userId == userId && it.id == draftId }
            return Resource.Success(
                Complaint(
                    id = 777,
                    categoryId = draft.categoryId,
                    categoryName = draft.categoryName ?: "Category",
                    title = draft.title,
                    description = draft.description,
                    location = draft.location
                )
            )
        }
    }

    private class FakeNotificationRepository(
        private val unread: Int
    ) : NotificationRepository {
        private var item = NotificationItem(
            id = 501,
            userId = 9,
            complaintId = 1,
            title = "Complaint Status Updated",
            message = "Your complaint is now In Progress.",
            isRead = false,
            readAt = null,
            createdAt = "2026-12-01 11:00:00"
        )

        override suspend fun getNotifications(page: Int, perPage: Int): Resource<NotificationsPage> =
            Resource.Success(NotificationsPage(notifications = listOf(item), unreadCount = unread))

        override suspend fun markAsRead(notificationId: Int): Resource<NotificationItem> {
            item = item.copy(isRead = true, readAt = "2026-12-01 12:00:00")
            return Resource.Success(item)
        }
    }

    private class NoOpPhotoStorage : LocalPhotoStorage {
        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Success("/tmp/photo.jpg")

        override suspend fun deletePhoto(localPath: String?): Boolean = true
        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = true
    }
}
