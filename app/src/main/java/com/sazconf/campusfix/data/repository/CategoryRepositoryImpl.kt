package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.CategoryLocalDataSource
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.repository.CategoryLoadResult
import com.sazconf.campusfix.domain.repository.CategoryRepository
import java.io.IOException

class CategoryRepositoryImpl(
    private val apiService: ApiService,
    private val localDataSource: CategoryLocalDataSource,
    private val onCategoriesSynced: (suspend (Long) -> Unit)? = null,
    private val clock: () -> Long = System::currentTimeMillis
) : CategoryRepository {

    override suspend fun getCategories(forceRefresh: Boolean): Resource<CategoryLoadResult> {
        if (!forceRefresh) {
            val cached = localDataSource.getAllCategories()
            if (cached.isNotEmpty()) {
                return Resource.Success(CategoryLoadResult(categories = cached, isFromCache = true))
            }
        }

        return try {
            val response = apiService.getCategories()
            if (response.isSuccessful) {
                val body = response.body()
                val remoteCategories = body?.data?.map { it.toDomain() }.orEmpty()
                if (body?.success == true && remoteCategories.isNotEmpty()) {
                    localDataSource.replaceCategories(remoteCategories)
                    onCategoriesSynced?.invoke(clock())
                    Resource.Success(
                        CategoryLoadResult(categories = remoteCategories, isFromCache = false)
                    )
                } else {
                    fallbackToCacheOrError(body?.message ?: "Failed to load complaint categories.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                fallbackToCacheOrError(parsed.message)
            }
        } catch (_: IOException) {
            fallbackToCacheOrError(OFFLINE_NO_CACHE_MESSAGE)
        } catch (exception: Exception) {
            fallbackToCacheOrError(
                exception.localizedMessage ?: "Unable to load complaint categories."
            )
        }
    }

    override suspend fun getCachedCategories(): List<ComplaintCategory> {
        return localDataSource.getAllCategories()
    }

    private suspend fun fallbackToCacheOrError(errorMessage: String): Resource<CategoryLoadResult> {
        val cached = localDataSource.getAllCategories()
        return if (cached.isNotEmpty()) {
            Resource.Success(CategoryLoadResult(categories = cached, isFromCache = true))
        } else {
            Resource.Error(errorMessage)
        }
    }

    companion object {
        const val OFFLINE_NO_CACHE_MESSAGE =
            "Internet connection is required to load complaint categories."
    }
}
