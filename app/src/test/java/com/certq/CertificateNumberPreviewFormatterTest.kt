package com.certq

import com.certq.core.domain.model.CertificateNumberPreviewFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class CertificateNumberPreviewFormatterTest {

    @Test
    fun `formatExample includes year when enabled and uppercases prefix`() {
        assertEquals(
            "CERTQ-2026-00001",
            CertificateNumberPreviewFormatter.formatExample(
                prefix = "certq",
                includeYear = true,
                year = 2026,
            ),
        )
    }

    @Test
    fun `formatExample omits year when disabled and falls back on blank prefix`() {
        assertEquals(
            "CERTQ-00001",
            CertificateNumberPreviewFormatter.formatExample(
                prefix = "   ",
                includeYear = false,
                year = 2026,
            ),
        )
    }
}
