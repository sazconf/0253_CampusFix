package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.LocalPhotoStorage
import com.sazconf.campusfix.data.local.PhotoValidator
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.ReporterDashboardSummary
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class ComplaintRepositoryImpl(
    private val apiService: ApiService,
    private val localPhotoStorage: LocalPhotoStorage
) : ComplaintRepository {

    override suspend fun getReporterDashboard(): Resource<ReporterDashboardSummary> {
        return try {
            val response = apiService.getReporterDashboard()
            if (response.isSuccessful) {
                val body = response.body()
                val summary = body?.data?.toDomain()
                if (body?.success == true && summary != null) {
                    Resource.Success(summary)
                } else {
                    Resource.Error(body?.message ?: "Failed to load dashboard summary.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load dashboard summary.")
        }
    }

    override suspend fun getComplaints(
        search: String?,
        status: ComplaintStatus?,
        categoryId: Int?,
        page: Int,
        perPage: Int
    ): Resource<List<Complaint>> {
        return try {
            val cleanSearch = search?.trim()?.takeIf { it.isNotEmpty() }
            val response = apiService.getComplaints(
                search = cleanSearch,
                status = status?.apiValue,
                categoryId = categoryId,
                page = page,
                perPage = perPage
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    Resource.Success(body.data?.map { it.toDomain() }.orEmpty())
                } else {
                    Resource.Error(body?.message ?: "Failed to retrieve complaints.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to retrieve complaints.")
        }
    }

    override suspend fun submitComplaint(
        categoryId: Int,
        title: String,
        description: String,
        location: String,
        localPhotoPath: String?
    ): Resource<Complaint> {
        val textPlain = "text/plain".toMediaType()
        val photoPart = if (!localPhotoPath.isNullOrBlank()) {
            val file = localPhotoStorage.resolveExistingFile(localPhotoPath)
                ?: return Resource.Error("Attached photo could not be read. Please select the photo again.")
            val mimeType = PhotoValidator.mimeTypeForExtension(file.extension)
            MultipartBody.Part.createFormData(
                name = "photo",
                filename = file.name,
                body = file.asRequestBody(mimeType.toMediaType())
            )
        } else {
            null
        }

        return try {
            val response = apiService.createComplaint(
                categoryId = categoryId.toString().toRequestBody(textPlain),
                title = title.trim().toRequestBody(textPlain),
                description = description.trim().toRequestBody(textPlain),
                location = location.trim().toRequestBody(textPlain),
                photo = photoPart
            )
            if (response.isSuccessful) {
                val body = response.body()
                val created = body?.data?.complaint?.toDomain()
                if (body?.success == true && created != null) {
                    Resource.Success(created)
                } else {
                    Resource.Error(body?.message ?: "Unexpected server response while submitting complaint.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to submit complaint.")
        }
    }

    override suspend fun getComplaintDetail(complaintId: Int): Resource<Complaint> {
        return try {
            val response = apiService.getComplaintDetail(complaintId)
            if (response.isSuccessful) {
                val body = response.body()
                val complaint = body?.data?.complaint?.toDomain()
                if (body?.success == true && complaint != null) {
                    Resource.Success(complaint)
                } else {
                    Resource.Error(body?.message ?: "Failed to load complaint details.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load complaint details.")
        }
    }

    override suspend fun getComplaintHistory(complaintId: Int): Resource<List<ComplaintStatusHistory>> {
        return try {
            val response = apiService.getComplaintHistory(complaintId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    Resource.Success(body.data?.map { it.toDomain() }.orEmpty())
                } else {
                    Resource.Error(body?.message ?: "Failed to load complaint status history.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load complaint status history.")
        }
    }

    override suspend fun getCompletionReports(complaintId: Int): Resource<List<CompletionReport>> {
        return try {
            val response = apiService.getCompletionReports(complaintId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    Resource.Success(body.data?.map { it.toDomain() }.orEmpty())
                } else {
                    Resource.Error(body?.message ?: "Failed to load completion reports.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load completion reports.")
        }
    }

    override suspend fun fetchComplaintPhotoBytes(complaintId: Int): Resource<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getComplaintPhoto(complaintId)
                if (response.isSuccessful) {
                    val bytes = response.body()?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        Resource.Success(bytes)
                    } else {
                        Resource.Error("Complaint photo is empty.")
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
                Resource.Error(exception.localizedMessage ?: "Unable to load complaint photo.")
            }
        }

    override suspend fun fetchCompletionReportPhotoBytes(reportId: Int): Resource<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getCompletionReportPhoto(reportId)
                if (response.isSuccessful) {
                    val bytes = response.body()?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        Resource.Success(bytes)
                    } else {
                        Resource.Error("Completion photo is empty.")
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
                Resource.Error(exception.localizedMessage ?: "Unable to load completion photo.")
            }
        }

    companion object {
        private const val NETWORK_ERROR_MESSAGE =
            "Unable to reach CampusFix server. Check your network connection."
    }
}
