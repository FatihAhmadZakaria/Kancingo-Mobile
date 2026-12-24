package com.kancingo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val KancingoLightColorScheme = lightColorScheme(
    primary = KancingoColors.ForestGreen,
    onPrimary = KancingoColors.WarmWhite,
    primaryContainer = KancingoColors.SoftMint,
    onPrimaryContainer = KancingoColors.DashboardTextPrimary,
    secondary = KancingoColors.EarthBrown,
    onSecondary = KancingoColors.WarmWhite,
    secondaryContainer = KancingoColors.SageGreenSurface,
    onSecondaryContainer = KancingoColors.SageGreenText,
    tertiary = KancingoColors.SageGreen,
    onTertiary = KancingoColors.DashboardTextPrimary,
    background = KancingoColors.WarmWhite,
    onBackground = KancingoColors.DashboardTextPrimary,
    surface = KancingoColors.SurfaceWhite,
    onSurface = KancingoColors.DashboardTextPrimary,
    surfaceVariant = KancingoColors.SoftMint,
    onSurfaceVariant = KancingoColors.DashboardTextSecondary,
    outline = KancingoColors.BorderWarm,
    outlineVariant = KancingoColors.DashboardCardBorder,
    error = KancingoColors.ErrorTerracotta,
    onError = KancingoColors.WarmWhite,
    errorContainer = KancingoColors.ErrorSurface,
    onErrorContainer = KancingoColors.ErrorTerracotta,
)

@Composable
fun KancingoTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KancingoLightColorScheme,
        typography = KancingoTypography,
        content = content,
    )
}
