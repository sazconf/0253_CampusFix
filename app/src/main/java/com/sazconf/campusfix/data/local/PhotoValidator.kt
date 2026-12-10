package com.sazconf.campusfix.data.local

data class ValidatedImageFormat(
    val mimeType: String,
    val extension: String
)

sealed class PhotoValidationResult {
    data class Valid(val format: ValidatedImageFormat) : PhotoValidationResult()
    data class Invalid(val message: String) : PhotoValidationResult()
}

/**
 * Validates photo uploads and local draft images against CampusFix SRS Section 15 rules:
 * JPEG, PNG, or WebP magic-byte image content, non-empty, and <= 5 MB (5,242,880 bytes).
 */
object PhotoValidator {
    const val MAX_PHOTO_BYTES: Long = 5L * 1024L * 1024L

    val JPEG = ValidatedImageFormat(mimeType = "image/jpeg", extension = "jpg")
    val PNG = ValidatedImageFormat(mimeType = "image/png", extension = "png")
    val WEBP = ValidatedImageFormat(mimeType = "image/webp", extension = "webp")

    fun validate(headerBytes: ByteArray, sizeBytes: Long): PhotoValidationResult {
        if (sizeBytes <= 0L || headerBytes.isEmpty()) {
            return PhotoValidationResult.Invalid("Selected photo file is empty.")
        }
        if (sizeBytes > MAX_PHOTO_BYTES) {
            return PhotoValidationResult.Invalid("Photo must be 5 MB or smaller.")
        }

        val format = detectFormat(headerBytes)
            ?: return PhotoValidationResult.Invalid("Unsupported image format. Please choose a JPEG, PNG, or WebP photo.")

        return PhotoValidationResult.Valid(format)
    }

    fun detectFormat(bytes: ByteArray): ValidatedImageFormat? {
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return JPEG
        }

        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return PNG
        }

        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return WEBP
        }

        return null
    }

    fun mimeTypeForExtension(extension: String): String = when (extension.lowercase()) {
        "jpg", "jpeg" -> JPEG.mimeType
        "png" -> PNG.mimeType
        "webp" -> WEBP.mimeType
        else -> "application/octet-stream"
    }
}
