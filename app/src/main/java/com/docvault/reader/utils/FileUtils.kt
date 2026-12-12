package com.docvault.reader.utils

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.docvault.reader.R
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileUtils {

    data class DocumentFile(
        val name: String,
        val path: String,
        val size: Long,
        val lastModified: Long,
        val mimeType: String
    )

    val SUPPORTED_MIME_TYPES = arrayOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "text/plain",
        "text/markdown",
        "text/csv",
        "image/jpeg",
        "image/png",
        "image/gif",
        "image/webp",
        "image/bmp"
    )

    val SUPPORTED_EXTENSIONS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "txt", "md", "csv", "rtf",
        "jpg", "jpeg", "png", "gif", "webp", "bmp"
    )

    fun getFileNameFromUri(context: Context, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) result = cursor.getString(idx)
                }
            }
        }
        if (result == null) {
            result = uri.path?.substringAfterLast('/') ?: "Unknown"
        }
        return result ?: "Unknown"
    }

    fun getMimeTypeFromUri(context: Context, uri: Uri): String {
        return context.contentResolver.getType(uri) ?: getMimeTypeFromPath(uri.path ?: "")
    }

    fun getMimeTypeFromPath(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "pdf" -> "application/pdf"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "ppt" -> "application/vnd.ms-powerpoint"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                "txt" -> "text/plain"
                "md" -> "text/markdown"
                "csv" -> "text/csv"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                else -> "application/octet-stream"
            }
    }

    fun getExtension(path: String): String = path.substringAfterLast('.', "").lowercase()

    fun isPdf(mimeType: String) = mimeType == "application/pdf"
    fun isImage(mimeType: String) = mimeType.startsWith("image/")
    fun isText(mimeType: String) = mimeType.startsWith("text/")
    fun isWord(mimeType: String) = mimeType in listOf(
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )
    fun isExcel(mimeType: String) = mimeType in listOf(
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    fun isPpt(mimeType: String) = mimeType in listOf(
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    )

    fun getFileTypeIconRes(mimeType: String): Int {
        return when {
            isPdf(mimeType) -> R.drawable.ic_file_pdf
            isWord(mimeType) -> R.drawable.ic_file_word
            isExcel(mimeType) -> R.drawable.ic_file_excel
            isPpt(mimeType) -> R.drawable.ic_file_ppt
            isText(mimeType) -> R.drawable.ic_file_text
            isImage(mimeType) -> R.drawable.ic_file_image
            else -> R.drawable.ic_file_generic
        }
    }

    fun getFileTypeColor(mimeType: String): Int {
        return when {
            isPdf(mimeType) -> 0xFFE53935.toInt()
            isWord(mimeType) -> 0xFF1565C0.toInt()
            isExcel(mimeType) -> 0xFF2E7D32.toInt()
            isPpt(mimeType) -> 0xFFE65100.toInt()
            isText(mimeType) -> 0xFF546E7A.toInt()
            isImage(mimeType) -> 0xFF6A1B9A.toInt()
            else -> 0xFF455A64.toInt()
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val df = DecimalFormat("#.##")
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024 && unitIndex < units.size - 1) {
            value /= 1024
            unitIndex++
        }
        return "${df.format(value)} ${units[unitIndex]}"
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun scanDeviceDocuments(context: Context): List<DocumentFile> {
        val documents = mutableListOf<DocumentFile>()
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        val selection = buildString {
            append("(")
            SUPPORTED_MIME_TYPES.forEachIndexed { i, mime ->
                if (i > 0) append(" OR ")
                append("${MediaStore.Files.FileColumns.MIME_TYPE}=?")
            }
            append(")")
        }
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
        try {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                selection,
                SUPPORTED_MIME_TYPES,
                sortOrder
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getStringOrNull(MediaStore.Files.FileColumns.DISPLAY_NAME) ?: continue
                    val path = cursor.getStringOrNull(MediaStore.Files.FileColumns.DATA) ?: continue
                    val size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE))
                    val modified = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)) * 1000L
                    val mime = cursor.getStringOrNull(MediaStore.Files.FileColumns.MIME_TYPE) ?: getMimeTypeFromPath(path)
                    if (File(path).exists()) {
                        documents.add(DocumentFile(name, path, size, modified, mime))
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback: scan common directories
            documents.addAll(scanDirectory(File("/storage/emulated/0/Download")))
            documents.addAll(scanDirectory(File("/storage/emulated/0/Documents")))
        }
        return documents
    }

    private fun scanDirectory(dir: File): List<DocumentFile> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            .map {
                DocumentFile(
                    name = it.name,
                    path = it.absolutePath,
                    size = it.length(),
                    lastModified = it.lastModified(),
                    mimeType = getMimeTypeFromPath(it.name)
                )
            }
            .toList()
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val idx = getColumnIndex(column)
        return if (idx != -1) getString(idx) else null
    }
}
