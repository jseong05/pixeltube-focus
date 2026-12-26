package com.pixeltube.focus.ui.theme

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

// Minimal Material 3 dark foundation with sharp pixel-ready corners.
private val PixelDarkColors = darkColorScheme(
    primary = Color(0xFF7CF0A8),
    onPrimary = Color(0xFF0A2917),
    secondary = Color(0xFFFFD166),
    onSecondary = Color(0xFF2B2100),
    background = Color(0xFF101318),
    onBackground = Color(0xFFEDF1F7),
    surface = Color(0xFF171C24),
    onSurface = Color(0xFFEDF1F7),
    surfaceVariant = Color(0xFF222936),
    onSurfaceVariant = Color(0xFFAAB4C4),
    outline = Color(0xFF3A4459)
)

private val PixelShapes = Shapes(
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp)
)

private val PixelTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

@Composable
fun PixelTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelDarkColors,
        shapes = PixelShapes,
        typography = PixelTypography,
        content = content
    )
}
