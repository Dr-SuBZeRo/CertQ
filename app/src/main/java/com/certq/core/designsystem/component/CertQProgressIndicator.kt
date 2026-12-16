package com.certq.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled

@Composable
fun CertQProgressIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    description: String = "Loading",
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val angle = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "certq_q_loader")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "q_rotation",
        )
        animated
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description },
    ) {
        val strokeWidth = this.size.minDimension * 0.14f
        val inset = strokeWidth / 2f
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)

        // Base Q ring
        drawArc(
            color = CertQColors.IceSurface,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Animated Aqua/Clinical Blue arc
        drawArc(
            color = CertQColors.AquaAccent,
            startAngle = angle - 90f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Signature Q tail at bottom-right
        drawLine(
            color = CertQColors.MidnightMedicalBlue,
            start = Offset(this.size.width * 0.62f, this.size.height * 0.62f),
            end = Offset(this.size.width * 0.90f, this.size.height * 0.90f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
