package com.sazconf.campusfix.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoValidatorTest {

    @Test
    fun validate_acceptsJpegPngAndWebpWithinLimit() {
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
        )
        val webpHeader = "RIFF1234WEBP".toByteArray()

        val jpegResult = PhotoValidator.validate(jpegHeader, 1024L)
        val pngResult = PhotoValidator.validate(pngHeader, PhotoValidator.MAX_PHOTO_BYTES)
        val webpResult = PhotoValidator.validate(webpHeader, 2048L)

        assertTrue(jpegResult is PhotoValidationResult.Valid)
        assertEquals("image/jpeg", (jpegResult as PhotoValidationResult.Valid).format.mimeType)

        assertTrue(pngResult is PhotoValidationResult.Valid)
        assertEquals("image/png", (pngResult as PhotoValidationResult.Valid).format.mimeType)

        assertTrue(webpResult is PhotoValidationResult.Valid)
        assertEquals("image/webp", (webpResult as PhotoValidationResult.Valid).format.mimeType)
    }

    @Test
    fun validate_rejectsOversizedAndEmptyPhotos() {
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )

        val emptyResult = PhotoValidator.validate(ByteArray(0), 0L)
        assertTrue(emptyResult is PhotoValidationResult.Invalid)

        val oversizedResult = PhotoValidator.validate(pngHeader, PhotoValidator.MAX_PHOTO_BYTES + 1L)
        assertTrue(oversizedResult is PhotoValidationResult.Invalid)
        assertTrue((oversizedResult as PhotoValidationResult.Invalid).message.contains("5 MB"))
    }

    @Test
    fun validate_rejectsUnsupportedContentHeaders() {
        val textBytes = "<?php echo 'hack'; ?>".toByteArray()
        val gifBytes = "GIF89a123456".toByteArray()

        val textResult = PhotoValidator.validate(textBytes, textBytes.size.toLong())
        val gifResult = PhotoValidator.validate(gifBytes, gifBytes.size.toLong())

        assertTrue(textResult is PhotoValidationResult.Invalid)
        assertTrue(gifResult is PhotoValidationResult.Invalid)
    }
}
