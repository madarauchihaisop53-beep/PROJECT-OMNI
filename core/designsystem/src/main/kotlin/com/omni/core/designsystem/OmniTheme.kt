package com.omni.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * OMNI visual identity: Midnight Blue + Silver Glassmorphism.
 *
 * Layering is done with opaque, slightly lighter surfaces and 1dp translucent
 * borders (cheap glass) rather than real blur/backdrop effects, so the design
 * stays readable and performant on mid-range hardware such as the Galaxy A17.
 */
object OmniColors {
    val Background = Color(0xFF080F1C)
    val SecondaryBackground = Color(0xFF101B2B)
    val GlassSurface = Color(0xFF172538)
    val GlassSurfaceElevated = Color(0xFF1D3049)
    val Silver = Color(0xFFC5D0DE)
    val AccentBlue = Color(0xFF78BCEB)
    val AccentBlueDeep = Color(0xFF3E7FB8)
    val SecondaryText = Color(0xFF8E9DB0)
    val OnDarkText = Color(0xFFF2F6FB)
    val Hairline = Color(0x2EC5D0DE)
    val Success = Color(0xFF7ED491)
    val Warning = Color(0xFFF2C879)
    val Error = Color(0xFFF49A8E)
    val Disabled = Color(0xFF5A6B80)
}

private val OmniColorScheme = darkColorScheme(
    primary = OmniColors.AccentBlue,
    onPrimary = Color(0xFF06263E),
    primaryContainer = OmniColors.AccentBlueDeep,
    onPrimaryContainer = OmniColors.OnDarkText,
    secondary = OmniColors.Silver,
    onSecondary = OmniColors.Background,
    background = OmniColors.Background,
    onBackground = OmniColors.OnDarkText,
    surface = OmniColors.GlassSurface,
    onSurface = OmniColors.OnDarkText,
    surfaceVariant = OmniColors.SecondaryBackground,
    onSurfaceVariant = OmniColors.SecondaryText,
    outline = OmniColors.Hairline,
    error = OmniColors.Error,
    onError = OmniColors.Background
)

private val OmniTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
)

private val OmniShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OmniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OmniColorScheme,
        typography = OmniTypography,
        shapes = OmniShapes,
        content = content
    )
}
