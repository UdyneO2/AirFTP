package com.udyneos.airftp

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException

class ShareProvider : ContentProvider() {
    companion object {
        private val EXTRA_MIME = mapOf(
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "png" to "image/png",
            "webp" to "image/webp",
            "gif" to "image/gif",
            "bmp" to "image/bmp",
            "heic" to "image/heic",
            "heif" to "image/heif",
            "svg" to "image/svg+xml",
            "mp4" to "video/mp4",
            "m4v" to "video/mp4",
            "mkv" to "video/x-matroska",
            "mov" to "video/quicktime",
            "avi" to "video/x-msvideo",
            "webm" to "video/webm",
            "3gp" to "video/3gpp",
            "flv" to "video/x-flv",
            "mp3" to "audio/mpeg",
            "flac" to "audio/flac",
            "wav" to "audio/wav",
            "ogg" to "audio/ogg",
            "m4a" to "audio/mp4",
            "aac" to "audio/aac",
            "opus" to "audio/opus",
            "pdf" to "application/pdf",
            "txt" to "text/plain",
            "md" to "text/plain",
            "log" to "text/plain",
            "csv" to "text/csv",
            "json" to "application/json",
            "xml" to "application/xml",
            "html" to "text/html",
            "kt" to "text/plain",
            "java" to "text/plain",
            "py" to "text/plain",
            "js" to "text/plain",
            "cpp" to "text/plain",
            "h" to "text/plain",
            "sh" to "text/plain",
            "doc" to "application/msword",
            "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "xls" to "application/vnd.ms-excel",
            "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "ppt" to "application/vnd.ms-powerpoint",
            "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "zip" to "application/zip",
            "rar" to "application/x-rar-compressed",
            "7z" to "application/x-7z-compressed",
            "tar" to "application/x-tar",
            "gz" to "application/gzip",
            "apk" to "application/vnd.android.package-archive",
            "xapk" to "application/octet-stream",
            "apks" to "application/octet-stream",
            "apkm" to "application/octet-stream"
        )

        fun root(ctx: android.content.Context): File =
            File(ctx.externalCacheDir ?: ctx.cacheDir, "share")

        fun mimeOf(name: String): String {
            val ext = name.substringAfterLast('.', "").lowercase()
            return EXTRA_MIME[ext]
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "*/*"
        }

        fun fallbackMimeOf(name: String): String {
            val exact = mimeOf(name)
            val prefix = exact.substringBefore('/')
            return when (prefix) {
                "image", "video", "audio" -> "$prefix/*"
                "text" -> "text/plain"
                else -> "*/*"
            }
        }
    }

    private fun fileFor(uri: Uri): File {
        val ctx = context ?: throw FileNotFoundException("tanpa konteks")
        val base = root(ctx).canonicalFile
        val rel = uri.pathSegments.joinToString("/")
        val f = File(base, rel).canonicalFile
        if (!f.path.startsWith(base.path + "/") || !f.isFile) {
            throw FileNotFoundException(uri.toString())
        }
        return f
    }

    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (!mode.startsWith("r")) throw SecurityException("hanya baca")
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = mimeOf(uri.lastPathSegment ?: "")

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        args: Array<out String>?,
        order: String?
    ): Cursor {
        val f = fileFor(uri)
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val c = MatrixCursor(cols)
        val row = Array<Any?>(cols.size) { i ->
            when (cols[i]) {
                OpenableColumns.DISPLAY_NAME -> f.name
                OpenableColumns.SIZE -> f.length()
                else -> null
            }
        }
        c.addRow(row)
        return c
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int = 0
}
