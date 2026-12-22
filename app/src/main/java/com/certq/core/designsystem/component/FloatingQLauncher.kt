package com.certq.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CertQRoutes {
    const val HOME = "home"
    const val PATIENTS = "patients"
    const val PATIENT_REGISTRATION = "patients/edit"
    const val NEW_CERTIFICATE = "new_certificate"
    const val HISTORY = "history"
    const val INSTITUTES = "organization/institutes"
    const val DOCTORS = "doctors/list"
    const val DEPARTMENTS_BASE = "organization/departments"
    const val MORE = "more"
}

enum class GlobalNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(CertQRoutes.HOME, "Home", Icons.Rounded.Home),
    PATIENT(CertQRoutes.PATIENTS, "Patient", Icons.Rounded.People),
    NEW_CERTIFICATE(CertQRoutes.NEW_CERTIFICATE, "New Certificate", Icons.AutoMirrored.Rounded.NoteAdd),
    HISTORY(CertQRoutes.HISTORY, "Certificate History", Icons.Rounded.History),
    INSTITUTE(CertQRoutes.INSTITUTES, "Institute", Icons.Rounded.LocalHospital),
    DOCTOR(CertQRoutes.DOCTORS, "Doctor", Icons.Rounded.Badge),
    DEPARTMENT(CertQRoutes.DEPARTMENTS_BASE, "Department", Icons.Rounded.AccountTree),
    SETTINGS(CertQRoutes.MORE, "Settings", Icons.Rounded.Settings),
}

private val QElectricBlue = Color(0xFF38BDF8)
private val QElectricDeep = Color(0xFF0284C7)
private val QElectricHighlight = Color(0xFFBAE6FD)
private val QOverlayBackdrop = Color(6, 10, 16)

/**
 * Pure vector Q mark rendered on Canvas:
 * - Stable pure-white circular O ring (#FFFFFF)
 * - Independently styled electric-blue Q tail (#38BDF8) with lifecycle-aware gradient flow
 */
@Composable
fun FloatingQMark(
    expanded: Boolean,
    animateTail: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val tailFlowPhase = if (!animateTail) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "qTailFlow")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "qTailPhase",
        )
        phase
    }

    val pulseAlpha = if (!animateTail) {
        if (expanded) 0.34f else 0.20f
    } else {
        val transition = rememberInfiniteTransition(label = "qTailPulse")
        val alpha by transition.animateFloat(
            initialValue = if (expanded) 0.28f else 0.16f,
            targetValue = if (expanded) 0.44f else 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "qTailGlowAlpha",
        )
        alpha
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val ringRadius = w * 0.34f
        val ringCenter = Offset(w * 0.44f, h * 0.44f)
        val strokePx = (w * 0.145f).coerceAtLeast(4.dp.toPx())

        // Subtle outer contrast halo so the white O ring remains crisp on light & dark surfaces
        drawCircle(
            color = Color(0xFF0B1117).copy(alpha = 0.28f),
            radius = ringRadius,
            center = ringCenter,
            style = Stroke(width = strokePx + 2.5.dp.toPx()),
        )

        // 1. Stable, pure white circular O portion (never animated)
        drawCircle(
            color = Color.White,
            radius = ringRadius,
            center = ringCenter,
            style = Stroke(width = strokePx),
        )

        // 2. Prominent electric-blue Q tail integrated into the lower-right quadrant
        val tailStart = Offset(ringCenter.x + ringRadius * 0.38f, ringCenter.y + ringRadius * 0.38f)
        val tailCtrl = Offset(ringCenter.x + ringRadius * 0.86f, ringCenter.y + ringRadius * 0.88f)
        val tailEnd = Offset(w * 0.91f, h * 0.91f)
        val tailPath = Path().apply {
            moveTo(tailStart.x, tailStart.y)
            quadraticTo(tailCtrl.x, tailCtrl.y, tailEnd.x, tailEnd.y)
        }

        // Restrained cyan glow along the tail only
        drawPath(
            path = tailPath,
            color = QElectricBlue.copy(alpha = pulseAlpha),
            style = Stroke(
                width = strokePx * 2.05f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // Flowing electric-blue gradient along the tail
        val tailBrush = if (animateTail) {
            val sweepStart = Offset(
                tailStart.x + (tailEnd.x - tailStart.x) * (tailFlowPhase - 0.35f),
                tailStart.y + (tailEnd.y - tailStart.y) * (tailFlowPhase - 0.35f),
            )
            val sweepEnd = Offset(
                tailStart.x + (tailEnd.x - tailStart.x) * (tailFlowPhase + 0.35f),
                tailStart.y + (tailEnd.y - tailStart.y) * (tailFlowPhase + 0.35f),
            )
            Brush.linearGradient(
                colors = listOf(QElectricDeep, QElectricBlue, QElectricHighlight, QElectricBlue),
                start = sweepStart,
                end = sweepEnd,
            )
        } else {
            Brush.linearGradient(
                colors = listOf(QElectricBlue, QElectricDeep),
                start = tailStart,
                end = tailEnd,
            )
        }

        drawPath(
            path = tailPath,
            brush = tailBrush,
            style = Stroke(
                width = strokePx * 1.18f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // Moving electric light highlight along the tail
        if (animateTail) {
            val measure = PathMeasure().apply { setPath(tailPath, false) }
            val pos = measure.getPosition(measure.length * tailFlowPhase)
            if (pos != Offset.Unspecified) {
                drawCircle(
                    color = QElectricHighlight.copy(alpha = 0.90f),
                    radius = strokePx * 0.42f,
                    center = pos,
                )
            }
        }
    }
}

/**
 * Background-free right-edge Floating Q Launcher.
 * No circular background, no border, no card, no shadow container — the Q mark itself is the launcher.
 */
@Composable
fun FloatingQLauncher(
    expanded: Boolean,
    visible: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val reducedMotion = rememberReducedMotionEnabled()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val animateTail = visible && isResumed && !reducedMotion

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.93f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "qLauncherScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .displayCutoutPadding()
            .padding(end = 14.dp, bottom = 104.dp),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    },
                )
                .semantics {
                    contentDescription = if (expanded) "Close navigation" else "Open navigation"
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                },
            contentAlignment = Alignment.Center,
        ) {
            FloatingQMark(
                expanded = expanded,
                animateTail = animateTail,
                size = 46.dp,
            )
        }
    }
}

/**
 * Global vertical navigation overlay anchored near the right-edge Floating Q Launcher.
 */
@Composable
fun GlobalNavigationOverlay(
    visible: Boolean,
    currentRoute: String?,
    onDismiss: () -> Unit,
    onSelectDestination: (GlobalNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val backdropAlpha by animateFloatAsState(
        targetValue = if (visible) 0.62f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 200, easing = FastOutSlowInEasing),
        label = "globalNavBackdropAlpha",
    )

    if (!visible && backdropAlpha <= 0.01f) return

    Box(modifier = modifier.fillMaxSize()) {
        // Translucent Clinical Slate backdrop (outside tap dismisses)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(QOverlayBackdrop.copy(alpha = backdropAlpha))
                .then(
                    if (visible) {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss,
                            )
                            .semantics {
                                contentDescription = "Close navigation"
                            }
                    } else {
                        Modifier
                    },
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .imePadding()
                .displayCutoutPadding()
                .padding(end = 68.dp, bottom = 52.dp, start = 24.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            GlobalNavDestination.entries.forEachIndexed { index, destination ->
                val isSelected = isRouteSelected(currentRoute, destination)
                GlobalNavMenuItem(
                    destination = destination,
                    index = index,
                    totalCount = GlobalNavDestination.entries.size,
                    visible = visible,
                    selected = isSelected,
                    reducedMotion = reducedMotion,
                    onClick = { onSelectDestination(destination) },
                )
            }
        }
    }
}

@Composable
private fun GlobalNavMenuItem(
    destination: GlobalNavDestination,
    index: Int,
    totalCount: Int,
    visible: Boolean,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val itemAlpha = remember { Animatable(0f) }
    val itemOffsetX = remember { Animatable(if (reducedMotion) 0f else 28f) }

    LaunchedEffect(visible, reducedMotion) {
        if (visible) {
            if (reducedMotion) {
                itemAlpha.snapTo(1f)
                itemOffsetX.snapTo(0f)
            } else {
                // Reverse stagger from bottom (closest to Q) upward or top-down smoothly
                val staggerMs = ((totalCount - 1 - index) * 26L).coerceAtLeast(0L)
                delay(staggerMs)
                launch { itemAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing)) }
                launch { itemOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f)) }
            }
        } else {
            if (reducedMotion) {
                itemAlpha.snapTo(0f)
            } else {
                launch { itemAlpha.animateTo(0f, tween(130, easing = FastOutSlowInEasing)) }
                launch { itemOffsetX.animateTo(20f, tween(130, easing = FastOutSlowInEasing)) }
            }
        }
    }

    val textColor by animateColorAsState(
        targetValue = if (selected) QElectricBlue else CertQColors.DarkOnSurface,
        animationSpec = tween(150),
        label = "navItemTextColor",
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) QElectricBlue else CertQColors.DarkMutedText,
        animationSpec = tween(150),
        label = "navItemIconColor",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "navItemPressScale",
    )

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .graphicsLayer {
                alpha = itemAlpha.value
                translationX = itemOffsetX.value
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(QElectricBlue.copy(alpha = 0.14f))
                        .border(0.8.dp, QElectricBlue.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = QElectricBlue),
                role = Role.Tab,
                enabled = visible,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                contentDescription = destination.label
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = destination.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
        )
    }
}

private fun isRouteSelected(
    currentRoute: String?,
    destination: GlobalNavDestination,
): Boolean {
    if (currentRoute == null) return false
    return when (destination) {
        GlobalNavDestination.HOME -> currentRoute == CertQRoutes.HOME
        GlobalNavDestination.PATIENT -> currentRoute == CertQRoutes.PATIENTS || currentRoute.startsWith("patients/")
        GlobalNavDestination.NEW_CERTIFICATE -> currentRoute == CertQRoutes.NEW_CERTIFICATE || currentRoute.startsWith("certificates/draft")
        GlobalNavDestination.HISTORY -> currentRoute == CertQRoutes.HISTORY || currentRoute.startsWith("certificates/detail")
        GlobalNavDestination.INSTITUTE -> currentRoute == CertQRoutes.INSTITUTES || currentRoute.startsWith("organization/institute")
        GlobalNavDestination.DOCTOR -> currentRoute == CertQRoutes.DOCTORS || currentRoute.startsWith("doctors/")
        GlobalNavDestination.DEPARTMENT -> currentRoute.startsWith(CertQRoutes.DEPARTMENTS_BASE) || currentRoute.startsWith("organization/department")
        GlobalNavDestination.SETTINGS -> currentRoute == CertQRoutes.MORE
    }
}
