package com.certq.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.repository.PatientDeleteOutcome
import com.certq.core.data.repository.PatientDetailsData
import com.certq.core.data.repository.PatientDuplicateMatch
import com.certq.core.data.repository.PatientFilter
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.validation.DobOrAgeMode
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientRelationshipType
import com.certq.core.domain.validation.PatientTitle
import com.certq.core.domain.validation.PatientValidationResult
import com.certq.core.domain.validation.PatientValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PatientUiEvent {
    data class Message(val text: String) : PatientUiEvent
    data object Deleted : PatientUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PatientViewModel @Inject constructor(
    private val repository: PatientRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(PatientFilter.ACTIVE)
    val filter: StateFlow<PatientFilter> = _filter.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    val patients: StateFlow<List<PatientEntity>> = combine(_searchQuery, _filter) { query, filter ->
        query to filter
    }.flatMapLatest { (query, filter) ->
        repository.observePatients(query, filter)
            .onStart {
                _isLoading.value = true
                _loadError.value = null
            }
            .onEach {
                _isLoading.value = false
                _loadError.value = null
            }
            .catch { err ->
                _isLoading.value = false
                _loadError.value = err.message ?: "Unable to load patient records."
                emit(emptyList())
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _errors = MutableStateFlow(PatientValidationResult())
    val errors: StateFlow<PatientValidationResult> = _errors.asStateFlow()

    private val _duplicateMatches = MutableStateFlow<List<PatientDuplicateMatch>>(emptyList())
    val duplicateMatches: StateFlow<List<PatientDuplicateMatch>> = _duplicateMatches.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<PatientUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<PatientUiEvent> = _events.asSharedFlow()

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun updateFilter(filter: PatientFilter) {
        _filter.value = filter
    }

    fun observePatientDetails(patientId: Long): Flow<PatientDetailsData?> =
        repository.observePatientDetails(patientId)

    suspend fun loadPatient(patientId: Long): PatientEntity? =
        repository.getPatient(patientId)

    fun resetErrors() {
        _errors.value = PatientValidationResult()
    }

    fun dismissDuplicateWarning() {
        _duplicateMatches.value = emptyList()
    }

    fun clearFieldError(
        clearTitle: Boolean = false,
        clearFullName: Boolean = false,
        clearDobOrAge: Boolean = false,
        clearPrimaryContact: Boolean = false,
        clearAlternateContact: Boolean = false,
        clearMark1: Boolean = false,
        clearMark2: Boolean = false,
        clearCustomRelationship: Boolean = false,
    ) {
        val curr = _errors.value
        _errors.value = curr.copy(
            titleError = if (clearTitle) null else curr.titleError,
            fullNameError = if (clearFullName) null else curr.fullNameError,
            dobOrAgeError = if (clearDobOrAge) null else curr.dobOrAgeError,
            primaryContactError = if (clearPrimaryContact) null else curr.primaryContactError,
            alternateContactError = if (clearAlternateContact) null else curr.alternateContactError,
            identificationMark1Error = if (clearMark1) null else curr.identificationMark1Error,
            identificationMark2Error = if (clearMark2) null else curr.identificationMark2Error,
            customRelationshipError = if (clearCustomRelationship) null else curr.customRelationshipError,
        )
    }

    fun savePatient(
        patientId: Long?,
        selectedTitle: PatientTitle,
        customTitle: String,
        fullName: String,
        dobOrAgeMode: DobOrAgeMode,
        dobInput: String,
        ageInput: String,
        primaryContact: String,
        alternateContact: String,
        gender: String?,
        address: String = "",
        identificationMark1: String,
        identificationMark2: String,
        relativeName: String = "",
        relationshipType: PatientRelationshipType? = null,
        customRelationship: String = "",
        street1: String = "",
        street2: String = "",
        city: String = "",
        state: String = "",
        pinCode: String = "",
        country: String = "",
        bypassDuplicateWarning: Boolean,
        onSaved: (Long) -> Unit,
    ) {
        if (_isSaving.value) return

        val validation = PatientValidator.validate(
            selectedTitle = selectedTitle,
            customTitle = customTitle,
            fullName = fullName,
            dobOrAgeMode = dobOrAgeMode,
            dobInput = dobInput,
            ageInput = ageInput,
            primaryContact = primaryContact,
            alternateContact = alternateContact,
            identificationMark1 = identificationMark1,
            identificationMark2 = identificationMark2,
            relativeName = relativeName,
            relationshipType = relationshipType,
            customRelationship = customRelationship,
        )
        _errors.value = validation
        if (!validation.isValid) return

        val resolvedTitle = if (selectedTitle == PatientTitle.OTHER) customTitle.trim() else selectedTitle.label
        val storedDobOrAge = when (dobOrAgeMode) {
            DobOrAgeMode.DATE_OF_BIRTH -> PatientDobAgeHelper.formatStorageFromDob(dobInput)
            DobOrAgeMode.AGE_AT_REGISTRATION -> PatientDobAgeHelper.formatStorageFromAge(ageInput)
        }

        viewModelScope.launch {
            _isSaving.value = true
            try {
                if (!bypassDuplicateWarning && patientId == null) {
                    val matches = repository.checkPotentialDuplicates(
                        fullName = fullName,
                        primaryContact = primaryContact,
                        dobOrAge = storedDobOrAge,
                        excludeId = patientId,
                    )
                    if (matches.isNotEmpty()) {
                        _duplicateMatches.value = matches
                        return@launch
                    }
                }
                val savedId = repository.savePatient(
                    patientId = patientId,
                    title = resolvedTitle,
                    fullName = fullName,
                    dobOrAge = storedDobOrAge,
                    primaryContact = primaryContact,
                    identificationMark1 = identificationMark1,
                    identificationMark2 = identificationMark2,
                    gender = gender,
                    address = address,
                    alternateContact = alternateContact,
                    relativeName = relativeName,
                    relationshipType = relationshipType,
                    customRelationship = customRelationship,
                    street1 = street1,
                    street2 = street2,
                    city = city,
                    state = state,
                    pinCode = pinCode,
                    country = country,
                )
                _duplicateMatches.value = emptyList()
                _events.tryEmit(
                    PatientUiEvent.Message(
                        if (patientId == null) "Patient registered locally." else "Patient profile updated.",
                    ),
                )
                onSaved(savedId)
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun archivePatient(patientId: Long) {
        viewModelScope.launch {
            if (repository.archivePatient(patientId)) {
                _events.tryEmit(PatientUiEvent.Message("Patient archived. Certificate history remains preserved."))
            }
        }
    }

    fun restorePatient(patientId: Long) {
        viewModelScope.launch {
            if (repository.restorePatient(patientId)) {
                _events.tryEmit(PatientUiEvent.Message("Patient restored to active directory."))
            }
        }
    }

    fun deletePatientIfSafe(patientId: Long) {
        viewModelScope.launch {
            when (val outcome = repository.deletePatientIfSafe(patientId)) {
                PatientDeleteOutcome.Deleted -> {
                    _events.tryEmit(PatientUiEvent.Message("Patient record deleted."))
                    _events.tryEmit(PatientUiEvent.Deleted)
                }
                is PatientDeleteOutcome.BlockedByHistory -> {
                    _events.tryEmit(
                        PatientUiEvent.Message(
                            "Cannot delete: ${outcome.certificateCount} certificate(s) reference this patient. Archive instead.",
                        ),
                    )
                }
                PatientDeleteOutcome.NotFound -> {
                    _events.tryEmit(PatientUiEvent.Message("Patient record not found."))
                }
            }
        }
    }
}
