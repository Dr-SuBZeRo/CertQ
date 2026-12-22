package com.certq.feature.certificates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.IssuedCertificateDetail
import com.certq.core.data.repository.IssuedCertificateSummary
import com.certq.core.data.repository.IssuedHistoryFilter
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed interface HistoryUiEvent {
    data class Message(val text: String) : HistoryUiEvent
}

sealed interface CertificateDetailUiState {
    data object Loading : CertificateDetailUiState
    data class Loaded(val detail: IssuedCertificateDetail) : CertificateDetailUiState
    data object NotFound : CertificateDetailUiState
    data class Error(val message: String) : CertificateDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CertificateHistoryViewModel @Inject constructor(
    private val issuanceRepository: CertificateIssuanceRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(IssuedHistoryFilter.ALL)
    val filter: StateFlow<IssuedHistoryFilter> = _filter.asStateFlow()

    val issuedHistory: StateFlow<List<IssuedCertificateSummary>> =
        combine(_searchQuery, _filter) { q, f -> q to f }
            .flatMapLatest { (q, f) -> issuanceRepository.observeIssuedHistory(q, f) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    private val _events = MutableSharedFlow<HistoryUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HistoryUiEvent> = _events.asSharedFlow()

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun updateFilter(filter: IssuedHistoryFilter) {
        _filter.value = filter
    }

    fun observeDetail(certificateId: Long): Flow<IssuedCertificateDetail?> =
        issuanceRepository.observeIssuedDetail(certificateId)

    fun observeDetailState(certificateId: Long): Flow<CertificateDetailUiState> =
        issuanceRepository.observeIssuedDetail(certificateId)
            .map<IssuedCertificateDetail?, CertificateDetailUiState> { detail ->
                if (detail != null) {
                    CertificateDetailUiState.Loaded(detail)
                } else {
                    CertificateDetailUiState.NotFound
                }
            }
            .onStart { emit(CertificateDetailUiState.Loading) }
            .catch { err ->
                emit(CertificateDetailUiState.Error(err.message ?: "Unable to load certificate details."))
            }

    fun voidCertificate(certificateId: Long, reason: String) {
        viewModelScope.launch {
            issuanceRepository.voidCertificate(certificateId, reason)
                .onSuccess { _events.tryEmit(HistoryUiEvent.Message("Certificate voided. Original record & PDF preserved.")) }
                .onFailure { _events.tryEmit(HistoryUiEvent.Message(it.message ?: "Unable to void certificate.")) }
        }
    }

    fun createReplacementDraft(
        originalCertificateId: Long,
        reason: String,
        onDraftCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            issuanceRepository.createReplacementDraft(originalCertificateId, reason)
                .onSuccess { draftId ->
                    _events.tryEmit(HistoryUiEvent.Message("Replacement draft created."))
                    onDraftCreated(draftId)
                }
                .onFailure { _events.tryEmit(HistoryUiEvent.Message(it.message ?: "Unable to create replacement.")) }
        }
    }

    fun preparePdf(
        certificateId: Long,
        onReady: (File, IssuedCertificateDetail) -> Unit,
    ) {
        viewModelScope.launch {
            val detail = issuanceRepository.observeIssuedDetail(certificateId).first()
            if (detail == null) {
                _events.tryEmit(HistoryUiEvent.Message("Certificate details not found."))
                return@launch
            }
            issuanceRepository.preparePdfForDisplayOrExport(certificateId)
                .onSuccess { file -> onReady(file, detail) }
                .onFailure { _events.tryEmit(HistoryUiEvent.Message(it.message ?: "Unable to prepare PDF.")) }
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(HistoryUiEvent.Message(msg))
    }
}
