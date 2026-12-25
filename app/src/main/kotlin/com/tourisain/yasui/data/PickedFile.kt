package com.tourisain.yasui.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.util.Locale

data class PickedFile(
    val uri: Uri,
    val name: String,
    val size: Long,
    val mimeType: String?,
    val lastModified: Long
) {
    val extensionLabel: String
        get() {
            val extension = name.substringAfterLast('.', "")
            if (extension.isNotBlank() && extension.length <= 6) {
                return extension.uppercase(Locale.US)
            }
            return mimeType
                ?.substringAfterLast('/')
                ?.substringBefore(';')
                ?.uppercase(Locale.US)
                ?.takeIf { it.isNotBlank() && it != "OCTET-STREAM" }
                ?: "FILE"
        }
}

fun readPickedFile(context: Context, uri: Uri): PickedFile? {
    var displayName: String? = null
    var size = -1L
    var lastModified = 0L
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) displayName = cursor.getString(nameIndex)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                if (index >= 0 && !cursor.isNull(index)) lastModified = cursor.getLong(index)
            }
        }
    }

    val name = displayName
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
        ?: return null

    // Keep the permission across activity recreation while the selection is alive.
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }

    return PickedFile(
        uri = uri,
        name = name,
        size = size,
        mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull(),
        lastModified = lastModified
    )
}

fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "—"
    if (bytes < 1_000) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes / 1_000.0
    var unit = 0
    while (value >= 1_000 && unit < units.lastIndex) {
        value /= 1_000.0
        unit++
    }
    val pattern = if (value >= 100) "%.0f %s" else if (value >= 10) "%.1f %s" else "%.2f %s"
    return String.format(Locale.US, pattern, value, units[unit])
}

fun totalBytes(files: List<PickedFile>): Long =
    files.sumOf { if (it.size > 0) it.size else 0L }

fun displayTotalBytes(files: List<PickedFile>): String {
    val known = totalBytes(files)
    return if (known == 0L && files.any { it.size < 0 }) "—" else formatBytes(known)
}

fun safeArchiveBaseName(files: List<PickedFile>, timestamp: String, forceTimestamp: Boolean = false): String {
    val raw = if (files.size == 1) {
        val single = files.first().name.substringBeforeLast('.', files.first().name)
        if (forceTimestamp) "$single $timestamp" else single
    } else {
        "YaSui $timestamp"
    }
    val cleaned = raw
        .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
        .trim()
        .trimStart('.')
        .trimEnd('.')
        .take(80)
    return cleaned.ifBlank { "YaSui $timestamp" }
}

fun uniqueEntryName(rawName: String, used: MutableSet<String>): String {
    val safe = rawName
        .replace('\\', '_')
        .replace('/', '_')
        .replace(Regex("""[\u0000-\u001F]"""), "_")
        .trim()
        .trimStart('.')
        .trimEnd('.')
        .ifBlank { "File" }
        .take(180)
        .let { truncateUtf8(it, 180) }

    if (used.add(safe.lowercase(Locale.US))) return safe

    val base = safe.substringBeforeLast('.', safe)
    val extension = safe.substringAfterLast('.', "")
    var index = 2
    while (true) {
        val candidate = if (extension.isBlank()) {
            "$base ($index)"
        } else {
            "$base ($index).$extension"
        }
        if (used.add(candidate.lowercase(Locale.US))) return candidate
        index++
    }
}

private fun truncateUtf8(value: String, maxBytes: Int): String {
    if (value.toByteArray(Charsets.UTF_8).size <= maxBytes) return value
    val dot = value.lastIndexOf('.')
    val hasExtension = dot > 0 && value.length - dot <= 12
    val base = if (hasExtension) value.substring(0, dot) else value
    val extension = if (hasExtension) value.substring(dot) else ""
    var shortened = base
    while ((shortened + extension).toByteArray(Charsets.UTF_8).size > maxBytes && shortened.isNotEmpty()) {
        shortened = shortened.dropLast(1)
    }
    return shortened + extension
}
