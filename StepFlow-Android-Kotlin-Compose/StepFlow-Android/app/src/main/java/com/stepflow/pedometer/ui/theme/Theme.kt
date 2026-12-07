package com.stepflow.pedometer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.stepflow.pedometer.data.preferences.AccentPreset
import com.stepflow.pedometer.data.preferences.ThemeMode

@Immutable
data class StepFlowColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val track: Color,
    val success: Color,
    val streak: Color
)

private val DefaultDarkPalette = StepFlowColors(
    isDark = true,
    background = DarkBackground,
    card = DarkCard,
    cardElevated = DarkCardElevated,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    accentPrimary = DarkAccentPrimary,
    accentSecondary = DarkAccentSecondary,
    track = DarkTrack,
    success = SuccessTeal,
    streak = StreakOrange
)

val LocalStepFlowColors = staticCompositionLocalOf { DefaultDarkPalette }

@Composable
fun StepFlowTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.CYAN,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val accentPrimary = Color(if (useDarkTheme) accentPreset.darkHex else accentPreset.lightHex)
    val accentSecondary = Color(if (useDarkTheme) accentPreset.darkSecondaryHex else accentPreset.lightSecondaryHex)

    val palette = if (useDarkTheme) {
        StepFlowColors(
            isDark = true,
            background = DarkBackground,
            card = DarkCard,
            cardElevated = DarkCardElevated,
            border = DarkBorder,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
            track = DarkTrack,
            success = SuccessTeal,
            streak = StreakOrange
        )
    } else {
        StepFlowColors(
            isDark = false,
            background = LightBackground,
            card = LightCard,
            cardElevated = LightCardElevated,
            border = LightBorder,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
            track = LightTrack,
            success = SuccessTeal,
            streak = StreakOrange
        )
    }

    val materialScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = DarkBackground,
            secondary = accentSecondary,
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkCard,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkCardElevated,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkBorder
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            secondary = accentSecondary,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightCard,
            onSurface = LightTextPrimary,
            surfaceVariant = LightCardElevated,
            onSurfaceVariant = LightTextSecondary,
            outline = LightBorder
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    CompositionLocalProvider(LocalStepFlowColors provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = StepFlowTypography,
            content = content
        )
    }
}
