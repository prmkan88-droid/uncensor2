package com.example.portableai.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PortableColors(
    val isDark: Boolean,
    val bg: Color,
    val bgSidebar: Color,
    val bgPanel: Color,
    val bgInput: Color,
    val bgMsgAi: Color,
    val bgHover: Color,
    val border: Color,
    val borderFaint: Color,
    val text: Color,
    val textM: Color,
    val textD: Color
)

private val DarkPortableColors = PortableColors(
    isDark = true,
    bg = AppColors.DarkBg,
    bgSidebar = AppColors.DarkBgSidebar,
    bgPanel = AppColors.DarkBgPanel,
    bgInput = AppColors.DarkBgInput,
    bgMsgAi = AppColors.DarkBgMsgAi,
    bgHover = AppColors.DarkBgHover,
    border = AppColors.DarkBorder,
    borderFaint = AppColors.DarkBorderFaint,
    text = AppColors.DarkText,
    textM = AppColors.DarkTextM,
    textD = AppColors.DarkTextD
)

private val LightPortableColors = PortableColors(
    isDark = false,
    bg = AppColors.LightBg,
    bgSidebar = AppColors.LightBgSidebar,
    bgPanel = AppColors.LightBgPanel,
    bgInput = AppColors.LightBgInput,
    bgMsgAi = AppColors.LightBgMsgAi,
    bgHover = AppColors.LightBgHover,
    border = AppColors.LightBorder,
    borderFaint = AppColors.LightBorderFaint,
    text = AppColors.LightText,
    textM = AppColors.LightTextM,
    textD = AppColors.LightTextD
)

val LocalPortableColors = staticCompositionLocalOf { DarkPortableColors }

private val DarkColorScheme = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    secondary = AppColors.AccentHi,
    background = AppColors.DarkBg,
    onBackground = AppColors.DarkText,
    surface = AppColors.DarkBgPanel,
    onSurface = AppColors.DarkText,
    surfaceVariant = AppColors.DarkBgInput,
    onSurfaceVariant = AppColors.DarkTextM,
    outline = AppColors.DarkBorder,
    outlineVariant = AppColors.DarkBorderFaint,
    error = AppColors.Red,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    secondary = AppColors.AccentDim,
    background = AppColors.LightBg,
    onBackground = AppColors.LightText,
    surface = AppColors.LightBgPanel,
    onSurface = AppColors.LightText,
    surfaceVariant = AppColors.LightBgInput,
    onSurfaceVariant = AppColors.LightTextM,
    outline = AppColors.LightBorder,
    outlineVariant = AppColors.LightBorderFaint,
    error = AppColors.Red,
    onError = Color.White
)

private val PortableShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PortableAiTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPortableColors else LightPortableColors
    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalPortableColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = PortableAiTypography,
            shapes = PortableShapes,
            content = content
        )
    }
}

val MaterialTheme.portableColors: PortableColors
    @Composable get() = LocalPortableColors.current
