package com.certq.core.data.repository

import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.PatientDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.validation.ParsedDobOrAge
import com.certq.core.domain.validation.PatientAddressCodec
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientRelationshipType
import com.certq.core.domain.validation.PatientValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

enum class PatientFilter(val label: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived"),
    ALL("All"),
}

data class PatientCertificateHistoryItem(
    val id: Long,
    val certificateNumber: String?,
    val certificateTypeLabel: String,
    val status: String,
    val instituteName: String,
    val doctorName: String,
    val timestampMillis: Long,
    val parentCertificateId: Long?,
    val replacedByCertificateId: Long?,
)

data class PatientDetailsData(
    val patient: PatientEntity,
    val linkedCertificateCount: Int,
    val certificateHistory: List<PatientCertificateHistoryItem>,
)

data class PatientDuplicateMatch(
    val patient: PatientEntity,
    val reason: String,
)

sealed interface PatientDeleteOutcome {
    data object Deleted : PatientDeleteOutcome
    data class BlockedByHistory(val certificateCount: Int) : PatientDeleteOutcome
    data object NotFound : PatientDeleteOutcome
}

@Singleton
class PatientRepository @Inject constructor(
    private val patientDao: PatientDao,
    private val certificateDao: CertificateDao,
    private val instituteDao: InstituteDao,
    private val doctorDao: DoctorDao,
    private val auditHistoryDao: AuditHistoryDao,
) {
    fun observePatients(
        query: String,
        filter: PatientFilter,
    ): Flow<List<PatientEntity>> {
        val cleanQuery = query.trim()
        return if (cleanQuery.isEmpty()) {
            when (filter) {
                PatientFilter.ACTIVE -> patientDao.observeActivePatients()
                PatientFilter.ARCHIVED -> patientDao.observeArchivedPatients()
                PatientFilter.ALL -> patientDao.observeAllPatients()
            }
        } else {
            when (filter) {
                PatientFilter.ACTIVE -> patientDao.searchActivePatients(cleanQuery)
                PatientFilter.ARCHIVED -> patientDao.searchArchivedPatients(cleanQuery)
                PatientFilter.ALL -> patientDao.searchAllPatients(cleanQuery)
            }
        }
    }

    fun observePatientDetails(patientId: Long): Flow<PatientDetailsData?> = combine(
        patientDao.observeById(patientId),
        certificateDao.observeByPatient(patientId),
    ) { patient, certificates ->
        patient?.let {
            val historyItems = certificates.map { cert -> mapCertificateHistoryItem(cert) }
            PatientDetailsData(
                patient = it,
                linkedCertificateCount = certificates.size,
                certificateHistory = historyItems,
            )
        }
    }

    suspend fun getPatient(patientId: Long): PatientEntity? = patientDao.getById(patientId)

    suspend fun checkPotentialDuplicates(
        fullName: String,
        primaryContact: String,
        dobOrAge: String,
        excludeId: Long? = null,
    ): List<PatientDuplicateMatch> {
        val normName = PatientValidator.normalizeName(fullName)
        val phoneDigits = PatientValidator.normalizePhoneDigits(primaryContact)
        val phoneTail = if (phoneDigits.length >= 10) phoneDigits.takeLast(10) else phoneDigits
        val parsedDob = PatientDobAgeHelper.parse(dobOrAge) as? ParsedDobOrAge.DateOfBirth

        val candidates = patientDao.getActivePatientsExcept(excludeId ?: -1L)
        val matches = mutableListOf<PatientDuplicateMatch>()
        for (candidate in candidates) {
            val candName = PatientValidator.normalizeName(candidate.fullName)
            val candDigits = PatientValidator.normalizePhoneDigits(candidate.primaryContact)
            val candTail = if (candDigits.length >= 10) candDigits.takeLast(10) else candDigits
            val candDob = PatientDobAgeHelper.parse(candidate.dobOrAge) as? ParsedDobOrAge.DateOfBirth

            val nameMatch = normName.isNotEmpty() && normName == candName
            val phoneMatch = phoneTail.length >= 7 && phoneTail == candTail
            val dobMatch = parsedDob != null && candDob != null && parsedDob.date == candDob.date

            val reason = when {
                nameMatch && phoneMatch && dobMatch -> "Matching name, primary contact, and date of birth"
                nameMatch && phoneMatch -> "Matching name and primary contact"
                nameMatch && dobMatch -> "Matching name and date of birth"
                phoneMatch -> "Matching primary contact number"
                else -> null
            }
            if (reason != null) {
                matches += PatientDuplicateMatch(patient = candidate, reason = reason)
            }
        }
        return matches
    }

    suspend fun savePatient(
        patientId: Long?,
        title: String,
        fullName: String,
        dobOrAge: String,
        primaryContact: String,
        identificationMark1: String,
        identificationMark2: String,
        gender: String?,
        address: String?,
        alternateContact: String?,
        relativeName: String? = null,
        relationshipType: PatientRelationshipType? = null,
        customRelationship: String? = null,
        street1: String? = null,
        street2: String? = null,
        city: String? = null,
        state: String? = null,
        pinCode: String? = null,
        country: String? = null,
    ): Long {
        val existing = patientId?.let { patientDao.getById(it) }
        val now = System.currentTimeMillis()

        val cleanRelativeName = relativeName?.trim()?.replace(Regex("\\s+"), " ")?.ifEmpty { null }
        val cleanRelationshipType = if (cleanRelativeName != null) relationshipType?.name else null
        val cleanCustomRelationship = if (cleanRelativeName != null && relationshipType == PatientRelationshipType.OTHER) {
            customRelationship?.trim()?.ifEmpty { null }
        } else {
            null
        }

        val cleanStreet1 = street1?.trim()?.ifEmpty { null }
        val cleanStreet2 = street2?.trim()?.ifEmpty { null }
        val cleanCity = city?.trim()?.ifEmpty { null }
        val cleanState = state?.trim()?.ifEmpty { null }
        val cleanPin = pinCode?.trim()?.ifEmpty { null }
        val cleanCountry = country?.trim()?.ifEmpty { null }
        val hasStructured = listOf(cleanStreet1, cleanStreet2, cleanCity, cleanState, cleanPin, cleanCountry)
            .any { it != null }
        val existingStructured = existing?.let { PatientAddressCodec.fromEntity(it) }
        val hasLegacyOnlyAddress = existing != null &&
            !existing.address.isNullOrBlank() &&
            (existingStructured == null || existingStructured.isEmpty)
        val isValidStructuredReplacement = cleanStreet1 != null

        val shouldPreserveLegacyOnly = hasLegacyOnlyAddress && (!hasStructured || !isValidStructuredReplacement)
        val shouldPersistStructured = hasStructured && !shouldPreserveLegacyOnly

        val resolvedCanonicalAddress = when {
            shouldPersistStructured -> PatientAddressCodec.formatCanonical(
                street1 = cleanStreet1.orEmpty(),
                street2 = cleanStreet2.orEmpty(),
                city = cleanCity.orEmpty(),
                state = cleanState.orEmpty(),
                pinCode = cleanPin.orEmpty(),
                country = cleanCountry.orEmpty(),
            ).ifEmpty { null }
            shouldPreserveLegacyOnly -> existing?.address
            else -> address?.trim()?.ifEmpty { null }
        }

        val entity = PatientEntity(
            id = existing?.id ?: 0L,
            title = title.trim(),
            fullName = fullName.trim().replace(Regex("\\s+"), " "),
            dobOrAge = dobOrAge.trim(),
            primaryContact = primaryContact.trim(),
            identificationMark1 = identificationMark1.trim(),
            identificationMark2 = identificationMark2.trim(),
            gender = gender?.trim()?.ifEmpty { null },
            address = resolvedCanonicalAddress,
            alternateContact = alternateContact?.trim()?.ifEmpty { null },
            relativeName = cleanRelativeName,
            relationshipType = cleanRelationshipType,
            customRelationship = cleanCustomRelationship,
            street1 = if (shouldPersistStructured) cleanStreet1 else null,
            street2 = if (shouldPersistStructured) cleanStreet2 else null,
            city = if (shouldPersistStructured) cleanCity else null,
            state = if (shouldPersistStructured) cleanState else null,
            pinCode = if (shouldPersistStructured) cleanPin else null,
            country = if (shouldPersistStructured) cleanCountry else null,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = patientDao.upsert(entity)
        val savedId = existing?.id ?: upsertResult
        if (savedId > 0L) {
            auditHistoryDao.insert(
                AuditHistoryEntity(
                    entityType = "PATIENT",
                    entityId = savedId,
                    action = if (existing == null) "CREATED" else "UPDATED",
                    summary = if (existing == null) {
                        "Registered local patient record"
                    } else {
                        "Updated local patient profile"
                    },
                ),
            )
        }
        return savedId
    }

    suspend fun archivePatient(patientId: Long): Boolean {
        val existing = patientDao.getById(patientId) ?: return false
        if (existing.isArchived) return true
        patientDao.upsert(
            existing.copy(
                isArchived = true,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "PATIENT",
                entityId = patientId,
                action = "ARCHIVED",
                summary = "Archived patient record",
            ),
        )
        return true
    }

    suspend fun restorePatient(patientId: Long): Boolean {
        val existing = patientDao.getById(patientId) ?: return false
        if (!existing.isArchived) return true
        patientDao.upsert(
            existing.copy(
                isArchived = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "PATIENT",
                entityId = patientId,
                action = "RESTORED",
                summary = "Restored archived patient record",
            ),
        )
        return true
    }

    suspend fun deletePatientIfSafe(patientId: Long): PatientDeleteOutcome {
        patientDao.getById(patientId) ?: return PatientDeleteOutcome.NotFound
        val linkedCerts = patientDao.countLinkedCertificates(patientId)
        if (linkedCerts > 0) {
            return PatientDeleteOutcome.BlockedByHistory(linkedCerts)
        }
        patientDao.deleteById(patientId)
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "PATIENT",
                entityId = patientId,
                action = "DELETED",
                summary = "Deleted patient record with no linked certificates",
            ),
        )
        return PatientDeleteOutcome.Deleted
    }

    private suspend fun mapCertificateHistoryItem(cert: CertificateEntity): PatientCertificateHistoryItem {
        val typeLabel = CertificateType.entries
            .firstOrNull { it.id.equals(cert.certificateType, ignoreCase = true) || it.name.equals(cert.certificateType, ignoreCase = true) }
            ?.displayName
            ?: cert.certificateType

        val instNameFromSnapshot = extractSnapshotField(cert.instituteSnapshotJson, "name")
        val instName = instNameFromSnapshot
            ?: instituteDao.getById(cert.instituteId)?.name
            ?: "Institute #${cert.instituteId}"

        val docNameFromSnapshot = extractSnapshotField(cert.doctorSnapshotJson, "fullName")
        val docName = docNameFromSnapshot
            ?: doctorDao.getById(cert.doctorId)?.fullName
            ?: "Doctor #${cert.doctorId}"

        return PatientCertificateHistoryItem(
            id = cert.id,
            certificateNumber = cert.certificateNumber,
            certificateTypeLabel = typeLabel,
            status = cert.status,
            instituteName = instName,
            doctorName = docName,
            timestampMillis = cert.issuedAt ?: cert.updatedAt,
            parentCertificateId = cert.parentCertificateId,
            replacedByCertificateId = cert.replacedByCertificateId,
        )
    }

    private fun extractSnapshotField(json: String?, key: String): String? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            obj.optString(key).takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
