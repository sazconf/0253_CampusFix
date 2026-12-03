package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.local.PreferencesManager
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.remote.dto.LoginRequest
import com.sazconf.campusfix.data.remote.dto.LogoutRequest
import com.sazconf.campusfix.data.remote.dto.RefreshTokenRequest
import com.sazconf.campusfix.data.remote.dto.RegisterRequest
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import java.io.IOException

class AuthRepositoryImpl(
    private val apiService: ApiService,
    private val preferencesManager: PreferencesManager
) : AuthRepository {

    override val sessionFlow: Flow<AuthSession?> = preferencesManager.authSessionFlow

    override suspend fun login(email: String, password: String): Resource<AuthSession> {
        return try {
            val response = apiService.login(
                LoginRequest(
                    email = email.trim().lowercase(),
                    password = password
                )
            )

            if (response.isSuccessful) {
                val body = response.body()
                val session = body?.data?.toDomain()
                if (body?.success == true && session != null) {
                    preferencesManager.saveSession(session)
                    Resource.Success(session)
                } else {
                    Resource.Error(body?.message ?: "Unexpected login response from server.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach CampusFix server. Check your network connection.")
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "An unexpected error occurred during login.")
        }
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): Resource<User> {
        return try {
            val response = apiService.register(
                RegisterRequest(
                    name = name.trim(),
                    email = email.trim().lowercase(),
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )

            if (response.isSuccessful) {
                val body = response.body()
                val user = body?.data?.user?.toDomain()
                if (body?.success == true && user != null) {
                    Resource.Success(user)
                } else {
                    Resource.Error(body?.message ?: "Unexpected registration response from server.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach CampusFix server. Check your network connection.")
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "An unexpected error occurred during registration.")
        }
    }

    override suspend fun refreshSession(): Resource<AuthSession> {
        val currentRefreshToken = preferencesManager.getRefreshToken()
            ?: return Resource.Error("No active refresh token available.")

        return try {
            val response = apiService.refresh(RefreshTokenRequest(currentRefreshToken))
            if (response.isSuccessful) {
                val body = response.body()
                val session = body?.data?.toDomain()
                if (body?.success == true && session != null) {
                    preferencesManager.saveSession(session)
                    Resource.Success(session)
                } else {
                    preferencesManager.clearSession()
                    Resource.Error(body?.message ?: "Failed to refresh session.")
                }
            } else {
                if (response.code() == 401 || response.code() == 403) {
                    preferencesManager.clearSession()
                }
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach CampusFix server. Check your network connection.")
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "An unexpected error occurred while refreshing session.")
        }
    }

    override suspend fun logout(): Resource<Unit> {
        val refreshToken = preferencesManager.getRefreshToken()
        var remoteError: String? = null

        try {
            if (!refreshToken.isNullOrBlank()) {
                val response = apiService.logout(LogoutRequest(refreshToken))
                if (!response.isSuccessful && response.code() != 401) {
                    remoteError = ApiErrorParser.parse(
                        httpCode = response.code(),
                        rawErrorBody = response.errorBody()?.string()
                    ).message
                }
            }
        } catch (_: IOException) {
            remoteError = null
        } catch (_: Exception) {
            remoteError = null
        } finally {
            preferencesManager.clearSession()
        }

        return if (remoteError == null) {
            Resource.Success(Unit)
        } else {
            Resource.Error(remoteError)
        }
    }

    override suspend fun clearLocalSession() {
        preferencesManager.clearSession()
    }
}
