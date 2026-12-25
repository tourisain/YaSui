package com.tourisain.yasui.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.tourisain.yasui.data.ExtractionResult
import com.tourisain.yasui.data.formatBytes

@Composable
fun ExtractOverlay(
    archiveName: String,
    backdrop: Backdrop,
    password: String,
    onPasswordChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onExtract: () -> Unit
) {
    val local = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    val fieldShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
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
                BasicText(local["extract"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(
                    local["extract_heading"],
                    style = DisplayStyle.copy(fontSize = 38.sp, lineHeight = 43.sp)
                )
                Spacer(Modifier.height(14.dp))
                BasicText(
                    text = archiveName,
                    style = LabelStyle.copy(color = Palette.Ink, fontSize = 13.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(18.dp))
                BasicText(local["password_optional"], style = EyebrowStyle.copy(fontSize = 8.sp))
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(fieldShape)
                        .background(Palette.PureWhite.copy(alpha = 0.58f))
                        .border(1.dp, Palette.Hairline, fieldShape)
                        .padding(horizontal = 15.dp, vertical = 13.dp)
                ) {
                    if (password.isEmpty()) {
                        BasicText(
                            local["leave_empty"],
                            style = MetaStyle.copy(fontSize = 11.sp)
                        )
                    }
                    BasicTextField(
                        value = password,
                        onValueChange = { onPasswordChange(it.take(128)) },
                        singleLine = true,
                        textStyle = LabelStyle.copy(color = Palette.Ink, fontSize = 13.sp),
                        cursorBrush = SolidColor(Palette.Ink),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(12.dp))
                BasicText(
                    local["extract_destination"],
                    style = MetaStyle.copy(lineHeight = 15.sp)
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillButton(
                        backdrop = backdrop,
                        label = local["cancel"],
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        height = 50.dp
                    )
                    GlassPillButton(
                        backdrop = backdrop,
                        label = local["extract"],
                        onClick = onExtract,
                        modifier = Modifier.weight(1f),
                        dark = true,
                        height = 50.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ExtractResultOverlay(
    result: ExtractionResult,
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
            .imePadding()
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
                BasicText(local["extracted"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(local["extracted_heading"], style = DisplayStyle.copy(fontSize = 42.sp, lineHeight = 46.sp))
                Spacer(Modifier.height(14.dp))
                BasicText(
                    "${local.fileCount(result.fileCount)} · ${formatBytes(result.totalBytes)}",
                    style = LabelStyle.copy(color = Palette.Ink, fontSize = 14.sp)
                )
                Spacer(Modifier.height(6.dp))
                BasicText(result.location, style = MetaStyle.copy(lineHeight = 15.sp))
                Spacer(Modifier.height(24.dp))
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
