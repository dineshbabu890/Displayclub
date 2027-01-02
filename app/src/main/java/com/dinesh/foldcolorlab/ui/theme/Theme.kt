package com.dinesh.foldcolorlab.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * DisplayClub 3.0 AMOLED Design System.
 * Informed by Samsung One UI design principles (task clarity, visual comfort,
 * responsive hierarchy) — pure #000000 background, #0C0E12/#14171D surfaces,
 * thin low-opacity neutral borders, and restrained icy-blue accent reserved
 * strictly for active states and primary actions.
 */
object AmoledColors {
    val Black = Color(0xFF000000)
    val CardBg = Color(0xFF0C0E12)
    val SecondarySurface = Color(0xFF14171D)
    val FloatingNavBg = Color(0xE60C0E12)
    val Hairline = Color(0x1CFFFFFF)
    val HairlineStrong = Color(0x30FFFFFF)
    val TextPrimary = Color(0xFFF3F5F8)
    val TextSecondary = Color(0xFF9BA4B1)
    val TextMuted = Color(0xFF667080)
    val Accent = Color(0xFF7DD3FC)
    val Caution = Color(0xFFF5B041)
    val Danger = Color(0xFFFB7185)
    val Success = Color(0xFF4ADE80)
    val ChannelR = Color(0xFFFF5A5F)
    val ChannelG = Color(0xFF34D399)
    val ChannelB = Color(0xFF60A5FA)
}

object AmoledMotion {
    fun <T> crispSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snapSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh
    )
}

private val AmoledColorScheme = darkColorScheme(
    primary = AmoledColors.Accent,
    onPrimary = AmoledColors.Black,
    secondary = AmoledColors.TextPrimary,
    onSecondary = AmoledColors.Black,
    background = AmoledColors.Black,
    onBackground = AmoledColors.TextPrimary,
    surface = AmoledColors.CardBg,
    onSurface = AmoledColors.TextPrimary,
    surfaceVariant = AmoledColors.SecondarySurface,
    onSurfaceVariant = AmoledColors.TextSecondary,
    outline = AmoledColors.Hairline,
    outlineVariant = AmoledColors.Hairline,
    error = AmoledColors.Danger,
    onError = AmoledColors.Black
)

private val LabTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        color = AmoledColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp,
        color = AmoledColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.1).sp,
        color = AmoledColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = AmoledColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AmoledColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = AmoledColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = AmoledColors.TextSecondary
    )
)

@Composable
fun FoldColorLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmoledColorScheme,
        typography = LabTypography,
        content = content
    )
}
