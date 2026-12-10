package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.ComplaintCategory

data class CategoryLoadResult(
    val categories: List<ComplaintCategory>,
    val isFromCache: Boolean
)

interface CategoryRepository {
    suspend fun getCategories(forceRefresh: Boolean = true): Resource<CategoryLoadResult>
    suspend fun getCachedCategories(): List<ComplaintCategory>
}
