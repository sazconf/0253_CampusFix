package com.sazconf.campusfix.core.network

import com.sazconf.campusfix.data.local.PreferencesManager
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Handles HTTP 401 responses on protected endpoints by rotating the refresh token
 * via POST /api/v1/auth/refresh and retrying the original request once.
 */
class TokenAuthenticator(
    private val preferencesManager: PreferencesManager,
    private val refreshApiService: ApiService
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh") ||
            path.endsWith("/auth/logout")
        ) {
            return null
        }

        if (responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        synchronized(lock) {
            val failedToken = response.request.header("Authorization")
                ?.removePrefix("Bearer ")
                ?.trim()

            val currentAccessToken = runBlocking { preferencesManager.getAccessToken() }
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccessToken")
                    .build()
            }

            val refreshToken = runBlocking { preferencesManager.getRefreshToken() }
            if (refreshToken.isNullOrBlank()) {
                runBlocking { preferencesManager.clearSession() }
                return null
            }

            val refreshedSession = runCatching {
                val refreshResponse = refreshApiService
                    .refreshCall(RefreshTokenRequest(refreshToken))
                    .execute()

                if (refreshResponse.isSuccessful) {
                    refreshResponse.body()?.data?.toDomain()
                } else {
                    null
                }
            }.getOrNull()

            if (refreshedSession == null) {
                runBlocking { preferencesManager.clearSession() }
                return null
            }

            runBlocking { preferencesManager.saveSession(refreshedSession) }

            return response.request.newBuilder()
                .header("Authorization", "Bearer ${refreshedSession.accessToken}")
                .build()
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        private const val MAX_RETRY_COUNT = 2
    }
}
