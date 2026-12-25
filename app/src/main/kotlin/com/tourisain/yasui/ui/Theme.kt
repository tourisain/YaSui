package com.tourisain.yasui.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tourisain.yasui.R

object Palette {
    val AppleWhite = Color(0xFFF5F5F7)
    val Paper = Color(0xFFFBFBFD)
    val PureWhite = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1D1D1F)
    val InkSoft = Color(0xFF3A3A3C)
    val Muted = Color(0xFF86868B)
    val Hairline = Color(0x141D1D1F)
    val GlassTint = Color(0x66FFFFFF)
    val Scrim = Color(0x331D1D1F)
}

val SansFamily = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium)
)

val SerifFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

val WordmarkStyle = TextStyle(
    fontFamily = SerifFamily,
    fontWeight = FontWeight.Normal,
    fontStyle = FontStyle.Italic,
    fontSize = 31.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.7).sp,
    color = Palette.Ink
)

val DisplayStyle = TextStyle(
    fontFamily = SerifFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 38.sp,
    lineHeight = 44.sp,
    letterSpacing = (-0.5).sp,
    color = Palette.Ink
)

val SheetTitleStyle = TextStyle(
    fontFamily = SerifFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 33.sp,
    lineHeight = 39.sp,
    letterSpacing = (-0.4).sp,
    color = Palette.Ink
)

val EyebrowStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 8.5.sp,
    lineHeight = 12.sp,
    letterSpacing = 2.2.sp,
    color = Palette.Muted
)

val LabelStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.5.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.1.sp,
    color = Palette.InkSoft
)

val MetaStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 9.5.sp,
    lineHeight = 13.sp,
    letterSpacing = 0.6.sp,
    color = Palette.Muted
)

val ButtonStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 10.5.sp,
    lineHeight = 14.sp,
    letterSpacing = 1.1.sp,
    color = Palette.Ink
)

val FileNameStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 19.sp,
    letterSpacing = (-0.1).sp,
    color = Palette.Ink
)

val FileMetaStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 9.5.sp,
    lineHeight = 13.sp,
    letterSpacing = 0.55.sp,
    color = Palette.Muted
)

val NumberStyle = TextStyle(
    fontFamily = SansFamily,
    fontWeight = FontWeight.Light,
    fontSize = 52.sp,
    lineHeight = 58.sp,
    letterSpacing = (-1.8).sp,
    color = Palette.Ink
)
