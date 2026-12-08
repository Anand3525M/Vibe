package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

object VibeColors {
    val Background = Color(0xFF0D0B13)
    val Surface = Color(0xFF15121C)
    val SurfaceContainerLowest = Color(0xFF100E17)
    val SurfaceContainerLow = Color(0xFF191622)
    val SurfaceContainer = Color(0xFF201C2A)
    val SurfaceContainerHigh = Color(0xFF292435)
    val SurfaceContainerHighest = Color(0xFF332E40)
    val OnSurface = Color(0xFFF5F1FA)
    val OnSurfaceVariant = Color(0xFFC8C1D2)
    val Outline = Color(0x29EEE7F8)
    val OutlineVariant = Color(0x1AEEE7F8)
    val Primary = Color(0xFFC9B8F2)
    val OnPrimary = Color(0xFF241C35)
    val PrimaryContainer = Color(0xFF493A67)
    val OnPrimaryContainer = Color(0xFFF0E8FF)
    val Secondary = Color(0xFFD1C8DE)
    val OnSecondary = Color(0xFF302B39)
    val Tertiary = Color(0xFFD4DFAB)
    val OnTertiary = Color(0xFF293018)
    val SeedLime = Color(0xFFCEE96E)
    val SeedViolet = Color(0xFF9D87EC)
    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val GlassFill = Color(0x14FFFFFF)
    val GlassBorder = Color(0x29FFFFFF)
    val Scrim = Color(0xBD07050C)
}

enum class VibeDestination(val meshTints: List<Color>) {
    Pulse(listOf(Color(0xFF9D87EC), Color(0xFFCEE96E), Color(0xFF8C7CD2), Color(0xFFC2D77B))),
    Hubs(listOf(Color(0xFF8F81D0), Color(0xFFD0E477), Color(0xFFAAA0E0), Color(0xFFBACA70))),
    Discover(listOf(Color(0xFF9D87EC), Color(0xFFC2D77B), Color(0xFF8271CA), Color(0xFFCEE96E))),
    Inbox(listOf(Color(0xFFA08CEA), Color(0xFFCEDF79), Color(0xFF8271CA), Color(0xFFB9D17C))),
    Me(listOf(Color(0xFF9889D6), Color(0xFFD0E883), Color(0xFF796EB2), Color(0xFFC4D578))),
    About(listOf(Color(0xFF9D87EC), Color(0xFFCEE96E), Color(0xFF8C7CD2), Color(0xFFC2D77B)))
}

@Immutable
data class VibeExtendedColors(
    val glassFill: Color = VibeColors.GlassFill,
    val glassBorder: Color = VibeColors.GlassBorder,
    val scrim: Color = VibeColors.Scrim,
    val seedLime: Color = VibeColors.SeedLime,
    val surfaceContainerLowest: Color = VibeColors.SurfaceContainerLowest,
    val surfaceContainerLow: Color = VibeColors.SurfaceContainerLow,
    val surfaceContainer: Color = VibeColors.SurfaceContainer,
    val surfaceContainerHigh: Color = VibeColors.SurfaceContainerHigh,
    val surfaceContainerHighest: Color = VibeColors.SurfaceContainerHighest,
)

val LocalVibeColors = staticCompositionLocalOf { VibeExtendedColors() }

private val VibeDarkColorScheme = darkColorScheme(
    primary = VibeColors.Primary,
    onPrimary = VibeColors.OnPrimary,
    primaryContainer = VibeColors.PrimaryContainer,
    onPrimaryContainer = VibeColors.OnPrimaryContainer,
    secondary = VibeColors.Secondary,
    onSecondary = VibeColors.OnSecondary,
    secondaryContainer = VibeColors.SurfaceContainerHigh,
    onSecondaryContainer = VibeColors.OnSurface,
    tertiary = VibeColors.Tertiary,
    onTertiary = VibeColors.OnTertiary,
    background = VibeColors.Background,
    onBackground = VibeColors.OnSurface,
    surface = VibeColors.Surface,
    onSurface = VibeColors.OnSurface,
    surfaceVariant = VibeColors.SurfaceContainerLow,
    onSurfaceVariant = VibeColors.OnSurfaceVariant,
    surfaceContainerLowest = VibeColors.SurfaceContainerLowest,
    surfaceContainerLow = VibeColors.SurfaceContainerLow,
    surfaceContainer = VibeColors.SurfaceContainer,
    surfaceContainerHigh = VibeColors.SurfaceContainerHigh,
    surfaceContainerHighest = VibeColors.SurfaceContainerHighest,
    outline = VibeColors.Outline,
    outlineVariant = VibeColors.OutlineVariant,
    error = VibeColors.Error,
    onError = VibeColors.OnError,
    scrim = VibeColors.Scrim,
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val VibeTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.1.sp
    )
)

val VibeShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VibeTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalVibeColors provides VibeExtendedColors()) {
        MaterialTheme(
            colorScheme = VibeDarkColorScheme,
            typography = VibeTypography,
            shapes = VibeShapes,
            content = content
        )
    }
}
