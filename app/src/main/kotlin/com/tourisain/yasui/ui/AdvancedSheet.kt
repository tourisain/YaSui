package com.tourisain.yasui.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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

@Composable
fun AdvancedOverlay(
    visible: Boolean,
    backdrop: Backdrop,
    password: String,
    onPasswordChange: (String) -> Unit,
    encryptNames: Boolean,
    onEncryptNamesChange: (Boolean) -> Unit,
    splitMb: Int,
    onSplitChange: (Int) -> Unit,
    verify: Boolean,
    onVerifyChange: (Boolean) -> Unit,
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
            AdvancedCard(
                backdrop = backdrop,
                password = password,
                onPasswordChange = onPasswordChange,
                encryptNames = encryptNames,
                onEncryptNamesChange = onEncryptNamesChange,
                splitMb = splitMb,
                onSplitChange = onSplitChange,
                verify = verify,
                onVerifyChange = onVerifyChange,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun AdvancedCard(
    backdrop: Backdrop,
    password: String,
    onPasswordChange: (String) -> Unit,
    encryptNames: Boolean,
    onEncryptNamesChange: (Boolean) -> Unit,
    splitMb: Int,
    onSplitChange: (Int) -> Unit,
    verify: Boolean,
    onVerifyChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val shape = RoundedCornerShape(34.dp)
    val scroll = rememberScrollState()
    val fieldShape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .heightIn(max = 560.dp)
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
                        radius = 34.dp,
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
            .verticalScroll(scroll)
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(s["options_title"], style = SheetTitleStyle)
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                backdrop = backdrop,
                onClick = onDismiss,
                contentDescription = s["close_options"],
                size = 36.dp
            ) {
                CloseGlyph(Modifier.size(11.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel(s["password"])
        Spacer(Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(Palette.PureWhite.copy(alpha = 0.55f))
                .border(1.dp, Palette.Hairline, fieldShape)
                .padding(horizontal = 15.dp, vertical = 14.dp)
        ) {
            if (password.isEmpty()) {
                BasicText(
                    s["optional_password"],
                    style = LabelStyle.copy(color = Palette.Muted, fontSize = 12.sp)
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

        AnimatedVisibility(visible = password.isNotBlank()) {
            Column {
                Spacer(Modifier.height(22.dp))
                SectionLabel(s["encrypt_names"])
                Spacer(Modifier.height(9.dp))
                GlassSegmentedBar(
                    backdrop = backdrop,
                    labels = listOf(s["off"], s["on"]),
                    selectedIndex = if (encryptNames) 1 else 0,
                    onSelected = { onEncryptNamesChange(it == 1) },
                    height = 44.dp
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel(s["split_volume"])
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to s["off"], 1024 to "1 GB", 4096 to "4 GB", 10240 to "10 GB")
                .forEach { (value, label) ->
                    GlassChoice(
                        backdrop = backdrop,
                        label = label,
                        selected = splitMb == value,
                        onClick = { onSplitChange(value) },
                        modifier = Modifier.weight(1f),
                        height = 40.dp
                    )
                }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel(s["after_writing"])
        Spacer(Modifier.height(9.dp))
        GlassSegmentedBar(
            backdrop = backdrop,
            labels = listOf(s["no_test"], s["verify"]),
            selectedIndex = if (verify) 1 else 0,
            onSelected = { onVerifyChange(it == 1) },
            height = 44.dp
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
