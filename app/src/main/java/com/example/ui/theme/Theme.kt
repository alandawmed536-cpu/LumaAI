package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val LumaElectricBlue = Color(0xFF0066FF)
val LumaGold = Color(0xFFFACC15)
val LumaGoldLight = Color(0xFFFEF08A)
val LumaGreen = Color(0xFF4ADE80)
val LumaRed = Color(0xFFEF4444)
val LumaCyan = Color(0xFF38BDF8)
val LumaObsidian = Color(0xFF060A14)
val LumaPanelDark = Color(0xDD0B1120)
val LumaCardDark = Color(0xFF1E293B)
val LumaSlate = Color(0xFF94A3B8)
val LumaWhite = Color(0xFFF8FAFC)

val TekoFont = FontFamily(Font(R.font.teko, FontWeight.Bold))
val InterFont = FontFamily(Font(R.font.inter, FontWeight.Normal))
val JetBrainsMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Bold))

private val LumaColorScheme = darkColorScheme(
    primary = LumaGold,
    onPrimary = Color(0xFF0B1120),
    secondary = LumaElectricBlue,
    onSecondary = Color.White,
    tertiary = LumaCyan,
    background = Color(0xFF000000),
    onBackground = LumaWhite,
    surface = LumaPanelDark,
    onSurface = LumaWhite,
    surfaceVariant = LumaCardDark,
    onSurfaceVariant = LumaSlate,
    error = LumaRed,
    onError = Color.White,
    outline = Color(0x33FFFFFF)
)

val LumaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = TekoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 46.sp,
        letterSpacing = 3.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = TekoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 28.sp,
        letterSpacing = 1.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val LumaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun Luma8Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumaColorScheme,
        typography = LumaTypography,
        shapes = LumaShapes,
        content = content
    )
}
