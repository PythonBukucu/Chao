package com.chao.mandarin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.chao.mandarin.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = ChaoBlue,
    onPrimary = Color.White,
    primaryContainer = ChaoUserBubble,
    onPrimaryContainer = ChaoTextPrimary,
    secondary = ChaoGreen,
    onSecondary = Color.White,
    secondaryContainer = ChaoScoredBubble,
    onSecondaryContainer = ChaoTextPrimary,
    background = ChaoSurfaceBg,
    onBackground = ChaoTextPrimary,
    surface = ChaoCardWhite,
    onSurface = ChaoTextPrimary,
    surfaceVariant = ChaoAiBubble,
    onSurfaceVariant = ChaoTextSecondary,
    outlineVariant = ChaoDividerLight,
    error = ChaoRed
)

private val DarkAmoledColors = darkColorScheme(
    primary = ChaoBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0D2D42),
    onPrimaryContainer = AmoledTextPrimary,
    secondary = ChaoGreen,
    onSecondary = Color.White,
    secondaryContainer = ChaoScoredBubbleDark,
    onSecondaryContainer = AmoledTextPrimary,
    background = AmoledBackground,
    onBackground = AmoledTextPrimary,
    surface = AmoledSurface,
    onSurface = AmoledTextPrimary,
    surfaceVariant = AmoledSurfaceElevated,
    onSurfaceVariant = AmoledTextSecondary,
    outlineVariant = AmoledDivider,
    error = ChaoRed
)

@Composable
fun ChaoMandarinTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK_AMOLED -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkAmoledColors else LightColors,
        typography = ChaoTypography,
        content = content
    )
}
