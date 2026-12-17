package io.github.mashirojkb.pickupcode.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AppleBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF173054),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = AppleGreenDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF173A26),
    onSecondaryContainer = Color(0xFFC8F7D6),
    tertiary = AppleOrangeDark,
    onTertiary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    error = AppleRedDark,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = AppleBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF00326E),
    secondary = AppleGreenLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F9E8),
    onSecondaryContainer = Color(0xFF0B4620),
    tertiary = AppleOrangeLight,
    onTertiary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF636366),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
    error = AppleRedLight,
    onError = Color.White
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppleCorners.MicroElement),
    small = RoundedCornerShape(AppleCorners.SmallElement),
    medium = RoundedCornerShape(AppleCorners.InnerCard),
    large = RoundedCornerShape(AppleCorners.OuterCard),
    extraLarge = RoundedCornerShape(AppleCorners.OuterCard)
)

@Composable
fun PickupCodeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
