package com.certq.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ClinicalErrorCoral = Color(0xFFF87171)

private data class OnboardingTrackStepMeta(
    val title: String,
    val icon: ImageVector,
    val defaultSubtitle: String? = null,
)

private val OnboardingTrackSteps = listOf(
    OnboardingTrackStepMeta("Institute Setup", Icons.Rounded.LocalHospital, "Create your clinic / hospital"),
    OnboardingTrackStepMeta("Doctor Profile", Icons.Rounded.Person),
    OnboardingTrackStepMeta("Doctor–Institute Association", Icons.Rounded.Badge),
    OnboardingTrackStepMeta("Digital Signature", Icons.Rounded.Edit),
    OnboardingTrackStepMeta("Certificate Numbering", Icons.Rounded.Description),
    OnboardingTrackStepMeta("Security Configuration", Icons.Rounded.Shield),
    OnboardingTrackStepMeta("Review & Complete", Icons.Rounded.CheckCircle),
)

/**
 * Reusable 7-step segmented onboarding progress track using Clinical Slate tokens.
 * Supports forward/backward navigation and displays the active step, completed checkmarks,
 * and subdued future steps.
 */
@Composable
internal fun ClinicalOnboardingStepProgress(
    currentStep: Int,
    totalSteps: Int = 7,
    stepLabel: String,
    subtitle: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val safeStep = currentStep.coerceIn(1, totalSteps)
    val activeMeta = OnboardingTrackSteps.getOrNull(safeStep - 1)
    val resolvedStepTitle = activeMeta?.title ?: stepLabel
    val resolvedSubtitle = if (safeStep == 1) {
        activeMeta?.defaultSubtitle ?: subtitle
    } else {
        subtitle
    }
    val stepSpring = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 380f,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Step $safeStep of $totalSteps, $resolvedStepTitle, $resolvedSubtitle"
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedContent(
            targetState = Triple(safeStep, resolvedStepTitle, resolvedSubtitle),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(200)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically { -it / 3 })
                }
            },
            label = "onboarding_step_context_header",
        ) { (stepNum, titleText, subText) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Step $stepNum of $totalSteps — $titleText",
                    color = ClinicalSlateTokens.ClinicalCyan,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (subText.isNotBlank()) {
                    Text(
                        text = subText,
                        color = ClinicalSlateTokens.SecondaryText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 8.dp),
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
                val stepMeta = OnboardingTrackSteps.getOrNull(step - 1)

                val pillWidth by animateDpAsState(
                    targetValue = if (isActive) 44.dp else 28.dp,
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.72f, stiffness = 380f)
                    },
                    label = "step_pill_width_$step",
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isActive -> ClinicalSlateTokens.ClinicalCyan
                        isCompleted -> ClinicalSlateTokens.ClinicalTeal
                        else -> ClinicalSlateTokens.HairlineBorder
                    },
                    animationSpec = if (reducedMotion) tween(0) else CertQMotion.easeOutTween(),
                    label = "step_pill_border_$step",
                )

                val nodeDescription = when {
                    isCompleted -> "Step $step completed"
                    isActive -> "Step $step active, $resolvedStepTitle"
                    else -> "Step $step upcoming"
                }

                val activeGradient = Brush.horizontalGradient(
                    colors = listOf(
                        ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.24f),
                        ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.24f),
                    ),
                )

                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .width(pillWidth)
                        .semantics { contentDescription = nodeDescription }
                        .drawBehind {
                            if (isActive && !reducedMotion) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.24f),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = size.maxDimension * 0.85f,
                                    ),
                                    center = center,
                                    radius = size.maxDimension * 0.85f,
                                )
                            }
                        }
                        .clip(CircleShape)
                        .then(
                            when {
                                isActive -> Modifier.background(activeGradient)
                                isCompleted -> Modifier.background(ClinicalSlateTokens.ClinicalTeal.copy(alpha = 0.22f))
                                else -> Modifier.background(ClinicalSlateTokens.HeroTile)
                            },
                        )
                        .border(1.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isCompleted -> {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        isActive && stepMeta != null -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = stepMeta.icon,
                                    contentDescription = null,
                                    tint = ClinicalSlateTokens.ClinicalCyan,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = step.toString(),
                                    color = ClinicalSlateTokens.PrimaryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        else -> {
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
                            .background(ClinicalSlateTokens.HairlineBorder),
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
        animationSpec = if (reducedMotion) tween(0) else CertQMotion.easeOutTween(),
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
                when {
                    errorMessage != null -> {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Invalid $label",
                            tint = ClinicalErrorCoral,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    isValid -> {
                        AnimatedVisibility(
                            visible = true,
                            enter = if (reducedMotion) fadeIn(tween(0)) else (scaleIn(spring(dampingRatio = 0.65f, stiffness = 420f)) + fadeIn()),
                            exit = fadeOut(),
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
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ) + fadeIn(tween(200))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(0))
                } else {
                    shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ) + fadeOut(tween(150))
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .bentoStaggeredEntrance(expanded, 0L, reducedMotion),
                                )
                                ClinicalBentoTextField(
                                    value = ceaNumber,
                                    onValueChange = onCeaNumberChange,
                                    label = "CEA Reg. No.",
                                    reducedMotion = reducedMotion,
                                    capitalization = KeyboardCapitalization.Characters,
                                    modifier = Modifier
                                        .weight(1f)
                                        .bentoStaggeredEntrance(expanded, 40L, reducedMotion),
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .bentoStaggeredEntrance(expanded, 80L, reducedMotion),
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .bentoStaggeredEntrance(expanded, 120L, reducedMotion),
                                )
                            }
                        } else {
                            ClinicalBentoTextField(
                                value = hfrId,
                                onValueChange = onHfrIdChange,
                                label = "ABDM HFR ID (Optional)",
                                reducedMotion = reducedMotion,
                                capitalization = KeyboardCapitalization.Characters,
                                modifier = Modifier.bentoStaggeredEntrance(expanded, 0L, reducedMotion),
                            )
                            ClinicalBentoTextField(
                                value = ceaNumber,
                                onValueChange = onCeaNumberChange,
                                label = "CEA Registration Number (Optional)",
                                reducedMotion = reducedMotion,
                                capitalization = KeyboardCapitalization.Characters,
                                modifier = Modifier.bentoStaggeredEntrance(expanded, 40L, reducedMotion),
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
                                modifier = Modifier.bentoStaggeredEntrance(expanded, 80L, reducedMotion),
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
                                modifier = Modifier.bentoStaggeredEntrance(expanded, 120L, reducedMotion),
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClinicalSlateTokens.BaseCanvas)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!saveError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ClinicalErrorCoral.copy(alpha = 0.14f))
                    .border(1.dp, ClinicalErrorCoral.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = ClinicalErrorCoral,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = saveError,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        ClinicalPrimaryActionButton(
            text = "Save & Continue to Doctor",
            onClick = onSaveClick,
            reducedMotion = reducedMotion,
            enabled = !isSaving,
            isLoading = isSaving,
            loadingText = "Saving Institute...",
            isSuccess = saveSucceeded,
            animateSheen = animateContinuously && allRequiredValid,
            showAmbientGlow = true,
            emphasizeReady = allRequiredValid,
        )
    }
}
