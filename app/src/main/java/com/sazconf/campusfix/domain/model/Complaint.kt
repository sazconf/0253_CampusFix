package com.sazconf.campusfix.domain.model

data class Complaint(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    val status: String,
    val createdAt: Long
)
