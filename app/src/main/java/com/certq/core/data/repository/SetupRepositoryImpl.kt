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
import com.certq.core.data.preferences.AppThemeMode
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.preferences.OnboardingPreferencesState
import com.certq.core.domain.model.AddressFormatter
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.SetupValidators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.UUID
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
    private fun isFreshContext(prefs: OnboardingPreferencesState): Boolean =
        prefs.registrationContextId != null && !prefs.onboardingCompleted

    @OptIn(ExperimentalCoroutinesApi::class)
    val setupState: Flow<SetupSummaryState> = combine(
        prefsDataStore.state,
        doctorDao.observeActiveDoctors(),
        instituteDao.observeActiveInstitutes(),
    ) { prefs, doctors, institutes ->
        Triple(prefs, doctors, institutes)
    }.flatMapLatest { (prefs, doctors, institutes) ->
        val inOnboardingContext = isFreshContext(prefs)
        val targetDocId = if (inOnboardingContext) {
            prefs.contextDoctorId
        } else {
            prefs.activeDoctorId
        }
        val targetInstId = if (inOnboardingContext) {
            prefs.contextInstituteId
        } else {
            prefs.activeInstituteId
        }
        val doctor = targetDocId?.let { id -> doctors.firstOrNull { it.id == id } }
        val institute = targetInstId?.let { id -> institutes.firstOrNull { it.id == id } }

        val departmentsFlow = institute?.let { departmentDao.observeByInstitute(it.id) } ?: flowOf(emptyList())
        val associationFlow = if (doctor != null && institute != null) {
            doctorDao.observeAssociation(doctor.id, institute.id)
        } else {
            flowOf(null)
        }
        val numberingFlow = institute?.let { numberingConfigDao.observeForInstitute(it.id) } ?: flowOf(null)

        combine(departmentsFlow, associationFlow, numberingFlow) { departments, association, numbering ->
            val associatedDept = association?.departmentId?.let { deptId ->
                departments.firstOrNull { it.id == deptId && !it.isArchived && it.instituteId == institute?.id }
            }
            val ready = doctor != null &&
                institute != null &&
                association != null &&
                association.isActive &&
                SetupValidators.validateNumberingConfig(numbering, institute.id).isValid &&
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
    }

    suspend fun startFreshOnboardingContext(): String {
        val contextId = UUID.randomUUID().toString()
        prefsDataStore.startFreshOnboardingContext(contextId)
        return contextId
    }

    suspend fun setCurrentStep(step: OnboardingStep) = prefsDataStore.setCurrentStep(step)

    suspend fun exploreBeforeFinishingSetup() {
        prefsDataStore.setHasEnteredApp(true)
    }

    suspend fun setThemeMode(mode: AppThemeMode) = prefsDataStore.setThemeMode(mode)

    suspend fun setDynamicColorEnabled(enabled: Boolean) = prefsDataStore.setDynamicColorEnabled(enabled)

    suspend fun selectInstituteForOnboarding(instituteId: Long): Result<Unit> {
        val institute = instituteDao.getById(instituteId)
            ?: return Result.failure(IllegalArgumentException("Selected institute could not be found."))
        if (institute.isArchived) {
            return Result.failure(IllegalArgumentException("Selected institute is archived."))
        }
        val prefs = prefsDataStore.state.first()
        if (isFreshContext(prefs)) {
            prefsDataStore.setContextInstituteId(institute.id)
        } else {
            prefsDataStore.setActiveInstituteId(institute.id)
        }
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
        explicitInstituteId: Long? = null,
    ): Long {
        val prefs = prefsDataStore.state.first()
        val inFreshContext = isFreshContext(prefs)
        val targetId = explicitInstituteId ?: if (inFreshContext) {
            prefs.contextInstituteId
        } else {
            prefs.activeInstituteId
        }
        val existing = targetId?.let { instituteDao.getById(it) }

        val cleanName = name.trim()
        val cleanContact = contact.trim()
        val cleanAddress = address.trim()

        val hasUserInput = cleanName.isNotBlank() ||
            cleanAddress.isNotBlank() ||
            streetAddressLine1.isNotBlank() ||
            streetAddressLine2.isNotBlank() ||
            city.isNotBlank() ||
            stateOrProvince.isNotBlank() ||
            postalCode.isNotBlank() ||
            country.isNotBlank() ||
            cleanContact.isNotBlank() ||
            hfrId.isNotBlank() ||
            ceaNumber.isNotBlank() ||
            email.isNotBlank() ||
            website.isNotBlank()

        // First-launch rule: never auto-create an empty/unnamed institute draft row.
        if (existing == null && !recordAudit && !hasUserInput) {
            return 0L
        }

        val hasAnyStructured = streetAddressLine1.isNotBlank() ||
            streetAddressLine2.isNotBlank() ||
            city.isNotBlank() ||
            stateOrProvince.isNotBlank() ||
            postalCode.isNotBlank() ||
            country.isNotBlank()
        val canonicalAddress = AddressFormatter.formatCanonical(
            streetAddressLine1 = streetAddressLine1,
            streetAddressLine2 = streetAddressLine2,
            city = city,
            stateOrProvince = stateOrProvince,
            postalCode = postalCode,
            country = country,
            legacyFallback = if (hasAnyStructured) "" else cleanAddress,
        )

        val now = System.currentTimeMillis()
        val entity = InstituteEntity(
            id = existing?.id ?: 0L,
            name = cleanName,
            address = canonicalAddress,
            streetAddressLine1 = streetAddressLine1.trim(),
            streetAddressLine2 = streetAddressLine2.trim().ifEmpty { null },
            city = city.trim(),
            stateOrProvince = stateOrProvince.trim(),
            postalCode = postalCode.trim(),
            country = country.trim(),
            contactNumber = cleanContact,
            hfrId = hfrId.trim().ifBlank { null },
            ceaNumber = ceaNumber.trim().ifBlank { null },
            email = email.trim().ifBlank { null },
            website = website.trim().ifBlank { null },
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
        if (instituteId > 0L) {
            if (inFreshContext) {
                if (prefs.contextInstituteId != instituteId) {
                    prefsDataStore.setContextInstituteId(instituteId)
                }
            } else if (prefs.activeInstituteId != instituteId) {
                prefsDataStore.setActiveInstituteId(instituteId)
            }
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
     * Persists partial or complete doctor profile in Room only (never mutates DataStore).
     */
    internal suspend fun saveDoctorDraftInRoom(
        existingDoctorId: Long?,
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
        val existing = existingDoctorId?.let { doctorDao.getById(it) }
        val now = System.currentTimeMillis()
        val entity = DoctorEntity(
            id = existing?.id ?: 0L,
            fullName = fullName.trim(),
            qualification = qualification.trim(),
            specialization = specialization.trim().ifBlank { null },
            medicalCouncilId = medicalCouncilId ?: existing?.medicalCouncilId,
            medicalCouncil = medicalCouncil.trim(),
            registrationNumber = registrationNumber.trim(),
            registrationDate = registrationDate.trim().ifBlank { null },
            hprId = hprId.trim().ifBlank { null },
            contactNumber = contact.trim().ifBlank { null },
            email = email.trim().ifBlank { null },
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
        explicitDoctorId: Long? = null,
    ): Long {
        val prefs = prefsDataStore.state.first()
        val inFreshContext = isFreshContext(prefs)
        val targetDoctorId = explicitDoctorId ?: if (inFreshContext) {
            prefs.contextDoctorId
        } else {
            prefs.activeDoctorId
        }
        val doctorId = saveDoctorDraftInRoom(
            existingDoctorId = targetDoctorId,
            fullName = fullName,
            qualification = qualification,
            specialization = specialization,
            medicalCouncilId = medicalCouncilId,
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            registrationDate = registrationDate,
            hprId = hprId,
            contact = contact,
            email = email,
            recordAudit = recordAudit,
        )
        if (doctorId > 0L) {
            if (inFreshContext) {
                if (prefs.contextDoctorId != doctorId) {
                    prefsDataStore.setContextDoctorId(doctorId)
                }
            } else if (prefs.activeDoctorId != doctorId) {
                prefsDataStore.setActiveDoctorId(doctorId)
            }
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
        val inFreshContext = isFreshContext(prefs)
        val doctorId = (if (inFreshContext) prefs.contextDoctorId else prefs.activeDoctorId)
            ?: return Result.failure(IllegalStateException("Register a doctor before associating with an institute."))
        val instituteId = (if (inFreshContext) prefs.contextInstituteId else prefs.activeInstituteId)
            ?: return Result.failure(IllegalStateException("Create or select an institute first."))
        return runCatching {
            val id = doctorRepository.associateDoctorWithInstitute(
                doctorId = doctorId,
                instituteId = instituteId,
                departmentId = departmentId,
                isPrimary = true,
            )
            if (inFreshContext) {
                prefsDataStore.setContextDoctorId(doctorId)
                prefsDataStore.setContextInstituteId(instituteId)
            } else {
                prefsDataStore.setActiveDoctorId(doctorId)
                prefsDataStore.setActiveInstituteId(instituteId)
            }
            id
        }
    }

    /**
     * Atomically persists doctor registration, resolves or creates the optional institute-scoped
     * department, and creates the primary doctor-institute association in one coordinated Room
     * transaction. DataStore preferences are updated only after the Room transaction commits.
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
        simulateFailureBeforeCommit: Boolean = false,
    ): Result<Long> = runCatching {
        val prefs = prefsDataStore.state.first()
        val inFreshContext = isFreshContext(prefs)
        val persistedInstituteId = instituteId
            ?: (if (inFreshContext) prefs.contextInstituteId else prefs.activeInstituteId)
            ?: throw IllegalStateException("Please complete Institute Registration before registering a doctor.")
        val targetInstitute = instituteDao.getById(persistedInstituteId)
            ?.takeIf { !it.isArchived }
            ?: throw IllegalStateException("The selected institute is unavailable. Please return to Institute Setup.")

        val targetDoctorId = if (inFreshContext) {
            prefs.contextDoctorId
        } else {
            prefs.activeDoctorId
        }

        suspend fun executeSave(): Long {
            val doctorId = saveDoctorDraftInRoom(
                existingDoctorId = targetDoctorId,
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

            if (simulateFailureBeforeCommit) {
                throw IllegalStateException("Simulated transaction rollback before commit.")
            }

            return doctorId
        }

        val savedDoctorId = db.withTransaction { executeSave() }
        if (inFreshContext) {
            prefsDataStore.setContextDoctorId(savedDoctorId)
            prefsDataStore.setContextInstituteId(targetInstitute.id)
        } else {
            prefsDataStore.setActiveDoctorId(savedDoctorId)
            prefsDataStore.setActiveInstituteId(targetInstitute.id)
        }
        savedDoctorId
    }

    suspend fun saveSignatureStep(mode: SignatureMode): Result<Unit> {
        val prefs = prefsDataStore.state.first()
        val inFreshContext = isFreshContext(prefs)
        val doctorId = if (inFreshContext) {
            prefs.contextDoctorId
        } else {
            prefs.activeDoctorId
        }
        if (inFreshContext && doctorId == null) {
            return Result.failure(IllegalStateException("Register a doctor in this setup session before configuring signature."))
        }
        prefsDataStore.saveSignatureMode(mode)
        val existing = doctorId?.let { doctorDao.getById(it) }
        if (existing != null) {
            doctorDao.upsert(
                existing.copy(
                    signatureMode = mode.name,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
        return Result.success(Unit)
    }

    suspend fun saveNumberingStep(
        prefix: String,
        includeYear: Boolean,
        resetAnnually: Boolean,
    ): Result<Unit> {
        val cleanPrefix = prefix.trim()
        val inputValidation = SetupValidators.validateNumberingInput(prefix = cleanPrefix)
        if (!inputValidation.isValid) {
            return Result.failure(
                IllegalArgumentException(inputValidation.firstErrorMessage ?: "Invalid certificate numbering configuration."),
            )
        }
        val prefs = prefsDataStore.state.first()
        val inFreshContext = isFreshContext(prefs)
        val instituteId = if (inFreshContext) {
            prefs.contextInstituteId
        } else {
            prefs.activeInstituteId
        }
        if (instituteId == null) {
            return Result.failure(IllegalStateException("Register an institute before configuring certificate numbering."))
        }
        val institute = instituteDao.getById(instituteId)?.takeIf { !it.isArchived }
            ?: return Result.failure(IllegalStateException("Selected institute is unavailable for numbering configuration."))

        val existing = numberingConfigDao.getForInstitute(institute.id)
        val candidate = CertificateNumberingConfigEntity(
            id = existing?.id ?: 0L,
            instituteId = institute.id,
            prefix = cleanPrefix,
            nextSequence = existing?.nextSequence ?: 1L,
            includeYear = includeYear,
            resetAnnually = resetAnnually,
            lastIssuedYear = existing?.lastIssuedYear,
            updatedAt = System.currentTimeMillis(),
        )
        val configValidation = SetupValidators.validateNumberingConfig(candidate, institute.id)
        if (!configValidation.isValid) {
            return Result.failure(
                IllegalArgumentException(configValidation.firstErrorMessage ?: "Invalid certificate numbering configuration."),
            )
        }
        numberingConfigDao.upsertForInstitute(candidate)
        return Result.success(Unit)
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
        val inFreshContext = isFreshContext(prefs)
        val instituteId = if (inFreshContext) {
            prefs.contextInstituteId
        } else {
            prefs.activeInstituteId
        }
        val institute = instituteId?.let { instituteDao.getById(it) }
        if (institute == null || institute.isArchived || !institute.isActive) {
            return Result.failure(IllegalStateException("An active institute is required before completing setup."))
        }
        val instValidation = SetupValidators.validateInstituteStructured(
            name = institute.name,
            streetAddressLine1 = institute.streetAddressLine1,
            city = institute.city,
            stateOrProvince = institute.stateOrProvince,
            postalCode = institute.postalCode,
            country = institute.country,
            contactNumber = institute.contactNumber,
            email = institute.email.orEmpty(),
            website = institute.website.orEmpty(),
        )
        if (!instValidation.isValid) {
            return Result.failure(IllegalStateException("Complete all mandatory institute fields before finishing."))
        }

        val doctorId = if (inFreshContext) {
            prefs.contextDoctorId
        } else {
            prefs.activeDoctorId
        }
        val doctor = doctorId?.let { doctorDao.getById(it) }
        if (doctor == null || doctor.isArchived || !doctor.isActive) {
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

        val numberingConfig = numberingConfigDao.getForInstitute(institute.id)
        val numberingValidation = SetupValidators.validateNumberingConfig(numberingConfig, institute.id)
        if (!numberingValidation.isValid) {
            return Result.failure(
                IllegalStateException(
                    numberingValidation.firstErrorMessage
                        ?: "Configure certificate numbering for the institute before finishing.",
                ),
            )
        }

        if (inFreshContext) {
            prefsDataStore.setActiveInstituteId(institute.id)
            prefsDataStore.setActiveDoctorId(doctor.id)
        }
        prefsDataStore.markOnboardingCompleted()
        return Result.success(Unit)
    }
}
