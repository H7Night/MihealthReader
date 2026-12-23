package com.jhon.mihealthreader.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun GhTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> GhDarkFallback
        else -> GhLightFallback
    }
    val layeredScheme = colorScheme.copy(
        background = lerp(colorScheme.background, colorScheme.primary, 0.04f),
        surface = lerp(colorScheme.surface, colorScheme.primary, 0.03f),
        surfaceContainerLow = lerp(colorScheme.surfaceContainerLow, colorScheme.primaryContainer, 0.06f),
        surfaceContainer = lerp(colorScheme.surfaceContainer, colorScheme.primaryContainer, 0.10f),
    )
    MaterialTheme(
        colorScheme = layeredScheme,
        typography = GhTypography,
        shapes = GhShapes,
        content = content,
    )
}

@Composable
fun GhWindowEffects() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = (view.context as? Activity)?.window ?: return
    val dark = isSystemInDarkTheme()
    SideEffect {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}
