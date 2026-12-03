package com.sazconf.campusfix.core.network

import com.sazconf.campusfix.data.local.PreferencesManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the Bearer JWT access token to protected API requests.
 */
class AuthInterceptor(
    private val preferencesManager: PreferencesManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()
            .header("Accept", "application/json")

        val path = originalRequest.url.encodedPath
        val isPublicAuthRoute = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh")

        if (!isPublicAuthRoute && originalRequest.header("Authorization").isNullOrBlank()) {
            val accessToken = runBlocking { preferencesManager.getAccessToken() }
            if (!accessToken.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $accessToken")
            }
        }

        return chain.proceed(requestBuilder.build())
    }
}
