package com.certq.feature.certificates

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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object CertBentoTokens {
    val ClinicalBlueStart = Color(0xFF1976D2)
    val ClinicalBlueEnd = Color(0xFF1E88E5)
    val ClinicalCyan = Color(0xFF38BDF8)
    val ClinicalTeal = Color(0xFF2DD4BF)
    val ModalSurfaceDark = Color(0xFF172330)
    val AmberAccent = Color(0xFFF59E0B)
    val AmberTextDark = Color(0xFFFCD34D)
    val AmberContainerDark = Color(0xFF2C2210)
    val AmberTextLight = Color(0xFF92400E)
    val AmberContainerLight = Color(0xFFFEF3C7)
    val TabularFeatureSettings = "tnum"
}

/**
 * Restrained Clinical Bento card with 18dp corners, hairline border, and subtle top-edge highlight.
 */
@Composable
internal fun CertificateBentoCard(
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ext = CertQTheme.colors
    val isDark = isSystemInDarkTheme()
    val borderColor = if (highlighted) {
        ext.interactiveAccent.copy(alpha = 0.45f)
    } else {
        ext.subtleBorder
    }

    val cardModifier = modifier
        .fillMaxWidth()
        .drawWithContent {
            drawContent()
            if (isDark) {
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(20.dp.toPx(), 0.8.dp.toPx()),
                    end = Offset(size.width - 20.dp.toPx(), 0.8.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (eyebrow != null || title != null) {
                CertificateBentoSectionHeader(
                    eyebrow = eyebrow,
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                )
            }
            content()
        }
    }

    if (onClick != null) {
        Surface(
            modifier = cardModifier,
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = CertQElevation.subtle,
            border = BorderStroke(0.8.dp, borderColor),
            content = body,
        )
    } else {
        Surface(
            modifier = cardModifier,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = CertQElevation.subtle,
            border = BorderStroke(0.8.dp, borderColor),
            content = body,
        )
    }
}

@Composable
internal fun CertificateBentoSectionHeader(
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    val ext = CertQTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (eyebrow != null) {
            Text(
                text = eyebrow.uppercase(Locale.ROOT),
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
 * Primary Clinical Blue gradient CTA button (52dp height, 14dp radius, spring press ~0.97f).
 */
@Composable
internal fun CertificatePrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val effectiveEnabled = enabled && !loading
    val ext = CertQTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (pressed && effectiveEnabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "cert_primary_btn_scale",
    )

    val containerModifier = if (effectiveEnabled || loading) {
        Modifier.background(
            brush = Brush.verticalGradient(
                colors = listOf(CertBentoTokens.ClinicalBlueStart, CertBentoTokens.ClinicalBlueEnd),
            ),
        )
    } else {
        Modifier.background(ext.disabledContainer.copy(alpha = 0.65f))
    }

    Surface(
        onClick = { if (effectiveEnabled) onClick() },
        enabled = effectiveEnabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        contentColor = if (effectiveEnabled || loading) Color.White else ext.disabledContent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled || loading) 1f else 0.45f
            }
            .clip(RoundedCornerShape(14.dp))
            .then(containerModifier)
            .drawWithContent {
                drawContent()
                if (effectiveEnabled) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.18f),
                        start = Offset(14.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 14.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .semantics {
                if (loading) contentDescription = "$text, in progress"
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CertQProgressIndicator(size = 20.dp, description = "$text loading")
                Spacer(modifier = Modifier.width(8.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (loading) "$text..." else text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal enum class CertificateBadgeTone {
    ISSUED,
    DRAFT,
    ARCHIVED,
    VOIDED,
}

@Composable
internal fun CertificateBentoStatusBadge(
    label: String,
    tone: CertificateBadgeTone,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val isDark = isSystemInDarkTheme()
    val (bg, fg) = when (tone) {
        CertificateBadgeTone.ISSUED -> ext.successSurface to ext.onSuccessSurface
        CertificateBadgeTone.DRAFT -> if (isDark) {
            CertBentoTokens.AmberContainerDark to CertBentoTokens.AmberTextDark
        } else {
            CertBentoTokens.AmberContainerLight to CertBentoTokens.AmberTextLight
        }
        CertificateBadgeTone.ARCHIVED -> MaterialTheme.colorScheme.surfaceVariant to ext.mutedText
        CertificateBadgeTone.VOIDED -> ext.warningSurface to ext.onWarningSurface
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(0.6.dp, fg.copy(alpha = 0.30f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

internal fun Modifier.certificateBentoPressScale(
    pressed: Boolean,
    reducedMotion: Boolean,
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.72f, stiffness = 380f)
        },
        label = "cert_bento_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CertificateBentoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isRequired: Boolean = false,
    errorMessage: String? = null,
    supportingHint: String? = null,
    reducedMotion: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val ext = CertQTheme.colors

    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> MaterialTheme.colorScheme.error
            isFocused -> ext.interactiveAccent
            value.isNotBlank() -> CertQColors.ClinicalGreen.copy(alpha = 0.55f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "cert_field_border",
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
            placeholder = placeholder?.let { p -> { Text(p) } },
            singleLine = singleLine,
            minLines = minLines,
            isError = errorMessage != null,
            trailingIcon = {
                if (errorMessage != null) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Invalid $label",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                } else if (value.isNotBlank() && singleLine) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "$label entered",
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

@Composable
internal fun <T> CertificateBentoDropdownField(
    label: String,
    selectedText: String,
    placeholder: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    errorMessage: String? = null,
    reducedMotion: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors
    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> MaterialTheme.colorScheme.error
            expanded -> ext.interactiveAccent
            selectedText.isNotBlank() -> CertQColors.ClinicalGreen.copy(alpha = 0.55f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "cert_dropdown_border",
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
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .semantics {
                        contentDescription = "$label, ${selectedText.ifBlank { placeholder }}, tap to select"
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
                            color = if (errorMessage != null) MaterialTheme.colorScheme.error else ext.mutedText,
                        )
                        Text(
                            text = selectedText.ifBlank { placeholder },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedText.isNotBlank()) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (expanded) ext.interactiveAccent else ext.mutedText,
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
 * Full-surface clickable Clinical Bento date picker trigger.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CertificateBentoDateField(
    label: String,
    isoDateValue: String,
    onDateSelected: (String) -> Unit,
    errorMessage: String? = null,
    allowFutureDates: Boolean = false,
    allowClear: Boolean = true,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors
    val formatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH) }
    val parsedDate = remember(isoDateValue) {
        runCatching {
            if (isoDateValue.isBlank()) null else LocalDate.parse(isoDateValue.trim())
        }.getOrNull()
    }
    val displayText = remember(isoDateValue, parsedDate) {
        when {
            parsedDate != null -> parsedDate.format(formatter)
            isoDateValue.isNotBlank() -> isoDateValue
            else -> ""
        }
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            errorMessage != null -> MaterialTheme.colorScheme.error
            displayText.isNotEmpty() -> CertQColors.ClinicalGreen.copy(alpha = 0.55f)
            else -> ext.subtleBorder
        },
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "cert_date_border",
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
                        "$label, $displayText, tap to change"
                    } else {
                        "$label, tap to select date"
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
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (errorMessage != null) MaterialTheme.colorScheme.error else ext.mutedText,
                    )
                    Text(
                        text = displayText.ifEmpty { "Tap to select date" },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                        ),
                        color = if (displayText.isNotEmpty()) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (allowClear && isoDateValue.isNotBlank()) {
                        IconButton(
                            onClick = { onDateSelected("") },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear $label",
                                tint = ext.mutedText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Open date picker for $label",
                        tint = ext.interactiveAccent,
                        modifier = Modifier.size(20.dp),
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

    if (showDatePicker) {
        val initialMillis = remember(parsedDate) {
            parsedDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        }
        val todayUtcMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = if (allowFutureDates) {
                object : SelectableDates {}
            } else {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        utcTimeMillis <= todayUtcMillis
                }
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
                    if (allowClear && isoDateValue.isNotBlank()) {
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
