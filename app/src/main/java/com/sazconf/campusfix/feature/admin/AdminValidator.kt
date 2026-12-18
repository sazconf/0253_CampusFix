package com.sazconf.campusfix.feature.admin

import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.feature.auth.AuthValidator

/**
 * Client-side validators for Admin user management and maintenance workflow actions
 * aligned with CampusFix SRS (FR-008–FR-012, FR-025–FR-028) and backend PHP services.
 */
object AdminValidator {
    val MANAGED_ROLES: List<UserRole> = listOf(UserRole.REPORTER, UserRole.TECHNICIAN)

    const val MIN_REMARK_LENGTH = 2
    const val MAX_REMARK_LENGTH = 2000

    fun validateName(name: String): String? = AuthValidator.validateName(name)

    fun validateEmail(email: String): String? = AuthValidator.validateEmail(email)

    fun validateNewUserPassword(password: String): String? =
        AuthValidator.validateRegistrationPassword(password)

    fun validateManagedRole(role: UserRole?): String? {
        return when (role) {
            null -> "Please select a role (Reporter or Technician)."
            UserRole.ADMIN -> "Admin accounts cannot be created or assigned via User Management."
            UserRole.REPORTER, UserRole.TECHNICIAN -> null
        }
    }

    fun validateReworkRemark(remark: String): String? {
        val trimmed = remark.trim()
        return when {
            trimmed.isEmpty() -> "Rework remark is required when requesting rework."
            trimmed.length < MIN_REMARK_LENGTH ->
                "Rework remark must be at least $MIN_REMARK_LENGTH characters."
            trimmed.length > MAX_REMARK_LENGTH ->
                "Rework remark must not exceed $MAX_REMARK_LENGTH characters."
            else -> null
        }
    }

    fun validateClosureRemark(remark: String): String? {
        val trimmed = remark.trim()
        return when {
            trimmed.isEmpty() -> "Closure remark is required when closing a complaint."
            trimmed.length < MIN_REMARK_LENGTH ->
                "Closure remark must be at least $MIN_REMARK_LENGTH characters."
            trimmed.length > MAX_REMARK_LENGTH ->
                "Closure remark must not exceed $MAX_REMARK_LENGTH characters."
            else -> null
        }
    }
}
