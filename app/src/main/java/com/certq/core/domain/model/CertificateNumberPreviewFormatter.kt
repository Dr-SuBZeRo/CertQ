package com.certq.core.domain.model

import java.time.Year

/**
 * Pure illustrative preview formatter for onboarding & settings UI.
 * Never allocates, reserves, or mutates any real certificate sequence number.
 */
object CertificateNumberPreviewFormatter {
    fun formatExample(
        prefix: String,
        includeYear: Boolean,
        year: Int = Year.now().value,
    ): String {
        val cleanPrefix = prefix.trim().ifEmpty { "CERTQ" }.uppercase()
        return if (includeYear) {
            "$cleanPrefix-$year-00001"
        } else {
            "$cleanPrefix-00001"
        }
    }
}
