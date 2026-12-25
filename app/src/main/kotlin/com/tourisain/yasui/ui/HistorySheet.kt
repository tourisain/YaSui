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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.tourisain.yasui.data.ArchiveRecord
import com.tourisain.yasui.data.formatBytes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryOverlay(
    visible: Boolean,
    records: List<ArchiveRecord>,
    backdrop: Backdrop,
    onShare: (ArchiveRecord) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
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
            val shape = RoundedCornerShape(34.dp)
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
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
                                    listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
                                )
                            )
                        }
                    )
                    .clip(shape)
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(s["history"], style = SheetTitleStyle)
                    Spacer(Modifier.weight(1f))
                    GlassIconButton(
                        backdrop = backdrop,
                        onClick = onDismiss,
                        contentDescription = s["close"],
                        size = 36.dp
                    ) {
                        CloseGlyph(Modifier.size(11.dp))
                    }
                }

                Spacer(Modifier.height(18.dp))
                if (records.isEmpty()) {
                    BasicText(
                        s["no_history"],
                        style = LabelStyle.copy(color = Palette.Muted)
                    )
                    Spacer(Modifier.height(24.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(records, key = { it.id }) { record ->
                            HistoryRow(record = record, backdrop = backdrop, onShare = { onShare(record) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["clear_history"],
                        onClick = onClear,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    record: ArchiveRecord,
    backdrop: Backdrop,
    onShare: () -> Unit
) {
    val s = LocalStrings.current
    val date = SimpleDateFormat("MMM d, HH:mm", if (s.isChinese) Locale.CHINA else Locale.US)
        .format(Date(record.createdAt))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(
                record.fileName,
                style = FileNameStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                "${record.format}  ·  ${formatBytes(record.size)}  ·  ${s.fileCount(record.fileCount)}  ·  $date",
                style = FileMetaStyle
            )
        }
        Spacer(Modifier.size(10.dp))
        GlassIconButton(
            backdrop = backdrop,
            onClick = onShare,
            contentDescription = s["share"],
            size = 32.dp
        ) {
            ShareGlyph(Modifier.size(12.dp))
        }
    }
    Hairline()
}
