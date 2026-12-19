package com.pouchly.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.pouchly.app.core.config.AppConfig
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object FileUtils {

    data class ReadAttachmentResult(
        val id: String,
        val name: String,
        val mimeType: String,
        val isImage: Boolean,
        val localFilePath: String?,
        val contentText: String?,
        val byteSize: Long,
        val truncated: Boolean,
        val extensionBadge: String
    )

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024.0).roundToInt()} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun extensionOf(fileName: String): String {
        val idx = fileName.lastIndexOf('.')
        return if (idx in 0 until fileName.lastIndex) {
            fileName.substring(idx + 1).lowercase()
        } else {
            ""
        }
    }

    fun normalizeImageMimeType(name: String, rawMime: String?): String {
        val mime = rawMime?.lowercase()?.trim().orEmpty()
        if (mime == "image/jpg") return "image/jpeg"
        if (mime in AppConfig.SUPPORTED_IMAGE_MIMES) return mime
        return when (extensionOf(name)) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            else -> "image/jpeg"
        }
    }

    fun hasValidGifHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 6) return false
        val header = String(bytes, 0, 6, Charsets.US_ASCII)
        return header == "GIF87a" || header == "GIF89a"
    }

    fun isTextFile(name: String, mimeType: String?): Boolean {
        val ext = extensionOf(name)
        if (ext in AppConfig.TEXT_EXTENSIONS) return true
        val mime = mimeType?.lowercase().orEmpty()
        return mime.startsWith("text/") ||
            mime.contains("json") ||
            mime.contains("xml") ||
            mime.contains("javascript")
    }

    fun isImageFile(name: String, mimeType: String?): Boolean {
        val ext = extensionOf(name)
        if (ext in AppConfig.IMAGE_EXTENSIONS) return true
        return mimeType?.lowercase()?.startsWith("image/") == true
    }

    fun validateFileSize(bytes: Long): Boolean = bytes in 0..AppConfig.MAX_FILE_BYTES

    internal fun readBytesBounded(input: InputStream, maxBytes: Long): ByteArray {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw AppError.Validation(
                    "Ukuran file melebihi batas maksimal (${formatSize(maxBytes)})."
                )
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    internal fun readTextBounded(input: InputStream, maxChars: Int): Pair<String, Boolean> {
        val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
        val buffer = CharArray(4096)
        val sb = StringBuilder()
        var truncated = false
        while (true) {
            val remaining = (maxChars + 1) - sb.length
            if (remaining <= 0) {
                truncated = true
                break
            }
            val toRead = remaining.coerceAtMost(buffer.size)
            val count = reader.read(buffer, 0, toRead)
            if (count == -1) break
            sb.append(buffer, 0, count)
            if (sb.length > maxChars) {
                sb.setLength(maxChars)
                truncated = true
                break
            }
        }
        return sb.toString() to truncated
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "lampiran"
    }

    fun resolveFileSize(context: Context, uri: Uri): Long {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        return cursor.getLong(idx)
                    }
                }
            }
        return 0L
    }

    private fun attachmentsDir(context: Context): File =
        File(context.filesDir, AppConfig.ATTACHMENTS_DIR).apply { mkdirs() }

    /**
     * Reads a document or image safely from a content:// Uri with bounded RAM usage.
     * - Images are validated via magic bytes / bounds, downscaled/compressed, and stored
     *   in private internal storage (never embedded raw into Room SQLite).
     * - Text/code files are read as bounded UTF-8 chunks up to MAX_FILE_CHARS.
     */
    fun readFromUri(context: Context, uri: Uri): Result<ReadAttachmentResult> = runCatching {
        val id = UUID.randomUUID().toString()
        val name = resolveDisplayName(context, uri)
        val rawMime = context.contentResolver.getType(uri).orEmpty()
        val size = resolveFileSize(context, uri)
        val ext = extensionOf(name)
        val badge = ext.ifEmpty { if (rawMime.startsWith("image/")) "IMG" else "FILE" }
            .uppercase()
            .take(5)

        if (isImageFile(name, rawMime)) {
            if (size > AppConfig.MAX_IMAGE_BYTES) {
                throw AppError.Validation(
                    "$name terlalu besar (${formatSize(size)}). Batas maksimal gambar ${formatSize(AppConfig.MAX_IMAGE_BYTES)}."
                )
            }
            val mime = normalizeImageMimeType(name, rawMime)
            val savedFile = processAndSaveImage(context, uri, id, mime)
            return@runCatching ReadAttachmentResult(
                id = id,
                name = name,
                mimeType = savedFile.second,
                isImage = true,
                localFilePath = savedFile.first.absolutePath,
                contentText = null,
                byteSize = savedFile.first.length(),
                truncated = false,
                extensionBadge = badge
            )
        }

        if (size > AppConfig.MAX_FILE_BYTES) {
            throw AppError.Validation(
                "$name terlalu besar (${formatSize(size)}). Batas maksimal ${formatSize(AppConfig.MAX_FILE_BYTES)}."
            )
        }

        if (!isTextFile(name, rawMime)) {
            throw AppError.Validation(
                "$name: format belum didukung untuk ekstraksi langsung. Gunakan file teks, kode, atau gambar (JPG/PNG/WebP/GIF)."
            )
        }

        val (body, truncated) = context.contentResolver.openInputStream(uri)?.use { stream ->
            readTextBounded(stream, AppConfig.MAX_FILE_CHARS)
        } ?: throw AppError.Validation("Gagal membuka $name.")

        ReadAttachmentResult(
            id = id,
            name = name,
            mimeType = rawMime.ifEmpty { "text/plain" },
            isImage = false,
            localFilePath = null,
            contentText = body,
            byteSize = if (size > 0) size else body.toByteArray(Charsets.UTF_8).size.toLong(),
            truncated = truncated,
            extensionBadge = badge
        )
    }

    private fun processAndSaveImage(
        context: Context,
        uri: Uri,
        id: String,
        preferredMime: String
    ): Pair<File, String> {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            readBytesBounded(stream, AppConfig.MAX_IMAGE_BYTES)
        } ?: throw AppError.Validation("Gagal membaca file gambar.")
        if (rawBytes.isEmpty()) {
            throw AppError.Validation("File gambar kosong.")
        }

        // Preserve animated GIFs directly if magic bytes match and size is within cap
        if (preferredMime == "image/gif" && hasValidGifHeader(rawBytes) && rawBytes.size <= AppConfig.MAX_FILE_BYTES) {
            val outFile = File(attachmentsDir(context), "$id.gif")
            FileOutputStream(outFile).use { it.write(rawBytes) }
            return outFile to "image/gif"
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw AppError.Validation("Format gambar rusak atau tidak didukung.")
        }

        var sampleSize = 1
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > AppConfig.MAX_IMAGE_DIMENSION_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw AppError.Validation("Gagal memproses gambar.")

        val compressFormat = when (preferredMime) {
            "image/png" -> Bitmap.CompressFormat.PNG
            "image/webp" -> Bitmap.CompressFormat.JPEG // Broadest compatibility across providers
            else -> Bitmap.CompressFormat.JPEG
        }
        val finalMime = if (compressFormat == Bitmap.CompressFormat.PNG) "image/png" else "image/jpeg"
        val ext = if (finalMime == "image/png") "png" else "jpg"

        val outFile = File(attachmentsDir(context), "$id.$ext")
        try {
            ByteArrayOutputStream().use { baos ->
                decoded.compress(compressFormat, AppConfig.IMAGE_JPEG_QUALITY, baos)
                FileOutputStream(outFile).use { it.write(baos.toByteArray()) }
            }
        } finally {
            decoded.recycle()
        }
        return outFile to finalMime
    }

    /**
     * Encodes a locally saved image attachment to Base64 for sending to AI providers.
     */
    fun encodeImageFileToBase64(localFilePath: String?): String? {
        if (localFilePath.isNullOrBlank()) return null
        val file = File(localFilePath)
        if (!file.exists() || !file.canRead()) return null
        if (file.length() > AppConfig.MAX_IMAGE_BYTES) return null
        val bytes = runCatching { file.inputStream().use { readBytesBounded(it, AppConfig.MAX_IMAGE_BYTES) } }.getOrNull()
            ?: return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun deleteLocalAttachment(localFilePath: String?) {
        if (localFilePath.isNullOrBlank()) return
        runCatching { File(localFilePath).delete() }
    }

    fun extractFirstCodeBlock(markdown: String): Pair<String, String>? {
        val regex = Regex("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)```")
        val match = regex.find(markdown) ?: return null
        val lang = match.groupValues[1].ifBlank { "txt" }.lowercase()
        val code = match.groupValues[2].trimEnd()
        if (code.isBlank()) return null
        return "artefak.$lang" to code
    }
}
