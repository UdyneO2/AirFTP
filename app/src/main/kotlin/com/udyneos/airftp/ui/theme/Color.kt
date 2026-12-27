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

fun buildOneUiColors(dark: Boolean): AirFtpColors {
    return if (dark) {
        AirFtpColors(
            isDark = true,
            primary = Color(0xFF3E91FF),
            primarySoft = Color(0xFF122640),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF2DC97B),
            successSoft = Color(0xFF0E291C),
            warning = Color(0xFFFFB020),
            warningSoft = Color(0xFF33250B),
            danger = Color(0xFFFF5C5C),
            dangerSoft = Color(0xFF361414),
            background = Color(0xFF000000),
            surface = Color(0xFF171717),
            surfaceElevated = Color(0xFF222222),
            surfaceSubtle = Color(0xFF1F1F1F),
            border = Color(0xFF262626),
            borderStrong = Color(0xFF3A3A3A),
            textPrimary = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFA0A0A0),
            textTertiary = Color(0xFF707070)
        )
    } else {
        AirFtpColors(
            isDark = false,
            primary = Color(0xFF0381FE),
            primarySoft = Color(0xFFE5F1FF),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF0FA958),
            successSoft = Color(0xFFE3F7EC),
            warning = Color(0xFFE68A00),
            warningSoft = Color(0xFFFFF3DC),
            danger = Color(0xFFD93025),
            dangerSoft = Color(0xFFFCE8E6),
            background = Color(0xFFF2F2F2),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFEBEBEB),
            border = Color(0xFFE3E3E3),
            borderStrong = Color(0xFFCCCCCC),
            textPrimary = Color(0xFF121212),
            textSecondary = Color(0xFF5C5C5C),
            textTertiary = Color(0xFF8C8C8C)
        )
    }
}

fun buildIosColors(dark: Boolean, blurEnabled: Boolean): AirFtpColors {
    val alpha = if (blurEnabled) {
        if (dark) 0.88f else 0.92f
    } else 1f
    return if (dark) {
        AirFtpColors(
            isDark = true,
            primary = Color(0xFF0A84FF),
            primarySoft = Color(0xFF132A46),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF30D158),
            successSoft = Color(0xFF102B17),
            warning = Color(0xFFFF9F0A),
            warningSoft = Color(0xFF332106),
            danger = Color(0xFFFF453A),
            dangerSoft = Color(0xFF361210),
            background = Color(0xFF000000),
            surface = Color(0xFF1C1C1E).copy(alpha = alpha),
            surfaceElevated = Color(0xFF2C2C2E).copy(alpha = alpha),
            surfaceSubtle = Color(0xFF2C2C2E),
            border = Color(0xFF38383A),
            borderStrong = Color(0xFF48484A),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFAEAEB2),
            textTertiary = Color(0xFF8E8E93)
        )
    } else {
        AirFtpColors(
            isDark = false,
            primary = Color(0xFF007AFF),
            primarySoft = Color(0xFFE6F1FF),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF34C759),
            successSoft = Color(0xFFE6F9EB),
            warning = Color(0xFFFF9500),
            warningSoft = Color(0xFFFFF4E5),
            danger = Color(0xFFFF3B30),
            dangerSoft = Color(0xFFFFECEA),
            background = Color(0xFFF2F2F7),
            surface = Color(0xFFFFFFFF).copy(alpha = alpha),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFE5E5EA),
            border = Color(0xFFD1D1D6),
            borderStrong = Color(0xFFC6C6C8),
            textPrimary = Color(0xFF000000),
            textSecondary = Color(0xFF6C6C70),
            textTertiary = Color(0xFF8E8E93)
        )
    }
}

fun buildXiaomiColors(dark: Boolean): AirFtpColors {
    return if (dark) {
        AirFtpColors(
            isDark = true,
            primary = Color(0xFFFF7E26),
            primarySoft = Color(0xFF331B0A),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF26C990),
            successSoft = Color(0xFF0D2B20),
            warning = Color(0xFFFFAD26),
            warningSoft = Color(0xFF33230A),
            danger = Color(0xFFFF5C5C),
            dangerSoft = Color(0xFF361414),
            background = Color(0xFF0A0A0A),
            surface = Color(0xFF191919),
            surfaceElevated = Color(0xFF242424),
            surfaceSubtle = Color(0xFF222222),
            border = Color(0xFF2C2C2C),
            borderStrong = Color(0xFF3D3D3D),
            textPrimary = Color(0xFFF5F5F5),
            textSecondary = Color(0xFFA3A3A3),
            textTertiary = Color(0xFF737373)
        )
    } else {
        AirFtpColors(
            isDark = false,
            primary = Color(0xFFFF6900),
            primarySoft = Color(0xFFFFEFE5),
            onPrimary = Color(0xFFFFFFFF),
            success = Color(0xFF00B578),
            successSoft = Color(0xFFE3F7F0),
            warning = Color(0xFFFF9900),
            warningSoft = Color(0xFFFFF4E0),
            danger = Color(0xFFF53F3F),
            dangerSoft = Color(0xFFFEECEC),
            background = Color(0xFFF5F5F5),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFEDEDED),
            border = Color(0xFFEAEAEA),
            borderStrong = Color(0xFFD4D4D4),
            textPrimary = Color(0xFF1A1A1A),
            textSecondary = Color(0xFF666666),
            textTertiary = Color(0xFF999999)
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
