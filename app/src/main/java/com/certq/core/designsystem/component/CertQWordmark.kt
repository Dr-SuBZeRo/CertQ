package com.certq.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.certq.core.designsystem.theme.CertQTheme

/**
 * Reusable in-app CertQ wordmark rendering "Cert" in primary text color and "Q" in clinical blue.
 */
@Composable
fun CertQWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val certColor = MaterialTheme.colorScheme.onBackground
    val qColor = CertQTheme.colors.interactiveAccent
    val wordmark = buildAnnotatedString {
        withStyle(SpanStyle(color = certColor, fontWeight = FontWeight.Bold)) {
            append("Cert")
        }
        withStyle(SpanStyle(color = qColor, fontWeight = FontWeight.ExtraBold)) {
            append("Q")
        }
    }
    Text(
        text = wordmark,
        style = style,
        modifier = modifier,
    )
}
