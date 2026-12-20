package com.certq.feature.onboarding

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.certq.R
import com.certq.core.designsystem.theme.CertQMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Screen-scoped Clinical Slate colour tokens for the Splash-to-Welcome Bento experience.
 * Intentionally isolated from the global [com.certq.core.designsystem.theme.CertQTheme].
 */
internal object ClinicalSlateTokens {
    val BaseCanvas = Color(0xFF0B1117)
    val ElevatedTile = Color(0xFF131C26)
    val HeroTile = Color(0xFF172330)
    val PrimaryBlue = Color(0xFF1976D2)
    val PrimaryBlueHighlight = Color(0xFF1E88E5)
    val ClinicalCyan = Color(0xFF38BDF8)
    val ClinicalTeal = Color(0xFF2DD4BF)
    val PrimaryText = Color(0xFFF1F5F9)
    val SecondaryText = Color(0xFF94A3B8)
    val MutedText = Color(0xFF64748B)
    val HairlineBorder = Color(0xFF283646)
    val HairlineHighlight = Color(0x14FFFFFF)
    val PressBorderHighlight = Color(0x4D38BDF8)
    val ButtonSubtleBorder = Color(0x2494B3CE) // rgba(148, 179, 206, 0.14)
    val HeartAccent = Color(0xFFF43F5E)
}

@Composable
internal fun rememberWelcomeAnimationsActive(reducedMotion: Boolean): Boolean {
    if (reducedMotion) return false
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    return lifecycleState.isAtLeast(Lifecycle.State.STARTED)
}

/**
 * Applies the Stage B staggered Bento entrance:
 * vertical offset 16dp -> 0dp, scale 0.98 -> 1.0, alpha 0 -> 1.
 * Under reduced motion, displays immediately with no stagger or spring motion.
 */
@Composable
internal fun Modifier.bentoStaggeredEntrance(
    visible: Boolean,
    delayMs: Long,
    reducedMotion: Boolean,
): Modifier {
    if (reducedMotion) return this
    val density = LocalDensity.current
    val startOffsetPx = with(density) { 16.dp.toPx() }
    val alphaAnim = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            if (delayMs > 0L) delay(delayMs)
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = CertQMotion.EaseOut),
                )
            }
            launch {
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    return this.graphicsLayer {
        val p = progressAnim.value
        alpha = alphaAnim.value
        translationY = (1f - p) * startOffsetPx
        val s = 0.98f + 0.02f * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Restrained container-level entrance (alpha 0->1, vertical translation 10dp->0dp, 250ms).
 * Avoids scaling or layout constraint changes so inputs remain immediately usable.
 */
@Composable
internal fun Modifier.clinicalCardEntrance(
    visible: Boolean,
    reducedMotion: Boolean,
    offsetDp: Dp = 10.dp,
    durationMs: Int = 250,
): Modifier {
    if (reducedMotion) return this
    val density = LocalDensity.current
    val startOffsetPx = with(density) { offsetDp.toPx() }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "clinical_card_entrance_alpha",
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else startOffsetPx,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "clinical_card_entrance_y",
    )
    return this.graphicsLayer {
        this.alpha = alpha
        this.translationY = translationY
    }
}

@Composable
internal fun ClinicalBentoSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color = ClinicalSlateTokens.ElevatedTile,
    cornerRadius: Dp = 18.dp,
    enableTactilePress: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enableTactilePress && isPressed) 0.988f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bento_tile_press_scale",
    )
    val borderColor = if (enableTactilePress && isPressed) {
        ClinicalSlateTokens.PressBorderHighlight
    } else {
        ClinicalSlateTokens.HairlineBorder
    }

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (enableTactilePress) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {},
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = backgroundColor,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Subtle top-edge highlight for tactile clinical glass depth
                    drawLine(
                        color = ClinicalSlateTokens.HairlineHighlight,
                        start = Offset(18.dp.toPx(), 0.5.dp.toPx()),
                        end = Offset(size.width - 18.dp.toPx(), 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
            content = content,
        )
    }
}

@Composable
internal fun WelcomeHeroBentoTile(
    appName: String,
    tagline: String,
    animateContinuously: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val glowAlpha: Float
    val glowScale: Float
    val statusDotAlpha: Float
    val statusDotScale: Float
    val ecgSweep: Float

    if (animateContinuously && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "welcome_hero_ambience")
        glowAlpha = infiniteTransition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.27f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hero_glow_alpha",
        ).value
        glowScale = infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hero_glow_scale",
        ).value
        statusDotAlpha = infiniteTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "status_dot_alpha",
        ).value
        statusDotScale = infiniteTransition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "status_dot_scale",
        ).value
        ecgSweep = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ecg_pulse_sweep",
        ).value
    } else {
        glowAlpha = 0.20f
        glowScale = 1f
        statusDotAlpha = 1f
        statusDotScale = 1f
        ecgSweep = 1f
    }

    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.HeroTile,
        cornerRadius = 20.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val glowCenter = Offset(size.width * 0.5f, 52.dp.toPx())
                    val radius = 128.dp.toPx() * glowScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ClinicalSlateTokens.ClinicalCyan.copy(alpha = glowAlpha),
                                ClinicalSlateTokens.PrimaryBlue.copy(alpha = glowAlpha * 0.45f),
                                Color.Transparent,
                            ),
                            center = glowCenter,
                            radius = radius,
                        ),
                        center = glowCenter,
                        radius = radius,
                    )
                }
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Status pill: 100% ON-DEVICE
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer {
                                    scaleX = statusDotScale
                                    scaleY = statusDotScale
                                    alpha = statusDotAlpha
                                }
                                .clip(CircleShape)
                                .background(ClinicalSlateTokens.ClinicalTeal),
                        )
                        Text(
                            text = "100% ON-DEVICE",
                            color = ClinicalSlateTokens.ClinicalTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }

                // Authoritative CertQ App Icon (unchanged asset, 64x64dp)
                Image(
                    painter = painterResource(id = R.drawable.certq_welcome_icon),
                    contentDescription = appName,
                    modifier = Modifier.size(64.dp),
                    contentScale = ContentScale.Fit,
                )

                Text(
                    text = appName,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )

                Text(
                    text = tagline,
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )

                // Restrained clinical ECG baseline complementing the brand icon
                RestrainedEcgPulseLine(
                    sweepProgress = ecgSweep,
                    animate = animateContinuously && !reducedMotion,
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun RestrainedEcgPulseLine(
    sweepProgress: Float,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.58f
        val path = Path().apply {
            moveTo(0f, midY)
            lineTo(w * 0.34f, midY)
            lineTo(w * 0.40f, midY - h * 0.14f)
            lineTo(w * 0.45f, midY + h * 0.18f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.55f, h * 0.88f)
            lineTo(w * 0.60f, midY - h * 0.10f)
            lineTo(w * 0.66f, midY)
            lineTo(w, midY)
        }

        // Subtle baseline
        drawPath(
            path = path,
            color = ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.22f),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        if (animate) {
            val pulseCenter = w * sweepProgress
            val pulseWidth = w * 0.28f
            val brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.78f),
                    ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.85f),
                    Color.Transparent,
                ),
                startX = pulseCenter - pulseWidth,
                endX = pulseCenter + pulseWidth,
            )
            drawPath(
                path = path,
                brush = brush,
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.cornerPathEffect(2.dp.toPx()),
                ),
            )
        }
    }
}

@Composable
internal fun PrivacyAssuranceBentoTile(
    modifier: Modifier = Modifier,
) {
    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.ElevatedTile,
        cornerRadius = 18.dp,
        enableTactilePress = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                            center = Offset(34.dp.toPx(), 34.dp.toPx()),
                            radius = 74.dp.toPx(),
                        ),
                        center = Offset(34.dp.toPx(), 34.dp.toPx()),
                        radius = 74.dp.toPx(),
                    )
                }
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.14f))
                    .border(
                        width = 1.dp,
                        color = ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Offline privacy assurance",
                    tint = ClinicalSlateTokens.ClinicalTeal,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Offline-First & Account-Free",
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "CertQ works 100% offline with local-only storage. No registration, no cloud account, no analytics, and no advertisements.",
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
internal fun MicroTrustBentoTile(
    icon: ImageVector,
    iconDescription: String,
    title: String,
    description: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    ClinicalBentoSurface(
        modifier = modifier,
        backgroundColor = ClinicalSlateTokens.ElevatedTile,
        cornerRadius = 16.dp,
        enableTactilePress = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconDescription,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                color = ClinicalSlateTokens.PrimaryText,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                color = ClinicalSlateTokens.SecondaryText,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

/**
 * Shared Clinical Slate primary action button used by Welcome ("Get Started") and
 * Institute Setup ("Save & Continue to Doctor").
 */
@Composable
internal fun ClinicalPrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = text,
    isSuccess: Boolean = false,
    hasError: Boolean = false,
    animateSheen: Boolean = false,
    showAmbientGlow: Boolean = true,
    emphasizeReady: Boolean = true,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val interactive = enabled && !isLoading
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && interactive && isPressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = 380f,
            )
        },
        label = "clinical_primary_cta_scale",
    )

    val sheenProgress = if (animateSheen && emphasizeReady && interactive && !isSuccess && !hasError && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "clinical_cta_sheen")
        infiniteTransition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "clinical_cta_sheen_offset",
        ).value
    } else {
        -1f
    }

    val shape = RoundedCornerShape(14.dp)
    val gradientAlpha = when {
        !enabled -> 0.45f
        !emphasizeReady && !isSuccess && !isLoading -> 0.72f
        else -> 1f
    }
    val buttonBrush = Brush.verticalGradient(
        colors = listOf(
            ClinicalSlateTokens.PrimaryBlue.copy(alpha = gradientAlpha),
            ClinicalSlateTokens.PrimaryBlueHighlight.copy(alpha = gradientAlpha),
        ),
    )

    val borderColor = if (isFocused && interactive) {
        ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.75f)
    } else {
        ClinicalSlateTokens.ButtonSubtleBorder
    }
    val borderWidth = if (isFocused && interactive) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (showAmbientGlow && emphasizeReady && interactive && !reducedMotion) {
                    val glowRadius = minOf(size.width * 0.48f, size.height * 0.85f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = glowRadius,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = glowRadius,
                    )
                }
            }
            .clip(shape)
            .background(buttonBrush)
            .border(borderWidth, borderColor, shape)
            .drawBehind {
                if (sheenProgress in 0f..1f) {
                    val x = size.width * sheenProgress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                            start = Offset(x - 64.dp.toPx(), 0f),
                            end = Offset(x + 64.dp.toPx(), size.height),
                        ),
                    )
                }
                // Restrained top-edge specular highlight
                drawLine(
                    color = Color.White.copy(alpha = if (enabled) 0.22f else 0.10f),
                    start = Offset(14.dp.toPx(), 0.5.dp.toPx()),
                    end = Offset(size.width - 14.dp.toPx(), 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .clickable(
                enabled = interactive,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (!reducedMotion) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    onClick()
                },
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = loadingText,
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                isSuccess -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ClinicalSlateTokens.ClinicalTeal,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> {
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun WelcomePrimaryCtaButton(
    text: String,
    onClick: () -> Unit,
    animateSheen: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    ClinicalPrimaryActionButton(
        text = text,
        onClick = onClick,
        reducedMotion = reducedMotion,
        modifier = modifier,
        animateSheen = animateSheen,
        showAmbientGlow = true,
        emphasizeReady = true,
    )
}

@Composable
internal fun WelcomeSecondaryRestoreButton(
    text: String,
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = 380f,
            )
        },
        label = "welcome_secondary_cta_scale",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(14.dp),
        color = ClinicalSlateTokens.ElevatedTile,
        border = BorderStroke(1.dp, ClinicalSlateTokens.HairlineBorder),
        onClick = onClick,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = null,
                tint = ClinicalSlateTokens.ClinicalCyan,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = ClinicalSlateTokens.PrimaryText,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun WelcomeExploreLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = ClinicalSlateTokens.ClinicalCyan,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun WelcomeAttributionFooter(
    fullAttributionSemanticText: String,
    animateHeartbeat: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val heartScale = if (animateHeartbeat && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "welcome_heart_pulse")
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "heart_scale",
        ).value
    } else {
        1.0f
    }

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = fullAttributionSemanticText
            }
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "by ",
            color = ClinicalSlateTokens.SecondaryText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = ClinicalSlateTokens.HeartAccent,
            modifier = Modifier
                .size(13.dp)
                .graphicsLayer {
                    scaleX = heartScale
                    scaleY = heartScale
                },
        )
        Text(
            text = " SuBZeRo",
            color = ClinicalSlateTokens.SecondaryText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
