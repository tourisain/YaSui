package com.tourisain.yasui.data

import android.content.Context
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import me.zhanghai.android.libarchive.Archive
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

data class RecoveryProgress(
    val tried: Long,
    val total: Long,
    val current: String
)

data class MaskSpec(
    val characters: String = "0123456789abcdefghijklmnopqrstuvwxyz",
    val minLength: Int = 1,
    val maxLength: Int = 4
)

object PasswordRecoveryEngine {
    private const val MAX_CANDIDATES = 2_000_000L

    suspend fun recover(
        context: Context,
        source: PickedFile,
        dictionary: List<String>,
        mask: MaskSpec?,
        threads: Int,
        onProgress: (RecoveryProgress) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        val cache = File(context.cacheDir, "recovery-${System.nanoTime()}.bin")
        try {
            val input = context.contentResolver.openInputStream(source.uri)
                ?: throw IOException("Could not open the archive.")
            input.use { stream ->
                FileOutputStream(cache).use { output -> stream.copyTo(output) }
            }

            val candidates = CandidateSource(dictionary, mask)
            val total = candidates.total
            val found = AtomicReference<String?>(null)
            val tried = AtomicLong(0)
            val cancelled = AtomicBoolean(false)
            val nullDevice = ParcelFileDescriptor.open(
                File("/dev/null"),
                ParcelFileDescriptor.MODE_WRITE_ONLY
            )
            val workerCount = threads.coerceIn(1, 4)
            val pool = Executors.newFixedThreadPool(workerCount)
            val latch = CountDownLatch(workerCount)
            val progressLock = Any()
            val lastUpdate = AtomicLong(0)
            val activeJob = coroutineContext[Job]

            try {
                repeat(workerCount) {
                    pool.execute {
                        try {
                            while (!cancelled.get() && found.get() == null) {
                                if (activeJob?.isActive == false) {
                                    cancelled.set(true)
                                    break
                                }
                                val candidate = candidates.next() ?: break
                                val count = tried.incrementAndGet()
                                val success = runCatching {
                                    verify(cache, candidate, nullDevice.fd)
                                }.getOrDefault(false)
                                if (success) {
                                    found.compareAndSet(null, candidate)
                                    cancelled.set(true)
                                    break
                                }
                                val now = System.currentTimeMillis()
                                if (now - lastUpdate.get() > 120) {
                                    lastUpdate.set(now)
                                    synchronized(progressLock) {
                                        onProgress(
                                            RecoveryProgress(
                                                tried = count,
                                                total = total,
                                                current = candidate
                                            )
                                        )
                                    }
                                }
                                if (count >= MAX_CANDIDATES) {
                                    cancelled.set(true)
                                    break
                                }
                            }
                        } finally {
                            latch.countDown()
                        }
                    }
                }
                latch.await()
            } finally {
                pool.shutdownNow()
                runCatching { pool.awaitTermination(2, TimeUnit.SECONDS) }
                runCatching { nullDevice.close() }
            }
            found.get()
        } finally {
            cache.delete()
        }
    }

    private fun verify(archiveFile: File, password: String, nullFd: Int): Boolean {
        val archive = Archive.readNew()
        try {
            Archive.readSupportFilterAll(archive)
            Archive.readSupportFormatAll(archive)
            Archive.readAddPassphrase(archive, password.toByteArray(StandardCharsets.UTF_8))
            Archive.readOpenFileName(
                archive,
                archiveFile.absolutePath.toByteArray(StandardCharsets.UTF_8),
                1024 * 1024
            )
            val entry = Archive.readNextHeader(archive)
            if (entry == 0L) return false
            try {
                Archive.readDataIntoFd(archive, nullFd)
            } finally {
                me.zhanghai.android.libarchive.ArchiveEntry.free(entry)
            }
            return true
        } catch (_: Throwable) {
            return false
        } finally {
            runCatching { Archive.readFree(archive) }
        }
    }

    private class CandidateSource(
        private val dictionary: List<String>,
        private val mask: MaskSpec?
    ) {
        private var dictionaryIndex = 0
        private var length = mask?.minLength ?: 0
        private var indices: IntArray = IntArray(0)
        private var maskStarted = false
        private var maskDone = mask == null
        val total: Long = run {
            var count = dictionary.size.toLong()
            if (mask != null) {
                for (l in mask.minLength..mask.maxLength) {
                    count += pow(mask.characters.length.toLong(), l)
                }
            }
            count.coerceAtMost(MAX_CANDIDATES)
        }

        @Synchronized
        fun next(): String? {
            if (dictionaryIndex < dictionary.size) {
                return dictionary[dictionaryIndex++]
            }
            if (maskDone || mask == null) return null
            if (!maskStarted) {
                maskStarted = true
                length = mask.minLength
                indices = IntArray(length)
            }
            while (length <= mask.maxLength) {
                val value = buildString {
                    indices.forEach { append(mask.characters[it]) }
                }
                var position = length - 1
                while (position >= 0) {
                    indices[position]++
                    if (indices[position] < mask.characters.length) break
                    indices[position] = 0
                    position--
                }
                if (position < 0) {
                    length++
                    if (length <= mask.maxLength) indices = IntArray(length)
                }
                return value
            }
            maskDone = true
            return null
        }

        private fun pow(base: Long, exponent: Int): Long {
            var result = 1L
            repeat(exponent) {
                if (result > Long.MAX_VALUE / base) return Long.MAX_VALUE
                result *= base
            }
            return result
        }
    }
}
