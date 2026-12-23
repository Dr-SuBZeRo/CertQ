package com.certq.feature.doctors

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.IssuedCertificateSummary
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SignatureAssetUpdate
import com.certq.core.designsystem.component.BentoActionDock
import com.certq.core.designsystem.component.BentoCard
import com.certq.core.designsystem.component.BentoConfirmationDialog
import com.certq.core.designsystem.component.BentoDateField
import com.certq.core.designsystem.component.BentoDropdownField
import com.certq.core.designsystem.component.BentoEmptyState
import com.certq.core.designsystem.component.BentoErrorBanner
import com.certq.core.designsystem.component.BentoExpandableCard
import com.certq.core.designsystem.component.BentoFilterChip
import com.certq.core.designsystem.component.BentoIconContainer
import com.certq.core.designsystem.component.BentoKeyValueRow
import com.certq.core.designsystem.component.BentoPrimaryButton
import com.certq.core.designsystem.component.BentoResponsiveRow
import com.certq.core.designsystem.component.BentoSearchField
import com.certq.core.designsystem.component.BentoSecondaryButton
import com.certq.core.designsystem.component.BentoTextField
import com.certq.core.designsystem.component.BentoTopBar
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.DoctorNameFormatter
import com.certq.core.domain.model.IndianMedicalCouncilDirectory
import com.certq.core.domain.model.SignatureMode
import com.certq.core.pdf.DoctorAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.feature.organization.BentoAssetUploadSection
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DoctorListTab(val label: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived"),
}

@Composable
fun DoctorListScreen(
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
    onAddDoctor: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onEditDoctor: (Long) -> Unit,
) {
    val doctors by viewModel.doctors.collectAsStateWithLifecycle()
    val archivedDoctors by viewModel.archivedDoctors.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeState by viewModel.activeDoctorState.collectAsStateWithLifecycle()
    val activeDocId = (activeState as? ActiveDoctorState.Active)?.doctor?.id
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(DoctorListTab.ACTIVE) }
    var pendingDraftSwitch by remember { mutableStateOf<DoctorUiEvent.ConfirmDraftSwitch?>(null) }
    var pendingArchive by remember { mutableStateOf<DoctorEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DoctorUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is DoctorUiEvent.ConfirmDraftSwitch -> pendingDraftSwitch = event
                else -> Unit
            }
        }
    }

    val displayed = if (selectedTab == DoctorListTab.ACTIVE) {
        doctors
    } else {
        val q = searchQuery.trim()
        if (q.isEmpty()) archivedDoctors
        else archivedDoctors.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.medicalCouncil.contains(q, ignoreCase = true) ||
                it.registrationNumber.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Doctors",
                subtitle = "Registered modern-medicine practitioners",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = "Add Doctor",
                onPrimaryClick = onAddDoctor,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = CertQSpacing.medium,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.bentoGap),
        ) {
            item(key = "doctor_search_and_tabs") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoSearchField(
                        query = searchQuery,
                        onQueryChange = viewModel::updateSearch,
                        placeholder = "Search doctors by name, council, or reg. no.",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DoctorListTab.entries.forEach { tab ->
                            val count = if (tab == DoctorListTab.ACTIVE) doctors.size else archivedDoctors.size
                            BentoFilterChip(
                                label = "${tab.label} ($count)",
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                            )
                        }
                    }
                }
            }

            if (activeState is ActiveDoctorState.Unavailable) {
                item(key = "active_doctor_unavailable") {
                    CertQInfoPanel(
                        title = "Active Doctor Selection Required",
                        body = (activeState as ActiveDoctorState.Unavailable).reason,
                        tone = InfoPanelTone.WARNING,
                    )
                }
            }

            if (displayed.isEmpty()) {
                item(key = "doctor_empty_state") {
                    BentoEmptyState(
                        title = when {
                            selectedTab == DoctorListTab.ARCHIVED -> "No Archived Doctors"
                            searchQuery.isBlank() -> "No Doctors Configured"
                            else -> "No Matching Doctors"
                        },
                        body = when {
                            selectedTab == DoctorListTab.ARCHIVED ->
                                "Archived practitioner profiles appear here and preserve historical certificate snapshots."
                            searchQuery.isBlank() ->
                                "Add registered modern-medicine practitioners and associate them with clinics or hospitals."
                            else ->
                                "Try a different name, council, or registration number."
                        },
                        icon = Icons.Rounded.Person,
                    )
                }
            } else {
                items(displayed, key = { it.id }) { doc ->
                    val isCurrentActive = doc.id == activeDocId
                    BentoCard(
                        onClick = { onOpenDetails(doc.id) },
                        containerColor = if (isCurrentActive) ext.heroSurface else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoIconContainer(icon = Icons.Rounded.Badge)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = DoctorNameFormatter.formatDisplayName(doc.fullName),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = listOfNotNull(
                                        doc.qualification.takeIf { it.isNotBlank() },
                                        doc.specialization?.takeIf { it.isNotBlank() },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                            CertQStatusBadge(
                                label = when {
                                    doc.isArchived -> "Archived"
                                    !doc.isActive -> "Inactive"
                                    isCurrentActive -> "Active"
                                    else -> "Ready"
                                },
                                tone = when {
                                    doc.isArchived || !doc.isActive -> StatusBadgeTone.DISABLED
                                    isCurrentActive -> StatusBadgeTone.ENABLED
                                    else -> StatusBadgeTone.UNAVAILABLE
                                },
                            )
                        }

                        BentoResponsiveRow(
                            first = { mod -> BentoKeyValueRow("Medical Council", doc.medicalCouncil, mod) },
                            second = { mod -> BentoKeyValueRow("Reg. Number", doc.registrationNumber, mod) },
                        )

                        HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!doc.isArchived && doc.isActive && !isCurrentActive) {
                                CertQGhostButton(
                                    text = "Set Active",
                                    onClick = { viewModel.requestSetActiveDoctor(doc) },
                                    leadingIcon = Icons.Rounded.CheckCircle,
                                )
                            }
                            CertQGhostButton(
                                text = "Edit",
                                onClick = { onEditDoctor(doc.id) },
                                leadingIcon = Icons.Rounded.Edit,
                            )
                            if (doc.isArchived) {
                                CertQGhostButton(
                                    text = "Restore",
                                    onClick = { viewModel.restoreDoctor(doc.id) },
                                    leadingIcon = Icons.Rounded.Restore,
                                )
                            } else {
                                CertQGhostButton(
                                    text = "Archive",
                                    onClick = { pendingArchive = doc },
                                    leadingIcon = Icons.Rounded.Archive,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDraftSwitch?.let { prompt ->
        BentoConfirmationDialog(
            title = "Switch Active Doctor?",
            message = "You have ${prompt.draftCount} unfinished draft(s) under ${DoctorNameFormatter.formatDisplayName(prompt.currentDoctorName)}. Existing drafts remain linked to their original practitioner.",
            confirmText = "Switch Doctor",
            onConfirm = {
                viewModel.confirmSetActiveDoctor(prompt.targetDoctorId, prompt.targetDoctorName)
                pendingDraftSwitch = null
            },
            onDismiss = { pendingDraftSwitch = null },
        )
    }

    pendingArchive?.let { doc ->
        BentoConfirmationDialog(
            title = "Archive ${DoctorNameFormatter.formatDisplayName(doc.fullName)}?",
            message = "Archiving hides this practitioner from new workflows while preserving all previously issued certificates and historical snapshots.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveDoctor(doc.id)
                pendingArchive = null
            },
            onDismiss = { pendingArchive = null },
        )
    }
}

@Composable
fun AddEditDoctorScreen(
    doctorId: Long?,
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val errors by viewModel.doctorErrors.collectAsStateWithLifecycle()
    val institutes by viewModel.activeInstitutes.collectAsStateWithLifecycle()
    val existingDetails by (doctorId?.let { viewModel.observeDoctorDetails(it) } ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var loaded by rememberSaveable { mutableStateOf(doctorId == null) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var qualification by rememberSaveable { mutableStateOf("") }
    var specialization by rememberSaveable { mutableStateOf("") }
    var medicalCouncilId by rememberSaveable { mutableStateOf<String?>(null) }
    var medicalCouncil by rememberSaveable { mutableStateOf("") }
    var registrationNumber by rememberSaveable { mutableStateOf("") }
    var registrationDate by rememberSaveable { mutableStateOf("") }
    var hprId by rememberSaveable { mutableStateOf("") }
    var contactNumber by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var signatureMode by rememberSaveable { mutableStateOf(SignatureMode.MANUAL_PRINT_AND_SIGN) }
    var signatureAssetPath by rememberSaveable { mutableStateOf<String?>(null) }
    var signatureAssetUpdate by remember { mutableStateOf<SignatureAssetUpdate>(SignatureAssetUpdate.PreserveExisting) }
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

    // Collapsible sections
    var optionalExpanded by rememberSaveable { mutableStateOf(false) }
    var photoExpanded by rememberSaveable { mutableStateOf(false) }
    var signatureExpanded by rememberSaveable { mutableStateOf(false) }
    var assetValidationError by rememberSaveable { mutableStateOf<String?>(null) }

    // Inline Institute & Department association
    var selectedInstituteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedDepartmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var associationInitialized by rememberSaveable { mutableStateOf(false) }
    var showInlineNewDept by rememberSaveable { mutableStateOf(false) }
    var newDeptName by rememberSaveable { mutableStateOf("") }
    var newDeptError by rememberSaveable { mutableStateOf<String?>(null) }

    val departments by (selectedInstituteId?.let { viewModel.observeDepartmentsForInstitute(it) } ?: flowOf(emptyList()))
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(doctorId) {
        viewModel.resetErrors()
        if (doctorId != null && !loaded) {
            viewModel.loadDoctor(doctorId)?.let { existing ->
                fullName = existing.fullName
                qualification = existing.qualification
                specialization = existing.specialization ?: ""
                medicalCouncilId = existing.medicalCouncilId
                medicalCouncil = existing.medicalCouncil
                registrationNumber = existing.registrationNumber
                registrationDate = existing.registrationDate ?: ""
                hprId = existing.hprId ?: ""
                contactNumber = existing.contactNumber ?: ""
                email = existing.email ?: ""
                photoPath = existing.photoPath
                signatureMode = SignatureMode.entries.firstOrNull { it.name == existing.signatureMode }
                    ?: SignatureMode.MANUAL_PRINT_AND_SIGN
                signatureAssetPath = existing.signatureAssetPath
                if (!existing.specialization.isNullOrBlank() || !existing.registrationDate.isNullOrBlank() ||
                    !existing.hprId.isNullOrBlank() || !existing.contactNumber.isNullOrBlank() || !existing.email.isNullOrBlank()
                ) {
                    optionalExpanded = true
                }
                if (existing.photoPath != null) photoExpanded = true
                if (existing.signatureAssetPath != null) signatureExpanded = true
            }
            loaded = true
        }
    }

    LaunchedEffect(existingDetails, institutes) {
        if (!associationInitialized) {
            val primaryAssoc = existingDetails?.associations?.firstOrNull { it.association.isPrimary }
                ?: existingDetails?.associations?.firstOrNull()
            if (primaryAssoc != null) {
                selectedInstituteId = primaryAssoc.institute.id
                selectedDepartmentId = primaryAssoc.department?.id
                associationInitialized = true
            } else if (doctorId == null && institutes.size == 1) {
                selectedInstituteId = institutes.first().id
                associationInitialized = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                DoctorUiEvent.SavedAndNavigateBack -> onBack()
                is DoctorUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                else -> Unit
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importDoctorAssetFromUri(context, uri, DoctorAssetKind.PHOTOGRAPH)
                .onSuccess {
                    photoPath = it
                    assetValidationError = null
                }
                .onFailure { err ->
                    val msg = err.message ?: "Invalid photograph image."
                    assetValidationError = msg
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
        }
    }

    val signaturePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importDoctorAssetFromUri(context, uri, DoctorAssetKind.SIGNATURE)
                .onSuccess {
                    signatureAssetPath = it
                    signatureAssetUpdate = SignatureAssetUpdate.Replace(it)
                    signatureMode = SignatureMode.IMPORT_IMAGE
                    assetValidationError = null
                }
                .onFailure { err ->
                    val msg = err.message ?: "Invalid signature image."
                    assetValidationError = msg
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
        }
    }

    if (showCouncilPicker) {
        MedicalCouncilSelectorScreen(
            selectedCouncilId = medicalCouncilId,
            selectedCouncilName = medicalCouncil,
            onSelect = { id, name ->
                medicalCouncilId = id
                medicalCouncil = name
                viewModel.clearFieldError(council = true)
                showCouncilPicker = false
            },
            onBack = { showCouncilPicker = false },
        )
        return
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = if (doctorId == null) "Add Doctor" else "Edit Doctor",
                subtitle = "Practitioner credentials and institute association",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = if (doctorId == null) "Save Doctor" else "Save Changes",
                onPrimaryClick = {
                    viewModel.saveDoctor(
                        existingId = doctorId,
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
                        associateInstituteId = selectedInstituteId,
                        associateDepartmentId = selectedDepartmentId,
                        associateIsPrimary = existingDetails?.associations
                            ?.firstOrNull { it.institute.id == selectedInstituteId }
                            ?.association?.isPrimary
                            ?: (existingDetails?.associations?.isEmpty() != false),
                    )
                },
                secondaryText = "Cancel",
                onSecondaryClick = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.bentoGap),
        ) {
            // 1. Mandatory Registration Details
            BentoCard(
                eyebrow = "Practitioner Identity",
                title = "Registration Details",
                subtitle = "Printed in certificate letterheads and signature blocks.",
                icon = Icons.Rounded.Badge,
            ) {
                BentoTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (it.isNotBlank()) viewModel.clearFieldError(fullName = true)
                    },
                    label = "Registered Doctor Name",
                    placeholder = "Example: Aravind Kumar",
                    isRequired = true,
                    isValid = fullName.trim().isNotEmpty() && errors.fullNameError == null,
                    errorMessage = errors.fullNameError,
                    supportingText = "Dr. prefix is formatted automatically on display and PDFs.",
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                )
                BentoTextField(
                    value = qualification,
                    onValueChange = {
                        qualification = it
                        if (it.isNotBlank()) viewModel.clearFieldError(qualification = true)
                    },
                    label = "Qualification",
                    placeholder = "Example: MBBS, MD (General Medicine)",
                    isRequired = true,
                    isValid = qualification.trim().isNotEmpty() && errors.qualificationError == null,
                    errorMessage = errors.qualificationError,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next,
                )

                // Medical Council selector tile
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(
                        1.dp,
                        if (errors.medicalCouncilError != null) MaterialTheme.colorScheme.error else ext.subtleBorder,
                    ),
                    onClick = { showCouncilPicker = true },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Medical Council / Authority *",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (errors.medicalCouncilError != null) MaterialTheme.colorScheme.error else ext.mutedText,
                            )
                            Text(
                                text = medicalCouncil.ifBlank { "Tap to select State / UT Medical Council" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (medicalCouncil.isBlank()) ext.subtleText else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = if (medicalCouncil.isBlank()) "Select" else "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.interactiveAccent,
                        )
                    }
                }
                if (errors.medicalCouncilError != null) {
                    Text(
                        text = errors.medicalCouncilError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                BentoTextField(
                    value = registrationNumber,
                    onValueChange = {
                        registrationNumber = it
                        if (it.isNotBlank()) viewModel.clearFieldError(regNo = true)
                    },
                    label = "Registration Number",
                    placeholder = "Example: 135716",
                    isRequired = true,
                    isValid = registrationNumber.trim().isNotEmpty() && errors.registrationNumberError == null,
                    errorMessage = errors.registrationNumberError,
                    supportingText = "Retained exactly as entered; CertQ operates strictly offline.",
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next,
                )
            }

            // 2. Optional Professional & Contact Details
            BentoExpandableCard(
                title = "Optional Professional & Contact Details",
                subtitle = "Specialization, registration date, ABDM HPR ID, phone, and email",
                icon = Icons.Rounded.Person,
                expanded = optionalExpanded,
                onToggle = { optionalExpanded = !optionalExpanded },
            ) {
                BentoTextField(
                    value = specialization,
                    onValueChange = { specialization = it },
                    label = "Specialization (Optional)",
                    placeholder = "Example: General Physician",
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                )
                BentoResponsiveRow(
                    first = { mod ->
                        BentoDateField(
                            label = "Registration Date",
                            isoDate = registrationDate,
                            onDateSelected = { registrationDate = it },
                            modifier = mod,
                        )
                    },
                    second = { mod ->
                        BentoTextField(
                            value = hprId,
                            onValueChange = { hprId = it },
                            label = "ABDM HPR ID (Optional)",
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                )
                BentoResponsiveRow(
                    first = { mod ->
                        BentoTextField(
                            value = contactNumber,
                            onValueChange = { contactNumber = it },
                            label = "Contact Number (Optional)",
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                    second = { mod ->
                        BentoTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                viewModel.clearFieldError(email = true)
                            },
                            label = "Email (Optional)",
                            errorMessage = errors.emailError,
                            keyboardType = KeyboardType.Email,
                            capitalization = KeyboardCapitalization.None,
                            imeAction = ImeAction.Done,
                            modifier = mod,
                        )
                    },
                )
            }

            // 3. Institute & Department Association Card
            BentoCard(
                eyebrow = "Practice Assignment",
                title = "Institute & Department Association",
                subtitle = "Associate with an institute and optional department.",
                icon = Icons.Rounded.LocalHospital,
            ) {
                if (institutes.isEmpty()) {
                    Text(
                        text = "No active institutes available yet. Create an institute first to associate this doctor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    val selectedInst = institutes.firstOrNull { it.id == selectedInstituteId }
                    BentoDropdownField<InstituteEntity>(
                        label = "Institute",
                        selectedText = selectedInst?.name ?: "Select an institute",
                        options = institutes,
                        optionLabel = { it.name },
                        optionSubtitle = { it.city.takeIf { c -> c.isNotBlank() } },
                        onSelect = { inst ->
                            if (selectedInstituteId != inst.id) {
                                selectedInstituteId = inst.id
                                selectedDepartmentId = existingDetails?.associations
                                    ?.firstOrNull { it.institute.id == inst.id }
                                    ?.department?.id
                            }
                        },
                    )

                    if (selectedInstituteId != null) {
                        val selectedDept = departments.firstOrNull { it.id == selectedDepartmentId }
                        val deptOptions: List<DepartmentEntity?> = listOf(null) + departments
                        BentoDropdownField<DepartmentEntity?>(
                            label = "Department (Optional)",
                            selectedText = selectedDept?.name ?: "No department (General)",
                            options = deptOptions,
                            optionLabel = { it?.name ?: "No department (General)" },
                            onSelect = { dept -> selectedDepartmentId = dept?.id },
                            supportingText = "Departments are specific to ${selectedInst?.name ?: "the selected institute"}.",
                        )

                        CertQGhostButton(
                            text = if (showInlineNewDept) "Cancel New Department" else "Create New Department",
                            onClick = {
                                showInlineNewDept = !showInlineNewDept
                                newDeptError = null
                            },
                            leadingIcon = Icons.Rounded.Add,
                        )

                        if (showInlineNewDept) {
                            BentoTextField(
                                value = newDeptName,
                                onValueChange = {
                                    newDeptName = it
                                    newDeptError = null
                                },
                                label = "New Department Name",
                                placeholder = "Example: Paediatrics",
                                errorMessage = newDeptError,
                                imeAction = ImeAction.Done,
                            )
                            BentoSecondaryButton(
                                text = "Add Department & Assign",
                                onClick = {
                                    val instId = selectedInstituteId ?: return@BentoSecondaryButton
                                    coroutineScope.launch {
                                        when (val res = viewModel.createDepartmentInInstitute(instId, newDeptName)) {
                                            is SaveDepartmentOutcome.Saved -> {
                                                selectedDepartmentId = res.departmentId
                                                newDeptName = ""
                                                showInlineNewDept = false
                                                newDeptError = null
                                            }
                                            SaveDepartmentOutcome.DuplicateName -> {
                                                newDeptError = "Department already exists in this institute."
                                            }
                                            is SaveDepartmentOutcome.InvalidInput -> {
                                                newDeptError = res.message
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            if (!assetValidationError.isNullOrBlank()) {
                BentoErrorBanner(message = assetValidationError!!)
            }

            // 4. Doctor Photograph Card
            BentoExpandableCard(
                title = "Doctor Photograph",
                subtitle = "Optional practitioner photo (PNG or JPEG, max 10 MB)",
                icon = Icons.Rounded.Image,
                expanded = photoExpanded,
                onToggle = { photoExpanded = !photoExpanded },
            ) {
                BentoAssetUploadSection(
                    title = "Practitioner Photograph",
                    recommendedDimensions = "Recommended: Square portrait (up to 1024×1024 px, PNG or JPEG)",
                    path = photoPath,
                    onChoose = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = { photoPath = null },
                )
            }

            // 5. Visual Signature Card
            BentoExpandableCard(
                title = "Visual Signature",
                subtitle = "Document presentation signature (not a cryptographic digital signature)",
                icon = Icons.Rounded.Draw,
                expanded = signatureExpanded,
                onToggle = { signatureExpanded = !signatureExpanded },
            ) {
                CertQInfoPanel(
                    title = "Signature Honesty Notice",
                    body = "Visual signatures are for document presentation only and are not cryptographic digital signatures.",
                    tone = InfoPanelTone.INFO,
                )
                SignatureMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { signatureMode = mode }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = signatureMode == mode,
                            onClick = { signatureMode = mode },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (mode == SignatureMode.DRAW || mode == SignatureMode.IMPORT_IMAGE) {
                                CertQStatusBadge(
                                    label = if (signatureAssetPath != null && mode == SignatureMode.IMPORT_IMAGE) {
                                        "Signature image attached"
                                    } else {
                                        "Preference saved"
                                    },
                                    tone = StatusBadgeTone.UNAVAILABLE,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))
                BentoAssetUploadSection(
                    title = "Imported Signature Image",
                    recommendedDimensions = "Recommended: Transparent PNG (up to 1200×600 px, max 10 MB)",
                    path = signatureAssetPath,
                    onChoose = {
                        signaturePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = {
                        signatureAssetPath = null
                        signatureAssetUpdate = SignatureAssetUpdate.Remove
                    },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MedicalCouncilSelectorScreen(
    selectedCouncilId: String?,
    selectedCouncilName: String,
    onSelect: (id: String?, name: String) -> Unit,
    onBack: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var customCouncil by rememberSaveable {
        mutableStateOf(if (selectedCouncilId == null) selectedCouncilName else "")
    }
    var customError by rememberSaveable { mutableStateOf<String?>(null) }
    val ext = CertQTheme.colors

    val filtered = remember(searchQuery) {
        IndianMedicalCouncilDirectory.search(searchQuery)
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Select Medical Council",
                subtitle = "Recognized State/UT Councils or custom authority",
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = CertQSpacing.medium,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.bentoGap),
        ) {
            item(key = "council_search") {
                BentoSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search State / UT Medical Council",
                )
            }

            items(filtered, key = { it.id }) { entry ->
                val isSelected = entry.id == selectedCouncilId
                BentoCard(
                    onClick = { onSelect(entry.id, entry.officialName) },
                    containerColor = if (isSelected) ext.heroSurface else MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.officialName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = entry.stateOrUt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = ext.interactiveAccent,
                            )
                        }
                    }
                }
            }

            item(key = "custom_council") {
                BentoCard(
                    eyebrow = "Fallback",
                    title = "Custom Registration Authority",
                    icon = Icons.Rounded.Badge,
                ) {
                    BentoTextField(
                        value = customCouncil,
                        onValueChange = {
                            customCouncil = it
                            customError = null
                        },
                        label = "Custom Council / Authority Name",
                        errorMessage = customError,
                        imeAction = ImeAction.Done,
                    )
                    BentoPrimaryButton(
                        text = "Use Custom Authority",
                        onClick = {
                            if (customCouncil.trim().isEmpty()) {
                                customError = "Enter a council or authority name."
                            } else {
                                onSelect(null, customCouncil.trim())
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun DoctorDetailsScreen(
    doctorId: Long,
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
    onEditDoctor: (Long) -> Unit,
    onAddAssociation: (Long) -> Unit,
    issuedCertificates: List<IssuedCertificateSummary> = emptyList(),
    onOpenCertificate: (Long) -> Unit = {},
) {
    val details by viewModel.observeDoctorDetails(doctorId).collectAsStateWithLifecycle(initialValue = null)
    val activeState by viewModel.activeDoctorState.collectAsStateWithLifecycle()
    val activeDocId = (activeState as? ActiveDoctorState.Active)?.doctor?.id
    val ext = CertQTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDraftSwitch by remember { mutableStateOf<DoctorUiEvent.ConfirmDraftSwitch?>(null) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DoctorUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is DoctorUiEvent.ConfirmDraftSwitch -> pendingDraftSwitch = event
                DoctorUiEvent.DeletedAndNavigateBack -> onBack()
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Doctor Profile",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onEditDoctor(doctorId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Doctor")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val data = details
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(CertQSpacing.screenHorizontalMargin),
            ) {
                BentoEmptyState(
                    title = "Doctor Not Found",
                    body = "This doctor profile is unavailable.",
                    icon = Icons.Rounded.Person,
                )
            }
            return@Scaffold
        }

        val doc = data.doctor
        val isCurrentActive = doc.id == activeDocId
        val sigModeLabel = SignatureMode.entries.firstOrNull { it.name == doc.signatureMode }?.label ?: doc.signatureMode
        val photoThumb = remember(doc.photoPath) { InstituteMediaAssetManager.decodeDoctorThumbnail(context, doc.photoPath) }
        val doctorCertificates = remember(issuedCertificates, doc.fullName) {
            val formattedDoc = DoctorNameFormatter.formatDisplayName(doc.fullName)
            issuedCertificates.filter {
                it.doctorName.equals(doc.fullName, ignoreCase = true) ||
                    DoctorNameFormatter.formatDisplayName(it.doctorName).equals(formattedDoc, ignoreCase = true)
            }
        }
        val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.bentoGap),
        ) {
            BentoCard(
                containerColor = if (isCurrentActive) ext.heroSurface else MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (photoThumb != null) {
                        Image(
                            bitmap = photoThumb.asImageBitmap(),
                            contentDescription = "Doctor photograph",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    } else {
                        BentoIconContainer(icon = Icons.Rounded.Badge, size = 44.dp, iconSize = 22.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DoctorNameFormatter.formatDisplayName(doc.fullName),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = listOfNotNull(
                                doc.qualification.takeIf { it.isNotBlank() },
                                doc.specialization?.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.interactiveAccent,
                        )
                    }
                    CertQStatusBadge(
                        label = when {
                            doc.isArchived -> "Archived"
                            !doc.isActive -> "Deactivated"
                            isCurrentActive -> "Active"
                            else -> "Ready"
                        },
                        tone = when {
                            doc.isArchived || !doc.isActive -> StatusBadgeTone.DISABLED
                            isCurrentActive -> StatusBadgeTone.ENABLED
                            else -> StatusBadgeTone.UNAVAILABLE
                        },
                    )
                }

                HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))

                BentoResponsiveRow(
                    first = { mod -> BentoKeyValueRow("Medical Council", doc.medicalCouncil, mod) },
                    second = { mod -> BentoKeyValueRow("Registration No.", doc.registrationNumber, mod) },
                )
                BentoResponsiveRow(
                    first = { mod ->
                        BentoKeyValueRow(
                            "Signature Mode",
                            sigModeLabel,
                            mod,
                        )
                    },
                    second = { mod ->
                        BentoKeyValueRow(
                            "HPR ID",
                            doc.hprId?.takeIf { it.isNotBlank() } ?: "Not specified",
                            mod,
                        )
                    },
                )
                if (!doc.contactNumber.isNullOrBlank() || !doc.email.isNullOrBlank()) {
                    BentoResponsiveRow(
                        first = { mod ->
                            BentoKeyValueRow("Contact", doc.contactNumber?.takeIf { it.isNotBlank() } ?: "—", mod)
                        },
                        second = { mod ->
                            BentoKeyValueRow("Email", doc.email?.takeIf { it.isNotBlank() } ?: "—", mod)
                        },
                    )
                }
            }

            if (!doc.isArchived && doc.isActive && !isCurrentActive) {
                BentoPrimaryButton(
                    text = "Set as Active Doctor",
                    onClick = { viewModel.requestSetActiveDoctor(doc) },
                )
            }

            // Institute Associations
            BentoCard(
                eyebrow = "Practice Links",
                title = "Institute Associations (${data.associations.size})",
                icon = Icons.Rounded.LocalHospital,
            ) {
                if (data.associations.isEmpty()) {
                    Text(
                        text = "Not associated with any institute yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.associations.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, ext.subtleBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.institute.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = buildString {
                                        append(item.department?.name ?: "No department")
                                        if (item.association.isPrimary) append(" · Primary")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                            CertQGhostButton(
                                text = "Remove",
                                onClick = { viewModel.removeAssociation(item.association.id, item.institute.id) },
                            )
                        }
                    }
                }
                CertQGhostButton(
                    text = "Add Institute Association",
                    onClick = { onAddAssociation(doc.id) },
                    leadingIcon = Icons.Rounded.Add,
                )
            }

            // Doctor-Specific Certificate History
            BentoCard(
                eyebrow = "Issued Records",
                title = "Certificate History (${doctorCertificates.size})",
                subtitle = "Historical certificates issued by this practitioner (immutable snapshots).",
                icon = Icons.Rounded.History,
            ) {
                if (doctorCertificates.isEmpty()) {
                    Text(
                        text = "No issued certificates recorded for this practitioner yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    doctorCertificates.forEach { cert ->
                        val issuedDate = Instant.ofEpochMilli(cert.issuedAt)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(dateFormatter)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, ext.subtleBorder),
                            onClick = { onOpenCertificate(cert.id) },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = cert.certificateNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.interactiveAccent,
                                    )
                                    CertQStatusBadge(
                                        label = cert.status.label,
                                        tone = when (cert.status) {
                                            CertificateLifecycleStatus.ISSUED -> StatusBadgeTone.ENABLED
                                            CertificateLifecycleStatus.VOIDED -> StatusBadgeTone.DISABLED
                                            else -> StatusBadgeTone.UNAVAILABLE
                                        },
                                    )
                                }
                                Text(
                                    text = "${cert.certificateType.displayName} · ${cert.patientName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${cert.instituteName} · $issuedDate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                }
            }

            // Lifecycle actions
            if (doc.isArchived) {
                BentoPrimaryButton(
                    text = "Restore Doctor",
                    onClick = { viewModel.restoreDoctor(doc.id) },
                    leadingIcon = Icons.Rounded.Restore,
                )
            } else {
                BentoSecondaryButton(
                    text = if (doc.isActive) "Deactivate Doctor" else "Activate Doctor",
                    onClick = { viewModel.setDoctorActiveStatus(doc.id, !doc.isActive) },
                )
                BentoSecondaryButton(
                    text = "Archive Doctor",
                    onClick = { showArchiveDialog = true },
                    leadingIcon = Icons.Rounded.Archive,
                )
            }
            if (data.canHardDelete) {
                CertQGhostButton(
                    text = "Delete Unused Doctor",
                    onClick = { showDeleteDialog = true },
                    leadingIcon = Icons.Rounded.DeleteOutline,
                )
            }
            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    pendingDraftSwitch?.let { prompt ->
        BentoConfirmationDialog(
            title = "Switch Active Doctor?",
            message = "You have ${prompt.draftCount} unfinished draft(s) under ${DoctorNameFormatter.formatDisplayName(prompt.currentDoctorName)}. Existing drafts remain linked to their original practitioner.",
            confirmText = "Switch Doctor",
            onConfirm = {
                viewModel.confirmSetActiveDoctor(prompt.targetDoctorId, prompt.targetDoctorName)
                pendingDraftSwitch = null
            },
            onDismiss = { pendingDraftSwitch = null },
        )
    }

    if (showArchiveDialog) {
        BentoConfirmationDialog(
            title = "Archive Doctor?",
            message = "Archiving hides this practitioner from new workflows while preserving all historical certificates.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveDoctor(doctorId)
                showArchiveDialog = false
            },
            onDismiss = { showArchiveDialog = false },
        )
    }

    if (showDeleteDialog) {
        BentoConfirmationDialog(
            title = "Delete Unused Doctor?",
            message = "This doctor has no linked certificates or associations. Permanently delete this profile?",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteDoctorIfSafe(doctorId)
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
fun DoctorAssociationScreen(
    fixedDoctorId: Long?,
    fixedInstituteId: Long?,
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
) {
    val doctors by viewModel.doctors.collectAsStateWithLifecycle()
    val institutes by viewModel.activeInstitutes.collectAsStateWithLifecycle()
    var selectedDoctorId by rememberSaveable { mutableStateOf(fixedDoctorId) }
    var selectedInstituteId by rememberSaveable { mutableStateOf(fixedInstituteId) }
    var selectedDepartmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isPrimary by rememberSaveable { mutableStateOf(false) }

    val departments by (selectedInstituteId?.let { viewModel.observeDepartmentsForInstitute(it) } ?: flowOf(emptyList()))
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                DoctorUiEvent.SavedAndNavigateBack -> onBack()
                is DoctorUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Associate Doctor",
                subtitle = "Link practitioner to institute and optional department",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = "Save Association",
                primaryEnabled = selectedDoctorId != null && selectedInstituteId != null,
                onPrimaryClick = {
                    val dId = selectedDoctorId ?: return@BentoActionDock
                    val iId = selectedInstituteId ?: return@BentoActionDock
                    viewModel.saveAssociation(dId, iId, selectedDepartmentId, isPrimary)
                },
                secondaryText = "Cancel",
                onSecondaryClick = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.bentoGap),
        ) {
            BentoCard(
                eyebrow = "Practice Assignment",
                title = "Doctor, Institute & Department",
                icon = Icons.Rounded.AccountTree,
            ) {
                val selectedDoc = doctors.firstOrNull { it.id == selectedDoctorId }
                BentoDropdownField(
                    label = "Doctor",
                    selectedText = selectedDoc?.let { DoctorNameFormatter.formatDisplayName(it.fullName) } ?: "Select doctor",
                    options = doctors,
                    optionLabel = { "${DoctorNameFormatter.formatDisplayName(it.fullName)} (${it.qualification})" },
                    onSelect = { selectedDoctorId = it.id },
                    enabled = fixedDoctorId == null,
                )

                val selectedInst = institutes.firstOrNull { it.id == selectedInstituteId }
                BentoDropdownField(
                    label = "Institute",
                    selectedText = selectedInst?.name ?: "Select institute",
                    options = institutes,
                    optionLabel = { it.name },
                    onSelect = {
                        selectedInstituteId = it.id
                        selectedDepartmentId = null
                    },
                    enabled = fixedInstituteId == null,
                )

                if (selectedInstituteId != null) {
                    val selectedDept = departments.firstOrNull { it.id == selectedDepartmentId }
                    val deptOptions: List<DepartmentEntity?> = listOf(null) + departments
                    BentoDropdownField(
                        label = "Department (Optional)",
                        selectedText = selectedDept?.name ?: "No department (General)",
                        options = deptOptions,
                        optionLabel = { it?.name ?: "No department (General)" },
                        onSelect = { selectedDepartmentId = it?.id },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Set as Primary Institute",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(checked = isPrimary, onCheckedChange = { isPrimary = it })
                }
            }
        }
    }
}
