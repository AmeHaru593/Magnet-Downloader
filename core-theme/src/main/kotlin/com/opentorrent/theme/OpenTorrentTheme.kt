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
    val cardElevation: Dp
)

val LocalOtdStatusColors = staticCompositionLocalOf {
    OtdStatusColors(Color(0xFF7CA7FA), Color(0xFF6EE7B7), Color(0xFF9CA3AF), Color(0xFFF87171), Color(0xFF5EEAD4), Color(0xFF2C2C2E), 0.dp)
}

private val GentleColors = lightColorScheme(
    primary = Color(0xFFF4A6B8), onPrimary = Color(0xFF4A3F3A),
    secondary = Color(0xFFC9B6E4), tertiary = Color(0xFFA8D5BA),
    background = Color(0xFFFFF8F3), onBackground = Color(0xFF4A3F3A),
    surface = Color(0xFFFFFCFA), onSurface = Color(0xFF4A3F3A),
    surfaceVariant = Color(0xFFF7ECE6), onSurfaceVariant = Color(0xFF7B6B63)
)

private val SakuraCreamColors = lightColorScheme(
    primary = Color(0xFFF78FA7), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFE8A0BF), tertiary = Color(0xFFFFC2D4),
    background = Color(0xFFFFF5F7), onBackground = Color(0xFF4A2E39),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF4A2E39),
    surfaceVariant = Color(0xFFFFE5EC), onSurfaceVariant = Color(0xFF8A6070)
)

private val LavenderMistColors = lightColorScheme(
    primary = Color(0xFFA98EE8), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFD4C2FC), tertiary = Color(0xFF9FD8CB),
    background = Color(0xFFF6F2FF), onBackground = Color(0xFF33294A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF33294A),
    surfaceVariant = Color(0xFFECE4FF), onSurfaceVariant = Color(0xFF6A5C8C)
)

private val MintSodaColors = lightColorScheme(
    primary = Color(0xFF5EC2A6), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF8AD2E0), tertiary = Color(0xFFB5E8D5),
    background = Color(0xFFF2FBF8), onBackground = Color(0xFF1F3E36),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1F3E36),
    surfaceVariant = Color(0xFFE0F4EE), onSurfaceVariant = Color(0xFF52786E)
)

private val PeachTeaColors = lightColorScheme(
    primary = Color(0xFFF49F7E), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFF7C5A8), tertiary = Color(0xFF9ECBB0),
    background = Color(0xFFFFF6EE), onBackground = Color(0xFF5A3D31),
    surface = Color(0xFFFFFCFA), onSurface = Color(0xFF5A3D31),
    surfaceVariant = Color(0xFFFCE8D8), onSurfaceVariant = Color(0xFF8B6B5C)
)

private val MinimalWhiteColors = lightColorScheme(
    primary = Color(0xFF1A1A1A), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF5B8DEF), background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1A1A), surface = Color(0xFFFAFAFA), onSurface = Color(0xFF1A1A1A)
)

private val MinimalBlackColors = darkColorScheme(
    primary = Color(0xFFF5F5F5), onPrimary = Color(0xFF0D0D0D),
    secondary = Color(0xFFA78BFA), tertiary = Color(0xFF6EE7B7),
    background = Color(0xFF0D0D0D), onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF1A1A1A), onSurface = Color(0xFFF5F5F5)
)

@Composable
fun OpenTorrentTheme(mode: AppThemeMode, content: @Composable () -> Unit) {
    val effective = if (mode == AppThemeMode.SYSTEM) {
        if (isSystemInDarkTheme()) AppThemeMode.MINIMAL_BLACK else AppThemeMode.GENTLE
    } else mode

    val colors = when (effective) {
        AppThemeMode.GENTLE -> GentleColors
        AppThemeMode.SAKURA_CREAM -> SakuraCreamColors
        AppThemeMode.LAVENDER_MIST -> LavenderMistColors
        AppThemeMode.MINT_SODA -> MintSodaColors
        AppThemeMode.PEACH_TEA -> PeachTeaColors
        AppThemeMode.MINIMAL_WHITE -> MinimalWhiteColors
        else -> MinimalBlackColors
    }

    val status = when (effective) {
        AppThemeMode.GENTLE -> OtdStatusColors(Color(0xFF6B9BE8), Color(0xFF6BBF9E), Color(0xFF9E948F), Color(0xFFD9727B), Color(0xFF56A896), Color(0xFFF2E2DC), 3.dp)
        AppThemeMode.SAKURA_CREAM -> OtdStatusColors(Color(0xFF7CA4F0), Color(0xFF68BFA0), Color(0xFFA08792), Color(0xFFE06C88), Color(0xFF5AA897), Color(0xFFFADAE3), 3.dp)
        AppThemeMode.LAVENDER_MIST -> OtdStatusColors(Color(0xFF7B8DF2), Color(0xFF6CC4A8), Color(0xFF8C82A6), Color(0xFFDC728A), Color(0xFF5BA8A0), Color(0xFFE3D8FA), 3.dp)
        AppThemeMode.MINT_SODA -> OtdStatusColors(Color(0xFF4F9BE0), Color(0xFF3CAE8E), Color(0xFF7B948D), Color(0xFFE07A7A), Color(0xFF2E9E8B), Color(0xFFD1EDE4), 2.dp)
        AppThemeMode.PEACH_TEA -> OtdStatusColors(Color(0xFF6E9BE0), Color(0xFF66B591), Color(0xFF9B8378), Color(0xFFDB6F6F), Color(0xFF5AA38B), Color(0xFFF5DEC9), 3.dp)
        AppThemeMode.MINIMAL_WHITE -> OtdStatusColors(Color(0xFF5B8DEF), Color(0xFF3E9C6F), Color(0xFF8E8E93), Color(0xFFD9534F), Color(0xFF2E9E8B), Color(0xFFE5E5EA), 0.dp)
        else -> OtdStatusColors(Color(0xFF7CA7FA), Color(0xFF6EE7B7), Color(0xFF9CA3AF), Color(0xFFF87171), Color(0xFF5EEAD4), Color(0xFF2C2C2E), 0.dp)
    }

    val isSoft = effective in listOf(
        AppThemeMode.GENTLE, AppThemeMode.SAKURA_CREAM,
        AppThemeMode.LAVENDER_MIST, AppThemeMode.MINT_SODA, AppThemeMode.PEACH_TEA
    )
    val shapes = if (isSoft) {
        Shapes(RoundedCornerShape(14.dp), RoundedCornerShape(18.dp), RoundedCornerShape(22.dp))
    } else {
        Shapes(RoundedCornerShape(8.dp), RoundedCornerShape(12.dp), RoundedCornerShape(14.dp))
    }

    CompositionLocalProvider(LocalOtdStatusColors provides status) {
        MaterialTheme(
            colorScheme = colors,
            shapes = shapes,
            typography = Typography(
                titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp)
            ),
            content = content
        )
    }
}
