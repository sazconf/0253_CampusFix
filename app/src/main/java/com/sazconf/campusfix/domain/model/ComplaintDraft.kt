package com.sazconf.campusfix.domain.model

data class ComplaintDraft(
    val id: Long = 0L,
    val userId: Int,
    val categoryId: Int,
    val categoryName: String? = null,
    val title: String,
    val description: String,
    val location: String,
    val photoUri: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
