package com.certq.core.data.repository

import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.PatientDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.CertificatePayloadCodec
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.defaultPayloadFor
import com.certq.core.domain.model.parseCertificateType
import com.certq.core.domain.validation.CertificateValidationResult
import com.certq.core.domain.validation.CertificateValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class DraftListFilter(val label: String) {
    ACTIVE("Active Drafts"),
    READY("Ready for Review"),
    ARCHIVED("Archived"),
    ALL("All Drafts"),
}

data class CertificateDraftSummary(
    val id: Long,
    val certificateType: CertificateType,
    val status: CertificateDraftStatus,
    val patientName: String,
    val instituteName: String,
    val doctorName: String,
    val updatedAt: Long,
)

data class CertificateDraftDetails(
    val entity: CertificateEntity,
    val certificateType: CertificateType,
    val draftStatus: CertificateDraftStatus,
    val payload: CertificatePayload,
    val patient: PatientEntity?,
    val doctor: DoctorEntity?,
    val institute: InstituteEntity?,
    val department: DepartmentEntity?,
    val validation: CertificateValidationResult,
)

sealed interface DraftDeleteOutcome {
    data object Deleted : DraftDeleteOutcome
    data object BlockedIssuedRecord : DraftDeleteOutcome
    data object NotFound : DraftDeleteOutcome
}

@Singleton
class CertificateDraftRepository @Inject constructor(
    private val certificateDao: CertificateDao,
    private val patientDao: PatientDao,
    private val doctorDao: DoctorDao,
    private val instituteDao: InstituteDao,
    private val departmentDao: DepartmentDao,
    private val auditHistoryDao: AuditHistoryDao,
) {
    fun observeDrafts(
        query: String,
        filter: DraftListFilter,
    ): Flow<List<CertificateDraftSummary>> = combine(
        certificateDao.observeDrafts(),
        patientDao.observeAllPatients(),
        instituteDao.observeActiveInstitutes(),
        doctorDao.observeActiveDoctors(),
    ) { drafts, patients, institutes, doctors ->
        val patientMap = patients.associateBy { it.id }
        val instituteMap = institutes.associateBy { it.id }
        val doctorMap = doctors.associateBy { it.id }
        val cleanQuery = query.trim().lowercase(Locale.ROOT)

        drafts.mapNotNull { entity ->
            val type = parseCertificateType(entity.certificateType) ?: return@mapNotNull null
            val status = CertificateDraftStatus.fromStored(entity.status) ?: return@mapNotNull null
            val matchesFilter = when (filter) {
                DraftListFilter.ACTIVE -> status == CertificateDraftStatus.DRAFT || status == CertificateDraftStatus.READY_FOR_REVIEW
                DraftListFilter.READY -> status == CertificateDraftStatus.READY_FOR_REVIEW
                DraftListFilter.ARCHIVED -> status == CertificateDraftStatus.ARCHIVED_DRAFT
                DraftListFilter.ALL -> true
            }
            if (!matchesFilter) return@mapNotNull null

            val patient = patientMap[entity.patientId]
            val patientName = patient?.let { "${it.title} ${it.fullName}".trim() }
                ?: "Patient #${entity.patientId}"
            val instituteName = instituteMap[entity.instituteId]?.name
                ?: instituteDao.getById(entity.instituteId)?.name
                ?: "Institute #${entity.instituteId}"
            val doctorName = doctorMap[entity.doctorId]?.fullName
                ?: doctorDao.getById(entity.doctorId)?.fullName
                ?: "Doctor #${entity.doctorId}"

            if (cleanQuery.isNotEmpty()) {
                val searchable = "$patientName ${type.displayName} $instituteName $doctorName"
                    .lowercase(Locale.ROOT)
                if (!searchable.contains(cleanQuery)) return@mapNotNull null
            }

            CertificateDraftSummary(
                id = entity.id,
                certificateType = type,
                status = status,
                patientName = patientName,
                instituteName = instituteName,
                doctorName = doctorName,
                updatedAt = entity.updatedAt,
            )
        }
    }

    fun observeDraftDetails(draftId: Long): Flow<CertificateDraftDetails?> =
        certificateDao.observeById(draftId).map { entity ->
            if (entity == null) return@map null
            val type = parseCertificateType(entity.certificateType) ?: return@map null
            val status = CertificateDraftStatus.fromStored(entity.status) ?: return@map null
            val payload = CertificatePayloadCodec.deserialize(type, entity.payloadJson)
                .getOrElse { defaultPayloadFor(type) }
            val patient = patientDao.getById(entity.patientId)
            val doctor = doctorDao.getById(entity.doctorId)
            val institute = instituteDao.getById(entity.instituteId)
            val department = entity.departmentId?.let { departmentDao.getById(it) }
            val validation = CertificateValidator.validate(
                patientId = patient?.id,
                doctorId = doctor?.id,
                instituteId = institute?.id,
                payload = payload,
            )
            CertificateDraftDetails(
                entity = entity,
                certificateType = type,
                draftStatus = status,
                payload = payload,
                patient = patient,
                doctor = doctor,
                institute = institute,
                department = department,
                validation = validation,
            )
        }

    fun observeIssuedForPatient(patientId: Long): Flow<List<CertificateEntity>> =
        certificateDao.observeIssuedForPatient(patientId).map { list ->
            list.filter { entity ->
                val type = parseCertificateType(entity.certificateType)
                type == CertificateType.MEDICAL_LEAVE || type == CertificateType.MEDICAL_LEAVE_EXTENSION
            }
        }

    suspend fun createDraft(
        certificateType: CertificateType,
        patientId: Long,
        doctorId: Long,
        instituteId: Long,
        departmentId: Long?,
    ): Result<Long> = runCatching {
        val patient = patientDao.getById(patientId)
            ?: throw IllegalArgumentException("Selected patient does not exist.")
        require(!patient.isArchived) { "Archived patients cannot be selected for new certificate drafts." }

        val institute = instituteDao.getById(instituteId)
            ?: throw IllegalArgumentException("Selected institute does not exist.")
        require(!institute.isArchived) { "Archived institutes cannot be used for new certificate drafts." }

        val doctor = doctorDao.getById(doctorId)
            ?: throw IllegalArgumentException("Selected doctor does not exist.")
        require(!doctor.isArchived && doctor.isActive) { "Selected doctor is inactive or archived." }

        val association = doctorDao.getAssociation(doctorId, instituteId)
            ?: throw IllegalArgumentException("Selected doctor is not associated with the selected institute.")
        require(association.isActive) { "Doctor-institute association is inactive." }

        val resolvedDepartmentId = departmentId ?: association.departmentId
        if (resolvedDepartmentId != null) {
            val dept = departmentDao.getById(resolvedDepartmentId)
                ?: throw IllegalArgumentException("Selected department does not exist.")
            require(!dept.isArchived && dept.instituteId == instituteId) {
                "Department does not belong to the selected institute."
            }
        }

        val initialPayload = defaultPayloadFor(certificateType)
        val now = System.currentTimeMillis()
        val entity = CertificateEntity(
            certificateNumber = null,
            certificateType = certificateType.id,
            status = CertificateDraftStatus.DRAFT.name,
            instituteId = instituteId,
            departmentId = resolvedDepartmentId,
            doctorId = doctorId,
            patientId = patientId,
            parentCertificateId = null,
            replacedByCertificateId = null,
            payloadJson = CertificatePayloadCodec.serialize(initialPayload),
            createdAt = now,
            updatedAt = now,
        )
        val draftId = certificateDao.insert(entity)
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "CERTIFICATE_DRAFT",
                entityId = draftId,
                action = "CREATED",
                summary = "Created ${certificateType.id} draft",
            ),
        )
        draftId
    }

    suspend fun saveDraftContent(
        draftId: Long,
        payload: CertificatePayload,
        markReadyForReview: Boolean = false,
    ): Result<CertificateDraftStatus> = runCatching {
        val existing = certificateDao.getById(draftId)
            ?: throw IllegalStateException("Certificate draft not found.")
        val currentStatus = CertificateDraftStatus.fromStored(existing.status)
            ?: throw IllegalStateException("Issued or voided certificates cannot be edited as drafts.")
        require(currentStatus.isEditable) { "Archived drafts must be restored before editing." }

        val expectedType = parseCertificateType(existing.certificateType)
            ?: throw IllegalStateException("Unknown certificate type.")
        require(payload.type == expectedType) {
            "Cannot change certificate type of an existing draft."
        }

        val validation = CertificateValidator.validate(
            patientId = existing.patientId,
            doctorId = existing.doctorId,
            instituteId = existing.instituteId,
            payload = payload,
        )
        val nextStatus = if (markReadyForReview && validation.isValid) {
            CertificateDraftStatus.READY_FOR_REVIEW
        } else {
            CertificateDraftStatus.DRAFT
        }

        val parentId = (payload as? MedicalLeaveExtensionPayload)?.originalCertificateId
            ?.takeIf { it > 0L }

        val updated = existing.copy(
            status = nextStatus.name,
            parentCertificateId = parentId,
            payloadJson = CertificatePayloadCodec.serialize(payload),
            updatedAt = System.currentTimeMillis(),
            // Explicitly preserve certificateNumber = null, issuedAt = null, and original associations.
            certificateNumber = null,
            issuedAt = null,
        )
        certificateDao.update(updated)
        nextStatus
    }

    suspend fun archiveDraft(draftId: Long): Result<Unit> = runCatching {
        val existing = certificateDao.getById(draftId)
            ?: throw IllegalStateException("Draft not found.")
        val status = CertificateDraftStatus.fromStored(existing.status)
            ?: throw IllegalStateException("Only drafts can be archived as drafts.")
        if (status == CertificateDraftStatus.ARCHIVED_DRAFT) return@runCatching
        certificateDao.update(
            existing.copy(
                status = CertificateDraftStatus.ARCHIVED_DRAFT.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "CERTIFICATE_DRAFT",
                entityId = draftId,
                action = "ARCHIVED",
                summary = "Archived certificate draft",
            ),
        )
    }

    suspend fun restoreDraft(draftId: Long): Result<Unit> = runCatching {
        val existing = certificateDao.getById(draftId)
            ?: throw IllegalStateException("Draft not found.")
        val status = CertificateDraftStatus.fromStored(existing.status)
            ?: throw IllegalStateException("Only drafts can be restored.")
        if (status != CertificateDraftStatus.ARCHIVED_DRAFT) return@runCatching
        certificateDao.update(
            existing.copy(
                status = CertificateDraftStatus.DRAFT.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteDraftSafely(draftId: Long): DraftDeleteOutcome {
        val existing = certificateDao.getById(draftId) ?: return DraftDeleteOutcome.NotFound
        if (!CertificateDraftStatus.isDraftStatus(existing.status)) {
            return DraftDeleteOutcome.BlockedIssuedRecord
        }
        val deletedRows = certificateDao.deleteDraftById(draftId)
        if (deletedRows > 0) {
            auditHistoryDao.insert(
                AuditHistoryEntity(
                    entityType = "CERTIFICATE_DRAFT",
                    entityId = draftId,
                    action = "DELETED",
                    summary = "Deleted unfinished certificate draft",
                ),
            )
            return DraftDeleteOutcome.Deleted
        }
        return DraftDeleteOutcome.NotFound
    }
}
