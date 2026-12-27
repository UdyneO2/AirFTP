package com.udyneos.airftp.ui.theme

import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Loads the bundled clean sans typeface (SourceSans3 from assets/fonts) so the
 * app renders sharply offline with zero missing resource errors. Falls back to
 * platform SansSerif if asset loading fails.
 */
fun createAirFtpFontFamily(context: Context): FontFamily {
    return try {
        FontFamily(
            Font("fonts/SourceSans3-Regular.ttf", context.assets, weight = FontWeight.Normal),
            Font("fonts/SourceSans3-Semibold.ttf", context.assets, weight = FontWeight.Medium),
            Font("fonts/SourceSans3-Semibold.ttf", context.assets, weight = FontWeight.SemiBold),
            Font("fonts/SourceSans3-Semibold.ttf", context.assets, weight = FontWeight.Bold)
        )
    } catch (_: Throwable) {
        FontFamily.SansSerif
    }
}

fun createAirFtpTypography(baseFamily: FontFamily): Typography {
    return Typography(
        displaySmall = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.15).sp
        ),
        titleMedium = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        titleSmall = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodySmall = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = baseFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.3.sp,
            fontFeatureSettings = "tnum"
        )
    )
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun TextStyle.monoTabular(): TextStyle = copy(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)
