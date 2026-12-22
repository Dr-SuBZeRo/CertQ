package com.certq.feature.patients

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Restrained Clinical Bento card with 18dp corners, hairline border, and theme-aware surface.
 */
@Composable
internal fun PatientBentoCard(
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ext = CertQTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = CertQElevation.subtle,
        border = BorderStroke(0.8.dp, ext.subtleBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (eyebrow != null || title != null) {
                PatientBentoSectionHeader(
                    eyebrow = eyebrow,
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                )
            }
            content()
        }
    }
}

@Composable
internal fun PatientBentoSectionHeader(
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    val ext = CertQTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (eyebrow != null) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ext.interactiveAccent,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (title != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.selectedSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = ext.interactiveAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Controlled entrance modifier for Clinical Bento cards, respecting reduced-motion settings.
 */
internal fun Modifier.patientBentoEntrance(
    visible: Boolean,
    reducedMotion: Boolean,
    delayMs: Int = 0,
): Modifier = composed {
    if (reducedMotion) return@composed this
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "bento_card_alpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = tween(durationMillis = 240, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "bento_card_offset",
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

/**
 * Spring press detent (~0.95f scale) matching Clinical Bento interaction language.
 */
internal fun Modifier.patientBentoPressScale(
    pressed: Boolean,
    reducedMotion: Boolean,
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.96f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "patient_bento_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Theme-aware Clinical Bento text field with animated border focus, valid indicator, and inline error reveal.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun PatientBentoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    isValid: Boolean = false,
    errorMessage: String? = null,
    supportingHint: String? = null,
    reducedMotion: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    offlineSuggestions: List<String> = emptyList(),
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val ext = CertQTheme.colors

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
            errorMessage != null -> MaterialTheme.colorScheme.error
            isFocused -> ext.interactiveAccent
            isValid -> CertQColors.ClinicalGreen.copy(alpha = 0.65f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "patient_field_border",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = if (isRequired) "$label *" else label,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            singleLine = singleLine,
            isError = errorMessage != null,
            trailingIcon = {
                if (errorMessage != null) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Invalid $label",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                } else if (isValid && value.isNotBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "$label valid",
                        tint = CertQColors.ClinicalGreen,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = borderColor,
                unfocusedBorderColor = borderColor,
                errorBorderColor = MaterialTheme.colorScheme.error,
                focusedLabelColor = ext.interactiveAccent,
                unfocusedLabelColor = ext.mutedText,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
                cursorColor = ext.interactiveAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusEvent { state ->
                    isFocused = state.isFocused
                    if (state.isFocused) {
                        coroutineScope.launch {
                            delay(140)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                },
        )

        AnimatedVisibility(
            visible = filteredSuggestions.isNotEmpty(),
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(140)) + expandVertically(tween(140)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(100)) + shrinkVertically(tween(100)),
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filteredSuggestions.forEach { suggestion ->
                    Surface(
                        onClick = { onValueChange(suggestion) },
                        shape = RoundedCornerShape(10.dp),
                        color = ext.selectedSurface,
                        border = BorderStroke(0.6.dp, ext.interactiveAccent.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.interactiveAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = errorMessage != null || !supportingHint.isNullOrBlank(),
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(150)) + expandVertically(tween(150)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkVertically(tween(120)),
        ) {
            Text(
                text = errorMessage ?: supportingHint.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (errorMessage != null) MaterialTheme.colorScheme.error else ext.mutedText,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/**
 * Custom Clinical Bento dropdown trigger matching Doctor Profile / Institute Setup styling.
 */
@Composable
internal fun <T> PatientBentoDropdownField(
    label: String,
    selectedText: String,
    placeholder: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    enabled: Boolean = true,
    errorMessage: String? = null,
    reducedMotion: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> ext.subtleBorder.copy(alpha = 0.55f)
            errorMessage != null -> MaterialTheme.colorScheme.error
            expanded -> ext.interactiveAccent
            selectedText.isNotBlank() -> CertQColors.ClinicalGreen.copy(alpha = 0.55f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "patient_dropdown_border",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (enabled) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                        } else {
                            ext.disabledContainer.copy(alpha = 0.45f)
                        },
                    )
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true }
                    .semantics {
                        contentDescription = if (enabled) {
                            "$label, ${selectedText.ifBlank { placeholder }}, tap to select"
                        } else {
                            "$label, disabled"
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            text = if (isRequired) "$label *" else label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                !enabled -> ext.disabledContent
                                errorMessage != null -> MaterialTheme.colorScheme.error
                                else -> ext.mutedText
                            },
                        )
                        Text(
                            text = selectedText.ifBlank { placeholder },
                            style = MaterialTheme.typography.bodyLarge,
                            color = when {
                                !enabled -> ext.disabledContent
                                selectedText.isNotBlank() -> MaterialTheme.colorScheme.onSurface
                                else -> ext.mutedText
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = when {
                            !enabled -> ext.disabledContent
                            expanded -> ext.interactiveAccent
                            else -> ext.mutedText
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            ) {
                options.forEach { (value, display) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = display,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(150)) + expandVertically(tween(150)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkVertically(tween(120)),
        ) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/**
 * Full-surface clickable Clinical Bento DOB picker with future-date blocking and clear affordance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PatientDobPickerField(
    dobIsoValue: String,
    calculatedAgeYears: Int?,
    onDateSelected: (String) -> Unit,
    errorMessage: String?,
    reducedMotion: Boolean,
    displayFormatter: DateTimeFormatter,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors

    val parsedDate = remember(dobIsoValue) {
        runCatching {
            if (dobIsoValue.isBlank()) null else LocalDate.parse(dobIsoValue.trim())
        }.getOrNull()
    }
    val displayText = remember(dobIsoValue, parsedDate) {
        when {
            parsedDate != null -> parsedDate.format(displayFormatter)
            dobIsoValue.isNotBlank() -> dobIsoValue
            else -> ""
        }
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> MaterialTheme.colorScheme.error
            displayText.isNotEmpty() -> CertQColors.ClinicalGreen.copy(alpha = 0.60f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "patient_dob_border",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { showDatePicker = true }
                .semantics {
                    contentDescription = if (displayText.isNotEmpty()) {
                        "Date of Birth, $displayText, tap to change"
                    } else {
                        "Date of Birth, required, tap to select date"
                    }
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        text = "Date of Birth *",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (errorMessage != null) MaterialTheme.colorScheme.error else ext.mutedText,
                    )
                    Text(
                        text = displayText.ifEmpty { "Tap to select date of birth" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (displayText.isNotEmpty()) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (dobIsoValue.isNotBlank()) {
                        IconButton(
                            onClick = { onDateSelected("") },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear date of birth",
                                tint = ext.mutedText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Open date picker",
                        tint = ext.interactiveAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        val helperText = errorMessage ?: calculatedAgeYears?.let { "Current age: $it yrs" }
        AnimatedVisibility(
            visible = helperText != null,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(150)) + expandVertically(tween(150)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkVertically(tween(120)),
        ) {
            Text(
                text = helperText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (errorMessage != null) MaterialTheme.colorScheme.error else CertQColors.ClinicalGreen,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(parsedDate) {
            parsedDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        }
        val todayUtcMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= todayUtcMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(20.dp),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(picked.toString())
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Confirm", color = ext.interactiveAccent)
                }
            },
            dismissButton = {
                Row {
                    if (dobIsoValue.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onDateSelected("")
                                showDatePicker = false
                            },
                        ) {
                            Text("Clear", color = ext.mutedText)
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel", color = ext.mutedText)
                    }
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Sticky bottom-anchored action dock for Patient Registration & Edit.
 */
@Composable
internal fun PatientFormActionDock(
    primaryLabel: String,
    isSaving: Boolean,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = ext.subtleBorder, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CertQSecondaryButton(
                    text = "Cancel",
                    enabled = !isSaving,
                    onClick = onCancelClick,
                    modifier = Modifier.weight(0.38f),
                )
                CertQPrimaryButton(
                    text = primaryLabel,
                    loading = isSaving,
                    onClick = onSaveClick,
                    modifier = Modifier.weight(0.62f),
                )
            }
        }
    }
}
