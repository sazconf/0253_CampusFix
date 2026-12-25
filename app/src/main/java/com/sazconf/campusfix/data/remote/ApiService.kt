package com.sazconf.campusfix.data.remote

import com.sazconf.campusfix.data.remote.dto.AdminDashboardDto
import com.sazconf.campusfix.data.remote.dto.ApiResponse
import com.sazconf.campusfix.data.remote.dto.AssignTechnicianDataDto
import com.sazconf.campusfix.data.remote.dto.AssignTechnicianRequest
import com.sazconf.campusfix.data.remote.dto.AuthSessionDataDto
import com.sazconf.campusfix.data.remote.dto.CategoryDto
import com.sazconf.campusfix.data.remote.dto.ComplaintDto
import com.sazconf.campusfix.data.remote.dto.ComplaintEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.ComplaintStatusHistoryDto
import com.sazconf.campusfix.data.remote.dto.CompletionReportDto
import com.sazconf.campusfix.data.remote.dto.CompletionReportEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.CreateUserRequest
import com.sazconf.campusfix.data.remote.dto.DeleteComplaintDataDto
import com.sazconf.campusfix.data.remote.dto.LoginRequest
import com.sazconf.campusfix.data.remote.dto.LogoutRequest
import com.sazconf.campusfix.data.remote.dto.NotificationDto
import com.sazconf.campusfix.data.remote.dto.NotificationEnvelopeDto
import com.sazconf.campusfix.data.remote.dto.RefreshTokenRequest
import com.sazconf.campusfix.data.remote.dto.RegisterDataDto
import com.sazconf.campusfix.data.remote.dto.RegisterRequest
import com.sazconf.campusfix.data.remote.dto.ReporterDashboardDto
import com.sazconf.campusfix.data.remote.dto.RequestReworkRequest
import com.sazconf.campusfix.data.remote.dto.ReworkDataDto
import com.sazconf.campusfix.data.remote.dto.SoftDeleteUserDataDto
import com.sazconf.campusfix.data.remote.dto.TechnicianDashboardDto
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintRequest
import com.sazconf.campusfix.data.remote.dto.UpdateComplaintStatusRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserStatusRequest
import com.sazconf.campusfix.data.remote.dto.UserDto
import com.sazconf.campusfix.data.remote.dto.UserEnvelopeDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    // Authentication
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<RegisterDataDto>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthSessionDataDto>>

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): Response<ApiResponse<AuthSessionDataDto>>

    @POST("auth/refresh")
    fun refreshCall(@Body request: RefreshTokenRequest): Call<ApiResponse<AuthSessionDataDto>>

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<ApiResponse<Unit>>

    // Categories
    @GET("categories")
    suspend fun getCategories(): Response<ApiResponse<List<CategoryDto>>>

    // Complaints
    @GET("complaints")
    suspend fun getComplaints(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): Response<ApiResponse<List<ComplaintDto>>>

    @Multipart
    @POST("complaints")
    suspend fun createComplaint(
        @Part("category_id") categoryId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("location") location: RequestBody,
        @Part photo: MultipartBody.Part? = null
    ): Response<ApiResponse<ComplaintEnvelopeDto>>

    @GET("complaints/{id}")
    suspend fun getComplaintDetail(
        @Path("id") id: Int
    ): Response<ApiResponse<ComplaintEnvelopeDto>>

    @PATCH("complaints/{id}")
    suspend fun updateComplaint(
        @Path("id") id: Int,
        @Body request: UpdateComplaintRequest
    ): Response<ApiResponse<ComplaintEnvelopeDto>>

    @DELETE("complaints/{id}")
    suspend fun deleteComplaint(
        @Path("id") id: Int
    ): Response<ApiResponse<DeleteComplaintDataDto>>

    @POST("complaints/{id}/assign")
    suspend fun assignTechnician(
        @Path("id") id: Int,
        @Body request: AssignTechnicianRequest
    ): Response<ApiResponse<AssignTechnicianDataDto>>

    @PATCH("complaints/{id}/status")
    suspend fun updateComplaintStatus(
        @Path("id") id: Int,
        @Body request: UpdateComplaintStatusRequest
    ): Response<ApiResponse<ComplaintEnvelopeDto>>

    @POST("complaints/{id}/rework")
    suspend fun requestRework(
        @Path("id") id: Int,
        @Body request: RequestReworkRequest
    ): Response<ApiResponse<ReworkDataDto>>

    @GET("complaints/{id}/history")
    suspend fun getComplaintHistory(
        @Path("id") id: Int
    ): Response<ApiResponse<List<ComplaintStatusHistoryDto>>>

    @GET("complaints/{id}/completion-reports")
    suspend fun getCompletionReports(
        @Path("id") id: Int
    ): Response<ApiResponse<List<CompletionReportDto>>>

    @GET("complaints/{id}/photo")
    suspend fun getComplaintPhoto(
        @Path("id") id: Int
    ): Response<ResponseBody>

    @GET("completion-reports/{id}/photo")
    suspend fun getCompletionReportPhoto(
        @Path("id") id: Int
    ): Response<ResponseBody>

    // Dashboard
    @GET("dashboard")
    suspend fun getReporterDashboard(): Response<ApiResponse<ReporterDashboardDto>>

    @GET("dashboard")
    suspend fun getAdminDashboard(): Response<ApiResponse<AdminDashboardDto>>

    @GET("dashboard")
    suspend fun getTechnicianDashboard(): Response<ApiResponse<TechnicianDashboardDto>>

    // Technician Tasks & Completion Reports
    @GET("technician/tasks")
    suspend fun getTechnicianTasks(
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): Response<ApiResponse<List<ComplaintDto>>>

    @Multipart
    @POST("complaints/{id}/completion-report")
    suspend fun submitCompletionReport(
        @Path("id") id: Int,
        @Part("remark") remark: RequestBody,
        @Part photo: MultipartBody.Part
    ): Response<ApiResponse<CompletionReportEnvelopeDto>>

    // Notifications
    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): Response<ApiResponse<List<NotificationDto>>>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: Int
    ): Response<ApiResponse<NotificationEnvelopeDto>>

    // Admin User Management (REPORTER and TECHNICIAN only)
    @GET("users")
    suspend fun getUsers(
        @Query("search") search: String? = null,
        @Query("role") role: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): Response<ApiResponse<List<UserDto>>>

    @POST("users")
    suspend fun createUser(
        @Body request: CreateUserRequest
    ): Response<ApiResponse<UserEnvelopeDto>>

    @GET("users/{id}")
    suspend fun getUser(
        @Path("id") id: Int
    ): Response<ApiResponse<UserEnvelopeDto>>

    @PATCH("users/{id}")
    suspend fun updateUser(
        @Path("id") id: Int,
        @Body request: UpdateUserRequest
    ): Response<ApiResponse<UserEnvelopeDto>>

    @PATCH("users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") id: Int,
        @Body request: UpdateUserStatusRequest
    ): Response<ApiResponse<UserEnvelopeDto>>

    @DELETE("users/{id}")
    suspend fun deleteUser(
        @Path("id") id: Int
    ): Response<ApiResponse<SoftDeleteUserDataDto>>
}
