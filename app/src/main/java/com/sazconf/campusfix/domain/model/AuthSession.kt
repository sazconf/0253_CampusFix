package com.sazconf.campusfix.domain.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long = 900L,
    val refreshExpiresIn: Long = 604800L,
    val user: User
)
