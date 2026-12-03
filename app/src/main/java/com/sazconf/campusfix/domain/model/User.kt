package com.sazconf.campusfix.domain.model

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: UserRole,
    val isActive: Boolean = true,
    val createdAt: String? = null,
    val updatedAt: String? = null
)
