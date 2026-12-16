package com.certq.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.certq.core.designsystem.theme.CertQIconSize
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.designsystem.theme.certQPressScale

@Composable
fun CertQPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val effectiveEnabled = enabled && !loading
    val ext = CertQTheme.colors

    Button(
        onClick = { if (effectiveEnabled) onClick() },
        enabled = enabled || loading,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = CertQSpacing.medium, vertical = CertQSpacing.small),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (loading) containerColor.copy(alpha = 0.85f) else containerColor,
            contentColor = contentColor,
            disabledContainerColor = ext.disabledContainer,
            disabledContentColor = ext.disabledContent,
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certQPressScale(pressed && effectiveEnabled)
            .semantics {
                if (loading) contentDescription = "$text, in progress"
            },
    ) {
        if (loading) {
            CertQProgressIndicator(size = 20.dp, description = "$text loading")
            Spacer(modifier = Modifier.width(CertQSpacing.small))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(CertQIconSize.small),
            )
            Spacer(modifier = Modifier.width(CertQSpacing.small))
        }
        Text(
            text = if (loading) "$text..." else text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CertQSecondaryButton(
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

    OutlinedButton(
        onClick = { if (effectiveEnabled) onClick() },
        enabled = enabled || loading,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (effectiveEnabled) MaterialTheme.colorScheme.primary else ext.subtleBorder,
        ),
        contentPadding = PaddingValues(horizontal = CertQSpacing.medium, vertical = CertQSpacing.small),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = ext.disabledContent,
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certQPressScale(pressed && effectiveEnabled),
    ) {
        if (loading) {
            CertQProgressIndicator(size = 20.dp, description = "$text loading")
            Spacer(modifier = Modifier.width(CertQSpacing.small))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(CertQIconSize.small),
            )
            Spacer(modifier = Modifier.width(CertQSpacing.small))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CertQGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val ext = CertQTheme.colors

    TextButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = CertQSpacing.medium, vertical = CertQSpacing.small),
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = ext.disabledContent,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certQPressScale(pressed && enabled),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(CertQIconSize.small),
            )
            Spacer(modifier = Modifier.width(CertQSpacing.small))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
