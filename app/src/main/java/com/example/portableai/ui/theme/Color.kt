package com.example.portableai.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Design tokens ported 1:1 from Flutter lib/theme/app_colors.dart.
 */
object AppColors {
    val Accent = Color(0xFF6366F1)
    val AccentDim = Color(0xFF4F46E5)
    val AccentHi = Color(0xFF818CF8)
    val AccentPurple = Color(0xFF8B5CF6)

    val Green = Color(0xFF3FB950)
    val Red = Color(0xFFF85149)
    val Orange = Color(0xFFE3B341)

    // Dark theme tokens
    val DarkBg = Color(0xFF0D1117)
    val DarkBgSidebar = Color(0xFF0D1117)
    val DarkBgPanel = Color(0xFF161B22)
    val DarkBgInput = Color(0xFF1C2128)
    val DarkBgMsgAi = Color(0xFF161B22)
    val DarkBgHover = Color(0xFF1C2128)
    val DarkBorder = Color(0xFF30363D)
    val DarkBorderFaint = Color(0xFF21262D)
    val DarkText = Color(0xFFE6EDF3)
    val DarkTextM = Color(0xFF8B949E)
    val DarkTextD = Color(0xFF484F58)

    // Light theme tokens
    val LightBg = Color(0xFFFFFFFF)
    val LightBgSidebar = Color(0xFFF7F7F8)
    val LightBgPanel = Color(0xFFF7F7F8)
    val LightBgInput = Color(0xFFFFFFFF)
    val LightBgMsgAi = Color(0xFFF7F7F8)
    val LightBgHover = Color(0xFFE5E7EB)
    val LightBorder = Color(0xFFE5E7EB)
    val LightBorderFaint = Color(0xFFF3F4F6)
    val LightText = Color(0xFF0F172A)
    val LightTextM = Color(0xFF475569)
    val LightTextD = Color(0xFF94A3B8)

    // Model label colours
    val Uncensored = Color(0xFFEF4444)
    val Standard = Color(0xFF06B6D4)
    val Custom = Color(0xFF22C55E)

    // Code block dark surface
    val CodeBlockBg = Color(0xFF1E1E2E)

    val AccentGradient = Brush.linearGradient(
        colors = listOf(Accent, AccentPurple)
    )
}
