package com.certq.feature.organization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.DeleteOutcome
import com.certq.core.data.repository.InstituteDetailsData
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SwitchInstituteOutcome
import com.certq.core.domain.validation.DepartmentValidationResult
import com.certq.core.domain.validation.InstituteValidationResult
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OrganizationUiEvent {
    data class Message(val text: String) : OrganizationUiEvent
    data class ConfirmDraftSwitch(
        val targetInstituteId: Long,
        val targetInstituteName: String,
        val currentInstituteName: String,
        val draftCount: Int,
    ) : OrganizationUiEvent
    data object SavedAndNavigateBack : OrganizationUiEvent
    data object DeletedAndNavigateBack : OrganizationUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrganizationViewModel @Inject constructor(
    private val repository: OrganizationRepository,
    private val prefsDataStore: OnboardingPreferencesDataStore,
) : ViewModel() {

    val activeInstituteState: StateFlow<ActiveInstituteState?> = repository.activeInstituteState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _instituteSearchQuery = MutableStateFlow("")
    val instituteSearchQuery: StateFlow<String> = _instituteSearchQuery.asStateFlow()

    val institutes: StateFlow<List<InstituteEntity>> = _instituteSearchQuery
        .flatMapLatest { query -> repository.observeInstitutes(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedInstitutes: StateFlow<List<InstituteEntity>> = repository.observeArchivedInstitutes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _departmentSearchQuery = MutableStateFlow("")
    val departmentSearchQuery: StateFlow<String> = _departmentSearchQuery.asStateFlow()

    private val _instituteErrors = MutableStateFlow(InstituteValidationResult())
    val instituteErrors: StateFlow<InstituteValidationResult> = _instituteErrors.asStateFlow()

    private val _departmentErrors = MutableStateFlow(DepartmentValidationResult())
    val departmentErrors: StateFlow<DepartmentValidationResult> = _departmentErrors.asStateFlow()

    private val _events = MutableSharedFlow<OrganizationUiEvent>()
    val events = _events.asSharedFlow()

    fun updateInstituteSearch(query: String) {
        _instituteSearchQuery.value = query
    }

    fun updateDepartmentSearch(query: String) {
        _departmentSearchQuery.value = query
    }

    fun observeInstituteDetails(instituteId: Long): Flow<InstituteDetailsData?> =
        repository.observeInstituteDetails(instituteId)

    fun observeDepartments(instituteId: Long): Flow<List<DepartmentEntity>> =
        _departmentSearchQuery.flatMapLatest { q -> repository.observeDepartments(instituteId, q) }

    fun observeArchivedDepartments(instituteId: Long): Flow<List<DepartmentEntity>> =
        repository.observeArchivedDepartments(instituteId)

    suspend fun loadInstitute(instituteId: Long): InstituteEntity? = repository.getInstitute(instituteId)

    suspend fun loadDepartment(departmentId: Long): DepartmentEntity? = repository.getDepartment(departmentId)

    fun resetInstituteErrors() {
        _instituteErrors.value = InstituteValidationResult()
    }

    fun clearInstituteFieldError(
        name: Boolean = false,
        address: Boolean = false,
        line1: Boolean = false,
        city: Boolean = false,
        state: Boolean = false,
        postal: Boolean = false,
        country: Boolean = false,
        contact: Boolean = false,
        email: Boolean = false,
        website: Boolean = false,
    ) {
        val curr = _instituteErrors.value
        _instituteErrors.value = curr.copy(
            nameError = if (name) null else curr.nameError,
            addressError = if (address) null else curr.addressError,
            streetAddressLine1Error = if (line1) null else curr.streetAddressLine1Error,
            cityError = if (city) null else curr.cityError,
            stateOrProvinceError = if (state) null else curr.stateOrProvinceError,
            postalCodeError = if (postal) null else curr.postalCodeError,
            countryError = if (country) null else curr.countryError,
            contactError = if (contact) null else curr.contactError,
            emailError = if (email) null else curr.emailError,
            websiteError = if (website) null else curr.websiteError,
        )
    }

    fun resetDepartmentErrors() {
        _departmentErrors.value = DepartmentValidationResult()
    }

    fun saveInstitute(
        existingId: Long?,
        name: String,
        address: String = "",
        contactNumber: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
        logoPath: String?,
        customHeaderPath: String?,
        letterheadId: Int = 1,
        streetAddressLine1: String? = null,
        streetAddressLine2: String? = null,
        city: String? = null,
        stateOrProvince: String? = null,
        postalCode: String? = null,
        country: String? = null,
    ) {
        val validation = if (streetAddressLine1 != null || city != null || stateOrProvince != null || postalCode != null || country != null) {
            SetupValidators.validateInstituteStructured(
                name = name,
                streetAddressLine1 = streetAddressLine1.orEmpty(),
                city = city.orEmpty(),
                stateOrProvince = stateOrProvince.orEmpty(),
                postalCode = postalCode.orEmpty(),
                country = country.orEmpty(),
                contactNumber = contactNumber,
                email = email,
                website = website,
            )
        } else {
            SetupValidators.validateInstitute(
                name = name,
                address = address,
                contactNumber = contactNumber,
                email = email,
                website = website,
            )
        }
        _instituteErrors.value = validation
        if (!validation.isValid) return

        viewModelScope.launch {
            val savedId = repository.saveInstitute(
                existingId = existingId,
                name = name,
                address = address,
                contactNumber = contactNumber,
                hfrId = hfrId,
                ceaNumber = ceaNumber,
                email = email,
                website = website,
                logoPath = logoPath,
                customHeaderPath = customHeaderPath,
                letterheadId = letterheadId,
                streetAddressLine1 = streetAddressLine1,
                streetAddressLine2 = streetAddressLine2,
                city = city,
                stateOrProvince = stateOrProvince,
                postalCode = postalCode,
                country = country,
            )
            val currentActive = prefsDataStore.state.first().activeInstituteId
            if (currentActive == null) {
                prefsDataStore.setActiveInstituteId(savedId)
            }
            _events.emit(OrganizationUiEvent.SavedAndNavigateBack)
        }
    }

    fun requestSetActiveInstitute(institute: InstituteEntity) {
        viewModelScope.launch {
            val currentActive = prefsDataStore.state.first().activeInstituteId
            when (val outcome = repository.requestSwitchActiveInstitute(currentActive, institute.id)) {
                is SwitchInstituteOutcome.Switched -> {
                    _events.emit(OrganizationUiEvent.Message("Active institute set to ${institute.name}."))
                }
                is SwitchInstituteOutcome.RequiresDraftConfirmation -> {
                    _events.emit(
                        OrganizationUiEvent.ConfirmDraftSwitch(
                            targetInstituteId = institute.id,
                            targetInstituteName = institute.name,
                            currentInstituteName = outcome.currentInstituteName,
                            draftCount = outcome.draftCount,
                        ),
                    )
                }
            }
        }
    }

    fun confirmSetActiveInstitute(targetInstituteId: Long, targetName: String) {
        viewModelScope.launch {
            repository.confirmSwitchActiveInstitute(targetInstituteId)
            _events.emit(OrganizationUiEvent.Message("Active institute switched to $targetName."))
        }
    }

    fun archiveInstitute(instituteId: Long) {
        viewModelScope.launch {
            val currentActive = prefsDataStore.state.first().activeInstituteId
            repository.archiveInstitute(instituteId, currentActive)
            _events.emit(OrganizationUiEvent.Message("Institute archived. Historical certificates remain intact."))
        }
    }

    fun deleteInstituteIfSafe(instituteId: Long) {
        viewModelScope.launch {
            val currentActive = prefsDataStore.state.first().activeInstituteId
            when (repository.deleteInstituteIfSafe(instituteId, currentActive)) {
                DeleteOutcome.Deleted -> _events.emit(OrganizationUiEvent.DeletedAndNavigateBack)
                DeleteOutcome.BlockedByHistory -> _events.emit(
                    OrganizationUiEvent.Message("Cannot delete: linked records exist. Use Archive instead."),
                )
            }
        }
    }

    fun saveDepartment(
        instituteId: Long,
        departmentId: Long?,
        name: String,
    ) {
        val validation = SetupValidators.validateDepartment(name)
        _departmentErrors.value = validation
        if (!validation.isValid) return

        viewModelScope.launch {
            when (val outcome = repository.saveDepartment(instituteId, departmentId, name)) {
                is SaveDepartmentOutcome.Saved -> _events.emit(OrganizationUiEvent.SavedAndNavigateBack)
                SaveDepartmentOutcome.DuplicateName -> {
                    _departmentErrors.value = DepartmentValidationResult(
                        nameError = "A department with this name already exists in this institute.",
                    )
                }
                is SaveDepartmentOutcome.InvalidInput -> {
                    _departmentErrors.value = DepartmentValidationResult(nameError = outcome.message)
                }
            }
        }
    }

    fun archiveDepartment(departmentId: Long) {
        viewModelScope.launch {
            repository.archiveDepartment(departmentId)
            _events.emit(OrganizationUiEvent.Message("Department archived. Historical snapshots remain intact."))
        }
    }

    fun restoreInstitute(instituteId: Long) {
        viewModelScope.launch {
            repository.restoreInstitute(instituteId)
            _events.emit(OrganizationUiEvent.Message("Institute restored."))
        }
    }

    fun restoreDepartment(departmentId: Long) {
        viewModelScope.launch {
            repository.restoreDepartment(departmentId)
            _events.emit(OrganizationUiEvent.Message("Department restored."))
        }
    }

    fun assignDoctorToDepartment(doctorId: Long, instituteId: Long, departmentId: Long?) {
        viewModelScope.launch {
            repository.assignDoctorToDepartment(doctorId, instituteId, departmentId)
                .onSuccess {
                    _events.emit(
                        OrganizationUiEvent.Message(
                            if (departmentId == null) "Removed department assignment." else "Updated department assignment.",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.emit(OrganizationUiEvent.Message(err.message ?: "Unable to update department assignment."))
                }
        }
    }

    fun deleteDepartmentIfSafe(departmentId: Long) {
        viewModelScope.launch {
            when (repository.deleteDepartmentIfSafe(departmentId)) {
                DeleteOutcome.Deleted -> _events.emit(OrganizationUiEvent.Message("Unused department deleted."))
                DeleteOutcome.BlockedByHistory -> _events.emit(
                    OrganizationUiEvent.Message("Cannot delete: linked records exist. Use Archive instead."),
                )
            }
        }
    }
}
