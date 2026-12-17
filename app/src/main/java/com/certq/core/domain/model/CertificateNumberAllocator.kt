package com.certq.core.domain.model

import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import java.time.Year

data class AllocatedNumberResult(
    val certificateNumber: String,
    val updatedConfig: CertificateNumberingConfigEntity,
)

object CertificateNumberAllocator {
    fun allocateNext(
        existingConfig: CertificateNumberingConfigEntity?,
        instituteId: Long,
        currentYear: Int = Year.now().value,
        nowMillis: Long = System.currentTimeMillis(),
    ): AllocatedNumberResult {
        val prefix = existingConfig?.prefix?.trim()?.ifEmpty { "CERTQ" } ?: "CERTQ"
        val includeYear = existingConfig?.includeYear ?: true
        val resetAnnually = existingConfig?.resetAnnually ?: true

        val rawNext = existingConfig?.nextSequence?.coerceAtLeast(1L) ?: 1L
        val effectiveSeq = if (
            resetAnnually &&
            existingConfig?.lastIssuedYear != null &&
            existingConfig.lastIssuedYear != currentYear
        ) {
            1L
        } else {
            rawNext
        }

        val padded = effectiveSeq.toString().padStart(5, '0')
        val number = if (includeYear) "$prefix-$currentYear-$padded" else "$prefix-$padded"

        val updatedConfig = CertificateNumberingConfigEntity(
            id = existingConfig?.id ?: 0L,
            instituteId = instituteId,
            prefix = prefix,
            nextSequence = effectiveSeq + 1L,
            includeYear = includeYear,
            resetAnnually = resetAnnually,
            lastIssuedYear = currentYear,
            updatedAt = nowMillis,
        )
        return AllocatedNumberResult(
            certificateNumber = number,
            updatedConfig = updatedConfig,
        )
    }

    fun previewNext(
        existingConfig: CertificateNumberingConfigEntity?,
        currentYear: Int = Year.now().value,
    ): String {
        val prefix = existingConfig?.prefix?.trim()?.ifEmpty { "CERTQ" } ?: "CERTQ"
        val includeYear = existingConfig?.includeYear ?: true
        val resetAnnually = existingConfig?.resetAnnually ?: true
        val rawNext = existingConfig?.nextSequence?.coerceAtLeast(1L) ?: 1L
        val effectiveSeq = if (
            resetAnnually &&
            existingConfig?.lastIssuedYear != null &&
            existingConfig.lastIssuedYear != currentYear
        ) {
            1L
        } else {
            rawNext
        }
        val padded = effectiveSeq.toString().padStart(5, '0')
        return if (includeYear) "$prefix-$currentYear-$padded" else "$prefix-$padded"
    }
}
