package com.certq.feature.onboarding

import androidx.compose.ui.geometry.Offset
import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.certq.core.designsystem.theme.CertQMotion
import com.certq.core.domain.model.DoctorCredentialCatalog
import com.certq.core.domain.model.IndianMedicalCouncilDirectory
import com.certq.core.domain.model.MedicalCouncilEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ClinicalErrorCoral = Color(0xFFF87171)

private data class OnboardingTrackStepMeta(
    val title: String,
    val icon: ImageVector,
    val defaultSubtitle: String? = null,
)

private val OnboardingTrackSteps = listOf(
    OnboardingTrackStepMeta("Institute Setup", Icons.Rounded.LocalHospital, "Create or select your clinic / hospital."),
    OnboardingTrackStepMeta("Doctor Registration", Icons.Rounded.Person, "Register your professional credentials and institute association."),
    OnboardingTrackStepMeta("Signature Configuration", Icons.Rounded.Edit, "Configure how your certificates will be signed."),
    OnboardingTrackStepMeta("Certificate Numbering", Icons.Rounded.Description, "Set up your institute's certificate numbering."),
    OnboardingTrackStepMeta("Security & Backup", Icons.Rounded.Shield, "Protect your data and configure backup."),
    OnboardingTrackStepMeta("Review & Finish", Icons.Rounded.CheckCircle, "Review your setup before opening CertQ."),
)

/**
 * Reusable 6-step segmented pill and node progress track using Clinical Slate tokens.
 * Welcome is intentionally excluded from the 6-step setup count.
 */
@Composable
internal fun ClinicalOnboardingStepProgress(
    currentStep: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    totalSteps: Int = 6,
    stepLabel: String = "",
    subtitle: String = "",
) {
    val safeStep = currentStep.coerceIn(1, totalSteps)
    val activeMeta = OnboardingTrackSteps.getOrNull(safeStep - 1)
    val resolvedStepTitle = activeMeta?.title ?: stepLabel
    val resolvedSubtitle = activeMeta?.defaultSubtitle ?: subtitle
    val stepSpring = remember {
        spring<Float>(
            dampingRatio = 0.74f,
            stiffness = 380f,
        )
    }
    var glowEntered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) glowEntered = true
    }
    val activeGlowAlpha by animateFloatAsState(
        targetValue = if (glowEntered) 0.24f else 0.08f,
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "active_step_glow_alpha",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Step $safeStep of $totalSteps, $resolvedStepTitle. $resolvedSubtitle"
            },
        shape = RoundedCornerShape(16.dp),
        color = ClinicalSlateTokens.ElevatedTile,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, ClinicalSlateTokens.ButtonSubtleBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        color = Color(0x0FFFFFFF),
                        start = Offset(16.dp.toPx(), 0.5.dp.toPx()),
                        end = Offset(size.width - 16.dp.toPx(), 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedContent(
                targetState = Triple(safeStep, resolvedStepTitle, resolvedSubtitle),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(durationMillis = 200, easing = CertQMotion.EaseOut)) +
                            slideInVertically(tween(durationMillis = 200, easing = CertQMotion.EaseOut)) { 6.dp.value.toInt() }) togetherWith
                            fadeOut(tween(durationMillis = 120, easing = CertQMotion.EaseOut))
                    }
                },
                label = "onboarding_step_context_header",
            ) { (stepNum, titleText, subText) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Step $stepNum of $totalSteps — $titleText",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (subText.isNotBlank()) {
                        Text(
                            text = subText,
                            color = ClinicalSlateTokens.SecondaryText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (step in 1..totalSteps) {
                    val isCompleted = step < safeStep
                    val isActive = step == safeStep

                    val nodeDescription = when {
                        isCompleted -> "Step $step completed"
                        isActive -> "Step $step active, $resolvedStepTitle"
                        else -> "Step $step upcoming"
                    }

                    if (isActive) {
                        val activeGradient = Brush.horizontalGradient(
                            colors = listOf(
                                ClinicalSlateTokens.ClinicalCyan,
                                ClinicalSlateTokens.ClinicalTeal,
                            ),
                        )
                        Row(
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .semantics { contentDescription = nodeDescription }
                                .drawBehind {
                                    if (!reducedMotion) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    ClinicalSlateTokens.ClinicalCyan.copy(alpha = activeGlowAlpha),
                                                    Color.Transparent,
                                                ),
                                                center = center,
                                                radius = size.maxDimension * 0.72f,
                                            ),
                                            center = center,
                                            radius = size.maxDimension * 0.72f,
                                        )
                                    }
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(activeGradient)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = step.toString(),
                                color = ClinicalSlateTokens.BaseCanvas,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = resolvedStepTitle,
                                color = ClinicalSlateTokens.BaseCanvas,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        val nodeColor by animateColorAsState(
                            targetValue = if (isCompleted) ClinicalSlateTokens.ClinicalTeal else ClinicalSlateTokens.BaseCanvas,
                            animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 180, easing = CertQMotion.EaseOut),
                            label = "step_node_fill_$step",
                        )
                        val nodeBorder by animateColorAsState(
                            targetValue = if (isCompleted) ClinicalSlateTokens.ClinicalTeal else Color(0x3894B3CE),
                            animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 180, easing = CertQMotion.EaseOut),
                            label = "step_node_border_$step",
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .semantics { contentDescription = nodeDescription }
                                .drawBehind {
                                    if (isCompleted && !reducedMotion) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.18f),
                                                    Color.Transparent,
                                                ),
                                                center = center,
                                                radius = size.maxDimension * 0.8f,
                                            ),
                                            center = center,
                                            radius = size.maxDimension * 0.8f,
                                        )
                                    }
                                }
                                .clip(CircleShape)
                                .background(nodeColor)
                                .border(1.dp, nodeBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                Text(
                                    text = step.toString(),
                                    color = ClinicalSlateTokens.SecondaryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    if (step < totalSteps) {
                        val connectorFill by animateFloatAsState(
                            targetValue = if (step < safeStep) 1f else 0f,
                            animationSpec = if (reducedMotion) tween(0) else stepSpring,
                            label = "step_connector_$step",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 3.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(Color(0x3894B3CE)),
                        ) {
                            if (connectorFill > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(connectorFill)
                                        .height(2.dp)
                                        .background(ClinicalSlateTokens.ClinicalCyan),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ClinicalBentoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    isValid: Boolean = false,
    errorMessage: String? = null,
    shakeTrigger: Int = 0,
    reducedMotion: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    singleLine: Boolean = true,
    supportingHint: String? = null,
    offlineSuggestions: List<String> = emptyList(),
) {
    var isFocused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0 && errorMessage != null && !reducedMotion) {
            val amplitude = with(density) { 6.dp.toPx() }
            val steps = listOf(-amplitude, amplitude, -amplitude * 0.6f, amplitude * 0.6f, 0f)
            for (target in steps) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 48),
                )
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val filteredSuggestions = remember(value, offlineSuggestions, isFocused) {
        if (!isFocused || offlineSuggestions.isEmpty()) {
            emptyList()
        } else {
            val q = value.trim()
            offlineSuggestions
                .filter { s ->
                    s.isNotBlank() &&
                        !s.equals(q, ignoreCase = true) &&
                        (q.isEmpty() || s.contains(q, ignoreCase = true))
                }
                .distinctBy { it.lowercase() }
                .take(4)
        }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> ClinicalErrorCoral
            isFocused -> ClinicalSlateTokens.ClinicalCyan
            isValid -> ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.60f)
            else -> ClinicalSlateTokens.HairlineBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "bento_field_border",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset.value },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = if (isRequired) "$label *" else label,
                    fontSize = 13.sp,
                )
            },
            singleLine = singleLine,
            isError = errorMessage != null,
            trailingIcon = {
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorMessage != null) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Invalid $label",
                            tint = ClinicalErrorCoral,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isValid,
                            enter = if (reducedMotion) {
                                fadeIn(tween(0))
                            } else {
                                fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                                    scaleIn(tween(durationMillis = 150, easing = FastOutSlowInEasing), initialScale = 0.8f)
                            },
                            exit = if (reducedMotion) {
                                fadeOut(tween(0))
                            } else {
                                fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "$label valid",
                                tint = ClinicalSlateTokens.ClinicalTeal,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction?.invoke() },
                onDone = { onImeAction?.invoke() },
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ClinicalSlateTokens.PrimaryText,
                unfocusedTextColor = ClinicalSlateTokens.PrimaryText,
                focusedContainerColor = ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.72f),
                unfocusedContainerColor = ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.45f),
                focusedBorderColor = borderColor,
                unfocusedBorderColor = borderColor,
                errorBorderColor = ClinicalErrorCoral,
                focusedLabelColor = ClinicalSlateTokens.ClinicalCyan,
                unfocusedLabelColor = ClinicalSlateTokens.SecondaryText,
                errorLabelColor = ClinicalErrorCoral,
                cursorColor = ClinicalSlateTokens.ClinicalCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        coroutineScope.launch {
                            delay(120)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                },
        )

        if (filteredSuggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filteredSuggestions.forEach { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ClinicalSlateTokens.HeroTile,
                        border = BorderStroke(1.dp, ClinicalSlateTokens.HairlineBorder),
                        onClick = { onValueChange(suggestion) },
                    ) {
                        Text(
                            text = suggestion,
                            color = ClinicalSlateTokens.ClinicalCyan,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = ClinicalErrorCoral,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = errorMessage,
                    color = ClinicalErrorCoral,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        } else if (!supportingHint.isNullOrBlank()) {
            Text(
                text = supportingHint,
                color = ClinicalSlateTokens.SecondaryText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
internal fun AdditionalInstituteDetailsAccordion(
    expanded: Boolean,
    onToggle: () -> Unit,
    hfrId: String,
    onHfrIdChange: (String) -> Unit,
    ceaNumber: String,
    onCeaNumberChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    website: String,
    onWebsiteChange: (String) -> Unit,
    websiteError: String?,
    shakeTrigger: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.80f, stiffness = 380f)
        },
        label = "accordion_chevron_rotation",
    )

    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.ElevatedTile,
        cornerRadius = 18.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Additional Institute Details",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Optional registration and contact information",
                        color = ClinicalSlateTokens.SecondaryText,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse additional details" else "Expand additional details",
                    tint = ClinicalSlateTokens.ClinicalCyan,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) {
                    fadeIn(tween(0))
                } else {
                    expandVertically(
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                    ) + fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(0))
                } else {
                    shrinkVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    ) + fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing))
                },
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    val fontScale = LocalDensity.current.fontScale
                    val useTwoCols = maxWidth >= 340.dp && fontScale <= 1.3f

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (useTwoCols) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ClinicalBentoTextField(
                                    value = hfrId,
                                    onValueChange = onHfrIdChange,
                                    label = "ABDM HFR ID",
                                    reducedMotion = reducedMotion,
                                    capitalization = KeyboardCapitalization.Characters,
                                    modifier = Modifier.weight(1f),
                                )
                                ClinicalBentoTextField(
                                    value = ceaNumber,
                                    onValueChange = onCeaNumberChange,
                                    label = "CEA Reg. No.",
                                    reducedMotion = reducedMotion,
                                    capitalization = KeyboardCapitalization.Characters,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ClinicalBentoTextField(
                                    value = email,
                                    onValueChange = onEmailChange,
                                    label = "Email",
                                    isValid = email.isNotBlank() && emailError == null,
                                    errorMessage = emailError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    keyboardType = KeyboardType.Email,
                                    capitalization = KeyboardCapitalization.None,
                                    modifier = Modifier.weight(1f),
                                )
                                ClinicalBentoTextField(
                                    value = website,
                                    onValueChange = onWebsiteChange,
                                    label = "Website",
                                    isValid = website.isNotBlank() && websiteError == null,
                                    errorMessage = websiteError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    keyboardType = KeyboardType.Uri,
                                    capitalization = KeyboardCapitalization.None,
                                    imeAction = ImeAction.Done,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            ClinicalBentoTextField(
                                value = hfrId,
                                onValueChange = onHfrIdChange,
                                label = "ABDM HFR ID (Optional)",
                                reducedMotion = reducedMotion,
                                capitalization = KeyboardCapitalization.Characters,
                            )
                            ClinicalBentoTextField(
                                value = ceaNumber,
                                onValueChange = onCeaNumberChange,
                                label = "CEA Registration Number (Optional)",
                                reducedMotion = reducedMotion,
                                capitalization = KeyboardCapitalization.Characters,
                            )
                            ClinicalBentoTextField(
                                value = email,
                                onValueChange = onEmailChange,
                                label = "Email (Optional)",
                                isValid = email.isNotBlank() && emailError == null,
                                errorMessage = emailError,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                keyboardType = KeyboardType.Email,
                                capitalization = KeyboardCapitalization.None,
                            )
                            ClinicalBentoTextField(
                                value = website,
                                onValueChange = onWebsiteChange,
                                label = "Website (Optional)",
                                isValid = website.isNotBlank() && websiteError == null,
                                errorMessage = websiteError,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                keyboardType = KeyboardType.Uri,
                                capitalization = KeyboardCapitalization.None,
                                imeAction = ImeAction.Done,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InstituteSaveActionDock(
    allRequiredValid: Boolean,
    isSaving: Boolean,
    saveSucceeded: Boolean,
    saveError: String?,
    animateContinuously: Boolean,
    reducedMotion: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ClinicalSaveActionDock(
        buttonText = "Save & Continue to Doctor",
        loadingText = "Saving Institute...",
        allRequiredValid = allRequiredValid,
        isSaving = isSaving,
        saveSucceeded = saveSucceeded,
        saveError = saveError,
        animateContinuously = animateContinuously,
        reducedMotion = reducedMotion,
        onSaveClick = onSaveClick,
        modifier = modifier,
    )
}

@Composable
internal fun ClinicalSaveActionDock(
    buttonText: String,
    loadingText: String,
    allRequiredValid: Boolean,
    isSaving: Boolean,
    saveSucceeded: Boolean,
    saveError: String?,
    animateContinuously: Boolean,
    reducedMotion: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasError = !saveError.isNullOrBlank()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClinicalSlateTokens.BaseCanvas)
            .drawBehind {
                drawLine(
                    color = ClinicalSlateTokens.ButtonSubtleBorder,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasError) {
            ClinicalBentoErrorBanner(message = saveError!!)
        }

        ClinicalPrimaryActionButton(
            text = buttonText,
            onClick = onSaveClick,
            reducedMotion = reducedMotion,
            enabled = !isSaving,
            isLoading = isSaving,
            loadingText = loadingText,
            isSuccess = saveSucceeded,
            hasError = hasError,
            animateSheen = animateContinuously && allRequiredValid && !hasError,
            showAmbientGlow = true,
            emphasizeReady = allRequiredValid,
        )
    }
}

@Composable
internal fun ClinicalBentoErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ClinicalErrorCoral.copy(alpha = 0.14f))
            .border(1.dp, ClinicalErrorCoral.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = "Error",
            tint = ClinicalErrorCoral,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = message,
            color = ClinicalSlateTokens.PrimaryText,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
internal fun MedicalCouncilAutocompleteField(
    councilName: String,
    councilId: String?,
    onCouncilTextChange: (String) -> Unit,
    onSelectDirectoryEntry: (MedicalCouncilEntry) -> Unit,
    onSelectCustomAuthority: () -> Unit,
    onBrowseDirectory: () -> Unit,
    errorMessage: String?,
    shakeTrigger: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    var suggestionsDismissed by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0 && errorMessage != null && !reducedMotion) {
            val amplitude = with(density) { 6.dp.toPx() }
            val steps = listOf(-amplitude, amplitude, -amplitude * 0.6f, amplitude * 0.6f, 0f)
            for (target in steps) {
                shakeOffset.animateTo(targetValue = target, animationSpec = tween(durationMillis = 48))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val isCustomSelected = councilId == IndianMedicalCouncilDirectory.CUSTOM_ID
    val normalizedQuery = remember(councilName) {
        councilName.trim().replace(Regex("\\s+"), " ")
    }
    val matchingEntries = remember(normalizedQuery, isFocused, isCustomSelected, suggestionsDismissed) {
        if (!isFocused || isCustomSelected || suggestionsDismissed) {
            emptyList()
        } else {
            val base = if (normalizedQuery.isEmpty()) {
                IndianMedicalCouncilDirectory.entries
            } else {
                IndianMedicalCouncilDirectory.entries.filter { entry ->
                    val normName = entry.officialName.replace(Regex("\\s+"), " ")
                    val normState = entry.stateOrUt.replace(Regex("\\s+"), " ")
                    val normCat = entry.category.label.replace(Regex("\\s+"), " ")
                    normName.contains(normalizedQuery, ignoreCase = true) ||
                        normState.contains(normalizedQuery, ignoreCase = true) ||
                        normCat.contains(normalizedQuery, ignoreCase = true)
                }
            }
            base.filterNot { it.officialName.equals(normalizedQuery, ignoreCase = true) }.take(5)
        }
    }

    val isValid = councilName.trim().isNotEmpty()
    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> ClinicalErrorCoral
            isFocused -> ClinicalSlateTokens.ClinicalCyan
            isValid -> ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.60f)
            else -> ClinicalSlateTokens.HairlineBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "council_field_border",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset.value },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedTextField(
            value = councilName,
            onValueChange = {
                suggestionsDismissed = false
                onCouncilTextChange(it)
            },
            label = {
                Text(
                    text = if (isCustomSelected) "Custom Registration Authority *" else "Medical Council / Authority *",
                    fontSize = 13.sp,
                )
            },
            singleLine = true,
            isError = errorMessage != null,
            trailingIcon = {
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorMessage != null) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Invalid Medical Council",
                            tint = ClinicalErrorCoral,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isValid,
                            enter = if (reducedMotion) {
                                fadeIn(tween(0))
                            } else {
                                fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                                    scaleIn(tween(durationMillis = 150, easing = FastOutSlowInEasing), initialScale = 0.8f)
                            },
                            exit = if (reducedMotion) {
                                fadeOut(tween(0))
                            } else {
                                fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Medical Council valid",
                                tint = ClinicalSlateTokens.ClinicalTeal,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ClinicalSlateTokens.PrimaryText,
                unfocusedTextColor = ClinicalSlateTokens.PrimaryText,
                focusedContainerColor = ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.72f),
                unfocusedContainerColor = ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.45f),
                focusedBorderColor = borderColor,
                unfocusedBorderColor = borderColor,
                errorBorderColor = ClinicalErrorCoral,
                focusedLabelColor = ClinicalSlateTokens.ClinicalCyan,
                unfocusedLabelColor = ClinicalSlateTokens.SecondaryText,
                errorLabelColor = ClinicalErrorCoral,
                cursorColor = ClinicalSlateTokens.ClinicalCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        suggestionsDismissed = false
                        coroutineScope.launch {
                            delay(120)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                },
        )

        if (matchingEntries.isNotEmpty() || (isFocused && !isCustomSelected && !suggestionsDismissed)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ClinicalSlateTokens.HeroTile)
                    .border(1.dp, ClinicalSlateTokens.HairlineBorder, RoundedCornerShape(12.dp)),
            ) {
                matchingEntries.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                suggestionsDismissed = true
                                onSelectDirectoryEntry(entry)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = entry.officialName,
                            color = ClinicalSlateTokens.PrimaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "${entry.stateOrUt} · ${entry.category.label}",
                            color = ClinicalSlateTokens.SecondaryText,
                            fontSize = 11.5.sp,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            suggestionsDismissed = true
                            onSelectCustomAuthority()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Other / Custom Authority",
                        color = ClinicalSlateTokens.ClinicalCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Enter manually",
                        color = ClinicalSlateTokens.SecondaryText,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isCustomSelected) {
                    "Custom authority preserved as entered (offline)."
                } else {
                    "Offline NMC/EMRB/NMR/State directory. CertQ does not verify registration."
                },
                color = ClinicalSlateTokens.SecondaryText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ClinicalSlateTokens.HeroTile,
                border = BorderStroke(1.dp, ClinicalSlateTokens.HairlineBorder),
                onClick = onBrowseDirectory,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .heightIn(min = 36.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = ClinicalSlateTokens.ClinicalCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Browse All",
                        color = ClinicalSlateTokens.ClinicalCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (errorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = ClinicalErrorCoral,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = errorMessage,
                    color = ClinicalErrorCoral,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RegistrationDatePickerField(
    isoDateValue: String,
    onDateSelected: (String) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedDate = remember(isoDateValue) {
        runCatching {
            if (isoDateValue.isBlank()) null else LocalDate.parse(isoDateValue.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
    }
    val displayText = remember(isoDateValue, parsedDate) {
        when {
            parsedDate != null -> parsedDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
            isoDateValue.isNotBlank() -> isoDateValue
            else -> ""
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (displayText.isNotEmpty()) {
            ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.60f)
        } else {
            ClinicalSlateTokens.HairlineBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "reg_date_border",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.45f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { showDatePicker = true }
            .semantics {
                contentDescription = if (displayText.isNotEmpty()) {
                    "Registration Date, $displayText, tap to change"
                } else {
                    "Registration Date, optional, tap to select date"
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Registration Date (Optional)",
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 11.5.sp,
                )
                Text(
                    text = displayText.ifEmpty { "Select registration date" },
                    color = if (displayText.isNotEmpty()) ClinicalSlateTokens.PrimaryText else ClinicalSlateTokens.MutedText,
                    fontSize = 14.5.sp,
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "Open registration date picker",
                tint = ClinicalSlateTokens.ClinicalCyan,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(parsedDate) {
            parsedDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(20.dp),
            colors = DatePickerDefaults.colors(
                containerColor = ClinicalSlateTokens.ElevatedTile,
            ),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDateSelected(picked.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Confirm", color = ClinicalSlateTokens.ClinicalCyan)
                }
            },
            dismissButton = {
                Row {
                    if (isoDateValue.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onDateSelected("")
                                showDatePicker = false
                            },
                        ) {
                            Text("Clear", color = ClinicalSlateTokens.SecondaryText)
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel", color = ClinicalSlateTokens.SecondaryText)
                    }
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = ClinicalSlateTokens.ElevatedTile,
                    titleContentColor = ClinicalSlateTokens.SecondaryText,
                    headlineContentColor = ClinicalSlateTokens.PrimaryText,
                    weekdayContentColor = ClinicalSlateTokens.SecondaryText,
                    subheadContentColor = ClinicalSlateTokens.SecondaryText,
                    yearContentColor = ClinicalSlateTokens.PrimaryText,
                    currentYearContentColor = ClinicalSlateTokens.ClinicalCyan,
                    selectedYearContentColor = ClinicalSlateTokens.BaseCanvas,
                    selectedYearContainerColor = ClinicalSlateTokens.ClinicalCyan,
                    dayContentColor = ClinicalSlateTokens.PrimaryText,
                    disabledDayContentColor = ClinicalSlateTokens.MutedText,
                    selectedDayContentColor = ClinicalSlateTokens.BaseCanvas,
                    selectedDayContainerColor = ClinicalSlateTokens.ClinicalCyan,
                    todayContentColor = ClinicalSlateTokens.ClinicalTeal,
                    todayDateBorderColor = ClinicalSlateTokens.ClinicalTeal,
                ),
            )
        }
    }
}

@Composable
internal fun ClinicalSetupTopBar(
    stepIndex: Int,
    title: String,
    subtitle: String,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClinicalSlateTokens.BaseCanvas)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ClinicalSlateTokens.PrimaryText,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = subtitle,
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        ClinicalOnboardingStepProgress(
            currentStep = stepIndex,
            reducedMotion = reducedMotion,
            totalSteps = 6,
            stepLabel = title,
            subtitle = subtitle,
        )
    }
}

@Composable
internal fun ClinicalBentoSelectionTile(
    title: String,
    badgeLabel: String,
    badgeActive: Boolean,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.72f, stiffness = 380f)
        },
        label = "bento_selection_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) ClinicalSlateTokens.HeroTile else ClinicalSlateTokens.ElevatedTile,
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "bento_selection_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) ClinicalSlateTokens.ClinicalCyan else ClinicalSlateTokens.ButtonSubtleBorder,
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "bento_selection_border",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "$title, $badgeLabel, ${if (selected) "selected" else "not selected"}"
            },
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        onClick = onClick,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (selected && !reducedMotion) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.5f),
                                radius = size.maxDimension * 0.45f,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.5f),
                            radius = size.maxDimension * 0.45f,
                        )
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = ClinicalSlateTokens.ClinicalCyan,
                    unselectedColor = ClinicalSlateTokens.SecondaryText,
                ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (badgeActive) {
                        ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.14f)
                    } else {
                        ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (badgeActive) ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.35f) else ClinicalSlateTokens.HairlineBorder,
                    ),
                ) {
                    Text(
                        text = badgeLabel,
                        color = if (badgeActive) ClinicalSlateTokens.ClinicalTeal else ClinicalSlateTokens.SecondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = ClinicalSlateTokens.ClinicalTeal,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun ClinicalBentoToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = ClinicalSlateTokens.PrimaryText,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ClinicalSlateTokens.BaseCanvas,
                checkedTrackColor = ClinicalSlateTokens.ClinicalCyan,
                uncheckedThumbColor = ClinicalSlateTokens.SecondaryText,
                uncheckedTrackColor = ClinicalSlateTokens.BaseCanvas,
                uncheckedBorderColor = ClinicalSlateTokens.HairlineBorder,
            ),
        )
    }
}

@Composable
internal fun ClinicalBentoNoticeTile(
    title: String,
    body: String,
    icon: ImageVector,
    accentColor: Color = ClinicalSlateTokens.ClinicalCyan,
    modifier: Modifier = Modifier,
) {
    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.HeroTile,
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = body,
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

@Composable
internal fun DepartmentAssignmentSelector(
    assignDepartment: Boolean,
    onAssignDepartmentChange: (Boolean) -> Unit,
    departmentName: String,
    onDepartmentNameChange: (String) -> Unit,
    existingDepartmentNames: List<String>,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Department Assignment (Optional)",
            color = ClinicalSlateTokens.PrimaryText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DepartmentModeChip(
                label = "No Department (General / Solo)",
                selected = !assignDepartment,
                onClick = { onAssignDepartmentChange(false) },
                modifier = Modifier.weight(1f),
            )
            DepartmentModeChip(
                label = "Assign Department",
                selected = assignDepartment,
                onClick = { onAssignDepartmentChange(true) },
                modifier = Modifier.weight(1f),
            )
        }

        if (assignDepartment) {
            val query = departmentName.trim()
            val matchingExisting = remember(query, existingDepartmentNames) {
                existingDepartmentNames
                    .filter { it.isNotBlank() && (query.isEmpty() || it.contains(query, ignoreCase = true)) }
                    .distinctBy { it.lowercase() }
                    .take(4)
            }
            val matchingCurated = remember(query, existingDepartmentNames) {
                val existingLower = existingDepartmentNames.map { it.lowercase() }.toSet()
                DoctorCredentialCatalog.commonDepartments
                    .filter { dept ->
                        dept.lowercase() !in existingLower &&
                            (query.isEmpty() || dept.contains(query, ignoreCase = true)) &&
                            !dept.equals(query, ignoreCase = true)
                    }
                    .take(5)
            }

            ClinicalBentoTextField(
                value = departmentName,
                onValueChange = onDepartmentNameChange,
                label = "Department Name",
                isValid = departmentName.trim().isNotEmpty(),
                reducedMotion = reducedMotion,
                supportingHint = "Leave blank or choose No Department for General / Solo practice.",
            )

            if (matchingExisting.isNotEmpty()) {
                Text(
                    text = "Existing in Institute",
                    color = ClinicalSlateTokens.ClinicalTeal,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    matchingExisting.forEach { dept ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.4f)),
                            onClick = { onDepartmentNameChange(dept) },
                        ) {
                            Text(
                                text = dept,
                                color = ClinicalSlateTokens.ClinicalTeal,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (matchingCurated.isNotEmpty()) {
                Text(
                    text = "Suggested Departments (Offline)",
                    color = ClinicalSlateTokens.SecondaryText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    matchingCurated.forEach { dept ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ClinicalSlateTokens.HeroTile,
                            border = BorderStroke(1.dp, ClinicalSlateTokens.HairlineBorder),
                            onClick = { onDepartmentNameChange(dept) },
                        ) {
                            Text(
                                text = dept,
                                color = ClinicalSlateTokens.ClinicalCyan,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DepartmentModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ClinicalSlateTokens.HeroTile else ClinicalSlateTokens.BaseCanvas.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) ClinicalSlateTokens.ClinicalCyan else ClinicalSlateTokens.HairlineBorder,
        ),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = if (selected) ClinicalSlateTokens.ClinicalCyan else ClinicalSlateTokens.SecondaryText,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun AdditionalDoctorDetailsAccordion(
    expanded: Boolean,
    onToggle: () -> Unit,
    specialization: String,
    onSpecializationChange: (String) -> Unit,
    hprId: String,
    onHprIdChange: (String) -> Unit,
    registrationDate: String,
    onRegistrationDateChange: (String) -> Unit,
    contact: String,
    onContactChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    assignDepartment: Boolean,
    onAssignDepartmentChange: (Boolean) -> Unit,
    departmentName: String,
    onDepartmentNameChange: (String) -> Unit,
    existingDepartmentNames: List<String>,
    shakeTrigger: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.80f, stiffness = 380f)
        },
        label = "doctor_accordion_chevron_rotation",
    )

    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.ElevatedTile,
        cornerRadius = 18.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Optional Details",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Additional practitioner information",
                        color = ClinicalSlateTokens.SecondaryText,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse optional details" else "Expand optional details",
                    tint = ClinicalSlateTokens.ClinicalCyan,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) {
                    fadeIn(tween(0))
                } else {
                    expandVertically(
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                    ) + fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(0))
                } else {
                    shrinkVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    ) + fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing))
                },
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    val fontScale = LocalDensity.current.fontScale
                    val useTwoCols = maxWidth >= 340.dp && fontScale <= 1.3f

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ClinicalBentoTextField(
                            value = specialization,
                            onValueChange = onSpecializationChange,
                            label = "Specialization (Optional)",
                            reducedMotion = reducedMotion,
                            offlineSuggestions = DoctorCredentialCatalog.commonSpecialties,
                            supportingHint = "Optional offline suggestions; enter any specialty or subspecialty.",
                        )

                        if (useTwoCols) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ClinicalBentoTextField(
                                    value = hprId,
                                    onValueChange = onHprIdChange,
                                    label = "ABDM HPR ID (Optional)",
                                    reducedMotion = reducedMotion,
                                    capitalization = KeyboardCapitalization.Characters,
                                    modifier = Modifier.weight(1f),
                                )
                                RegistrationDatePickerField(
                                    isoDateValue = registrationDate,
                                    onDateSelected = onRegistrationDateChange,
                                    reducedMotion = reducedMotion,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ClinicalBentoTextField(
                                    value = contact,
                                    onValueChange = onContactChange,
                                    label = "Contact Number (Optional)",
                                    reducedMotion = reducedMotion,
                                    keyboardType = KeyboardType.Phone,
                                    modifier = Modifier.weight(1f),
                                )
                                ClinicalBentoTextField(
                                    value = email,
                                    onValueChange = onEmailChange,
                                    label = "Email (Optional)",
                                    isValid = email.isNotBlank() && emailError == null,
                                    errorMessage = emailError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    keyboardType = KeyboardType.Email,
                                    capitalization = KeyboardCapitalization.None,
                                    imeAction = ImeAction.Done,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            ClinicalBentoTextField(
                                value = hprId,
                                onValueChange = onHprIdChange,
                                label = "ABDM HPR ID (Optional)",
                                reducedMotion = reducedMotion,
                                capitalization = KeyboardCapitalization.Characters,
                            )
                            RegistrationDatePickerField(
                                isoDateValue = registrationDate,
                                onDateSelected = onRegistrationDateChange,
                                reducedMotion = reducedMotion,
                            )
                            ClinicalBentoTextField(
                                value = contact,
                                onValueChange = onContactChange,
                                label = "Contact Number (Optional)",
                                reducedMotion = reducedMotion,
                                keyboardType = KeyboardType.Phone,
                            )
                            ClinicalBentoTextField(
                                value = email,
                                onValueChange = onEmailChange,
                                label = "Email (Optional)",
                                isValid = email.isNotBlank() && emailError == null,
                                errorMessage = emailError,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                keyboardType = KeyboardType.Email,
                                capitalization = KeyboardCapitalization.None,
                                imeAction = ImeAction.Done,
                            )
                        }

                        DepartmentAssignmentSelector(
                            assignDepartment = assignDepartment,
                            onAssignDepartmentChange = onAssignDepartmentChange,
                            departmentName = departmentName,
                            onDepartmentNameChange = onDepartmentNameChange,
                            existingDepartmentNames = existingDepartmentNames,
                            reducedMotion = reducedMotion,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ClinicalSlateSystemBarsEffect(enabled: Boolean = true) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        val previousLightNavBars = controller?.isAppearanceLightNavigationBars
        if (controller != null && enabled) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                if (previousLightStatusBars != null) controller.isAppearanceLightStatusBars = previousLightStatusBars
                if (previousLightNavBars != null) controller.isAppearanceLightNavigationBars = previousLightNavBars
            }
        }
    }
}
