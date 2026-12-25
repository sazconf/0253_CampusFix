package com.sazconf.campusfix.core.network

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sazconf.campusfix.data.local.PreferencesManager
import com.sazconf.campusfix.data.local.TokenCipher
import com.sazconf.campusfix.data.remote.ApiService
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
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Callback
import java.io.File
import java.util.concurrent.TimeUnit

class AuthNetworkLayerTest {

    private fun createTempPreferencesManager(): PreferencesManager {
        val tempFile = File.createTempFile("campusfix_prefs_test_", ".preferences_pb").apply {
            delete()
            deleteOnExit()
        }
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { tempFile }
        )
        return PreferencesManager(dataStore = dataStore, tokenCipher = PrefixCipher())
    }

    private fun sampleSession(
        accessToken: String = "access-v1",
        refreshToken: String = "refresh-v1"
    ) = AuthSession(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresIn = 900L,
        refreshExpiresIn = 604800L,
        user = User(
            id = 5,
            name = "Ahmad Student",
            email = "ahmad@umy.ac.id",
            role = UserRole.REPORTER,
            isActive = true
        )
    )

    @Test
    fun authInterceptor_skipsPublicAuthRoutesAndAttachesBearerToProtectedRoutes() = runTest {
        val prefs = createTempPreferencesManager()
        prefs.saveSession(sampleSession(accessToken = "jwt-secret-123"))
        val interceptor = AuthInterceptor(prefs)

        // Public login endpoint must NOT receive Authorization header
        val loginChain = CapturingChain(
            Request.Builder().url("http://10.0.2.2/api/v1/auth/login").build()
        )
        interceptor.intercept(loginChain)
        assertNull(loginChain.proceededRequest?.header("Authorization"))
        assertEquals("application/json", loginChain.proceededRequest?.header("Accept"))

        // Protected endpoint MUST receive Bearer token
        val complaintsChain = CapturingChain(
            Request.Builder().url("http://10.0.2.2/api/v1/complaints").build()
        )
        interceptor.intercept(complaintsChain)
        assertEquals("Bearer jwt-secret-123", complaintsChain.proceededRequest?.header("Authorization"))
        assertEquals("application/json", complaintsChain.proceededRequest?.header("Accept"))
    }

    @Test
    fun tokenAuthenticator_rotatesTokensOn401AndRetriesOnce() = runTest {
        val prefs = createTempPreferencesManager()
        prefs.saveSession(sampleSession(accessToken = "expired-token", refreshToken = "refresh-v1"))

        val fakeRefreshApi = RefreshStubApiService(
            nextSession = AuthSessionDataDto(
                accessToken = "rotated-access-v2",
                refreshToken = "rotated-refresh-v2",
                expiresIn = 900L,
                refreshExpiresIn = 604800L,
                user = UserDto(5, "Ahmad Student", "ahmad@umy.ac.id", "REPORTER", true)
            )
        )
        val authenticator = TokenAuthenticator(prefs, fakeRefreshApi)

        val unauthorizedResponse = build401Response(
            url = "http://10.0.2.2/api/v1/complaints",
            bearerToken = "expired-token"
        )
        val retriedRequest = authenticator.authenticate(null, unauthorizedResponse)

        assertNotNull(retriedRequest)
        assertEquals("Bearer rotated-access-v2", retriedRequest?.header("Authorization"))
        assertEquals("rotated-access-v2", prefs.getAccessToken())
        assertEquals("rotated-refresh-v2", prefs.getRefreshToken())
    }

    @Test
    fun tokenAuthenticator_skipsAuthRoutesAndClearsSessionWhenRefreshFails() = runTest {
        val prefs = createTempPreferencesManager()
        prefs.saveSession(sampleSession(accessToken = "expired-token", refreshToken = "bad-refresh"))

        val failingRefreshApi = RefreshStubApiService(nextSession = null)
        val authenticator = TokenAuthenticator(prefs, failingRefreshApi)

        // Auth routes are never refreshed/retried
        val login401 = build401Response(
            url = "http://10.0.2.2/api/v1/auth/login",
            bearerToken = null
        )
        assertNull(authenticator.authenticate(null, login401))
        assertEquals("expired-token", prefs.getAccessToken())

        // Failed refresh on protected route clears local session and returns null
        val protected401 = build401Response(
            url = "http://10.0.2.2/api/v1/dashboard",
            bearerToken = "expired-token"
        )
        assertNull(authenticator.authenticate(null, protected401))
        assertNull(prefs.getAccessToken())
        assertNull(prefs.getRefreshToken())
    }

    private fun build401Response(url: String, bearerToken: String?): Response {
        val reqBuilder = Request.Builder().url(url)
        if (bearerToken != null) {
            reqBuilder.header("Authorization", "Bearer $bearerToken")
        }
        return Response.Builder()
            .request(reqBuilder.build())
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
    }

    private class PrefixCipher : TokenCipher {
        override fun encrypt(plainText: String): String = "enc::$plainText"
        override fun decrypt(encodedCipherText: String): String? =
            if (encodedCipherText.startsWith("enc::")) encodedCipherText.removePrefix("enc::") else null
    }

    private class CapturingChain(
        private val initialRequest: Request
    ) : Interceptor.Chain {
        var proceededRequest: Request? = null

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            proceededRequest = request
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{}".toResponseBody("application/json".toMediaType()))
                .build()
        }

        override fun connection(): Connection? = null
        override fun call(): Call = error("Unused")
        override fun connectTimeoutMillis(): Int = 30_000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 30_000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 30_000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    private class ImmediateCall<T>(
        private val response: retrofit2.Response<T>
    ) : retrofit2.Call<T> {
        private var executed = false
        override fun execute(): retrofit2.Response<T> {
            executed = true
            return response
        }
        override fun enqueue(callback: Callback<T>) = Unit
        override fun isExecuted(): Boolean = executed
        override fun cancel() = Unit
        override fun isCanceled(): Boolean = false
        override fun clone(): retrofit2.Call<T> = ImmediateCall(response)
        override fun request(): Request = Request.Builder().url("http://10.0.2.2/api/v1/auth/refresh").build()
        override fun timeout(): Timeout = Timeout.NONE
    }

    private class RefreshStubApiService(
        private val nextSession: AuthSessionDataDto?
    ) : ApiService {
        override fun refreshCall(request: RefreshTokenRequest): retrofit2.Call<ApiResponse<AuthSessionDataDto>> {
            val response = if (nextSession != null) {
                retrofit2.Response.success(
                    ApiResponse(success = true, message = "Refreshed", data = nextSession)
                )
            } else {
                retrofit2.Response.error(
                    401,
                    """{"success":false,"message":"Refresh token expired"}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
            return ImmediateCall(response)
        }

        override suspend fun register(request: RegisterRequest): retrofit2.Response<ApiResponse<RegisterDataDto>> = error("Unused")
        override suspend fun login(request: LoginRequest): retrofit2.Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun refresh(request: RefreshTokenRequest): retrofit2.Response<ApiResponse<AuthSessionDataDto>> = error("Unused")
        override suspend fun logout(request: LogoutRequest): retrofit2.Response<ApiResponse<Unit>> = error("Unused")
        override suspend fun getCategories(): retrofit2.Response<ApiResponse<List<CategoryDto>>> = error("Unused")
        override suspend fun getComplaints(search: String?, status: String?, categoryId: Int?, page: Int, perPage: Int): retrofit2.Response<ApiResponse<List<ComplaintDto>>> = error("Unused")
        override suspend fun createComplaint(categoryId: RequestBody, title: RequestBody, description: RequestBody, location: RequestBody, photo: MultipartBody.Part?): retrofit2.Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun getComplaintDetail(id: Int): retrofit2.Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun updateComplaint(id: Int, request: UpdateComplaintRequest): retrofit2.Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun deleteComplaint(id: Int): retrofit2.Response<ApiResponse<DeleteComplaintDataDto>> = error("Unused")
        override suspend fun assignTechnician(id: Int, request: AssignTechnicianRequest): retrofit2.Response<ApiResponse<AssignTechnicianDataDto>> = error("Unused")
        override suspend fun updateComplaintStatus(id: Int, request: UpdateComplaintStatusRequest): retrofit2.Response<ApiResponse<ComplaintEnvelopeDto>> = error("Unused")
        override suspend fun requestRework(id: Int, request: RequestReworkRequest): retrofit2.Response<ApiResponse<ReworkDataDto>> = error("Unused")
        override suspend fun getComplaintHistory(id: Int): retrofit2.Response<ApiResponse<List<ComplaintStatusHistoryDto>>> = error("Unused")
        override suspend fun getCompletionReports(id: Int): retrofit2.Response<ApiResponse<List<CompletionReportDto>>> = error("Unused")
        override suspend fun getComplaintPhoto(id: Int): retrofit2.Response<ResponseBody> = error("Unused")
        override suspend fun getCompletionReportPhoto(id: Int): retrofit2.Response<ResponseBody> = error("Unused")
        override suspend fun getReporterDashboard(): retrofit2.Response<ApiResponse<ReporterDashboardDto>> = error("Unused")
        override suspend fun getAdminDashboard(): retrofit2.Response<ApiResponse<AdminDashboardDto>> = error("Unused")
        override suspend fun getTechnicianDashboard(): retrofit2.Response<ApiResponse<TechnicianDashboardDto>> = error("Unused")
        override suspend fun getTechnicianTasks(search: String?, page: Int, perPage: Int): retrofit2.Response<ApiResponse<List<ComplaintDto>>> = error("Unused")
        override suspend fun submitCompletionReport(id: Int, remark: RequestBody, photo: MultipartBody.Part): retrofit2.Response<ApiResponse<CompletionReportEnvelopeDto>> = error("Unused")
        override suspend fun getNotifications(page: Int, perPage: Int): retrofit2.Response<ApiResponse<List<NotificationDto>>> = error("Unused")
        override suspend fun markNotificationRead(id: Int): retrofit2.Response<ApiResponse<NotificationEnvelopeDto>> = error("Unused")
        override suspend fun getUsers(search: String?, role: String?, page: Int, perPage: Int): retrofit2.Response<ApiResponse<List<UserDto>>> = error("Unused")
        override suspend fun createUser(request: CreateUserRequest): retrofit2.Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun getUser(id: Int): retrofit2.Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun updateUser(id: Int, request: UpdateUserRequest): retrofit2.Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun updateUserStatus(id: Int, request: UpdateUserStatusRequest): retrofit2.Response<ApiResponse<UserEnvelopeDto>> = error("Unused")
        override suspend fun deleteUser(id: Int): retrofit2.Response<ApiResponse<SoftDeleteUserDataDto>> = error("Unused")
    }
}
