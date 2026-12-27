package com.opentorrent.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentorrent.model.AppThemeMode

@Immutable
data class OtdStatusColors(
    val downloading: Color,
    val seeding: Color,
    val paused: Color,
    val error: Color,
    val completed: Color,
    val cardBorder: Color,
    val cardElevation: Dp,
    val isGentle: Boolean
)

val LocalOtdStatusColors = staticCompositionLocalOf {
    OtdStatusColors(Color(0xFF7CA7FA), Color(0xFF6EE7B7), Color(0xFF9CA3AF), Color(0xFFF87171), Color(0xFF5EEAD4), Color(0xFF2C2C2E), 0.dp, false)
}

private val GentleColors = lightColorScheme(
    primary = Color(0xFFF4A6B8), onPrimary = Color(0xFF4A3F3A),
    secondary = Color(0xFFC9B6E4), onSecondary = Color(0xFF4A3F3A),
    tertiary = Color(0xFFA8D5BA), background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF4A3F3A), surface = Color(0xFFFFFCFA),
    onSurface = Color(0xFF4A3F3A), surfaceVariant = Color(0xFFF7ECE6),
    onSurfaceVariant = Color(0xFF7B6B63), error = Color(0xFFD9727B)
)

private val MinimalWhiteColors = lightColorScheme(
    primary = Color(0xFF1A1A1A), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF5B8DEF), onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF4CAF7D), background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1A1A), surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1A1A1A), surfaceVariant = Color(0xFFF0F0F2),
    onSurfaceVariant = Color(0xFF8E8E93), error = Color(0xFFD9534F)
)

private val MinimalBlackColors = darkColorScheme(
    primary = Color(0xFFF5F5F5), onPrimary = Color(0xFF0D0D0D),
    secondary = Color(0xFFA78BFA), onSecondary = Color(0xFF0D0D0D),
    tertiary = Color(0xFF6EE7B7), background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFF5F5F5), surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFF5F5F5), surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFF8E8E93), error = Color(0xFFF87171)
)

private val GentleShapes = Shapes(RoundedCornerShape(14.dp), RoundedCornerShape(18.dp), RoundedCornerShape(22.dp))
private val MinimalShapes = Shapes(RoundedCornerShape(8.dp), RoundedCornerShape(12.dp), RoundedCornerShape(14.dp))
private val OtdTypography = Typography(
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun OpenTorrentTheme(mode: AppThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val effective = if (mode == AppThemeMode.SYSTEM) {
        if (systemDark) AppThemeMode.MINIMAL_BLACK else AppThemeMode.GENTLE
    } else mode
    val colors = when (effective) {
        AppThemeMode.GENTLE -> GentleColors
        AppThemeMode.MINIMAL_WHITE -> MinimalWhiteColors
        else -> MinimalBlackColors
    }
    val statusColors = when (effective) {
        AppThemeMode.GENTLE -> OtdStatusColors(Color(0xFF6B9BE8), Color(0xFF6BBF9E), Color(0xFF9E948F), Color(0xFFD9727B), Color(0xFF56A896), Color(0xFFF2E2DC), 4.dp, true)
        AppThemeMode.MINIMAL_WHITE -> OtdStatusColors(Color(0xFF5B8DEF), Color(0xFF3E9C6F), Color(0xFF8E8E93), Color(0xFFD9534F), Color(0xFF2E9E8B), Color(0xFFE5E5EA), 0.dp, false)
        else -> OtdStatusColors(Color(0xFF7CA7FA), Color(0xFF6EE7B7), Color(0xFF9CA3AF), Color(0xFFF87171), Color(0xFF5EEAD4), Color(0xFF2C2C2E), 0.dp, false)
    }
    CompositionLocalProvider(LocalOtdStatusColors provides statusColors) {
        MaterialTheme(colorScheme = colors, shapes = if (effective == AppThemeMode.GENTLE) GentleShapes else MinimalShapes, typography = OtdTypography, content = content)
    }
}