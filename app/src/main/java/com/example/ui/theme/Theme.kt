package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TriSenseDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = VioletContainer,
    onPrimaryContainer = VioletGlow,
    secondary = CrispCyan,
    onSecondary = Color(0xFF041C24),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanGlow,
    tertiary = AlignedEmerald,
    onTertiary = Color(0xFF032117),
    background = StudioCharcoal,
    onBackground = TextPrimary,
    surface = StudioSlate,
    onSurface = TextPrimary,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = TextSecondary,
    outline = StudioGlassBorder,
    outlineVariant = Color(0xFF2B3442),
    error = StudioErrorRed,
    onError = Color.White,
    errorContainer = StudioErrorBg,
    onErrorContainer = Color(0xFFFCA5A5),
)

private val TriSenseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TriSenseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TriSenseDarkColorScheme,
        typography = TriSenseTypography,
        shapes = TriSenseShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    TriSenseTheme(content = content)
}
