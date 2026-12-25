package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.local.PhotoValidator
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.TechnicianDashboardSummary
import com.sazconf.campusfix.domain.repository.TechnicianRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class TechnicianRepositoryImpl(
    private val apiService: ApiService,
    private val localPhotoStorage: LocalPhotoStorage
) : TechnicianRepository {

    override suspend fun getTechnicianDashboard(): Resource<TechnicianDashboardSummary> {
        return try {
            val response = apiService.getTechnicianDashboard()
            if (response.isSuccessful) {
                val body = response.body()
                val summary = body?.data?.toDomain()
                if (body?.success == true && summary != null) {
                    Resource.Success(summary)
                } else {
                    Resource.Error(body?.message ?: "Failed to load technician dashboard.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error(NETWORK_ERROR_MESSAGE)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Unable to load technician dashboard.")
        }
    }

    override suspend fun getAssignedTasks(
        search: String?,
        page: Int,
        perPage: Int
    ): Resource<List<Complaint>> {
        return try {
            val cleanSearch = search?.trim()?.takeIf { it.isNotEmpty() }
            val response = apiService.getTechnicianTasks(
                search = cleanSearch,
                page = page,
                perPage = perPage
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    Resource.Success(body.data?.map { it.toDomain() }.orEmpty())
                } else {
                    Resource.Error(body?.message ?: "Failed to load assigned tasks.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error(NETWORK_ERROR_MESSAGE)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Unable to load assigned tasks.")
        }
    }

    override suspend fun submitCompletionReport(
        complaintId: Int,
        remark: String,
        localPhotoPath: String
    ): Resource<CompletionReport> {
        val cleanRemark = remark.trim()
        if (cleanRemark.length < 2) {
            return Resource.Error("Completion remark is required (minimum 2 characters).")
        }

        val photoFile = localPhotoStorage.resolveExistingFile(localPhotoPath)
            ?: return Resource.Error("A completion photo is required. Please select a valid photo.")

        val mimeType = PhotoValidator.mimeTypeForExtension(photoFile.extension)
        val photoPart = MultipartBody.Part.createFormData(
            name = "photo",
            filename = photoFile.name,
            body = photoFile.asRequestBody(mimeType.toMediaType())
        )
        val remarkBody = cleanRemark.toRequestBody("text/plain".toMediaType())

        return try {
            val response = apiService.submitCompletionReport(
                id = complaintId,
                remark = remarkBody,
                photo = photoPart
            )
            if (response.isSuccessful) {
                val body = response.body()
                val report = body?.data?.completionReport?.toDomain()
                if (body?.success == true && report != null) {
                    Resource.Success(report)
                } else {
                    Resource.Error(body?.message ?: "Unexpected server response while submitting completion report.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error(NETWORK_ERROR_MESSAGE)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Unable to submit completion report.")
        }
    }

    companion object {
        private const val NETWORK_ERROR_MESSAGE =
            "Unable to reach CampusFix server. Check your network connection."
    }
}
