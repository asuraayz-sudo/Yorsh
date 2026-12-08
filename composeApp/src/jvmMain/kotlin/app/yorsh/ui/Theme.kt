package app.yorsh.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.yorsh.resources.Res
import app.yorsh.resources.inter
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font

object YorshColors {
    val Black = Color(0xFF000000)
    val Bg = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF232325)
    val SurfaceSoft = Color(0xFF2C2C2E)
    val Card = Color(0xFF1D1D1F)
    val Stroke = Color(0x0DFFFFFF)
    val StrokeStrong = Color(0x1AFFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9B9BA1)
    val TextTertiary = Color(0xFF6C6C72)
    val Green = Color(0xFF30D158)
    val Red = Color(0xFFFF453A)
    val Orange = Color(0xFFFF9F0A)
    val Blue = Color(0xFF0A84FF)
    val Purple = Color(0xFF7D5CFF)
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun yorshTypography(): Typography {
    val family = FontFamily(
        Font(Res.font.inter, FontWeight.Normal),
        Font(Res.font.inter, FontWeight.Medium),
        Font(Res.font.inter, FontWeight.SemiBold),
        Font(Res.font.inter, FontWeight.Bold),
        Font(Res.font.inter, FontWeight.ExtraBold),
        Font(Res.font.inter, FontWeight.Black)
    )
    return Typography(
        displayLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-1.6).sp),
        displayMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 37.sp, letterSpacing = (-1.2).sp),
        headlineLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.9).sp),
        headlineMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.6).sp),
        titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = (-0.35).sp),
        titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.15).sp),
        bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.1.sp),
        labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.6.sp)
    )
}

private val scheme = darkColorScheme(
    primary = YorshColors.TextPrimary,
    onPrimary = YorshColors.Bg,
    secondary = YorshColors.TextSecondary,
    onSecondary = YorshColors.Bg,
    tertiary = YorshColors.TextPrimary,
    background = YorshColors.Bg,
    onBackground = YorshColors.TextPrimary,
    surface = YorshColors.Surface,
    onSurface = YorshColors.TextPrimary,
    surfaceVariant = YorshColors.SurfaceElevated,
    onSurfaceVariant = YorshColors.TextSecondary,
    outline = YorshColors.StrokeStrong,
    error = YorshColors.Red,
    onError = YorshColors.TextPrimary
)

@Composable
fun YorshTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = yorshTypography(),
        content = content
    )
}
