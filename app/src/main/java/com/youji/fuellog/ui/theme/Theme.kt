package com.youji.fuellog.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.youji.fuellog.domain.ThemePref

@Immutable
data class YoujiColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val ink2: Color,
    val muted: Color,
    val line: Color,
    val lineStrong: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentInk: Color,
    val btnBg: Color,
    val btnInk: Color,
    val clay: Color,
    val claySoft: Color,
    val isDark: Boolean
)

private val LightYouji = YoujiColors(
    bg = Color(0xFFF3F3F0),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF7F7F4),
    ink = Color(0xFF151816),
    ink2 = Color(0xFF3F4541),
    muted = Color(0xFF7A817C),
    line = Color(0xFFE3E5E0),
    lineStrong = Color(0xFFCCD1CB),
    accent = Color(0xFF1F5A47),
    accentSoft = Color(0xFFE8F0EB),
    accentInk = Color(0xFF1F5A47),
    btnBg = Color(0xFF171A18),
    btnInk = Color(0xFFFFFFFF),
    clay = Color(0xFFB54532),
    claySoft = Color(0xFFF8E9E5),
    isDark = false
)

private val DarkYouji = YoujiColors(
    bg = Color(0xFF0F1110),
    surface = Color(0xFF181B19),
    surface2 = Color(0xFF1F2320),
    ink = Color(0xFFF1F3EF),
    ink2 = Color(0xFFC3CAC4),
    muted = Color(0xFF8C948E),
    line = Color(0xFF292E2A),
    lineStrong = Color(0xFF3B433D),
    accent = Color(0xFF9CC5B0),
    accentSoft = Color(0xFF1B2C24),
    accentInk = Color(0xFFA8CEBA),
    btnBg = Color(0xFFEEF2EB),
    btnInk = Color(0xFF151816),
    clay = Color(0xFFE88772),
    claySoft = Color(0xFF35201B),
    isDark = true
)

val LocalYoujiColors = staticCompositionLocalOf { LightYouji }

object YoujiTheme {
    val colors: YoujiColors
        @Composable get() = LocalYoujiColors.current
}

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1F5A47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F0EB),
    onPrimaryContainer = Color(0xFF1F5A47),
    background = Color(0xFFF3F3F0),
    onBackground = Color(0xFF151816),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF151816),
    surfaceVariant = Color(0xFFF7F7F4),
    onSurfaceVariant = Color(0xFF3F4541),
    outline = Color(0xFFE3E5E0),
    outlineVariant = Color(0xFFE3E5E0),
    error = Color(0xFFB54532),
    onError = Color.White,
    errorContainer = Color(0xFFF8E9E5),
    onErrorContainer = Color(0xFFB54532)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9CC5B0),
    onPrimary = Color(0xFF0F1C16),
    primaryContainer = Color(0xFF1B2C24),
    onPrimaryContainer = Color(0xFFA8CEBA),
    background = Color(0xFF0F1110),
    onBackground = Color(0xFFF1F3EF),
    surface = Color(0xFF181B19),
    onSurface = Color(0xFFF1F3EF),
    surfaceVariant = Color(0xFF1F2320),
    onSurfaceVariant = Color(0xFFC3CAC4),
    outline = Color(0xFF292E2A),
    outlineVariant = Color(0xFF292E2A),
    error = Color(0xFFE88772),
    onError = Color(0xFF2A0D08),
    errorContainer = Color(0xFF35201B),
    onErrorContainer = Color(0xFFE88772)
)

val NumberTextStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum"
)

private val YoujiTypography = Typography(
    displayLarge = NumberTextStyle.copy(fontSize = 56.sp, lineHeight = 58.sp, letterSpacing = (-2.4).sp),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp
    )
)

@Composable
fun YoujiTheme(themePref: ThemePref, content: @Composable () -> Unit) {
    val dark = when (themePref) {
        ThemePref.PAPER -> false
        ThemePref.NIGHT -> true
        ThemePref.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkYouji else LightYouji
    CompositionLocalProvider(LocalYoujiColors provides colors) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = YoujiTypography,
            content = content
        )
    }
}
