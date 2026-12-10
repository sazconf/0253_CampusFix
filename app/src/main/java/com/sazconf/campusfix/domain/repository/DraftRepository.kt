package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintDraft

interface DraftRepository {
    suspend fun getDrafts(userId: Int): List<ComplaintDraft>
    suspend fun searchDrafts(userId: Int, keyword: String): List<ComplaintDraft>
    suspend fun getDraftById(userId: Int, draftId: Long): ComplaintDraft?
    suspend fun createDraft(
        userId: Int,
        categoryId: Int,
        categoryName: String?,
        title: String,
        description: String,
        location: String,
        photoUri: String?
    ): Resource<ComplaintDraft>

    suspend fun updateDraft(
        userId: Int,
        draftId: Long,
        categoryId: Int,
        categoryName: String?,
        title: String,
        description: String,
        location: String,
        photoUri: String?
    ): Resource<ComplaintDraft>

    suspend fun deleteDraft(userId: Int, draftId: Long): Resource<Unit>
    suspend fun submitDraft(userId: Int, draftId: Long): Resource<Complaint>
}
