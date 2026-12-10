package com.sazconf.campusfix.domain.model

enum class ComplaintStatus(
    val apiValue: String,
    val displayName: String,
    val isTerminal: Boolean
) {
    UNDER_REVIEW(
        apiValue = "UNDER_REVIEW",
        displayName = "Under Review",
        isTerminal = false
    ),
    ASSIGNED_IN_PROGRESS(
        apiValue = "ASSIGNED_IN_PROGRESS",
        displayName = "Assigned - In Progress",
        isTerminal = false
    ),
    COMPLETED(
        apiValue = "COMPLETED",
        displayName = "Completed",
        isTerminal = true
    ),
    CLOSED(
        apiValue = "CLOSED",
        displayName = "Closed",
        isTerminal = true
    );

    companion object {
        fun fromApiValue(raw: String?): ComplaintStatus {
            return entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) }
                ?: UNDER_REVIEW
        }

        fun fromApiValueOrNull(raw: String?): ComplaintStatus? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
        }
    }
}
