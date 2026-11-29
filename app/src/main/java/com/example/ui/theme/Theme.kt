package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val NextStepDarkColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = TextPrimary,
    primaryContainer = AccentIndigoMuted,
    onPrimaryContainer = TextPrimary,
    secondary = AccentEmerald,
    onSecondary = ObsidianBackground,
    tertiary = AccentAmber,
    onTertiary = ObsidianBackground,
    error = AccentRose,
    onError = TextPrimary,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ElevatedSurface,
    onSurface = TextPrimary,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    outlineVariant = BorderStrong,
)

private val NextStepShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun NextStepTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = NextStepDarkColorScheme,
        typography = NextStepTypography,
        shapes = NextStepShapes,
        content = content,
    )
}
