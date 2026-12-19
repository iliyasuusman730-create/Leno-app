package com.example.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Service to manage uploading and accessing media assets in Firebase Cloud Storage.
 */
class FirebaseStorageService(
    storageInstance: FirebaseStorage? = null
) {
    companion object {
        private const val TAG = "FirebaseStorageService"

        /**
         * Global flag tracking if Firebase Cloud Storage is provisioned on the backend.
         * Default is false to prevent StorageException 404 (Object does not exist at location)
         * when Cloud Storage is unprovisioned on this Firebase project.
         */
        @Volatile
        var isStorageProvisioned: Boolean = false

        private fun logW(msg: String) {
            try {
                Log.w(TAG, msg)
            } catch (_: Throwable) {
                // Ignore in JVM tests without Android logger
            }
        }

        private fun logE(msg: String, tr: Throwable? = null) {
            try {
                Log.e(TAG, msg, tr)
            } catch (_: Throwable) {
                // Ignore in JVM tests without Android logger
            }
        }
    }

    private val explicitStorage: FirebaseStorage? = storageInstance

    private fun resolveStorage(): FirebaseStorage? = explicitStorage ?: if (isStorageProvisioned) {
        try {
            FirebaseStorage.getInstance()
        } catch (e: Throwable) {
            logW("Firebase Storage not initialized: ${e.message}")
            null
        }
    } else null

    /**
     * Uploads an image from an Android content Uri to Firebase Storage.
     * Returns the download URL string upon successful upload.
     */
    suspend fun uploadChatImage(
        uri: Uri,
        context: Context,
        chatId: String = "",
        fileName: String? = null,
        lowDataMode: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = stream?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Cannot read image from Uri"))

            val maxDim = if (lowDataMode) 540 else 850
            val quality = if (lowDataMode) 42 else 65
            val compressedBytes = compressImageBytes(bytes, maxDimension = maxDim, quality = quality)
            val finalName = fileName ?: "img_${UUID.randomUUID()}.jpg"
            val path = if (chatId.isNotBlank()) "chat_images/$chatId/$finalName" else "chat_images/$finalName"

            uploadBytesToStorage(compressedBytes, path)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload image from Uri: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads an image File to Firebase Storage.
     * Returns the download URL string.
     */
    suspend fun uploadChatImageFile(
        file: File,
        chatId: String = "",
        fileName: String? = null,
        lowDataMode: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("File does not exist: ${file.absolutePath}"))
            }
            val bytes = file.readBytes()
            val maxDim = if (lowDataMode) 540 else 850
            val quality = if (lowDataMode) 42 else 65
            val compressedBytes = compressImageBytes(bytes, maxDimension = maxDim, quality = quality)
            val finalName = fileName ?: "img_${UUID.randomUUID()}.jpg"
            val path = if (chatId.isNotBlank()) "chat_images/$chatId/$finalName" else "chat_images/$finalName"

            uploadBytesToStorage(compressedBytes, path)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload file to storage: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a compressed user avatar from a content Uri so it renders across all devices.
     */
    suspend fun uploadProfileAvatarUri(
        uri: Uri,
        context: Context,
        userId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = stream?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Cannot read selected avatar image"))

            var compressed = compressImageBytes(bytes, maxDimension = 360, quality = 72)
            if (compressed.size > 180 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 280, quality = 58)
            }
            val path = "avatars/${userId.ifBlank { UUID.randomUUID().toString() }}_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path)
        } catch (e: Exception) {
            logE("Failed to upload avatar from Uri: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a compressed user avatar File so it renders across all devices.
     */
    suspend fun uploadProfileAvatarFile(
        file: File,
        userId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("Avatar file does not exist"))
            }
            val bytes = file.readBytes()
            var compressed = compressImageBytes(bytes, maxDimension = 360, quality = 72)
            if (compressed.size > 180 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 280, quality = 58)
            }
            val path = "avatars/${userId.ifBlank { UUID.randomUUID().toString() }}_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path)
        } catch (e: Exception) {
            logE("Failed to upload avatar file: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a compressed class cover image from a content Uri so students on all devices can view it.
     */
    suspend fun uploadClassCoverUri(
        uri: Uri,
        context: Context,
        classId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = stream?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Cannot read selected class cover image"))

            var compressed = compressImageBytes(bytes, maxDimension = 900, quality = 68)
            if (compressed.size > 240 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 720, quality = 56)
            }
            val path = "classes/${classId.ifBlank { UUID.randomUUID().toString() }}/cover_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload class cover from Uri: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a compressed Community post image from a content Uri so it displays reliably across devices.
     */
    suspend fun uploadCommunityPostImage(
        uri: Uri,
        context: Context,
        postId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = stream?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Cannot read selected post photo"))

            var compressed = compressImageBytes(bytes, maxDimension = 920, quality = 68)
            if (compressed.size > 240 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 720, quality = 56)
            }
            val safeId = postId.ifBlank { UUID.randomUUID().toString() }
            val path = "community_posts/$safeId/photo_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload community post image: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Validates and uploads a short Community educational video (30s–1m, MP4/MOV/WebM, max 25 MB)
     * to Firebase Cloud Storage so it streams reliably across all devices.
     * Never saves device-local paths into Firestore.
     */
    suspend fun uploadCommunityPostVideo(
        uri: Uri,
        context: Context,
        postId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isStorageProvisioned && explicitStorage == null) {
            return@withContext Result.failure(
                Exception("Video uploads require Firebase Cloud Storage to be enabled. Please share a photo or text post for now.")
            )
        }
        val maxVideoBytes = 25L * 1024L * 1024L
        var tempVideoFile: File? = null
        try {
            val mime = context.contentResolver.getType(uri)?.lowercase()?.trim().orEmpty()
            val supportedMimes = setOf(
                "video/mp4",
                "video/quicktime",
                "video/webm",
                "video/3gpp",
                "video/x-m4v"
            )
            if (mime.isNotBlank() && !mime.startsWith("video/")) {
                return@withContext Result.failure(Exception("Unsupported file type. Please select an MP4, MOV, or WebM video."))
            }
            if (mime.isNotBlank() && mime !in supportedMimes && !mime.startsWith("video/")) {
                return@withContext Result.failure(Exception("Unsupported video format ($mime). Please use MP4, MOV, or WebM."))
            }

            val declaredSize = try {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            } catch (_: Exception) {
                -1L
            }
            if (declaredSize > maxVideoBytes) {
                val mb = String.format(java.util.Locale.US, "%.1f", declaredSize / (1024.0 * 1024.0))
                return@withContext Result.failure(Exception("Video is $mb MB. Maximum allowed size is 25 MB."))
            }

            val ext = when (mime) {
                "video/quicktime" -> "mov"
                "video/webm" -> "webm"
                "video/3gpp" -> "3gp"
                else -> "mp4"
            }
            val safeMime = if (mime in supportedMimes) mime else "video/mp4"
            val safeId = postId.ifBlank { UUID.randomUUID().toString() }
            val videoDir = File(context.cacheDir, "community_videos_tmp").apply { mkdirs() }
            val localFile = File(videoDir, "video_${safeId}_${System.currentTimeMillis()}.$ext")
            tempVideoFile = localFile

            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            if (stream == null) {
                return@withContext Result.failure(Exception("Cannot read selected video file."))
            }

            var totalCopied = 0L
            stream.use { input ->
                localFile.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalCopied += read
                        if (totalCopied > maxVideoBytes) {
                            return@withContext Result.failure(Exception("Video exceeds the 25 MB upload limit. Please select or trim a smaller clip."))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalCopied <= 0L) {
                return@withContext Result.failure(Exception("Selected video file is empty."))
            }

            val activeStorage = resolveStorage() ?: try {
                FirebaseStorage.getInstance()
            } catch (e: Throwable) {
                logW("Firebase Storage unavailable for video upload: ${e.message}")
                null
            } ?: return@withContext Result.failure(
                Exception("Cloud Storage is not configured yet. Please check Firebase Storage setup before uploading videos.")
            )

            val path = "community_posts/$safeId/video_${System.currentTimeMillis()}.$ext"
            val metadata = StorageMetadata.Builder()
                .setContentType(safeMime)
                .build()
            val uploadTask = activeStorage.reference.child(path)
                .putFile(Uri.fromFile(localFile), metadata)
                .await()
            val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
            isStorageProvisioned = true
            Result.success(downloadUrl)
        } catch (e: Exception) {
            logE("Failed to upload community post video: ${e.message}", e)
            Result.failure(
                Exception("Could not upload video to cloud storage. Check your internet connection or Firebase Storage permissions and try again.")
            )
        } finally {
            try {
                tempVideoFile?.delete()
            } catch (_: Exception) {}
        }
    }

    /**
     * Uploads a compressed class cover File so students on all devices can view it.
     */
    suspend fun uploadClassCoverFile(
        file: File,
        classId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("Class cover file does not exist"))
            }
            val bytes = file.readBytes()
            var compressed = compressImageBytes(bytes, maxDimension = 900, quality = 68)
            if (compressed.size > 240 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 720, quality = 56)
            }
            val path = "classes/${classId.ifBlank { UUID.randomUUID().toString() }}/cover_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload class cover file: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a compressed teacher credential/certificate photo File so admins on any device can inspect it.
     */
    suspend fun uploadTeacherCredentialFile(
        file: File,
        userId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("Credential photo file does not exist"))
            }
            val bytes = file.readBytes()
            var compressed = compressImageBytes(bytes, maxDimension = 960, quality = 68)
            if (compressed.size > 220 * 1024) {
                compressed = compressImageBytes(compressed, maxDimension = 720, quality = 56)
            }
            val safeUid = userId.ifBlank { UUID.randomUUID().toString() }
            val path = "teacher_credentials/${safeUid}_${System.currentTimeMillis()}.jpg"
            uploadBytesToStorage(compressed, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload teacher credential file: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a teacher verification document (PDF, doc, txt, or image) to Firebase Storage,
     * falling back to a compact inline data URI when Cloud Storage is unprovisioned.
     */
    suspend fun uploadTeacherCredentialDocument(
        file: File,
        originalFileName: String,
        mimeType: String = "application/octet-stream",
        userId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists() || !file.canRead()) {
                return@withContext Result.failure(Exception("Selected credential document could not be found."))
            }
            val rawBytes = file.readBytes()
            val resolvedMime = mimeType.trim().ifBlank { "application/octet-stream" }
            val isImage = resolvedMime.startsWith("image/", ignoreCase = true) ||
                originalFileName.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp")

            val safeUid = userId.ifBlank { UUID.randomUUID().toString() }
            val safeName = originalFileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "credential" }

            if (isImage) {
                var compressed = compressImageBytes(rawBytes, maxDimension = 960, quality = 65)
                if (compressed.size > 220 * 1024) {
                    compressed = compressImageBytes(compressed, maxDimension = 720, quality = 54)
                }
                val path = "teacher_credentials/$safeUid/${UUID.randomUUID().toString().take(8)}_$safeName.jpg"
                return@withContext uploadBytesToStorage(compressed, path, maxInlineBytes = 240 * 1024)
            }

            val storageRef = if (isStorageProvisioned) resolveStorage()?.reference else null
            val path = "teacher_credentials/$safeUid/${UUID.randomUUID().toString().take(8)}_$safeName"
            if (storageRef != null) {
                try {
                    val metadata = StorageMetadata.Builder()
                        .setContentType(resolvedMime)
                        .build()
                    val uploadTask = storageRef.child(path).putBytes(rawBytes, metadata).await()
                    val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
                    return@withContext Result.success(downloadUrl)
                } catch (e: Exception) {
                    isStorageProvisioned = false
                    logW("Firebase Storage credential doc upload fallback: ${e.message}")
                }
            }

            // Keep inline base64 document <= 320 KB so Firestore teacherApplications stays well under 1 MiB.
            if (rawBytes.size > 320 * 1024) {
                return@withContext Result.failure(
                    Exception("Document '${originalFileName}' is ${rawBytes.size / 1024} KB. Please attach a file under 320 KB (or compress the PDF).")
                )
            }
            val base64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            Result.success("data:$resolvedMime;base64,$base64")
        } catch (e: Exception) {
            logE("Failed to upload teacher credential document: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Internal helper to upload compressed bytes to Firebase Storage and retrieve the download URL.
     * If Firebase Storage is unavailable, falls back to a base64 Data URL capped <= maxInlineBytes so Firestore stays under 1 MiB.
     */
    suspend fun uploadBytesToStorage(
        bytes: ByteArray,
        path: String,
        maxInlineBytes: Int = 650 * 1024
    ): Result<String> = withContext(Dispatchers.IO) {
        val storageRef = if (isStorageProvisioned) resolveStorage()?.reference?.child(path) else null
        if (storageRef != null) {
            try {
                val metadata = StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .build()

                val uploadTask = storageRef.putBytes(bytes, metadata).await()
                val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
                return@withContext Result.success(downloadUrl)
            } catch (e: Exception) {
                isStorageProvisioned = false
                Log.w(TAG, "Firebase Storage upload error, using resilient data URL fallback: ${e.message}")
            }
        }
        var finalBytes = bytes
        if (finalBytes.size > maxInlineBytes) {
            finalBytes = compressImageBytes(finalBytes, maxDimension = 680, quality = 48)
        }
        if (finalBytes.size > maxInlineBytes) {
            finalBytes = compressImageBytes(finalBytes, maxDimension = 500, quality = 38)
        }
        if (finalBytes.size > maxInlineBytes) {
            return@withContext Result.failure(
                Exception("Image is ${(finalBytes.size / 1024)} KB after compression. Enable Cloud Storage or choose a smaller image (<= ${maxInlineBytes / 1024} KB).")
            )
        }
        val base64 = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
        Result.success("data:image/jpeg;base64,$base64")
    }

    /**
     * Uploads a voice note audio file to Firebase Storage.
     * If Firebase Storage is unavailable or unprovisioned, returns a compact base64 data URL (<= 650 KB).
     */
    suspend fun uploadVoiceNoteFile(
        file: File,
        chatId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val mime = if (file.name.endsWith(".wav", ignoreCase = true)) "audio/wav" else "audio/mp4"
        val storageRef = if (isStorageProvisioned) resolveStorage()?.reference else null
        val fileName = "voice_${UUID.randomUUID().toString().take(12)}_${file.name}"
        val path = if (chatId.isNotBlank()) "chats/$chatId/voice_notes/$fileName" else "voice_notes/$fileName"

        if (storageRef != null) {
            try {
                val metadata = StorageMetadata.Builder()
                    .setContentType(mime)
                    .build()
                val uploadTask = storageRef.child(path).putFile(Uri.fromFile(file), metadata).await()
                val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
                return@withContext Result.success(downloadUrl)
            } catch (e: Exception) {
                isStorageProvisioned = false
                Log.w(TAG, "Firebase Storage voice note upload error, using resilient data URL fallback: ${e.message}")
            }
        }
        return@withContext try {
            val bytes = file.readBytes()
            val maxInlineBytes = 650 * 1024
            if (bytes.size > maxInlineBytes) {
                return@withContext Result.failure(
                    Exception("Voice note is ${(bytes.size / 1024)} KB, exceeding the 650 KB inline transfer limit.")
                )
            }
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success("data:$mime;base64,$base64")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads a lesson photo/diagram from an Android content Uri so students on all devices can view it.
     * Falls back to a compact compressed JPEG data URL (max 900px, 65% quality) if Cloud Storage is unprovisioned.
     */
    suspend fun uploadLessonImage(
        uri: Uri,
        context: Context,
        classId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = stream?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Cannot read selected image"))

            val compressedBytes = compressImageBytes(bytes, maxDimension = 760, quality = 60)
            val finalName = "lesson_img_${UUID.randomUUID()}.jpg"
            val path = if (classId.isNotBlank()) "lessons/$classId/images/$finalName" else "lessons/images/$finalName"

            uploadBytesToStorage(compressedBytes, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload lesson image from Uri: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a lesson whiteboard/camera File so students on all devices can view it.
     */
    suspend fun uploadLessonImageFile(
        file: File,
        classId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("Image file does not exist"))
            }
            val bytes = file.readBytes()
            val compressedBytes = compressImageBytes(bytes, maxDimension = 1080, quality = 72)
            val finalName = "lesson_wb_${UUID.randomUUID()}.jpg"
            val path = if (classId.isNotBlank()) "lessons/$classId/images/$finalName" else "lessons/images/$finalName"

            uploadBytesToStorage(compressedBytes, path, maxInlineBytes = 250 * 1024)
        } catch (e: Exception) {
            logE("Failed to upload lesson image file: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a lesson attachment file (PDF, slides, worksheet, doc) to Cloud Storage, or embeds
     * compact files (<= 350 KB) as a base64 data URL so students on any device can open it.
     */
    suspend fun uploadLessonFile(
        uri: Uri,
        context: Context,
        fileName: String,
        classId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Unable to read selected file"))

            val storageRef = if (isStorageProvisioned) resolveStorage()?.reference else null
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val path = if (classId.isNotBlank()) {
                "lessons/$classId/files/${UUID.randomUUID().toString().take(8)}_$safeName"
            } else {
                "lessons/files/${UUID.randomUUID().toString().take(8)}_$safeName"
            }

            if (storageRef != null) {
                try {
                    val metadata = StorageMetadata.Builder()
                        .setContentType(mime)
                        .build()
                    val uploadTask = storageRef.child(path).putBytes(bytes, metadata).await()
                    val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
                    return@withContext Result.success(downloadUrl)
                } catch (e: Exception) {
                    isStorageProvisioned = false
                    logW("Firebase Storage file upload fallback: ${e.message}")
                }
            }

            // Without Cloud Storage, Firestore document size is capped at 1 MiB.
            // Keep inline base64 attachments safely <= 350 KB (~470 KB base64).
            if (bytes.size > 350 * 1024) {
                return@withContext Result.failure(
                    Exception("File is ${(bytes.size / 1024)} KB. Files over 350 KB require Cloud Storage enabled; please attach a smaller PDF/doc or share a link.")
                )
            }
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success("data:$mime;base64,$base64")
        } catch (e: Exception) {
            logE("Failed to upload lesson file: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun compressImageBytes(bytes: ByteArray, maxDimension: Int = 1024, quality: Int = 75): ByteArray {
        return try {
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
            val oriented = applyExifOrientation(decoded, bytes)
            val width = oriented.width
            val height = oriented.height

            val scaledBitmap = if (width > maxDimension || height > maxDimension) {
                val ratio = width.toFloat() / height.toFloat()
                val (newWidth, newHeight) = if (width > height) {
                    maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
                } else {
                    (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
                }
                val scaled = Bitmap.createScaledBitmap(oriented, newWidth, newHeight, true)
                if (scaled !== oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }

            val baos = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            scaledBitmap.recycle()
            baos.toByteArray()
        } catch (e: Exception) {
            logW("Error compressing image bytes: ${e.message}")
            bytes
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, rawBytes: ByteArray): Bitmap {
        return try {
            val exif = ExifInterface(ByteArrayInputStream(rawBytes))
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) {
                bitmap.recycle()
            }
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }
}
