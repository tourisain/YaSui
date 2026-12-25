package com.tourisain.yasui.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

data class CryptResult(
    val uri: Uri,
    val fileName: String,
    val size: Long,
    val mimeType: String,
    val location: String,
    val encrypted: Boolean
)

object CryptoEngine {
    suspend fun encrypt(
        context: Context,
        source: PickedFile,
        password: String,
        onProgress: (CompressionProgress) -> Unit
    ): CryptResult = withContext(Dispatchers.IO) {
        require(password.isNotBlank())
        val outputName = safeName(source.name) + QuantumVault.EXTENSION
        onProgress(
            CompressionProgress(
                stage = CompressionStage.COMPRESSING,
                fraction = 0.05f,
                detail = "Encrypting",
                indeterminate = true,
                badge = "ENC"
            )
        )
        writeVault(
            context = context,
            source = source,
            outputName = outputName,
            directory = "Encrypted",
            mimeType = QuantumVault.MIME_TYPE,
            encrypted = true
        ) { output ->
            val input = context.contentResolver.openInputStream(source.uri)
                ?: throw IOException("Could not open ${source.name}.")
            input.use {
                QuantumVault.encrypt(it, output, password.toCharArray())
            }
        }
    }

    suspend fun decrypt(
        context: Context,
        source: PickedFile,
        password: String,
        onProgress: (CompressionProgress) -> Unit
    ): CryptResult = withContext(Dispatchers.IO) {
        require(password.isNotBlank())
        val base = safeName(source.name.removeSuffix(QuantumVault.EXTENSION))
            .ifBlank { "decrypted-${UUID.randomUUID()}" }
        onProgress(
            CompressionProgress(
                stage = CompressionStage.COMPRESSING,
                fraction = 0.05f,
                detail = "Decrypting",
                indeterminate = true,
                badge = "DEC"
            )
        )
        writeVault(
            context = context,
            source = source,
            outputName = base,
            directory = "Decrypted",
            mimeType = "application/octet-stream",
            encrypted = false
        ) { output ->
            val input = context.contentResolver.openInputStream(source.uri)
                ?: throw IOException("Could not open ${source.name}.")
            input.use {
                QuantumVault.decrypt(it, output, password.toCharArray())
            }
        }
    }

    private suspend fun writeVault(
        context: Context,
        source: PickedFile,
        outputName: String,
        directory: String,
        mimeType: String,
        encrypted: Boolean,
        writer: (java.io.OutputStream) -> Unit
    ): CryptResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, outputName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/YaSui/$directory"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values)
                ?: throw IOException("Could not create the output file.")
            try {
                val output = resolver.openOutputStream(uri, "w")
                    ?: throw IOException("Could not open the output file.")
                output.use(writer)
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                    null,
                    null
                )
                val size = querySize(resolver, uri)
                return CryptResult(
                    uri = uri,
                    fileName = outputName,
                    size = size,
                    mimeType = mimeType,
                    location = "Downloads/YaSui/$directory",
                    encrypted = encrypted
                )
            } catch (error: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw error
            }
        }

        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val targetDirectory = File(downloads, "YaSui/$directory")
        if (!targetDirectory.exists() && !targetDirectory.mkdirs()) {
            throw IOException("Could not create the output directory.")
        }
        val destination = uniqueDestination(targetDirectory, outputName)
        try {
            FileOutputStream(destination).use(writer)
        } catch (error: Throwable) {
            runCatching { destination.delete() }
            throw error
        }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(destination.absolutePath),
            arrayOf(mimeType),
            null
        )
        return CryptResult(
            uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.files",
                destination
            ),
            fileName = destination.name,
            size = destination.length(),
            mimeType = mimeType,
            location = "Downloads/YaSui/$directory",
            encrypted = encrypted
        )
    }

    private fun safeName(raw: String): String = raw
        .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
        .trim()
        .trimStart('.')
        .take(180)
        .ifBlank { "file-${UUID.randomUUID()}" }

    private fun querySize(resolver: android.content.ContentResolver, uri: Uri): Long {
        return runCatching {
            resolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else 0L
                    } else 0L
                } ?: 0L
        }.getOrDefault(0L)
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
}
