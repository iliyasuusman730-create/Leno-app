package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object MediaSaveHelper {

    suspend fun saveImageToGallery(
        context: Context,
        imageSource: String? = null,
        @DrawableRes drawableResId: Int? = null,
        fileNamePrefix: String = "Leno_Photo"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeBitmap(context, imageSource, drawableResId)
                ?: return@withContext Result.failure(Exception("Could not load image to save."))

            val displayName = "${fileNamePrefix}_${System.currentTimeMillis()}.jpg"
            val jpegBytes = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                out.toByteArray()
            }
            bitmap.recycle()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Leno")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(Exception("Unable to create gallery entry."))

                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jpegBytes)
                        stream.flush()
                    } ?: throw Exception("Failed to write image stream.")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Result.success("Saved to Gallery (Pictures/Leno)")
                } catch (e: Exception) {
                    try {
                        resolver.delete(uri, null, null)
                    } catch (_: Exception) {}
                    Result.failure(e)
                }
            } else {
                try {
                    @Suppress("DEPRECATION")
                    val picturesDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "Leno"
                    )
                    if (!picturesDir.exists()) picturesDir.mkdirs()
                    val destFile = File(picturesDir, displayName)
                    FileOutputStream(destFile).use { out ->
                        out.write(jpegBytes)
                        out.flush()
                    }
                    @Suppress("DEPRECATION")
                    val scanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                        data = Uri.fromFile(destFile)
                    }
                    context.sendBroadcast(scanIntent)
                    Result.success("Saved to Gallery (Pictures/Leno)")
                } catch (_: SecurityException) {
                    // Android 9 or restricted device without legacy storage permission: save locally and open share/save sheet
                    val cacheDir = File(context.cacheDir, "shared_media").apply { mkdirs() }
                    val shareFile = File(cacheDir, displayName)
                    FileOutputStream(shareFile).use { it.write(jpegBytes) }
                    val uri = try {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
                    } catch (_: Exception) {
                        Uri.fromFile(shareFile)
                    }
                    withContext(Dispatchers.Main) {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/jpeg"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Save or Share Image").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    }
                    Result.success("Opened share & save sheet")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeBitmap(
        context: Context,
        imageSource: String?,
        @DrawableRes drawableResId: Int?
    ): Bitmap? {
        if (drawableResId != null) {
            return BitmapFactory.decodeResource(context.resources, drawableResId)
        }
        val src = imageSource?.trim().orEmpty()
        if (src.isBlank()) return null

        return when {
            src.startsWith("data:", ignoreCase = true) -> {
                val base64Part = src.substringAfter("base64,", "")
                if (base64Part.isBlank()) return null
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            src.startsWith("http://", ignoreCase = true) || src.startsWith("https://", ignoreCase = true) -> {
                val conn = (URL(src).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                }
                try {
                    conn.inputStream.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                } finally {
                    conn.disconnect()
                }
            }
            src.startsWith("android.resource://", ignoreCase = true) -> {
                val resName = src.substringAfterLast("/")
                val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                if (resId != 0) BitmapFactory.decodeResource(context.resources, resId) else null
            }
            src.startsWith("content://", ignoreCase = true) -> {
                context.contentResolver.openInputStream(Uri.parse(src))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
            src.startsWith("file://", ignoreCase = true) -> {
                val path = Uri.parse(src).path ?: return null
                BitmapFactory.decodeFile(path)
            }
            else -> {
                val file = File(src)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
            }
        }
    }

    data class FileAttachmentOpenOutcome(
        val openedExternally: Boolean = false,
        val savedToDownloads: Boolean = false,
        val textPreview: String? = null,
        val imageUrl: String? = null,
        val message: String = ""
    )

    fun guessMimeType(fileName: String, explicitMime: String? = null): String {
        val cleanExplicit = explicitMime?.trim().orEmpty()
        if (cleanExplicit.isNotBlank() && cleanExplicit != "application/octet-stream") {
            return cleanExplicit
        }
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "txt", "md", "csv" -> "text/plain"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> cleanExplicit.ifBlank { "application/octet-stream" }
        }
    }

    suspend fun openOrSaveAttachment(
        context: Context,
        fileName: String,
        source: String,
        forceSaveToDownloads: Boolean = false
    ): Result<FileAttachmentOpenOutcome> = withContext(Dispatchers.IO) {
        try {
            val cleanSource = source.trim()
            if (cleanSource.isBlank()) {
                return@withContext Result.failure(Exception("Attachment link is missing."))
            }
            val safeName = fileName.ifBlank { "attachment.bin" }
                .replace(Regex("[^A-Za-z0-9._-]"), "_")

            if (cleanSource.startsWith("data:", ignoreCase = true)) {
                val commaIdx = cleanSource.indexOf(',')
                if (commaIdx <= 4) {
                    return@withContext Result.failure(Exception("Invalid attachment format."))
                }
                val header = cleanSource.substring(5, commaIdx)
                val rawMime = header.substringBefore(';').trim()
                val resolvedMime = guessMimeType(safeName, rawMime)
                val payload = cleanSource.substring(commaIdx + 1)
                val bytes = if (header.contains(";base64", ignoreCase = true)) {
                    Base64.decode(payload, Base64.DEFAULT)
                } else {
                    Uri.decode(payload).toByteArray(Charsets.UTF_8)
                }

                if (!forceSaveToDownloads && resolvedMime.startsWith("image/", ignoreCase = true)) {
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(imageUrl = cleanSource)
                    )
                }
                if (!forceSaveToDownloads &&
                    (resolvedMime.startsWith("text/", ignoreCase = true) || resolvedMime.contains("json", ignoreCase = true))
                ) {
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(textPreview = String(bytes, Charsets.UTF_8))
                    )
                }

                if (forceSaveToDownloads) {
                    val savedMsg = writeBytesToDownloads(context, safeName, resolvedMime, bytes)
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(savedToDownloads = true, message = savedMsg)
                    )
                }

                val cacheDir = File(context.cacheDir, "shared_media").apply { mkdirs() }
                val cacheFile = File(cacheDir, safeName)
                FileOutputStream(cacheFile).use { it.write(bytes) }
                val contentUri = try {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
                } catch (_: Exception) {
                    Uri.fromFile(cacheFile)
                }

                val opened = withContext(Dispatchers.Main) {
                    try {
                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(contentUri, resolvedMime)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(viewIntent)
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (opened) {
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(openedExternally = true, message = "Opening $safeName")
                    )
                }
                val savedMsg = writeBytesToDownloads(context, safeName, resolvedMime, bytes)
                return@withContext Result.success(
                    FileAttachmentOpenOutcome(
                        savedToDownloads = true,
                        message = "$savedMsg (no viewer app found on device)"
                    )
                )
            }

            val parsed = Uri.parse(cleanSource)
            val scheme = parsed.scheme?.lowercase().orEmpty()
            if (scheme == "http" || scheme == "https" || scheme == "content") {
                if (forceSaveToDownloads && scheme == "content") {
                    val bytes = context.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
                        ?: return@withContext Result.failure(Exception("Cannot read selected file."))
                    val mime = guessMimeType(safeName, context.contentResolver.getType(parsed))
                    val savedMsg = writeBytesToDownloads(context, safeName, mime, bytes)
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(savedToDownloads = true, message = savedMsg)
                    )
                }
                val resolvedMime = guessMimeType(safeName)
                val opened = withContext(Dispatchers.Main) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            if (scheme == "content") {
                                setDataAndType(parsed, resolvedMime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            } else {
                                data = parsed
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        context.startActivity(intent)
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (opened) {
                    return@withContext Result.success(
                        FileAttachmentOpenOutcome(openedExternally = true, message = "Opening $safeName")
                    )
                }
                return@withContext Result.failure(Exception("No app available to open $safeName"))
            }

            val localPath = if (scheme == "file") parsed.path.orEmpty() else cleanSource
            val localFile = File(localPath)
            if (!localFile.exists() || !localFile.canRead()) {
                return@withContext Result.failure(Exception("Attachment unavailable locally: $safeName"))
            }
            val bytes = localFile.readBytes()
            val resolvedMime = guessMimeType(safeName)
            if (forceSaveToDownloads) {
                val savedMsg = writeBytesToDownloads(context, safeName, resolvedMime, bytes)
                return@withContext Result.success(
                    FileAttachmentOpenOutcome(savedToDownloads = true, message = savedMsg)
                )
            }
            val contentUri = try {
                val cacheDir = File(context.cacheDir, "shared_media").apply { mkdirs() }
                val cacheFile = File(cacheDir, safeName)
                FileOutputStream(cacheFile).use { it.write(bytes) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            } catch (_: Exception) {
                Uri.fromFile(localFile)
            }
            val opened = withContext(Dispatchers.Main) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, resolvedMime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                } catch (_: Exception) {
                    false
                }
            }
            if (opened) {
                Result.success(FileAttachmentOpenOutcome(openedExternally = true, message = "Opening $safeName"))
            } else {
                val savedMsg = writeBytesToDownloads(context, safeName, resolvedMime, bytes)
                Result.success(FileAttachmentOpenOutcome(savedToDownloads = true, message = savedMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeBytesToDownloads(
        context: Context,
        fileName: String,
        mime: String,
        bytes: ByteArray
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (destUri != null) {
                resolver.openOutputStream(destUri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                return "Saved $fileName to Downloads"
            }
        }
        val outFile = File(context.filesDir, fileName)
        outFile.writeBytes(bytes)
        return "Saved $fileName locally"
    }
}
