package com.certq.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
            border = BorderStroke(1.dp, borderColor),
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
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(CertQSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                content = content,
            )
        }
    }
}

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
    val (bg, fg) = when (tone) {
        InfoPanelTone.INFO -> ext.infoSurface to ext.onInfoSurface
        InfoPanelTone.WARNING -> ext.warningSurface to ext.onWarningSurface
        InfoPanelTone.SUCCESS -> ext.successSurface to ext.onSuccessSurface
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, ext.subtleBorder),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Column(
                modifier = Modifier.padding(CertQSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(CertQIconSize.medium),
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

@Composable
fun CertQStatusBadge(
    label: String,
    tone: StatusBadgeTone,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val (bg, fg) = when (tone) {
        StatusBadgeTone.ENABLED -> ext.successSurface to ext.onSuccessSurface
        StatusBadgeTone.DISABLED -> ext.disabledContainer to ext.disabledContent
        StatusBadgeTone.UNAVAILABLE -> ext.warningSurface to ext.onWarningSurface
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = bg,
        contentColor = fg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = CertQSpacing.small, vertical = CertQSpacing.fine),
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(CertQIconSize.standard),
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
