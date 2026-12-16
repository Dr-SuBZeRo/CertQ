package com.certq.core.data.repository

import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.NumberingConfigDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.preferences.OnboardingPreferencesState
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.SetupValidators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

data class SetupSummaryState(
    val prefs: OnboardingPreferencesState = OnboardingPreferencesState(),
    val primaryDoctor: DoctorEntity? = null,
    val primaryInstitute: InstituteEntity? = null,
    val numberingConfig: CertificateNumberingConfigEntity? = null,
    val isReadyToIssue: Boolean = false,
)

@Singleton
class SetupRepositoryImpl @Inject constructor(
    private val prefsDataStore: OnboardingPreferencesDataStore,
    private val doctorDao: DoctorDao,
    private val instituteDao: InstituteDao,
    private val numberingConfigDao: NumberingConfigDao,
    private val auditHistoryDao: AuditHistoryDao,
) {
    val setupState: Flow<SetupSummaryState> = combine(
        prefsDataStore.state,
        doctorDao.observeActiveDoctors(),
        instituteDao.observeActiveInstitutes(),
    ) { prefs, doctors, institutes ->
        val activeDocId = prefs.activeDoctorId
        val doctor = activeDocId?.let { id -> doctors.firstOrNull { it.id == id } }
        val activeId = prefs.activeInstituteId
        val institute = activeId?.let { id -> institutes.firstOrNull { it.id == id } }
        val numbering = institute?.let { numberingConfigDao.getForInstitute(it.id) }
        val ready = doctor != null && institute != null && SetupValidators.canIssueCertificates(
            doctorFullName = doctor.fullName,
            doctorQualification = doctor.qualification,
            doctorMedicalCouncil = doctor.medicalCouncil,
            doctorRegistrationNumber = doctor.registrationNumber,
            instituteName = institute.name,
            instituteAddress = institute.address,
            instituteContact = institute.contactNumber,
        )
        SetupSummaryState(
            prefs = prefs,
            primaryDoctor = doctor,
            primaryInstitute = institute,
            numberingConfig = numbering,
            isReadyToIssue = ready,
        )
    }

    suspend fun setCurrentStep(step: OnboardingStep) = prefsDataStore.setCurrentStep(step)

    suspend fun exploreBeforeFinishingSetup() {
        prefsDataStore.setHasEnteredApp(true)
    }

    /**
     * Persists partial or complete doctor profile directly to Room (single authoritative source).
     */
    suspend fun saveDoctorDraft(
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncil: String,
        registrationNumber: String,
        hprId: String,
        contact: String,
        recordAudit: Boolean = false,
    ) {
        val existing = doctorDao.getPrimaryDoctor()
        val now = System.currentTimeMillis()
        val entity = DoctorEntity(
            id = existing?.id ?: 0L,
            fullName = fullName,
            qualification = qualification,
            specialization = specialization.ifBlank { null },
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            hprId = hprId.ifBlank { null },
            contactNumber = contact.ifBlank { null },
            signatureMode = existing?.signatureMode ?: SignatureMode.MANUAL_PRINT_AND_SIGN.name,
            signatureAssetPath = existing?.signatureAssetPath,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = doctorDao.upsert(entity)
        val doctorId = existing?.id ?: upsertResult
        if (existing == null && doctorId > 0L) {
            prefsDataStore.setActiveDoctorId(doctorId)
        }
        if (recordAudit && doctorId > 0L) {
            auditHistoryDao.insert(
                AuditHistoryEntity(
                    entityType = "DOCTOR",
                    entityId = doctorId,
                    action = if (existing == null) "CREATED" else "UPDATED",
                    summary = "Saved primary doctor profile",
                ),
            )
        }
    }

    /**
     * Persists partial or complete institute profile directly to Room (single authoritative source).
     */
    suspend fun saveInstituteDraft(
        name: String,
        address: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
        recordAudit: Boolean = false,
    ) {
        val existing = instituteDao.getPrimaryInstitute()
        val now = System.currentTimeMillis()
        val entity = InstituteEntity(
            id = existing?.id ?: 0L,
            name = name,
            address = address,
            contactNumber = contact,
            hfrId = hfrId.ifBlank { null },
            ceaNumber = ceaNumber.ifBlank { null },
            email = email.ifBlank { null },
            website = website.ifBlank { null },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = instituteDao.upsert(entity)
        val instituteId = existing?.id ?: upsertResult
        if (existing == null && instituteId > 0L) {
            prefsDataStore.setActiveInstituteId(instituteId)
        }
        val primaryDoctor = doctorDao.getPrimaryDoctor()
        if (primaryDoctor != null && instituteId > 0L) {
            doctorDao.upsertAssociation(
                DoctorInstituteAssociationEntity(
                    doctorId = primaryDoctor.id,
                    instituteId = instituteId,
                    departmentId = null,
                    isPrimary = true,
                    isActive = true,
                ),
            )
        }
        if (recordAudit && instituteId > 0L) {
            auditHistoryDao.insert(
                AuditHistoryEntity(
                    entityType = "INSTITUTE",
                    entityId = instituteId,
                    action = if (existing == null) "CREATED" else "UPDATED",
                    summary = "Saved primary institute profile",
                ),
            )
        }
    }

    suspend fun saveSignatureStep(mode: SignatureMode) {
        prefsDataStore.saveSignatureMode(mode)
        val existing = doctorDao.getPrimaryDoctor()
        if (existing != null) {
            doctorDao.upsert(
                existing.copy(
                    signatureMode = mode.name,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun saveNumberingStep(
        prefix: String,
        includeYear: Boolean,
        resetAnnually: Boolean,
    ) {
        val cleanPrefix = prefix.trim().ifEmpty { "CERTQ" }
        val institute = instituteDao.getPrimaryInstitute()
        if (institute != null) {
            val existing = numberingConfigDao.getForInstitute(institute.id)
            numberingConfigDao.upsertForInstitute(
                CertificateNumberingConfigEntity(
                    id = existing?.id ?: 0L,
                    instituteId = institute.id,
                    prefix = cleanPrefix,
                    nextSequence = existing?.nextSequence ?: 1L,
                    includeYear = includeYear,
                    resetAnnually = resetAnnually,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun saveSecurityPreferencesStep(
        appLockPreferred: Boolean,
        biometricPreferred: Boolean,
        backupAcknowledged: Boolean,
    ) {
        prefsDataStore.saveSecurityPreferences(
            appLockPreferred = appLockPreferred,
            biometricPreferred = biometricPreferred,
            backupAcknowledged = backupAcknowledged,
        )
    }

    suspend fun completeOnboarding() {
        prefsDataStore.markOnboardingCompleted()
    }
}
