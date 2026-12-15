package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FaceMorphDarkColorScheme = darkColorScheme(
    primary = AmberBanana,
    onPrimary = AmberBananaDeep,
    primaryContainer = AmberBananaContainer,
    onPrimaryContainer = AmberBananaOnContainer,
    secondary = CoralFlare,
    onSecondary = CoralFlareDeep,
    secondaryContainer = CoralFlareContainer,
    onSecondaryContainer = CoralFlareOnContainer,
    tertiary = VioletAura,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = VioletAuraContainer,
    onTertiaryContainer = VioletAuraOnContainer,
    background = ObsidianCanvas,
    onBackground = AlabasterInk,
    surface = ObsidianSurface,
    onSurface = AlabasterInk,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = StudioError,
    onError = StudioOnError,
    errorContainer = StudioErrorContainer,
    onErrorContainer = StudioOnErrorContainer
)

val FaceMorphShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FaceMorphTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FaceMorphDarkColorScheme,
        typography = FaceMorphTypography,
        shapes = FaceMorphShapes,
        content = content
    )
}
