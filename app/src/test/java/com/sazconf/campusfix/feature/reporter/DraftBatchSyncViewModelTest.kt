package com.sazconf.campusfix.feature.reporter

import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.core.network.ConnectivityMonitor
import com.sazconf.campusfix.data.local.DraftLocalDataSource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.sync.OfflineSyncManager
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintDraft
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.DraftRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
class DraftBatchSyncViewModelTest {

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
    fun syncAllDrafts_submitsAllWhenOnlineAndInvokesCompletionCallback() = runTest {
        val connectivity = ToggleConnectivityMonitor(online = true)
        val draftRepo = MutableDraftRepo(
            mutableListOf(sampleDraft(1L), sampleDraft(2L))
        )
        val categoryRepo = SimpleCategoryRepo()
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = categoryRepo,
            draftRepository = draftRepo,
            draftLocalDataSource = EmptyDraftLocalSource(),
            localPhotoStorage = NoOpPhotoStorage()
        )
        val viewModel = DraftListViewModel(draftRepo, categoryRepo, syncManager)

        viewModel.loadDrafts(userId = 7)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.drafts.size)

        var completed = false
        viewModel.syncAllDrafts(userId = 7) { completed = true }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(completed)
        assertFalse(state.isSyncingAll)
        assertTrue(state.drafts.isEmpty())
        assertNull(state.errorMessage)
        assertNotNull(state.infoMessage)
        assertTrue(state.infoMessage!!.contains("2"))
    }

    @Test
    fun syncAllDrafts_reportsPartialFailureAndPreservesFailedDrafts() = runTest {
        val connectivity = ToggleConnectivityMonitor(online = true)
        val draftRepo = MutableDraftRepo(
            mutableListOf(sampleDraft(1L), sampleDraft(2L)),
            failingIds = setOf(2L)
        )
        val categoryRepo = SimpleCategoryRepo()
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = categoryRepo,
            draftRepository = draftRepo,
            draftLocalDataSource = EmptyDraftLocalSource(),
            localPhotoStorage = NoOpPhotoStorage()
        )
        val viewModel = DraftListViewModel(draftRepo, categoryRepo, syncManager)

        viewModel.syncAllDrafts(userId = 7)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf(2L), state.drafts.map { it.id })
        assertNotNull(state.infoMessage)
        assertNotNull(state.errorMessage)
        assertTrue(state.errorMessage!!.contains("1"))
    }

    @Test
    fun syncAllDrafts_surfacesOfflineErrorWithoutSubmitting() = runTest {
        val connectivity = ToggleConnectivityMonitor(online = false)
        val draftRepo = MutableDraftRepo(mutableListOf(sampleDraft(1L)))
        val categoryRepo = SimpleCategoryRepo()
        val syncManager = OfflineSyncManager(
            connectivityMonitor = connectivity,
            categoryRepository = categoryRepo,
            draftRepository = draftRepo,
            draftLocalDataSource = EmptyDraftLocalSource(),
            localPhotoStorage = NoOpPhotoStorage()
        )
        val viewModel = DraftListViewModel(draftRepo, categoryRepo, syncManager)

        viewModel.syncAllDrafts(userId = 7)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.drafts.size)
        assertEquals(OfflineSyncManager.OFFLINE_SYNC_REQUIRED_MESSAGE, state.errorMessage)
    }

    private fun sampleDraft(id: Long) = ComplaintDraft(
        id = id,
        userId = 7,
        categoryId = 1,
        categoryName = "Electrical Problems",
        title = "Draft #$id",
        description = "Fixture needs repair",
        location = "Building A",
        photoUri = null,
        createdAt = 100L,
        updatedAt = 100L
    )

    private class ToggleConnectivityMonitor(online: Boolean) : ConnectivityMonitor {
        private val flow = MutableStateFlow(online)
        override val isOnline: StateFlow<Boolean> = flow
        override fun isCurrentlyOnline(): Boolean = flow.value
    }

    private class SimpleCategoryRepo : CategoryRepository {
        override suspend fun getCategories(forceRefresh: Boolean): Resource<CategoryLoadResult> =
            Resource.Success(
                CategoryLoadResult(
                    categories = listOf(ComplaintCategory(1, "Electrical Problems", "Lights")),
                    isFromCache = true
                )
            )

        override suspend fun getCachedCategories(): List<ComplaintCategory> =
            listOf(ComplaintCategory(1, "Electrical Problems", "Lights"))
    }

    private class MutableDraftRepo(
        private val items: MutableList<ComplaintDraft>,
        private val failingIds: Set<Long> = emptySet()
    ) : DraftRepository {
        override suspend fun getDrafts(userId: Int): List<ComplaintDraft> =
            items.filter { it.userId == userId }

        override suspend fun searchDrafts(userId: Int, keyword: String): List<ComplaintDraft> =
            getDrafts(userId)

        override suspend fun getDraftById(userId: Int, draftId: Long): ComplaintDraft? =
            items.firstOrNull { it.userId == userId && it.id == draftId }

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

        override suspend fun deleteDraft(userId: Int, draftId: Long): Resource<Unit> =
            Resource.Success(Unit)

        override suspend fun submitDraft(userId: Int, draftId: Long): Resource<Complaint> {
            if (draftId in failingIds) return Resource.Error("Network error")
            val match = items.firstOrNull { it.id == draftId && it.userId == userId }
                ?: return Resource.Error("Missing")
            items.remove(match)
            return Resource.Success(
                Complaint(
                    id = draftId.toInt() + 50,
                    categoryId = match.categoryId,
                    categoryName = match.categoryName.orEmpty(),
                    title = match.title,
                    description = match.description,
                    location = match.location,
                    status = ComplaintStatus.UNDER_REVIEW
                )
            )
        }
    }

    private class EmptyDraftLocalSource : DraftLocalDataSource {
        override suspend fun insert(draft: ComplaintDraft): ComplaintDraft = draft
        override suspend fun getAllByUser(userId: Int): List<ComplaintDraft> = emptyList()
        override suspend fun searchByUser(userId: Int, keyword: String): List<ComplaintDraft> = emptyList()
        override suspend fun getByIdForUser(userId: Int, draftId: Long): ComplaintDraft? = null
        override suspend fun updateForUser(draft: ComplaintDraft): Boolean = false
        override suspend fun deleteForUser(userId: Int, draftId: Long): Boolean = false
    }

    private class NoOpPhotoStorage : LocalPhotoStorage {
        override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> = Resource.Error("Unused")
        override suspend fun deletePhoto(localPath: String?): Boolean = false
        override fun resolveExistingFile(localPath: String?): File? = null
        override fun isManagedPath(localPath: String?): Boolean = false
    }
}
