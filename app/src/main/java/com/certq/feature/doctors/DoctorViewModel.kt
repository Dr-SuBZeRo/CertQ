package com.certq.feature.doctors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.DeleteOutcome
import com.certq.core.data.repository.DoctorDetailsData
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.SignatureAssetUpdate
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.SwitchDoctorOutcome
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.DoctorValidationResult
import com.certq.core.domain.validation.SetupValidators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DoctorUiEvent {
    data class Message(val text: String) : DoctorUiEvent
    data class ConfirmDraftSwitch(
        val targetDoctorId: Long,
        val targetDoctorName: String,
        val currentDoctorName: String,
        val draftCount: Int,
    ) : DoctorUiEvent
    data object SavedAndNavigateBack : DoctorUiEvent
    data object DeletedAndNavigateBack : DoctorUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DoctorViewModel @Inject constructor(
    private val doctorRepository: DoctorRepository,
    private val organizationRepository: OrganizationRepository,
) : ViewModel() {

    val activeDoctorState: StateFlow<ActiveDoctorState?> = doctorRepository.activeDoctorState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val doctors: StateFlow<List<DoctorEntity>> = _searchQuery
        .flatMapLatest { q -> doctorRepository.observeDoctors(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedDoctors: StateFlow<List<DoctorEntity>> = doctorRepository.observeArchivedDoctors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeInstitutes: StateFlow<List<InstituteEntity>> = organizationRepository.observeInstitutes("")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _doctorErrors = MutableStateFlow(DoctorValidationResult())
    val doctorErrors: StateFlow<DoctorValidationResult> = _doctorErrors.asStateFlow()

    private val _events = MutableSharedFlow<DoctorUiEvent>()
    val events = _events.asSharedFlow()

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun observeDoctorDetails(doctorId: Long): Flow<DoctorDetailsData?> =
        doctorRepository.observeDoctorDetails(doctorId)

    fun observeDepartmentsForInstitute(instituteId: Long): Flow<List<DepartmentEntity>> =
        organizationRepository.observeDepartments(instituteId, "")

    suspend fun loadDoctor(doctorId: Long): DoctorEntity? = doctorRepository.getDoctor(doctorId)

    fun resetErrors() {
        _doctorErrors.value = DoctorValidationResult()
    }

    fun clearFieldError(
        fullName: Boolean = false,
        qualification: Boolean = false,
        council: Boolean = false,
        regNo: Boolean = false,
        email: Boolean = false,
    ) {
        val curr = _doctorErrors.value
        _doctorErrors.value = curr.copy(
            fullNameError = if (fullName) null else curr.fullNameError,
            qualificationError = if (qualification) null else curr.qualificationError,
            medicalCouncilError = if (council) null else curr.medicalCouncilError,
            registrationNumberError = if (regNo) null else curr.registrationNumberError,
            emailError = if (email) null else curr.emailError,
        )
    }

    fun saveDoctor(
        existingId: Long?,
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contactNumber: String,
        email: String,
        photoPath: String?,
        signatureMode: SignatureMode,
        signatureAssetPath: String?,
        signatureAssetUpdate: SignatureAssetUpdate = SignatureAssetUpdate.PreserveExisting,
        associateInstituteId: Long? = null,
        associateDepartmentId: Long? = null,
        associateIsPrimary: Boolean = true,
    ) {
        val validation = SetupValidators.validateDoctor(
            fullName = fullName,
            qualification = qualification,
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            email = email,
        )
        _doctorErrors.value = validation
        if (!validation.isValid) return

        viewModelScope.launch {
            runCatching {
                val savedDoctorId = doctorRepository.saveDoctor(
                    existingId = existingId,
                    fullName = fullName,
                    qualification = qualification,
                    specialization = specialization,
                    medicalCouncilId = medicalCouncilId,
                    medicalCouncil = medicalCouncil,
                    registrationNumber = registrationNumber,
                    registrationDate = registrationDate,
                    hprId = hprId,
                    contactNumber = contactNumber,
                    email = email,
                    photoPath = photoPath,
                    signatureMode = signatureMode,
                    signatureAssetPath = signatureAssetPath,
                    signatureAssetUpdate = signatureAssetUpdate,
                )
                if (associateInstituteId != null) {
                    doctorRepository.associateDoctorWithInstitute(
                        doctorId = savedDoctorId,
                        instituteId = associateInstituteId,
                        departmentId = associateDepartmentId,
                        isPrimary = associateIsPrimary,
                    )
                }
            }.onSuccess {
                _events.emit(DoctorUiEvent.SavedAndNavigateBack)
            }.onFailure { err ->
                _events.emit(DoctorUiEvent.Message(err.message ?: "Unable to save doctor profile."))
            }
        }
    }

    fun setDoctorActiveStatus(doctorId: Long, isActive: Boolean) {
        viewModelScope.launch {
            doctorRepository.setDoctorActiveStatus(doctorId, isActive)
            _events.emit(
                DoctorUiEvent.Message(
                    if (isActive) "Doctor activated." else "Doctor deactivated.",
                ),
            )
        }
    }

    fun archiveDoctor(doctorId: Long) {
        viewModelScope.launch {
            doctorRepository.archiveDoctor(doctorId)
            _events.emit(DoctorUiEvent.Message("Doctor archived. Historical certificates remain intact."))
        }
    }

    fun restoreDoctor(doctorId: Long) {
        viewModelScope.launch {
            doctorRepository.restoreDoctor(doctorId)
            _events.emit(DoctorUiEvent.Message("Doctor restored."))
        }
    }

    suspend fun createDepartmentInInstitute(instituteId: Long, name: String): com.certq.core.data.repository.SaveDepartmentOutcome =
        organizationRepository.saveDepartment(instituteId = instituteId, departmentId = null, rawName = name)

    fun observeAssociationsForDoctor(doctorId: Long) = doctorRepository.observeDoctorDetails(doctorId)

    fun deleteDoctorIfSafe(doctorId: Long) {
        viewModelScope.launch {
            when (doctorRepository.deleteDoctorIfSafe(doctorId)) {
                DeleteOutcome.Deleted -> _events.emit(DoctorUiEvent.DeletedAndNavigateBack)
                DeleteOutcome.BlockedByHistory -> _events.emit(
                    DoctorUiEvent.Message("Cannot delete: linked certificates or associations exist. Use Archive instead."),
                )
            }
        }
    }

    fun requestSetActiveDoctor(doctor: DoctorEntity) {
        viewModelScope.launch {
            when (val outcome = doctorRepository.requestSwitchActiveDoctor(doctor.id)) {
                is SwitchDoctorOutcome.Switched -> {
                    _events.emit(DoctorUiEvent.Message("Active doctor set to ${doctor.fullName}."))
                }
                is SwitchDoctorOutcome.RequiresDraftConfirmation -> {
                    _events.emit(
                        DoctorUiEvent.ConfirmDraftSwitch(
                            targetDoctorId = doctor.id,
                            targetDoctorName = doctor.fullName,
                            currentDoctorName = outcome.currentDoctorName,
                            draftCount = outcome.draftCount,
                        ),
                    )
                }
                is SwitchDoctorOutcome.NotEligible -> {
                    _events.emit(DoctorUiEvent.Message(outcome.reason))
                }
            }
        }
    }

    fun confirmSetActiveDoctor(targetDoctorId: Long, targetName: String) {
        viewModelScope.launch {
            doctorRepository.confirmSwitchActiveDoctor(targetDoctorId)
            _events.emit(DoctorUiEvent.Message("Active doctor switched to $targetName."))
        }
    }

    fun saveAssociation(
        doctorId: Long,
        instituteId: Long,
        departmentId: Long?,
        isPrimary: Boolean,
    ) {
        viewModelScope.launch {
            runCatching {
                doctorRepository.associateDoctorWithInstitute(doctorId, instituteId, departmentId, isPrimary)
            }.onSuccess {
                _events.emit(DoctorUiEvent.SavedAndNavigateBack)
            }.onFailure { err ->
                _events.emit(DoctorUiEvent.Message(err.message ?: "Unable to save association."))
            }
        }
    }

    fun removeAssociation(doctorId: Long, instituteId: Long) {
        viewModelScope.launch {
            doctorRepository.deactivateOrRemoveAssociation(doctorId, instituteId)
            _events.emit(DoctorUiEvent.Message("Association updated."))
        }
    }
}
