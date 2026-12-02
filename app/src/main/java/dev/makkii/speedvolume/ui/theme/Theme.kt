package dev.makkii.speedvolume.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF4E5BD7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E4FF),
    onPrimaryContainer = Color(0xFF141B5E),
    secondary = Color(0xFF2A9D8F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC9F1EA),
    onSecondaryContainer = Color(0xFF063A34),
    tertiary = Color(0xFFB26A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB8),
    onTertiaryContainer = Color(0xFF3A1F00),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF191C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191C24),
    surfaceVariant = Color(0xFFEDEFF7),
    onSurfaceVariant = Color(0xFF5B6070),
    outline = Color(0xFFC4C8D8),
    outlineVariant = Color(0xFFE1E4EF),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9C1FF),
    onPrimary = Color(0xFF1B246B),
    primaryContainer = Color(0xFF333C85),
    onPrimaryContainer = Color(0xFFDEE0FF),
    secondary = Color(0xFF8FD9D0),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF1C504A),
    onSecondaryContainer = Color(0xFFC9F1EA),
    tertiary = Color(0xFFFFB95C),
    onTertiary = Color(0xFF4B2800),
    tertiaryContainer = Color(0xFF6B3B00),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF101218),
    onBackground = Color(0xFFE4E6EF),
    surface = Color(0xFF181B22),
    onSurface = Color(0xFFE4E6EF),
    surfaceVariant = Color(0xFF272B35),
    onSurfaceVariant = Color(0xFFB7BCCB),
    outline = Color(0xFF7B8193),
    outlineVariant = Color(0xFF3D4250),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun SpeedVolumeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
