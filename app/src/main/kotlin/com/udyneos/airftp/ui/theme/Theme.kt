package com.udyneos.airftp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalAirFtpColors = staticCompositionLocalOf { LightAirFtpColors }

object AirFtpTheme {
    val colors: AirFtpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAirFtpColors.current
}

private val AirFtpShapes = Shapes(
    small = RoundedCornerShape(MotionTokens.CompactRadius),
    medium = RoundedCornerShape(MotionTokens.InnerRadius),
    large = RoundedCornerShape(MotionTokens.OuterRadius)
)

@Composable
fun AirFtpTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = if (darkTheme) DarkAirFtpColors else LightAirFtpColors
    val fontFamily = remember { createAirFtpFontFamily(context) }
    val typography = remember(fontFamily) { createAirFtpTypography(fontFamily) }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft,
            onPrimaryContainer = colors.primary,
            secondary = colors.success,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.border,
            error = colors.danger,
            errorContainer = colors.dangerSoft
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft,
            onPrimaryContainer = colors.primary,
            secondary = colors.success,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.border,
            error = colors.danger,
            errorContainer = colors.dangerSoft
        )
    }

    CompositionLocalProvider(LocalAirFtpColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = AirFtpShapes,
            content = content
        )
    }
}
