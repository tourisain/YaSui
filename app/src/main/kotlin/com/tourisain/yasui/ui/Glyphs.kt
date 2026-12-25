package com.tourisain.yasui.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

@Composable
fun TuneGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.25.dp.toPx()
        val first = h * 0.35f
        val second = h * 0.65f
        drawLine(color, Offset(w * 0.13f, first), Offset(w * 0.87f, first), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.13f, second), Offset(w * 0.87f, second), stroke, StrokeCap.Round)
        drawCircle(color, 2.05.dp.toPx(), Offset(w * 0.34f, first))
        drawCircle(color, 2.05.dp.toPx(), Offset(w * 0.66f, second))
    }
}

@Composable
fun PlusGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.25.dp.toPx()
        drawLine(color, Offset(w * 0.5f, h * 0.25f), Offset(w * 0.5f, h * 0.75f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.25f, h * 0.5f), Offset(w * 0.75f, h * 0.5f), stroke, StrokeCap.Round)
    }
}

@Composable
fun CloseGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.2.dp.toPx()
        drawLine(color, Offset(w * 0.31f, h * 0.31f), Offset(w * 0.69f, h * 0.69f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.69f, h * 0.31f), Offset(w * 0.31f, h * 0.69f), stroke, StrokeCap.Round)
    }
}

@Composable
fun ShareGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.25.dp.toPx()
        val left = w * 0.27f
        val right = w * 0.73f
        val trayTop = h * 0.47f
        val bottom = h * 0.82f

        drawLine(color, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.60f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.33f, h * 0.35f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.67f, h * 0.35f), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, trayTop), Offset(left, bottom), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
        drawLine(color, Offset(right, bottom), Offset(right, trayTop), stroke, StrokeCap.Round)
    }
}

@Composable
fun MoreGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val radius = 1.35.dp.toPx()
        val cy = size.height * 0.5f
        drawCircle(color, radius, Offset(size.width * 0.23f, cy))
        drawCircle(color, radius, Offset(size.width * 0.50f, cy))
        drawCircle(color, radius, Offset(size.width * 0.77f, cy))
    }
}
