package com.tourisain.yasui.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExtractionResult(
    val fileCount: Int,
    val totalBytes: Long,
    val location: String
)

object ExtractionEngine {
    private const val MAX_ENTRIES = 100_000
    private const val BUFFER_BLOCK = 1024 * 1024

    suspend fun extract(
        context: Context,
        archiveFile: PickedFile,
        password: String?,
        onProgress: (CompressionProgress) -> Unit
    ): ExtractionResult = withContext(Dispatchers.IO) {
        val workspace = File(
            context.cacheDir,
            "yasui-extract-${System.currentTimeMillis()}-${System.nanoTime()}"
        )
        val root = File(workspace, "content")
        if (!root.mkdirs()) throw IOException("Could not create an extraction directory.")

        try {
            val badge = archiveFile.name.substringAfterLast('.', "ARC")
                .uppercase(Locale.US)
                .take(4)
            onProgress(
                CompressionProgress(
                    stage = CompressionStage.COMPRESSING,
                    fraction = 0.04f,
                    detail = "Opening archive",
                    indeterminate = true,
                    badge = badge
                )
            )
            val archiveCache = File(workspace, "archive.bin")
            val source = context.contentResolver.openInputStream(archiveFile.uri)
                ?: throw IOException("Could not open the archive.")
            source.use { input ->
                FileOutputStream(archiveCache).use { output -> input.copyTo(output) }
            }

            val lowerName = archiveFile.name.lowercase(Locale.US)
            val extractedByJava = lowerName.endsWith(".zip") &&
                password.isNullOrBlank() &&
                extractJavaZip(archiveCache, root, badge, onProgress)
            if (!extractedByJava) {
                val useNative = Native7z.available &&
                    !lowerName.endsWith(".zst") &&
                    !lowerName.endsWith(".tar.zst")
                if (useNative) {
                    root.deleteRecursively()
                    root.mkdirs()
                    val code = Native7z.extract(archiveCache, root, password)
                    if (code != 0 && code != 1) {
                        throw IOException("7-Zip extraction failed (code $code).")
                    }
                } else {
                    readEntries(context, archiveFile.uri, root, password, badge, onProgress)
                }
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH.mm.ss", Locale.US).format(Date())
            val baseName = safeArchiveBaseName(listOf(archiveFile), timestamp, forceTimestamp = true)
            val result = publish(
                context = context,
                root = root,
                baseName = baseName,
                onProgress = onProgress
            )
            result
        } finally {
            workspace.deleteRecursively()
        }
    }

    private suspend fun extractJavaZip(
        archive: File,
        root: File,
        badge: String,
        onProgress: (CompressionProgress) -> Unit
    ): Boolean {
        return runCatching {
            java.util.zip.ZipFile(archive).use { zip ->
                val entries = zip.entries().toList()
                if (entries.isEmpty()) return false
                val rootCanonical = root.canonicalPath
                var count = 0
                for (entry in entries) {
                    currentCoroutineContext().ensureActive()
                    val relative = sanitizeRelative(entry.name)
                    if (relative == null) continue
                    val destination = File(root, relative)
                    if (!destination.canonicalPath.startsWith(rootCanonical + File.separator) &&
                        destination.canonicalPath != rootCanonical
                    ) {
                        continue
                    }
                    if (entry.isDirectory) {
                        destination.mkdirs()
                        continue
                    }
                    destination.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(destination).use { output -> input.copyTo(output) }
                    }
                    count++
                    onProgress(
                        CompressionProgress(
                            stage = CompressionStage.COMPRESSING,
                            fraction = (0.05f + count * 0.01f).coerceAtMost(0.70f),
                            detail = "Extracting $count entries",
                            indeterminate = true,
                            badge = badge
                        )
                    )
                }
                count > 0
            }
        }.getOrDefault(false)
    }

    private suspend fun readEntries(
        context: Context,
        uri: Uri,
        root: File,
        password: String?,
        badge: String,
        onProgress: (CompressionProgress) -> Unit
    ) {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Could not open the archive.")
        val archive = Archive.readNew()
        try {
            Archive.setCharset(archive, "UTF-8".toByteArray(StandardCharsets.UTF_8))
            Archive.readSupportFilterAll(archive)
            Archive.readSupportFormatAll(archive)
            password?.takeIf { it.isNotBlank() }?.let {
                Archive.readAddPassphrase(archive, it.toByteArray(StandardCharsets.UTF_8))
            }
            Archive.readOpenFd(archive, descriptor.fd, BUFFER_BLOCK.toLong())

            val rootPath = root.canonicalPath + File.separator
            var count = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = Archive.readNextHeader(archive)
                if (entry == 0L) break
                if (++count > MAX_ENTRIES) {
                    ArchiveEntry.free(entry)
                    throw IOException("The archive has too many entries.")
                }
                try {
                    val name = ArchiveEntry.pathnameUtf8(entry)
                    if (name.isNullOrBlank()) {
                        Archive.readDataSkip(archive)
                        continue
                    }
                    val relative = sanitizeRelative(name)
                    if (relative == null) {
                        Archive.readDataSkip(archive)
                        continue
                    }
                    val destination = File(root, relative)
                    if (!destination.canonicalPath.startsWith(rootPath) &&
                        destination.canonicalPath != root.canonicalPath
                    ) {
                        Archive.readDataSkip(archive)
                        continue
                    }
                    val filetype = ArchiveEntry.filetype(entry)
                    if (filetype == ArchiveEntry.AE_IFDIR || name.endsWith('/')) {
                        destination.mkdirs()
                        Archive.readDataSkip(archive)
                    } else if (filetype == ArchiveEntry.AE_IFREG || filetype == 0) {
                        destination.parentFile?.mkdirs()
                        val entrySize = ArchiveEntry.size(entry).coerceAtLeast(0L)
                        FileOutputStream(destination).use { output ->
                            val direct = ByteBuffer.allocateDirect(BUFFER_BLOCK)
                            var remaining = entrySize
                            while (remaining > 0L) {
                                currentCoroutineContext().ensureActive()
                                direct.clear()
                                direct.limit(minOf(BUFFER_BLOCK.toLong(), remaining).toInt())
                                Archive.readData(archive, direct)
                                val read = direct.position()
                                if (read <= 0) break
                                val bytes = ByteArray(read)
                                direct.flip()
                                direct.get(bytes, 0, read)
                                output.write(bytes, 0, read)
                                remaining -= read
                            }
                            output.flush()
                        }
                        Archive.readDataSkip(archive)
                    } else {
                        Archive.readDataSkip(archive)
                    }
                } finally {
                    ArchiveEntry.free(entry)
                }
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.COMPRESSING,
                        fraction = (0.05f + count * 0.01f).coerceAtMost(0.70f),
                        detail = "Extracting $count ${if (count == 1) "entry" else "entries"}",
                        indeterminate = true,
                        badge = badge
                    )
                )
            }
        } catch (error: Throwable) {
            throw error
        } finally {
            runCatching { Archive.readFree(archive) }
            runCatching { descriptor.close() }
        }
    }

    private suspend fun publish(
        context: Context,
        root: File,
        baseName: String,
        onProgress: (CompressionProgress) -> Unit
    ): ExtractionResult {
        val rootCanonical = root.canonicalPath
        val files = root.walkTopDown()
            .filter {
                it.isFile &&
                    it.canonicalPath.startsWith(rootCanonical + File.separator) &&
                    !java.nio.file.Files.isSymbolicLink(it.toPath())
            }
            .toList()
        if (files.isEmpty()) throw IOException("The archive contains no files.")
        val totalBytes = files.sumOf { it.length() }.coerceAtLeast(1L)
        var copiedBytes = 0L
        var copiedFiles = 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val baseRelative = "${Environment.DIRECTORY_DOWNLOADS}/YaSui/Extracted/$baseName"
            for (file in files) {
                currentCoroutineContext().ensureActive()
                val relative = file.relativeTo(root).path.replace(File.separatorChar, '/')
                val parent = relative.substringBeforeLast('/', "")
                val relativePath = if (parent.isBlank()) {
                    "$baseRelative/"
                } else {
                    "$baseRelative/$parent/"
                }
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeTypeOf(file.name))
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values)
                    ?: throw IOException("Could not create extracted files in Downloads.")
                try {
                    val output = resolver.openOutputStream(uri, "w")
                        ?: throw IOException("Could not write an extracted file.")
                    output.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    }
                    resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                        null,
                        null
                    )
                } catch (error: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw error
                }
                copiedFiles++
                copiedBytes += file.length()
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.SAVING,
                        fraction = 0.70f + (copiedBytes.toFloat() / totalBytes) * 0.30f,
                        detail = "Saving $copiedFiles of ${files.size}"
                    )
                )
            }
            return ExtractionResult(copiedFiles, copiedBytes, "Downloads/YaSui/Extracted/$baseName")
        }

        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val base = File(downloads, "YaSui/Extracted/$baseName")
        for (file in files) {
            currentCoroutineContext().ensureActive()
            val relative = file.relativeTo(root).path
            val destination = File(base, relative)
            destination.parentFile?.mkdirs()
            file.inputStream().use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destination.absolutePath),
                arrayOf(mimeTypeOf(file.name)),
                null
            )
            copiedFiles++
            copiedBytes += file.length()
            onProgress(
                CompressionProgress(
                    stage = CompressionStage.SAVING,
                    fraction = 0.70f + (copiedBytes.toFloat() / totalBytes) * 0.30f,
                    detail = "Saving $copiedFiles of ${files.size}"
                )
            )
        }
        return ExtractionResult(copiedFiles, copiedBytes, "Downloads/YaSui/Extracted/$baseName")
    }

    private fun sanitizeRelative(raw: String): String? {
        val parts = raw.replace('\\', '/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." }
        if (parts.any { it == ".." }) return null
        return parts.joinToString(File.separator)
    }

    private fun mimeTypeOf(name: String): String {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.US)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            ?: "application/octet-stream"
    }
}
