package com.pixeltube.focus.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    DARK_PIXEL("Dark"),
    LIGHT_PIXEL("Light"),
    STUDY_PAPER("Paper")
}

private val PixelDarkColors = darkColorScheme(
    primary = Color(0xFF7CF0A8),
    onPrimary = Color(0xFF0A2917),
    primaryContainer = Color(0xFF1A3A28),
    onPrimaryContainer = Color(0xFFB5F8CE),
    secondary = Color(0xFFFFD166),
    onSecondary = Color(0xFF2B2100),
    secondaryContainer = Color(0xFF263B2F),
    onSecondaryContainer = Color(0xFFB5F8CE),
    background = Color(0xFF101318),
    onBackground = Color(0xFFEDF1F7),
    surface = Color(0xFF171C24),
    onSurface = Color(0xFFEDF1F7),
    surfaceVariant = Color(0xFF222936),
    onSurfaceVariant = Color(0xFFAAB4C4),
    surfaceContainer = Color(0xFF171C24),
    surfaceContainerHigh = Color(0xFF1E242E),
    surfaceContainerLow = Color(0xFF13171E),
    outline = Color(0xFF3E4B63)
)

private val PixelLightColors = lightColorScheme(
    primary = Color(0xFF0D7A7A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBEEFEB),
    onPrimaryContainer = Color(0xFF063A3A),
    secondary = Color(0xFFCC7A00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6F1EF),
    onSecondaryContainer = Color(0xFF0B4646),
    background = Color(0xFFF6F7F4),
    onBackground = Color(0xFF181C1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C1C),
    surfaceVariant = Color(0xFFE9EEEA),
    onSurfaceVariant = Color(0xFF4D5858),
    surfaceContainer = Color(0xFFECEFE9),
    surfaceContainerHigh = Color(0xFFE4E9E0),
    surfaceContainerLow = Color(0xFFF1F4EE),
    outline = Color(0xFF2D3535)
)

// Low-saturation sepia/e-ink palette with matched container tokens (no default lavender!).
private val StudyPaperColors = lightColorScheme(
    primary = Color(0xFF5A6B47),
    onPrimary = Color(0xFFF8F4E8),
    primaryContainer = Color(0xFFDFE4CC),
    onPrimaryContainer = Color(0xFF252E1A),
    secondary = Color(0xFF9C6644),
    onSecondary = Color(0xFFFDF7F0),
    secondaryContainer = Color(0xFFE5DFC9),
    onSecondaryContainer = Color(0xFF2C261E),
    background = Color(0xFFF4EFE1),
    onBackground = Color(0xFF2C261E),
    surface = Color(0xFFFAF6EC),
    onSurface = Color(0xFF2C261E),
    surfaceVariant = Color(0xFFE9E1CE),
    onSurfaceVariant = Color(0xFF61584A),
    surfaceContainer = Color(0xFFECE5D3),
    surfaceContainerHigh = Color(0xFFE4DCC8),
    surfaceContainerLow = Color(0xFFF1EBDC),
    outline = Color(0xFF8C806B)
)

private val PixelShapes = Shapes(
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp)
)

val PixelDisplayFontFamily: FontFamily = FontFamily.Monospace

private val PixelTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = PixelDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PixelDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PixelDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun PixelTubeTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_PIXEL,
    content: @Composable () -> Unit
) {
    val colors = when (themeMode) {
        AppThemeMode.DARK_PIXEL -> PixelDarkColors
        AppThemeMode.LIGHT_PIXEL -> PixelLightColors
        AppThemeMode.STUDY_PAPER -> StudyPaperColors
    }
    MaterialTheme(
        colorScheme = colors,
        shapes = PixelShapes,
        typography = PixelTypography,
        content = content
    )
}
