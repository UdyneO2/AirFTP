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
    val compactRadius: Dp = MotionTokens.CompactRadius,
    val buttonRadius: Dp = MotionTokens.InnerRadius,
    val borderWidth: Dp = MotionTokens.BorderWidth,
    val cardPadding: Dp = MotionTokens.CardPadding,
    val sectionGap: Dp = MotionTokens.SectionGap,
    val iconBadgeStyle: String = "none", // none | soft_squircle | ios_solid | circle_tint
    val iconBadgeRadius: Dp = 8.dp,
    val iconSize: Dp = 20.dp,
    val navIndicatorVisible: Boolean = true,
    val blurEnabled: Boolean = true,
    val themeStyle: String = "modern",
    val themeLabel: String = "Modern",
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

fun themeDisplayName(themeStyle: String): String = when (themeStyle) {
    "material_you" -> "Material You"
    "liquid_glass" -> "Liquid Glass"
    "oneui" -> "One UI"
    "ios" -> "iOS"
    "xiaomi" -> "Xiaomi"
    else -> "Modern"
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
        themeStyle == "oneui" -> buildOneUiColors(darkTheme)
        themeStyle == "ios" -> buildIosColors(darkTheme, blurEnabled)
        themeStyle == "xiaomi" -> buildXiaomiColors(darkTheme)
        darkTheme -> DarkAirFtpColors
        else -> LightAirFtpColors
    }

    val pad = if (compactLayout) 12.dp else 16.dp
    val gap = if (compactLayout) 10.dp else 16.dp
    val label = themeDisplayName(themeStyle)

    val layout = when (themeStyle) {
        "oneui" -> AirFtpLayout(
            outerRadius = if (compactLayout) 22.dp else 26.dp,
            innerRadius = if (compactLayout) 16.dp else 18.dp,
            compactRadius = 14.dp,
            buttonRadius = 26.dp,
            borderWidth = 0.5.dp,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "soft_squircle",
            iconBadgeRadius = 11.dp,
            iconSize = 18.dp,
            navIndicatorVisible = true,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
        "ios" -> AirFtpLayout(
            outerRadius = if (compactLayout) 12.dp else 14.dp,
            innerRadius = 10.dp,
            compactRadius = 8.dp,
            buttonRadius = 12.dp,
            borderWidth = 0.5.dp,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "ios_solid",
            iconBadgeRadius = 7.dp,
            iconSize = 17.dp,
            navIndicatorVisible = false,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
        "xiaomi" -> AirFtpLayout(
            outerRadius = if (compactLayout) 18.dp else 22.dp,
            innerRadius = 14.dp,
            compactRadius = 12.dp,
            buttonRadius = 18.dp,
            borderWidth = 0.75.dp,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "circle_tint",
            iconBadgeRadius = 999.dp,
            iconSize = 18.dp,
            navIndicatorVisible = true,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
        "liquid_glass" -> AirFtpLayout(
            outerRadius = if (compactLayout) 22.dp else 24.dp,
            innerRadius = if (compactLayout) 14.dp else 16.dp,
            compactRadius = 12.dp,
            buttonRadius = 16.dp,
            borderWidth = 0.9.dp,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "soft_squircle",
            iconBadgeRadius = 10.dp,
            iconSize = 18.dp,
            navIndicatorVisible = true,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
        "material_you" -> AirFtpLayout(
            outerRadius = if (compactLayout) 18.dp else 24.dp,
            innerRadius = if (compactLayout) 12.dp else 16.dp,
            compactRadius = 12.dp,
            buttonRadius = 24.dp,
            borderWidth = 0.75.dp,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "soft_squircle",
            iconBadgeRadius = 12.dp,
            iconSize = 18.dp,
            navIndicatorVisible = true,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
        else -> AirFtpLayout(
            outerRadius = if (compactLayout) 14.dp else 20.dp,
            innerRadius = if (compactLayout) 10.dp else 14.dp,
            compactRadius = 10.dp,
            buttonRadius = if (compactLayout) 10.dp else 14.dp,
            borderWidth = MotionTokens.BorderWidth,
            cardPadding = pad,
            sectionGap = gap,
            iconBadgeStyle = "none",
            iconBadgeRadius = 8.dp,
            iconSize = 20.dp,
            navIndicatorVisible = true,
            blurEnabled = blurEnabled,
            themeStyle = themeStyle,
            themeLabel = label,
            compact = compactLayout
        )
    }

    val shapes = Shapes(
        small = RoundedCornerShape(layout.compactRadius),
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
