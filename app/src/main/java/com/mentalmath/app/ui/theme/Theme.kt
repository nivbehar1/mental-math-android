package com.mentalmath.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mentalmath.app.ui.shadow.TiltShadowState

val Paper = Color(0xFFF8FAFD)
val PaperWhite = Color(0xFFFFFFFF)
val Cobalt = Color(0xFF1D4ED8)
val AccentBlueLight = Color(0xFF3B82F6)
val PrimaryButtonBlue = AccentBlueLight
val CobaltDeep = Color(0xFF1E3A8A)
val Ink = Color(0xFF0F172A)
val InkMuted = Color(0xFF475569)
val Hairline = Color(0xFFD6DEEA)
val DotBlue = Color(0xFF3B6FE0)
val Danger = Color(0xFFB42318)
val FlashRed = Color(0xFFDC2626)
val Success = Color(0xFF0F766E)

val LocalMissFlash = compositionLocalOf { 0f }

private val EmptyTiltShadowState = TiltShadowState()

/** Stable holder. Read [TiltShadowState.delta] only in layout or draw. */
val LocalTiltShadowDelta = staticCompositionLocalOf { EmptyTiltShadowState }

fun flashAccent(flash: Float, base: Color = Cobalt): Color =
    lerp(base, FlashRed, flash.coerceIn(0f, 1f))

private val Scheme = lightColorScheme(
    primary = Cobalt,
    onPrimary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = PaperWhite,
    onSurface = Ink,
    secondary = CobaltDeep,
    outline = Hairline,
)

object Type {
    val display = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        letterSpacing = (-0.4).sp,
        color = Ink,
    )
    val title = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = Ink,
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = Ink,
    )
    val label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
        color = InkMuted,
    )
    val problem = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
        color = Ink,
    )
    val answer = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        fontFeatureSettings = "tnum",
        color = CobaltDeep,
    )
}

@Composable
fun MentalMathTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        content = content,
    )
}
