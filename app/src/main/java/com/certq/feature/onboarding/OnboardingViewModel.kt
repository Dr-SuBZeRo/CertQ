package com.certq.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.preferences.AppThemeMode
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SetupRepositoryImpl
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.DoctorValidationResult
import com.certq.core.domain.validation.InstituteValidationResult
import com.certq.core.domain.validation.SetupValidators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: SetupRepositoryImpl,
) : ViewModel() {

    val setupState: StateFlow<SetupSummaryState?> = repository.setupState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val _doctorErrors = MutableStateFlow(DoctorValidationResult())
    val doctorErrors: StateFlow<DoctorValidationResult> = _doctorErrors.asStateFlow()

    private val _isSavingDoctor = MutableStateFlow(false)
    val isSavingDoctor: StateFlow<Boolean> = _isSavingDoctor.asStateFlow()

    private val _doctorSaveSucceeded = MutableStateFlow(false)
    val doctorSaveSucceeded: StateFlow<Boolean> = _doctorSaveSucceeded.asStateFlow()

    private val _doctorSaveError = MutableStateFlow<String?>(null)
    val doctorSaveError: StateFlow<String?> = _doctorSaveError.asStateFlow()

    private val _instituteErrors = MutableStateFlow(InstituteValidationResult())
    val instituteErrors: StateFlow<InstituteValidationResult> = _instituteErrors.asStateFlow()

    private val _isSavingInstitute = MutableStateFlow(false)
    val isSavingInstitute: StateFlow<Boolean> = _isSavingInstitute.asStateFlow()

    private val _instituteSaveSucceeded = MutableStateFlow(false)
    val instituteSaveSucceeded: StateFlow<Boolean> = _instituteSaveSucceeded.asStateFlow()

    private val _instituteSaveError = MutableStateFlow<String?>(null)
    val instituteSaveError: StateFlow<String?> = _instituteSaveError.asStateFlow()

    private val _associationError = MutableStateFlow<String?>(null)
    val associationError: StateFlow<String?> = _associationError.asStateFlow()

    private val _reviewError = MutableStateFlow<String?>(null)
    val reviewError: StateFlow<String?> = _reviewError.asStateFlow()

    private val _isSavingSignature = MutableStateFlow(false)
    val isSavingSignature: StateFlow<Boolean> = _isSavingSignature.asStateFlow()

    private val _signatureSaveSucceeded = MutableStateFlow(false)
    val signatureSaveSucceeded: StateFlow<Boolean> = _signatureSaveSucceeded.asStateFlow()

    private val _signatureSaveError = MutableStateFlow<String?>(null)
    val signatureSaveError: StateFlow<String?> = _signatureSaveError.asStateFlow()

    private val _isSavingNumbering = MutableStateFlow(false)
    val isSavingNumbering: StateFlow<Boolean> = _isSavingNumbering.asStateFlow()

    private val _numberingSaveSucceeded = MutableStateFlow(false)
    val numberingSaveSucceeded: StateFlow<Boolean> = _numberingSaveSucceeded.asStateFlow()

    private val _numberingSaveError = MutableStateFlow<String?>(null)
    val numberingSaveError: StateFlow<String?> = _numberingSaveError.asStateFlow()

    private val _isSavingSecurity = MutableStateFlow(false)
    val isSavingSecurity: StateFlow<Boolean> = _isSavingSecurity.asStateFlow()

    private val _securitySaveSucceeded = MutableStateFlow(false)
    val securitySaveSucceeded: StateFlow<Boolean> = _securitySaveSucceeded.asStateFlow()

    private val _securitySaveError = MutableStateFlow<String?>(null)
    val securitySaveError: StateFlow<String?> = _securitySaveError.asStateFlow()

    private val _isCompletingSetup = MutableStateFlow(false)
    val isCompletingSetup: StateFlow<Boolean> = _isCompletingSetup.asStateFlow()

    private val _setupCompleteSucceeded = MutableStateFlow(false)
    val setupCompleteSucceeded: StateFlow<Boolean> = _setupCompleteSucceeded.asStateFlow()

    fun resetDoctorErrors() {
        _doctorErrors.value = DoctorValidationResult()
        _doctorSaveError.value = null
        _doctorSaveSucceeded.value = false
    }

    fun clearDoctorFieldError(
        clearFullName: Boolean = false,
        clearQualification: Boolean = false,
        clearCouncil: Boolean = false,
        clearRegNo: Boolean = false,
        clearEmail: Boolean = false,
    ) {
        val curr = _doctorErrors.value
        _doctorErrors.value = curr.copy(
            fullNameError = if (clearFullName) null else curr.fullNameError,
            qualificationError = if (clearQualification) null else curr.qualificationError,
            medicalCouncilError = if (clearCouncil) null else curr.medicalCouncilError,
            registrationNumberError = if (clearRegNo) null else curr.registrationNumberError,
            emailError = if (clearEmail) null else curr.emailError,
        )
    }

    fun resetInstituteErrors() {
        _instituteErrors.value = InstituteValidationResult()
        _instituteSaveError.value = null
        _instituteSaveSucceeded.value = false
    }

    fun clearInstituteFieldError(
        clearName: Boolean = false,
        clearAddress: Boolean = false,
        clearLine1: Boolean = false,
        clearCity: Boolean = false,
        clearState: Boolean = false,
        clearPostal: Boolean = false,
        clearCountry: Boolean = false,
        clearContact: Boolean = false,
        clearEmail: Boolean = false,
        clearWebsite: Boolean = false,
    ) {
        val curr = _instituteErrors.value
        _instituteErrors.value = curr.copy(
            nameError = if (clearName) null else curr.nameError,
            addressError = if (clearAddress) null else curr.addressError,
            streetAddressLine1Error = if (clearLine1) null else curr.streetAddressLine1Error,
            cityError = if (clearCity) null else curr.cityError,
            stateOrProvinceError = if (clearState) null else curr.stateOrProvinceError,
            postalCodeError = if (clearPostal) null else curr.postalCodeError,
            countryError = if (clearCountry) null else curr.countryError,
            contactError = if (clearContact) null else curr.contactError,
            emailError = if (clearEmail) null else curr.emailError,
            websiteError = if (clearWebsite) null else curr.websiteError,
        )
    }

    fun clearAssociationError() {
        _associationError.value = null
    }

    fun clearReviewError() {
        _reviewError.value = null
        _setupCompleteSucceeded.value = false
    }

    fun resetSignatureState() {
        _signatureSaveError.value = null
        _signatureSaveSucceeded.value = false
    }

    fun resetNumberingState() {
        _numberingSaveError.value = null
        _numberingSaveSucceeded.value = false
    }

    fun resetSecurityState() {
        _securitySaveError.value = null
        _securitySaveSucceeded.value = false
    }

    fun setCurrentStep(step: OnboardingStep) {
        viewModelScope.launch {
            repository.setCurrentStep(step)
        }
    }

    fun startFreshOnboarding(onStarted: () -> Unit) {
        viewModelScope.launch {
            repository.startFreshOnboardingContext()
            onStarted()
        }
    }

    fun exploreAppFirst(onNavigateMain: () -> Unit) {
        viewModelScope.launch {
            repository.exploreBeforeFinishingSetup()
            onNavigateMain()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDynamicColorEnabled(enabled)
        }
    }

    fun selectExistingInstituteAndContinue(
        instituteId: Long,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.selectInstituteForOnboarding(instituteId)
                .onSuccess {
                    _instituteErrors.value = InstituteValidationResult()
                    repository.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)
                    onSuccess()
                }
                .onFailure { err ->
                    _instituteErrors.value = InstituteValidationResult(
                        nameError = err.message ?: "Unable to select institute.",
                    )
                }
        }
    }

    fun persistInstituteDraft(
        name: String,
        streetAddressLine1: String,
        streetAddressLine2: String,
        city: String,
        stateOrProvince: String,
        postalCode: String,
        country: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) {
        viewModelScope.launch {
            repository.saveInstituteDraft(
                name = name,
                contact = contact,
                hfrId = hfrId,
                ceaNumber = ceaNumber,
                email = email,
                website = website,
                streetAddressLine1 = streetAddressLine1,
                streetAddressLine2 = streetAddressLine2,
                city = city,
                stateOrProvince = stateOrProvince,
                postalCode = postalCode,
                country = country,
                recordAudit = false,
            )
        }
    }

    fun saveInstituteAndContinue(
        name: String,
        streetAddressLine1: String,
        streetAddressLine2: String,
        city: String,
        stateOrProvince: String,
        postalCode: String,
        country: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
        onSuccess: () -> Unit,
    ) {
        if (_isSavingInstitute.value) return
        _instituteSaveError.value = null
        _instituteSaveSucceeded.value = false

        val validation = SetupValidators.validateInstituteStructured(
            name = name,
            streetAddressLine1 = streetAddressLine1,
            city = city,
            stateOrProvince = stateOrProvince,
            postalCode = postalCode,
            country = country,
            contactNumber = contact,
            email = email,
            website = website,
        )
        _instituteErrors.value = validation
        if (!validation.isValid) {
            persistInstituteDraft(
                name = name,
                streetAddressLine1 = streetAddressLine1,
                streetAddressLine2 = streetAddressLine2,
                city = city,
                stateOrProvince = stateOrProvince,
                postalCode = postalCode,
                country = country,
                contact = contact,
                hfrId = hfrId,
                ceaNumber = ceaNumber,
                email = email,
                website = website,
            )
            return
        }

        _isSavingInstitute.value = true
        viewModelScope.launch {
            runCatching {
                val savedId = repository.saveInstituteDraft(
                    name = name.trim(),
                    contact = contact.trim(),
                    hfrId = hfrId.trim(),
                    ceaNumber = ceaNumber.trim(),
                    email = email.trim(),
                    website = website.trim(),
                    streetAddressLine1 = streetAddressLine1.trim(),
                    streetAddressLine2 = streetAddressLine2.trim(),
                    city = city.trim(),
                    stateOrProvince = stateOrProvince.trim(),
                    postalCode = postalCode.trim(),
                    country = country.trim(),
                    recordAudit = true,
                )
                require(savedId > 0L) { "Unable to save institute details. Please try again." }
                repository.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)
            }.onSuccess {
                _isSavingInstitute.value = false
                _instituteSaveSucceeded.value = true
                onSuccess()
            }.onFailure { err ->
                _isSavingInstitute.value = false
                _instituteSaveSucceeded.value = false
                _instituteSaveError.value = err.message ?: "Failed to save institute details. Please retry."
            }
        }
    }

    fun persistDoctorDraft(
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
    ) {
        viewModelScope.launch {
            repository.saveDoctorDraft(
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
                recordAudit = false,
            )
        }
    }

    fun saveDoctorAndContinue(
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
        onSuccess: () -> Unit,
    ) {
        if (_isSavingDoctor.value) return
        _doctorSaveError.value = null
        _doctorSaveSucceeded.value = false

        val validation = SetupValidators.validateDoctor(
            fullName = fullName,
            qualification = qualification,
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            email = email,
        )
        _doctorErrors.value = validation
        if (!validation.isValid) {
            persistDoctorDraft(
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
            )
            return
        }

        _isSavingDoctor.value = true
        viewModelScope.launch {
            repository.saveDoctorAndAssociateWithInstitute(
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
                instituteId = instituteId,
                departmentName = departmentName,
            ).onSuccess {
                repository.setCurrentStep(OnboardingStep.SIGNATURE_CONFIG)
                _isSavingDoctor.value = false
                _doctorSaveSucceeded.value = true
                onSuccess()
            }.onFailure { err ->
                _isSavingDoctor.value = false
                _doctorSaveSucceeded.value = false
                _doctorSaveError.value = err.message ?: "Failed to save doctor profile and association. Please retry."
            }
        }
    }

    fun createDepartmentForAssociation(
        instituteId: Long,
        rawName: String,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = repository.createDepartmentForOnboarding(instituteId, rawName)) {
                is SaveDepartmentOutcome.Saved -> {
                    _associationError.value = null
                    onCreated(outcome.departmentId)
                }
                SaveDepartmentOutcome.DuplicateName -> {
                    _associationError.value = "A department with this name already exists in the selected institute."
                }
                is SaveDepartmentOutcome.InvalidInput -> {
                    _associationError.value = outcome.message
                }
            }
        }
    }

    fun associateDoctorAndContinue(
        departmentId: Long?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.associateDoctorWithSelectedInstitute(departmentId)
                .onSuccess {
                    _associationError.value = null
                    repository.setCurrentStep(OnboardingStep.SIGNATURE_CONFIG)
                    onSuccess()
                }
                .onFailure { err ->
                    _associationError.value = err.message ?: "Unable to associate doctor with the selected institute."
                }
        }
    }

    fun saveSignatureAndContinue(mode: SignatureMode, onSuccess: () -> Unit) {
        if (_isSavingSignature.value) return
        _signatureSaveError.value = null
        _signatureSaveSucceeded.value = false
        _isSavingSignature.value = true
        viewModelScope.launch {
            repository.saveSignatureStep(mode)
                .onSuccess {
                    repository.setCurrentStep(OnboardingStep.NUMBERING_CONFIG)
                    _isSavingSignature.value = false
                    _signatureSaveSucceeded.value = true
                    onSuccess()
                }
                .onFailure { err ->
                    _isSavingSignature.value = false
                    _signatureSaveSucceeded.value = false
                    _signatureSaveError.value = err.message ?: "Unable to save your signature preference. Please try again."
                }
        }
    }

    fun saveNumberingAndContinue(
        prefix: String,
        includeYear: Boolean,
        resetAnnually: Boolean,
        onSuccess: () -> Unit,
    ) {
        if (_isSavingNumbering.value) return
        val cleanPrefix = prefix.trim()
        val validation = SetupValidators.validateNumberingInput(prefix = cleanPrefix)
        if (!validation.isValid) {
            _numberingSaveError.value = validation.firstErrorMessage
                ?: "Please enter a valid certificate numbering prefix before continuing."
            return
        }
        _numberingSaveError.value = null
        _numberingSaveSucceeded.value = false
        _isSavingNumbering.value = true
        viewModelScope.launch {
            repository.saveNumberingStep(cleanPrefix, includeYear, resetAnnually)
                .onSuccess {
                    repository.setCurrentStep(OnboardingStep.SECURITY_PREFERENCES)
                    _isSavingNumbering.value = false
                    _numberingSaveSucceeded.value = true
                    onSuccess()
                }
                .onFailure { err ->
                    _isSavingNumbering.value = false
                    _numberingSaveSucceeded.value = false
                    _numberingSaveError.value = err.message
                        ?: "Unable to save certificate numbering preferences. Please try again."
                }
        }
    }

    fun saveSecurityAndContinue(
        appLockPreferred: Boolean,
        biometricPreferred: Boolean,
        backupAcknowledged: Boolean,
        onSuccess: () -> Unit,
    ) {
        if (_isSavingSecurity.value) return
        _securitySaveError.value = null
        _securitySaveSucceeded.value = false
        _isSavingSecurity.value = true
        viewModelScope.launch {
            runCatching {
                repository.saveSecurityPreferencesStep(
                    appLockPreferred = appLockPreferred,
                    biometricPreferred = biometricPreferred,
                    backupAcknowledged = backupAcknowledged,
                )
                repository.setCurrentStep(OnboardingStep.REVIEW)
            }.onSuccess {
                _isSavingSecurity.value = false
                _securitySaveSucceeded.value = true
                onSuccess()
            }.onFailure {
                _isSavingSecurity.value = false
                _securitySaveSucceeded.value = false
                _securitySaveError.value = "Unable to save security and backup preferences. Please try again."
            }
        }
    }

    fun finishSetup(onComplete: () -> Unit) {
        if (_isCompletingSetup.value) return
        _reviewError.value = null
        _setupCompleteSucceeded.value = false
        _isCompletingSetup.value = true
        viewModelScope.launch {
            repository.completeOnboarding()
                .onSuccess {
                    _isCompletingSetup.value = false
                    _setupCompleteSucceeded.value = true
                    _reviewError.value = null
                    onComplete()
                }
                .onFailure { err ->
                    _isCompletingSetup.value = false
                    _setupCompleteSucceeded.value = false
                    _reviewError.value = err.message ?: "Complete all required setup steps before finishing."
                }
        }
    }
}
