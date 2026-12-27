package com.udyneos.airftp.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AirFtpLayout(
    val outerRadius: Dp = MotionTokens.OuterRadius,
    val innerRadius: Dp = MotionTokens.InnerRadius,
    val cardPadding: Dp = MotionTokens.CardPadding,
    val sectionGap: Dp = MotionTokens.SectionGap,
    val blurEnabled: Boolean = true,
    val themeStyle: String = "modern",
    val compact: Boolean = false
)

private val LocalAirFtpColors = staticCompositionLocalOf { LightAirFtpColors }
private val LocalAirFtpLayout = staticCompositionLocalOf { AirFtpLayout() }

object AirFtpTheme {
    val colors: AirFtpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAirFtpColors.current

    val layout: AirFtpLayout
        @Composable
        @ReadOnlyComposable
        get() = LocalAirFtpLayout.current
}

@Composable
fun AirFtpTheme(
    darkTheme: Boolean,
    themeStyle: String = "modern",
    compactLayout: Boolean = false,
    blurEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val fontFamily = remember { createAirFtpFontFamily(context) }
    val typography = remember(fontFamily) { createAirFtpTypography(fontFamily) }

    val dynamicScheme = if (themeStyle == "material_you" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val colors = when {
        dynamicScheme != null -> fromMaterialScheme(dynamicScheme, darkTheme)
        themeStyle == "liquid_glass" -> buildLiquidGlassColors(darkTheme, blurEnabled)
        darkTheme -> DarkAirFtpColors
        else -> LightAirFtpColors
    }

    val layout = when {
        themeStyle == "liquid_glass" && compactLayout -> AirFtpLayout(
            outerRadius = 22.dp, innerRadius = 14.dp, cardPadding = 12.dp, sectionGap = 10.dp,
            blurEnabled = blurEnabled, themeStyle = themeStyle, compact = true
        )
        themeStyle == "liquid_glass" -> AirFtpLayout(
            outerRadius = 24.dp, innerRadius = 16.dp, cardPadding = 16.dp, sectionGap = 16.dp,
            blurEnabled = blurEnabled, themeStyle = themeStyle, compact = false
        )
        compactLayout -> AirFtpLayout(
            outerRadius = 14.dp, innerRadius = 10.dp, cardPadding = 12.dp, sectionGap = 10.dp,
            blurEnabled = blurEnabled, themeStyle = themeStyle, compact = true
        )
        else -> AirFtpLayout(
            outerRadius = 20.dp, innerRadius = 14.dp, cardPadding = 16.dp, sectionGap = 16.dp,
            blurEnabled = blurEnabled, themeStyle = themeStyle, compact = false
        )
    }

    val shapes = Shapes(
        small = RoundedCornerShape(MotionTokens.CompactRadius),
        medium = RoundedCornerShape(layout.innerRadius),
        large = RoundedCornerShape(layout.outerRadius)
    )

    val materialScheme = dynamicScheme ?: if (darkTheme) {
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

    CompositionLocalProvider(
        LocalAirFtpColors provides colors,
        LocalAirFtpLayout provides layout
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
