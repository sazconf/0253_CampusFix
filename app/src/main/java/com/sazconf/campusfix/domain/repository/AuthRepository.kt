package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionFlow: Flow<AuthSession?>

    suspend fun login(email: String, password: String): Resource<AuthSession>

    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): Resource<User>

    suspend fun refreshSession(): Resource<AuthSession>

    suspend fun logout(): Resource<Unit>

    suspend fun clearLocalSession()
}
