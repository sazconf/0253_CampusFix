package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.SoftDeleteUserResult
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole

/**
 * Admin user management repository contract (FR-008 through FR-012).
 * Strictly manages non-Admin accounts (REPORTER and TECHNICIAN only).
 */
interface UserRepository {
    suspend fun getUsers(
        search: String? = null,
        role: UserRole? = null,
        page: Int = 1,
        perPage: Int = 50
    ): Resource<List<User>>

    suspend fun getUser(userId: Int): Resource<User>

    suspend fun createUser(
        name: String,
        email: String,
        password: String,
        role: UserRole
    ): Resource<User>

    suspend fun updateUser(
        userId: Int,
        name: String? = null,
        email: String? = null,
        role: UserRole? = null
    ): Resource<User>

    suspend fun updateUserStatus(
        userId: Int,
        isActive: Boolean
    ): Resource<User>

    suspend fun softDeleteUser(userId: Int): Resource<SoftDeleteUserResult>
}
