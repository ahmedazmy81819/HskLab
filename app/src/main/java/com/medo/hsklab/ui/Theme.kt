package com.medo.hsklab.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The HskLab palette, same hex values as the original res/values/colors.xml. */
object AppColors {
    val bg = Color(0xFF0E1117)
    val bgBottom = Color(0xFF101724)
    val surface = Color(0xFF161B24)
    val surfaceHigh = Color(0xFF1E2532)
    val border = Color(0xFF2A3342)
    val textPrimary = Color(0xFFF5F7FA)
    val textSecondary = Color(0xFF98A2B3)
    val accent = Color(0xFF4C8DFF)
    val blueSoft = Color(0xFF16253D)
    val blueText = Color(0xFF93BAFF)
    val amber = Color(0xFFF5A524)
    val amberSoft = Color(0xFF2E2412)
    val amberText = Color(0xFFF5C46B)
    val success = Color(0xFF15803D) // white label passes AA (5.0:1)
    val successSoft = Color(0xFF12301F)
    val successText = Color(0xFF6EE7A0)
    val danger = Color(0xFFDC2626) // white label passes AA (4.8:1)
    val dangerSoft = Color(0xFF3A1518)
    val dangerText = Color(0xFFFCA5A5)
    val badgeBlueBorder = Color(0xFF2A4A7A)
    val badgeAmberBorder = Color(0xFF6B4A12)
    val successBorder = Color(0xFF1E5B37)
    val dangerBorder = Color(0xFF6B2A2A)
}

private val HskColorScheme = darkColorScheme(
    primary = AppColors.accent,
    onPrimary = Color.White,
    primaryContainer = AppColors.blueSoft,
    onPrimaryContainer = AppColors.blueText,
    secondary = AppColors.amber,
    onSecondary = Color.Black,
    background = AppColors.bg,
    onBackground = AppColors.textPrimary,
    surface = AppColors.surface,
    onSurface = AppColors.textPrimary,
    surfaceVariant = AppColors.surfaceHigh,
    onSurfaceVariant = AppColors.textSecondary,
    outline = AppColors.border,
    error = AppColors.danger,
    onError = Color.White,
)

@Composable
fun HskTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HskColorScheme, content = content)
}
