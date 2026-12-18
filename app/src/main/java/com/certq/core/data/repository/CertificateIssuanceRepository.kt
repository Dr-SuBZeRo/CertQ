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
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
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

            val cumulativeDays = if (payload is MedicalLeaveExtensionPayload) {
                verifyAndComputeExtensionChain(
                    draftId = draftId,
                    patientId = patient.id,
                    payload = payload,
                )
            } else {
                null
            }
            val patientSnap = PatientSnapshot.fromEntity(patient)
            val doctorSnap = DoctorSnapshot.fromEntity(doctor)
            val instituteSnap = InstituteSnapshot.fromEntity(institute)
            val departmentSnap = department?.let { DepartmentSnapshot.fromEntity(it) }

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

    private suspend fun verifyAndComputeExtensionChain(
        draftId: Long,
        patientId: Long,
        payload: MedicalLeaveExtensionPayload,
    ): Long? {
        val extStart = parseIsoDateOrThrow(payload.extendedLeaveStartDate, "Extended leave start date is invalid.")
        val extEnd = parseIsoDateOrThrow(payload.extendedLeaveEndDate, "Extended leave end date is invalid.")
        require(!extEnd.isBefore(extStart)) { "Extended leave end date cannot precede start date." }

        val parentId = payload.originalCertificateId
        if (parentId == null) {
            // External reference: never fabricate or traverse an internal chain, and do not claim a verified cumulative total.
            require(payload.originalRootCertificateId == null) {
                "External certificate references cannot carry an internal root certificate ID."
            }
            require(payload.originalCertificateReference.trim().isNotEmpty()) {
                "Original certificate reference is required."
            }
            return null
        }

        require(parentId > 0L && parentId != draftId) {
            "A certificate cannot reference itself as its original leave parent."
        }

        val intervals = mutableListOf<Pair<LocalDate, LocalDate>>()
        intervals += extStart to extEnd

        val visited = mutableSetOf(draftId)
        var currentId: Long? = parentId
        var hops = 0
        var immediateParent: CertificateEntity? = null
        var immediateParentDates: Pair<LocalDate, LocalDate>? = null
        var rootEntity: CertificateEntity? = null
        var rootDates: Pair<LocalDate, LocalDate>? = null
        data class ExtensionAncestorStep(
            val entity: CertificateEntity,
            val payload: MedicalLeaveExtensionPayload,
            val start: LocalDate,
            val end: LocalDate,
        )
        val extensionAncestors = mutableListOf<ExtensionAncestorStep>()

        while (currentId != null) {
            hops++
            require(hops <= MAX_EXTENSION_CHAIN_DEPTH) {
                "Medical leave extension chain exceeds the maximum supported depth of $MAX_EXTENSION_CHAIN_DEPTH."
            }
            require(visited.add(currentId)) {
                "Circular reference detected in medical leave extension chain."
            }

            val entity = certificateDao.getById(currentId)
                ?: throw IllegalStateException("Referenced parent or ancestor certificate (#$currentId) was not found.")
            require(entity.patientId == patientId) {
                "Referenced parent or ancestor certificate belongs to a different patient."
            }
            require(entity.status == CertificateLifecycleStatus.ISSUED.name) {
                "Only currently issued Medical Leave or Medical Leave Extension certificates can be extended."
            }
            val certNo = entity.certificateNumber?.trim()
            require(!certNo.isNullOrEmpty()) {
                "Referenced parent or ancestor certificate (#$currentId) has no allocated certificate number."
            }
            val entityType = parseCertificateType(entity.certificateType)
                ?: throw IllegalStateException("Unknown certificate type on ancestor #$currentId.")
            require(
                entityType == CertificateType.MEDICAL_LEAVE ||
                    entityType == CertificateType.MEDICAL_LEAVE_EXTENSION,
            ) {
                "Referenced parent or ancestor certificate (#$currentId) is not a Medical Leave or Medical Leave Extension."
            }

            val decoded = CertificatePayloadCodec.deserialize(entityType, entity.payloadJson).getOrElse {
                throw IllegalStateException("Ancestor certificate (#$currentId) has an invalid or undecodable payload.")
            }

            when (decoded) {
                is MedicalLeavePayload -> {
                    val start = parseIsoDateOrThrow(decoded.restStartDate, "Ancestor #$currentId has an invalid leave start date.")
                    val end = parseIsoDateOrThrow(decoded.restEndDate, "Ancestor #$currentId has an invalid leave end date.")
                    require(!end.isBefore(start)) { "Ancestor #$currentId has an inverted leave date range." }
                    intervals += start to end
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = start to end
                    }
                    rootEntity = entity
                    rootDates = start to end
                    currentId = null
                }
                is MedicalLeaveExtensionPayload -> {
                    val start = parseIsoDateOrThrow(decoded.extendedLeaveStartDate, "Ancestor #$currentId has an invalid extended start date.")
                    val end = parseIsoDateOrThrow(decoded.extendedLeaveEndDate, "Ancestor #$currentId has an invalid extended end date.")
                    require(!end.isBefore(start)) { "Ancestor #$currentId has an inverted extended date range." }
                    intervals += start to end
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = start to end
                    }
                    extensionAncestors += ExtensionAncestorStep(entity, decoded, start, end)
                    val nextParentId = decoded.originalCertificateId
                    require(nextParentId != null && nextParentId > 0L) {
                        "Extension ancestor #$currentId does not trace back to an internal Medical Leave certificate."
                    }
                    currentId = nextParentId
                }
                else -> throw IllegalStateException("Unsupported ancestor payload type on #$currentId.")
            }
        }

        val immParent = immediateParent
            ?: throw IllegalStateException("Immediate parent certificate could not be verified.")
        val (immStart, immEnd) = immediateParentDates
            ?: throw IllegalStateException("Immediate parent leave dates could not be verified.")
        val root = rootEntity
            ?: throw IllegalStateException("Extension chain did not terminate at an issued Medical Leave certificate.")
        val (rootStart, rootEnd) = rootDates
            ?: throw IllegalStateException("Original Medical Leave dates could not be verified.")
        val rootCertNo = root.certificateNumber?.trim()
            ?: throw IllegalStateException("Root Medical Leave certificate has no certificate number.")
        val rootStartIso = rootStart.toString()
        val rootEndIso = rootEnd.toString()

        // Verify every historical extension ancestor's own parent and root metadata
        extensionAncestors.forEachIndexed { idx, step ->
            val nextParentEntity: CertificateEntity
            val nextStart: LocalDate
            val nextEnd: LocalDate
            if (idx + 1 < extensionAncestors.size) {
                val nextStep = extensionAncestors[idx + 1]
                nextParentEntity = nextStep.entity
                nextStart = nextStep.start
                nextEnd = nextStep.end
            } else {
                nextParentEntity = root
                nextStart = rootStart
                nextEnd = rootEnd
            }
            val ancId = step.entity.id
            val ancPayload = step.payload
            require(ancPayload.originalCertificateId == nextParentEntity.id) {
                "Historical extension #$ancId parent ID mismatch."
            }
            require(ancPayload.originalCertificateReference.trim() == nextParentEntity.certificateNumber?.trim()) {
                "Historical extension #$ancId parent certificate reference mismatch."
            }
            require(ancPayload.parentLeaveStartDate.trim() == nextStart.toString()) {
                "Historical extension #$ancId immediate-parent start date mismatch."
            }
            require(ancPayload.parentLeaveEndDate.trim() == nextEnd.toString()) {
                "Historical extension #$ancId immediate-parent end date mismatch."
            }
            require(ancPayload.originalRootCertificateId == root.id) {
                "Historical extension #$ancId original root ID mismatch."
            }
            require(ancPayload.originalRootCertificateReference.trim() == rootCertNo) {
                "Historical extension #$ancId original root certificate reference mismatch."
            }
            require(ancPayload.originalLeaveStartDate.trim() == rootStartIso) {
                "Historical extension #$ancId original leave start date mismatch."
            }
            require(ancPayload.originalLeaveEndDate.trim() == rootEndIso) {
                "Historical extension #$ancId original leave end date mismatch."
            }
        }

        // Verify submitted draft payload against authoritative database records (no null/blank exemptions)
        require(payload.originalCertificateReference.trim() == immParent.certificateNumber?.trim()) {
            "Submitted parent certificate reference does not match the selected parent's certificate number."
        }
        val immStartIso = immStart.toString()
        val immEndIso = immEnd.toString()
        require(payload.parentLeaveStartDate.trim() == immStartIso) {
            "Submitted immediate parent start date does not match the parent certificate record."
        }
        require(payload.parentLeaveEndDate.trim() == immEndIso) {
            "Submitted immediate parent end date does not match the parent certificate record."
        }
        require(payload.effectiveParentLeaveEndDate() == immEndIso) {
            "Effective parent leave end date does not match the authoritative parent certificate."
        }
        require(payload.originalRootCertificateId == root.id) {
            "Submitted original root certificate ID does not match the verified root Medical Leave certificate."
        }
        require(payload.originalRootCertificateReference.trim() == rootCertNo) {
            "Submitted original root certificate reference does not match the verified root Medical Leave certificate."
        }
        require(payload.originalLeaveStartDate.trim() == rootStartIso) {
            "Submitted original leave start date does not match the root Medical Leave certificate."
        }
        require(payload.originalLeaveEndDate.trim() == rootEndIso) {
            "Submitted original leave end date does not match the root Medical Leave certificate."
        }

        // Re-check gap/overlap acknowledgement against authoritative immediate parent & root records
        val timing = com.certq.core.domain.validation.CertificateValidator.analyzeExtensionTiming(immEndIso, extStart.toString())
        if (timing == com.certq.core.domain.validation.ExtensionTimingStatus.GAP ||
            timing == com.certq.core.domain.validation.ExtensionTimingStatus.OVERLAP
        ) {
            require(
                payload.isGapOrOverlapAcknowledgedForCurrentDates() &&
                    payload.acknowledgedParentCertificateId == immParent.id &&
                    payload.acknowledgedParentReference == immParent.certificateNumber?.trim() &&
                    payload.acknowledgedRootCertificateId == root.id &&
                    payload.acknowledgedRootReference == rootCertNo,
            ) {
                "Doctor acknowledgement of the leave gap or overlap with parent ${immParent.certificateNumber} is required."
            }
        }

        return mergeAndCountInclusiveDays(intervals)
    }

    private fun mergeAndCountInclusiveDays(intervals: List<Pair<LocalDate, LocalDate>>): Long {
        if (intervals.isEmpty()) return 0L
        val sorted = intervals.sortedBy { it.first }
        var total = 0L
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (!s.isAfter(curEnd.plusDays(1L))) {
                if (e.isAfter(curEnd)) curEnd = e
            } else {
                val span = Math.addExact(ChronoUnit.DAYS.between(curStart, curEnd), 1L)
                total = Math.addExact(total, span)
                curStart = s
                curEnd = e
            }
        }
        val lastSpan = Math.addExact(ChronoUnit.DAYS.between(curStart, curEnd), 1L)
        return Math.addExact(total, lastSpan)
    }

    private fun parseIsoDateOrThrow(raw: String, errorMsg: String): LocalDate =
        runCatching { LocalDate.parse(raw.trim()) }.getOrElse {
            throw IllegalStateException(errorMsg)
        }

    companion object {
        const val MAX_EXTENSION_CHAIN_DEPTH = 10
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
