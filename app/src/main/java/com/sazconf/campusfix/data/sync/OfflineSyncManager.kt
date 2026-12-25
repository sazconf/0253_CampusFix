package com.sazconf.campusfix.data.sync

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.core.network.ConnectivityMonitor
import com.sazconf.campusfix.data.local.DraftLocalDataSource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import com.sazconf.campusfix.domain.repository.DraftRepository

data class DraftBatchSyncResult(
    val totalDrafts: Int,
    val submittedCount: Int,
    val failedCount: Int,
    val skippedOffline: Boolean = false,
    val firstErrorMessage: String? = null
) {
    val allSucceeded: Boolean
        get() = !skippedOffline && failedCount == 0 && submittedCount == totalDrafts
}

/**
 * Coordinates CampusFix offline-first local storage synchronization:
 * - Connectivity-aware category cache synchronization (FR-015 / SRS 13.1)
 * - Failure-safe batch submission of per-user SQLite drafts (FR-017 / NFR-006 / OI-07)
 * - Automatic reclamation of orphaned app-private photo files
 */
class OfflineSyncManager(
    private val connectivityMonitor: ConnectivityMonitor,
    private val categoryRepository: CategoryRepository,
    private val draftRepository: DraftRepository,
    private val draftLocalDataSource: DraftLocalDataSource,
    private val localPhotoStorage: LocalPhotoStorage
) {

    suspend fun syncCategoriesIfOnline(forceRefresh: Boolean = true): Resource<CategoryLoadResult> {
        return if (connectivityMonitor.isCurrentlyOnline()) {
            categoryRepository.getCategories(forceRefresh = forceRefresh)
        } else {
            categoryRepository.getCategories(forceRefresh = false)
        }
    }

    suspend fun syncAllDraftsForUser(userId: Int): DraftBatchSyncResult {
        val drafts = draftRepository.getDrafts(userId)
        if (drafts.isEmpty()) {
            return DraftBatchSyncResult(
                totalDrafts = 0,
                submittedCount = 0,
                failedCount = 0
            )
        }

        if (!connectivityMonitor.isCurrentlyOnline()) {
            return DraftBatchSyncResult(
                totalDrafts = drafts.size,
                submittedCount = 0,
                failedCount = drafts.size,
                skippedOffline = true,
                firstErrorMessage = OFFLINE_SYNC_REQUIRED_MESSAGE
            )
        }

        var submittedCount = 0
        var failedCount = 0
        var firstError: String? = null

        for (draft in drafts) {
            when (val result = draftRepository.submitDraft(userId, draft.id)) {
                is Resource.Success -> submittedCount += 1
                is Resource.Error -> {
                    failedCount += 1
                    if (firstError == null) {
                        firstError = result.message
                    }
                }
                is Resource.Loading -> Unit
            }
        }

        return DraftBatchSyncResult(
            totalDrafts = drafts.size,
            submittedCount = submittedCount,
            failedCount = failedCount,
            skippedOffline = false,
            firstErrorMessage = firstError
        )
    }

    suspend fun cleanupOrphanedLocalPhotos(
        minAgeMillis: Long = LocalPhotoStorage.DEFAULT_ORPHAN_MIN_AGE_MS
    ): Int {
        val referenced = draftLocalDataSource.getAllReferencedPhotoPaths()
        return localPhotoStorage.cleanupOrphanedPhotos(
            referencedPaths = referenced,
            minAgeMillis = minAgeMillis
        )
    }

    companion object {
        const val OFFLINE_SYNC_REQUIRED_MESSAGE =
            "You are currently offline. Your drafts and attached photos remain safely stored until you reconnect."
    }
}
