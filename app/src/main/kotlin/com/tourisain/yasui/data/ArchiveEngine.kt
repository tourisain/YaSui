package com.tourisain.yasui.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CompressionStage {
    PREPARING,
    COMPRESSING,
    SAVING
}

data class CompressionProgress(
    val stage: CompressionStage,
    val fraction: Float,
    val detail: String,
    val indeterminate: Boolean = false,
    val badge: String = "7Z"
)

data class SavedArchivePart(
    val uri: Uri,
    val fileName: String,
    val size: Long,
    val mimeType: String
)

data class SavedArchive(
    val parts: List<SavedArchivePart>,
    val fileName: String,
    val size: Long,
    val sourceSize: Long,
    val location: String,
    val mimeType: String
) {
    val uri: Uri get() = parts.first().uri
    val partCount: Int get() = parts.size
}

object ArchiveEngine {
    private const val BUFFER_SIZE = 256 * 1024
    private const val PREPARE_WEIGHT = 0.16f
    private const val COMPRESS_WEIGHT = 0.72f
    private const val SAVE_WEIGHT = 0.12f

    private data class InputSource(
        val entryName: String,
        val size: Long,
        val modified: Long,
        val file: File? = null,
        val uri: Uri? = null
    )

    suspend fun compress(
        context: Context,
        sources: List<PickedFile>,
        options: ArchiveOptions,
        onProgress: (CompressionProgress) -> Unit
    ): SavedArchive = withContext(Dispatchers.IO) {
        require(sources.isNotEmpty()) { "No files selected." }

        val needsNative = options.hasPassword || options.splitBytes > 0L
        if (needsNative && (options.format != ArchiveFormat.SEVEN_Z || !Native7z.available)) {
            throw IOException("Encryption and split volumes require native 7-Zip.")
        }

        val workspace = File(
            context.cacheDir,
            "yasui-${System.currentTimeMillis()}-${System.nanoTime()}"
        )
        if (!workspace.mkdirs()) {
            throw IOException("Could not create a working directory.")
        }

        try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH.mm.ss", Locale.US).format(Date())
            val baseName = safeArchiveBaseName(sources, timestamp)

            if (options.format == ArchiveFormat.SEVEN_Z && Native7z.available) {
                val staged = stageSources(context, sources, workspace, onProgress)
                val totalSourceBytes = staged.sumOf { it.file!!.length() }.coerceAtLeast(1L)
                val threads = options.threads.takeIf { it > 0 }
                    ?: DeviceTuning.sevenZipThreads(context, options.level)
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.COMPRESSING,
                        fraction = PREPARE_WEIGHT,
                        detail = "7Z · $threads threads",
                        indeterminate = true
                    )
                )
                val result = Native7z.create(
                    workspace = workspace,
                    baseName = baseName,
                    files = staged.map { it.file!! },
                    options = options,
                    threads = threads,
                    dictionary = DeviceTuning.sevenZipDictionary(context, options.level)
                )
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.COMPRESSING,
                        fraction = PREPARE_WEIGHT + COMPRESS_WEIGHT,
                        detail = if (options.verify) "7Z verified" else "7Z complete"
                    )
                )
                return@withContext saveOutputs(
                    context = context,
                    sourceFiles = result.parts,
                    format = options.format,
                    totalSourceBytes = totalSourceBytes,
                    onProgress = onProgress
                )
            } else {
                val inputs = prepareSources(context, sources, workspace, onProgress)
                val totalSourceBytes = inputs.sumOf { it.size }.coerceAtLeast(1L)
                return@withContext writeLibarchiveOutput(
                    context = context,
                    workspace = workspace,
                    baseName = baseName,
                    inputs = inputs,
                    totalSourceBytes = totalSourceBytes,
                    options = options,
                    onProgress = onProgress
                )
            }
        } finally {
            workspace.deleteRecursively()
        }
    }

    private suspend fun stageSources(
        context: Context,
        sources: List<PickedFile>,
        workspace: File,
        onProgress: (CompressionProgress) -> Unit
    ): List<InputSource> {
        val payload = File(workspace, "payload")
        if (!payload.mkdirs()) throw IOException("Could not create the payload directory.")
        val staged = ArrayList<InputSource>(sources.size)
        val usedNames = mutableSetOf<String>()
        val totalFiles = sources.size.coerceAtLeast(1)

        sources.forEachIndexed { index, picked ->
            currentCoroutineContext().ensureActive()
            val entryName = uniqueEntryName(picked.name, usedNames)
            val temp = File(payload, entryName)
            val sourceSize = picked.size.takeIf { it > 0 }
            var copied = 0L

            val input = context.contentResolver.openInputStream(picked.uri)
                ?: throw IOException("Could not open ${picked.name}.")
            input.use { stream ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = stream.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        val fileFraction = if (sourceSize != null) {
                            (copied.toFloat() / sourceSize).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val fraction = ((index + fileFraction) / totalFiles) * PREPARE_WEIGHT
                        onProgress(
                            CompressionProgress(
                                stage = CompressionStage.PREPARING,
                                fraction = fraction.coerceIn(0f, PREPARE_WEIGHT),
                                detail = "Reading ${index + 1} of $totalFiles"
                            )
                        )
                    }
                }
            }
            if (picked.lastModified > 0L) {
                temp.setLastModified(picked.lastModified)
            }

            staged += InputSource(
                entryName = entryName,
                size = temp.length(),
                modified = temp.lastModified(),
                file = temp
            )
        }

        onProgress(
            CompressionProgress(
                stage = CompressionStage.PREPARING,
                fraction = PREPARE_WEIGHT,
                detail = if (sources.size == 1) "1 file ready" else "${sources.size} files ready"
            )
        )
        return staged
    }

    private suspend fun prepareSources(
        context: Context,
        sources: List<PickedFile>,
        workspace: File,
        onProgress: (CompressionProgress) -> Unit
    ): List<InputSource> {
        val payload = File(workspace, "payload")
        if (!payload.mkdirs()) throw IOException("Could not create the payload directory.")
        val inputs = ArrayList<InputSource>(sources.size)
        val usedNames = mutableSetOf<String>()
        val totalFiles = sources.size.coerceAtLeast(1)
        var stagedAny = false

        sources.forEachIndexed { index, picked ->
            currentCoroutineContext().ensureActive()
            val entryName = uniqueEntryName(picked.name, usedNames)
            if (picked.size > 0) {
                inputs += InputSource(
                    entryName = entryName,
                    size = picked.size,
                    modified = picked.lastModified,
                    uri = picked.uri
                )
            } else {
                // Unknown length: stage this file so TAR/7Z headers get a real size.
                stagedAny = true
                val temp = File(payload, entryName)
                val input = context.contentResolver.openInputStream(picked.uri)
                    ?: throw IOException("Could not open ${picked.name}.")
                var copied = 0L
                input.use { stream ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = stream.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress(
                                CompressionProgress(
                                    stage = CompressionStage.PREPARING,
                                    fraction = ((index + 0.5f) / totalFiles) * PREPARE_WEIGHT,
                                    detail = "Reading ${index + 1} of $totalFiles"
                                )
                            )
                        }
                    }
                }
                if (picked.lastModified > 0L) temp.setLastModified(picked.lastModified)
                inputs += InputSource(
                    entryName = entryName,
                    size = copied,
                    modified = temp.lastModified(),
                    file = temp
                )
            }
        }
        onProgress(
            CompressionProgress(
                stage = CompressionStage.PREPARING,
                fraction = PREPARE_WEIGHT,
                detail = if (stagedAny) "Sources ready" else "Streaming sources"
            )
        )
        return inputs
    }

    private suspend fun writeLibarchiveOutput(
        context: Context,
        workspace: File,
        baseName: String,
        inputs: List<InputSource>,
        totalSourceBytes: Long,
        options: ArchiveOptions,
        onProgress: (CompressionProgress) -> Unit
    ): SavedArchive {
        val fileName = "$baseName.${options.format.extension}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, options.format.mimeType)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/YaSui"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values)
                ?: throw IOException("Could not create the archive in Downloads.")
            try {
                var outputSize = 0L
                val parallel = shouldUseParallelZip(context, inputs, totalSourceBytes)
                if (parallel) {
                    val stream = resolver.openOutputStream(uri, "w")
                        ?: throw IOException("Could not open the archive for writing.")
                    stream.use { output ->
                        writeParallelZip(
                            context = context,
                            workspace = workspace,
                            inputs = inputs,
                            level = options.level,
                            output = output,
                            onProgress = onProgress
                        )
                    }
                    outputSize = querySize(resolver, uri)
                } else {
                    val descriptor = resolver.openFileDescriptor(uri, "w")
                        ?: throw IOException("Could not open the archive for writing.")
                    descriptor.use { pfd ->
                        writeArchive(
                            archiveFile = null,
                            fd = pfd.fd,
                            inputs = inputs,
                            totalSourceBytes = totalSourceBytes,
                            options = options,
                            context = context,
                            onProgress = onProgress
                        )
                        outputSize = pfd.statSize.takeIf { it > 0 } ?: 0L
                    }
                }
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                    null,
                    null
                )
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.SAVING,
                        fraction = 1f,
                        detail = "Saved to Downloads"
                    )
                )
                val finalSize = outputSize.takeIf { it > 0 } ?: querySize(resolver, uri)
                return SavedArchive(
                    parts = listOf(
                        SavedArchivePart(uri, fileName, finalSize, options.format.mimeType)
                    ),
                    fileName = fileName,
                    size = finalSize,
                    sourceSize = totalSourceBytes,
                    location = "Downloads/YaSui",
                    mimeType = options.format.mimeType
                )
            } catch (error: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw error
            }
        }

        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val directory = File(downloads, "YaSui")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Could not create Downloads/YaSui.")
        }
        val destination = uniqueDestination(directory, fileName)
        try {
            val parallel = shouldUseParallelZip(context, inputs, totalSourceBytes)
            if (parallel) {
                FileOutputStream(destination).use { output ->
                    writeParallelZip(
                        context = context,
                        workspace = workspace,
                        inputs = inputs,
                        level = options.level,
                        output = output,
                        onProgress = onProgress
                    )
                }
            } else {
                writeArchive(
                    archiveFile = destination,
                    fd = null,
                    inputs = inputs,
                    totalSourceBytes = totalSourceBytes,
                    options = options,
                    context = context,
                    onProgress = onProgress
                )
            }
        } catch (error: Throwable) {
            runCatching { destination.delete() }
            throw error
        }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(destination.absolutePath),
            arrayOf(options.format.mimeType),
            null
        )
        return SavedArchive(
            parts = listOf(
                SavedArchivePart(
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.files",
                        destination
                    ),
                    destination.name,
                    destination.length(),
                    options.format.mimeType
                )
            ),
            fileName = destination.name,
            size = destination.length(),
            sourceSize = totalSourceBytes,
            location = "Downloads/YaSui",
            mimeType = options.format.mimeType
        )
    }

    private fun shouldUseParallelZip(
        context: Context,
        inputs: List<InputSource>,
        totalSourceBytes: Long
    ): Boolean {
        if (inputs.size < 2 || totalSourceBytes < 16_000_000L) return false
        if (inputs.maxOfOrNull { it.size } ?: 0L < 2_000_000L) return false
        return ParallelZipWriter.isEligible(zipEntries(context, inputs))
    }

    private fun zipEntries(
        context: Context,
        inputs: List<InputSource>
    ): List<ParallelZipWriter.Entry> = inputs.map { source ->
        object : ParallelZipWriter.Entry {
            override fun name(): String = source.entryName
            override fun size(): Long = source.size
            override fun modified(): Long = source.modified
            override fun open(): java.io.InputStream {
                return source.file?.inputStream()
                    ?: source.uri?.let { context.contentResolver.openInputStream(it) }
                    ?: throw IOException("Could not open ${source.entryName}.")
            }
        }
    }

    private suspend fun writeParallelZip(
        context: Context,
        workspace: File,
        inputs: List<InputSource>,
        level: CompressionLevel,
        output: java.io.OutputStream,
        onProgress: (CompressionProgress) -> Unit
    ) {
        val entries = zipEntries(context, inputs)
        if (!ParallelZipWriter.isEligible(entries)) {
            throw IOException("Parallel ZIP requires known sizes below 3.6 GB.")
        }
        val zipDir = File(workspace, "zip")
        zipDir.mkdirs()
        val levelValue = when (level) {
            CompressionLevel.FAST -> 1
            CompressionLevel.BALANCED -> 6
            CompressionLevel.MAX -> 9
        }
        val threads = minOf(DeviceTuning.cores(), 4).coerceAtLeast(1)
        val progressLock = Any()
        ParallelZipWriter.write(
            output,
            entries,
            levelValue,
            threads,
            zipDir
        ) { fraction ->
            synchronized(progressLock) {
                onProgress(
                    CompressionProgress(
                        stage = CompressionStage.COMPRESSING,
                        fraction = PREPARE_WEIGHT +
                            fraction.coerceIn(0f, 1f) * COMPRESS_WEIGHT,
                        detail = "ZIP · $threads threads"
                    )
                )
            }
        }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun writeArchive(
        archiveFile: File?,
        fd: Int?,
        inputs: List<InputSource>,
        totalSourceBytes: Long,
        options: ArchiveOptions,
        context: Context,
        onProgress: (CompressionProgress) -> Unit
    ) {
        val archive = Archive.writeNew()
        try {
            Archive.setCharset(archive, "UTF-8".toByteArray(StandardCharsets.UTF_8))
            configureWriter(archive, options, context)
            if (fd != null) {
                Archive.writeOpenFd(archive, fd)
            } else {
                Archive.writeOpenFileName(
                    archive,
                    requireNotNull(archiveFile).absolutePath.toByteArray(StandardCharsets.UTF_8)
                )
            }

            var written = 0L
            inputs.forEachIndexed { index, item ->
                currentCoroutineContext().ensureActive()
                val length = item.size
                var entry = 0L
                try {
                    entry = ArchiveEntry.new1()
                    ArchiveEntry.setPathnameUtf8(entry, item.entryName)
                    ArchiveEntry.setFiletype(entry, ArchiveEntry.AE_IFREG)
                    ArchiveEntry.setPerm(entry, 420) // 0644
                    ArchiveEntry.setSize(entry, length)
                    val modified = item.modified
                    if (modified > 0) {
                        ArchiveEntry.setMtime(entry, modified / 1_000, (modified % 1_000) * 1_000_000)
                    }
                    Archive.writeHeader(archive, entry)
                } finally {
                    if (entry != 0L) ArchiveEntry.free(entry)
                }

                val input = item.file?.let { FileInputStream(it) }
                    ?: item.uri?.let { context.contentResolver.openInputStream(it) }
                    ?: throw IOException("Could not open ${item.entryName}.")
                input.use { stream ->
                    val bytes = ByteArray(BUFFER_SIZE)
                    val direct = ByteBuffer.allocateDirect(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = stream.read(bytes)
                        if (read < 0) break
                        direct.clear()
                        direct.put(bytes, 0, read)
                        direct.flip()
                        while (direct.hasRemaining()) {
                            Archive.writeData(archive, direct)
                        }
                        written += read
                        val fraction = PREPARE_WEIGHT +
                            (written.toFloat() / totalSourceBytes) * COMPRESS_WEIGHT
                        onProgress(
                            CompressionProgress(
                                stage = CompressionStage.COMPRESSING,
                                fraction = fraction.coerceIn(
                                    PREPARE_WEIGHT,
                                    PREPARE_WEIGHT + COMPRESS_WEIGHT
                                ),
                                detail = "Compressing ${index + 1} of ${inputs.size}"
                            )
                        )
                    }
                }
                Archive.writeFinishEntry(archive)
            }
        } catch (error: Throwable) {
            runCatching { Archive.writeFail(archive) }
            runCatching { Archive.writeFree(archive) }
            throw error
        }
        // libarchive's write_free closes and finalizes the archive. Ownership of
        // the native handle ends here, so it must not be touched after this call.
        Archive.writeFree(archive)

        onProgress(
            CompressionProgress(
                stage = CompressionStage.COMPRESSING,
                fraction = PREPARE_WEIGHT + COMPRESS_WEIGHT,
                detail = "Finishing"
            )
        )
    }

    private fun configureWriter(archive: Long, options: ArchiveOptions, context: Context) {
        val format = options.format
        val standardLevel = when (options.level) {
            CompressionLevel.FAST -> "1"
            CompressionLevel.BALANCED -> "6"
            CompressionLevel.MAX -> "9"
        }
        val zstdLevel = when (options.level) {
            CompressionLevel.FAST -> "3"
            CompressionLevel.BALANCED -> "9"
            CompressionLevel.MAX -> "19"
        }

        when (format) {
            ArchiveFormat.ZIP -> {
                Archive.writeSetFormatZip(archive)
                Archive.writeSetFormatOption(
                    archive, null, "compression".toUtf8(), "deflate".toUtf8()
                )
                Archive.writeSetFormatOption(
                    archive, null, "compression-level".toUtf8(), standardLevel.toUtf8()
                )
            }
            ArchiveFormat.SEVEN_Z -> {
                Archive.writeSetFormat7zip(archive)
                Archive.writeSetFormatOption(
                    archive, null, "compression".toUtf8(), "lzma2".toUtf8()
                )
                Archive.writeSetFormatOption(
                    archive, null, "compression-level".toUtf8(), standardLevel.toUtf8()
                )
            }
            ArchiveFormat.TAR -> {
                Archive.writeSetFormatPaxRestricted(archive)
            }
            ArchiveFormat.TAR_GZ -> {
                Archive.writeSetFormatPaxRestricted(archive)
                Archive.writeAddFilterGzip(archive)
                Archive.writeSetFilterOption(
                    archive, null, "compression-level".toUtf8(), standardLevel.toUtf8()
                )
            }
            ArchiveFormat.TAR_XZ -> {
                Archive.writeSetFormatPaxRestricted(archive)
                Archive.writeAddFilterXz(archive)
                Archive.writeSetFilterOption(
                    archive, null, "compression-level".toUtf8(), standardLevel.toUtf8()
                )
                Archive.writeSetFilterOption(
                    archive, null, "threads".toUtf8(),
                    DeviceTuning.xzThreads(context, options.level).toString().toUtf8()
                )
            }
            ArchiveFormat.TAR_ZST -> {
                Archive.writeSetFormatPaxRestricted(archive)
                Archive.writeAddFilterZstd(archive)
                Archive.writeSetFilterOption(
                    archive, null, "compression-level".toUtf8(), zstdLevel.toUtf8()
                )
                Archive.writeSetFilterOption(
                    archive, null, "threads".toUtf8(),
                    DeviceTuning.zstdThreads(context).toString().toUtf8()
                )
            }
        }
    }

    private suspend fun saveOutputs(
        context: Context,
        sourceFiles: List<File>,
        format: ArchiveFormat,
        totalSourceBytes: Long,
        onProgress: (CompressionProgress) -> Unit
    ): SavedArchive {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return saveToMediaStore(context, sourceFiles, format, totalSourceBytes, onProgress)
        }
        return saveToLegacyDownloads(context, sourceFiles, format, totalSourceBytes, onProgress)
    }

    private suspend fun saveToMediaStore(
        context: Context,
        sourceFiles: List<File>,
        format: ArchiveFormat,
        totalSourceBytes: Long,
        onProgress: (CompressionProgress) -> Unit
    ): SavedArchive {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val parts = ArrayList<SavedArchivePart>(sourceFiles.size)
        val totalOutputBytes = sourceFiles.sumOf { it.length() }.coerceAtLeast(1L)
        var copiedOverall = 0L

        try {
            for (sourceFile in sourceFiles) {
                currentCoroutineContext().ensureActive()
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/YaSui"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values)
                    ?: throw IOException("Could not create the archive in Downloads.")
                try {
                    val output = resolver.openOutputStream(uri, "w")
                        ?: throw IOException("Could not open the archive for writing.")
                    output.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            copyWithProgress(
                                input = input,
                                output = out,
                                totalBytes = sourceFile.length(),
                                onProgress = { fileProgress ->
                                    val overall = (copiedOverall +
                                        (sourceFile.length() * fileProgress).toLong()).toFloat() /
                                        totalOutputBytes
                                    onProgress(
                                        CompressionProgress(
                                            stage = CompressionStage.SAVING,
                                            fraction = PREPARE_WEIGHT + COMPRESS_WEIGHT +
                                                overall * SAVE_WEIGHT,
                                            detail = "Saving to Downloads"
                                        )
                                    )
                                }
                            )
                        }
                    }
                    val finished = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, finished, null, null)
                    parts += SavedArchivePart(uri, sourceFile.name, sourceFile.length(), format.mimeType)
                } catch (error: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw error
                }
                copiedOverall += sourceFile.length()
            }
        } catch (error: Throwable) {
            parts.forEach { runCatching { resolver.delete(it.uri, null, null) } }
            throw error
        }

        return SavedArchive(
            parts = parts,
            fileName = parts.first().fileName,
            size = parts.sumOf { it.size },
            sourceSize = totalSourceBytes,
            location = "Downloads/YaSui",
            mimeType = format.mimeType
        )
    }

    private suspend fun saveToLegacyDownloads(
        context: Context,
        sourceFiles: List<File>,
        format: ArchiveFormat,
        totalSourceBytes: Long,
        onProgress: (CompressionProgress) -> Unit
    ): SavedArchive {
        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val directory = File(downloads, "YaSui")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Could not create Downloads/YaSui.")
        }

        val parts = ArrayList<SavedArchivePart>(sourceFiles.size)
        val totalOutputBytes = sourceFiles.sumOf { it.length() }.coerceAtLeast(1L)
        var copiedOverall = 0L
        try {
            for (sourceFile in sourceFiles) {
                currentCoroutineContext().ensureActive()
                val destination = uniqueDestination(directory, sourceFile.name)
                try {
                    FileInputStream(sourceFile).use { input ->
                        FileOutputStream(destination).use { output ->
                            copyWithProgress(
                                input = input,
                                output = output,
                                totalBytes = sourceFile.length(),
                                onProgress = { fileProgress ->
                                    val overall = (copiedOverall +
                                        (sourceFile.length() * fileProgress).toLong()).toFloat() /
                                        totalOutputBytes
                                    onProgress(
                                        CompressionProgress(
                                            stage = CompressionStage.SAVING,
                                            fraction = PREPARE_WEIGHT + COMPRESS_WEIGHT +
                                                overall * SAVE_WEIGHT,
                                            detail = "Saving to Downloads"
                                        )
                                    )
                                }
                            )
                        }
                    }
                } catch (error: Throwable) {
                    runCatching { destination.delete() }
                    throw error
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destination.absolutePath),
                    arrayOf(format.mimeType),
                    null
                )
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.files",
                    destination
                )
                parts += SavedArchivePart(uri, destination.name, destination.length(), format.mimeType)
                copiedOverall += sourceFile.length()
            }
        } catch (error: Throwable) {
            throw error
        }

        return SavedArchive(
            parts = parts,
            fileName = parts.first().fileName,
            size = parts.sumOf { it.size },
            sourceSize = totalSourceBytes,
            location = "Downloads/YaSui",
            mimeType = format.mimeType
        )
    }

    private suspend fun copyWithProgress(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        totalBytes: Long,
        onProgress: (Float) -> Unit
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var copied = 0L
        val total = totalBytes.coerceAtLeast(1L)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            copied += read
            onProgress((copied.toFloat() / total).coerceIn(0f, 1f))
        }
        output.flush()
    }

    private fun uniqueDestination(directory: File, fileName: String): File {
        val first = File(directory, fileName)
        if (!first.exists()) return first
        val base = fileName.substringBeforeLast('.', fileName)
        val extension = fileName.substringAfterLast('.', "")
        var index = 2
        while (true) {
            val candidate = File(
                directory,
                if (extension.isBlank()) "$base ($index)" else "$base ($index).$extension"
            )
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private fun querySize(resolver: android.content.ContentResolver, uri: Uri): Long {
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else 0L
                } else {
                    0L
                }
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun String.toUtf8(): ByteArray = toByteArray(StandardCharsets.UTF_8)
}
