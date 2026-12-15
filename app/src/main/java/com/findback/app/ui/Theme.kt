package com.findback.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

val Green = Color(0xFF1B6B52)
val GreenDark = Color(0xFF12483A)
val GreenSoft = Color(0xFFE3EFEA)
val Amber = Color(0xFFB7791F)
val AmberSoft = Color(0xFFFFF3D9)
val Orange = Color(0xFFE07B2C)
val Red = Color(0xFFC0392B)
val RedSoft = Color(0xFFFBE7E4)
val Blue = Color(0xFF2F6FA3)

/** Màu ngoài bảng Material để biểu đồ/chip dùng chung cho cả sáng & tối. */
data class FbColors(
    val success: Color, val successSoft: Color,
    val warn: Color, val warnSoft: Color,
    val danger: Color, val dangerSoft: Color,
    val info: Color, val card: Color, val line: Color
)

private val LightFb = FbColors(Green, GreenSoft, Amber, AmberSoft, Red, RedSoft, Blue, Color.White, Color(0xFFDDE6E1))
private val DarkFb = FbColors(
    Color(0xFF6CCBA9), Color(0xFF1E3A31), Color(0xFFE9B654), Color(0xFF3B2F14),
    Color(0xFFFF8F80), Color(0xFF3F1F1B), Color(0xFF7DB8E8), Color(0xFF17211E), Color(0xFF2B3A35)
)
val LocalFb = staticCompositionLocalOf { LightFb }

private val LightScheme = lightColorScheme(
    primary = Green, onPrimary = Color.White, primaryContainer = GreenSoft, onPrimaryContainer = GreenDark,
    secondary = Color(0xFF3F6B5C), onSecondary = Color.White, secondaryContainer = Color(0xFFCDE7DC), onSecondaryContainer = GreenDark,
    tertiary = Amber, tertiaryContainer = AmberSoft,
    background = Color(0xFFF4F7F5), onBackground = Color(0xFF14211C),
    surface = Color.White, onSurface = Color(0xFF14211C),
    surfaceVariant = Color(0xFFEAF0ED), onSurfaceVariant = Color(0xFF5A6B64),
    outline = Color(0xFFC9D5CF), error = Red, errorContainer = RedSoft
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6CCBA9), onPrimary = Color(0xFF00382B), primaryContainer = Color(0xFF1E3A31),
    onPrimaryContainer = Color(0xFFBFEBDB),
    secondary = Color(0xFF9DD3BF), onSecondary = Color(0xFF00382B), secondaryContainer = Color(0xFF2A4A3F), onSecondaryContainer = Color(0xFFCDEFE2),
    tertiary = Color(0xFFE9B654), tertiaryContainer = Color(0xFF3B2F14),
    background = Color(0xFF0E1512), onBackground = Color(0xFFE3EBE7),
    surface = Color(0xFF17211E), onSurface = Color(0xFFE3EBE7),
    surfaceVariant = Color(0xFF22302B), onSurfaceVariant = Color(0xFF9DB0A8),
    outline = Color(0xFF3A4C45), error = Color(0xFFFF8F80), errorContainer = Color(0xFF3F1F1B)
)

private val FbTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
)

private val FbShapes = Shapes(
    small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)
)

/** Áp dụng bảng màu sáng/tối, bộ chữ và bo góc thống nhất cho toàn bộ ứng dụng. */
@Composable
fun FindBackTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalFb provides if (dark) DarkFb else LightFb) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = FbTypography, shapes = FbShapes, content = content
        )
    }
}

val fb: FbColors
    @Composable get() = LocalFb.current
