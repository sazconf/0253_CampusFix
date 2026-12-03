package com.sazconf.campusfix.data.remote

import com.sazconf.campusfix.data.remote.dto.ApiResponse
import com.sazconf.campusfix.data.remote.dto.AuthSessionDataDto
import com.sazconf.campusfix.data.remote.dto.LoginRequest
import com.sazconf.campusfix.data.remote.dto.LogoutRequest
import com.sazconf.campusfix.data.remote.dto.RefreshTokenRequest
import com.sazconf.campusfix.data.remote.dto.RegisterDataDto
import com.sazconf.campusfix.data.remote.dto.RegisterRequest
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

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
}
