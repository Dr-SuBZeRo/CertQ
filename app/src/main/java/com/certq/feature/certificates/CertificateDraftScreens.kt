package com.certq.feature.certificates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.DraftListFilter
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQEmptyState
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQListRow
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.HospitalAdmissionStatus
import com.certq.core.domain.model.MedicalLeaveBasis
import com.certq.core.domain.model.NumberToWordsFormatter
import com.certq.core.domain.model.PronounChoice
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.ExtensionParentResolutionResult
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.parseCertificateType
import com.certq.core.domain.model.resolveExtensionParentResult
import com.certq.core.domain.model.suggestNextDayIso
import com.certq.core.domain.validation.CertificateValidator
import com.certq.core.domain.validation.ExtensionTimingStatus
import com.certq.core.pdf.CertificatePrintAndShareHelper
import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.CertificateValidationResult
import com.certq.core.domain.validation.PatientDobAgeHelper
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCertificateWorkflowScreen(
    viewModel: CertificateDraftViewModel,
    activeInstituteState: ActiveInstituteState?,
    activeDoctorState: ActiveDoctorState?,
    onManageInstitutes: () -> Unit,
    onManageDoctors: () -> Unit,
    onRegisterNewPatient: () -> Unit,
    onOpenDraftForm: (Long) -> Unit,
    onOpenDraftList: () -> Unit,
    contentPadding: PaddingValues,
) {
    val patients by viewModel.activePatients.collectAsStateWithLifecycle()
    val selectedPatientId by viewModel.selectedPatientId.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedCertificateType.collectAsStateWithLifecycle()
    val isCreating by viewModel.isCreatingDraft.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val ext = CertQTheme.colors
    var patientDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DraftUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val activeInstitute = (activeInstituteState as? ActiveInstituteState.Active)?.institute
    val activeDoctor = (activeDoctorState as? ActiveDoctorState.Active)?.doctor
    val activeDepartment = (activeDoctorState as? ActiveDoctorState.Active)?.department
    val selectedPatient = patients.firstOrNull { it.id == selectedPatientId }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "New Certificate Draft",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Select patient, confirm active clinic & practitioner, and choose one of the nine certificate workflows. Drafts are saved locally and are not issued certificates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    CertQSecondaryButton(
                        text = "Open Saved Drafts",
                        leadingIcon = Icons.Rounded.History,
                        onClick = onOpenDraftList,
                    )
                }
            }

            item {
                CertQCard {
                    Text(
                        text = "1. Issuing Context",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (activeInstitute == null) {
                        CertQInfoPanel(
                            title = "No Active Institute Selected",
                            body = "Select or create an institute before starting a certificate draft.",
                            tone = InfoPanelTone.WARNING,
                        )
                        CertQGhostButton(text = "Select Institute", onClick = onManageInstitutes)
                    } else {
                        ContextRow("Institute", activeInstitute.name)
                        if (activeDoctor == null) {
                            CertQInfoPanel(
                                title = "No Associated Doctor Selected",
                                body = "Select a doctor associated with ${activeInstitute.name} before creating a draft.",
                                tone = InfoPanelTone.WARNING,
                            )
                            CertQGhostButton(text = "Select Doctor", onClick = onManageDoctors)
                        } else {
                            ContextRow("Doctor", "${activeDoctor.fullName} (${activeDoctor.qualification})")
                            if (activeDepartment != null) {
                                ContextRow("Department", activeDepartment.name)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "2. Patient Selection *",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (patients.isEmpty()) {
                        CertQInfoPanel(
                            title = "No Active Patients",
                            body = "Register a patient first. Your certificate creation context will remain preserved.",
                            tone = InfoPanelTone.INFO,
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = patientDropdownExpanded,
                            onExpandedChange = { patientDropdownExpanded = !patientDropdownExpanded },
                        ) {
                            OutlinedTextField(
                                value = selectedPatient?.let {
                                    "${it.title} ${it.fullName} · ${it.primaryContact}"
                                } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Patient *") },
                                placeholder = { Text("Choose an active patient") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = patientDropdownExpanded) },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
                            )
                            ExposedDropdownMenu(
                                expanded = patientDropdownExpanded,
                                onDismissRequest = { patientDropdownExpanded = false },
                            ) {
                                patients.forEach { patient ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${patient.title} ${patient.fullName} (${patient.primaryContact})")
                                        },
                                        onClick = {
                                            viewModel.selectPatient(patient.id)
                                            patientDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    CertQGhostButton(
                        text = "Register New Patient",
                        leadingIcon = Icons.Rounded.PersonAdd,
                        onClick = onRegisterNewPatient,
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "3. Certificate Type *",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CertificateType.entries.forEach { type ->
                        val isSelected = selectedType == type
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder,
                            ),
                            color = if (isSelected) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                            onClick = { viewModel.selectCertificateType(type) },
                        ) {
                            Row(
                                modifier = Modifier.padding(CertQSpacing.cardPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MedicalInformation,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else ext.mutedText,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = type.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = type.shortDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.mutedText,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val canContinue = activeInstitute != null &&
                    activeDoctor != null &&
                    selectedPatient != null &&
                    selectedType != null
                CertQPrimaryButton(
                    text = "Continue to Certificate Form",
                    enabled = canContinue,
                    loading = isCreating,
                    onClick = {
                        if (activeInstitute != null && activeDoctor != null && selectedPatient != null && selectedType != null) {
                            viewModel.createDraftAndOpen(
                                certificateType = selectedType!!,
                                patientId = selectedPatient.id,
                                doctorId = activeDoctor.id,
                                instituteId = activeInstitute.id,
                                departmentId = activeDepartment?.id,
                                onCreated = onOpenDraftForm,
                            )
                        }
                    },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificateDraftFormScreen(
    draftId: Long,
    viewModel: CertificateDraftViewModel,
    onBack: () -> Unit,
    onOpenReview: (Long) -> Unit,
) {
    val details by viewModel.observeDraftDetails(draftId).collectAsStateWithLifecycle(initialValue = null)
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val data = details
    if (data == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CertQProgressIndicator(description = "Loading draft")
        }
        return
    }

    var currentPayload by remember(draftId) { mutableStateOf(data.payload) }
    var initialized by rememberSaveable(draftId) { mutableStateOf(false) }
    var validationErrors by remember { mutableStateOf(CertificateValidationResult()) }

    LaunchedEffect(data.entity.id) {
        if (!initialized) {
            currentPayload = data.payload
            initialized = true
        }
    }

    val issuedForPatient by (data.patient?.id?.let { pid ->
        viewModel.observeIssuedForPatient(pid).collectAsStateWithLifecycle(initialValue = emptyList())
    } ?: remember { mutableStateOf(emptyList()) })

    val onPayloadChanged: (CertificatePayload) -> Unit = { updated ->
        currentPayload = updated
        if (validationErrors.fieldErrors.isNotEmpty()) {
            validationErrors = viewModel.validateDraft(
                patientId = data.patient?.id,
                doctorId = data.doctor?.id,
                instituteId = data.institute?.id,
                payload = updated,
            )
        }
        viewModel.scheduleAutoSave(draftId, updated)
    }

    val latestSaveOnLeave by rememberUpdatedState {
        if (data.draftStatus.isEditable) {
            viewModel.saveImmediately(draftId, currentPayload, markReadyForReview = false)
        }
    }

    DisposableEffect(draftId) {
        onDispose { latestSaveOnLeave() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = data.certificateType.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        Text(
                            text = when (val s = saveState) {
                                DraftSaveState.Idle -> "Draft — Auto-save enabled"
                                DraftSaveState.Saving -> "Saving draft..."
                                DraftSaveState.Saved -> "Draft saved locally"
                                is DraftSaveState.Error -> "Save error: ${s.message}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (saveState is DraftSaveState.Error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                CertQTheme.colors.mutedText
                            },
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            latestSaveOnLeave()
                            onBack()
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.large),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
            ) {
                CertQCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Draft Context", style = MaterialTheme.typography.titleMedium)
                        CertQStatusBadge(label = "Draft — Not Issued", tone = StatusBadgeTone.UNAVAILABLE)
                    }
                    ContextRow(
                        "Patient",
                        data.patient?.let { "${it.title} ${it.fullName}" } ?: "Patient #${data.entity.patientId}",
                    )
                    ContextRow("Institute", data.institute?.name ?: "Institute #${data.entity.instituteId}")
                    ContextRow("Doctor", data.doctor?.fullName ?: "Doctor #${data.entity.doctorId}")
                    if (data.department != null) {
                        ContextRow("Department", data.department.name)
                    }
                }

                if (validationErrors.associationError != null) {
                    CertQInfoPanel(
                        title = "Association Error",
                        body = validationErrors.associationError.orEmpty(),
                        tone = InfoPanelTone.WARNING,
                    )
                }

                when (val payload = currentPayload) {
                    is MedicalLeavePayload -> MedicalLeaveFormFields(payload, validationErrors, onPayloadChanged)
                    is MedicalFitnessPayload -> MedicalFitnessFormFields(payload, validationErrors, onPayloadChanged)
                    is JobJoiningFitnessPayload -> JobJoiningFormFields(payload, validationErrors, onPayloadChanged)
                    is MedicalLeaveExtensionPayload -> LeaveExtensionFormFields(
                        payload = payload,
                        issuedCandidates = issuedForPatient,
                        errors = validationErrors,
                        onChange = onPayloadChanged,
                    )
                    is GeneralMedicalPayload -> GeneralMedicalFormFields(payload, validationErrors, onPayloadChanged)
                    is HospitalAdmissionPayload -> HospitalAdmissionFormFields(
                        payload = payload,
                        instituteName = data.institute?.name ?: "",
                        errors = validationErrors,
                        onChange = onPayloadChanged,
                    )
                    is MedicalAttendancePayload -> MedicalAttendanceFormFields(payload, validationErrors, onPayloadChanged)
                    is TravelFitnessPayload -> TravelFitnessFormFields(payload, validationErrors, onPayloadChanged)
                    is SchoolCollegeMedicalPayload -> SchoolCollegeFormFields(payload, validationErrors, onPayloadChanged)
                }

                CertificatePresentationAndPrivacySection(
                    payload = currentPayload,
                    errors = validationErrors,
                    onChange = { updated -> onPayloadChanged(updated) },
                )

                validationErrors.warnings.forEach { warningMsg ->
                    CertQInfoPanel(
                        title = "Clinical / Administrative Notice",
                        body = warningMsg,
                        tone = InfoPanelTone.WARNING,
                    )
                }

                CertQPrimaryButton(
                    text = "Review Draft",
                    onClick = {
                        val result = viewModel.validateDraft(
                            patientId = data.patient?.id,
                            doctorId = data.doctor?.id,
                            instituteId = data.institute?.id,
                            payload = currentPayload,
                        )
                        validationErrors = result
                        if (result.isValid) {
                            viewModel.saveImmediately(
                                draftId = draftId,
                                payload = currentPayload,
                                markReadyForReview = true,
                            ) { saveRes ->
                                if (saveRes.isSuccess) {
                                    onOpenReview(draftId)
                                }
                            }
                        } else {
                            viewModel.saveImmediately(
                                draftId = draftId,
                                payload = currentPayload,
                                markReadyForReview = false,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MedicalLeaveFormFields(
    payload: MedicalLeavePayload,
    errors: CertificateValidationResult,
    onChange: (MedicalLeavePayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Clinical & Leave Details", style = MaterialTheme.typography.titleLarge)
        CertQEnumDropdown(
            label = "Certification Basis *",
            selectedLabel = payload.basis.label,
            options = MedicalLeaveBasis.entries.map { it to it.label },
            onSelect = { onChange(payload.copy(basis = it)) },
        )
        if (payload.basis == MedicalLeaveBasis.UNDER_TREATMENT_SINCE) {
            CertQDateField(
                value = payload.treatmentStartDate,
                label = "Under Medical Care Since *",
                errorMessage = errors.errorFor("treatmentStartDate"),
                onDateSelected = { onChange(payload.copy(treatmentStartDate = it)) },
            )
        }
        CertQDateField(
            value = payload.examinationDate,
            label = "Clinical Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQFormTextField(
            value = payload.clinicalFindings,
            onValueChange = { onChange(payload.copy(clinicalFindings = it)) },
            label = if (payload.includeDiagnosis) "Clinical Findings / Medical Reason *" else "Clinical Findings / Medical Reason (Optional when disclosure is off)",
            errorMessage = errors.errorFor("clinicalFindings"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQDateField(
            value = payload.restStartDate,
            label = "Recommended Rest Start Date *",
            errorMessage = errors.errorFor("restStartDate"),
            onDateSelected = { onChange(payload.copy(restStartDate = it)) },
        )
        CertQDateField(
            value = payload.restEndDate,
            label = "Recommended Rest End Date *",
            errorMessage = errors.errorFor("restEndDate"),
            onDateSelected = { onChange(payload.copy(restEndDate = it)) },
        )
        val days = payload.calculatedRestDays()
        if (days != null) {
            CertQInfoPanel(
                title = "Calculated Rest Duration: ${NumberToWordsFormatter.formatDays(days)}",
                body = "Calculated automatically from the selected rest start and end dates, both days inclusive.",
                tone = if (days > 30L) InfoPanelTone.WARNING else InfoPanelTone.INFO,
            )
        }
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun MedicalFitnessFormFields(
    payload: MedicalFitnessPayload,
    errors: CertificateValidationResult,
    onChange: (MedicalFitnessPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Fitness Assessment", style = MaterialTheme.typography.titleLarge)
        CertQDateField(
            value = payload.examinationDate,
            label = "Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQFormTextField(
            value = payload.examinationPurpose,
            onValueChange = { onChange(payload.copy(examinationPurpose = it)) },
            label = "Examination Purpose *",
            errorMessage = errors.errorFor("examinationPurpose"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.fitnessAssessment,
            onValueChange = { onChange(payload.copy(fitnessAssessment = it)) },
            label = "Clinical Fitness Assessment *",
            errorMessage = errors.errorFor("fitnessAssessment"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        FitnessDecisionDropdown(
            selected = payload.fitnessDecision,
            errorMessage = errors.errorFor("fitnessDecision"),
            onSelect = { onChange(payload.copy(fitnessDecision = it)) },
        )
        CertQFormTextField(
            value = payload.recoveredFrom,
            onValueChange = { onChange(payload.copy(recoveredFrom = it)) },
            label = "Recovered From (Optional)",
            errorMessage = errors.errorFor("recoveredFrom"),
            imeAction = ImeAction.Next,
        )
        CertQDateField(
            value = payload.reviewDate,
            label = "Re-evaluation / Review Date (Optional)",
            errorMessage = errors.errorFor("reviewDate"),
            onDateSelected = { onChange(payload.copy(reviewDate = it)) },
        )
        CertQDateField(
            value = payload.validUntil,
            label = "Valid Until Date (Optional)",
            errorMessage = errors.errorFor("validUntil"),
            onDateSelected = { onChange(payload.copy(validUntil = it)) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
        ) {
            Checkbox(
                checked = payload.noInfectiousSigns,
                onCheckedChange = { onChange(payload.copy(noInfectiousSigns = it)) },
            )
            Text(
                text = "No clinical signs of infectious disease observed",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        CertQFormTextField(
            value = payload.remarksOrRestrictions,
            onValueChange = { onChange(payload.copy(remarksOrRestrictions = it)) },
            label = if (payload.fitnessDecision == FitnessDecision.FIT_WITH_RESTRICTIONS) {
                "Restrictions / Explanation *"
            } else {
                "Remarks or Restrictions (Optional)"
            },
            errorMessage = errors.errorFor("remarksOrRestrictions"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun JobJoiningFormFields(
    payload: JobJoiningFitnessPayload,
    errors: CertificateValidationResult,
    onChange: (JobJoiningFitnessPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Employment Fitness Details", style = MaterialTheme.typography.titleLarge)
        CertQDateField(
            value = payload.examinationDate,
            label = "Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQFormTextField(
            value = payload.employerName,
            onValueChange = { onChange(payload.copy(employerName = it)) },
            label = "Employer / Organisation Name *",
            errorMessage = errors.errorFor("employerName"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.designation,
            onValueChange = { onChange(payload.copy(designation = it)) },
            label = "Designation / Job Role *",
            errorMessage = errors.errorFor("designation"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.jobNature,
            onValueChange = { onChange(payload.copy(jobNature = it)) },
            label = "Nature of Duty (Optional, e.g., Sedentary, Fieldwork)",
            errorMessage = errors.errorFor("jobNature"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.basicExamination,
            onValueChange = { onChange(payload.copy(basicExamination = it)) },
            label = "Basic Examination Summary (Optional)",
            errorMessage = errors.errorFor("basicExamination"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.fitnessAssessment,
            onValueChange = { onChange(payload.copy(fitnessAssessment = it)) },
            label = "Occupational Fitness Assessment *",
            errorMessage = errors.errorFor("fitnessAssessment"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        FitnessDecisionDropdown(
            selected = payload.fitnessDecision,
            errorMessage = errors.errorFor("fitnessDecision"),
            onSelect = { onChange(payload.copy(fitnessDecision = it)) },
        )
        CertQFormTextField(
            value = payload.doctorOpinion,
            onValueChange = { onChange(payload.copy(doctorOpinion = it)) },
            label = "Doctor's Clinical Opinion (Optional)",
            errorMessage = errors.errorFor("doctorOpinion"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.remarksOrRestrictions,
            onValueChange = { onChange(payload.copy(remarksOrRestrictions = it)) },
            label = if (payload.fitnessDecision == FitnessDecision.FIT_WITH_RESTRICTIONS) {
                "Restrictions / Explanation *"
            } else {
                "Restrictions or Remarks (Optional)"
            },
            errorMessage = errors.errorFor("remarksOrRestrictions"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeaveExtensionFormFields(
    payload: MedicalLeaveExtensionPayload,
    issuedCandidates: List<CertificateEntity>,
    errors: CertificateValidationResult,
    onChange: (MedicalLeaveExtensionPayload) -> Unit,
) {
    var certMenuExpanded by remember { mutableStateOf(false) }
    var unresolvedParentError by remember { mutableStateOf<String?>(null) }
    val eligibleParents = remember(issuedCandidates) {
        issuedCandidates.filter { cert ->
            val t = parseCertificateType(cert.certificateType)
            cert.status == "ISSUED" &&
                (t == CertificateType.MEDICAL_LEAVE || t == CertificateType.MEDICAL_LEAVE_EXTENSION)
        }
    }
    val isLinkedToIssued = payload.originalCertificateId != null && payload.originalCertificateId > 0L

    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Original Certificate & Extension", style = MaterialTheme.typography.titleLarge)
        if (eligibleParents.isNotEmpty()) {
            ExposedDropdownMenuBox(
                expanded = certMenuExpanded,
                onExpandedChange = { certMenuExpanded = !certMenuExpanded },
            ) {
                OutlinedTextField(
                    value = eligibleParents.firstOrNull { it.id == payload.originalCertificateId }
                        ?.certificateNumber ?: "Select issued Medical Leave / Extension",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Link Issued Parent Certificate") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = certMenuExpanded) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = certMenuExpanded,
                    onDismissRequest = { certMenuExpanded = false },
                ) {
                    eligibleParents.forEach { cert ->
                        DropdownMenuItem(
                            text = { Text(cert.certificateNumber ?: "Certificate #${cert.id}") },
                            onClick = {
                                val candidatesMap = eligibleParents.associateBy { it.id }
                                when (val resolution = resolveExtensionParentResult(cert.id, candidatesMap)) {
                                    is ExtensionParentResolutionResult.Resolved -> {
                                        unresolvedParentError = null
                                        val info = resolution.info
                                        val suggestedStart = info.suggestedNextDayStart
                                        val parentChanged = payload.originalCertificateId != cert.id
                                        val nextStart = if (suggestedStart != null && (parentChanged || !payload.extensionStartEditedByDoctor || payload.extendedLeaveStartDate.isBlank())) {
                                            suggestedStart
                                        } else {
                                            payload.extendedLeaveStartDate
                                        }
                                        onChange(
                                            payload.copy(
                                                originalCertificateId = info.parentId,
                                                originalCertificateReference = info.parentCertificateNumber,
                                                originalRootCertificateId = info.rootCertificateId,
                                                originalRootCertificateReference = info.rootCertificateNumber,
                                                originalLeaveStartDate = info.rootStartDate,
                                                originalLeaveEndDate = info.rootEndDate,
                                                parentLeaveStartDate = info.parentStartDate,
                                                parentLeaveEndDate = info.parentEndDate,
                                                extendedLeaveStartDate = nextStart,
                                                extensionStartEditedByDoctor = if (parentChanged) false else payload.extensionStartEditedByDoctor,
                                                gapOrOverlapAcknowledged = false,
                                                acknowledgedParentCertificateId = null,
                                                acknowledgedParentReference = "",
                                                acknowledgedRootCertificateId = null,
                                                acknowledgedRootReference = "",
                                                acknowledgedParentLeaveEndDate = "",
                                                acknowledgedExtendedStartDate = "",
                                                acknowledgedExtendedEndDate = "",
                                            ),
                                        )
                                    }
                                    is ExtensionParentResolutionResult.Unresolved -> {
                                        unresolvedParentError = resolution.reason
                                    }
                                }
                                certMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }
        unresolvedParentError?.let { errMsg ->
            CertQInfoPanel(
                title = "Parent Chain Unresolved",
                body = errMsg,
                tone = InfoPanelTone.WARNING,
            )
        }
        if (isLinkedToIssued) {
            val panelBody = buildString {
                append("Original leave period: ${payload.originalLeaveStartDate} to ${payload.originalLeaveEndDate}")
                if (payload.originalRootCertificateReference.isNotBlank() &&
                    payload.originalRootCertificateReference != payload.originalCertificateReference
                ) {
                    append(" (${payload.originalRootCertificateReference})")
                }
                if (payload.parentLeaveStartDate.isNotBlank() && payload.parentLeaveEndDate.isNotBlank() &&
                    (payload.parentLeaveStartDate != payload.originalLeaveStartDate || payload.parentLeaveEndDate != payload.originalLeaveEndDate)
                ) {
                    append("\nImmediate parent period: ${payload.parentLeaveStartDate} to ${payload.parentLeaveEndDate}")
                }
                append("\nLocked from immutable issued records.")
            }
            CertQInfoPanel(
                title = "Linked Parent: ${payload.originalCertificateReference}",
                body = panelBody,
                tone = InfoPanelTone.INFO,
            )
            CertQGhostButton(
                text = "Unlink & Enter External Certificate Reference",
                onClick = {
                    onChange(
                        payload.copy(
                            originalCertificateId = null,
                            originalRootCertificateId = null,
                            originalRootCertificateReference = "",
                            parentLeaveStartDate = "",
                            parentLeaveEndDate = "",
                            gapOrOverlapAcknowledged = false,
                            acknowledgedParentCertificateId = null,
                            acknowledgedParentReference = "",
                            acknowledgedRootCertificateId = null,
                        ),
                    )
                },
            )
        } else {
            CertQFormTextField(
                value = payload.originalCertificateReference,
                onValueChange = { onChange(payload.copy(originalCertificateReference = it)) },
                label = "Original Certificate Reference *",
                errorMessage = errors.errorFor("originalCertificateReference"),
                imeAction = ImeAction.Next,
            )
            CertQDateField(
                value = payload.originalLeaveStartDate,
                label = "Original Leave Start Date *",
                errorMessage = errors.errorFor("originalLeaveStartDate"),
                onDateSelected = { onChange(payload.copy(originalLeaveStartDate = it)) },
            )
            CertQDateField(
                value = payload.originalLeaveEndDate,
                label = "Original Leave End Date *",
                errorMessage = errors.errorFor("originalLeaveEndDate"),
                onDateSelected = {
                    val suggested = suggestNextDayIso(it)
                    val nextStart = if (suggested != null && !payload.extensionStartEditedByDoctor) suggested else payload.extendedLeaveStartDate
                    onChange(
                        payload.copy(
                            originalLeaveEndDate = it,
                            extendedLeaveStartDate = nextStart,
                            gapOrOverlapAcknowledged = false,
                        ),
                    )
                },
            )
        }
        CertQDateField(
            value = payload.extensionExaminationDate,
            label = "Extension Examination Date *",
            errorMessage = errors.errorFor("extensionExaminationDate"),
            onDateSelected = { onChange(payload.copy(extensionExaminationDate = it)) },
        )
        CertQDateField(
            value = payload.extendedLeaveStartDate,
            label = "Extended Leave Start Date *",
            errorMessage = errors.errorFor("extendedLeaveStartDate"),
            onDateSelected = {
                onChange(
                    payload.copy(
                        extendedLeaveStartDate = it,
                        extensionStartEditedByDoctor = true,
                        gapOrOverlapAcknowledged = false,
                    ),
                )
            },
        )
        val effectiveParentEnd = payload.effectiveParentLeaveEndDate()
        val suggestedNextDay = suggestNextDayIso(effectiveParentEnd)
        if (suggestedNextDay != null && payload.extendedLeaveStartDate != suggestedNextDay) {
            CertQGhostButton(
                text = "Use suggested next-day start ($suggestedNextDay)",
                onClick = {
                    onChange(
                        payload.copy(
                            extendedLeaveStartDate = suggestedNextDay,
                            extensionStartEditedByDoctor = false,
                            gapOrOverlapAcknowledged = false,
                        ),
                    )
                },
            )
        }
        CertQDateField(
            value = payload.extendedLeaveEndDate,
            label = "Extended Leave End Date *",
            errorMessage = errors.errorFor("extendedLeaveEndDate"),
            onDateSelected = {
                onChange(
                    payload.copy(
                        extendedLeaveEndDate = it,
                        gapOrOverlapAcknowledged = false,
                    ),
                )
            },
        )
        val timingStatus = CertificateValidator.analyzeExtensionTiming(
            effectiveParentEnd,
            payload.extendedLeaveStartDate,
        )
        if (timingStatus == ExtensionTimingStatus.GAP || timingStatus == ExtensionTimingStatus.OVERLAP) {
            val timingMsg = if (timingStatus == ExtensionTimingStatus.GAP) {
                "Gap detected between previous leave end ($effectiveParentEnd) and extension start (${payload.extendedLeaveStartDate})."
            } else {
                "Overlap detected with previous leave period ending $effectiveParentEnd."
            }
            CertQInfoPanel(
                title = if (timingStatus == ExtensionTimingStatus.GAP) "Leave Gap Notice" else "Leave Overlap Notice",
                body = "$timingMsg Please confirm you intend to issue with these dates.",
                tone = InfoPanelTone.WARNING,
            )
            val ackChecked = payload.isGapOrOverlapAcknowledgedForCurrentDates()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val nextAck = !ackChecked
                        onChange(
                            payload.copy(
                                gapOrOverlapAcknowledged = nextAck,
                                acknowledgedParentCertificateId = if (nextAck) payload.originalCertificateId else null,
                                acknowledgedParentReference = if (nextAck) payload.originalCertificateReference.trim() else "",
                                acknowledgedRootCertificateId = if (nextAck) payload.originalRootCertificateId else null,
                                acknowledgedRootReference = if (nextAck) payload.originalRootCertificateReference.trim() else "",
                                acknowledgedParentLeaveEndDate = if (nextAck) effectiveParentEnd else "",
                                acknowledgedExtendedStartDate = if (nextAck) payload.extendedLeaveStartDate.trim() else "",
                                acknowledgedExtendedEndDate = if (nextAck) payload.extendedLeaveEndDate.trim() else "",
                            ),
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
            ) {
                Checkbox(
                    checked = ackChecked,
                    onCheckedChange = { nextAck ->
                        onChange(
                            payload.copy(
                                gapOrOverlapAcknowledged = nextAck,
                                acknowledgedParentCertificateId = if (nextAck) payload.originalCertificateId else null,
                                acknowledgedParentReference = if (nextAck) payload.originalCertificateReference.trim() else "",
                                acknowledgedRootCertificateId = if (nextAck) payload.originalRootCertificateId else null,
                                acknowledgedRootReference = if (nextAck) payload.originalRootCertificateReference.trim() else "",
                                acknowledgedParentLeaveEndDate = if (nextAck) effectiveParentEnd else "",
                                acknowledgedExtendedStartDate = if (nextAck) payload.extendedLeaveStartDate.trim() else "",
                                acknowledgedExtendedEndDate = if (nextAck) payload.extendedLeaveEndDate.trim() else "",
                            ),
                        )
                    },
                )
                Text(
                    text = "I acknowledge this ${if (timingStatus == ExtensionTimingStatus.GAP) "gap" else "overlap"} and confirm the extension dates.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            errors.errorFor("gapOrOverlapAcknowledged")?.let { ackErr ->
                Text(
                    text = ackErr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        val extDays = payload.calculatedExtendedDays()
        if (extDays != null) {
            CertQInfoPanel(
                title = "Calculated Extension Duration: ${NumberToWordsFormatter.formatDays(extDays)}",
                body = "Calculated automatically from extended leave dates, both days inclusive.",
                tone = if (extDays > 30L) InfoPanelTone.WARNING else InfoPanelTone.INFO,
            )
        }
        CertQFormTextField(
            value = payload.extensionReason,
            onValueChange = { onChange(payload.copy(extensionReason = it)) },
            label = "Reason for Extension *",
            errorMessage = errors.errorFor("extensionReason"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun GeneralMedicalFormFields(
    payload: GeneralMedicalPayload,
    errors: CertificateValidationResult,
    onChange: (GeneralMedicalPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("General Medical Details", style = MaterialTheme.typography.titleLarge)
        CertQDateField(
            value = payload.examinationDate,
            label = "Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQFormTextField(
            value = payload.certificatePurpose,
            onValueChange = { onChange(payload.copy(certificatePurpose = it)) },
            label = "Certificate Purpose *",
            errorMessage = errors.errorFor("certificatePurpose"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.clinicalFindings,
            onValueChange = { onChange(payload.copy(clinicalFindings = it)) },
            label = "Relevant Findings / Medical Information *",
            errorMessage = errors.errorFor("clinicalFindings"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.doctorRemarks,
            onValueChange = { onChange(payload.copy(doctorRemarks = it)) },
            label = "Doctor's Remarks (Optional)",
            errorMessage = errors.errorFor("doctorRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.additionalInfo,
            onValueChange = { onChange(payload.copy(additionalInfo = it)) },
            label = "Additional Information (Optional)",
            errorMessage = errors.errorFor("additionalInfo"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun HospitalAdmissionFormFields(
    payload: HospitalAdmissionPayload,
    instituteName: String,
    errors: CertificateValidationResult,
    onChange: (HospitalAdmissionPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Hospital Admission Details", style = MaterialTheme.typography.titleLarge)
        if (instituteName.isNotBlank()) {
            CertQInfoPanel(
                title = "Admitting Hospital / Institute",
                body = instituteName,
                tone = InfoPanelTone.INFO,
            )
        }
        CertQDateField(
            value = payload.admissionDate,
            label = "Admission Date *",
            errorMessage = errors.errorFor("admissionDate"),
            onDateSelected = { onChange(payload.copy(admissionDate = it)) },
        )
        CertQFormTextField(
            value = payload.admissionTime,
            onValueChange = { onChange(payload.copy(admissionTime = it)) },
            label = "Admission Time (Optional, HH:mm)",
            errorMessage = errors.errorFor("admissionTime"),
            imeAction = ImeAction.Next,
        )
        CertQEnumDropdown(
            label = "Admission Status *",
            selectedLabel = payload.admissionStatus.label,
            options = HospitalAdmissionStatus.entries.map { it to it.label },
            onSelect = { onChange(payload.copy(admissionStatus = it)) },
        )
        CertQFormTextField(
            value = payload.admissionNumber,
            onValueChange = { onChange(payload.copy(admissionNumber = it)) },
            label = "IP / Admission Number (Optional)",
            errorMessage = errors.errorFor("admissionNumber"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.wardOrDepartment,
            onValueChange = { onChange(payload.copy(wardOrDepartment = it)) },
            label = "Ward / Unit (Optional)",
            errorMessage = errors.errorFor("wardOrDepartment"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.admissionPurpose,
            onValueChange = { onChange(payload.copy(admissionPurpose = it)) },
            label = "Admission Purpose / Reason *",
            errorMessage = errors.errorFor("admissionPurpose"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.hospitalDetails,
            onValueChange = { onChange(payload.copy(hospitalDetails = it)) },
            label = "Relevant Hospital Details (Ward / Unit) (Optional)",
            errorMessage = errors.errorFor("hospitalDetails"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQDateField(
            value = payload.dischargeDate,
            label = if (payload.admissionStatus == HospitalAdmissionStatus.DISCHARGED) "Discharge Date *" else "Discharge Date (Optional)",
            errorMessage = errors.errorFor("dischargeDate"),
            onDateSelected = { onChange(payload.copy(dischargeDate = it)) },
        )
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedicalAttendanceFormFields(
    payload: MedicalAttendancePayload,
    errors: CertificateValidationResult,
    onChange: (MedicalAttendancePayload) -> Unit,
) {
    var pendingVisitDate by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Attendance Details", style = MaterialTheme.typography.titleLarge)
        CertQDateField(
            value = payload.attendanceStartDate,
            label = "Attendance Date (or Start Date) *",
            errorMessage = errors.errorFor("attendanceStartDate") ?: errors.errorFor("visitDates"),
            onDateSelected = { selected ->
                val updatedVisits = if (payload.visitDates.isEmpty()) {
                    listOf(selected)
                } else {
                    payload.visitDates
                }
                onChange(payload.copy(attendanceStartDate = selected, visitDates = updatedVisits))
            },
        )
        CertQDateField(
            value = payload.attendanceEndDate,
            label = "Attendance End Date (Optional for single day)",
            errorMessage = errors.errorFor("attendanceEndDate"),
            onDateSelected = { onChange(payload.copy(attendanceEndDate = it)) },
        )
        CertQDateField(
            value = pendingVisitDate,
            label = "Add Discrete Visit Date (Optional, for non-consecutive visits)",
            errorMessage = null,
            onDateSelected = { selected ->
                pendingVisitDate = ""
                val existing = payload.effectiveVisitDates()
                if (!existing.contains(selected)) {
                    onChange(payload.copy(visitDates = existing + selected))
                }
            },
        )
        val visits = payload.effectiveVisitDates()
        if (visits.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
            ) {
                visits.forEach { d ->
                    FilterChip(
                        selected = true,
                        onClick = {
                            val remaining = visits.filterNot { it == d }
                            onChange(
                                payload.copy(
                                    visitDates = remaining,
                                    attendanceStartDate = remaining.firstOrNull().orEmpty(),
                                ),
                            )
                        },
                        label = { Text("$d ×") },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CertQFormTextField(
                    value = payload.attendanceTimeFrom,
                    onValueChange = { onChange(payload.copy(attendanceTimeFrom = it)) },
                    label = "Time From (HH:mm)",
                    errorMessage = errors.errorFor("attendanceTimeFrom"),
                    imeAction = ImeAction.Next,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                CertQFormTextField(
                    value = payload.attendanceTimeTo,
                    onValueChange = { onChange(payload.copy(attendanceTimeTo = it)) },
                    label = "Time To (HH:mm)",
                    errorMessage = errors.errorFor("attendanceTimeTo"),
                    imeAction = ImeAction.Next,
                )
            }
        }
        val days = payload.calculatedAttendanceDays()
        if (days != null) {
            CertQInfoPanel(
                title = "Recorded Attendance: ${NumberToWordsFormatter.formatDays(days)}",
                body = "Calculated from attendance date(s).",
                tone = InfoPanelTone.INFO,
            )
        }
        CertQFormTextField(
            value = payload.attendancePurpose,
            onValueChange = { onChange(payload.copy(attendancePurpose = it)) },
            label = "Examination / Attendance Purpose *",
            errorMessage = errors.errorFor("attendancePurpose"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.attendanceDetails,
            onValueChange = { onChange(payload.copy(attendanceDetails = it)) },
            label = "Attendance Details (Optional)",
            errorMessage = errors.errorFor("attendanceDetails"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun TravelFitnessFormFields(
    payload: TravelFitnessPayload,
    errors: CertificateValidationResult,
    onChange: (TravelFitnessPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("Travel Fitness Details", style = MaterialTheme.typography.titleLarge)
        CertQDateField(
            value = payload.examinationDate,
            label = "Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQDateField(
            value = payload.travelStartDate,
            label = "Intended Travel Date (or Start Date) *",
            errorMessage = errors.errorFor("travelStartDate"),
            onDateSelected = { onChange(payload.copy(travelStartDate = it)) },
        )
        CertQDateField(
            value = payload.travelEndDate,
            label = "Travel End Date (Optional)",
            errorMessage = errors.errorFor("travelEndDate"),
            onDateSelected = { onChange(payload.copy(travelEndDate = it)) },
        )
        CertQFormTextField(
            value = payload.travelMode,
            onValueChange = { onChange(payload.copy(travelMode = it)) },
            label = "Mode of Travel (e.g., Air, Rail, Road) (Optional)",
            errorMessage = errors.errorFor("travelMode"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.travelFrom,
            onValueChange = { onChange(payload.copy(travelFrom = it)) },
            label = "Travel Origin (Optional)",
            errorMessage = errors.errorFor("travelFrom"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.travelTo,
            onValueChange = { onChange(payload.copy(travelTo = it)) },
            label = "Travel Destination (Optional)",
            errorMessage = errors.errorFor("travelTo"),
            imeAction = ImeAction.Next,
        )
        CertQEnumDropdown(
            label = "Travel Fitness Decision *",
            selectedLabel = payload.travelDecision.label,
            options = TravelDecision.entries.map { it to it.label },
            onSelect = { onChange(payload.copy(travelDecision = it)) },
        )
        CertQFormTextField(
            value = payload.gestationWeeks,
            onValueChange = { onChange(payload.copy(gestationWeeks = it)) },
            label = "Gestation Weeks (Optional, if applicable)",
            errorMessage = errors.errorFor("gestationWeeks"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.specialAssistance,
            onValueChange = { onChange(payload.copy(specialAssistance = it)) },
            label = "Special Assistance (Optional, e.g., Wheelchair)",
            errorMessage = errors.errorFor("specialAssistance"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.fitnessAssessment,
            onValueChange = { onChange(payload.copy(fitnessAssessment = it)) },
            label = "Travel Fitness Assessment *",
            errorMessage = errors.errorFor("fitnessAssessment"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.travelRestrictions,
            onValueChange = { onChange(payload.copy(travelRestrictions = it)) },
            label = if (payload.travelDecision == TravelDecision.FIT_WITH_PRECAUTIONS) {
                "Travel Precautions *"
            } else {
                "Relevant Travel Restrictions (Optional)"
            },
            errorMessage = errors.errorFor("travelRestrictions"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun SchoolCollegeFormFields(
    payload: SchoolCollegeMedicalPayload,
    errors: CertificateValidationResult,
    onChange: (SchoolCollegeMedicalPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Text("School / College Certificate Details", style = MaterialTheme.typography.titleLarge)
        CertQFormTextField(
            value = payload.institutionName,
            onValueChange = { onChange(payload.copy(institutionName = it)) },
            label = "School / College Name *",
            errorMessage = errors.errorFor("institutionName"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.classOrCourse,
            onValueChange = { onChange(payload.copy(classOrCourse = it)) },
            label = "Class / Course (Optional)",
            errorMessage = errors.errorFor("classOrCourse"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.rollOrAdmissionNo,
            onValueChange = { onChange(payload.copy(rollOrAdmissionNo = it)) },
            label = "Roll / Admission Number (Optional)",
            errorMessage = errors.errorFor("rollOrAdmissionNo"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.guardianName,
            onValueChange = { onChange(payload.copy(guardianName = it)) },
            label = "Parent / Guardian Name (Optional)",
            errorMessage = errors.errorFor("guardianName"),
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.guardianRelation,
            onValueChange = { onChange(payload.copy(guardianRelation = it)) },
            label = "Guardian Relationship (Optional, e.g., Father, Mother)",
            errorMessage = errors.errorFor("guardianRelation"),
            imeAction = ImeAction.Next,
        )
        CertQEnumDropdown(
            label = "Certificate Purpose *",
            selectedLabel = payload.schoolPurpose.label,
            options = SchoolMedicalPurpose.entries.map { it to it.label },
            onSelect = { onChange(payload.copy(schoolPurpose = it)) },
        )
        if (payload.schoolPurpose == SchoolMedicalPurpose.EXAM_EXEMPTION) {
            CertQFormTextField(
                value = payload.affectedExamDates,
                onValueChange = { onChange(payload.copy(affectedExamDates = it)) },
                label = "Affected Exam Date(s) / Subject(s)",
                errorMessage = errors.errorFor("affectedExamDates"),
                imeAction = ImeAction.Next,
            )
        }
        CertQDateField(
            value = payload.examinationDate,
            label = "Examination Date *",
            errorMessage = errors.errorFor("examinationDate"),
            onDateSelected = { onChange(payload.copy(examinationDate = it)) },
        )
        CertQDateField(
            value = payload.absenceStartDate,
            label = "Absence / Leave Start Date (Optional)",
            errorMessage = errors.errorFor("absenceStartDate"),
            onDateSelected = { onChange(payload.copy(absenceStartDate = it)) },
        )
        CertQDateField(
            value = payload.absenceEndDate,
            label = "Absence / Leave End Date (Optional)",
            errorMessage = errors.errorFor("absenceEndDate"),
            onDateSelected = { onChange(payload.copy(absenceEndDate = it)) },
        )
        val days = payload.calculatedAbsenceDays()
        if (days != null) {
            CertQInfoPanel(
                title = "Calculated Absence Duration: ${NumberToWordsFormatter.formatDays(days)}",
                body = "Calculated automatically from absence dates, both days inclusive.",
                tone = InfoPanelTone.INFO,
            )
        }
        CertQFormTextField(
            value = payload.medicalAssessment,
            onValueChange = { onChange(payload.copy(medicalAssessment = it)) },
            label = if (payload.includeDiagnosis) "Medical Assessment *" else "Medical Assessment (Optional when disclosure is off)",
            errorMessage = errors.errorFor("medicalAssessment"),
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Next,
        )
        CertQFormTextField(
            value = payload.additionalRemarks,
            onValueChange = { onChange(payload.copy(additionalRemarks = it)) },
            label = "Additional Remarks (Optional)",
            errorMessage = errors.errorFor("additionalRemarks"),
            singleLine = false,
            minLines = 2,
            imeAction = ImeAction.Done,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CertificatePresentationAndPrivacySection(
    payload: CertificatePayload,
    errors: CertificateValidationResult,
    onChange: (CertificatePayload) -> Unit,
) {
    fun updateCommon(
        includeDiagnosis: Boolean = payload.includeDiagnosis,
        addressee: String = payload.addressee,
        pronounChoice: PronounChoice = payload.pronounChoice,
    ): CertificatePayload = when (payload) {
        is MedicalLeavePayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is MedicalFitnessPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is JobJoiningFitnessPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is MedicalLeaveExtensionPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is GeneralMedicalPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is HospitalAdmissionPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is MedicalAttendancePayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is TravelFitnessPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
        is SchoolCollegeMedicalPayload -> payload.copy(includeDiagnosis = includeDiagnosis, addressee = addressee, pronounChoice = pronounChoice)
    }

    CertQCard {
        Text("Privacy & Presentation", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = CertQSpacing.small)) {
                Text(
                    text = "Disclose Diagnosis / Clinical Findings",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = if (payload.includeDiagnosis) {
                        "Clinical findings will appear in the issued wording."
                    } else {
                        "Off by default for patient privacy; neutral medical wording will be used."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQTheme.colors.mutedText,
                )
            }
            Switch(
                checked = payload.includeDiagnosis,
                onCheckedChange = { onChange(updateCommon(includeDiagnosis = it)) },
            )
        }
        CertQEnumDropdown(
            label = "Pronoun Style",
            selectedLabel = payload.pronounChoice.label,
            options = PronounChoice.entries.map { it to it.label },
            onSelect = { onChange(updateCommon(pronounChoice = it)) },
        )
        CertQFormTextField(
            value = payload.addressee,
            onValueChange = { onChange(updateCommon(addressee = it)) },
            label = "Recipient / Addressee (Optional, e.g., The Principal)",
            errorMessage = errors.errorFor("addressee"),
            imeAction = ImeAction.Done,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CertQEnumDropdown(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    errorMessage: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                isError = errorMessage != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { (item, itemLabel) ->
                    DropdownMenuItem(
                        text = { Text(itemLabel) },
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    )
                }
            }
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FitnessDecisionDropdown(
    selected: FitnessDecision,
    errorMessage: String?,
    onSelect: (FitnessDecision) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Fitness Decision *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { msg -> { Text(msg) } },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            FitnessDecision.entries.filter { it != FitnessDecision.UNSELECTED }.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CertQDateField(
    value: String,
    label: String,
    errorMessage: String?,
    onDateSelected: (String) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val parsed = runCatching { LocalDate.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    val displayValue = parsed?.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)) ?: ""

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Tap to select date") },
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Select date")
                }
            },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { msg -> { Text(msg) } },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true },
        )
    }

    if (showPicker) {
        val initialMillis = parsed?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        }
                        showPicker = false
                    },
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CertificateDraftReviewScreen(
    draftId: Long,
    viewModel: CertificateDraftViewModel,
    onBack: () -> Unit,
    onEditDraft: (Long) -> Unit,
    onOpenDraftList: () -> Unit,
    onIssued: (Long) -> Unit,
) {
    val details by viewModel.observeDraftDetails(draftId).collectAsStateWithLifecycle(initialValue = null)
    val isIssuing by viewModel.isIssuing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var numberingPreview by remember { mutableStateOf("CERTQ-...") }
    var selectedPaperSize by rememberSaveable(draftId) { mutableStateOf(PdfPaperSize.A4) }
    var placeText by rememberSaveable(draftId) { mutableStateOf("") }
    var wordingText by rememberSaveable(draftId) { mutableStateOf("") }
    var wordingInitialized by rememberSaveable(draftId) { mutableStateOf(false) }
    var doctorConfirmed by rememberSaveable(draftId) { mutableStateOf(false) }
    var showIssueConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DraftUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val data = details
    LaunchedEffect(data?.entity?.id, data?.payload) {
        if (data != null) {
            data.institute?.id?.let { instId ->
                numberingPreview = viewModel.getNumberingPreview(instId)
            }
            if (!wordingInitialized && data.patient != null && data.institute != null && data.doctor != null) {
                val res = CertificateWordingRenderer.renderResult(
                    payload = data.payload,
                    patient = PatientSnapshot.fromEntity(data.patient),
                    institute = InstituteSnapshot.fromEntity(data.institute),
                    doctor = DoctorSnapshot.fromEntity(data.doctor),
                )
                wordingText = res.fullWording
                wordingInitialized = true
            }
        }
    }

    if (showIssueConfirmDialog && data != null) {
        AlertDialog(
            onDismissRequest = { showIssueConfirmDialog = false },
            title = { Text("Issue Certificate Permanently?") },
            text = {
                Text(
                    "Issuing allocates a permanent certificate number, captures immutable identity snapshots, and generates the final ${selectedPaperSize.id} PDF. Issued certificates cannot be edited.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showIssueConfirmDialog = false
                        viewModel.issueDraft(
                            draftId = draftId,
                            paperSize = selectedPaperSize,
                            place = placeText,
                            customWording = wordingText,
                            doctorConfirmed = doctorConfirmed,
                            onIssued = onIssued,
                        )
                    },
                ) {
                    Text("Confirm & Issue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIssueConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review & Issue", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CertQEmptyState(
                    title = "Draft Not Found",
                    body = "This certificate draft is unavailable.",
                    icon = Icons.Rounded.Description,
                )
            }
            return@Scaffold
        }

        val sigMode = SignatureMode.entries.firstOrNull { it.name == data.doctor?.signatureMode }
            ?: SignatureMode.MANUAL_PRINT_AND_SIGN

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = innerPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = innerPadding.calculateBottomPadding() + CertQSpacing.extraLarge,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
        ) {
            item {
                CertQInfoPanel(
                    title = "Draft — Not Issued",
                    body = "Number Preview: $numberingPreview (Preview only — not an allocated number. Official number and PDF are created only when you confirm issuance.)",
                    tone = InfoPanelTone.WARNING,
                )
            }

            item {
                CertQCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Identity & Context", style = MaterialTheme.typography.titleMedium)
                        CertQStatusBadge(
                            label = data.draftStatus.label,
                            tone = if (data.validation.isValid) StatusBadgeTone.ENABLED else StatusBadgeTone.UNAVAILABLE,
                        )
                    }
                    ContextRow("Certificate Type", data.certificateType.displayName)
                    ContextRow(
                        "Patient",
                        data.patient?.let {
                            "${it.title} ${it.fullName} (${PatientDobAgeHelper.formatDisplay(it.dobOrAge)}) · ${it.primaryContact}"
                        } ?: "Patient #${data.entity.patientId}",
                    )
                    if (data.patient != null) {
                        ContextRow(
                            "Identification Marks",
                            "(1) ${data.patient.identificationMark1}\n(2) ${data.patient.identificationMark2}",
                        )
                    }
                    ContextRow(
                        "Institute",
                        data.institute?.let { "${it.name}\n${it.address}" }
                            ?: "Institute #${data.entity.instituteId}",
                    )
                    if (data.department != null) {
                        ContextRow("Department", data.department.name)
                    }
                    ContextRow(
                        "Doctor",
                        data.doctor?.let {
                            "${it.fullName} (${it.qualification})\n${it.medicalCouncil} · Reg: ${it.registrationNumber}"
                        } ?: "Doctor #${data.entity.doctorId}",
                    )
                    ContextRow("Signature Mode", sigMode.label)
                    ContextRow(
                        "Validation Status",
                        if (data.validation.isValid) {
                            "All required fields valid"
                        } else {
                            "Incomplete (${data.validation.fieldErrors.size} field issue(s))"
                        },
                    )
                }
            }

            item {
                CertQCard {
                    Text("Entered Certificate Information", style = MaterialTheme.typography.titleMedium)
                    ContextRow(
                        "Diagnosis Disclosure",
                        if (data.payload.includeDiagnosis) "Included in certificate" else "Hidden (Privacy Default)",
                    )
                    ContextRow("Pronoun Style", data.payload.pronounChoice.label)
                    if (data.payload.addressee.isNotBlank()) {
                        ContextRow("Addressee", data.payload.addressee)
                    }
                    ReviewPayloadRows(data.payload)
                }
            }

            if (data.validation.warnings.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                        data.validation.warnings.forEach { warningMsg ->
                            CertQInfoPanel(
                                title = "Clinical / Administrative Notice",
                                body = warningMsg,
                                tone = InfoPanelTone.WARNING,
                            )
                        }
                    }
                }
            }

            item {
                CertQCard {
                    Text("PDF Options & Final Wording", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Paper Size",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CertQTheme.colors.mutedText,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                        verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                    ) {
                        PdfPaperSize.entries.forEach { sizeOption ->
                            FilterChip(
                                selected = selectedPaperSize == sizeOption,
                                onClick = { selectedPaperSize = sizeOption },
                                label = { Text(sizeOption.id) },
                            )
                        }
                    }
                    CertQFormTextField(
                        value = placeText,
                        onValueChange = { placeText = it },
                        label = "Place (Optional, e.g., City)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = wordingText,
                        onValueChange = { wordingText = it },
                        label = "Final Certificate Wording (Editable)",
                        singleLine = false,
                        minLines = 5,
                        imeAction = ImeAction.Done,
                    )
                }
            }

            if (data.draftStatus.isEditable) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { doctorConfirmed = !doctorConfirmed }
                            .padding(vertical = CertQSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = doctorConfirmed,
                            onCheckedChange = { doctorConfirmed = it },
                        )
                        Text(
                            text = "I confirm that I have reviewed the information and clinical details in this certificate, and that the contents accurately reflect my assessment and professional judgement.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = CertQSpacing.small),
                        )
                    }
                }
            }

            item {
                val reviewContext = LocalContext.current
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    if (data.draftStatus.isEditable) {
                        CertQSecondaryButton(
                            text = "Preview PDF",
                            leadingIcon = Icons.Rounded.PictureAsPdf,
                            onClick = {
                                viewModel.previewDraftPdf(
                                    draftId = draftId,
                                    paperSize = selectedPaperSize,
                                    place = placeText,
                                    customWording = wordingText,
                                ) { file ->
                                    CertificatePrintAndShareHelper.openPdfPreview(reviewContext, file)
                                        .onFailure { err ->
                                            android.widget.Toast.makeText(
                                                reviewContext,
                                                err.message ?: "No PDF viewer app available.",
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                }
                            },
                        )
                        CertQPrimaryButton(
                            text = "Issue Certificate",
                            leadingIcon = Icons.Rounded.CheckCircle,
                            enabled = data.validation.isValid && doctorConfirmed,
                            loading = isIssuing,
                            onClick = { showIssueConfirmDialog = true },
                        )
                        CertQSecondaryButton(
                            text = "Edit Draft",
                            leadingIcon = Icons.Rounded.Edit,
                            onClick = { onEditDraft(draftId) },
                        )
                        CertQGhostButton(
                            text = "Archive Draft",
                            leadingIcon = Icons.Rounded.Archive,
                            onClick = { viewModel.archiveDraft(draftId) },
                        )
                    } else {
                        CertQPrimaryButton(
                            text = "Restore Draft for Editing",
                            leadingIcon = Icons.Rounded.Restore,
                            onClick = { viewModel.restoreDraft(draftId) },
                        )
                    }
                    CertQGhostButton(
                        text = "Back to Draft List",
                        onClick = onOpenDraftList,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CertificateDraftListScreen(
    viewModel: CertificateDraftViewModel,
    onBack: (() -> Unit)? = null,
    onOpenDraft: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val query by viewModel.draftSearchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.draftFilter.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var deleteCandidateId by remember { mutableStateOf<Long?>(null) }
    val ext = CertQTheme.colors
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DraftUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    if (deleteCandidateId != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text("Delete Draft?") },
            text = { Text("This permanently removes the unfinished draft. Issued certificates are never affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = deleteCandidateId
                        deleteCandidateId = null
                        if (id != null) viewModel.deleteDraftSafely(id)
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateId = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = if (onBack != null) {
            {
                TopAppBar(
                    title = { Text("Certificate Drafts", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
            }
        } else {
            {}
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = maxOf(innerPadding.calculateTopPadding(), contentPadding.calculateTopPadding()) + CertQSpacing.medium,
                bottom = maxOf(innerPadding.calculateBottomPadding(), contentPadding.calculateBottomPadding()) + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
        ) {
            if (onBack == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                        Text(
                            text = "Drafts & History",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Saved certificate drafts (not yet issued)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                }
            }

            item {
                CertQFormTextField(
                    value = query,
                    onValueChange = viewModel::updateDraftSearch,
                    label = "Search drafts by patient, type, institute, or doctor",
                    imeAction = ImeAction.Search,
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                ) {
                    DraftListFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { viewModel.updateDraftFilter(option) },
                            label = { Text(option.label) },
                        )
                    }
                }
            }

            if (drafts.isEmpty()) {
                item {
                    CertQEmptyState(
                        title = "No Saved Drafts",
                        body = "Unfinished certificate drafts appear here. Start a draft from the New Certificate tab.",
                        icon = Icons.Rounded.History,
                    )
                }
            } else {
                itemsIndexed(drafts, key = { _, item -> item.id }) { index, item ->
                    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                        CertQListRow(
                            title = "${item.patientName} · ${item.certificateType.displayName}",
                            subtitle = "${item.status.label} · ${item.instituteName} · ${item.doctorName} · Updated ${dateFormat.format(Date(item.updatedAt))}",
                            leadingIcon = Icons.Rounded.Description,
                            onClick = { onOpenDraft(item.id) },
                            showDivider = false,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            CertQGhostButton(
                                text = "Delete Draft",
                                leadingIcon = Icons.Rounded.DeleteOutline,
                                onClick = { deleteCandidateId = item.id },
                            )
                        }
                        if (index < drafts.lastIndex) {
                            HorizontalDivider(color = ext.subtleBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewPayloadRows(payload: CertificatePayload) {
    when (payload) {
        is MedicalLeavePayload -> {
            ContextRow("Examination Date", payload.examinationDate)
            ContextRow("Clinical Findings", payload.clinicalFindings)
            ContextRow("Rest Start Date", payload.restStartDate)
            ContextRow("Rest End Date", payload.restEndDate)
            payload.calculatedRestDays()?.let { ContextRow("Calculated Rest Duration", NumberToWordsFormatter.formatDays(it)) }
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
        is MedicalFitnessPayload -> {
            ContextRow("Examination Date", payload.examinationDate)
            ContextRow("Purpose", payload.examinationPurpose)
            ContextRow("Assessment", payload.fitnessAssessment)
            ContextRow("Fitness Decision", payload.fitnessDecision.label)
            if (payload.remarksOrRestrictions.isNotBlank()) ContextRow("Remarks", payload.remarksOrRestrictions)
        }
        is JobJoiningFitnessPayload -> {
            ContextRow("Examination Date", payload.examinationDate)
            ContextRow("Employer", payload.employerName)
            ContextRow("Designation", payload.designation)
            ContextRow("Assessment", payload.fitnessAssessment)
            ContextRow("Fitness Decision", payload.fitnessDecision.label)
            if (payload.remarksOrRestrictions.isNotBlank()) ContextRow("Remarks", payload.remarksOrRestrictions)
        }
        is MedicalLeaveExtensionPayload -> {
            ContextRow("Original Reference", payload.originalCertificateReference)
            ContextRow("Original Leave", "${payload.originalLeaveStartDate} to ${payload.originalLeaveEndDate}")
            ContextRow("Extension Exam Date", payload.extensionExaminationDate)
            ContextRow("Extended Leave", "${payload.extendedLeaveStartDate} to ${payload.extendedLeaveEndDate}")
            payload.calculatedExtendedDays()?.let { ContextRow("Calculated Extension", NumberToWordsFormatter.formatDays(it)) }
            ContextRow("Reason", payload.extensionReason)
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
        is GeneralMedicalPayload -> {
            ContextRow("Examination Date", payload.examinationDate)
            ContextRow("Purpose", payload.certificatePurpose)
            ContextRow("Findings", payload.clinicalFindings)
            if (payload.doctorRemarks.isNotBlank()) ContextRow("Doctor's Remarks", payload.doctorRemarks)
            if (payload.additionalInfo.isNotBlank()) ContextRow("Additional Info", payload.additionalInfo)
        }
        is HospitalAdmissionPayload -> {
            ContextRow("Admission Date", payload.admissionDate)
            ContextRow("Purpose", payload.admissionPurpose)
            if (payload.hospitalDetails.isNotBlank()) ContextRow("Hospital Details", payload.hospitalDetails)
            if (payload.dischargeDate.isNotBlank()) ContextRow("Discharge Date", payload.dischargeDate)
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
        is MedicalAttendancePayload -> {
            ContextRow("Attendance Start", payload.attendanceStartDate)
            if (payload.attendanceEndDate.isNotBlank()) ContextRow("Attendance End", payload.attendanceEndDate)
            payload.calculatedAttendanceDays()?.let { ContextRow("Calculated Span", NumberToWordsFormatter.formatDays(it)) }
            ContextRow("Purpose", payload.attendancePurpose)
            if (payload.attendanceDetails.isNotBlank()) ContextRow("Details", payload.attendanceDetails)
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
        is TravelFitnessPayload -> {
            ContextRow("Examination Date", payload.examinationDate)
            ContextRow("Travel Start", payload.travelStartDate)
            if (payload.travelEndDate.isNotBlank()) ContextRow("Travel End", payload.travelEndDate)
            if (payload.travelMode.isNotBlank()) ContextRow("Travel Mode", payload.travelMode)
            ContextRow("Assessment", payload.fitnessAssessment)
            if (payload.travelRestrictions.isNotBlank()) ContextRow("Restrictions", payload.travelRestrictions)
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
        is SchoolCollegeMedicalPayload -> {
            ContextRow("School / College", payload.institutionName)
            if (payload.classOrCourse.isNotBlank()) ContextRow("Class / Course", payload.classOrCourse)
            ContextRow("Examination Date", payload.examinationDate)
            if (payload.absenceStartDate.isNotBlank()) ContextRow("Absence Period", "${payload.absenceStartDate} to ${payload.absenceEndDate}")
            payload.calculatedAbsenceDays()?.let { ContextRow("Calculated Absence", NumberToWordsFormatter.formatDays(it)) }
            ContextRow("Assessment", payload.medicalAssessment)
            if (payload.additionalRemarks.isNotBlank()) ContextRow("Remarks", payload.additionalRemarks)
        }
    }
}

@Composable
private fun ContextRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CertQTheme.colors.mutedText,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
