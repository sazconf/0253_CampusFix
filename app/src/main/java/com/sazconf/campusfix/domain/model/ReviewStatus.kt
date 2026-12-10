package com.sazconf.campusfix.domain.model

enum class ReviewStatus(
    val apiValue: String,
    val displayName: String
) {
    PENDING("PENDING", "Pending Review"),
    APPROVED("APPROVED", "Approved"),
    REWORK_REQUESTED("REWORK_REQUESTED", "Rework Requested");

    companion object {
        fun fromApiValue(raw: String?): ReviewStatus {
            return entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) }
                ?: PENDING
        }
    }
}
