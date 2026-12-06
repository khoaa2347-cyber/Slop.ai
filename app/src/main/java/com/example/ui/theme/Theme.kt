package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppThemeMode

@Immutable
data class StatusColors(
    val onlineText: Color,
    val onlineBg: Color,
    val offlineText: Color,
    val offlineBg: Color,
    val thinkingText: Color,
    val thinkingBg: Color,
)

val LocalStatusColors = staticCompositionLocalOf {
    StatusColors(
        onlineText = EmeraldOnlineLight,
        onlineBg = EmeraldOnlineBgLight,
        offlineText = AmberOfflineLight,
        offlineBg = AmberOfflineBgLight,
        thinkingText = IndigoThinkingLight,
        thinkingBg = IndigoThinkingBgLight,
    )
}

private val LightColors = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = EmeraldOnlineLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldOnlineBgLight,
    onSecondaryContainer = Color(0xFF0A3D2B),
    tertiary = AmberOfflineLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberOfflineBgLight,
    onTertiaryContainer = Color(0xFF4A3100),
    background = WarmPaperBg,
    onBackground = InkText,
    surface = WarmSurface,
    onSurface = InkText,
    surfaceVariant = WarmSurfaceContainer,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurfaceContainer,
    surfaceContainerHigh = WarmSurfaceHigh,
    outline = WarmOutlineStrong,
    outlineVariant = WarmOutline,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B),
)

private val DarkColors = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = CoralOnPrimary,
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralOnContainer,
    secondary = EmeraldOnlineDark,
    onSecondary = Color(0xFF042619),
    secondaryContainer = EmeraldOnlineBgDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberOfflineDark,
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = AmberOfflineBgDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianBg,
    onBackground = OffWhiteText,
    surface = GraphiteSurface,
    onSurface = OffWhiteText,
    surfaceVariant = GraphiteContainer,
    onSurfaceVariant = MutedGrayText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = GraphiteLow,
    surfaceContainer = GraphiteContainer,
    surfaceContainerHigh = GraphiteHigh,
    outline = DarkOutlineStrong,
    outlineVariant = DarkOutline,
    error = ErrorDark,
    onError = Color(0xFF601410),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFF9DEDC),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GiaSuAiTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) DarkColors else LightColors
    val statusColors = if (isDark) {
        StatusColors(
            onlineText = EmeraldOnlineDark,
            onlineBg = EmeraldOnlineBgDark,
            offlineText = AmberOfflineDark,
            offlineBg = AmberOfflineBgDark,
            thinkingText = IndigoThinkingDark,
            thinkingBg = IndigoThinkingBgDark,
        )
    } else {
        StatusColors(
            onlineText = EmeraldOnlineLight,
            onlineBg = EmeraldOnlineBgLight,
            offlineText = AmberOfflineLight,
            offlineBg = AmberOfflineBgLight,
            thinkingText = IndigoThinkingLight,
            thinkingBg = IndigoThinkingBgLight,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
