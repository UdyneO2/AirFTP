package com.udyneos.airftp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AirFtpColors(
    val isDark: Boolean,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color
)

val LightAirFtpColors = AirFtpColors(
    isDark = false,
    primary = Color(0xFF0E7490),
    primarySoft = Color(0xFFE0F2FE),
    onPrimary = Color(0xFFFFFFFF),
    success = Color(0xFF15803D),
    successSoft = Color(0xFFDCFCE7),
    warning = Color(0xFFB45309),
    warningSoft = Color(0xFFFEF3C7),
    danger = Color(0xFFB91C1C),
    dangerSoft = Color(0xFFFEE2E2),
    background = Color(0xFFF6F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEEF2F6),
    border = Color(0xFFE2E8F0),
    borderStrong = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textTertiary = Color(0xFF64748B)
)

val DarkAirFtpColors = AirFtpColors(
    isDark = true,
    primary = Color(0xFF38BDF8),
    primarySoft = Color(0xFF0C2A3E),
    onPrimary = Color(0xFF061621),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF0F2E1E),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF33260A),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF3A1619),
    background = Color(0xFF0D1117),
    surface = Color(0xFF161B22),
    surfaceElevated = Color(0xFF1C232D),
    surfaceSubtle = Color(0xFF11161D),
    border = Color(0xFF26303D),
    borderStrong = Color(0xFF364354),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textTertiary = Color(0xFF64748B)
)

fun buildLiquidGlassColors(dark: Boolean, blurEnabled: Boolean): AirFtpColors {
    val alpha = if (blurEnabled) {
        if (dark) 0.72f else 0.78f
    } else 1f
    val subtleAlpha = if (blurEnabled) {
        if (dark) 0.56f else 0.65f
    } else 1f

    return if (dark) {
        DarkAirFtpColors.copy(
            primary = Color(0xFF60A5FA),
            primarySoft = Color(0x3360A5FA),
            onPrimary = Color(0xFF07111F),
            background = Color(0xFF070B14),
            surface = Color(0xFF121A2A).copy(alpha = alpha),
            surfaceElevated = Color(0xFF1B273D).copy(alpha = alpha),
            surfaceSubtle = Color(0xFF0E1524).copy(alpha = subtleAlpha),
            border = Color(0x30FFFFFF),
            borderStrong = Color(0x4DFFFFFF)
        )
    } else {
        LightAirFtpColors.copy(
            primary = Color(0xFF0284C7),
            primarySoft = Color(0x1F0284C7),
            onPrimary = Color(0xFFFFFFFF),
            background = Color(0xFFEAF2F9),
            surface = Color(0xFFFFFFFF).copy(alpha = alpha),
            surfaceElevated = Color(0xFFFFFFFF).copy(alpha = (alpha + 0.1f).coerceAtMost(1f)),
            surfaceSubtle = Color(0xFFF1F7FC).copy(alpha = subtleAlpha),
            border = Color(0xB3FFFFFF),
            borderStrong = Color(0xFFCBD5E1)
        )
    }
}

fun fromMaterialScheme(scheme: ColorScheme, dark: Boolean): AirFtpColors {
    val base = if (dark) DarkAirFtpColors else LightAirFtpColors
    return base.copy(
        primary = scheme.primary,
        primarySoft = scheme.primaryContainer,
        onPrimary = scheme.onPrimary,
        background = scheme.background,
        surface = scheme.surfaceContainerLow,
        surfaceElevated = scheme.surfaceContainer,
        surfaceSubtle = scheme.surfaceContainerHigh,
        border = scheme.outlineVariant,
        borderStrong = scheme.outline,
        textPrimary = scheme.onSurface,
        textSecondary = scheme.onSurfaceVariant,
        textTertiary = scheme.onSurfaceVariant.copy(alpha = 0.72f)
    )
}
