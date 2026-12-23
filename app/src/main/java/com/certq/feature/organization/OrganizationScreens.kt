package com.certq.feature.organization

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.designsystem.component.BentoActionDock
import com.certq.core.designsystem.component.BentoCard
import com.certq.core.designsystem.component.BentoConfirmationDialog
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
import com.certq.core.designsystem.component.BentoTopBar
import com.certq.core.designsystem.component.BentoTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.AddressFormatter
import com.certq.core.domain.model.DoctorNameFormatter
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.model.StructuredAddress
import com.certq.core.pdf.InstituteAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class OrganizationListTab(val label: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived"),
}

@Composable
fun InstituteListScreen(
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onAddInstitute: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onEditInstitute: (Long) -> Unit,
) {
    val institutes by viewModel.institutes.collectAsStateWithLifecycle()
    val archivedInstitutes by viewModel.archivedInstitutes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.instituteSearchQuery.collectAsStateWithLifecycle()
    val activeState by viewModel.activeInstituteState.collectAsStateWithLifecycle()
    val activeId = (activeState as? ActiveInstituteState.Active)?.institute?.id
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(OrganizationListTab.ACTIVE) }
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

    val displayed = if (selectedTab == OrganizationListTab.ACTIVE) {
        institutes
    } else {
        val q = searchQuery.trim()
        if (q.isEmpty()) archivedInstitutes
        else archivedInstitutes.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.city.contains(q, ignoreCase = true) ||
                it.contactNumber.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Institutes",
                subtitle = "Clinics, hospitals, and solo practices",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = "Add Institute",
                onPrimaryClick = onAddInstitute,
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
            item(key = "institute_search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoSearchField(
                        query = searchQuery,
                        onQueryChange = viewModel::updateInstituteSearch,
                        placeholder = "Search institutes by name, city, or phone",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrganizationListTab.entries.forEach { tab ->
                            val count = if (tab == OrganizationListTab.ACTIVE) institutes.size else archivedInstitutes.size
                            BentoFilterChip(
                                label = "${tab.label} ($count)",
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                            )
                        }
                    }
                }
            }

            if (activeState is ActiveInstituteState.Unavailable) {
                item(key = "active_institute_unavailable") {
                    CertQInfoPanel(
                        title = "Active Institute Unavailable",
                        body = "The previously selected institute is archived or missing. Select an active institute below.",
                        tone = InfoPanelTone.WARNING,
                    )
                }
            }

            if (displayed.isEmpty()) {
                item(key = "institute_empty_state") {
                    BentoEmptyState(
                        title = when {
                            selectedTab == OrganizationListTab.ARCHIVED -> "No Archived Institutes"
                            searchQuery.isBlank() -> "No Institutes Configured"
                            else -> "No Matching Institutes"
                        },
                        body = when {
                            selectedTab == OrganizationListTab.ARCHIVED ->
                                "Archived institutes appear here and can be restored without losing historical certificates."
                            searchQuery.isBlank() ->
                                "Add a clinic, hospital, or solo practice to associate doctors, departments, and certificates."
                            else ->
                                "Try a different name, city, or contact number."
                        },
                        icon = Icons.Rounded.Business,
                    )
                }
            } else {
                items(displayed, key = { it.id }) { institute ->
                    val isCurrentActive = institute.id == activeId
                    BentoCard(
                        onClick = { onOpenDetails(institute.id) },
                        containerColor = if (isCurrentActive) ext.heroSurface else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoIconContainer(icon = Icons.Rounded.LocalHospital)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = institute.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = AddressFormatter.formatCanonical(
                                        streetAddressLine1 = institute.streetAddressLine1.ifBlank { institute.address },
                                        streetAddressLine2 = institute.streetAddressLine2 ?: "",
                                        city = institute.city,
                                        stateOrProvince = institute.stateOrProvince,
                                        postalCode = institute.postalCode,
                                        country = institute.country,
                                        legacyFallback = institute.address,
                                    ).replace("\n", ", "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                            CertQStatusBadge(
                                label = when {
                                    institute.isArchived -> "Archived"
                                    isCurrentActive -> "Active"
                                    else -> "Inactive"
                                },
                                tone = when {
                                    institute.isArchived -> StatusBadgeTone.DISABLED
                                    isCurrentActive -> StatusBadgeTone.ENABLED
                                    else -> StatusBadgeTone.UNAVAILABLE
                                },
                            )
                        }

                        BentoResponsiveRow(
                            first = { mod ->
                                BentoKeyValueRow(
                                    label = "Contact",
                                    value = institute.contactNumber,
                                    modifier = mod,
                                )
                            },
                            second = { mod ->
                                BentoKeyValueRow(
                                    label = "Letterhead",
                                    value = LetterheadDesign.fromId(institute.letterheadId).displayName,
                                    modifier = mod,
                                )
                            },
                        )

                        HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!institute.isArchived && !isCurrentActive) {
                                CertQGhostButton(
                                    text = "Set Active",
                                    onClick = { viewModel.requestSetActiveInstitute(institute) },
                                    leadingIcon = Icons.Rounded.CheckCircle,
                                )
                            }
                            CertQGhostButton(
                                text = "Edit",
                                onClick = { onEditInstitute(institute.id) },
                                leadingIcon = Icons.Rounded.Edit,
                            )
                            if (institute.isArchived) {
                                CertQGhostButton(
                                    text = "Restore",
                                    onClick = { viewModel.restoreInstitute(institute.id) },
                                    leadingIcon = Icons.Rounded.Restore,
                                )
                            } else {
                                CertQGhostButton(
                                    text = "Archive",
                                    onClick = { pendingArchive = institute },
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
            title = "Switch Active Institute?",
            message = "You have ${prompt.draftCount} unfinished certificate draft(s) under ${prompt.currentInstituteName}. Existing drafts remain linked to their original institute, and new certificates will use ${prompt.targetInstituteName}.",
            confirmText = "Switch Institute",
            onConfirm = {
                viewModel.confirmSetActiveInstitute(prompt.targetInstituteId, prompt.targetInstituteName)
                pendingDraftSwitch = null
            },
            onDismiss = { pendingDraftSwitch = null },
        )
    }

    pendingArchive?.let { target ->
        BentoConfirmationDialog(
            title = "Archive ${target.name}?",
            message = "Archiving hides this institute from new workflows while preserving all previously issued certificates and historical records.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveInstitute(target.id)
                pendingArchive = null
            },
            onDismiss = { pendingArchive = null },
        )
    }
}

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
    var country by rememberSaveable { mutableStateOf(StructuredAddress.DEFAULT_COUNTRY) }
    var contact by rememberSaveable { mutableStateOf("") }
    var hfrId by rememberSaveable { mutableStateOf("") }
    var ceaNumber by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var website by rememberSaveable { mutableStateOf("") }
    var logoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var customHeaderPath by rememberSaveable { mutableStateOf<String?>(null) }
    var letterheadId by rememberSaveable { mutableIntStateOf(LetterheadDesign.CLINICAL_BLUE.id) }

    var optionalExpanded by rememberSaveable { mutableStateOf(false) }
    var brandingExpanded by rememberSaveable { mutableStateOf(false) }
    var assetValidationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showArchiveDialog by remember { mutableStateOf(false) }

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
                country = existing.country.ifBlank { StructuredAddress.DEFAULT_COUNTRY }
                contact = existing.contactNumber
                hfrId = existing.hfrId ?: ""
                ceaNumber = existing.ceaNumber ?: ""
                email = existing.email ?: ""
                website = existing.website ?: ""
                logoPath = existing.logoPath
                customHeaderPath = existing.customHeaderPath
                letterheadId = LetterheadDesign.fromId(existing.letterheadId).id
                if (!existing.hfrId.isNullOrBlank() || !existing.ceaNumber.isNullOrBlank() ||
                    !existing.email.isNullOrBlank() || !existing.website.isNullOrBlank()
                ) {
                    optionalExpanded = true
                }
                if (existing.logoPath != null || existing.customHeaderPath != null) {
                    brandingExpanded = true
                }
            }
            loaded = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                OrganizationUiEvent.SavedAndNavigateBack -> onBack()
                is OrganizationUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                else -> Unit
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importFromUri(context, uri, InstituteAssetKind.LOGO)
                .onSuccess {
                    logoPath = it
                    assetValidationError = null
                }
                .onFailure { err ->
                    val msg = err.message ?: "Invalid logo image."
                    assetValidationError = msg
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
        }
    }
    val headerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            InstituteMediaAssetManager.importFromUri(context, uri, InstituteAssetKind.CUSTOM_HEADER)
                .onSuccess {
                    customHeaderPath = it
                    assetValidationError = null
                }
                .onFailure { err ->
                    val msg = err.message ?: "Invalid custom letterhead header image."
                    assetValidationError = msg
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = if (instituteId == null) "Add Institute" else "Edit Institute",
                subtitle = "Clinic, hospital, or solo practice details",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = if (instituteId == null) "Save Institute" else "Save Changes",
                onPrimaryClick = {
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
            // 1. Institute Details Card (matches onboarding Institute Setup)
            BentoCard(
                eyebrow = "Practice Identity",
                title = "Institute Details",
                subtitle = "Appears on certificate letterheads and patient records.",
                icon = Icons.Rounded.LocalHospital,
            ) {
                BentoTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) viewModel.clearInstituteFieldError(name = true)
                    },
                    label = "Institute / Clinic Name",
                    placeholder = "Example: Sri Sai Medical Centre",
                    isRequired = true,
                    isValid = name.trim().isNotEmpty() && errors.nameError == null,
                    errorMessage = errors.nameError,
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                )
                BentoTextField(
                    value = streetAddressLine1,
                    onValueChange = {
                        streetAddressLine1 = it
                        if (it.isNotBlank()) viewModel.clearInstituteFieldError(line1 = true)
                    },
                    label = "Street Address Line 1",
                    placeholder = "Example: 42 Gandhi Road, Near Bus Stand",
                    isRequired = true,
                    isValid = streetAddressLine1.trim().isNotEmpty() && errors.streetAddressLine1Error == null,
                    errorMessage = errors.streetAddressLine1Error,
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                )
                BentoTextField(
                    value = streetAddressLine2,
                    onValueChange = { streetAddressLine2 = it },
                    label = "Street Address Line 2 (Optional)",
                    placeholder = "Landmark, floor, or block",
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                )
                BentoResponsiveRow(
                    first = { mod ->
                        BentoTextField(
                            value = city,
                            onValueChange = {
                                city = it
                                if (it.isNotBlank()) viewModel.clearInstituteFieldError(city = true)
                            },
                            label = "City",
                            isRequired = true,
                            isValid = city.trim().isNotEmpty() && errors.cityError == null,
                            errorMessage = errors.cityError,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                    second = { mod ->
                        BentoTextField(
                            value = stateOrProvince,
                            onValueChange = {
                                stateOrProvince = it
                                if (it.isNotBlank()) viewModel.clearInstituteFieldError(state = true)
                            },
                            label = "State / Province",
                            isRequired = true,
                            isValid = stateOrProvince.trim().isNotEmpty() && errors.stateOrProvinceError == null,
                            errorMessage = errors.stateOrProvinceError,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                )
                BentoResponsiveRow(
                    first = { mod ->
                        BentoTextField(
                            value = postalCode,
                            onValueChange = {
                                postalCode = it
                                if (it.isNotBlank()) viewModel.clearInstituteFieldError(postal = true)
                            },
                            label = "Postal / ZIP Code",
                            isRequired = true,
                            isValid = postalCode.trim().isNotEmpty() && errors.postalCodeError == null,
                            errorMessage = errors.postalCodeError,
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                    second = { mod ->
                        BentoTextField(
                            value = country,
                            onValueChange = {
                                country = it
                                if (it.isNotBlank()) viewModel.clearInstituteFieldError(country = true)
                            },
                            label = "Country",
                            isRequired = true,
                            isValid = country.trim().isNotEmpty() && errors.countryError == null,
                            errorMessage = errors.countryError,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                )
                BentoTextField(
                    value = contact,
                    onValueChange = {
                        contact = it
                        if (it.count { ch -> ch.isDigit() } >= 6) {
                            viewModel.clearInstituteFieldError(contact = true)
                        }
                    },
                    label = "Primary Contact Number",
                    placeholder = "Example: +91 98765 43210",
                    isRequired = true,
                    isValid = contact.count { it.isDigit() } >= 6 && errors.contactError == null,
                    errorMessage = errors.contactError,
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                )
            }

            // 2. Optional Registration & Contact Accordion
            BentoExpandableCard(
                title = "Optional Registration & Contact",
                subtitle = "HFR ID, Clinical Establishments Act registration, email, and website",
                icon = Icons.Rounded.Badge,
                expanded = optionalExpanded,
                onToggle = { optionalExpanded = !optionalExpanded },
            ) {
                BentoResponsiveRow(
                    first = { mod ->
                        BentoTextField(
                            value = hfrId,
                            onValueChange = { hfrId = it },
                            label = "ABDM HFR ID (Optional)",
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                    second = { mod ->
                        BentoTextField(
                            value = ceaNumber,
                            onValueChange = { ceaNumber = it },
                            label = "CEA Reg. Number (Optional)",
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                            modifier = mod,
                        )
                    },
                )
                BentoTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        viewModel.clearInstituteFieldError(email = true)
                    },
                    label = "Email (Optional)",
                    errorMessage = errors.emailError,
                    keyboardType = KeyboardType.Email,
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.Next,
                )
                BentoTextField(
                    value = website,
                    onValueChange = {
                        website = it
                        viewModel.clearInstituteFieldError(website = true)
                    },
                    label = "Website (Optional)",
                    errorMessage = errors.websiteError,
                    keyboardType = KeyboardType.Uri,
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.Done,
                )
            }

            // 3. PDF Letterhead Card
            BentoCard(
                eyebrow = "Document Styling",
                title = "PDF Letterhead",
                subtitle = "Applies to future certificates issued by this institute. Historical PDFs are never modified.",
                icon = Icons.Rounded.Description,
            ) {
                val selectedDesign = LetterheadDesign.fromId(letterheadId)
                BentoDropdownField(
                    label = "Letterhead Design",
                    selectedText = selectedDesign.displayName,
                    options = LetterheadDesign.entries,
                    optionLabel = { it.displayName },
                    optionSubtitle = { it.description },
                    onSelect = { letterheadId = it.id },
                    supportingText = selectedDesign.description,
                )
            }

            // 4. Optional Branding Assets Accordion
            BentoExpandableCard(
                title = "Optional Branding Assets",
                subtitle = "PNG or JPEG up to 10 MB per asset (PNG transparency preserved)",
                icon = Icons.Rounded.Image,
                expanded = brandingExpanded,
                onToggle = { brandingExpanded = !brandingExpanded },
            ) {
                if (!assetValidationError.isNullOrBlank()) {
                    BentoErrorBanner(message = assetValidationError!!)
                }
                BentoAssetUploadSection(
                    title = "Institute Logo",
                    recommendedDimensions = "Recommended: 1024×1024 px (square PNG with transparent background)",
                    path = logoPath,
                    onChoose = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = { logoPath = null },
                )
                HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))
                BentoAssetUploadSection(
                    title = "Custom Letterhead Header",
                    recommendedDimensions = "Recommended: 1600×600 px (wide banner PNG or JPEG)",
                    path = customHeaderPath,
                    onChoose = {
                        headerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = { customHeaderPath = null },
                )
            }

            if (instituteId != null) {
                BentoSecondaryButton(
                    text = "Archive Institute",
                    onClick = { showArchiveDialog = true },
                    leadingIcon = Icons.Rounded.Archive,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showArchiveDialog && instituteId != null) {
        BentoConfirmationDialog(
            title = "Archive Institute?",
            message = "Archiving hides this institute from new workflows while preserving all previously issued certificates and historical records.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveInstitute(instituteId)
                showArchiveDialog = false
                onBack()
            },
            onDismiss = { showArchiveDialog = false },
        )
    }
}

@Composable
internal fun BentoAssetUploadSection(
    title: String,
    recommendedDimensions: String,
    path: String?,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val ext = CertQTheme.colors
    val thumbnail = remember(path) { InstituteMediaAssetManager.decodeThumbnail(context, path) }
    val fileInfo = remember(path) {
        path?.let { File(it) }?.takeIf { it.exists() }?.let { file ->
            val kb = (file.length() / 1024.0).coerceAtLeast(1.0)
            val sizeText = if (kb >= 1024.0) {
                String.format(Locale.US, "%.2f MB", kb / 1024.0)
            } else {
                String.format(Locale.US, "%.0f KB", kb)
            }
            "${file.name} · $sizeText"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = recommendedDimensions,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, ext.subtleBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = "$title preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = fileInfo ?: if (path != null) "Asset unavailable" else "No image selected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fileInfo != null) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                )
                Text(
                    text = "PNG or JPEG · Max 10 MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.subtleText,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CertQGhostButton(
                text = if (path != null) "Replace" else "Choose Image",
                onClick = onChoose,
                leadingIcon = Icons.Rounded.Image,
            )
            if (path != null) {
                CertQGhostButton(
                    text = "Remove",
                    onClick = onRemove,
                    leadingIcon = Icons.Rounded.DeleteOutline,
                )
            }
        }
    }
}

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
    val context = LocalContext.current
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
            BentoTopBar(
                title = "Institute Details",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onEditInstitute(instituteId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Institute")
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
                    title = "Institute Not Found",
                    body = "This institute record is unavailable.",
                    icon = Icons.Rounded.Business,
                )
            }
            return@Scaffold
        }

        val inst = data.institute
        val isCurrentActive = inst.id == activeId
        val logoThumb = remember(inst.logoPath) { InstituteMediaAssetManager.decodeThumbnail(context, inst.logoPath) }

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
                    if (logoThumb != null) {
                        Image(
                            bitmap = logoThumb.asImageBitmap(),
                            contentDescription = "${inst.name} logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        BentoIconContainer(icon = Icons.Rounded.LocalHospital, size = 44.dp, iconSize = 22.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = inst.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = LetterheadDesign.fromId(inst.letterheadId).displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.interactiveAccent,
                        )
                    }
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

                HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))

                BentoKeyValueRow(
                    label = "Address",
                    value = AddressFormatter.formatCanonical(
                        streetAddressLine1 = inst.streetAddressLine1.ifBlank { inst.address },
                        streetAddressLine2 = inst.streetAddressLine2 ?: "",
                        city = inst.city,
                        stateOrProvince = inst.stateOrProvince,
                        postalCode = inst.postalCode,
                        country = inst.country,
                        legacyFallback = inst.address,
                    ),
                )

                BentoResponsiveRow(
                    first = { mod -> BentoKeyValueRow("Contact", inst.contactNumber, mod) },
                    second = { mod ->
                        BentoKeyValueRow(
                            "Email",
                            inst.email?.takeIf { it.isNotBlank() } ?: "Not specified",
                            mod,
                        )
                    },
                )

                if (!inst.hfrId.isNullOrBlank() || !inst.ceaNumber.isNullOrBlank()) {
                    BentoResponsiveRow(
                        first = { mod ->
                            BentoKeyValueRow("HFR ID", inst.hfrId?.takeIf { it.isNotBlank() } ?: "—", mod)
                        },
                        second = { mod ->
                            BentoKeyValueRow("CEA Reg.", inst.ceaNumber?.takeIf { it.isNotBlank() } ?: "—", mod)
                        },
                    )
                }
            }

            if (!inst.isArchived && !isCurrentActive) {
                BentoPrimaryButton(
                    text = "Set as Active Institute",
                    onClick = { viewModel.requestSetActiveInstitute(inst) },
                )
            }

            // Departments Card
            BentoCard(
                eyebrow = "Organization",
                title = "Departments (${data.departments.size})",
                icon = Icons.Rounded.AccountTree,
            ) {
                if (data.departments.isEmpty()) {
                    Text(
                        text = "No departments configured. Solo practices do not require departments.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.departments.forEach { dept ->
                        val docCount = data.associations.count { it.departmentId == dept.id && it.isActive }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, ext.subtleBorder),
                            onClick = { onManageDepartments(inst.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dept.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "$docCount doctor(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CertQGhostButton(text = "Add Department", onClick = { onAddDepartment(inst.id) }, leadingIcon = Icons.Rounded.Add)
                    CertQGhostButton(text = "Manage All", onClick = { onManageDepartments(inst.id) })
                }
            }

            // Associated Doctors Card
            BentoCard(
                eyebrow = "Practitioners",
                title = "Associated Doctors (${data.doctors.size})",
                icon = Icons.Rounded.Badge,
            ) {
                if (data.doctors.isEmpty()) {
                    Text(
                        text = "No doctors associated with this institute yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    data.doctors.forEach { doc ->
                        val deptName = data.associations
                            .firstOrNull { it.doctorId == doc.id }
                            ?.departmentId
                            ?.let { dId -> data.departments.firstOrNull { it.id == dId }?.name }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, ext.subtleBorder),
                            onClick = { onOpenDoctor(doc.id) },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${DoctorNameFormatter.formatDisplayName(doc.fullName)} · ${doc.qualification}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = buildString {
                                        append(doc.medicalCouncil)
                                        if (!deptName.isNullOrBlank()) append(" · $deptName")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                }
                CertQGhostButton(
                    text = "Assign Doctor",
                    onClick = { onAssignDoctor(inst.id) },
                    leadingIcon = Icons.Rounded.PersonAdd,
                )
            }

            // Lifecycle actions
            if (inst.isArchived) {
                BentoPrimaryButton(
                    text = "Restore Institute",
                    onClick = { viewModel.restoreInstitute(inst.id) },
                    leadingIcon = Icons.Rounded.Restore,
                )
            } else {
                BentoSecondaryButton(
                    text = "Archive Institute",
                    onClick = { showArchiveDialog = true },
                    leadingIcon = Icons.Rounded.Archive,
                )
            }
            if (data.canHardDelete) {
                CertQGhostButton(
                    text = "Delete Unused Institute",
                    onClick = { showDeleteDialog = true },
                    leadingIcon = Icons.Rounded.DeleteOutline,
                )
            }
            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    pendingDraftSwitch?.let { prompt ->
        BentoConfirmationDialog(
            title = "Switch Active Institute?",
            message = "You have ${prompt.draftCount} unfinished certificate draft(s) under ${prompt.currentInstituteName}. Existing drafts remain linked to their original institute.",
            confirmText = "Switch Institute",
            onConfirm = {
                viewModel.confirmSetActiveInstitute(prompt.targetInstituteId, prompt.targetInstituteName)
                pendingDraftSwitch = null
            },
            onDismiss = { pendingDraftSwitch = null },
        )
    }

    if (showArchiveDialog) {
        BentoConfirmationDialog(
            title = "Archive Institute?",
            message = "Archiving hides this institute from new workflows while preserving all historical certificates and snapshots.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveInstitute(instituteId)
                showArchiveDialog = false
            },
            onDismiss = { showArchiveDialog = false },
        )
    }

    if (showDeleteDialog) {
        BentoConfirmationDialog(
            title = "Delete Unused Institute?",
            message = "This institute has no linked certificates, departments, or doctor associations. Permanently delete it?",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteInstituteIfSafe(instituteId)
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
fun DepartmentListScreen(
    instituteId: Long,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onAddDepartment: () -> Unit,
    onEditDepartment: (Long) -> Unit,
) {
    val details by viewModel.observeInstituteDetails(instituteId).collectAsStateWithLifecycle(initialValue = null)
    val departments by viewModel.observeDepartments(instituteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val archivedDepartments by viewModel.observeArchivedDepartments(instituteId).collectAsStateWithLifecycle(initialValue = emptyList())
    val searchQuery by viewModel.departmentSearchQuery.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(OrganizationListTab.ACTIVE) }
    var selectedDepartmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingArchive by remember { mutableStateOf<DepartmentEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is OrganizationUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    // Department Details & Associated Doctors management view
    val selectedDept = selectedDepartmentId?.let { id ->
        (departments + archivedDepartments).firstOrNull { it.id == id }
    }
    val currentDetails = details
    if (selectedDept != null && currentDetails != null) {
        DepartmentDetailsContent(
            department = selectedDept,
            instituteDetails = currentDetails,
            viewModel = viewModel,
            onBack = { selectedDepartmentId = null },
            onEdit = { onEditDepartment(selectedDept.id) },
            onArchive = { pendingArchive = selectedDept },
        )
        pendingArchive?.let { dept ->
            BentoConfirmationDialog(
                title = "Archive ${dept.name}?",
                message = "Archiving hides this department from new assignments while preserving historical certificate snapshots.",
                confirmText = "Archive",
                isDestructive = true,
                onConfirm = {
                    viewModel.archiveDepartment(dept.id)
                    pendingArchive = null
                    selectedDepartmentId = null
                },
                onDismiss = { pendingArchive = null },
            )
        }
        return
    }

    val displayed = if (selectedTab == OrganizationListTab.ACTIVE) {
        departments
    } else {
        val q = searchQuery.trim()
        if (q.isEmpty()) archivedDepartments
        else archivedDepartments.filter { it.name.contains(q, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = "Departments",
                subtitle = details?.institute?.name ?: "Institute departments",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = "Add Department",
                onPrimaryClick = onAddDepartment,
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
            item(key = "dept_search_and_tabs") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoSearchField(
                        query = searchQuery,
                        onQueryChange = viewModel::updateDepartmentSearch,
                        placeholder = "Search departments",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrganizationListTab.entries.forEach { tab ->
                            val count = if (tab == OrganizationListTab.ACTIVE) departments.size else archivedDepartments.size
                            BentoFilterChip(
                                label = "${tab.label} ($count)",
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                            )
                        }
                    }
                }
            }

            if (displayed.isEmpty()) {
                item(key = "dept_empty_state") {
                    BentoEmptyState(
                        title = when {
                            selectedTab == OrganizationListTab.ARCHIVED -> "No Archived Departments"
                            searchQuery.isBlank() -> "No Departments"
                            else -> "No Matching Departments"
                        },
                        body = "Departments are optional. Add departments such as General Medicine or Paediatrics when needed.",
                        icon = Icons.Rounded.FolderOpen,
                    )
                }
            } else {
                items(displayed, key = { it.id }) { dept ->
                    val associatedDoctorIds = details?.associations
                        ?.filter { it.departmentId == dept.id && it.isActive }
                        ?.map { it.doctorId }
                        ?.toSet()
                        .orEmpty()
                    val associatedDoctors = details?.doctors
                        ?.filter { it.id in associatedDoctorIds }
                        .orEmpty()

                    BentoCard(onClick = { selectedDepartmentId = dept.id }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoIconContainer(icon = Icons.Rounded.AccountTree)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dept.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${details?.institute?.name ?: "Institute"} · ${associatedDoctors.size} doctor(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                            CertQStatusBadge(
                                label = if (dept.isArchived) "Archived" else "Active",
                                tone = if (dept.isArchived) StatusBadgeTone.DISABLED else StatusBadgeTone.ENABLED,
                            )
                        }

                        if (associatedDoctors.isNotEmpty()) {
                            Text(
                                text = associatedDoctors.take(3).joinToString(" · ") {
                                    DoctorNameFormatter.formatDisplayName(it.fullName)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.interactiveAccent,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CertQGhostButton(text = "Details", onClick = { selectedDepartmentId = dept.id })
                            CertQGhostButton(text = "Edit", onClick = { onEditDepartment(dept.id) }, leadingIcon = Icons.Rounded.Edit)
                            if (dept.isArchived) {
                                CertQGhostButton(
                                    text = "Restore",
                                    onClick = { viewModel.restoreDepartment(dept.id) },
                                    leadingIcon = Icons.Rounded.Restore,
                                )
                            } else {
                                CertQGhostButton(
                                    text = "Archive",
                                    onClick = { pendingArchive = dept },
                                    leadingIcon = Icons.Rounded.Archive,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingArchive?.let { dept ->
        BentoConfirmationDialog(
            title = "Archive ${dept.name}?",
            message = "Archiving hides this department from new assignments while preserving historical certificate snapshots.",
            confirmText = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.archiveDepartment(dept.id)
                pendingArchive = null
            },
            onDismiss = { pendingArchive = null },
        )
    }
}

@Composable
private fun DepartmentDetailsContent(
    department: DepartmentEntity,
    instituteDetails: com.certq.core.data.repository.InstituteDetailsData,
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
) {
    val ext = CertQTheme.colors
    val assignedDoctors = instituteDetails.doctors.filter { doc ->
        instituteDetails.associations.any {
            it.doctorId == doc.id && it.departmentId == department.id && it.isActive
        }
    }
    val assignableDoctors = instituteDetails.doctors.filter { doc ->
        instituteDetails.associations.any {
            it.doctorId == doc.id && it.departmentId != department.id && it.isActive
        }
    }

    Scaffold(
        topBar = {
            BentoTopBar(
                title = department.name,
                subtitle = instituteDetails.institute.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Department")
                    }
                },
            )
        },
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
            BentoCard(containerColor = ext.heroSurface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = department.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = instituteDetails.institute.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                    CertQStatusBadge(
                        label = if (department.isArchived) "Archived" else "Active",
                        tone = if (department.isArchived) StatusBadgeTone.DISABLED else StatusBadgeTone.ENABLED,
                    )
                }
                BentoKeyValueRow(
                    label = "Associated Doctors",
                    value = "${assignedDoctors.size} practitioner(s) in this department",
                )
            }

            BentoCard(
                eyebrow = "Department Roster",
                title = "Associated Doctors (${assignedDoctors.size})",
                icon = Icons.Rounded.Badge,
            ) {
                if (assignedDoctors.isEmpty()) {
                    Text(
                        text = "No doctors are currently assigned to ${department.name}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                } else {
                    assignedDoctors.forEach { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, ext.subtleBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = DoctorNameFormatter.formatDisplayName(doc.fullName),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = doc.qualification,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                )
                            }
                            CertQGhostButton(
                                text = "Remove",
                                onClick = {
                                    viewModel.assignDoctorToDepartment(
                                        doctorId = doc.id,
                                        instituteId = instituteDetails.institute.id,
                                        departmentId = null,
                                    )
                                },
                            )
                        }
                    }
                }

                if (!department.isArchived && assignableDoctors.isNotEmpty()) {
                    HorizontalDivider(color = ext.subtleBorder.copy(alpha = 0.6f))
                    BentoDropdownField<DoctorEntity>(
                        label = "Assign Doctor from ${instituteDetails.institute.name}",
                        selectedText = "",
                        options = assignableDoctors,
                        optionLabel = { "${DoctorNameFormatter.formatDisplayName(it.fullName)} (${it.qualification})" },
                        onSelect = { doc ->
                            viewModel.assignDoctorToDepartment(
                                doctorId = doc.id,
                                instituteId = instituteDetails.institute.id,
                                departmentId = department.id,
                            )
                        },
                        supportingText = "Only doctors associated with this institute can be assigned.",
                    )
                }
            }

            if (department.isArchived) {
                BentoPrimaryButton(
                    text = "Restore Department",
                    onClick = { viewModel.restoreDepartment(department.id) },
                    leadingIcon = Icons.Rounded.Restore,
                )
            } else {
                BentoSecondaryButton(
                    text = "Archive Department",
                    onClick = onArchive,
                    leadingIcon = Icons.Rounded.Archive,
                )
            }
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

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
            BentoTopBar(
                title = if (departmentId == null) "Add Department" else "Edit Department",
                subtitle = "Optional clinical department within the institute",
                onBack = onBack,
            )
        },
        bottomBar = {
            BentoActionDock(
                primaryText = if (departmentId == null) "Save Department" else "Save Changes",
                onPrimaryClick = { viewModel.saveDepartment(instituteId, departmentId, name) },
                secondaryText = "Cancel",
                onSecondaryClick = onBack,
            )
        },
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
            BentoCard(
                eyebrow = "Department Details",
                title = "Department Name",
                icon = Icons.Rounded.AccountTree,
            ) {
                BentoTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viewModel.resetDepartmentErrors()
                    },
                    label = "Department Name",
                    placeholder = "Example: General Medicine",
                    isRequired = true,
                    isValid = name.trim().isNotEmpty() && errors.nameError == null,
                    errorMessage = errors.nameError,
                    supportingText = "Examples: General Medicine, Paediatrics, Orthopaedics",
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                )
            }
        }
    }
}
