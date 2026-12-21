package com.certq.feature.organization

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.pdf.InstituteAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.repository.ActiveInstituteState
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
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstituteListScreen(
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onAddInstitute: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onEditInstitute: (Long) -> Unit,
) {
    val institutes by viewModel.institutes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.instituteSearchQuery.collectAsStateWithLifecycle()
    val activeState by viewModel.activeInstituteState.collectAsStateWithLifecycle()
    val activeId = (activeState as? ActiveInstituteState.Active)?.institute?.id
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDraftSwitch by remember { mutableStateOf<OrganizationUiEvent.ConfirmDraftSwitch?>(null) }
    var pendingArchive by remember { mutableStateOf<InstituteEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is OrganizationUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is OrganizationUiEvent.ConfirmDraftSwitch -> pendingDraftSwitch = event
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Institutes", style = MaterialTheme.typography.titleLarge) },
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
                onValueChange = viewModel::updateInstituteSearch,
                label = "Search institutes",
                imeAction = ImeAction.Done,
            )

            if (activeState is ActiveInstituteState.Unavailable) {
                CertQInfoPanel(
                    title = "Active Institute Unavailable",
                    body = "The previously selected institute is archived or missing. Select an active institute below.",
                    tone = InfoPanelTone.WARNING,
                )
            }

            if (institutes.isEmpty()) {
                Box(modifier = Modifier.weight(1f)) {
                    CertQEmptyState(
                        title = if (searchQuery.isBlank()) "No Institutes Configured" else "No Matching Institutes",
                        body = if (searchQuery.isBlank()) {
                            "Add a clinic, hospital, or solo practice to associate doctors, departments, and certificates."
                        } else {
                            "Try a different name, address, or contact number."
                        },
                        icon = Icons.Rounded.Business,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                ) {
                    item { HorizontalDivider(color = ext.subtleBorder) }
                    items(institutes.size, key = { institutes[it].id }) { index ->
                        val institute = institutes[index]
                        val isCurrentActive = institute.id == activeId
                        Column {
                            CertQListRow(
                                title = institute.name,
                                subtitle = buildString {
                                    append(institute.address)
                                    append(" · ")
                                    append(institute.contactNumber)
                                    if (isCurrentActive) append(" · Active")
                                },
                                leadingIcon = Icons.Rounded.LocalHospital,
                                overflowActions = listOfNotNull(
                                    if (!isCurrentActive) {
                                        CertQOverflowAction("Set as Active") {
                                            viewModel.requestSetActiveInstitute(institute)
                                        }
                                    } else {
                                        null
                                    },
                                    CertQOverflowAction("View Details") { onOpenDetails(institute.id) },
                                    CertQOverflowAction("Edit") { onEditInstitute(institute.id) },
                                    CertQOverflowAction("Archive") { pendingArchive = institute },
                                ),
                                onClick = { onOpenDetails(institute.id) },
                                showDivider = true,
                            )
                        }
                    }
                }
            }

            CertQPrimaryButton(
                text = "Add Institute",
                onClick = onAddInstitute,
                leadingIcon = Icons.Rounded.Add,
            )
        }
    }

    pendingDraftSwitch?.let { prompt ->
        AlertDialog(
            onDismissRequest = { pendingDraftSwitch = null },
            title = { Text("Switch Active Institute?") },
            text = {
                Text(
                    "You have ${prompt.draftCount} unfinished certificate draft(s) under ${prompt.currentInstituteName}. Existing drafts will remain linked to their original institute, and new certificates will use ${prompt.targetInstituteName}.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmSetActiveInstitute(prompt.targetInstituteId, prompt.targetInstituteName)
                        pendingDraftSwitch = null
                    },
                ) {
                    Text("Switch Institute")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDraftSwitch = null }) { Text("Cancel") }
            },
        )
    }

    pendingArchive?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text("Archive ${target.name}?") },
            text = {
                Text("Archiving hides this institute from new workflows while preserving all previously issued certificates and historical records.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveInstitute(target.id)
                        pendingArchive = null
                    },
                ) {
                    Text("Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchive = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditInstituteScreen(
    instituteId: Long?,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val errors by viewModel.instituteErrors.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var loaded by rememberSaveable { mutableStateOf(instituteId == null) }
    var name by rememberSaveable { mutableStateOf("") }
    var streetAddressLine1 by rememberSaveable { mutableStateOf("") }
    var streetAddressLine2 by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var stateOrProvince by rememberSaveable { mutableStateOf("") }
    var postalCode by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("India") }
    var contact by rememberSaveable { mutableStateOf("") }
    var hfrId by rememberSaveable { mutableStateOf("") }
    var ceaNumber by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var website by rememberSaveable { mutableStateOf("") }
    var logoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var customHeaderPath by rememberSaveable { mutableStateOf<String?>(null) }
    var letterheadId by rememberSaveable { mutableStateOf(LetterheadDesign.CLINICAL_BLUE.id) }

    LaunchedEffect(instituteId) {
        viewModel.resetInstituteErrors()
        if (instituteId != null && !loaded) {
            viewModel.loadInstitute(instituteId)?.let { existing ->
                name = existing.name
                streetAddressLine1 = existing.streetAddressLine1.ifBlank { existing.address }
                streetAddressLine2 = existing.streetAddressLine2 ?: ""
                city = existing.city
                stateOrProvince = existing.stateOrProvince
                postalCode = existing.postalCode
                country = existing.country.ifBlank { "India" }
                contact = existing.contactNumber
                hfrId = existing.hfrId ?: ""
                ceaNumber = existing.ceaNumber ?: ""
                email = existing.email ?: ""
                website = existing.website ?: ""
                logoPath = existing.logoPath
                customHeaderPath = existing.customHeaderPath
                letterheadId = LetterheadDesign.fromId(existing.letterheadId).id
            }
            loaded = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is OrganizationUiEvent.SavedAndNavigateBack) {
                onBack()
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importFromUri(context, uri, InstituteAssetKind.LOGO)
                .onSuccess { logoPath = it }
                .onFailure { err ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(err.message ?: "Invalid logo image.")
                    }
                }
        }
    }
    val headerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importFromUri(context, uri, InstituteAssetKind.CUSTOM_HEADER)
                .onSuccess { customHeaderPath = it }
                .onFailure { err ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(err.message ?: "Invalid custom header image.")
                    }
                }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (instituteId == null) "Add Institute" else "Edit Institute",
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
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Mandatory Information", style = MaterialTheme.typography.titleMedium)
                    CertQFormTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(name = true)
                        },
                        label = "Institute / Clinic Name *",
                        errorMessage = errors.nameError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = streetAddressLine1,
                        onValueChange = {
                            streetAddressLine1 = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(line1 = true)
                        },
                        label = "Street Address Line 1 *",
                        errorMessage = errors.streetAddressLine1Error,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = streetAddressLine2,
                        onValueChange = { streetAddressLine2 = it },
                        label = "Street Address Line 2 (Optional)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = city,
                        onValueChange = {
                            city = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(city = true)
                        },
                        label = "City *",
                        errorMessage = errors.cityError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = stateOrProvince,
                        onValueChange = {
                            stateOrProvince = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(state = true)
                        },
                        label = "State / Province *",
                        errorMessage = errors.stateOrProvinceError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = postalCode,
                        onValueChange = {
                            postalCode = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(postal = true)
                        },
                        label = "Postal / ZIP Code *",
                        errorMessage = errors.postalCodeError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = country,
                        onValueChange = {
                            country = it
                            if (it.isNotBlank()) viewModel.clearInstituteFieldError(country = true)
                        },
                        label = "Country *",
                        errorMessage = errors.countryError,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = contact,
                        onValueChange = {
                            contact = it
                            if (it.count { ch -> ch.isDigit() } >= 6) {
                                viewModel.clearInstituteFieldError(contact = true)
                            }
                        },
                        label = "Primary Contact Number *",
                        errorMessage = errors.contactError,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Optional Registration & Contact", style = MaterialTheme.typography.titleMedium)
                    CertQFormTextField(
                        value = hfrId,
                        onValueChange = { hfrId = it },
                        label = "ABDM HFR ID (Optional)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = ceaNumber,
                        onValueChange = { ceaNumber = it },
                        label = "CEA Registration Number (Optional)",
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            viewModel.clearInstituteFieldError(email = true)
                        },
                        label = "Email (Optional)",
                        errorMessage = errors.emailError,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Email,
                    )
                    CertQFormTextField(
                        value = website,
                        onValueChange = {
                            website = it
                            viewModel.clearInstituteFieldError(website = true)
                        },
                        label = "Website (Optional)",
                        errorMessage = errors.websiteError,
                        imeAction = ImeAction.Done,
                        keyboardType = KeyboardType.Uri,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("PDF Letterhead Design", style = MaterialTheme.typography.titleMedium)
                    LetterheadDesign.entries.forEach { design ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { letterheadId = design.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = letterheadId == design.id,
                                onClick = { letterheadId = design.id },
                            )
                            Column(modifier = Modifier.padding(start = CertQSpacing.small)) {
                                Text(text = design.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = design.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text("Optional Branding Assets (PNG/JPEG, max 5 MB)", style = MaterialTheme.typography.titleMedium)
                    AssetPickerRow(
                        label = "Institute Logo",
                        path = logoPath,
                        onPick = { logoPicker.launch("image/*") },
                        onClear = { logoPath = null },
                        mutedColor = ext.mutedText,
                    )
                    AssetPickerRow(
                        label = "Custom Letterhead Header",
                        path = customHeaderPath,
                        onPick = { headerPicker.launch("image/*") },
                        onClear = { customHeaderPath = null },
                        mutedColor = ext.mutedText,
                    )
                }

                CertQPrimaryButton(
                    text = if (instituteId == null) "Save Institute" else "Save Changes",
                    onClick = {
                        viewModel.saveInstitute(
                            existingId = instituteId,
                            name = name,
                            contactNumber = contact,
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
                    },
                )
            }
        }
    }
}

@Composable
private fun AssetPickerRow(
    label: String,
    path: String?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    mutedColor: androidx.compose.ui.graphics.Color,
) {
    val context = LocalContext.current
    val thumbnail = remember(path) { InstituteMediaAssetManager.decodeThumbnail(context, path) }
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = "$label preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(48.dp),
                    )
                }
                Column {
                    Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = when {
                            path == null -> "Not selected"
                            thumbnail != null -> "Selected (${File(path).name})"
                            else -> "Asset unavailable (${File(path).name})"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                if (path != null) {
                    CertQGhostButton(text = "Remove", onClick = onClear)
                }
                CertQGhostButton(
                    text = if (path != null) "Change" else "Choose",
                    onClick = onPick,
                    leadingIcon = Icons.Rounded.Image,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstituteDetailsScreen(
    instituteId: Long,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onEditInstitute: (Long) -> Unit,
    onManageDepartments: (Long) -> Unit,
    onAddDepartment: (Long) -> Unit,
    onAssignDoctor: (Long) -> Unit,
    onOpenDoctor: (Long) -> Unit,
) {
    val details by viewModel.observeInstituteDetails(instituteId).collectAsStateWithLifecycle(initialValue = null)
    val activeState by viewModel.activeInstituteState.collectAsStateWithLifecycle()
    val activeId = (activeState as? ActiveInstituteState.Active)?.institute?.id
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDraftSwitch by remember { mutableStateOf<OrganizationUiEvent.ConfirmDraftSwitch?>(null) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is OrganizationUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is OrganizationUiEvent.ConfirmDraftSwitch -> pendingDraftSwitch = event
                OrganizationUiEvent.DeletedAndNavigateBack -> onBack()
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Institute Details", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditInstitute(instituteId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Institute")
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
                    title = "Institute Not Found",
                    body = "This institute record is unavailable.",
                    icon = Icons.Rounded.Business,
                )
            }
            return@Scaffold
        }

        val inst = data.institute
        val isCurrentActive = inst.id == activeId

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
                    Text(text = inst.name, style = MaterialTheme.typography.titleLarge)
                    CertQStatusBadge(
                        label = when {
                            inst.isArchived -> "Archived"
                            isCurrentActive -> "Active"
                            else -> "Inactive"
                        },
                        tone = when {
                            inst.isArchived -> StatusBadgeTone.DISABLED
                            isCurrentActive -> StatusBadgeTone.ENABLED
                            else -> StatusBadgeTone.UNAVAILABLE
                        },
                    )
                }
                HorizontalDivider(color = ext.subtleBorder)
                Text(text = inst.address, style = MaterialTheme.typography.bodyLarge)
                Text(text = "Contact: ${inst.contactNumber}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                if (!inst.email.isNullOrBlank()) {
                    Text(text = "Email: ${inst.email}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!inst.website.isNullOrBlank()) {
                    Text(text = "Website: ${inst.website}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!inst.hfrId.isNullOrBlank()) {
                    Text(text = "HFR ID: ${inst.hfrId}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                if (!inst.ceaNumber.isNullOrBlank()) {
                    Text(text = "CEA Reg: ${inst.ceaNumber}", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                }
                Text(
                    text = "PDF Letterhead: ${LetterheadDesign.fromId(inst.letterheadId).displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
            }

            if (!inst.isArchived && !isCurrentActive) {
                CertQPrimaryButton(
                    text = "Set as Active Institute",
                    onClick = { viewModel.requestSetActiveInstitute(inst) },
                )
            }

            // Departments Section
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Departments (${data.departments.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Row {
                        CertQGhostButton(text = "Add", onClick = { onAddDepartment(inst.id) })
                        CertQGhostButton(text = "Manage", onClick = { onManageDepartments(inst.id) })
                    }
                }
                HorizontalDivider(color = ext.subtleBorder)
                if (data.departments.isEmpty()) {
                    Text(
                        text = "No departments created (departments are optional for solo practitioners and small clinics).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.departments.forEachIndexed { idx, dept ->
                        CertQListRow(
                            title = dept.name,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            showDivider = idx < data.departments.lastIndex,
                        )
                    }
                }
            }

            // Associated Doctors Section
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Associated Doctors (${data.doctors.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    CertQGhostButton(text = "Assign", onClick = { onAssignDoctor(inst.id) })
                }
                HorizontalDivider(color = ext.subtleBorder)
                if (data.doctors.isEmpty()) {
                    Text(
                        text = "No doctors associated with this institute yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.doctors.forEachIndexed { idx, doctor ->
                        val assoc = data.associations.firstOrNull { it.doctorId == doctor.id }
                        val deptName = assoc?.departmentId?.let { dId ->
                            data.departments.firstOrNull { it.id == dId }?.name
                        }
                        CertQListRow(
                            title = doctor.fullName,
                            subtitle = buildString {
                                append(doctor.qualification)
                                if (deptName != null) append(" · $deptName")
                            },
                            leadingIcon = Icons.Rounded.Person,
                            onClick = { onOpenDoctor(doctor.id) },
                            showDivider = idx < data.doctors.lastIndex,
                        )
                    }
                }
            }

            if (!inst.isArchived) {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertQSecondaryButton(
                        text = "Archive Institute",
                        onClick = { showArchiveDialog = true },
                    )
                    if (data.canHardDelete) {
                        CertQGhostButton(
                            text = "Delete Unused Institute",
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
            title = { Text("Switch Active Institute?") },
            text = {
                Text(
                    "You have ${prompt.draftCount} unfinished certificate draft(s) under ${prompt.currentInstituteName}. Existing drafts remain with their original institute.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmSetActiveInstitute(prompt.targetInstituteId, prompt.targetInstituteName)
                        pendingDraftSwitch = null
                    },
                ) {
                    Text("Switch Institute")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDraftSwitch = null }) { Text("Cancel") }
            },
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Archive Institute?") },
            text = { Text("Archiving hides this institute from new certificates while preserving historical records.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveInstitute(instituteId)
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
            title = { Text("Delete Institute?") },
            text = { Text("This institute has no linked certificates, departments, or doctors and can be safely deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteInstituteIfSafe(instituteId)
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
fun DepartmentListScreen(
    instituteId: Long,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onAddDepartment: () -> Unit,
    onEditDepartment: (Long) -> Unit,
) {
    val departments by viewModel.observeDepartments(instituteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val searchQuery by viewModel.departmentSearchQuery.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingArchive by remember { mutableStateOf<DepartmentEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is OrganizationUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Departments", style = MaterialTheme.typography.titleLarge) },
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
                onValueChange = viewModel::updateDepartmentSearch,
                label = "Search departments",
                imeAction = ImeAction.Done,
            )

            if (departments.isEmpty()) {
                Box(modifier = Modifier.weight(1f)) {
                    CertQEmptyState(
                        title = if (searchQuery.isBlank()) "No Departments" else "No Matching Departments",
                        body = "Departments are optional. Add departments such as General Medicine or Paediatrics when needed.",
                        icon = Icons.Rounded.FolderOpen,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item { HorizontalDivider(color = ext.subtleBorder) }
                    items(departments.size, key = { departments[it].id }) { idx ->
                        val dept = departments[idx]
                        CertQListRow(
                            title = dept.name,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            overflowActions = listOf(
                                CertQOverflowAction("Edit") { onEditDepartment(dept.id) },
                                CertQOverflowAction("Archive") { pendingArchive = dept },
                                CertQOverflowAction("Delete (if unused)") {
                                    viewModel.deleteDepartmentIfSafe(dept.id)
                                },
                            ),
                            onClick = { onEditDepartment(dept.id) },
                            showDivider = true,
                        )
                    }
                }
            }

            CertQPrimaryButton(
                text = "Add Department",
                onClick = onAddDepartment,
                leadingIcon = Icons.Rounded.Add,
            )
        }
    }

    pendingArchive?.let { dept ->
        AlertDialog(
            onDismissRequest = { pendingArchive = null },
            title = { Text("Archive ${dept.name}?") },
            text = { Text("Archiving hides this department from new assignments while preserving historical certificate snapshots.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveDepartment(dept.id)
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
fun AddEditDepartmentScreen(
    instituteId: Long,
    departmentId: Long?,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
) {
    val errors by viewModel.departmentErrors.collectAsStateWithLifecycle()
    var loaded by rememberSaveable { mutableStateOf(departmentId == null) }
    var name by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(departmentId) {
        viewModel.resetDepartmentErrors()
        if (departmentId != null && !loaded) {
            viewModel.loadDepartment(departmentId)?.let { existing ->
                name = existing.name
            }
            loaded = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is OrganizationUiEvent.SavedAndNavigateBack) {
                onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (departmentId == null) "Add Department" else "Edit Department",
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
                CertQFormTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viewModel.resetDepartmentErrors()
                    },
                    label = "Department Name *",
                    errorMessage = errors.nameError,
                    supportingHint = "Examples: General Medicine, Paediatrics, Orthopaedics",
                    imeAction = ImeAction.Done,
                )

                Spacer(modifier = Modifier.height(CertQSpacing.small))

                CertQPrimaryButton(
                    text = if (departmentId == null) "Save Department" else "Save Changes",
                    onClick = { viewModel.saveDepartment(instituteId, departmentId, name) },
                )
            }
        }
    }
}
