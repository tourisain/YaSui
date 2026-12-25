package com.tourisain.yasui.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage { ZH, EN }

private val EN = mapOf(
    "choose_files" to "CHOOSE FILES",
    "files" to "FILES",
    "add" to "ADD",
    "format" to "FORMAT",
    "compression" to "COMPRESSION",
    "compress_to" to "COMPRESS TO %s",
    "settings" to "Settings",
    "default_format" to "DEFAULT FORMAT",
    "archive" to "ARCHIVE",
    "open_archive" to "OPEN ARCHIVE",
    "history" to "HISTORY",
    "crypt" to "CRYPT",
    "encrypt_file" to "ENCRYPT FILE",
    "decrypt_file" to "DECRYPT FILE",
    "language" to "LANGUAGE",
    "developer" to "DEVELOPER",
    "version" to "VERSION",
    "close_settings" to "Close settings",
    "close" to "CLOSE",
    "options_title" to "7Z Options",
    "password" to "PASSWORD",
    "optional_password" to "Optional password",
    "encrypt_names" to "ENCRYPT FILE NAMES",
    "off" to "OFF",
    "on" to "ON",
    "split_volume" to "SPLIT VOLUME",
    "after_writing" to "AFTER WRITING",
    "no_test" to "NO TEST",
    "verify" to "VERIFY",
    "done" to "DONE",
    "cancel" to "CANCEL",
    "close_options" to "Close 7Z options",
    "extract" to "EXTRACT",
    "extract_heading" to "Open it up.",
    "password_optional" to "PASSWORD · OPTIONAL",
    "leave_empty" to "Leave empty if not encrypted",
    "extract_destination" to "Files go to Downloads/YaSui/Extracted.",
    "extracted" to "EXTRACTED",
    "extracted_heading" to "There.",
    "archive_ready" to "ARCHIVE READY",
    "done_heading" to "Done.",
    "share" to "SHARE",
    "working" to "WORKING",
    "not_saved" to "NOT SAVED",
    "something_wrong" to "Something went wrong.",
    "archive_share_title" to "Share archive",
    "history" to "History",
    "no_history" to "No archives yet.",
    "clear_history" to "CLEAR HISTORY",
    "quantum_vault" to "PQ VAULT",
    "encrypt" to "ENCRYPT",
    "decrypt" to "DECRYPT",
    "encrypt_heading" to "Lock it down.",
    "decrypt_heading" to "Unlock it.",
    "confirm_password" to "CONFIRM PASSWORD",
    "password_mismatch" to "Passwords do not match.",
    "encrypted" to "ENCRYPTED",
    "decrypted" to "DECRYPTED",
    "encrypted_heading" to "Sealed.",
    "decrypted_heading" to "Opened.",
    "crypt_done" to "DONE",
    "choose_password" to "CHOOSE PASSWORD",
    "storage_permission" to "Storage access is needed on this Android version.",
    "files_unreadable" to "The selected files could not be read.",
    "archive_unreadable" to "The archive could not be opened.",
    "archive_create_failed" to "The archive could not be created.",
    "archive_extract_failed" to "The archive could not be extracted.",
    "encrypt_failed" to "The file could not be encrypted.",
    "decrypt_failed" to "The file could not be decrypted.",
    "wrong_password" to "Wrong password or damaged file.",
    "encryption_unavailable" to "Encryption is unavailable on this device.",
    "ysq_only" to "This is not a YaSui encrypted file.",
    "history_empty_meta" to "No files",
    "smaller_percent" to "%d%% smaller",
    "volumes" to "%d volumes",
    "file" to "file",
    "files_word" to "files",
    "remove_file" to "Remove %s",
    "add_files" to "Add files",
    "compress_files" to "Compress files",
    "open_archive_desc" to "Open archive",
    "recover" to "RECOVER",
    "recover_heading" to "Find the key.",
    "try_password" to "TRY PASSWORD",
    "load_dictionary" to "LOAD DICTIONARY",
    "start_dictionary" to "START DICTIONARY",
    "brute_force" to "BRUTE FORCE",
    "recovery_note" to "Only recover files you own.",
    "recovery_not_found" to "Password not found.",
    "dictionary_loaded" to "Dictionary loaded",
    "dictionary" to "DICTIONARY",
    "developer_email" to "tourisain@163.com"
)

private val ZH = mapOf(
    "choose_files" to "选择文件",
    "files" to "文件",
    "add" to "添加",
    "format" to "格式",
    "compression" to "压缩级别",
    "compress_to" to "压缩为 %s",
    "settings" to "设置",
    "default_format" to "默认格式",
    "archive" to "压缩包",
    "open_archive" to "打开压缩包",
    "history" to "历史记录",
    "crypt" to "加密",
    "encrypt_file" to "加密文件",
    "decrypt_file" to "解密文件",
    "language" to "语言",
    "developer" to "开发者",
    "version" to "版本",
    "close_settings" to "关闭设置",
    "close" to "关闭",
    "options_title" to "7Z 选项",
    "password" to "密码",
    "optional_password" to "密码（可选）",
    "encrypt_names" to "加密文件名",
    "off" to "关闭",
    "on" to "开启",
    "split_volume" to "分卷大小",
    "after_writing" to "写入后",
    "no_test" to "不校验",
    "verify" to "校验",
    "done" to "完成",
    "cancel" to "取消",
    "close_options" to "关闭 7Z 选项",
    "extract" to "解压",
    "extract_heading" to "打开它。",
    "password_optional" to "密码 · 可选",
    "leave_empty" to "未加密请留空",
    "extract_destination" to "文件将保存到 下载/YaSui/Extracted。",
    "extracted" to "已解压",
    "extracted_heading" to "好了。",
    "archive_ready" to "压缩完成",
    "done_heading" to "完成。",
    "share" to "分享",
    "working" to "处理中",
    "not_saved" to "未保存",
    "something_wrong" to "出了点问题。",
    "archive_share_title" to "分享压缩包",
    "history" to "历史记录",
    "no_history" to "还没有压缩记录。",
    "clear_history" to "清空历史",
    "quantum_vault" to "后量子保险库",
    "encrypt" to "加密",
    "decrypt" to "解密",
    "encrypt_heading" to "封存文件。",
    "decrypt_heading" to "解锁文件。",
    "confirm_password" to "确认密码",
    "password_mismatch" to "两次密码不一致。",
    "encrypted" to "已加密",
    "decrypted" to "已解密",
    "encrypted_heading" to "已封存。",
    "decrypted_heading" to "已解锁。",
    "crypt_done" to "完成",
    "choose_password" to "设置密码",
    "storage_permission" to "此 Android 版本需要存储权限。",
    "files_unreadable" to "无法读取所选文件。",
    "archive_unreadable" to "无法打开压缩包。",
    "archive_create_failed" to "无法创建压缩包。",
    "archive_extract_failed" to "无法解压该压缩包。",
    "encrypt_failed" to "无法加密该文件。",
    "decrypt_failed" to "无法解密该文件。",
    "wrong_password" to "密码错误或文件已损坏。",
    "encryption_unavailable" to "此设备无法使用加密功能。",
    "ysq_only" to "这不是 YaSui 加密文件。",
    "history_empty_meta" to "无文件",
    "smaller_percent" to "缩小 %d%%",
    "volumes" to "%d 卷",
    "file" to "个文件",
    "files_word" to "个文件",
    "remove_file" to "移除 %s",
    "add_files" to "添加文件",
    "compress_files" to "压缩文件",
    "open_archive_desc" to "打开压缩包",
    "recover" to "密码恢复",
    "recover_heading" to "找回钥匙。",
    "try_password" to "尝试密码",
    "load_dictionary" to "加载词典",
    "start_dictionary" to "词典破解",
    "brute_force" to "暴力破解",
    "recovery_note" to "仅限恢复你拥有的文件。",
    "recovery_not_found" to "未找到密码。",
    "dictionary_loaded" to "词典已加载",
    "dictionary" to "词典",
    "developer_email" to "tourisain@163.com"
)

data class Strings(val language: AppLanguage) {
    private val map = if (language == AppLanguage.ZH) ZH else EN
    val isChinese: Boolean get() = language == AppLanguage.ZH

    operator fun get(key: String): String = map[key] ?: EN[key] ?: key
    fun format(key: String, vararg args: Any): String =
        String.format(Locale.ROOT, get(key), *args)

    fun fileCount(count: Int): String =
        if (isChinese) "$count ${if (count == 1) "个文件" else "个文件"}" else
            "$count ${if (count == 1) "file" else "files"}"

    fun progressDetail(detail: String): String {
        if (!isChinese) return detail
        val reading = Regex("""Reading (\d+) of (\d+)""").matchEntire(detail)
        if (reading != null) return "正在读取 ${reading.groupValues[1]}/${reading.groupValues[2]}"
        val ready = Regex("""(\d+) files ready""").matchEntire(detail)
        if (ready != null) return "已准备 ${ready.groupValues[1]} 个文件"
        if (detail == "1 file ready") return "已准备 1 个文件"
        val compressing = Regex("""Compressing (\d+) of (\d+)""").matchEntire(detail)
        if (compressing != null) return "正在压缩 ${compressing.groupValues[1]}/${compressing.groupValues[2]}"
        val extracting = Regex("""Extracting (\d+) (?:entry|entries)""").matchEntire(detail)
        if (extracting != null) return "正在解压 ${extracting.groupValues[1]} 项"
        val saving = Regex("""Saving (\d+) of (\d+)""").matchEntire(detail)
        if (saving != null) return "正在写入 ${saving.groupValues[1]}/${saving.groupValues[2]}"
        val threads = Regex("""(7Z|ZIP) · (\d+) threads""").matchEntire(detail)
        if (threads != null) return "${threads.groupValues[1]} · ${threads.groupValues[2]} 线程"
        return when (detail) {
            "Getting ready" -> "准备中"
            "Opening archive" -> "正在打开压缩包"
            "Encrypting" -> "正在加密"
            "Decrypting" -> "正在解密"
            "Recovering" -> "正在恢复密码"
            "Saving to Downloads" -> "正在保存到下载目录"
            "Saved to Downloads" -> "已保存到下载目录"
            "Finishing" -> "正在收尾"
            "7Z verified" -> "7Z 校验通过"
            "7Z complete" -> "7Z 完成"
            "Streaming sources" -> "正在读取源文件"
            "Sources ready" -> "源文件已就绪"
            else -> detail
        }
    }
}

val LocalStrings = staticCompositionLocalOf { Strings(AppLanguage.EN) }
