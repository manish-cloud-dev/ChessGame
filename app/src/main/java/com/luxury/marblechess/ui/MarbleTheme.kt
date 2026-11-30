package com.luxury.marblechess.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MarbleColors {
    val ObsidianBg = Color(0xFF101013)
    val CardSurface = Color(0xFF1A1A20)
    val GoldAccent = Color(0xFFD4AF37)
    val GoldDim = Color(0xFF8C7324)

    // Carrara White Marble
    val CarraraLight = Color(0xFFF6F5F0)
    val CarraraMid = Color(0xFFE4E2DA)
    val CarraraVein = Color(0xFFB8B5AA)

    // Nero Marquina Black Marble
    val NeroDark = Color(0xFF1C1C21)
    val NeroDeep = Color(0xFF121216)
    val NeroVein = Color(0xFF42424C)

    // Highlights
    val MoveDot = Color(0xCC2E8B57)
    val CaptureRing = Color(0xDDE0533C)
    val LastMoveTint = Color(0x55D4AF37)
    val CheckPulse = Color(0xCCE53935)
    val HintGlow = Color(0xFF00E5FF)
}

private val LuxuryDarkScheme = darkColorScheme(
    primary = MarbleColors.GoldAccent,
    secondary = MarbleColors.CarraraMid,
    background = MarbleColors.ObsidianBg,
    surface = MarbleColors.CardSurface,
    onPrimary = MarbleColors.ObsidianBg,
    onBackground = MarbleColors.CarraraLight,
    onSurface = MarbleColors.CarraraLight
)

@Composable
fun MarbleChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LuxuryDarkScheme,
        content = content
    )
}
