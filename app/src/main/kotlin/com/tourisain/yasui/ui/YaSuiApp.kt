package com.tourisain.yasui.ui

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tourisain.yasui.data.ArchiveEngine
import com.tourisain.yasui.data.ArchiveFormat
import com.tourisain.yasui.data.ArchiveHistoryStore
import com.tourisain.yasui.data.ArchiveOptions
import com.tourisain.yasui.data.ArchiveRecord
import com.tourisain.yasui.data.CompressionLevel
import com.tourisain.yasui.data.CompressionProgress
import com.tourisain.yasui.data.CompressionStage
import com.tourisain.yasui.data.CryptoEngine
import com.tourisain.yasui.data.CryptResult
import com.tourisain.yasui.data.ExtractionEngine
import com.tourisain.yasui.data.ExtractionResult
import com.tourisain.yasui.data.Native7z
import com.tourisain.yasui.data.MaskSpec
import com.tourisain.yasui.data.PasswordRecoveryEngine
import com.tourisain.yasui.data.RecoveryProgress
import com.tourisain.yasui.data.DefaultPasswords
import com.tourisain.yasui.data.PickedFile
import com.tourisain.yasui.data.QuantumVault
import com.tourisain.yasui.data.SavedArchive
import com.tourisain.yasui.data.displayTotalBytes
import com.tourisain.yasui.data.formatBytes
import com.tourisain.yasui.data.readPickedFile
import com.tourisain.yasui.service.CompressionService
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun YaSuiApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("yasui.preferences", Context.MODE_PRIVATE)
    }
    val historyStore = remember(context) { ArchiveHistoryStore(context) }

    var files by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var formatName by rememberSaveable {
        mutableStateOf(prefs.getString("default_format", ArchiveFormat.ZIP.name) ?: ArchiveFormat.ZIP.name)
    }
    var levelName by rememberSaveable {
        mutableStateOf(
            prefs.getString("default_level", CompressionLevel.BALANCED.name)
                ?: CompressionLevel.BALANCED.name
        )
    }
    var language by rememberSaveable {
        mutableStateOf(
            prefs.getString(
                "language",
                if (Locale.getDefault().language == "zh") AppLanguage.ZH.name else AppLanguage.EN.name
            ) ?: AppLanguage.EN.name
        )
    }
    var settingsVisible by remember { mutableStateOf(false) }
    var historyVisible by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(historyStore.load()) }
    var advancedVisible by remember { mutableStateOf(false) }
    var extractTarget by remember { mutableStateOf<PickedFile?>(null) }
    var extractVisible by remember { mutableStateOf(false) }
    var extractPassword by remember { mutableStateOf("") }
    var extractionResult by remember { mutableStateOf<ExtractionResult?>(null) }
    var cryptMode by remember { mutableStateOf<CryptMode?>(null) }
    var cryptTarget by remember { mutableStateOf<PickedFile?>(null) }
    var cryptPassword by remember { mutableStateOf("") }
    var cryptConfirm by remember { mutableStateOf("") }
    var cryptResult by remember { mutableStateOf<CryptResult?>(null) }
    var recoveryTarget by remember { mutableStateOf<PickedFile?>(null) }
    var recoveryVisible by remember { mutableStateOf(false) }
    var recoveryPassword by remember { mutableStateOf("") }
    var dictionaryTarget by remember { mutableStateOf<PickedFile?>(null) }
    var pendingRecoveryKind by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<SavedArchive?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<CompressionProgress?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var encryptNames by remember { mutableStateOf(prefs.getBoolean("encrypt_names", false)) }
    var splitMb by remember { mutableStateOf(prefs.getInt("split_mb", 0)) }
    var verify by remember { mutableStateOf(prefs.getBoolean("verify_after_write", true)) }

    val format = ArchiveFormat.entries.firstOrNull { it.name == formatName } ?: ArchiveFormat.ZIP
    val level = CompressionLevel.entries.firstOrNull { it.name == levelName }
        ?: CompressionLevel.BALANCED
    val appLanguage = AppLanguage.entries.firstOrNull { it.name == language } ?: AppLanguage.EN
    val strings = remember(appLanguage) { Strings(appLanguage) }
    val native7zAvailable = remember { Native7z.available }
    val backdrop = rememberLayerBackdrop()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            context.cacheDir.listFiles()
                ?.filter {
                    it.isDirectory && it.name.startsWith("yasui-") &&
                        System.currentTimeMillis() - it.lastModified() > 3_600_000L
                }
                ?.forEach { it.deleteRecursively() }
        }
    }

    fun setFormat(next: ArchiveFormat) {
        formatName = next.name
        prefs.edit().putString("default_format", next.name).apply()
        if (next != ArchiveFormat.SEVEN_Z) advancedVisible = false
    }

    fun setLevel(next: CompressionLevel) {
        levelName = next.name
        prefs.edit().putString("default_level", next.name).apply()
    }

    fun setEncryptNames(next: Boolean) {
        encryptNames = next
        prefs.edit().putBoolean("encrypt_names", next).apply()
    }

    fun setSplitMb(next: Int) {
        splitMb = next
        prefs.edit().putInt("split_mb", next).apply()
    }

    fun setVerify(next: Boolean) {
        verify = next
        prefs.edit().putBoolean("verify_after_write", next).apply()
    }

    fun setLanguage(next: AppLanguage) {
        language = next.name
        prefs.edit().putString("language", next.name).apply()
    }

    fun performCompression() {
        if (progress != null || files.isEmpty()) return
        val snapshot = files.toList()
        val sourceFileCount = snapshot.size
        val options = ArchiveOptions(
            format = format,
            level = level,
            password = if (format == ArchiveFormat.SEVEN_Z) password.takeIf { it.isNotBlank() } else null,
            encryptNames = format == ArchiveFormat.SEVEN_Z && encryptNames,
            splitBytes = if (format == ArchiveFormat.SEVEN_Z) splitMb * 1_000_000L else 0L,
            verify = format == ArchiveFormat.SEVEN_Z && verify,
            threads = 0
        )
        var lastEmit = 0L
        var lastStage: CompressionStage? = null

        progress = CompressionProgress(
            stage = CompressionStage.PREPARING,
            fraction = 0f,
            detail = "Getting ready"
        )
        CompressionService.start(
            context,
            if (strings.isChinese) {
                "正在压缩 ${snapshot.size} 个文件 · ${format.label}"
            } else {
                "Compressing ${snapshot.size} ${if (snapshot.size == 1) "file" else "files"} · ${format.label}"
            }
        )
        job = scope.launch {
            try {
                val saved = ArchiveEngine.compress(
                    context = context,
                    sources = snapshot,
                    options = options
                ) { update ->
                    val now = SystemClock.elapsedRealtime()
                    if (update.stage != lastStage || now - lastEmit >= 80L || update.fraction >= 0.999f) {
                        lastEmit = now
                        lastStage = update.stage
                        progress = update
                    }
                }
                result = saved
                files = emptyList()
                history = historyStore.add(
                    ArchiveRecord(
                        id = ArchiveHistoryStore.newId(),
                        fileName = saved.fileName,
                        format = options.format.label,
                        size = saved.size,
                        sourceSize = saved.sourceSize,
                        fileCount = sourceFileCount,
                        createdAt = System.currentTimeMillis(),
                        mimeType = saved.mimeType,
                        uris = saved.parts.map { it.uri.toString() }
                    )
                )
            } catch (_: CancellationException) {
            } catch (error: Throwable) {
                errorMessage = error.message
                    ?.lineSequence()
                    ?.firstOrNull { it.isNotBlank() }
                    ?.take(220)
                    ?: strings["archive_create_failed"]
            } finally {
                progress = null
                job = null
                CompressionService.stop(context)
            }
        }
    }

    fun performExtraction() {
        val target = extractTarget ?: return
        if (progress != null) return
        val archivePassword = extractPassword
        progress = CompressionProgress(
            stage = CompressionStage.PREPARING,
            fraction = 0f,
            detail = "Opening archive",
            indeterminate = true
        )
        CompressionService.start(
            context,
            if (strings.isChinese) "正在解压 ${target.name}" else "Extracting ${target.name}"
        )
        job = scope.launch {
            try {
                val extracted = ExtractionEngine.extract(
                    context = context,
                    archiveFile = target,
                    password = archivePassword.takeIf { it.isNotBlank() },
                    onProgress = { progress = it }
                )
                extractionResult = extracted
                extractVisible = false
                extractTarget = null
                extractPassword = ""
            } catch (_: CancellationException) {
            } catch (error: Throwable) {
                errorMessage = error.message
                    ?.lineSequence()
                    ?.firstOrNull { it.isNotBlank() }
                    ?.take(220)
                    ?: strings["archive_extract_failed"]
            } finally {
                progress = null
                job = null
                CompressionService.stop(context)
            }
        }
    }

    fun performCrypt() {
        val target = cryptTarget ?: return
        val mode = cryptMode ?: return
        if (progress != null || cryptPassword.isBlank()) return
        val currentPassword = cryptPassword
        progress = CompressionProgress(
            stage = CompressionStage.PREPARING,
            fraction = 0.02f,
            detail = if (mode == CryptMode.ENCRYPT) "Encrypting" else "Decrypting",
            indeterminate = true,
            badge = if (mode == CryptMode.ENCRYPT) "ENC" else "DEC"
        )
        CompressionService.start(
            context,
            if (strings.isChinese) {
                if (mode == CryptMode.ENCRYPT) "正在加密 ${target.name}" else "正在解密 ${target.name}"
            } else {
                if (mode == CryptMode.ENCRYPT) "Encrypting ${target.name}" else "Decrypting ${target.name}"
            }
        )
        job = scope.launch {
            try {
                cryptResult = if (mode == CryptMode.ENCRYPT) {
                    CryptoEngine.encrypt(context, target, currentPassword) { progress = it }
                } else {
                    CryptoEngine.decrypt(context, target, currentPassword) { progress = it }
                }
                cryptTarget = null
                cryptMode = null
                cryptPassword = ""
                cryptConfirm = ""
            } catch (_: CancellationException) {
            } catch (error: QuantumVault.InvalidPasswordException) {
                errorMessage = strings["wrong_password"]
            } catch (error: Throwable) {
                errorMessage = error.message
                    ?.lineSequence()
                    ?.firstOrNull { it.isNotBlank() }
                    ?.take(220)
                    ?: if (mode == CryptMode.ENCRYPT) strings["encrypt_failed"] else strings["decrypt_failed"]
            } finally {
                progress = null
                job = null
                CompressionService.stop(context)
            }
        }
    }

    fun runRecovery(kind: String) {
        val target = recoveryTarget ?: return
        if (progress != null) return
        progress = CompressionProgress(
            stage = CompressionStage.PREPARING,
            fraction = 0.02f,
            detail = "Recovering",
            indeterminate = true,
            badge = "REC"
        )
        CompressionService.start(
            context,
            if (strings.isChinese) "正在恢复密码" else "Recovering password"
        )
        job = scope.launch {
            try {
                if (kind == "manual") {
                    if (recoveryPassword.isBlank()) return@launch
                    extractionResult = ExtractionEngine.extract(
                        context = context,
                        archiveFile = target,
                        password = recoveryPassword,
                        onProgress = { progress = it }
                    )
                    recoveryVisible = false
                    recoveryTarget = null
                    recoveryPassword = ""
                } else {
                    val dictionary = if (kind == "dictionary") {
                        val custom = dictionaryTarget?.let { readDictionary(context, it) }.orEmpty()
                        (DefaultPasswords.ALL + custom).distinct()
                    } else {
                        emptyList()
                    }
                    val mask = if (kind == "brute") {
                        MaskSpec(
                            characters = "0123456789abcdefghijklmnopqrstuvwxyz",
                            minLength = 1,
                            maxLength = 4
                        )
                    } else {
                        null
                    }
                    val found = PasswordRecoveryEngine.recover(
                        context = context,
                        source = target,
                        dictionary = dictionary,
                        mask = mask,
                        threads = minOf(4, Runtime.getRuntime().availableProcessors())
                    ) { update ->
                        progress = CompressionProgress(
                            stage = CompressionStage.COMPRESSING,
                            fraction = 0.05f,
                            detail = if (strings.isChinese) {
                                "正在尝试 ${update.current}"
                            } else {
                                "Trying ${update.current}"
                            },
                            indeterminate = true,
                            badge = "REC"
                        )
                    }
                    if (found == null) {
                        errorMessage = strings["recovery_not_found"]
                    } else {
                        extractionResult = ExtractionEngine.extract(
                            context = context,
                            archiveFile = target,
                            password = found,
                            onProgress = { progress = it }
                        )
                        recoveryVisible = false
                        recoveryTarget = null
                        recoveryPassword = ""
                    }
                }
            } catch (_: CancellationException) {
            } catch (error: Throwable) {
                errorMessage = error.message
                    ?.lineSequence()
                    ?.firstOrNull { it.isNotBlank() }
                    ?.take(220)
                    ?: strings["wrong_password"]
            } finally {
                progress = null
                job = null
                CompressionService.stop(context)
            }
        }
    }

    val storagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingPermissionAction) {
                "extract" -> performExtraction()
                "crypt" -> performCrypt()
                "recovery" -> pendingRecoveryKind?.let { runRecovery(it) }
                else -> performCompression()
            }
        } else {
            errorMessage = strings["storage_permission"]
        }
        pendingPermissionAction = null
    }

    fun requestCompression() {
        if (format == ArchiveFormat.SEVEN_Z &&
            (password.isNotBlank() || splitMb > 0) &&
            !native7zAvailable
        ) {
            errorMessage = strings["encryption_unavailable"]
            return
        }
        val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            pendingPermissionAction = "compress"
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            performCompression()
        }
    }

    fun requestExtraction() {
        val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            pendingPermissionAction = "extract"
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            performExtraction()
        }
    }

    fun requestCrypt() {
        val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            pendingPermissionAction = "crypt"
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            performCrypt()
        }
    }

    fun requestRecovery(kind: String) {
        pendingRecoveryKind = kind
        val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            pendingPermissionAction = "recovery"
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            runRecovery(kind)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val incoming = uris.mapNotNull { uri -> readPickedFile(context, uri) }
        if (incoming.isEmpty()) {
            errorMessage = strings["files_unreadable"]
            return@rememberLauncherForActivityResult
        }
        val existing = files.map { it.uri.toString() }.toSet()
        files = files + incoming.filter { it.uri.toString() !in existing }
    }

    val archivePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val picked = readPickedFile(context, uri)
        if (picked == null) {
            errorMessage = strings["archive_unreadable"]
        } else {
            extractTarget = picked
            extractPassword = ""
            extractVisible = true
        }
    }

    val encryptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val picked = readPickedFile(context, uri)
        if (picked == null) {
            errorMessage = strings["files_unreadable"]
        } else {
            cryptTarget = picked
            cryptMode = CryptMode.ENCRYPT
            cryptPassword = ""
            cryptConfirm = ""
        }
    }

    val decryptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val picked = readPickedFile(context, uri)
        if (picked == null) {
            errorMessage = strings["files_unreadable"]
        } else if (!picked.name.endsWith(QuantumVault.EXTENSION, ignoreCase = true)) {
            recoveryTarget = picked
            recoveryPassword = ""
            dictionaryTarget = null
            recoveryVisible = true
        } else {
            cryptTarget = picked
            cryptMode = CryptMode.DECRYPT
            cryptPassword = ""
            cryptConfirm = ""
        }
    }

    val dictionaryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            dictionaryTarget = readPickedFile(context, uri)
        }
    }

    BackHandler(
        enabled = progress != null || extractVisible || extractionResult != null ||
            cryptTarget != null || cryptResult != null || recoveryTarget != null ||
            advancedVisible ||
            settingsVisible || historyVisible || result != null || errorMessage != null
    ) {
        when {
            progress != null -> job?.cancel()
            cryptTarget != null -> {
                cryptTarget = null
                cryptMode = null
                cryptPassword = ""
                cryptConfirm = ""
            }
            cryptResult != null -> cryptResult = null
            recoveryTarget != null -> {
                recoveryTarget = null
                recoveryVisible = false
                recoveryPassword = ""
                dictionaryTarget = null
            }
            extractVisible -> extractVisible = false
            extractionResult != null -> extractionResult = null
            historyVisible -> historyVisible = false
            advancedVisible -> advancedVisible = false
            settingsVisible -> settingsVisible = false
            result != null -> result = null
            errorMessage != null -> errorMessage = null
        }
    }

    DisposableEffect(progress != null) {
        view.keepScreenOn = progress != null
        onDispose { view.keepScreenOn = false }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.AppleWhite)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            ) {
                YaSuiBackground(Modifier.fillMaxSize())
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 64.dp)
            ) {
                if (files.isEmpty()) {
                    EmptyContent(
                        backdrop = backdrop,
                        onChoose = { filePicker.launch(arrayOf("*/*")) }
                    )
                } else {
                    SelectionContent(
                        backdrop = backdrop,
                        files = files,
                        format = format,
                        level = level,
                        onAdd = { filePicker.launch(arrayOf("*/*")) },
                        onRemove = { file -> files = files.filterNot { it.uri == file.uri } },
                        onFormatChange = { setFormat(it) },
                        onLevelChange = { setLevel(it) },
                        onCompress = { requestCompression() },
                        showAdvanced = format == ArchiveFormat.SEVEN_Z && native7zAvailable,
                        onAdvanced = { advancedVisible = true }
                    )
                }
            }

            YaSuiTopBar(
                backdrop = backdrop,
                onSettings = { settingsVisible = true }
            )

            SettingsOverlay(
                visible = settingsVisible,
                backdrop = backdrop,
                format = format,
                level = level,
                language = appLanguage,
                onFormatChange = { setFormat(it) },
                onLevelChange = { setLevel(it) },
                onLanguageChange = { setLanguage(it) },
                onOpenArchive = {
                    settingsVisible = false
                    archivePicker.launch(arrayOf("*/*"))
                },
                onHistory = {
                    settingsVisible = false
                    historyVisible = true
                },
                onEncryptFile = {
                    settingsVisible = false
                    encryptPicker.launch(arrayOf("*/*"))
                },
                onDecryptFile = {
                    settingsVisible = false
                    decryptPicker.launch(arrayOf("*/*"))
                },
                onDismiss = { settingsVisible = false }
            )

            AdvancedOverlay(
                visible = advancedVisible,
                backdrop = backdrop,
                password = password,
                onPasswordChange = { password = it },
                encryptNames = encryptNames,
                onEncryptNamesChange = { setEncryptNames(it) },
                splitMb = splitMb,
                onSplitChange = { setSplitMb(it) },
                verify = verify,
                onVerifyChange = { setVerify(it) },
                onDismiss = { advancedVisible = false }
            )

            if (extractVisible) {
                extractTarget?.let { archive ->
                    ExtractOverlay(
                        archiveName = archive.name,
                        backdrop = backdrop,
                        password = extractPassword,
                        onPasswordChange = { extractPassword = it },
                        onDismiss = {
                            extractVisible = false
                            extractTarget = null
                            extractPassword = ""
                        },
                        onExtract = { requestExtraction() }
                    )
                }
            }

            extractionResult?.let { extracted ->
                ExtractResultOverlay(
                    result = extracted,
                    backdrop = backdrop,
                    onDismiss = { extractionResult = null }
                )
            }

            if (cryptTarget != null && cryptMode != null) {
                CryptOverlay(
                    mode = cryptMode!!,
                    targetName = cryptTarget!!.name,
                    backdrop = backdrop,
                    password = cryptPassword,
                    confirm = cryptConfirm,
                    onPasswordChange = { cryptPassword = it },
                    onConfirmChange = { cryptConfirm = it },
                    onDismiss = {
                        cryptTarget = null
                        cryptMode = null
                        cryptPassword = ""
                        cryptConfirm = ""
                    },
                    onConfirm = { requestCrypt() }
                )
            }

            cryptResult?.let { crypted ->
                CryptResultOverlay(
                    result = crypted,
                    backdrop = backdrop,
                    onDismiss = { cryptResult = null }
                )
            }

            if (recoveryVisible) {
            recoveryTarget?.let { archive ->
                RecoveryOverlay(
                    targetName = archive.name,
                    backdrop = backdrop,
                    password = recoveryPassword,
                    dictionaryName = dictionaryTarget?.name,
                    onPasswordChange = { recoveryPassword = it },
                    onLoadDictionary = { dictionaryPicker.launch(arrayOf("text/*", "*/*")) },
                    onTryPassword = { requestRecovery("manual") },
                    onStartDictionary = { requestRecovery("dictionary") },
                    onBruteForce = { requestRecovery("brute") },
                    onDismiss = {
                        recoveryVisible = false
                        recoveryTarget = null
                        recoveryPassword = ""
                        dictionaryTarget = null
                    }
                )
            }
        }

        HistoryOverlay(
                visible = historyVisible,
                records = history,
                backdrop = backdrop,
                onShare = { record -> shareHistoryRecord(context, record) },
                onClear = { history = historyStore.clear() },
                onDismiss = { historyVisible = false }
            )

            result?.let { archive ->
                ResultOverlay(
                    archive = archive,
                    backdrop = backdrop,
                    onDismiss = { result = null },
                    onShare = { shareArchive(context, archive, strings["archive_share_title"]) },
                    onEncrypt = {
                        cryptTarget = PickedFile(
                            uri = archive.uri,
                            name = archive.fileName,
                            size = archive.size,
                            mimeType = archive.mimeType,
                            lastModified = System.currentTimeMillis()
                        )
                        cryptMode = CryptMode.ENCRYPT
                        cryptPassword = ""
                        cryptConfirm = ""
                        result = null
                    }
                )
            }

            progress?.let { current ->
                ProgressOverlay(
                    progress = current,
                    backdrop = backdrop,
                    onCancel = { job?.cancel() }
                )
            }

            errorMessage?.let { message ->
                ErrorOverlay(
                    message = message,
                    backdrop = backdrop,
                    onDismiss = { errorMessage = null }
                )
            }
        }
    }
}

@Composable
private fun YaSuiTopBar(
    backdrop: com.kyant.backdrop.Backdrop,
    onSettings: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = "YaSui",
            style = WordmarkStyle
        )
        Spacer(Modifier.weight(1f))
        GlassIconButton(
            backdrop = backdrop,
            onClick = onSettings,
            contentDescription = s["settings"],
            size = 42.dp
        ) {
            TuneGlyph(Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EmptyContent(
    backdrop: com.kyant.backdrop.Backdrop,
    onChoose: () -> Unit
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))

        LiquidGlassButton(
            backdrop = backdrop,
            onClick = onChoose,
            modifier = Modifier
                .height(56.dp)
                .widthIn(min = 212.dp),
            contentPadding = PaddingValues(horizontal = 25.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                PlusGlyph(Modifier.size(13.dp))
                BasicText(s["choose_files"], style = ButtonStyle)
            }
        }

        Spacer(Modifier.height(20.dp))
        BasicText(
            text = ArchiveFormat.entries.joinToString("   ") { it.label },
            style = MetaStyle.copy(
                fontSize = 8.5.sp,
                letterSpacing = 1.35.sp,
                color = Palette.Muted.copy(alpha = 0.85f)
            )
        )

        Spacer(Modifier.weight(1.16f))
    }
}

@Composable
private fun SelectionContent(
    backdrop: com.kyant.backdrop.Backdrop,
    files: List<PickedFile>,
    format: ArchiveFormat,
    level: CompressionLevel,
    onAdd: () -> Unit,
    onRemove: (PickedFile) -> Unit,
    onFormatChange: (ArchiveFormat) -> Unit,
    onLevelChange: (CompressionLevel) -> Unit,
    onCompress: () -> Unit,
    showAdvanced: Boolean,
    onAdvanced: () -> Unit
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                BasicText(s["files"], style = EyebrowStyle)
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = "${s.fileCount(files.size)}  ·  ${displayTotalBytes(files)}",
                    style = MetaStyle.copy(letterSpacing = 0.45.sp)
                )
            }
            Spacer(Modifier.weight(1f))
            LiquidGlassButton(
                backdrop = backdrop,
                onClick = onAdd,
                modifier = Modifier.height(34.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                contentDescription = s["add_files"]
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    PlusGlyph(Modifier.size(10.dp))
                    BasicText(
                        s["add"],
                        style = ButtonStyle.copy(fontSize = 8.5.sp, letterSpacing = 1.2.sp)
                    )
                }
            }
            if (showAdvanced) {
                Spacer(Modifier.size(8.dp))
                GlassIconButton(
                    backdrop = backdrop,
                    onClick = onAdvanced,
                    contentDescription = s["options_title"],
                    size = 34.dp
                ) {
                    MoreGlyph(Modifier.size(12.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(files, key = { it.uri.toString() }) { file ->
                FileRow(
                    file = file,
                    backdrop = backdrop,
                    onRemove = { onRemove(file) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionLabel(s["format"])
        Spacer(Modifier.height(10.dp))
        FormatGrid(
            backdrop = backdrop,
            selected = format,
            onSelect = onFormatChange
        )

        AnimatedVisibility(
            visible = format.hasCompression,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140))
        ) {
            Column {
                Spacer(Modifier.height(15.dp))
                SectionLabel(s["compression"])
                Spacer(Modifier.height(10.dp))
                CompressionGrid(
                    backdrop = backdrop,
                    selected = level,
                    onSelect = onLevelChange
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        LiquidGlassButton(
            backdrop = backdrop,
            onClick = onCompress,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            dark = true,
            contentPadding = PaddingValues(0.dp),
            contentDescription = s["compress_files"]
        ) {
            BasicText(
                text = s.format("compress_to", format.label),
                style = ButtonStyle.copy(color = Palette.PureWhite)
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun FileRow(
    file: PickedFile,
    backdrop: com.kyant.backdrop.Backdrop,
    onRemove: () -> Unit
) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(
                    text = file.name,
                    style = FileNameStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = if (file.size >= 0) {
                        "${file.extensionLabel}  ·  ${formatBytes(file.size)}"
                    } else {
                        file.extensionLabel
                    },
                    style = FileMetaStyle
                )
            }
            Spacer(Modifier.size(10.dp))
            GlassIconButton(
                backdrop = backdrop,
                onClick = onRemove,
                contentDescription = s.format("remove_file", file.name),
                size = 30.dp
            ) {
                CloseGlyph(Modifier.size(9.dp))
            }
        }
        Hairline()
    }
}

private fun readDictionary(context: Context, picked: PickedFile): List<String> {
    return runCatching {
        context.contentResolver.openInputStream(picked.uri)?.bufferedReader()?.useLines { lines ->
            lines.map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .take(200_000)
                .toList()
        }.orEmpty()
    }.getOrDefault(emptyList())
}

private fun shareHistoryRecord(context: Context, record: ArchiveRecord) {
    runCatching {
        val uris = record.uris.map { Uri.parse(it) }
        if (uris.isEmpty()) return@runCatching
        val send = Intent(
            if (uris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
        ).apply {
            type = record.mimeType
            if (uris.size > 1) {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            } else {
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
            clipData = ClipData.newUri(context.contentResolver, record.fileName, uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, record.fileName))
    }
}

private fun shareArchive(context: Context, archive: SavedArchive, title: String) {
    runCatching {
        val uris = archive.parts.map { it.uri }
        val send = Intent(
            if (uris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
        ).apply {
            type = archive.mimeType
            if (uris.size > 1) {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            } else {
                putExtra(Intent.EXTRA_STREAM, archive.uri)
            }
            clipData = ClipData.newUri(context.contentResolver, archive.fileName, uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }
}
