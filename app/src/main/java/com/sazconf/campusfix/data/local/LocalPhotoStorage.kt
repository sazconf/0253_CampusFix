package com.sazconf.campusfix.data.local

import android.content.Context
import android.net.Uri
import com.sazconf.campusfix.core.common.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

interface LocalPhotoStorage {
    suspend fun persistFromContentUri(sourceUri: Uri): Resource<String>
    suspend fun deletePhoto(localPath: String?): Boolean
    fun resolveExistingFile(localPath: String?): File?
    fun isManagedPath(localPath: String?): Boolean
    suspend fun cleanupOrphanedPhotos(
        referencedPaths: Set<String>,
        minAgeMillis: Long = DEFAULT_ORPHAN_MIN_AGE_MS
    ): Int = 0

    companion object {
        const val DEFAULT_ORPHAN_MIN_AGE_MS: Long = 10L * 60L * 1000L
    }
}

/**
 * Manages copying selected photos into Android app-private storage (filesDir/draft_photos),
 * enforcing JPEG/PNG/WebP content validation and the 5 MB limit, and safely cleaning them up.
 */
class AppPrivatePhotoStorage(
    context: Context
) : LocalPhotoStorage {

    private val appContext = context.applicationContext
    private val photosDir: File by lazy {
        File(appContext.filesDir, PHOTOS_DIR_NAME).apply {
            if (!exists()) {
                mkdirs()
            }
        }
    }

    override suspend fun persistFromContentUri(sourceUri: Uri): Resource<String> = withContext(Dispatchers.IO) {
        val tempFile = File(photosDir, "tmp_${UUID.randomUUID()}.bin")
        try {
            val inputStream = appContext.contentResolver.openInputStream(sourceUri)
                ?: return@withContext Resource.Error("Unable to open the selected image.")

            val headerBuffer = ByteArray(12)
            var headerBytesRead = 0
            var totalBytes = 0L
            var exceededMaxSize = false

            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > PhotoValidator.MAX_PHOTO_BYTES) {
                            exceededMaxSize = true
                            break
                        }
                        if (headerBytesRead < headerBuffer.size) {
                            val toCopy = minOf(read, headerBuffer.size - headerBytesRead)
                            System.arraycopy(buffer, 0, headerBuffer, headerBytesRead, toCopy)
                            headerBytesRead += toCopy
                        }
                        output.write(buffer, 0, read)
                    }
                    if (!exceededMaxSize) {
                        output.flush()
                    }
                }
            }

            if (exceededMaxSize) {
                tempFile.delete()
                return@withContext Resource.Error("Photo must be 5 MB or smaller.")
            }

            val validation = PhotoValidator.validate(
                headerBytes = headerBuffer.copyOf(headerBytesRead),
                sizeBytes = totalBytes
            )
            when (validation) {
                is PhotoValidationResult.Invalid -> {
                    tempFile.delete()
                    Resource.Error(validation.message)
                }
                is PhotoValidationResult.Valid -> {
                    val targetFile = File(
                        photosDir,
                        "draft_${UUID.randomUUID()}.${validation.format.extension}"
                    )
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    Resource.Success(targetFile.absolutePath)
                }
            }
        } catch (_: SecurityException) {
            tempFile.delete()
            Resource.Error("Permission denied while reading the selected photo.")
        } catch (_: IOException) {
            tempFile.delete()
            Resource.Error("Failed to save the selected photo to local storage.")
        } catch (exception: Exception) {
            tempFile.delete()
            Resource.Error(exception.localizedMessage ?: "Unexpected error while processing photo.")
        }
    }

    override suspend fun deletePhoto(localPath: String?): Boolean = withContext(Dispatchers.IO) {
        if (!isManagedPath(localPath)) return@withContext false
        val file = File(localPath!!)
        if (file.exists() && file.isFile) {
            file.delete()
        } else {
            false
        }
    }

    override fun resolveExistingFile(localPath: String?): File? {
        if (localPath.isNullOrBlank()) return null
        val file = File(localPath)
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    override fun isManagedPath(localPath: String?): Boolean {
        if (localPath.isNullOrBlank()) return false
        return runCatching {
            val baseCanonical = photosDir.canonicalPath
            val targetCanonical = File(localPath).canonicalPath
            targetCanonical.startsWith(baseCanonical + File.separator)
        }.getOrDefault(false)
    }

    override suspend fun cleanupOrphanedPhotos(
        referencedPaths: Set<String>,
        minAgeMillis: Long
    ): Int = withContext(Dispatchers.IO) {
        if (!photosDir.exists() || !photosDir.isDirectory) return@withContext 0
        val referencedCanonical = referencedPaths.mapNotNull { path ->
            runCatching { File(path).canonicalPath }.getOrNull()
        }.toSet()

        val cutoffMillis = System.currentTimeMillis() - minAgeMillis.coerceAtLeast(0L)
        var deletedCount = 0
        photosDir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return@forEach
            if (canonical !in referencedCanonical && file.lastModified() <= cutoffMillis) {
                if (file.delete()) {
                    deletedCount += 1
                }
            }
        }
        deletedCount
    }

    companion object {
        private const val PHOTOS_DIR_NAME = "draft_photos"
    }
}
