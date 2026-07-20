package com.theoslms.app.core.design

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import com.theoslms.app.BuildConfig
import com.theoslms.app.core.model.AppThemeMode

val Navy = Color(0xFF14213D)
val NavyDeep = Color(0xFF0B132B)
val Gold = Color(0xFFD4A017)
val GoldSoft = Color(0xFFFFD875)
val AppBackground = Color(0xFFF5F6F8)
val DarkBackground = Color(0xFF070B14)
val DarkSurface = Color(0xFF0D1424)
val Ink = Color(0xFF101828)
val Muted = Color(0xFF667085)
val Success = Color(0xFF12B76A)
val Danger = Color(0xFFF04438)
val Warning = Color(0xFFF79009)
val Info = Color(0xFF375DFB)

private val LightScheme = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7ECF5),
    onPrimaryContainer = NavyDeep,
    secondary = Gold,
    onSecondary = Color(0xFF211800),
    secondaryContainer = Color(0xFFFFF0C2),
    background = AppBackground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEEF1F6),
    onSurfaceVariant = Muted,
    error = Danger
)

val LocalTheosDarkMode = staticCompositionLocalOf { false }

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9DB4FF),
    onPrimary = Color(0xFF071B4A),
    primaryContainer = Color(0xFF1E3568),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = GoldSoft,
    onSecondary = Color(0xFF392B00),
    secondaryContainer = Color(0xFF594500),
    background = DarkBackground,
    onBackground = Color(0xFFF4F7FF),
    surface = DarkSurface,
    onSurface = Color(0xFFF4F7FF),
    surfaceVariant = Color(0xFF182238),
    onSurfaceVariant = Color(0xFFBCC6DA),
    error = Color(0xFFFFB4AB)
)

@Composable
fun TheosTheme(
    mode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val brandPrimary = parseBrandColor(BuildConfig.BRAND_PRIMARY_HEX, Navy)
    val brandSecondary = parseBrandColor(BuildConfig.BRAND_SECONDARY_HEX, Gold)
    val brandOnPrimary = if (brandPrimary.luminance() > .5f) Ink else Color.White
    val brandOnSecondary = if (brandSecondary.luminance() > .5f) Color(0xFF211800) else Color.White
    val colors = if (dark) {
        DarkScheme.copy(
            primary = brandPrimary,
            onPrimary = brandOnPrimary,
            secondary = brandSecondary,
            onSecondary = brandOnSecondary
        )
    } else {
        LightScheme.copy(
            primary = brandPrimary,
            onPrimary = brandOnPrimary,
            secondary = brandSecondary,
            onSecondary = brandOnSecondary
        )
    }
    val activity = androidx.compose.ui.platform.LocalContext.current as? Activity
    SideEffect {
        activity?.window?.let { window ->
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalTheosDarkMode provides dark) {
        MaterialTheme(colorScheme = colors, typography = TheosTypography, shapes = TheosShapes, content = content)
    }
}

private fun parseBrandColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
