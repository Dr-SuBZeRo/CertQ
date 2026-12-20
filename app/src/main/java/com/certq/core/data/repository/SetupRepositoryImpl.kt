package com.certq.core.data.repository

import androidx.room.withTransaction
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.NumberingConfigDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.preferences.OnboardingPreferencesState
import com.certq.core.domain.model.AddressFormatter
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.SetupValidators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class SetupSummaryState(
    val prefs: OnboardingPreferencesState = OnboardingPreferencesState(),
    val primaryDoctor: DoctorEntity? = null,
    val primaryInstitute: InstituteEntity? = null,
    val availableInstitutes: List<InstituteEntity> = emptyList(),
    val selectedInstituteDepartments: List<DepartmentEntity> = emptyList(),
    val activeAssociation: DoctorInstituteAssociationEntity? = null,
    val associatedDepartment: DepartmentEntity? = null,
    val numberingConfig: CertificateNumberingConfigEntity? = null,
    val isReadyToIssue: Boolean = false,
) {
    val hasActiveAssociation: Boolean
        get() = activeAssociation != null && activeAssociation.isActive
}

@Singleton
class SetupRepositoryImpl @Inject constructor(
    private val prefsDataStore: OnboardingPreferencesDataStore,
    private val doctorDao: DoctorDao,
    private val instituteDao: InstituteDao,
    private val departmentDao: DepartmentDao,
    private val numberingConfigDao: NumberingConfigDao,
    private val auditHistoryDao: AuditHistoryDao,
    private val organizationRepository: OrganizationRepository,
    private val doctorRepository: DoctorRepository,
    private val db: CertQDatabase,
) {
    val setupState: Flow<SetupSummaryState> = combine(
        prefsDataStore.state,
        doctorDao.observeActiveDoctors(),
        instituteDao.observeActiveInstitutes(),
    ) { prefs, doctors, institutes ->
        val activeDocId = prefs.activeDoctorId
        val doctor = activeDocId?.let { id -> doctors.firstOrNull { it.id == id } }
        val activeInstId = prefs.activeInstituteId
        val institute = activeInstId?.let { id -> institutes.firstOrNull { it.id == id } }
        val departments = institute?.let { departmentDao.observeByInstitute(it.id).first() }.orEmpty()
        val association = if (doctor != null && institute != null) {
            doctorDao.getAssociation(doctor.id, institute.id)
        } else {
            null
        }
        val associatedDept = association?.departmentId?.let { deptId ->
            departments.firstOrNull { it.id == deptId } ?: departmentDao.getById(deptId)?.takeIf {
                !it.isArchived && it.instituteId == institute?.id
            }
        }
        val numbering = institute?.let { numberingConfigDao.getForInstitute(it.id) }
        val ready = doctor != null &&
            institute != null &&
            association != null &&
            association.isActive &&
            SetupValidators.canIssueCertificates(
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
            availableInstitutes = institutes,
            selectedInstituteDepartments = departments,
            activeAssociation = association,
            associatedDepartment = associatedDept,
            numberingConfig = numbering,
            isReadyToIssue = ready,
        )
    }

    suspend fun setCurrentStep(step: OnboardingStep) = prefsDataStore.setCurrentStep(step)

    suspend fun exploreBeforeFinishingSetup() {
        prefsDataStore.setHasEnteredApp(true)
    }

    suspend fun selectInstituteForOnboarding(instituteId: Long): Result<Unit> {
        val institute = instituteDao.getById(instituteId)
            ?: return Result.failure(IllegalArgumentException("Selected institute could not be found."))
        if (institute.isArchived) {
            return Result.failure(IllegalArgumentException("Selected institute is archived."))
        }
        prefsDataStore.setActiveInstituteId(institute.id)
        return Result.success(Unit)
    }

    /**
     * Persists partial or complete institute profile directly to Room (single authoritative source).
     * Updates the currently selected onboarding institute in place rather than creating duplicates.
     */
    suspend fun saveInstituteDraft(
        name: String,
        address: String = "",
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
        streetAddressLine1: String = "",
        streetAddressLine2: String = "",
        city: String = "",
        stateOrProvince: String = "",
        postalCode: String = "",
        country: String = "",
        recordAudit: Boolean = false,
    ): Long {
        val prefs = prefsDataStore.state.first()
        val existing = prefs.activeInstituteId?.let { instituteDao.getById(it) }
            ?: instituteDao.getPrimaryInstitute()

        val hasUserInput = name.isNotBlank() ||
            address.isNotBlank() ||
            streetAddressLine1.isNotBlank() ||
            streetAddressLine2.isNotBlank() ||
            city.isNotBlank() ||
            stateOrProvince.isNotBlank() ||
            postalCode.isNotBlank() ||
            contact.isNotBlank() ||
            hfrId.isNotBlank() ||
            ceaNumber.isNotBlank() ||
            email.isNotBlank() ||
            website.isNotBlank()

        // First-launch rule: never auto-create an empty/unnamed institute draft row.
        if (existing == null && !recordAudit && !hasUserInput) {
            return 0L
        }

        val canonicalAddress = AddressFormatter.formatCanonical(
            streetAddressLine1 = streetAddressLine1,
            streetAddressLine2 = streetAddressLine2,
            city = city,
            stateOrProvince = stateOrProvince,
            postalCode = postalCode,
            country = country,
            legacyFallback = address.ifBlank { existing?.address ?: "" },
        )

        val now = System.currentTimeMillis()
        val entity = InstituteEntity(
            id = existing?.id ?: 0L,
            name = name,
            address = canonicalAddress,
            streetAddressLine1 = streetAddressLine1.trim(),
            streetAddressLine2 = streetAddressLine2.trim().ifEmpty { null },
            city = city.trim(),
            stateOrProvince = stateOrProvince.trim(),
            postalCode = postalCode.trim(),
            country = country.trim(),
            contactNumber = contact,
            hfrId = hfrId.ifBlank { null },
            ceaNumber = ceaNumber.ifBlank { null },
            email = email.ifBlank { null },
            website = website.ifBlank { null },
            logoPath = existing?.logoPath,
            customHeaderPath = existing?.customHeaderPath,
            letterheadId = existing?.letterheadId ?: 1,
            isActive = existing?.isActive ?: true,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = instituteDao.upsert(entity)
        val instituteId = existing?.id ?: upsertResult
        if (instituteId > 0L && prefs.activeInstituteId != instituteId) {
            prefsDataStore.setActiveInstituteId(instituteId)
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
        return instituteId
    }

    /**
     * Persists partial or complete doctor profile directly to Room (single authoritative source).
     */
    suspend fun saveDoctorDraft(
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String? = null,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String = "",
        hprId: String,
        contact: String,
        email: String = "",
        recordAudit: Boolean = false,
    ): Long {
        val prefs = prefsDataStore.state.first()
        val existing = prefs.activeDoctorId?.let { doctorDao.getById(it) }
            ?: doctorDao.getPrimaryDoctor()
        val now = System.currentTimeMillis()
        val entity = DoctorEntity(
            id = existing?.id ?: 0L,
            fullName = fullName,
            qualification = qualification,
            specialization = specialization.ifBlank { null },
            medicalCouncilId = medicalCouncilId ?: existing?.medicalCouncilId,
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            registrationDate = registrationDate.ifBlank { null },
            hprId = hprId.ifBlank { null },
            contactNumber = contact.ifBlank { null },
            email = email.ifBlank { null },
            photoPath = existing?.photoPath,
            signatureMode = existing?.signatureMode ?: SignatureMode.MANUAL_PRINT_AND_SIGN.name,
            signatureAssetPath = existing?.signatureAssetPath,
            isActive = existing?.isActive ?: true,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = doctorDao.upsert(entity)
        val doctorId = existing?.id ?: upsertResult
        if (doctorId > 0L && prefs.activeDoctorId != doctorId) {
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
        return doctorId
    }

    suspend fun createDepartmentForOnboarding(
        instituteId: Long,
        rawName: String,
    ): SaveDepartmentOutcome = organizationRepository.saveDepartment(
        instituteId = instituteId,
        departmentId = null,
        rawName = rawName,
    )

    suspend fun associateDoctorWithSelectedInstitute(departmentId: Long?): Result<Long> {
        val prefs = prefsDataStore.state.first()
        val doctorId = prefs.activeDoctorId ?: doctorDao.getPrimaryDoctor()?.id
            ?: return Result.failure(IllegalStateException("Register a doctor before associating with an institute."))
        val instituteId = prefs.activeInstituteId ?: instituteDao.getPrimaryInstitute()?.id
            ?: return Result.failure(IllegalStateException("Create or select an institute first."))
        return runCatching {
            val id = doctorRepository.associateDoctorWithInstitute(
                doctorId = doctorId,
                instituteId = instituteId,
                departmentId = departmentId,
                isPrimary = true,
            )
            prefsDataStore.setActiveDoctorId(doctorId)
            prefsDataStore.setActiveInstituteId(instituteId)
            id
        }
    }

    /**
     * Atomically persists doctor registration, resolves or creates the optional institute-scoped
     * department, and creates the primary doctor-institute association in one coordinated operation.
     */
    suspend fun saveDoctorAndAssociateWithInstitute(
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contact: String,
        email: String,
        instituteId: Long?,
        departmentName: String,
    ): Result<Long> = runCatching {
        val persistedInstituteId = instituteId ?: prefsDataStore.state.first().activeInstituteId
            ?: throw IllegalStateException("Please complete Institute Registration before registering a doctor.")
        val targetInstitute = instituteDao.getById(persistedInstituteId)
            ?.takeIf { !it.isArchived }
            ?: throw IllegalStateException("The selected institute is unavailable. Please return to Institute Setup.")

        suspend fun executeSave(): Long {
            val doctorId = saveDoctorDraft(
                fullName = fullName.trim(),
                qualification = qualification.trim(),
                specialization = specialization.trim(),
                medicalCouncilId = medicalCouncilId,
                medicalCouncil = medicalCouncil.trim(),
                registrationNumber = registrationNumber.trim(),
                registrationDate = registrationDate.trim(),
                hprId = hprId.trim(),
                contact = contact.trim(),
                email = email.trim(),
                recordAudit = true,
            )
            require(doctorId > 0L) { "Unable to save doctor profile." }

            val cleanDeptName = departmentName.trim().replace(Regex("\\s+"), " ")
            val resolvedDepartmentId: Long? = if (cleanDeptName.isEmpty()) {
                null
            } else {
                val normalized = SetupValidators.normalizeDepartmentName(cleanDeptName)
                val existingDept = departmentDao.observeByInstitute(targetInstitute.id).first()
                    .firstOrNull { !it.isArchived && it.normalizedName == normalized }
                if (existingDept != null) {
                    existingDept.id
                } else {
                    when (val outcome = organizationRepository.saveDepartment(targetInstitute.id, null, cleanDeptName)) {
                        is SaveDepartmentOutcome.Saved -> outcome.departmentId
                        SaveDepartmentOutcome.DuplicateName -> {
                            departmentDao.observeByInstitute(targetInstitute.id).first()
                                .firstOrNull { !it.isArchived && it.normalizedName == normalized }?.id
                                ?: throw IllegalStateException("Unable to resolve duplicate department.")
                        }
                        is SaveDepartmentOutcome.InvalidInput -> {
                            throw IllegalArgumentException(outcome.message)
                        }
                    }
                }
            }

            doctorRepository.associateDoctorWithInstitute(
                doctorId = doctorId,
                instituteId = targetInstitute.id,
                departmentId = resolvedDepartmentId,
                isPrimary = true,
            )
            return doctorId
        }

        val savedDoctorId = db.withTransaction { executeSave() }
        prefsDataStore.setActiveDoctorId(savedDoctorId)
        prefsDataStore.setActiveInstituteId(targetInstitute.id)
        savedDoctorId
    }

    suspend fun saveSignatureStep(mode: SignatureMode) {
        prefsDataStore.saveSignatureMode(mode)
        val prefs = prefsDataStore.state.first()
        val existing = prefs.activeDoctorId?.let { doctorDao.getById(it) }
            ?: doctorDao.getPrimaryDoctor()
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
        val prefs = prefsDataStore.state.first()
        val institute = prefs.activeInstituteId?.let { instituteDao.getById(it) }
            ?: instituteDao.getPrimaryInstitute()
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

    suspend fun completeOnboarding(): Result<Unit> {
        val prefs = prefsDataStore.state.first()
        val institute = prefs.activeInstituteId?.let { instituteDao.getById(it) }
            ?: instituteDao.getPrimaryInstitute()
        if (institute == null || institute.isArchived) {
            return Result.failure(IllegalStateException("An active institute is required before completing setup."))
        }
        val instValidation = SetupValidators.validateInstitute(
            name = institute.name,
            address = institute.address,
            contactNumber = institute.contactNumber,
            email = institute.email.orEmpty(),
            website = institute.website.orEmpty(),
        )
        if (!instValidation.isValid) {
            return Result.failure(IllegalStateException("Complete all mandatory institute fields before finishing."))
        }

        val doctor = prefs.activeDoctorId?.let { doctorDao.getById(it) }
            ?: doctorDao.getPrimaryDoctor()
        if (doctor == null || doctor.isArchived) {
            return Result.failure(IllegalStateException("An active doctor profile is required before completing setup."))
        }
        val docValidation = SetupValidators.validateDoctor(
            fullName = doctor.fullName,
            qualification = doctor.qualification,
            medicalCouncil = doctor.medicalCouncil,
            registrationNumber = doctor.registrationNumber,
            email = doctor.email.orEmpty(),
        )
        if (!docValidation.isValid) {
            return Result.failure(IllegalStateException("Complete all mandatory doctor fields before finishing."))
        }

        val association = doctorDao.getAssociation(doctor.id, institute.id)
        if (association == null || !association.isActive) {
            return Result.failure(IllegalStateException("Associate the doctor with the selected institute before finishing."))
        }
        val deptId = association.departmentId
        if (deptId != null) {
            val dept = departmentDao.getById(deptId)
            if (dept == null || dept.isArchived || dept.instituteId != institute.id) {
                return Result.failure(IllegalStateException("Selected department does not belong to the active institute."))
            }
        }

        prefsDataStore.markOnboardingCompleted()
        return Result.success(Unit)
    }
}
