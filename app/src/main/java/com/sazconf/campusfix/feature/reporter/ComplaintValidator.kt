package com.sazconf.campusfix.feature.reporter

/**
 * Client-side complaint and draft form validator matching CampusFix backend rules
 * (ComplaintService.php) and SRS Section 6.4 / 6.5.
 */
object ComplaintValidator {
    const val MIN_TITLE_LENGTH = 3
    const val MAX_TITLE_LENGTH = 200
    const val MIN_DESCRIPTION_LENGTH = 3
    const val MAX_DESCRIPTION_LENGTH = 5000
    const val MIN_LOCATION_LENGTH = 2
    const val MAX_LOCATION_LENGTH = 200

    fun validateTitle(title: String): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Complaint title is required."
            trimmed.length < MIN_TITLE_LENGTH ->
                "Title must be at least $MIN_TITLE_LENGTH characters."
            trimmed.length > MAX_TITLE_LENGTH ->
                "Title must not exceed $MAX_TITLE_LENGTH characters."
            else -> null
        }
    }

    fun validateCategory(categoryId: Int?): String? {
        return if (categoryId == null || categoryId <= 0) {
            "Please select a complaint category."
        } else {
            null
        }
    }

    fun validateDescription(description: String): String? {
        val trimmed = description.trim()
        return when {
            trimmed.isEmpty() -> "Complaint description is required."
            trimmed.length < MIN_DESCRIPTION_LENGTH ->
                "Description must be at least $MIN_DESCRIPTION_LENGTH characters."
            trimmed.length > MAX_DESCRIPTION_LENGTH ->
                "Description must not exceed $MAX_DESCRIPTION_LENGTH characters."
            else -> null
        }
    }

    fun validateLocation(location: String): String? {
        val trimmed = location.trim()
        return when {
            trimmed.isEmpty() -> "Location is required."
            trimmed.length < MIN_LOCATION_LENGTH ->
                "Location must be at least $MIN_LOCATION_LENGTH characters."
            trimmed.length > MAX_LOCATION_LENGTH ->
                "Location must not exceed $MAX_LOCATION_LENGTH characters."
            else -> null
        }
    }
}
