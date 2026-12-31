package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalOrbitPalette = staticCompositionLocalOf { OrbitPalettes.White }

private val OrbitPinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OrbitPinTheme(
    appTheme: AppThemeId = AppThemeId.WHITE,
    content: @Composable () -> Unit,
) {
    val palette = OrbitPalettes.forId(appTheme)
    val colorScheme = if (palette.isLightBg) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.wheelCore,
            onTertiary = palette.wheelText,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.background,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.onBackgroundMuted,
            outline = palette.outline,
            outlineVariant = palette.guideLine,
            error = palette.secondary,
            onError = palette.onSecondary
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.wheelCore,
            onTertiary = palette.wheelText,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.background,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.onBackgroundMuted,
            outline = palette.outline,
            outlineVariant = palette.guideLine,
            error = palette.secondary,
            onError = palette.onSecondary
        )
    }

    CompositionLocalProvider(LocalOrbitPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OrbitPinTypography,
            shapes = OrbitPinShapes,
            content = content
        )
    }
}
