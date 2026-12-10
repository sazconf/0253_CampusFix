package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.CategoryLocalDataSource
import com.sazconf.campusfix.data.local.DraftLocalDataSource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintDraft
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import com.sazconf.campusfix.domain.repository.DraftRepository

/**
 * Manages per-user local SQLite ComplaintDraft CRUDS, app-private photo lifecycle,
 * and reliable draft-to-remote submission (FR-016, FR-017, NFR-006, OI-07).
 */
class DraftRepositoryImpl(
    private val draftLocalDataSource: DraftLocalDataSource,
    private val categoryLocalDataSource: CategoryLocalDataSource,
    private val complaintRepository: ComplaintRepository,
    private val localPhotoStorage: LocalPhotoStorage,
    private val clock: () -> Long = System::currentTimeMillis
) : DraftRepository {

    override suspend fun getDrafts(userId: Int): List<ComplaintDraft> {
        return draftLocalDataSource.getAllByUser(userId)
    }

    override suspend fun searchDrafts(userId: Int, keyword: String): List<ComplaintDraft> {
        return draftLocalDataSource.searchByUser(userId, keyword)
    }

    override suspend fun getDraftById(userId: Int, draftId: Long): ComplaintDraft? {
        return draftLocalDataSource.getByIdForUser(userId, draftId)
    }

    override suspend fun createDraft(
        userId: Int,
        categoryId: Int,
        categoryName: String?,
        title: String,
        description: String,
        location: String,
        photoUri: String?
    ): Resource<ComplaintDraft> {
        return try {
            val resolvedCategoryName = categoryName?.takeIf { it.isNotBlank() }
                ?: categoryLocalDataSource.getCategoryById(categoryId)?.name
            val now = clock()
            val inserted = draftLocalDataSource.insert(
                ComplaintDraft(
                    userId = userId,
                    categoryId = categoryId,
                    categoryName = resolvedCategoryName,
                    title = title.trim(),
                    description = description.trim(),
                    location = location.trim(),
                    photoUri = photoUri?.takeIf { it.isNotBlank() },
                    createdAt = now,
                    updatedAt = now
                )
            )
            Resource.Success(inserted)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Failed to save draft locally.")
        }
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
        return try {
            val existing = draftLocalDataSource.getByIdForUser(userId, draftId)
                ?: return Resource.Error("Draft not found for your account.")

            val resolvedCategoryName = categoryName?.takeIf { it.isNotBlank() }
                ?: categoryLocalDataSource.getCategoryById(categoryId)?.name
                ?: existing.categoryName

            val normalizedPhotoUri = photoUri?.takeIf { it.isNotBlank() }
            val updatedDraft = existing.copy(
                categoryId = categoryId,
                categoryName = resolvedCategoryName,
                title = title.trim(),
                description = description.trim(),
                location = location.trim(),
                photoUri = normalizedPhotoUri,
                updatedAt = clock()
            )

            val updated = draftLocalDataSource.updateForUser(updatedDraft)
            if (!updated) {
                return Resource.Error("Unable to update draft.")
            }

            if (!existing.photoUri.isNullOrBlank() && existing.photoUri != normalizedPhotoUri) {
                localPhotoStorage.deletePhoto(existing.photoUri)
            }

            Resource.Success(updatedDraft)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Failed to update local draft.")
        }
    }

    override suspend fun deleteDraft(userId: Int, draftId: Long): Resource<Unit> {
        return try {
            val existing = draftLocalDataSource.getByIdForUser(userId, draftId)
                ?: return Resource.Error("Draft not found for your account.")

            val deleted = draftLocalDataSource.deleteForUser(userId, draftId)
            if (!deleted) {
                return Resource.Error("Unable to delete draft.")
            }

            if (!existing.photoUri.isNullOrBlank()) {
                localPhotoStorage.deletePhoto(existing.photoUri)
            }

            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Failed to delete local draft.")
        }
    }

    override suspend fun submitDraft(userId: Int, draftId: Long): Resource<Complaint> {
        val draft = draftLocalDataSource.getByIdForUser(userId, draftId)
            ?: return Resource.Error("Draft not found for your account.")

        val submissionResult = complaintRepository.submitComplaint(
            categoryId = draft.categoryId,
            title = draft.title,
            description = draft.description,
            location = draft.location,
            localPhotoPath = draft.photoUri
        )

        return when (submissionResult) {
            is Resource.Success -> {
                // Only remove local draft and local photo after confirmed API success (FR-017 / NFR-006)
                draftLocalDataSource.deleteForUser(userId, draftId)
                if (!draft.photoUri.isNullOrBlank()) {
                    localPhotoStorage.deletePhoto(draft.photoUri)
                }
                submissionResult
            }
            is Resource.Error -> submissionResult
            is Resource.Loading -> submissionResult
        }
    }
}
