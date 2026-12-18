package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.data.remote.dto.CreateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserRequest
import com.sazconf.campusfix.data.remote.dto.UpdateUserStatusRequest
import com.sazconf.campusfix.domain.model.SoftDeleteUserResult
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.UserRepository
import java.io.IOException

class UserRepositoryImpl(
    private val apiService: ApiService
) : UserRepository {

    override suspend fun getUsers(
        search: String?,
        role: UserRole?,
        page: Int,
        perPage: Int
    ): Resource<List<User>> {
        if (role == UserRole.ADMIN) {
            return Resource.Error(ADMIN_ROLE_FORBIDDEN_MESSAGE)
        }
        return try {
            val cleanSearch = search?.trim()?.takeIf { it.isNotEmpty() }
            val response = apiService.getUsers(
                search = cleanSearch,
                role = role?.name,
                page = page,
                perPage = perPage
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    val users = body.data
                        ?.mapNotNull { it.toDomain() }
                        ?.filter { it.role != UserRole.ADMIN }
                        .orEmpty()
                    Resource.Success(users)
                } else {
                    Resource.Error(body?.message ?: "Failed to load users.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load users.")
        }
    }

    override suspend fun getUser(userId: Int): Resource<User> {
        return try {
            val response = apiService.getUser(userId)
            if (response.isSuccessful) {
                val body = response.body()
                val user = body?.data?.user?.toDomain()
                if (body?.success == true && user != null) {
                    if (user.role == UserRole.ADMIN) {
                        Resource.Error(ADMIN_ROLE_FORBIDDEN_MESSAGE)
                    } else {
                        Resource.Success(user)
                    }
                } else {
                    Resource.Error(body?.message ?: "Failed to load user details.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to load user details.")
        }
    }

    override suspend fun createUser(
        name: String,
        email: String,
        password: String,
        role: UserRole
    ): Resource<User> {
        if (role == UserRole.ADMIN) {
            return Resource.Error(ADMIN_CREATE_FORBIDDEN_MESSAGE)
        }
        return try {
            val response = apiService.createUser(
                CreateUserRequest(
                    name = name.trim(),
                    email = email.trim(),
                    password = password,
                    role = role.name
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                val created = body?.data?.user?.toDomain()
                if (body?.success == true && created != null) {
                    Resource.Success(created)
                } else {
                    Resource.Error(body?.message ?: "Failed to create user account.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to create user account.")
        }
    }

    override suspend fun updateUser(
        userId: Int,
        name: String?,
        email: String?,
        role: UserRole?
    ): Resource<User> {
        if (role == UserRole.ADMIN) {
            return Resource.Error(ADMIN_PROMOTE_FORBIDDEN_MESSAGE)
        }
        val cleanName = name?.trim()?.takeIf { it.isNotEmpty() }
        val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanName == null && cleanEmail == null && role == null) {
            return Resource.Error("Please provide at least one field to update.")
        }
        return try {
            val response = apiService.updateUser(
                id = userId,
                request = UpdateUserRequest(
                    name = cleanName,
                    email = cleanEmail,
                    role = role?.name
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                val updated = body?.data?.user?.toDomain()
                if (body?.success == true && updated != null) {
                    Resource.Success(updated)
                } else {
                    Resource.Error(body?.message ?: "Failed to update user account.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to update user account.")
        }
    }

    override suspend fun updateUserStatus(
        userId: Int,
        isActive: Boolean
    ): Resource<User> {
        return try {
            val response = apiService.updateUserStatus(
                id = userId,
                request = UpdateUserStatusRequest(isActive = isActive)
            )
            if (response.isSuccessful) {
                val body = response.body()
                val updated = body?.data?.user?.toDomain()
                if (body?.success == true && updated != null) {
                    Resource.Success(updated)
                } else {
                    Resource.Error(body?.message ?: "Failed to update user status.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to update user status.")
        }
    }

    override suspend fun softDeleteUser(userId: Int): Resource<SoftDeleteUserResult> {
        return try {
            val response = apiService.deleteUser(userId)
            if (response.isSuccessful) {
                val body = response.body()
                val data = body?.data?.toDomain()
                if (body?.success == true && data != null) {
                    Resource.Success(data)
                } else {
                    Resource.Error(body?.message ?: "Failed to delete user account.")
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
            Resource.Error(exception.localizedMessage ?: "Unable to delete user account.")
        }
    }

    companion object {
        const val ADMIN_ROLE_FORBIDDEN_MESSAGE =
            "Admin accounts cannot be listed or managed via User Management."
        const val ADMIN_CREATE_FORBIDDEN_MESSAGE =
            "Creating Admin accounts is not allowed. Only Reporter and Technician roles are permitted."
        const val ADMIN_PROMOTE_FORBIDDEN_MESSAGE =
            "Promoting users to Admin is not allowed. Only Reporter and Technician roles are permitted."
        private const val NETWORK_ERROR_MESSAGE =
            "Unable to reach CampusFix server. Check your network connection."
    }
}
