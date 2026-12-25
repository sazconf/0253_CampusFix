package com.sazconf.campusfix.data.sync

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.core.network.ConnectivityMonitor
import com.sazconf.campusfix.data.local.DraftLocalDataSource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintDraft
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineSyncManagerTest {

    @Test
    fun syncCategoriesIfOnline_usesCacheWhenOfflineAndForcesRefreshWhenOnline() = runTest {
        val connectivity = FakeConnectivityMonitor(online = false)
        val categoryRepo = RecordingCategoryRepository()
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = categoryRepo,
            draftRepository = FakeDraftRepository(),
            draftLocalDataSource = FakeDraftLocalDataSource(),
            localPhotoStorage = RecordingPhotoStorage()
        )

        val offlineResult = syncManager.syncCategoriesIfOnline(forceRefresh = true)
        assertTrue(offlineResult is Resource.Success)
        assertEquals(false, categoryRepo.lastForceRefresh)

        connectivity.setOnline(true)
        val onlineResult = syncManager.syncCategoriesIfOnline(forceRefresh = true)
        assertTrue(onlineResult is Resource.Success)
        assertEquals(true, categoryRepo.lastForceRefresh)
    }

    @Test
    fun syncAllDraftsForUser_skipsSubmissionWhenOfflineAndPreservesDrafts() = runTest {
        val connectivity = FakeConnectivityMonitor(online = false)
        val draftRepo = FakeDraftRepository(
            drafts = mutableListOf(sampleDraft(id = 1L, userId = 10), sampleDraft(id = 2L, userId = 10))
        )
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = RecordingCategoryRepository(),
            draftRepository = draftRepo,
            draftLocalDataSource = FakeDraftLocalDataSource(),
            localPhotoStorage = RecordingPhotoStorage()
        )

        val result = syncManager.syncAllDraftsForUser(userId = 10)
        assertTrue(result.skippedOffline)
        assertEquals(2, result.totalDrafts)
        assertEquals(0, result.submittedCount)
        assertEquals(2, result.failedCount)
        assertEquals(OfflineSyncManager.OFFLINE_SYNC_REQUIRED_MESSAGE, result.firstErrorMessage)
        assertEquals(0, draftRepo.submittedIds.size)
        assertEquals(2, draftRepo.getDrafts(10).size)
    }

    @Test
    fun syncAllDraftsForUser_submitsSequentiallyAndPreservesFailedDrafts() = runTest {
        val connectivity = FakeConnectivityMonitor(online = true)
        val draftRepo = FakeDraftRepository(
            drafts = mutableListOf(
                sampleDraft(id = 1L, userId = 10),
                sampleDraft(id = 2L, userId = 10),
                sampleDraft(id = 3L, userId = 10)
            ),
            failingDraftIds = setOf(2L)
        )
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = RecordingCategoryRepository(),
            draftRepository = draftRepo,
            draftLocalDataSource = FakeDraftLocalDataSource(),
            localPhotoStorage = RecordingPhotoStorage()
        )

        val result = syncManager.syncAllDraftsForUser(userId = 10)
        assertFalse(result.skippedOffline)
        assertFalse(result.allSucceeded)
        assertEquals(3, result.totalDrafts)
        assertEquals(2, result.submittedCount)
        assertEquals(1, result.failedCount)
        assertEquals(listOf(2L), draftRepo.getDrafts(10).map { it.id })

        // Re-running once the failing draft succeeds clears remaining queue
        draftRepo.failingDraftIds = emptySet()
        val retryResult = syncManager.syncAllDraftsForUser(userId = 10)
        assertTrue(retryResult.allSucceeded)
        assertEquals(1, retryResult.submittedCount)
        assertTrue(draftRepo.getDrafts(10).isEmpty())
    }

    @Test
    fun cleanupOrphanedLocalPhotos_passesReferencedDraftPathsToPhotoStorage() = runTest {
        val photoStorage = RecordingPhotoStorage(cleanupReturnCount = 3)
        val draftLocal = FakeDraftLocalDataSource(
            referencedPaths = setOf("/app/draft_photos/keep_1.jpg", "/app/draft_photos/keep_2.png")
        )
        val syncManager = OfflineSyncManager(
            connectivityMonitor = FakeConnectivityMonitor(online = true),
            categoryRepository = RecordingCategoryRepository(),
            draftRepository = FakeDraftRepository(),
            draftLocalDataSource = draftLocal,
            localPhotoStorage = photoStorage
        )

        val deleted = syncManager.cleanupOrphanedLocalPhotos(minAgeMillis = 0L)
        assertEquals(3, deleted)
        assertEquals(
            setOf("/app/draft_photos/keep_1.jpg", "/app/draft_photos/keep_2.png"),
            photoStorage.lastCleanupReferencedPaths
        )
        assertEquals(0L, photoStorage.lastCleanupMinAgeMillis)
    }

    private fun sampleDraft(id: Long, userId: Int) = ComplaintDraft(
        id = id,
        userId = userId,
        categoryId = 1,
        categoryName = "Electrical Problems",
        title = "Draft #$id",
        description = "Broken fixture",
        location = "Building A - Room 10$id",
        photoUri = "/app/draft_photos/d_$id.jpg",
        createdAt = 1000L,
        updatedAt = 1000L
    )

    private class FakeConnectivityMonitor(online: Boolean) : ConnectivityMonitor {
        private val state = MutableStateFlow(online)
        override val isOnline: StateFlow<Boolean> = state
        override fun isCurrentlyOnline(): Boolean = state.value
        fun setOnline(online: Boolean) {
            state.value = online
        }
    }

    private class RecordingCategoryRepository : CategoryRepository {
        var lastForceRefresh: Boolean? = null

        override suspend fun getCategories(forceRefresh: Boolean): Resource<CategoryLoadResult> {
            lastForceRefresh = forceRefresh
            return Resource.Success(
                CategoryLoadResult(
                    categories = listOf(ComplaintCategory(1, "Electrical Problems", "Lights")),
                    isFromCache = !forceRefresh
                )
            )
        }

        override suspend fun getCachedCategories(): List<ComplaintCategory> =
            listOf(ComplaintCategory(1, "Electrical Problems", "Lights"))
    }

    private class FakeDraftRepository(
        private val drafts: MutableList<ComplaintDraft> = mutableListOf(),
        var failingDraftIds: Set<Long> = emptySet()
    ) : DraftRepository {
        val submittedIds = mutableListOf<Long>()

        override suspend fun getDrafts(userId: Int): List<ComplaintDraft> =
            drafts.filter { it.userId == userId }

        override suspend fun searchDrafts(userId: Int, keyword: String): List<ComplaintDraft> =
            getDrafts(userId)

        override suspend fun getDraftById(userId: Int, draftId: Long): ComplaintDraft? =
            drafts.firstOrNull { it.userId == userId && it.id == draftId }

        override suspend fun createDraft(
            userId: Int,
            categoryId: Int,
            categoryName: String?,
            title: String,
            description: String,
            location: String,
            photoUri: String?
        ): Resource<ComplaintDraft> = Resource.Error("Unused")

        override suspend fun updateDraft(
            userId: Int,
            draftId: Long,
            categoryId: Int,
            categoryName: String?,
            title: String,
            description: String,
            location: String,
            photoUri: String?
        ): Resource<ComplaintDraft> = Resource.Error("Unused")

        override suspend fun deleteDraft(userId: Int, draftId: Long): Resource<Unit> {
            drafts.removeIf { it.userId == userId && it.id == draftId }
            return Resource.Success(Unit)
        }

        override suspend fun submitDraft(userId: Int, draftId: Long): Resource<Complaint> {
            submittedIds.add(draftId)
            if (draftId in failingDraftIds) {
                return Resource.Error("Server timeout while submitting draft #$draftId")
            }
            val draft = drafts.firstOrNull { it.userId == userId && it.id == draftId }
                ?: return Resource.Error("Not found")
            drafts.removeIf { it.id == draftId && it.userId == userId }
            return Resource.Success(
                Complaint(
                    id = draftId.toInt() + 100,
                    categoryId = draft.categoryId,
                    categoryName = draft.categoryName.orEmpty(),
                    title = draft.title,
                    description = draft.description,
                    location = draft.location,
                    status = ComplaintStatus.UNDER_REVIEW
                )
            )
        }
    }

    private class FakeDraftLocalDataSource(
        private val referencedPaths: Set<String> = emptySet()
    ) : DraftLocalDataSource {
        override suspend fun insert(draft: ComplaintDraft): ComplaintDraft = draft
        override suspend fun getAllByUser(userId: Int): List<ComplaintDraft> = emptyList()
        override suspend fun searchByUser(userId: Int, keyword: String): List<ComplaintDraft> = emptyList()
        override suspend fun getByIdForUser(userId: Int, draftId: Long): ComplaintDraft? = null
        override suspend fun updateForUser(draft: ComplaintDraft): Boolean = false
        override suspend fun deleteForUser(userId: Int, draftId: Long): Boolean = false
        override suspend fun getAllReferencedPhotoPaths(): Set<String> = referencedPaths
    }

    private class RecordingPhotoStorage(
        private val cleanupReturnCount: Int = 0
    ) : LocalPhotoStorage {
        var lastCleanupReferencedPaths: Set<String> = emptySet()
        var lastCleanupMinAgeMillis: Long = -1L

        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> =
            Resource.Error("Unused")

        override suspend fun deletePhoto(localPath: String?): Boolean = false
        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = false

        override suspend fun cleanupOrphanedPhotos(
            referencedPaths: Set<String>,
            minAgeMillis: Long
        ): Int {
            lastCleanupReferencedPaths = referencedPaths
            lastCleanupMinAgeMillis = minAgeMillis
            return cleanupReturnCount
        }
    }
}
