package com.tourisain.yasui.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.tourisain.yasui.BuildConfig
import com.tourisain.yasui.data.ArchiveFormat
import com.tourisain.yasui.data.CompressionLevel

@Composable
fun SettingsOverlay(
    visible: Boolean,
    backdrop: Backdrop,
    format: ArchiveFormat,
    level: CompressionLevel,
    language: AppLanguage,
    onFormatChange: (ArchiveFormat) -> Unit,
    onLevelChange: (CompressionLevel) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenArchive: () -> Unit,
    onHistory: () -> Unit,
    onEncryptFile: () -> Unit,
    onDecryptFile: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Palette.Scrim)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = tween(400, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            SettingsCard(
                backdrop = backdrop,
                format = format,
                level = level,
                language = language,
                onFormatChange = onFormatChange,
                onLevelChange = onLevelChange,
                onLanguageChange = onLanguageChange,
                onOpenArchive = onOpenArchive,
                onHistory = onHistory,
                onEncryptFile = onEncryptFile,
                onDecryptFile = onDecryptFile,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun SettingsCard(
    backdrop: Backdrop,
    format: ArchiveFormat,
    level: CompressionLevel,
    language: AppLanguage,
    onFormatChange: (ArchiveFormat) -> Unit,
    onLevelChange: (CompressionLevel) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenArchive: () -> Unit,
    onHistory: () -> Unit,
    onEncryptFile: () -> Unit,
    onDecryptFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val shape = RoundedCornerShape(34.dp)
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(9.dp.toPx())
                    lens(20.dp.toPx(), 30.dp.toPx())
                },
                highlight = { Highlight(width = 0.8.dp, alpha = 0.9f) },
                shadow = {
                    Shadow(
                        radius = 36.dp,
                        offset = DpOffset(0.dp, 16.dp),
                        color = Color(0x2E1D1D1F)
                    )
                },
                onDrawSurface = {
                    drawRect(Palette.Paper.copy(alpha = 0.94f))
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.58f), Color.Transparent)
                        )
                    )
                }
            )
            .clip(shape)
            .verticalScroll(scroll)
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(text = s["settings"], style = SheetTitleStyle)
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                backdrop = backdrop,
                onClick = onDismiss,
                contentDescription = s["close_settings"],
                size = 36.dp
            ) {
                CloseGlyph(Modifier.size(11.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel(s["default_format"])
        Spacer(Modifier.height(10.dp))
        FormatGrid(backdrop, format, onFormatChange)

        Spacer(Modifier.height(20.dp))
        SectionLabel(s["compression"])
        Spacer(Modifier.height(10.dp))
        CompressionGrid(backdrop, level, onLevelChange)

        Spacer(Modifier.height(22.dp))
        SectionLabel(s["archive"])
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPillButton(
                backdrop = backdrop,
                label = s["open_archive"],
                onClick = onOpenArchive,
                modifier = Modifier.weight(1f),
                height = 46.dp
            )
            GlassPillButton(
                backdrop = backdrop,
                label = s["history"],
                onClick = onHistory,
                modifier = Modifier.weight(1f),
                height = 46.dp
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel(s["crypt"])
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPillButton(
                backdrop = backdrop,
                label = s["encrypt_file"],
                onClick = onEncryptFile,
                modifier = Modifier.weight(1f),
                height = 46.dp,
                dark = true
            )
            GlassPillButton(
                backdrop = backdrop,
                label = s["decrypt_file"],
                onClick = onDecryptFile,
                modifier = Modifier.weight(1f),
                height = 46.dp
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel(s["language"])
        Spacer(Modifier.height(10.dp))
        GlassSegmentedBar(
            backdrop = backdrop,
            labels = listOf("中文", "ENGLISH"),
            selectedIndex = if (language == AppLanguage.ZH) 0 else 1,
            onSelected = {
                onLanguageChange(if (it == 0) AppLanguage.ZH else AppLanguage.EN)
            },
            height = 46.dp
        )

        Spacer(Modifier.height(24.dp))
        Hairline()
        Spacer(Modifier.height(16.dp))
        InfoRow(s["developer"], "tourisain@163.com")
        Spacer(Modifier.height(10.dp))
        InfoRow(s["version"], "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = label,
            style = MetaStyle.copy(letterSpacing = 1.0.sp)
        )
        BasicText(
            text = value,
            style = MetaStyle.copy(color = Palette.InkSoft, letterSpacing = 0.2.sp)
        )
    }
}
