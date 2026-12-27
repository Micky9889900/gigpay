package com.frostcoregames.gigpay.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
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
    background = Color(0xFF020403),
    surface = Color(0xFF0A0F0C),
    surfaceElevated = Color(0xFF121A14),
    border = Color(0xFF29382A),
    textPrimary = Color(0xFFF7FAF5),
    textSecondary = Color(0xFFB0B8AE),
    cyan = Color(0xFF39FF14),
    mint = Color(0xFF7CFC00),
    amber = Color(0xFFFFC400),
    coral = Color(0xFFFF5252),
    onAccent = Color(0xFF020800)
)

private val LightGigColors = GigColors(
    isDark = false,
    background = Color(0xFFF4F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEAF0F7),
    border = Color(0xFFD5E0EC),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    cyan = Color(0xFF2E8B00),
    mint = Color(0xFF3D8F00),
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

    val completeScheme = m3Scheme.copy(
        primaryContainer = gigColors.cyan.copy(alpha = .18f).compositeOver(gigColors.surface),
        onPrimaryContainer = gigColors.textPrimary,
        onSecondary = gigColors.onAccent,
        secondaryContainer = gigColors.mint.copy(alpha = .18f).compositeOver(gigColors.surface),
        onSecondaryContainer = gigColors.textPrimary,
        tertiary = gigColors.amber,
        onTertiary = gigColors.onAccent,
        tertiaryContainer = gigColors.amber.copy(alpha = .18f).compositeOver(gigColors.surface),
        onTertiaryContainer = gigColors.textPrimary,
        surfaceVariant = gigColors.surfaceElevated,
        onSurfaceVariant = gigColors.textSecondary,
        surfaceContainer = gigColors.surface,
        surfaceContainerHigh = gigColors.surfaceElevated,
        surfaceContainerHighest = gigColors.surfaceElevated,
        surfaceContainerLow = gigColors.surface,
        surfaceContainerLowest = gigColors.background,
        outline = gigColors.border,
        outlineVariant = gigColors.border,
        surfaceTint = gigColors.cyan,
        error = gigColors.coral
    )
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var ctx = view.context
            while (ctx is android.content.ContextWrapper && ctx !is android.app.Activity) ctx = ctx.baseContext
            (ctx as? android.app.Activity)?.window?.let { window ->
                @Suppress("DEPRECATION")
                run {
                    window.statusBarColor = gigColors.background.toArgb()
                    window.navigationBarColor = gigColors.background.toArgb()
                }
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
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
            colorScheme = completeScheme,
            typography = typography,
            content = content
        )
    }
}
