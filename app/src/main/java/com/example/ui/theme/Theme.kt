package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DeckDarkColorScheme = darkColorScheme(
    primary = BraviaCyan,
    onPrimary = Color(0xFF001F28),
    primaryContainer = BraviaCyanDim,
    onPrimaryContainer = BraviaCyanGlow,
    secondary = EmeraldOnline,
    onSecondary = Color(0xFF002114),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOnline,
    tertiary = AmberStandby,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberStandby,
    error = PowerRed,
    onError = Color(0xFF2E0409),
    errorContainer = PowerRedContainer,
    onErrorContainer = PowerRed,
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = Color(0xFF0F141C),
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceElevated,
    surfaceContainerHighest = ButtonCapDark,
    outline = HairlineBorder,
    outlineVariant = Color(0xFF1F2735)
)

private val DeckLightColorScheme = lightColorScheme(
    primary = DaylightCyan,
    onPrimary = Color.White,
    primaryContainer = DaylightCyanContainer,
    onPrimaryContainer = Color(0xFF002938),
    secondary = Color(0xFF0D8A5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF6E6),
    onSecondaryContainer = Color(0xFF002114),
    tertiary = Color(0xFFB57200),
    onTertiary = Color.White,
    error = Color(0xFFC62839),
    onError = Color.White,
    errorContainer = Color(0xFFFFDADE),
    onErrorContainer = Color(0xFF41000B),
    background = DaylightCanvas,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightSurfaceAlt,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = Color(0xFFEDF1F7),
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightSurfaceAlt,
    surfaceContainerHighest = Color(0xFFDCE4F0),
    outline = DaylightBorder,
    outlineVariant = Color(0xFFE0E7F0)
)

val DeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeckRemoteTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DeckDarkColorScheme else DeckLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DeckTypography,
        shapes = DeckShapes,
        content = content
    )
}
