package com.tourisain.yasui.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.tourisain.yasui.data.CompressionProgress
import com.tourisain.yasui.data.SavedArchive
import com.tourisain.yasui.data.formatBytes
import kotlin.math.roundToInt

@Composable
fun ResultOverlay(
    archive: SavedArchive,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onEncrypt: () -> Unit
) {
    val local = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    val saving = if (archive.sourceSize > 0) {
        ((archive.sourceSize - archive.size).toDouble() / archive.sourceSize * 100).roundToInt()
    } else {
        0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Scrim)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(220)) + scaleIn(
                animationSpec = tween(340, easing = FastOutSlowInEasing),
                initialScale = 0.955f
            )
        ) {
            GlassDialogCard(
                backdrop = backdrop,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                BasicText(local["archive_ready"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(local["done_heading"], style = DisplayStyle.copy(fontSize = 42.sp, lineHeight = 46.sp))
                Spacer(Modifier.height(18.dp))
                BasicText(
                    text = archive.fileName,
                    style = LabelStyle.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Palette.Ink
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                BasicText(
                    text = buildString {
                        append(formatBytes(archive.size))
                        if (saving > 0) append(" · ").append(local.format("smaller_percent", saving))
                        if (archive.partCount > 1) append(" · ").append(local.format("volumes", archive.partCount))
                        append(" · ")
                        append(archive.location)
                    },
                    style = MetaStyle.copy(lineHeight = 16.sp)
                )
                Spacer(Modifier.height(24.dp))
                Hairline()
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        backdrop = backdrop,
                        onClick = onShare,
                        dark = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            ShareGlyph(Modifier.size(14.dp), Color.White)
                            BasicText(
                                local["share"],
                                style = ButtonStyle.copy(color = Palette.PureWhite)
                            )
                        }
                    }
                    if (archive.partCount == 1) {
                        GlassPillButton(
                            backdrop = backdrop,
                            label = local["encrypt"],
                            onClick = onEncrypt,
                            modifier = Modifier.weight(1f),
                            height = 52.dp
                        )
                    }
                    GlassPillButton(
                        backdrop = backdrop,
                        label = local["done"],
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        height = 52.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressOverlay(
    progress: CompressionProgress,
    backdrop: Backdrop,
    onCancel: () -> Unit
) {
    val local = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "archive-progress"
    )
    val sweep by rememberInfiniteTransition(label = "archive-sweep").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "archive-sweep-value"
    )
    val shownFraction = if (progress.indeterminate) sweep else animatedFraction
    val percent = (shownFraction * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x1F1D1D1F))
            .pointerInput(Unit) {
                detectTapGestures(onTap = {})
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(180)) + scaleIn(
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                initialScale = 0.97f
            )
        ) {
            val shape = RoundedCornerShape(30.dp)
            Column(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(9.dp.toPx())
                            lens(18.dp.toPx(), 28.dp.toPx())
                        },
                        highlight = { Highlight(width = 0.8.dp, alpha = 0.9f) },
                        shadow = {
                            Shadow(
                                radius = 34.dp,
                                offset = DpOffset(0.dp, 14.dp),
                                color = Color(0x331D1D1F)
                            )
                        },
                        onDrawSurface = {
                            drawRect(Palette.Paper.copy(alpha = 0.93f))
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
                                )
                            )
                        }
                    )
                    .clip(shape)
                    .padding(horizontal = 26.dp, vertical = 24.dp)
            ) {
                BasicText(local["working"], style = EyebrowStyle)
                Spacer(Modifier.height(14.dp))
                BasicText(
                    text = if (progress.indeterminate) progress.badge else "$percent%",
                    style = NumberStyle
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = local.progressDetail(progress.detail),
                    style = MetaStyle.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .clip(CapsuleShape)
                        .background(Palette.Ink.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(shownFraction)
                            .height(1.5.dp)
                            .clip(CapsuleShape)
                            .background(Palette.Ink)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassPillButton(
                        backdrop = backdrop,
                        label = local["cancel"],
                        onClick = onCancel,
                        height = 38.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorOverlay(
    message: String,
    backdrop: Backdrop,
    onDismiss: () -> Unit
) {
    val local = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Scrim)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(200)) + scaleIn(
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                initialScale = 0.96f
            )
        ) {
            GlassDialogCard(
                backdrop = backdrop,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                BasicText(local["not_saved"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(
                    local["something_wrong"],
                    style = DisplayStyle.copy(fontSize = 32.sp, lineHeight = 38.sp)
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    text = message,
                    style = LabelStyle.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp,
                        color = Palette.Muted
                    )
                )
                Spacer(Modifier.height(22.dp))
                GlassPillButton(
                    backdrop = backdrop,
                    label = local["done"],
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    dark = true,
                    height = 50.dp
                )
            }
        }
    }
}

@Composable
internal fun GlassDialogCard(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier = modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {})
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(10.dp.toPx())
                    lens(19.dp.toPx(), 30.dp.toPx())
                },
                highlight = { Highlight(width = 0.8.dp, alpha = 0.9f) },
                shadow = {
                    Shadow(
                        radius = 36.dp,
                        offset = DpOffset(0.dp, 16.dp),
                        color = Color(0x331D1D1F)
                    )
                },
                onDrawSurface = {
                    drawRect(Palette.Paper.copy(alpha = 0.94f))
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.52f), Color.Transparent)
                        )
                    )
                }
            )
            .clip(shape)
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        content()
    }
}
