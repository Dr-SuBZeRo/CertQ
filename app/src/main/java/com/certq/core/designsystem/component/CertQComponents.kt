package com.certq.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQIconSize
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme

enum class InfoPanelTone {
    INFO,
    WARNING,
    SUCCESS,
}

enum class StatusBadgeTone {
    ENABLED,
    DISABLED,
    UNAVAILABLE,
}

@Composable
fun CertQCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = CertQTheme.colors.subtleBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    val contentColor = MaterialTheme.colorScheme.onSurface
    if (onClick != null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = CertQElevation.subtle,
            border = BorderStroke(0.8.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(CertQSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = CertQElevation.subtle,
            border = BorderStroke(0.8.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(CertQSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                content = content,
            )
        }
    }
}

/**
 * Restrained clinical callout with a 3 dp left accent strip and no outer box border.
 */
@Composable
fun CertQInfoPanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    tone: InfoPanelTone = InfoPanelTone.INFO,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val ext = CertQTheme.colors
    val (bg, fg, accent) = when (tone) {
        InfoPanelTone.INFO -> Triple(ext.infoSurface, ext.onInfoSurface, ext.interactiveAccent)
        InfoPanelTone.WARNING -> Triple(ext.warningSurface, ext.onWarningSurface, ext.onWarningSurface)
        InfoPanelTone.SUCCESS -> Triple(ext.successSurface, ext.onSuccessSurface, CertQColors.ClinicalGreen)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = bg,
        contentColor = fg,
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            CompositionLocalProvider(LocalContentColor provides fg) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(CertQSpacing.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(CertQIconSize.small),
                            )
                            Spacer(modifier = Modifier.width(CertQSpacing.small))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = fg,
                        )
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg,
                    )
                    if (action != null) {
                        action()
                    }
                }
            }
        }
    }
}

@Composable
fun CertQEmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = CertQSpacing.large),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ext.mutedText,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = ext.mutedText,
        )
    }
}

/**
 * Understated inline status indicator (dot + text) avoiding loud pill clutter.
 */
@Composable
fun CertQStatusBadge(
    label: String,
    tone: StatusBadgeTone,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val (dotColor, textColor) = when (tone) {
        StatusBadgeTone.ENABLED -> ext.onSuccessSurface to ext.onSuccessSurface
        StatusBadgeTone.DISABLED -> ext.disabledContent to ext.mutedText
        StatusBadgeTone.UNAVAILABLE -> ext.onWarningSurface to ext.mutedText
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
        )
    }
}

data class CertQOverflowAction(
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun CertQListRow(
    title: String,
    subtitle: String? = null,
    trailingNumeric: String? = null,
    leadingIcon: ImageVector? = null,
    overflowActions: List<CertQOverflowAction> = emptyList(),
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
) {
    val ext = CertQTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
            color = Color.Transparent,
            onClick = { onClick?.invoke() },
            enabled = onClick != null,
        ) {
            Row(
                modifier = Modifier.padding(vertical = CertQSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(CertQIconSize.medium),
                    )
                    Spacer(modifier = Modifier.width(CertQSpacing.medium))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                }
                if (!trailingNumeric.isNullOrBlank()) {
                    Text(
                        text = trailingNumeric,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = CertQSpacing.small),
                    )
                }
                if (overflowActions.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options for $title",
                                tint = ext.mutedText,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            overflowActions.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.label) },
                                    onClick = {
                                        menuExpanded = false
                                        action.onClick()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = ext.subtleBorder)
        }
    }
}

/**
 * Shared keyboard-aware form field for Doctor, Institute, Patient, and Certificate forms.
 * Brings the focused field and its supporting/error text into view above the IME,
 * and wires Next/Done keyboard actions consistently.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CertQFormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorMessage: String? = null,
    supportingHint: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Next,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val effectiveSupporting = errorMessage ?: supportingHint

    Box(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusEvent { focusState ->
                if (focusState.isFocused) {
                    coroutineScope.launch {
                        // Allow IME inset animation to settle before scrolling into view
                        delay(180L)
                        bringIntoViewRequester.bringIntoView()
                    }
                }
            },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { p -> { Text(p) } },
            isError = errorMessage != null,
            supportingText = effectiveSupporting?.let { msg ->
                {
                    Text(
                        text = msg,
                        modifier = if (errorMessage != null) {
                            Modifier.semantics { contentDescription = "$label error: $msg" }
                        } else {
                            Modifier
                        },
                    )
                }
            },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(
                imeAction = imeAction,
                keyboardType = keyboardType,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
