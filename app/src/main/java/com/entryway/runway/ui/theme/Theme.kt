package com.entryway.runway.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val BgPaper = Color(0xFFFAF8F5)
    val CardBg = Color(0xFFFFFFFF)
    val MutedSurface = Color(0xFFF3EFE8)
    val BorderHairline = Color(0xFFEBE6DF)
    val InkPrimary = Color(0xFF1E1D1B)
    val InkSecondary = Color(0xFF6E6A63)
    val Terracotta = Color(0xFFC86D44)
    val AccentSoft = Color(0xFFFBF1EC)
    val DangerRed = Color(0xFFC94A38)
    val DangerSoft = Color(0xFFFFF4F2)
    val ToastBg = Color(0xFF1E1D1B)
    val CameraBg = Color(0xFF1C1B19)
}

private val LightColors = lightColorScheme(
    primary = AppColors.Terracotta,
    onPrimary = Color.White,
    background = AppColors.BgPaper,
    onBackground = AppColors.InkPrimary,
    surface = AppColors.CardBg,
    onSurface = AppColors.InkPrimary,
    surfaceVariant = AppColors.MutedSurface,
    onSurfaceVariant = AppColors.InkSecondary,
    outline = AppColors.BorderHairline,
    error = AppColors.DangerRed,
)

@Composable
fun EntrywayRunwayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
