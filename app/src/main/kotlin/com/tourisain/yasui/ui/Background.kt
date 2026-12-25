package com.tourisain.yasui.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.random.Random

@Composable
fun YaSuiBackground(modifier: Modifier = Modifier) {
    val grain = remember { makeGrain() }
    val grainBrush = remember(grain) {
        ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    }

    Box(modifier.clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    0.44f to Palette.AppleWhite,
                    1f to Color(0xFFEFEFF2)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x141D1D1F), Color.Transparent),
                    center = Offset(size.width * 0.93f, size.height * 0.10f),
                    radius = max(size.width, size.height) * 0.45f
                ),
                radius = max(size.width, size.height) * 0.45f,
                center = Offset(size.width * 0.93f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x0D8E8E93), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.62f),
                    radius = max(size.width, size.height) * 0.50f
                ),
                radius = max(size.width, size.height) * 0.50f,
                center = Offset(size.width * 0.08f, size.height * 0.62f)
            )
            drawRect(brush = grainBrush, alpha = 0.30f)
        }

        BasicText(
            text = "Y",
            style = DisplayStyle.copy(
                fontStyle = FontStyle.Italic,
                fontSize = 360.sp,
                lineHeight = 400.sp,
                color = Palette.Ink.copy(alpha = 0.032f)
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 88.dp, y = 104.dp)
                .graphicsLayer {
                    rotationZ = -9f
                }
        )
    }
}

private fun makeGrain(): ImageBitmap {
    val size = 128
    val random = Random(23)
    val pixels = IntArray(size * size)
    for (index in pixels.indices) {
        val alpha = random.nextInt(0, 9)
        pixels[index] = alpha shl 24
    }
    val bitmap = android.graphics.Bitmap.createBitmap(
        size,
        size,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    return bitmap.asImageBitmap()
}
