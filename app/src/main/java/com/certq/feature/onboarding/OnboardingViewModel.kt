package com.certq.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    private val _instituteErrors = MutableStateFlow(InstituteValidationResult())
    val instituteErrors: StateFlow<InstituteValidationResult> = _instituteErrors.asStateFlow()

    private val _associationError = MutableStateFlow<String?>(null)
    val associationError: StateFlow<String?> = _associationError.asStateFlow()

    private val _reviewError = MutableStateFlow<String?>(null)
    val reviewError: StateFlow<String?> = _reviewError.asStateFlow()

    fun resetDoctorErrors() {
        _doctorErrors.value = DoctorValidationResult()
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
    }

    fun clearInstituteFieldError(
        clearName: Boolean = false,
        clearAddress: Boolean = false,
        clearContact: Boolean = false,
        clearEmail: Boolean = false,
        clearWebsite: Boolean = false,
    ) {
        val curr = _instituteErrors.value
        _instituteErrors.value = curr.copy(
            nameError = if (clearName) null else curr.nameError,
            addressError = if (clearAddress) null else curr.addressError,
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
    }

    fun setCurrentStep(step: OnboardingStep) {
        viewModelScope.launch {
            repository.setCurrentStep(step)
        }
    }

    fun exploreAppFirst(onNavigateMain: () -> Unit) {
        viewModelScope.launch {
            repository.exploreBeforeFinishingSetup()
            onNavigateMain()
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
        address: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) {
        viewModelScope.launch {
            repository.saveInstituteDraft(
                name = name,
                address = address,
                contact = contact,
                hfrId = hfrId,
                ceaNumber = ceaNumber,
                email = email,
                website = website,
                recordAudit = false,
            )
        }
    }

    fun saveInstituteAndContinue(
        name: String,
        address: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
        onSuccess: () -> Unit,
    ) {
        val validation = SetupValidators.validateInstitute(
            name = name,
            address = address,
            contactNumber = contact,
            email = email,
            website = website,
        )
        _instituteErrors.value = validation
        if (!validation.isValid) {
            persistInstituteDraft(name, address, contact, hfrId, ceaNumber, email, website)
            return
        }

        viewModelScope.launch {
            repository.saveInstituteDraft(
                name = name.trim(),
                address = address.trim(),
                contact = contact.trim(),
                hfrId = hfrId.trim(),
                ceaNumber = ceaNumber.trim(),
                email = email.trim(),
                website = website.trim(),
                recordAudit = true,
            )
            repository.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)
            onSuccess()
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
        onSuccess: () -> Unit,
    ) {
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

        viewModelScope.launch {
            repository.saveDoctorDraft(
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
            repository.setCurrentStep(OnboardingStep.DOCTOR_ASSOCIATION)
            onSuccess()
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
        viewModelScope.launch {
            repository.saveSignatureStep(mode)
            repository.setCurrentStep(OnboardingStep.NUMBERING_CONFIG)
            onSuccess()
        }
    }

    fun saveNumberingAndContinue(
        prefix: String,
        includeYear: Boolean,
        resetAnnually: Boolean,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.saveNumberingStep(prefix, includeYear, resetAnnually)
            repository.setCurrentStep(OnboardingStep.SECURITY_PREFERENCES)
            onSuccess()
        }
    }

    fun saveSecurityAndContinue(
        appLockPreferred: Boolean,
        biometricPreferred: Boolean,
        backupAcknowledged: Boolean,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.saveSecurityPreferencesStep(
                appLockPreferred = appLockPreferred,
                biometricPreferred = biometricPreferred,
                backupAcknowledged = backupAcknowledged,
            )
            repository.setCurrentStep(OnboardingStep.REVIEW)
            onSuccess()
        }
    }

    fun finishSetup(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.completeOnboarding()
                .onSuccess {
                    _reviewError.value = null
                    onComplete()
                }
                .onFailure { err ->
                    _reviewError.value = err.message ?: "Complete all required setup steps before finishing."
                }
        }
    }
}
