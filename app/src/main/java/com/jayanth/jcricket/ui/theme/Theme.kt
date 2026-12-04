package com.jayanth.jcricket.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val JcricketColorScheme = darkColorScheme(
    primary = NightSignal,
    onPrimary = NightCanvas,
    secondary = NightLive,
    onSecondary = NightTextPrimary,
    tertiary = NightWon,
    onTertiary = NightCanvas,
    background = NightCanvas,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceRaised,
    onSurfaceVariant = NightTextSecondary,
    outline = NightHairline,
    outlineVariant = NightHairline,
    error = NightLive,
    onError = NightTextPrimary,
)

/**
 * Dark only by design (mockup question Q4). A light theme would be a second product and is not
 * part of 2.0.0 — see design/v2-implementation.md.
 */
@Composable
fun JcricketTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = JcricketColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
