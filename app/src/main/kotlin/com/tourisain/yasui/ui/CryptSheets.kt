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
import com.tourisain.yasui.data.CryptResult
import com.tourisain.yasui.data.formatBytes

enum class CryptMode { ENCRYPT, DECRYPT }

@Composable
fun CryptOverlay(
    mode: CryptMode,
    targetName: String,
    backdrop: Backdrop,
    password: String,
    confirm: String,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val s = LocalStrings.current
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    val fieldShape = RoundedCornerShape(18.dp)
    val encrypting = mode == CryptMode.ENCRYPT
    val valid = password.isNotBlank() && (!encrypting || password == confirm)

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
                BasicText(s["quantum_vault"], style = EyebrowStyle)
                Spacer(Modifier.height(12.dp))
                BasicText(
                    if (encrypting) s["encrypt_heading"] else s["decrypt_heading"],
                    style = DisplayStyle.copy(fontSize = 38.sp, lineHeight = 43.sp)
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    targetName,
                    style = LabelStyle.copy(color = Palette.Ink, fontSize = 13.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                BasicText("AES-256-GCM · Argon2id", style = MetaStyle.copy(fontSize = 8.5.sp))
                Spacer(Modifier.height(18.dp))
                PasswordField(
                    label = s["password"],
                    value = password,
                    onValueChange = { onPasswordChange(it.take(128)) },
                    shape = fieldShape
                )
                if (encrypting) {
                    Spacer(Modifier.height(12.dp))
                    PasswordField(
                        label = s["confirm_password"],
                        value = confirm,
                        onValueChange = { onConfirmChange(it.take(128)) },
                        shape = fieldShape
                    )
                    if (password.isNotBlank() && confirm.isNotBlank() && password != confirm) {
                        Spacer(Modifier.height(6.dp))
                        BasicText(
                            s["password_mismatch"],
                            style = MetaStyle.copy(color = Palette.InkSoft, fontSize = 9.5.sp)
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillButton(
                        backdrop = backdrop,
                        label = s["cancel"],
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        height = 50.dp
                    )
                    GlassPillButton(
                        backdrop = backdrop,
                        label = if (encrypting) s["encrypt"] else s["decrypt"],
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        enabled = valid,
                        dark = true,
                        height = 50.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    shape: RoundedCornerShape
) {
    Column {
        BasicText(label, style = EyebrowStyle.copy(fontSize = 8.sp))
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Palette.PureWhite.copy(alpha = 0.58f))
                .border(1.dp, Palette.Hairline, shape)
                .padding(horizontal = 15.dp, vertical = 13.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = LabelStyle.copy(color = Palette.Ink, fontSize = 13.sp),
                cursorBrush = SolidColor(Palette.Ink),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CryptResultOverlay(
    result: CryptResult,
    backdrop: Backdrop,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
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
            enter = fadeIn(tween(220)) + scaleIn(
                animationSpec = tween(340, easing = FastOutSlowInEasing),
                initialScale = 0.955f
            )
        ) {
            GlassDialogCard(
                backdrop = backdrop,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                BasicText(
                    if (result.encrypted) s["encrypted"] else s["decrypted"],
                    style = EyebrowStyle
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    if (result.encrypted) s["encrypted_heading"] else s["decrypted_heading"],
                    style = DisplayStyle.copy(fontSize = 42.sp, lineHeight = 46.sp)
                )
                Spacer(Modifier.height(14.dp))
                BasicText(
                    result.fileName,
                    style = LabelStyle.copy(color = Palette.Ink, fontSize = 14.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    "${formatBytes(result.size)} · ${result.location}",
                    style = MetaStyle.copy(lineHeight = 15.sp)
                )
                Spacer(Modifier.height(24.dp))
                GlassPillButton(
                    backdrop = backdrop,
                    label = s["done"],
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    dark = true,
                    height = 50.dp
                )
            }
        }
    }
}
