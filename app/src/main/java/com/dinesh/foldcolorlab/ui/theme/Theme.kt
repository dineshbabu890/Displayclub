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

/** Pure #000000 AMOLED design tokens — zero flat grey surface washes. */
object AmoledColors {
    val Black = Color(0xFF000000)
    val CardBg = Color(0xFF050505)
    val Hairline = Color(0xFF1F1F1F)
    val HairlineStrong = Color(0xFF333333)
    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFF8E8E93)
    val TextMuted = Color(0xFF525257)
    val Accent = Color(0xFF38BDF8)
    val Caution = Color(0xFFF59E0B)
    val Danger = Color(0xFFFB7185)
    val Success = Color(0xFF34D399)
    val ChannelR = Color(0xFFFF453A)
    val ChannelG = Color(0xFF30D158)
    val ChannelB = Color(0xFF0A84FF)
}

object AmoledMotion {
    fun <T> crispSpring() = spring<T>(
        dampingRatio = 0.85f,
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
    surface = AmoledColors.Black,
    onSurface = AmoledColors.TextPrimary,
    surfaceVariant = AmoledColors.CardBg,
    onSurfaceVariant = AmoledColors.TextSecondary,
    outline = AmoledColors.Hairline,
    outlineVariant = AmoledColors.Hairline,
    error = AmoledColors.Danger,
    onError = AmoledColors.Black
)

private val LabTypography = Typography(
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
        fontSize = 13.sp,
        color = AmoledColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = AmoledColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = AmoledColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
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
