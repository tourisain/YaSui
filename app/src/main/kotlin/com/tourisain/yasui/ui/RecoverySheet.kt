package com.tourisain.yasui.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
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

@Composable
fun RecoveryOverlay(
    targetName: String,
    backdrop: Backdrop,
    password: String,
    dictionaryName: String?,
    onPasswordChange: (String) -> Unit,
    onLoadDictionary: () -> Unit,
    onTryPassword: () -> Unit,
    onStartDictionary: () -> Unit,
    onBruteForce: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    val fieldShape = RoundedCornerShape(18.dp)
    val hasDictionary = !dictionaryName.isNullOrBlank()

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
                BasicText(s["recover"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(
                    s["recover_heading"],
                    style = DisplayStyle.copy(fontSize = 38.sp, lineHeight = 43.sp)
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    targetName,
                    style = LabelStyle.copy(color = Palette.Ink, fontSize = 13.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(16.dp))
                BasicText(s["password"], style = EyebrowStyle.copy(fontSize = 8.sp))
                Spacer(Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(fieldShape)
                        .background(Palette.PureWhite.copy(alpha = 0.58f))
                        .border(1.dp, Palette.Hairline, fieldShape)
                        .padding(horizontal = 15.dp, vertical = 13.dp)
                ) {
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
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["try_password"],
                        onClick = onTryPassword,
                        modifier = Modifier.weight(1f),
                        enabled = password.isNotBlank(),
                        height = 44.dp
                    )
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["load_dictionary"],
                        onClick = onLoadDictionary,
                        modifier = Modifier.weight(1f),
                        height = 44.dp
                    )
                }
                if (hasDictionary) {
                    Spacer(Modifier.height(7.dp))
                    BasicText(
                        dictionaryName!!,
                        style = MetaStyle.copy(fontSize = 9.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["start_dictionary"],
                        onClick = onStartDictionary,
                        modifier = Modifier.weight(1f),
                        enabled = hasDictionary,
                        dark = true,
                        height = 46.dp
                    )
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["brute_force"],
                        onClick = onBruteForce,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                }
                Spacer(Modifier.height(12.dp))
                BasicText(s["recovery_note"], style = MetaStyle.copy(fontSize = 8.5.sp))
                Spacer(Modifier.height(14.dp))
                GlassPillButton(
                    backdrop = backdrop,
                    label = s["cancel"],
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
            }
        }
    }
}
