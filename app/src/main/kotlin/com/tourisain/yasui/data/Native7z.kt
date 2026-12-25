package com.tourisain.yasui.data

import com.hzy.libp7zip.P7ZipApi
import java.io.File

object Native7z {
    val available: Boolean by lazy {
        runCatching {
            System.loadLibrary("c++_shared")
            System.loadLibrary("p7zip")
            P7ZipApi.get7zVersionInfo().isNotBlank()
        }.getOrDefault(false)
    }

    val version: String
        get() = if (available) {
            runCatching { P7ZipApi.get7zVersionInfo() }.getOrDefault("7-Zip")
        } else {
            "unavailable"
        }

    @Synchronized
    fun execute(args: List<String>): Int {
        if (!available) return 255
        return P7ZipApi.executeCommandArray(args.toTypedArray())
    }

    data class Result(
        val code: Int,
        val archiveFile: File,
        val parts: List<File>
    )

    fun create(
        workspace: File,
        baseName: String,
        files: List<File>,
        options: ArchiveOptions,
        threads: Int,
        dictionary: String
    ): Result {
        require(files.isNotEmpty())
        val archiveFile = File(workspace, "$baseName.7z")
        archiveFile.delete()

        val args = mutableListOf(
            "7z", "a", "-t7z", "-y", "-bd", "-bso0", "-bsp0",
            "-m0=lzma2", "-ms=on",
            "-mx=${when (options.level) {
                CompressionLevel.FAST -> 1
                CompressionLevel.BALANCED -> 6
                CompressionLevel.MAX -> 9
            }}",
            "-mmt=$threads",
            "-md=$dictionary"
        )
        options.password?.takeIf { it.isNotBlank() }?.let { password ->
            args += "-p$password"
            if (options.encryptNames) args += "-mhe=on"
        }
        if (options.splitBytes > 0L) {
            val volumeMb = (options.splitBytes / 1_000_000L).coerceAtLeast(1L)
            args += "-v${volumeMb}m"
        }
        args += archiveFile.absolutePath
        args += files.map { it.absolutePath }

        val code = execute(args)
        val parts = archiveParts(workspace, baseName)
        if (code != 0 && code != 1) {
            throw java.io.IOException("7-Zip failed with exit code $code.")
        }
        if (parts.isEmpty()) {
            throw java.io.IOException("7-Zip did not create an archive.")
        }
        if (options.verify) {
            val testArgs = mutableListOf("7z", "t", "-y", "-bd", "-bso0", "-bsp0")
            options.password?.takeIf { it.isNotBlank() }?.let { testArgs += "-p$it" }
            testArgs += parts.first().absolutePath
            val testCode = execute(testArgs)
            if (testCode != 0 && testCode != 1) {
                throw java.io.IOException("7-Zip integrity test failed with exit code $testCode.")
            }
        }
        return Result(code, archiveFile, parts)
    }

    fun extract(
        archive: File,
        destination: File,
        password: String? = null
    ): Int {
        destination.mkdirs()
        val args = mutableListOf(
            "7z", "x", "-y", "-aoa", "-bd", "-bso0", "-bsp0",
            "-o${destination.absolutePath}",
            archive.absolutePath
        )
        val extractPassword = password?.takeIf { it.isNotBlank() } ?: "__YaSuiNoPassword__"
        args.add(1, "-p$extractPassword")
        return execute(args)
    }

    private fun archiveParts(workspace: File, baseName: String): List<File> {
        val single = File(workspace, "$baseName.7z")
        if (single.exists()) return listOf(single)
        return workspace.listFiles()
            ?.filter { it.isFile && it.name.startsWith("$baseName.7z.") }
            ?.sortedBy { it.name }
            ?: emptyList()
    }
}
