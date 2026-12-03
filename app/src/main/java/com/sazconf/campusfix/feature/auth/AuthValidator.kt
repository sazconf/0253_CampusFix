package com.sazconf.campusfix.feature.auth

object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    const val MIN_NAME_LENGTH = 2
    const val MAX_NAME_LENGTH = 150
    const val MAX_EMAIL_LENGTH = 191
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 255

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required."
            trimmed.length < MIN_NAME_LENGTH -> "Full name must be at least $MIN_NAME_LENGTH characters."
            trimmed.length > MAX_NAME_LENGTH -> "Full name must not exceed $MAX_NAME_LENGTH characters."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email address is required."
            trimmed.length > MAX_EMAIL_LENGTH -> "Email address must not exceed $MAX_EMAIL_LENGTH characters."
            !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validateLoginPassword(password: String): String? {
        return when {
            password.isEmpty() -> "Password is required."
            else -> null
        }
    }

    fun validateRegistrationPassword(password: String): String? {
        return when {
            password.isEmpty() -> "Password is required."
            password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
            password.length > MAX_PASSWORD_LENGTH -> "Password must not exceed $MAX_PASSWORD_LENGTH characters."
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            confirmPassword != password -> "Passwords do not match."
            else -> null
        }
    }
}
