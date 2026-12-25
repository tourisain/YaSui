package com.tourisain.yasui.data

enum class ArchiveFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val hasCompression: Boolean
) {
    ZIP("ZIP", "zip", "application/zip", true),
    SEVEN_Z("7Z", "7z", "application/x-7z-compressed", true),
    TAR("TAR", "tar", "application/x-tar", false),
    TAR_GZ("TAR.GZ", "tar.gz", "application/gzip", true),
    TAR_XZ("TAR.XZ", "tar.xz", "application/x-xz", true),
    TAR_ZST("TAR.ZST", "tar.zst", "application/zstd", true)
}

enum class CompressionLevel(val label: String) {
    FAST("Fast"),
    BALANCED("Balanced"),
    MAX("Max")
}

fun archiveMimeType(format: ArchiveFormat): String = format.mimeType

data class ArchiveOptions(
    val format: ArchiveFormat,
    val level: CompressionLevel,
    val password: String? = null,
    val encryptNames: Boolean = false,
    val splitBytes: Long = 0L,
    val verify: Boolean = true,
    val threads: Int = 0
) {
    val hasPassword: Boolean get() = !password.isNullOrBlank()
}
