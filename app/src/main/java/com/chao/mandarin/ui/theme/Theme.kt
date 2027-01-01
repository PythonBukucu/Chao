package com.chao.mandarin.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.chao.mandarin.domain.model.ThemeMode

val LocalTalkieDarkTheme = staticCompositionLocalOf { false }

@Composable
fun isTalkieDarkTheme(): Boolean = LocalTalkieDarkTheme.current

private val LightColors = lightColorScheme(
    primary = TalkieTerracotta,
    onPrimary = Color.White,
    primaryContainer = ChaoUserBubble,
    onPrimaryContainer = ChaoTextPrimary,
    secondary = TalkieJade,
    onSecondary = Color.White,
    secondaryContainer = ChaoScoredBubble,
    onSecondaryContainer = ChaoTextPrimary,
    tertiary = TalkieTeal,
    onTertiary = Color.White,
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
    primary = TalkieTerracotta,
    onPrimary = Color.White,
    primaryContainer = TalkieUserBubbleDark,
    onPrimaryContainer = AmoledTextPrimary,
    secondary = TalkieJade,
    onSecondary = Color.White,
    secondaryContainer = ChaoScoredBubbleDark,
    onSecondaryContainer = AmoledTextPrimary,
    tertiary = TalkieTeal,
    onTertiary = Color.White,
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }
    CompositionLocalProvider(LocalTalkieDarkTheme provides useDark) {
        MaterialTheme(
            colorScheme = if (useDark) DarkAmoledColors else LightColors,
            typography = ChaoTypography,
            content = content
        )
    }
}
