package com.udyneos.airftp.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

object MotionTokens {
    const val PressScale = 0.96f
    const val DampingRatio = 0.82f
    const val PulseDurationMs = 1100
    const val FastFadeMs = 140
    const val MediumFadeMs = 220

    val OuterRadius = 20.dp
    val InnerRadius = 14.dp
    val CompactRadius = 12.dp
    val GridUnit = 8.dp
    val ScreenPadding = 16.dp
    val CardPadding = 16.dp
    val SectionGap = 16.dp
    val ItemGap = 8.dp
    val BorderWidth = 1.dp

    fun <T> uiSpring() = spring<T>(
        dampingRatio = DampingRatio,
        stiffness = Spring.StiffnessMediumLow
    )

    fun offsetSpring() = spring<IntOffset>(
        dampingRatio = DampingRatio,
        stiffness = Spring.StiffnessMediumLow
    )

    fun floatSpring() = spring<Float>(
        dampingRatio = DampingRatio,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> fastTween() = tween<T>(durationMillis = FastFadeMs)
}

fun Modifier.pressScale(
    interactionSource: InteractionSource,
    targetScale: Float = MotionTokens.PressScale
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = MotionTokens.floatSpring(),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
