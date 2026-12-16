package com.certq.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

object CertQMotion {
    const val DurationMs = 240
    const val PressScale = 0.96f
    val EaseOut = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)

    fun <T> easeOutTween() = tween<T>(
        durationMillis = DurationMs,
        easing = EaseOut,
    )

    fun <T> elasticNavSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

fun Modifier.certQPressScale(pressed: Boolean): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) CertQMotion.PressScale else 1f,
        animationSpec = CertQMotion.easeOutTween(),
        label = "certq_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
