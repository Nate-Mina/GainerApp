package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FloorGainExtraColors(
    val cardElevated: Color = SurfaceNavy,
    val cardSubtle: Color = SurfaceNavy2,
    val track: Color = SurfaceNavy3,
    val border: Color = BorderSubtle,
    val textMuted: Color = TextMuted,
    val textDim: Color = TextDim,
    val emeraldGlow: Color = EmeraldGlow,
    val emeraldSoft: Color = EmeraldSoft,
    val sky: Color = SkyBlue,
    val skySoft: Color = SkyBlueSoft,
    val onSky: Color = OnSkyBlue,
    val amber: Color = AmberFuel,
    val amberSoft: Color = AmberSoft,
    val onAmber: Color = OnAmber,
    val rose: Color = CoralRose,
    val roseSoft: Color = CoralRoseSoft,
    val navBar: Color = NavBarNavy,
)

val LocalFloorGainColors = staticCompositionLocalOf { FloorGainExtraColors() }

private val FloorGainDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldGlow,
    secondary = SkyBlue,
    onSecondary = OnSkyBlue,
    secondaryContainer = SkyBlueSoft,
    onSecondaryContainer = SkyBlue,
    tertiary = AmberFuel,
    onTertiary = OnAmber,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberFuel,
    background = BgNavy,
    onBackground = TextPrimary,
    surface = SurfaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceNavy2,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = BgNavy,
    surfaceContainerLow = SurfaceNavy,
    surfaceContainer = SurfaceNavy2,
    surfaceContainerHigh = SurfaceNavy3,
    surfaceContainerHighest = SurfaceNavy3,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = CoralRose,
    onError = OnCoralRose,
    errorContainer = CoralRoseSoft,
    onErrorContainer = CoralRose,
)

val FloorGainShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FloorGainTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalFloorGainColors provides FloorGainExtraColors()) {
        MaterialTheme(
            colorScheme = FloorGainDarkColorScheme,
            typography = FloorGainTypography,
            shapes = FloorGainShapes,
            content = content
        )
    }
}

object FloorGainTokens {
    val colors: FloorGainExtraColors
        @Composable get() = LocalFloorGainColors.current
}
