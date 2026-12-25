package com.tourisain.yasui.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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

val CapsuleShape = RoundedCornerShape(50)

@Composable
fun LiquidGlassButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CapsuleShape,
    dark: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.958f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 760f),
        label = "glass-press"
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.35f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 600f),
        label = "glass-alpha"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(2.2f.dp.toPx())
                    lens(
                        refractionHeight = 10.dp.toPx(),
                        refractionAmount = 18.dp.toPx()
                    )
                },
                highlight = {
                    Highlight(
                        width = 0.7.dp,
                        alpha = if (dark) 0.38f else 0.86f
                    )
                },
                shadow = {
                    Shadow(
                        radius = if (dark) 18.dp else 13.dp,
                        offset = DpOffset(0.dp, if (dark) 7.dp else 4.dp),
                        color = if (dark) Color(0x331D1D1F) else Color(0x141D1D1F)
                    )
                },
                onDrawSurface = {
                    if (dark) {
                        drawRect(Palette.Ink.copy(alpha = 0.95f))
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.13f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.06f)
                                )
                            )
                        )
                    } else {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.66f),
                                    Color.White.copy(alpha = 0.24f)
                                )
                            )
                        )
                        drawRect(Palette.GlassTint.copy(alpha = 0.10f))
                    }
                }
            )
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics(mergeDescendants = true) {
                        this.contentDescription = contentDescription
                    }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun GlassIconButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    dark: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(size).width(size),
        shape = CircleShape,
        dark = dark,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        contentDescription = contentDescription,
        content = content
    )
}

@Composable
fun GlassPillButton(
    backdrop: Backdrop,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dark: Boolean = false,
    height: Dp = 46.dp,
    contentDescription: String? = null
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        dark = dark,
        contentDescription = contentDescription,
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        BasicText(
            text = label,
            style = ButtonStyle.copy(
                color = if (dark) Palette.PureWhite else Palette.Ink
            )
        )
    }
}

@Composable
fun GlassChoice(
    backdrop: Backdrop,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(height),
        dark = selected,
        contentPadding = PaddingValues(horizontal = 10.dp),
        contentDescription = label
    ) {
        BasicText(
            text = label,
            style = ButtonStyle.copy(
                fontSize = 9.5.sp,
                letterSpacing = 1.25.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) Palette.PureWhite else Palette.InkSoft
            )
        )
    }
}

@Composable
fun GlassSegmentedBar(
    backdrop: Backdrop,
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    contentDescription: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val shape = CapsuleShape

    Row(
        modifier = modifier
            .height(height)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(3.dp.toPx())
                    lens(12.dp.toPx(), 22.dp.toPx())
                },
                highlight = { Highlight(width = 0.7.dp, alpha = 0.8f) },
                shadow = {
                    Shadow(
                        radius = 14.dp,
                        offset = DpOffset(0.dp, 5.dp),
                        color = Color(0x141D1D1F)
                    )
                },
                onDrawSurface = {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.62f),
                                Color.White.copy(alpha = 0.22f)
                            )
                        )
                    )
                }
            )
            .clip(shape)
            .padding(4.dp)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val background by animateColorAsState(
                targetValue = if (selected) Palette.Ink else Color.Transparent,
                animationSpec = androidx.compose.animation.core.tween(220),
                label = "segment-fill"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Palette.PureWhite else Palette.Muted,
                animationSpec = androidx.compose.animation.core.tween(180),
                label = "segment-text"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CapsuleShape)
                    .background(background)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab
                    ) {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelected(index)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label,
                    style = ButtonStyle.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 1.0.sp,
                        color = textColor
                    )
                )
            }
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .height(1.dp)
            .background(Palette.Hairline)
    )
}
