package com.sazconf.campusfix.feature.technician

/**
 * Client-side validation for Technician completion report submission (FR-024)
 * aligned with CompletionWorkflowService.php.
 */
object TechnicianValidator {
    const val MIN_REMARK_LENGTH = 2
    const val MAX_REMARK_LENGTH = 5000

    fun validateCompletionRemark(remark: String): String? {
        val trimmed = remark.trim()
        return when {
            trimmed.isEmpty() -> "Completion remark is required."
            trimmed.length < MIN_REMARK_LENGTH ->
                "Completion remark must be at least $MIN_REMARK_LENGTH characters."
            trimmed.length > MAX_REMARK_LENGTH ->
                "Completion remark must not exceed $MAX_REMARK_LENGTH characters."
            else -> null
        }
    }

    fun validateCompletionPhoto(photoPath: String?): String? {
        return if (photoPath.isNullOrBlank()) {
            "A completion photo is required before submitting."
        } else {
            null
        }
    }
}
