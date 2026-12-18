package com.certq.core.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.NumberingConfigDao
import com.certq.core.data.local.dao.PatientDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificateNumberAllocator
import com.certq.core.domain.model.CertificatePayloadCodec
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.defaultPayloadFor
import com.certq.core.domain.model.parseCertificateType
import com.certq.core.domain.validation.CertificateValidator
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.PdfGenerationRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class IssuedHistoryFilter(val label: String) {
    ALL("All"),
    ISSUED("Issued"),
    VOIDED("Voided"),
    REPLACED("Replaced"),
}

data class IssuedCertificateSummary(
    val id: Long,
    val certificateNumber: String,
    val certificateType: CertificateType,
    val status: CertificateLifecycleStatus,
    val patientName: String,
    val instituteName: String,
    val doctorName: String,
    val issuedAt: Long,
)

data class IssuedCertificateDetail(
    val entity: CertificateEntity,
    val certificateType: CertificateType,
    val status: CertificateLifecycleStatus,
    val patient: PatientSnapshot,
    val doctor: DoctorSnapshot,
    val institute: InstituteSnapshot,
    val department: DepartmentSnapshot?,
    val config: IssuanceConfigSnapshot,
    val wordingText: String,
    val paperSize: PdfPaperSize,
)

@Singleton
class CertificateIssuanceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: CertQDatabase,
    private val certificateDao: CertificateDao,
    private val patientDao: PatientDao,
    private val doctorDao: DoctorDao,
    private val instituteDao: InstituteDao,
    private val departmentDao: DepartmentDao,
    private val numberingConfigDao: NumberingConfigDao,
    private val auditHistoryDao: AuditHistoryDao,
    private val pdfGenerator: CertificatePdfGenerator,
) {
    private val issuanceMutex = Mutex()

    fun observeIssuedHistory(
        query: String,
        filter: IssuedHistoryFilter,
    ): Flow<List<IssuedCertificateSummary>> = certificateDao.observeIssuedHistory().map { list ->
        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        list.mapNotNull { entity ->
            val status = CertificateLifecycleStatus.fromStored(entity.status) ?: return@mapNotNull null
            if (!status.isIssuedFamily) return@mapNotNull null
            val matchesFilter = when (filter) {
                IssuedHistoryFilter.ALL -> true
                IssuedHistoryFilter.ISSUED -> status == CertificateLifecycleStatus.ISSUED
                IssuedHistoryFilter.VOIDED -> status == CertificateLifecycleStatus.VOIDED
                IssuedHistoryFilter.REPLACED -> status == CertificateLifecycleStatus.REPLACED
            }
            if (!matchesFilter) return@mapNotNull null

            val type = parseCertificateType(entity.certificateType) ?: return@mapNotNull null
            val patientSnap = PatientSnapshot.fromJson(entity.patientSnapshotJson)
            val instSnap = InstituteSnapshot.fromJson(entity.instituteSnapshotJson)
            val docSnap = DoctorSnapshot.fromJson(entity.doctorSnapshotJson)

            val patientName = patientSnap?.let { "${it.title} ${it.fullName}".trim() }
                ?: "Patient #${entity.patientId}"
            val instituteName = instSnap?.name ?: "Institute #${entity.instituteId}"
            val doctorName = docSnap?.fullName ?: "Doctor #${entity.doctorId}"
            val certNo = entity.certificateNumber ?: "Pending"

            if (cleanQuery.isNotEmpty()) {
                val searchable = "$certNo $patientName ${type.displayName} $instituteName $doctorName"
                    .lowercase(Locale.ROOT)
                if (!searchable.contains(cleanQuery)) return@mapNotNull null
            }

            IssuedCertificateSummary(
                id = entity.id,
                certificateNumber = certNo,
                certificateType = type,
                status = status,
                patientName = patientName,
                instituteName = instituteName,
                doctorName = doctorName,
                issuedAt = entity.issuedAt ?: entity.updatedAt,
            )
        }
    }

    fun observeIssuedDetail(certificateId: Long): Flow<IssuedCertificateDetail?> =
        certificateDao.observeById(certificateId).map { entity ->
            entity?.let { toIssuedDetail(it) }
        }

    suspend fun getNumberingPreviewForInstitute(instituteId: Long): String {
        val cfg = numberingConfigDao.getForInstitute(instituteId)
        return CertificateNumberAllocator.previewNext(cfg)
    }

    suspend fun issueDraft(
        draftId: Long,
        paperSize: PdfPaperSize,
        place: String?,
        customWording: String? = null,
        doctorConfirmed: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        simulateFailureAfterPdf: Boolean = false,
    ): Result<IssuedCertificateDetail> = issuanceMutex.withLock {
        runCatching {
            require(doctorConfirmed) {
                "Doctor confirmation is required before issuing a certificate."
            }

            val draft = certificateDao.getById(draftId)
                ?: throw IllegalStateException("Certificate draft not found.")
            val draftStatus = CertificateDraftStatus.fromStored(draft.status)
                ?: throw IllegalStateException("Only editable drafts can be issued.")
            require(draftStatus.isEditable) { "Archived drafts must be restored before issuance." }

            val type = parseCertificateType(draft.certificateType)
                ?: throw IllegalStateException("Unknown certificate type.")
            val payload = CertificatePayloadCodec.deserialize(type, draft.payloadJson)
                .getOrThrow()

            val patient = patientDao.getById(draft.patientId)
                ?: throw IllegalStateException("Associated patient record not found.")
            require(!patient.isArchived) { "Cannot issue a certificate for an archived patient." }

            val institute = instituteDao.getById(draft.instituteId)
                ?: throw IllegalStateException("Associated institute record not found.")
            require(!institute.isArchived) { "Cannot issue a certificate for an archived institute." }

            val doctor = doctorDao.getById(draft.doctorId)
                ?: throw IllegalStateException("Associated doctor record not found.")
            require(!doctor.isArchived && doctor.isActive) { "Issuing doctor is inactive or archived." }

            val association = doctorDao.getAssociation(doctor.id, institute.id)
                ?: throw IllegalStateException("Issuing doctor is not associated with the selected institute.")
            require(association.isActive) { "Doctor-institute association is inactive." }

            val department = draft.departmentId?.let { deptId ->
                val d = departmentDao.getById(deptId)
                    ?: throw IllegalStateException("Associated department not found.")
                require(!d.isArchived && d.instituteId == institute.id) {
                    "Department does not belong to the selected institute."
                }
                d
            }

            val validation = CertificateValidator.validate(
                patientId = patient.id,
                doctorId = doctor.id,
                instituteId = institute.id,
                payload = payload,
            )
            require(validation.isValid) {
                validation.associationError
                    ?: validation.fieldErrors.values.firstOrNull()
                    ?: "Certificate draft contains validation errors."
            }

            if (payload is MedicalLeaveExtensionPayload && payload.originalCertificateId != null) {
                validateExtensionParentChain(
                    draftId = draftId,
                    patientId = patient.id,
                    parentId = payload.originalCertificateId,
                )
            }

            val patientSnap = PatientSnapshot.fromEntity(patient)
            val doctorSnap = DoctorSnapshot.fromEntity(doctor)
            val instituteSnap = InstituteSnapshot.fromEntity(institute)
            val departmentSnap = department?.let { DepartmentSnapshot.fromEntity(it) }

            val cumulativeDays = if (payload is MedicalLeaveExtensionPayload) {
                computeCumulativeLeaveDays(payload)
            } else {
                null
            }
            val wordingResult = CertificateWordingRenderer.renderResult(
                payload = payload,
                patient = patientSnap,
                institute = instituteSnap,
                doctor = doctorSnap,
                cumulativeLeaveDays = cumulativeDays,
            )
            val renderedWording = customWording?.trim()?.takeIf { it.isNotEmpty() }
                ?: wordingResult.fullWording

            val issueYear = Instant.ofEpochMilli(nowMillis)
                .atZone(ZoneId.systemDefault())
                .year

            val assetDir = File(context.filesDir, "certificates/assets")
            val sigAssetSnap = snapshotAssetFile(doctor.signatureAssetPath, assetDir, "cert_${draftId}_sig")
            val logoAssetSnap = snapshotAssetFile(institute.logoPath, assetDir, "cert_${draftId}_logo")
            val headerAssetSnap = snapshotAssetFile(institute.customHeaderPath, assetDir, "cert_${draftId}_header")

            val stagedFile = File(context.cacheDir, "staged_pdfs/cert_${draftId}_${UUID.randomUUID()}.pdf")
            val finalFile = File(context.filesDir, "certificates/cert_${draftId}.pdf")
            var committed = false

            try {
                val updatedEntity = db.withTransaction {
                    val existingCfg = numberingConfigDao.getForInstitute(institute.id)
                    val allocated = CertificateNumberAllocator.allocateNext(
                        existingConfig = existingCfg,
                        instituteId = institute.id,
                        currentYear = issueYear,
                        nowMillis = nowMillis,
                    )
                    numberingConfigDao.upsertForInstitute(allocated.updatedConfig)

                    val configSnap = IssuanceConfigSnapshot(
                        allocatedNumber = allocated.certificateNumber,
                        prefix = allocated.updatedConfig.prefix,
                        includeYear = allocated.updatedConfig.includeYear,
                        resetAnnually = allocated.updatedConfig.resetAnnually,
                        paperSize = paperSize.id,
                        place = place?.trim()?.ifEmpty { null },
                        signatureAssetSnapshotPath = sigAssetSnap,
                        logoAssetSnapshotPath = logoAssetSnap,
                        headerAssetSnapshotPath = headerAssetSnap,
                        addressee = wordingResult.addressee,
                        keyFacts = wordingResult.keyFacts,
                    )

                    pdfGenerator.generateToFile(
                        request = PdfGenerationRequest(
                            certificateNumber = allocated.certificateNumber,
                            certificateType = type,
                            issuedAtMillis = nowMillis,
                            paperSize = paperSize,
                            wordingText = renderedWording,
                            payload = payload,
                            patient = patientSnap,
                            doctor = doctorSnap,
                            institute = instituteSnap,
                            department = departmentSnap,
                            config = configSnap,
                            watermarkText = null,
                        ),
                        outputFile = stagedFile,
                    ).getOrThrow()

                    if (simulateFailureAfterPdf) {
                        throw IllegalStateException("Simulated database commit failure.")
                    }

                    finalFile.parentFile?.mkdirs()
                    stagedFile.copyTo(finalFile, overwrite = true)

                    val issuedEntity = draft.copy(
                        certificateNumber = allocated.certificateNumber,
                        status = CertificateLifecycleStatus.ISSUED.name,
                        doctorSnapshotJson = doctorSnap.toJson(),
                        instituteSnapshotJson = instituteSnap.toJson(),
                        departmentSnapshotJson = departmentSnap?.toJson(),
                        patientSnapshotJson = patientSnap.toJson(),
                        configSnapshotJson = configSnap.toJson(),
                        templateId = wordingResult.templateId,
                        templateVersion = wordingResult.templateVersion,
                        includeDiagnosis = payload.includeDiagnosis,
                        doctorReviewConfirmed = doctorConfirmed,
                        wordingText = renderedWording,
                        paperSize = paperSize.id,
                        pdfPath = finalFile.absolutePath,
                        issuedAt = nowMillis,
                        updatedAt = nowMillis,
                    )
                    certificateDao.update(issuedEntity)

                    // If this draft is a replacement for an existing certificate, link & mark original REPLACED atomically.
                    val origId = draft.parentCertificateId
                    if (origId != null && !draft.replacementReason.isNullOrBlank()) {
                        val original = certificateDao.getById(origId)
                        if (original != null &&
                            (original.status == CertificateLifecycleStatus.ISSUED.name ||
                                original.status == CertificateLifecycleStatus.VOIDED.name)
                        ) {
                            certificateDao.update(
                                original.copy(
                                    status = CertificateLifecycleStatus.REPLACED.name,
                                    replacedByCertificateId = draftId,
                                    replacementReason = draft.replacementReason,
                                    updatedAt = nowMillis,
                                ),
                            )
                            auditHistoryDao.insert(
                                AuditHistoryEntity(
                                    entityType = "CERTIFICATE",
                                    entityId = origId,
                                    action = "REPLACED",
                                    summary = "Replaced by ${allocated.certificateNumber}: ${draft.replacementReason}",
                                    timestamp = nowMillis,
                                ),
                            )
                        }
                    }

                    auditHistoryDao.insert(
                        AuditHistoryEntity(
                            entityType = "CERTIFICATE",
                            entityId = draftId,
                            action = "ISSUED",
                            summary = "Issued ${type.id} as ${allocated.certificateNumber}",
                            timestamp = nowMillis,
                        ),
                    )
                    issuedEntity
                }
                committed = true
                toIssuedDetail(updatedEntity)
                    ?: throw IllegalStateException("Failed to read issued certificate snapshot.")
            } finally {
                if (stagedFile.exists()) {
                    stagedFile.delete()
                }
                if (!committed && finalFile.exists()) {
                    finalFile.delete()
                }
            }
        }
    }

    suspend fun voidCertificate(
        certificateId: Long,
        reason: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<Unit> = issuanceMutex.withLock {
        runCatching {
            val cleanReason = reason.trim()
            require(cleanReason.isNotEmpty()) { "A void reason is required." }

            db.withTransaction {
                val existing = certificateDao.getById(certificateId)
                    ?: throw IllegalStateException("Certificate not found.")
                require(existing.status == CertificateLifecycleStatus.ISSUED.name) {
                    "Only issued certificates can be voided."
                }
                certificateDao.update(
                    existing.copy(
                        status = CertificateLifecycleStatus.VOIDED.name,
                        voidReason = cleanReason,
                        voidedAt = nowMillis,
                        updatedAt = nowMillis,
                    ),
                )
                auditHistoryDao.insert(
                    AuditHistoryEntity(
                        entityType = "CERTIFICATE",
                        entityId = certificateId,
                        action = "VOIDED",
                        summary = "Voided ${existing.certificateNumber}: $cleanReason",
                        timestamp = nowMillis,
                    ),
                )
                Unit
            }
        }
    }

    suspend fun createReplacementDraft(
        originalCertificateId: Long,
        reason: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<Long> = issuanceMutex.withLock {
        runCatching {
            val cleanReason = reason.trim()
            require(cleanReason.isNotEmpty()) { "A replacement reason is required." }

            val original = certificateDao.getById(originalCertificateId)
                ?: throw IllegalStateException("Original certificate not found.")
            require(
                original.status == CertificateLifecycleStatus.ISSUED.name ||
                    original.status == CertificateLifecycleStatus.VOIDED.name,
            ) {
                "Only issued or voided certificates can be replaced."
            }

            val draft = CertificateEntity(
                certificateNumber = null,
                certificateType = original.certificateType,
                status = CertificateDraftStatus.DRAFT.name,
                instituteId = original.instituteId,
                departmentId = original.departmentId,
                doctorId = original.doctorId,
                patientId = original.patientId,
                parentCertificateId = original.id,
                replacedByCertificateId = null,
                payloadJson = original.payloadJson,
                replacementReason = cleanReason,
                createdAt = nowMillis,
                updatedAt = nowMillis,
            )
            val draftId = certificateDao.insert(draft)
            auditHistoryDao.insert(
                AuditHistoryEntity(
                    entityType = "CERTIFICATE_DRAFT",
                    entityId = draftId,
                    action = "REPLACEMENT_DRAFT_CREATED",
                    summary = "Created replacement draft for ${original.certificateNumber}: $cleanReason",
                    timestamp = nowMillis,
                ),
            )
            draftId
        }
    }

    suspend fun preparePdfForDisplayOrExport(certificateId: Long): Result<File> = runCatching {
        val entity = certificateDao.getById(certificateId)
            ?: throw IllegalStateException("Certificate not found.")
        val status = CertificateLifecycleStatus.fromStored(entity.status)
            ?: throw IllegalStateException("Invalid certificate status.")
        require(status.isIssuedFamily) { "Drafts do not have an issued PDF." }

        val preservedPath = entity.pdfPath
            ?: throw IllegalStateException("Preserved PDF path is missing.")
        val preservedFile = File(preservedPath)
        require(preservedFile.exists()) { "Preserved PDF file is missing from app storage." }

        if (status == CertificateLifecycleStatus.ISSUED) {
            return@runCatching preservedFile
        }

        // For VOIDED or REPLACED, generate a watermarked export copy without modifying original PDF bytes.
        val detail = toIssuedDetail(entity)
            ?: throw IllegalStateException("Snapshot data missing for watermarked export.")
        val payload = CertificatePayloadCodec.deserialize(detail.certificateType, entity.payloadJson).getOrNull()
        val watermark = if (status == CertificateLifecycleStatus.VOIDED) "VOIDED" else "REPLACED"
        val exportFile = File(context.cacheDir, "shared_pdfs/cert_${certificateId}_${status.name}.pdf")
        pdfGenerator.generateToFile(
            request = PdfGenerationRequest(
                certificateNumber = detail.entity.certificateNumber ?: "",
                certificateType = detail.certificateType,
                issuedAtMillis = detail.entity.issuedAt ?: detail.entity.updatedAt,
                paperSize = detail.paperSize,
                wordingText = detail.wordingText,
                payload = payload,
                patient = detail.patient,
                doctor = detail.doctor,
                institute = detail.institute,
                department = detail.department,
                config = detail.config,
                watermarkText = watermark,
            ),
            outputFile = exportFile,
        ).getOrThrow()
    }

    private suspend fun validateExtensionParentChain(
        draftId: Long,
        patientId: Long,
        parentId: Long,
    ) {
        require(parentId != draftId) { "A certificate cannot reference itself as its original leave parent." }
        val parent = certificateDao.getById(parentId)
            ?: throw IllegalStateException("Selected original certificate was not found.")
        require(parent.patientId == patientId) {
            "Selected original certificate belongs to a different patient."
        }
        require(parent.status == CertificateLifecycleStatus.ISSUED.name) {
            "Only currently issued Medical Leave or Medical Leave Extension certificates can be extended."
        }
        val parentType = parseCertificateType(parent.certificateType)
        require(
            parentType == CertificateType.MEDICAL_LEAVE ||
                parentType == CertificateType.MEDICAL_LEAVE_EXTENSION,
        ) {
            "Selected original certificate is not a Medical Leave or Medical Leave Extension certificate."
        }
        // Guard against circular or excessively deep parent chains
        val visited = mutableSetOf(draftId, parentId)
        var current = parent
        var hops = 0
        while (hops < 10) {
            hops++
            val pType = parseCertificateType(current.certificateType) ?: break
            val pPayload = CertificatePayloadCodec.deserialize(pType, current.payloadJson).getOrNull()
            val nextId = if (pPayload is MedicalLeaveExtensionPayload) pPayload.originalCertificateId else null
            if (nextId == null || nextId <= 0L) break
            require(visited.add(nextId)) { "Circular reference detected in medical leave extension chain." }
            current = certificateDao.getById(nextId) ?: break
        }
    }

    private suspend fun computeCumulativeLeaveDays(payload: MedicalLeaveExtensionPayload): Long? {
        val ranges = mutableListOf<Pair<java.time.LocalDate, java.time.LocalDate>>()
        fun addRange(startIso: String, endIso: String) {
            val s = runCatching { java.time.LocalDate.parse(startIso.trim()) }.getOrNull() ?: return
            val e = runCatching { java.time.LocalDate.parse(endIso.trim()) }.getOrNull() ?: return
            if (!e.isBefore(s)) ranges += s to e
        }
        addRange(payload.extendedLeaveStartDate, payload.extendedLeaveEndDate)
        var currentId = payload.originalCertificateId
        val visited = mutableSetOf<Long>()
        var hops = 0
        while (currentId != null && currentId > 0L && visited.add(currentId) && hops < 10) {
            hops++
            val parent = certificateDao.getById(currentId) ?: break
            val pType = parseCertificateType(parent.certificateType) ?: break
            val pPayload = CertificatePayloadCodec.deserialize(pType, parent.payloadJson).getOrNull()
            when (pPayload) {
                is MedicalLeavePayload -> {
                    addRange(pPayload.restStartDate, pPayload.restEndDate)
                    currentId = null
                }
                is MedicalLeaveExtensionPayload -> {
                    addRange(pPayload.extendedLeaveStartDate, pPayload.extendedLeaveEndDate)
                    currentId = pPayload.originalCertificateId
                }
                else -> currentId = null
            }
        }
        if (ranges.isEmpty() && payload.originalLeaveStartDate.isNotBlank() && payload.originalLeaveEndDate.isNotBlank()) {
            addRange(payload.originalLeaveStartDate, payload.originalLeaveEndDate)
        }
        if (ranges.isEmpty()) return null
        val sorted = ranges.sortedBy { it.first }
        var total = 0L
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (!s.isAfter(curEnd.plusDays(1))) {
                if (e.isAfter(curEnd)) curEnd = e
            } else {
                total += java.time.temporal.ChronoUnit.DAYS.between(curStart, curEnd) + 1L
                curStart = s
                curEnd = e
            }
        }
        total += java.time.temporal.ChronoUnit.DAYS.between(curStart, curEnd) + 1L
        return total
    }

    private fun snapshotAssetFile(sourcePath: String?, targetDir: File, prefix: String): String? {
        if (sourcePath.isNullOrBlank()) return null
        val src = File(sourcePath)
        if (!src.exists() || !src.isFile) return null
        targetDir.mkdirs()
        val ext = src.extension.ifBlank { "png" }
        val dest = File(targetDir, "$prefix.$ext")
        return runCatching {
            src.copyTo(dest, overwrite = true)
            dest.absolutePath
        }.getOrNull()
    }

    private fun toIssuedDetail(entity: CertificateEntity): IssuedCertificateDetail? {
        val status = CertificateLifecycleStatus.fromStored(entity.status) ?: return null
        if (!status.isIssuedFamily) return null
        val type = parseCertificateType(entity.certificateType) ?: return null
        val patient = PatientSnapshot.fromJson(entity.patientSnapshotJson) ?: return null
        val doctor = DoctorSnapshot.fromJson(entity.doctorSnapshotJson) ?: return null
        val institute = InstituteSnapshot.fromJson(entity.instituteSnapshotJson) ?: return null
        val department = DepartmentSnapshot.fromJson(entity.departmentSnapshotJson)
        val config = IssuanceConfigSnapshot.fromJson(entity.configSnapshotJson)
            ?: IssuanceConfigSnapshot(
                allocatedNumber = entity.certificateNumber ?: "",
                prefix = "CERTQ",
                includeYear = true,
                resetAnnually = true,
                paperSize = PdfPaperSize.A4.id,
            )
        val wording = entity.wordingText?.takeIf { it.isNotBlank() } ?: run {
            val payload = CertificatePayloadCodec.deserialize(type, entity.payloadJson)
                .getOrElse { defaultPayloadFor(type) }
            CertificateWordingRenderer.render(payload, patient, institute, doctor)
        }
        return IssuedCertificateDetail(
            entity = entity,
            certificateType = type,
            status = status,
            patient = patient,
            doctor = doctor,
            institute = institute,
            department = department,
            config = config,
            wordingText = wording,
            paperSize = PdfPaperSize.fromStored(entity.paperSize),
        )
    }
}
