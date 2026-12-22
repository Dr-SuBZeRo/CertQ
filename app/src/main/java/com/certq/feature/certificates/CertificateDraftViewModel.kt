package com.certq.feature.certificates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.repository.CertificateDraftDetails
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateDraftSummary
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.DraftDeleteOutcome
import com.certq.core.data.repository.DraftListFilter
import com.certq.core.data.repository.PatientFilter
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.validation.CertificateValidationResult
import com.certq.core.domain.validation.CertificateValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DraftSaveState {
    data object Idle : DraftSaveState
    data object Saving : DraftSaveState
    data object Saved : DraftSaveState
    data class Error(val message: String) : DraftSaveState
}

sealed interface DraftUiEvent {
    data class Message(val text: String) : DraftUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CertificateDraftViewModel @Inject constructor(
    private val repository: CertificateDraftRepository,
    private val issuanceRepository: CertificateIssuanceRepository,
    patientRepository: PatientRepository,
) : ViewModel() {

    private val _selectedPatientId = MutableStateFlow<Long?>(null)
    val selectedPatientId: StateFlow<Long?> = _selectedPatientId.asStateFlow()

    private val _selectedCertificateType = MutableStateFlow<CertificateType?>(null)
    val selectedCertificateType: StateFlow<CertificateType?> = _selectedCertificateType.asStateFlow()

    private val _draftSearchQuery = MutableStateFlow("")
    val draftSearchQuery: StateFlow<String> = _draftSearchQuery.asStateFlow()

    private val _draftFilter = MutableStateFlow(DraftListFilter.ACTIVE)
    val draftFilter: StateFlow<DraftListFilter> = _draftFilter.asStateFlow()

    val activePatients: StateFlow<List<PatientEntity>> =
        patientRepository.observePatients("", PatientFilter.ACTIVE)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    val drafts: StateFlow<List<CertificateDraftSummary>> =
        combine(_draftSearchQuery, _draftFilter) { q, f -> q to f }
            .flatMapLatest { (q, f) -> repository.observeDrafts(q, f) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    val allDrafts: StateFlow<List<CertificateDraftSummary>> =
        repository.observeDrafts("", DraftListFilter.ALL)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    private val _isCreatingDraft = MutableStateFlow(false)
    val isCreatingDraft: StateFlow<Boolean> = _isCreatingDraft.asStateFlow()

    private val _isIssuing = MutableStateFlow(false)
    val isIssuing: StateFlow<Boolean> = _isIssuing.asStateFlow()

    private val _saveState = MutableStateFlow<DraftSaveState>(DraftSaveState.Idle)
    val saveState: StateFlow<DraftSaveState> = _saveState.asStateFlow()

    private val _events = MutableSharedFlow<DraftUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<DraftUiEvent> = _events.asSharedFlow()

    private var autoSaveJob: Job? = null

    fun selectPatient(patientId: Long?) {
        _selectedPatientId.value = patientId
    }

    fun selectCertificateType(type: CertificateType?) {
        _selectedCertificateType.value = type
    }

    fun updateDraftSearch(query: String) {
        _draftSearchQuery.value = query
    }

    fun updateDraftFilter(filter: DraftListFilter) {
        _draftFilter.value = filter
    }

    fun resetSaveState() {
        _saveState.value = DraftSaveState.Idle
    }

    fun observeDraftDetails(draftId: Long): Flow<CertificateDraftDetails?> =
        repository.observeDraftDetails(draftId)

    fun observeIssuedForPatient(patientId: Long): Flow<List<CertificateEntity>> =
        repository.observeIssuedForPatient(patientId)

    fun validateDraft(
        patientId: Long?,
        doctorId: Long?,
        instituteId: Long?,
        payload: CertificatePayload,
    ): CertificateValidationResult =
        CertificateValidator.validate(
            patientId = patientId,
            doctorId = doctorId,
            instituteId = instituteId,
            payload = payload,
        )

    fun createDraftAndOpen(
        certificateType: CertificateType,
        patientId: Long,
        doctorId: Long,
        instituteId: Long,
        departmentId: Long?,
        onCreated: (Long) -> Unit,
    ) {
        if (_isCreatingDraft.value) return
        viewModelScope.launch {
            _isCreatingDraft.value = true
            try {
                repository.createDraft(
                    certificateType = certificateType,
                    patientId = patientId,
                    doctorId = doctorId,
                    instituteId = instituteId,
                    departmentId = departmentId,
                ).onSuccess { draftId ->
                    _saveState.value = DraftSaveState.Saved
                    onCreated(draftId)
                }.onFailure { err ->
                    _events.tryEmit(
                        DraftUiEvent.Message(err.message ?: "Unable to create certificate draft."),
                    )
                }
            } finally {
                _isCreatingDraft.value = false
            }
        }
    }

    fun scheduleAutoSave(
        draftId: Long,
        payload: CertificatePayload,
    ) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(600)
            performSave(draftId = draftId, payload = payload, markReadyForReview = false)
        }
    }

    fun saveImmediately(
        draftId: Long,
        payload: CertificatePayload,
        markReadyForReview: Boolean = false,
        onComplete: ((Result<CertificateDraftStatus>) -> Unit)? = null,
    ) {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            val result = performSave(
                draftId = draftId,
                payload = payload,
                markReadyForReview = markReadyForReview,
            )
            onComplete?.invoke(result)
        }
    }

    private suspend fun performSave(
        draftId: Long,
        payload: CertificatePayload,
        markReadyForReview: Boolean,
    ): Result<CertificateDraftStatus> {
        _saveState.value = DraftSaveState.Saving
        val result = repository.saveDraftContent(
            draftId = draftId,
            payload = payload,
            markReadyForReview = markReadyForReview,
        )
        _saveState.value = result.fold(
            onSuccess = { DraftSaveState.Saved },
            onFailure = { err -> DraftSaveState.Error(err.message ?: "Failed to save draft.") },
        )
        return result
    }

    fun archiveDraft(draftId: Long) {
        viewModelScope.launch {
            repository.archiveDraft(draftId)
                .onSuccess { _events.tryEmit(DraftUiEvent.Message("Draft archived.")) }
                .onFailure { _events.tryEmit(DraftUiEvent.Message(it.message ?: "Unable to archive draft.")) }
        }
    }

    fun restoreDraft(draftId: Long) {
        viewModelScope.launch {
            repository.restoreDraft(draftId)
                .onSuccess { _events.tryEmit(DraftUiEvent.Message("Draft restored for editing.")) }
                .onFailure { _events.tryEmit(DraftUiEvent.Message(it.message ?: "Unable to restore draft.")) }
        }
    }

    fun deleteDraftSafely(draftId: Long) {
        viewModelScope.launch {
            when (repository.deleteDraftSafely(draftId)) {
                DraftDeleteOutcome.Deleted ->
                    _events.tryEmit(DraftUiEvent.Message("Draft deleted."))
                DraftDeleteOutcome.BlockedIssuedRecord ->
                    _events.tryEmit(DraftUiEvent.Message("Issued or voided certificates cannot be deleted."))
                DraftDeleteOutcome.NotFound ->
                    _events.tryEmit(DraftUiEvent.Message("Draft not found."))
            }
        }
    }

    suspend fun getNumberingPreview(instituteId: Long): String =
        issuanceRepository.getNumberingPreviewForInstitute(instituteId)

    fun previewDraftPdf(
        draftId: Long,
        paperSize: PdfPaperSize,
        place: String?,
        customWording: String?,
        onReady: (java.io.File) -> Unit,
    ) {
        viewModelScope.launch {
            issuanceRepository.previewDraftPdf(
                draftId = draftId,
                paperSize = paperSize,
                place = place,
                customWording = customWording,
            ).onSuccess { file ->
                onReady(file)
            }.onFailure { err ->
                _events.tryEmit(DraftUiEvent.Message(err.message ?: "Unable to generate PDF preview."))
            }
        }
    }

    fun issueDraft(
        draftId: Long,
        paperSize: PdfPaperSize,
        place: String?,
        customWording: String?,
        doctorConfirmed: Boolean,
        onIssued: (Long) -> Unit,
    ) {
        if (_isIssuing.value) return
        viewModelScope.launch {
            _isIssuing.value = true
            try {
                issuanceRepository.issueDraft(
                    draftId = draftId,
                    paperSize = paperSize,
                    place = place,
                    customWording = customWording,
                    doctorConfirmed = doctorConfirmed,
                ).onSuccess { issued ->
                    _events.tryEmit(DraftUiEvent.Message("Issued ${issued.entity.certificateNumber}."))
                    onIssued(issued.entity.id)
                }.onFailure { err ->
                    _events.tryEmit(DraftUiEvent.Message(err.message ?: "Unable to issue certificate."))
                }
            } finally {
                _isIssuing.value = false
            }
        }
    }
}
