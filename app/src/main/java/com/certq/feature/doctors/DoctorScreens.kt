package com.certq.feature.doctors

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQEmptyState
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQListRow
import com.certq.core.designsystem.component.CertQOverflowAction
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.AuthorityStatus
import com.certq.core.domain.model.IndianMedicalCouncilDirectory
import com.certq.core.domain.model.SignatureMode
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorListScreen(
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
    onAddDoctor: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onEditDoctor: (Long) -> Unit,
) {
    val doctors by viewModel.doctors.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeState by viewModel.activeDoctorState.collectAsStateWithLifecycle()
    val activeDocId = (activeState as? ActiveDoctorState.Active)?.doctor?.id
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Doctors", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
        ) {
            CertQFormTextField(
                value = searchQuery,
                onValueChange = viewModel::updateSearch,
                label = "Search doctors by name, council, or reg. no.",
                imeAction = ImeAction.Done,
            )

            if (activeState is ActiveDoctorState.Unavailable) {
                CertQInfoPanel(
                    title = "Active Doctor Selection Required",
                    body = (activeState as ActiveDoctorState.Unavailable).reason,
                    tone = InfoPanelTone.WARNING,
                )
            }

            if (doctors.isEmpty()) {
                Box(modifier = Modifier.weight(1f)) {
                    CertQEmptyState(
                        title = if (searchQuery.isBlank()) "No Doctors Configured" else "No Matching Doctors",
                        body = "Add registered modern-medicine practitioners and associate them with clinics or hospitals.",
                        icon = Icons.Rounded.Person,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item { HorizontalDivider(color = ext.subtleBorder) }
                    items(doctors.size, key = { doctors[it].id }) { idx ->
                        val doc = doctors[idx]
                        val isCurrentActive = doc.id == activeDocId
                        CertQListRow(
                            title = doc.fullName,
                            subtitle = buildString {
                                append(doc.qualification)
                                append(" · ")
                                append(doc.medicalCouncil)
                                append(" · Reg: ")
                                append(doc.registrationNumber)
                                if (isCurrentActive) append(" · Active")
                                if (!doc.isActive) append(" · Deactivated")
                            },
                            leadingIcon = Icons.Rounded.Person,
                            overflowActions = listOfNotNull(
                                if (!isCurrentActive && doc.isActive) {
                                    CertQOverflowAction("Set as Active") { viewModel.requestSetActiveDoctor(doc) }
                                } else {
                                    null
                                },
                                CertQOverflowAction("View Details") { onOpenDetails(doc.id) },
                                CertQOverflowAction("Edit") { onEditDoctor(doc.id) },
                                CertQOverflowAction(if (doc.isActive) "Deactivate" else "Activate") {
                                    viewModel.setDoctorActiveStatus(doc.id, !doc.isActive)
                                },
                                CertQOverflowAction("Archive") { pendingArchive = doc },
                            ),
                            onClick = { onOpenDetails(doc.id) },
                            showDivider = true,
                        )
                    }
                }
            }

            CertQPrimaryButton(
                text = "Add Doctor",
                onClick = onAddDoctor,
                leadingIcon = Icons.Rounded.Add,
            )
        }
    }

    pendingDraftSwitch?.let { prompt ->
        AlertDialog(
            onDismissRequest = { pendingDraftSwitch = null },
            title = { Text("Switch Active Doctor?") },
            text = {
                Text(
                    "You have ${prompt.draftCount} unfinished certificate draft(s) for ${prompt.currentDoctorName}. Existing drafts retain their original doctor identity.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmSetActiveDoctor(prompt.targetDoctorId, prompt.targetDoctorName)
                        pendingDraftSwitch = null
                    },
                ) { Text("Switch Doctor") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDraftSwitch = null }) { Text("Cancel") }
            },
        )
    }

    pendingArchive?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text("Archive ${target.fullName}?") },
            text = {
                Text("Archiving hides this doctor from new certificates while preserving all historical certificate records.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveDoctor(target.id)
                        pendingArchive = null
                    },
                ) { Text("Archive") }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchive = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDoctorScreen(
    doctorId: Long?,
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val errors by viewModel.doctorErrors.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors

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
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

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
            }
            loaded = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DoctorUiEvent.SavedAndNavigateBack) {
                onBack()
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            photoPath = copyDoctorAsset(context, uri, "doctor_photo_${System.currentTimeMillis()}.png")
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
            TopAppBar(
                title = {
                    Text(
                        if (doctorId == null) "Add Doctor" else "Edit Doctor",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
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
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Mandatory Registration Details", style = MaterialTheme.typography.titleMedium)
                    CertQFormTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            if (it.isNotBlank()) viewModel.clearFieldError(fullName = true)
                        },
                        label = "Full Registered Name *",
                        errorMessage = errors.fullNameError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = qualification,
                        onValueChange = {
                            qualification = it
                            if (it.isNotBlank()) viewModel.clearFieldError(qualification = true)
                        },
                        label = "Qualification * (e.g., MBBS, MD)",
                        errorMessage = errors.qualificationError,
                        imeAction = ImeAction.Next,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                        Text(
                            text = "Medical Council / Registration Authority *",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (errors.medicalCouncilError != null) MaterialTheme.colorScheme.error else ext.mutedText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = medicalCouncil.ifBlank { "No council selected" },
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            CertQGhostButton(
                                text = if (medicalCouncil.isBlank()) "Select Council" else "Change",
                                onClick = { showCouncilPicker = true },
                                leadingIcon = Icons.Rounded.Badge,
                            )
                        }
                        if (errors.medicalCouncilError != null) {
                            Text(
                                text = errors.medicalCouncilError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    CertQFormTextField(
                        value = registrationNumber,
                        onValueChange = {
                            registrationNumber = it
                            if (it.isNotBlank()) viewModel.clearFieldError(regNo = true)
                        },
                        label = "Medical Registration Number *",
                        errorMessage = errors.registrationNumberError,
                        supportingHint = "Retained exactly as entered; CertQ does not perform online verification.",
                        imeAction = ImeAction.Next,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Optional Professional & Contact Details", style = MaterialTheme.typography.titleMedium)
                    CertQFormTextField(
                        value = specialization,
                        onValueChange = { specialization = it },
                        label = "Specialization (Optional)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = registrationDate,
                        onValueChange = { registrationDate = it },
                        label = "Registration Date (Optional, e.g., YYYY-MM-DD)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = hprId,
                        onValueChange = { hprId = it },
                        label = "ABDM HPR ID (Optional)",
                        supportingHint = "Healthcare Professionals Registry identifier (does not replace medical registration number).",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it },
                        label = "Contact Number (Optional)",
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                    CertQFormTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            viewModel.clearFieldError(email = true)
                        },
                        label = "Email (Optional)",
                        errorMessage = errors.emailError,
                        imeAction = ImeAction.Done,
                        keyboardType = KeyboardType.Email,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Photograph & Visual Signature", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Doctor Photograph (Optional)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (photoPath != null) "Selected (${File(photoPath!!).name})" else "Not selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText,
                            )
                        }
                        Row {
                            if (photoPath != null) {
                                CertQGhostButton(text = "Remove", onClick = { photoPath = null })
                            }
                            CertQGhostButton(
                                text = if (photoPath != null) "Change" else "Choose",
                                onClick = { photoPicker.launch("image/*") },
                                leadingIcon = Icons.Rounded.Image,
                            )
                        }
                    }

                    HorizontalDivider(color = ext.subtleBorder)
                    Text(
                        text = "Visual signatures are for document presentation and are not cryptographic digital signatures.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    SignatureMode.entries.forEach { mode ->
                        val isFuture = mode == SignatureMode.DRAW || mode == SignatureMode.IMPORT_IMAGE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = signatureMode == mode,
                                onClick = { signatureMode = mode },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                                if (isFuture) {
                                    CertQStatusBadge(
                                        label = "Future capability (preference saved)",
                                        tone = StatusBadgeTone.UNAVAILABLE,
                                    )
                                }
                            }
                        }
                    }
                }

                CertQPrimaryButton(
                    text = if (doctorId == null) "Save Doctor" else "Save Changes",
                    onClick = {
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
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalCouncilSelectorScreen(
    selectedCouncilId: String?,
    selectedCouncilName: String,
    onSelect: (id: String?, name: String) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var customEntry by rememberSaveable {
        mutableStateOf(
            if (selectedCouncilId == IndianMedicalCouncilDirectory.CUSTOM_ID ||
                (selectedCouncilId == null && selectedCouncilName.isNotBlank())
            ) {
                selectedCouncilName
            } else {
                ""
            },
        )
    }
    var customError by remember { mutableStateOf<String?>(null) }
    val grouped = remember(query) { IndianMedicalCouncilDirectory.groupedByStateOrUt(query) }
    val ext = CertQTheme.colors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Medical Council", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
        ) {
            CertQFormTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search council or State / UT",
                imeAction = ImeAction.Done,
            )

            Text(
                text = "Modern-medicine authorities (Directory v${IndianMedicalCouncilDirectory.DIRECTORY_VERSION}, reviewed ${IndianMedicalCouncilDirectory.LAST_REVIEWED_DATE}). Offline list — does not verify registration.",
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText,
            )

            LazyColumn(modifier = Modifier.weight(1f)) {
                grouped.forEach { (stateOrUt, items) ->
                    item(key = "header_$stateOrUt") {
                        Text(
                            text = stateOrUt,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = CertQSpacing.medium, bottom = CertQSpacing.fine),
                        )
                        HorizontalDivider(color = ext.subtleBorder)
                    }
                    items(items.size, key = { items[it].id }) { idx ->
                        val entry = items[idx]
                        val isSelected = entry.id == selectedCouncilId ||
                            (selectedCouncilId == null && entry.officialName.equals(selectedCouncilName, ignoreCase = true))
                        CertQListRow(
                            title = entry.officialName,
                            subtitle = buildString {
                                append(entry.category.label)
                                if (entry.status != AuthorityStatus.ACTIVE) {
                                    append(" · ${entry.status.label}")
                                }
                            },
                            leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                            onClick = { onSelect(entry.id, entry.officialName) },
                            showDivider = true,
                        )
                    }
                }

                item(key = "custom_authority") {
                    Column(
                        modifier = Modifier.padding(top = CertQSpacing.large),
                        verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                    ) {
                        Text("Custom / Other Authority", style = MaterialTheme.typography.titleMedium)
                        CertQFormTextField(
                            value = customEntry,
                            onValueChange = {
                                customEntry = it
                                customError = null
                            },
                            label = "Enter Custom Registration Authority",
                            errorMessage = customError,
                            imeAction = ImeAction.Done,
                        )
                        CertQSecondaryButton(
                            text = "Use Custom Authority",
                            onClick = {
                                val clean = customEntry.trim()
                                if (clean.isEmpty()) {
                                    customError = "Enter an authority name."
                                } else {
                                    onSelect(IndianMedicalCouncilDirectory.CUSTOM_ID, clean)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorDetailsScreen(
    doctorId: Long,
    viewModel: DoctorViewModel,
    onBack: () -> Unit,
    onEditDoctor: (Long) -> Unit,
    onAddAssociation: (Long) -> Unit,
) {
    val details by viewModel.observeDoctorDetails(doctorId).collectAsStateWithLifecycle(initialValue = null)
    val activeState by viewModel.activeDoctorState.collectAsStateWithLifecycle()
    val activeDocId = (activeState as? ActiveDoctorState.Active)?.doctor?.id
    val ext = CertQTheme.colors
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
            TopAppBar(
                title = { Text("Doctor Profile", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditDoctor(doctorId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Doctor")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val data = details
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(CertQSpacing.screenHorizontalMargin),
            ) {
                CertQEmptyState(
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    Text(text = doc.fullName, style = MaterialTheme.typography.titleLarge)
                    CertQStatusBadge(
                        label = when {
                            doc.isArchived -> "Archived"
                            !doc.isActive -> "Deactivated"
                            isCurrentActive -> "Active"
                            else -> "Available"
                        },
                        tone = when {
                            doc.isArchived || !doc.isActive -> StatusBadgeTone.DISABLED
                            isCurrentActive -> StatusBadgeTone.ENABLED
                            else -> StatusBadgeTone.UNAVAILABLE
                        },
                    )
                }
                HorizontalDivider(color = ext.subtleBorder)
                Text(text = doc.qualification, style = MaterialTheme.typography.bodyLarge)
                if (!doc.specialization.isNullOrBlank()) {
                    Text(text = "Specialization: ${doc.specialization}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                Text(text = "Authority: ${doc.medicalCouncil}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                Text(text = "Registration No.: ${doc.registrationNumber}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                if (!doc.registrationDate.isNullOrBlank()) {
                    Text(text = "Registration Date: ${doc.registrationDate}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!doc.hprId.isNullOrBlank()) {
                    Text(text = "ABDM HPR ID: ${doc.hprId}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!doc.contactNumber.isNullOrBlank()) {
                    Text(text = "Contact: ${doc.contactNumber}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!doc.email.isNullOrBlank()) {
                    Text(text = "Email: ${doc.email}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                Text(text = "Signature: $sigModeLabel", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
            }

            if (!doc.isArchived && doc.isActive && !isCurrentActive) {
                CertQPrimaryButton(
                    text = "Set as Active Doctor",
                    onClick = { viewModel.requestSetActiveDoctor(doc) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Associated Institutes (${data.associations.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    CertQGhostButton(text = "Associate", onClick = { onAddAssociation(doc.id) })
                }
                HorizontalDivider(color = ext.subtleBorder)
                if (data.associations.isEmpty()) {
                    Text(
                        text = "Not associated with any clinic or hospital yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.associations.forEachIndexed { idx, item ->
                        CertQListRow(
                            title = item.institute.name,
                            subtitle = buildString {
                                append(item.department?.name ?: "No department assigned")
                                if (!item.association.isActive) append(" · Inactive")
                            },
                            leadingIcon = Icons.Rounded.Business,
                            overflowActions = listOf(
                                CertQOverflowAction("Remove / Deactivate") {
                                    viewModel.removeAssociation(doc.id, item.institute.id)
                                },
                            ),
                            showDivider = idx < data.associations.lastIndex,
                        )
                    }
                }
            }

            if (!doc.isArchived) {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertQSecondaryButton(
                        text = if (doc.isActive) "Deactivate Doctor" else "Activate Doctor",
                        onClick = { viewModel.setDoctorActiveStatus(doc.id, !doc.isActive) },
                    )
                    CertQSecondaryButton(
                        text = "Archive Doctor",
                        onClick = { showArchiveDialog = true },
                    )
                    if (data.canHardDelete) {
                        CertQGhostButton(
                            text = "Delete Unused Doctor",
                            onClick = { showDeleteDialog = true },
                        )
                    }
                }
            }
        }
    }

    pendingDraftSwitch?.let { prompt ->
        AlertDialog(
            onDismissRequest = { pendingDraftSwitch = null },
            title = { Text("Switch Active Doctor?") },
            text = { Text("You have ${prompt.draftCount} unfinished draft(s) for ${prompt.currentDoctorName}.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmSetActiveDoctor(prompt.targetDoctorId, prompt.targetDoctorName)
                        pendingDraftSwitch = null
                    },
                ) { Text("Switch Doctor") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDraftSwitch = null }) { Text("Cancel") }
            },
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Archive Doctor?") },
            text = { Text("Archiving hides this doctor from new certificates while preserving historical records.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveDoctor(doctorId)
                        showArchiveDialog = false
                    },
                ) { Text("Archive") }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Doctor?") },
            text = { Text("This doctor has no linked certificates or associations and can be safely deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDoctorIfSafe(doctorId)
                        showDeleteDialog = false
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    val departments by (selectedInstituteId?.let { viewModel.observeDepartmentsForInstitute(it) }
        ?: kotlinx.coroutines.flow.flowOf(emptyList()))
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    val ext = CertQTheme.colors

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DoctorUiEvent.SavedAndNavigateBack -> onBack()
                is DoctorUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Doctor-Institute Association", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.large),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
        ) {
            if (fixedDoctorId == null) {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("1. Select Doctor *", style = MaterialTheme.typography.titleMedium)
                    doctors.forEach { doc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedDoctorId == doc.id,
                                onClick = { selectedDoctorId = doc.id },
                            )
                            Text("${doc.fullName} (${doc.qualification})", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (fixedInstituteId == null) {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Select Institute *", style = MaterialTheme.typography.titleMedium)
                    institutes.forEach { inst ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedInstituteId == inst.id,
                                onClick = {
                                    selectedInstituteId = inst.id
                                    selectedDepartmentId = null // Reset department on institute change
                                },
                            )
                            Text(inst.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (selectedInstituteId != null) {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Optional Department (within selected institute)", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedDepartmentId == null,
                            onClick = { selectedDepartmentId = null },
                        )
                        Text("No department", style = MaterialTheme.typography.bodyLarge, color = ext.mutedText)
                    }
                    departments.forEach { dept ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedDepartmentId == dept.id,
                                onClick = { selectedDepartmentId = dept.id },
                            )
                            Text(dept.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Set as primary institute for doctor", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isPrimary, onCheckedChange = { isPrimary = it })
            }

            Spacer(modifier = Modifier.height(CertQSpacing.small))

            CertQPrimaryButton(
                text = "Save Association",
                enabled = selectedDoctorId != null && selectedInstituteId != null,
                onClick = {
                    val dId = selectedDoctorId ?: return@CertQPrimaryButton
                    val iId = selectedInstituteId ?: return@CertQPrimaryButton
                    viewModel.saveAssociation(dId, iId, selectedDepartmentId, isPrimary)
                },
            )
        }
    }
}

private fun copyDoctorAsset(context: Context, uri: Uri, filename: String): String? {
    return runCatching {
        val dir = File(context.filesDir, "doctor_assets").apply { mkdirs() }
        val target = File(dir, filename)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.absolutePath
    }.getOrNull()
}
