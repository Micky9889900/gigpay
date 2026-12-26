package com.frostcoregames.gigpay.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.domain.ThemePreference

data class GigColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cyan: Color,
    val mint: Color,
    val amber: Color,
    val coral: Color,
    val onAccent: Color
)

private val DarkGigColors = GigColors(
    isDark = true,
    background = Color(0xFF080C12),
    surface = Color(0xFF101722),
    surfaceElevated = Color(0xFF172131),
    border = Color(0xFF233248),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    cyan = Color(0xFF00E5FF),
    mint = Color(0xFF00E676),
    amber = Color(0xFFFFB300),
    coral = Color(0xFFFF5252),
    onAccent = Color(0xFF041019)
)

private val LightGigColors = GigColors(
    isDark = false,
    background = Color(0xFFF4F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEAF0F7),
    border = Color(0xFFD5E0EC),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    cyan = Color(0xFF0097A7),
    mint = Color(0xFF00A854),
    amber = Color(0xFFD97706),
    coral = Color(0xFFDC2626),
    onAccent = Color(0xFFFFFFFF)
)

val LocalGigColors = staticCompositionLocalOf { DarkGigColors }

@Composable
fun GigPayTheme(
    preference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val dark = when (preference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val gigColors = if (dark) DarkGigColors else LightGigColors
    val m3Scheme = if (dark) {
        darkColorScheme(
            primary = gigColors.cyan,
            onPrimary = gigColors.onAccent,
            secondary = gigColors.mint,
            background = gigColors.background,
            surface = gigColors.surface,
            onBackground = gigColors.textPrimary,
            onSurface = gigColors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = gigColors.cyan,
            onPrimary = gigColors.onAccent,
            secondary = gigColors.mint,
            background = gigColors.background,
            surface = gigColors.surface,
            onBackground = gigColors.textPrimary,
            onSurface = gigColors.textPrimary
        )
    }

    val typography = Typography(
        headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.4).sp),
        titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp),
        labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    )

    CompositionLocalProvider(LocalGigColors provides gigColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            content = content
        )
    }
}
