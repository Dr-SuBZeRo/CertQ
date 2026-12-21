package com.certq.feature.patients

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.repository.PatientCertificateHistoryItem
import com.certq.core.data.repository.PatientFilter
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQEmptyState
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQListRow
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.validation.DobOrAgeMode
import com.certq.core.domain.validation.ParsedDobOrAge
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientGender
import com.certq.core.domain.validation.PatientTitle
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientListScreen(
    viewModel: PatientViewModel,
    onAddPatient: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    val patients by viewModel.patients.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PatientUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "Patients",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Offline local patient directory",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    CertQSecondaryButton(
                        text = "Register Patient",
                        onClick = onAddPatient,
                        leadingIcon = Icons.Rounded.Add,
                    )
                }
            }

            item {
                CertQFormTextField(
                    value = query,
                    onValueChange = viewModel::updateSearch,
                    label = "Search by name, contact, or patient ID",
                    imeAction = ImeAction.Search,
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                ) {
                    PatientFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { viewModel.updateFilter(option) },
                            label = { Text(option.label) },
                        )
                    }
                }
            }

            if (patients.isEmpty()) {
                item {
                    val emptyBody = when {
                        query.isNotBlank() -> "No patients match \"$query\" in the ${filter.label.lowercase(Locale.ROOT)} list."
                        filter == PatientFilter.ARCHIVED -> "No archived patients. Archived patients remain preserved with their certificate history."
                        else -> "No patients registered yet. Add a patient with Title, Name, DOB or Age, Primary Contact, and two Identification Marks."
                    }
                    CertQEmptyState(
                        title = if (query.isNotBlank()) "No Matching Patients" else "Local Patient Directory",
                        body = emptyBody,
                        icon = Icons.Rounded.People,
                    )
                }
            } else {
                itemsIndexed(patients, key = { _, item -> item.id }) { index, patient ->
                    val dobAgeSummary = PatientDobAgeHelper.formatDisplay(patient.dobOrAge)
                    val statusSuffix = if (patient.isArchived) " · Archived" else ""
                    CertQListRow(
                        title = "${patient.title} ${patient.fullName}".trim(),
                        subtitle = "${patient.primaryContact} · $dobAgeSummary$statusSuffix",
                        leadingIcon = Icons.Rounded.Person,
                        onClick = { onOpenDetails(patient.id) },
                        showDivider = index < patients.lastIndex,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 84.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditPatientScreen(
    patientId: Long?,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
    onOpenExistingPatient: (Long) -> Unit,
) {
    val errors by viewModel.errors.collectAsStateWithLifecycle()
    val duplicateMatches by viewModel.duplicateMatches.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var loaded by rememberSaveable(patientId) { mutableStateOf(patientId == null) }
    var selectedTitle by rememberSaveable(patientId) { mutableStateOf(PatientTitle.MR) }
    var customTitle by rememberSaveable(patientId) { mutableStateOf("") }
    var fullName by rememberSaveable(patientId) { mutableStateOf("") }
    var dobOrAgeMode by rememberSaveable(patientId) { mutableStateOf(DobOrAgeMode.DATE_OF_BIRTH) }
    var dobInput by rememberSaveable(patientId) { mutableStateOf("") }
    var ageInput by rememberSaveable(patientId) { mutableStateOf("") }
    var primaryContact by rememberSaveable(patientId) { mutableStateOf("") }
    var alternateContact by rememberSaveable(patientId) { mutableStateOf("") }
    var selectedGender by rememberSaveable(patientId) { mutableStateOf<String?>(null) }
    var address by rememberSaveable(patientId) { mutableStateOf("") }
    var mark1 by rememberSaveable(patientId) { mutableStateOf("") }
    var mark2 by rememberSaveable(patientId) { mutableStateOf("") }

    LaunchedEffect(patientId) {
        viewModel.resetErrors()
        viewModel.dismissDuplicateWarning()
        if (patientId != null && !loaded) {
            val existing = viewModel.loadPatient(patientId)
            if (existing != null) {
                val (parsedTitle, parsedCustom) = PatientTitle.fromStored(existing.title)
                selectedTitle = parsedTitle
                customTitle = parsedCustom
                fullName = existing.fullName
                when (val parsedDobAge = PatientDobAgeHelper.parse(existing.dobOrAge)) {
                    is ParsedDobOrAge.DateOfBirth -> {
                        dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH
                        dobInput = parsedDobAge.date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    }
                    is ParsedDobOrAge.AgeAtRegistration -> {
                        dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION
                        ageInput = parsedDobAge.years.toString()
                    }
                    is ParsedDobOrAge.RawLegacy -> {
                        dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION
                        ageInput = parsedDobAge.value
                    }
                    null -> Unit
                }
                primaryContact = existing.primaryContact
                alternateContact = existing.alternateContact ?: ""
                selectedGender = existing.gender
                address = existing.address ?: ""
                mark1 = existing.identificationMark1
                mark2 = existing.identificationMark2
            }
            loaded = true
        }
    }

    val saveAction: (Boolean) -> Unit = { bypassDuplicate ->
        viewModel.savePatient(
            patientId = patientId,
            selectedTitle = selectedTitle,
            customTitle = customTitle,
            fullName = fullName,
            dobOrAgeMode = dobOrAgeMode,
            dobInput = dobInput,
            ageInput = ageInput,
            primaryContact = primaryContact,
            alternateContact = alternateContact,
            gender = selectedGender,
            address = address,
            identificationMark1 = mark1,
            identificationMark2 = mark2,
            bypassDuplicateWarning = bypassDuplicate,
            onSaved = { onBack() },
        )
    }

    if (duplicateMatches.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDuplicateWarning,
            title = { Text("Possible Existing Patient") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "A patient with matching details already exists. Review the existing record or save as a distinct patient.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    duplicateMatches.take(3).forEach { match ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, CertQTheme.colors.subtleBorder),
                            onClick = {
                                viewModel.dismissDuplicateWarning()
                                onOpenExistingPatient(match.patient.id)
                            },
                        ) {
                            Column(modifier = Modifier.padding(CertQSpacing.small)) {
                                Text(
                                    text = "${match.patient.title} ${match.patient.fullName}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "${match.patient.primaryContact} · ${match.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CertQTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { saveAction(true) }) {
                    Text("Save as New Patient")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDuplicateWarning) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (patientId == null) "Register Patient" else "Edit Patient",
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
                if (patientId != null) {
                    CertQInfoPanel(
                        title = "Historical Certificates Preserved",
                        body = "Editing a patient profile applies to future certificates only. Previously issued certificate snapshots and PDFs remain unchanged.",
                        tone = InfoPanelTone.INFO,
                    )
                }

                // Personal Details
                var titleExpanded by remember { mutableStateOf(false) }
                var genderExpanded by remember { mutableStateOf(false) }
                var showDobPicker by remember { mutableStateOf(false) }
                val ext = CertQTheme.colors

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "Personal Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    ExposedDropdownMenuBox(
                        expanded = titleExpanded,
                        onExpandedChange = { titleExpanded = !titleExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedTitle.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Title *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = titleExpanded) },
                            isError = selectedTitle != PatientTitle.OTHER && errors.titleError != null,
                            supportingText = if (selectedTitle != PatientTitle.OTHER && errors.titleError != null) {
                                { Text(errors.titleError.orEmpty()) }
                            } else {
                                null
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
                        )
                        ExposedDropdownMenu(
                            expanded = titleExpanded,
                            onDismissRequest = { titleExpanded = false },
                        ) {
                            PatientTitle.entries.forEach { titleOption ->
                                DropdownMenuItem(
                                    text = { Text(titleOption.label) },
                                    onClick = {
                                        selectedTitle = titleOption
                                        titleExpanded = false
                                        viewModel.clearFieldError(clearTitle = true)
                                    },
                                )
                            }
                        }
                    }

                    if (selectedTitle == PatientTitle.OTHER) {
                        CertQFormTextField(
                            value = customTitle,
                            onValueChange = {
                                customTitle = it
                                viewModel.clearFieldError(clearTitle = true)
                            },
                            label = "Custom Title * (M/s. not permitted)",
                            errorMessage = errors.titleError,
                            imeAction = ImeAction.Next,
                        )
                    }

                    CertQFormTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearFullName = true)
                        },
                        label = "Patient Full Name *",
                        errorMessage = errors.fullNameError,
                        imeAction = ImeAction.Next,
                    )

                    ExposedDropdownMenuBox(
                        expanded = genderExpanded,
                        onExpandedChange = { genderExpanded = !genderExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedGender ?: "Not specified",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gender (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
                        )
                        ExposedDropdownMenu(
                            expanded = genderExpanded,
                            onDismissRequest = { genderExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Not specified") },
                                onClick = {
                                    selectedGender = null
                                    genderExpanded = false
                                },
                            )
                            PatientGender.entries.forEach { genderOption ->
                                DropdownMenuItem(
                                    text = { Text(genderOption.label) },
                                    onClick = {
                                        selectedGender = genderOption.label
                                        genderExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Text(
                        text = "Date of Birth or Age *",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val modes = listOf(
                            DobOrAgeMode.DATE_OF_BIRTH to "Date of Birth",
                            DobOrAgeMode.AGE_AT_REGISTRATION to "Age at Registration",
                        )
                        modes.forEachIndexed { index, (modeOption, label) ->
                            SegmentedButton(
                                selected = dobOrAgeMode == modeOption,
                                onClick = {
                                    dobOrAgeMode = modeOption
                                    viewModel.clearFieldError(clearDobOrAge = true)
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = modes.size,
                                    baseShape = MaterialTheme.shapes.medium,
                                ),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = ext.selectedSurface,
                                    activeContentColor = ext.onSelectedSurface,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                    activeBorderColor = MaterialTheme.colorScheme.primary,
                                    inactiveBorderColor = ext.subtleBorder,
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    if (dobOrAgeMode == DobOrAgeMode.DATE_OF_BIRTH) {
                        val parsedDob = runCatching {
                            LocalDate.parse(dobInput.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                        }.getOrNull()
                        val formattedDob = parsedDob?.format(
                            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
                        ) ?: ""
                        val computedAge = parsedDob?.let { PatientDobAgeHelper.calculateAgeYears(it) }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = formattedDob,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Date of Birth *") },
                                placeholder = { Text("Tap to select date") },
                                trailingIcon = {
                                    IconButton(onClick = { showDobPicker = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = "Select date of birth",
                                        )
                                    }
                                },
                                isError = errors.dobOrAgeError != null,
                                supportingText = {
                                    val msg = errors.dobOrAgeError
                                        ?: computedAge?.let { "Calculated current age: $it yrs (DOB is stored, not replaced)" }
                                    if (msg != null) Text(msg)
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = CertQSpacing.minTouchTarget),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { showDobPicker = true },
                            )
                        }

                        if (showDobPicker) {
                            val todayUtcEndMillis = LocalDate.now()
                                .atTime(23, 59, 59)
                                .toInstant(ZoneOffset.UTC)
                                .toEpochMilli()
                            val initialMillis = parsedDob
                                ?.atStartOfDay(ZoneOffset.UTC)
                                ?.toInstant()
                                ?.toEpochMilli()
                            val datePickerState = rememberDatePickerState(
                                initialSelectedDateMillis = initialMillis,
                                selectableDates = object : SelectableDates {
                                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                                        utcTimeMillis <= todayUtcEndMillis
                                },
                            )
                            DatePickerDialog(
                                onDismissRequest = { showDobPicker = false },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            datePickerState.selectedDateMillis?.let { millis ->
                                                val picked = Instant.ofEpochMilli(millis)
                                                    .atZone(ZoneOffset.UTC)
                                                    .toLocalDate()
                                                dobInput = picked.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                                viewModel.clearFieldError(clearDobOrAge = true)
                                            }
                                            showDobPicker = false
                                        },
                                    ) {
                                        Text("Confirm")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDobPicker = false }) {
                                        Text("Cancel")
                                    }
                                },
                            ) {
                                DatePicker(state = datePickerState)
                            }
                        }
                    } else {
                        CertQFormTextField(
                            value = ageInput,
                            onValueChange = {
                                ageInput = it
                                viewModel.clearFieldError(clearDobOrAge = true)
                            },
                            label = "Age at Registration (Years) *",
                            errorMessage = errors.dobOrAgeError,
                            supportingHint = "Enter age in years (stored as age at registration, distinct from DOB)",
                            imeAction = ImeAction.Next,
                            keyboardType = KeyboardType.Number,
                        )
                    }
                }

                // Contact Details
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "Contact Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CertQFormTextField(
                        value = primaryContact,
                        onValueChange = {
                            primaryContact = it
                            viewModel.clearFieldError(clearPrimaryContact = true)
                        },
                        label = "Primary Contact Number *",
                        errorMessage = errors.primaryContactError,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                    CertQFormTextField(
                        value = alternateContact,
                        onValueChange = {
                            alternateContact = it
                            viewModel.clearFieldError(clearAlternateContact = true)
                        },
                        label = "Alternate Contact Number (Optional)",
                        errorMessage = errors.alternateContactError,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                    CertQFormTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = "Full Address (Optional)",
                        singleLine = false,
                        minLines = 2,
                        imeAction = ImeAction.Next,
                    )
                }

                // Identification Marks
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "Identification Marks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CertQFormTextField(
                        value = mark1,
                        onValueChange = {
                            mark1 = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearMark1 = true)
                        },
                        label = "Identification Mark 1 *",
                        errorMessage = errors.identificationMark1Error,
                        imeAction = ImeAction.Next,
                    )
                    CertQFormTextField(
                        value = mark2,
                        onValueChange = {
                            mark2 = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearMark2 = true)
                        },
                        label = "Identification Mark 2 *",
                        errorMessage = errors.identificationMark2Error,
                        imeAction = ImeAction.Done,
                    )
                }

                CertQPrimaryButton(
                    text = if (patientId == null) "Save Patient" else "Update Patient",
                    loading = isSaving,
                    onClick = { saveAction(false) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailsScreen(
    patientId: Long,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
    onEditPatient: (Long) -> Unit,
    onViewHistory: (Long) -> Unit,
) {
    val details by viewModel.observePatientDetails(patientId).collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PatientUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                PatientUiEvent.Deleted -> onBack()
            }
        }
    }

    val data = details
    if (showArchiveConfirm && data != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(if (data.patient.isArchived) "Restore Patient?" else "Archive Patient?") },
            text = {
                Text(
                    if (data.patient.isArchived) {
                        "Restoring makes this patient selectable again for future certificates."
                    } else {
                        "Archiving preserves all patient details and certificate history while preventing accidental selection for new certificates."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveConfirm = false
                        if (data.patient.isArchived) {
                            viewModel.restorePatient(patientId)
                        } else {
                            viewModel.archivePatient(patientId)
                        }
                    },
                ) {
                    Text(if (data.patient.isArchived) "Restore" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showDeleteConfirm && data != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Patient Record?") },
            text = {
                Text("This permanently deletes the patient record. Only patients with zero linked certificates can be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deletePatientIfSafe(patientId)
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patient Details", style = MaterialTheme.typography.titleLarge) },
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
                    .padding(innerPadding)
                    .padding(CertQSpacing.screenHorizontalMargin),
                contentAlignment = Alignment.Center,
            ) {
                CertQEmptyState(
                    title = "Patient Not Found",
                    body = "The requested patient record is unavailable.",
                    icon = Icons.Rounded.Person,
                )
            }
            return@Scaffold
        }

        val patient = data.patient
        val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH) }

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
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "${patient.title} ${patient.fullName}".trim(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CertQStatusBadge(
                        label = if (patient.isArchived) "Archived" else "Active",
                        tone = if (patient.isArchived) StatusBadgeTone.UNAVAILABLE else StatusBadgeTone.ENABLED,
                    )
                }
            }

            item {
                CertQCard {
                    PatientDetailRow("DOB / Age", PatientDobAgeHelper.formatDisplay(patient.dobOrAge))
                    if (!patient.gender.isNullOrBlank()) {
                        PatientDetailRow("Gender", patient.gender)
                    }
                    PatientDetailRow("Primary Contact", patient.primaryContact)
                    if (!patient.alternateContact.isNullOrBlank()) {
                        PatientDetailRow("Alternate Contact", patient.alternateContact)
                    }
                    if (!patient.address.isNullOrBlank()) {
                        PatientDetailRow("Address", patient.address)
                    }
                    HorizontalDivider(color = ext.subtleBorder)
                    PatientDetailRow("Identification Mark 1", patient.identificationMark1)
                    PatientDetailRow("Identification Mark 2", patient.identificationMark2)
                    HorizontalDivider(color = ext.subtleBorder)
                    PatientDetailRow("Created", dateFormat.format(Date(patient.createdAt)))
                    PatientDetailRow("Last Updated", dateFormat.format(Date(patient.updatedAt)))
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertQPrimaryButton(
                        text = "Edit Patient",
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = { onEditPatient(patient.id) },
                    )
                    CertQSecondaryButton(
                        text = "Certificate History (${data.linkedCertificateCount})",
                        leadingIcon = Icons.Rounded.History,
                        onClick = { onViewHistory(patient.id) },
                    )
                    CertQGhostButton(
                        text = if (patient.isArchived) "Restore Patient" else "Archive Patient",
                        leadingIcon = if (patient.isArchived) Icons.Rounded.Restore else Icons.Rounded.Archive,
                        onClick = { showArchiveConfirm = true },
                    )
                    if (data.linkedCertificateCount == 0) {
                        CertQGhostButton(
                            text = "Delete Patient (No Linked Certificates)",
                            leadingIcon = Icons.Rounded.DeleteOutline,
                            onClick = { showDeleteConfirm = true },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHistoryScreen(
    patientId: Long,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
) {
    val details by viewModel.observePatientDetails(patientId).collectAsStateWithLifecycle(initialValue = null)
    val ext = CertQTheme.colors
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patient Certificate History", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        val data = details
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = innerPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = innerPadding.calculateBottomPadding() + CertQSpacing.extraLarge,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
        ) {
            if (data != null) {
                item {
                    Text(
                        text = "${data.patient.title} ${data.patient.fullName}".trim(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (data == null || data.certificateHistory.isEmpty()) {
                item {
                    CertQEmptyState(
                        title = "No Certificates Yet",
                        body = "No certificates have been recorded for this patient yet. Certificate issuance workflows will appear here in a later milestone.",
                        icon = Icons.Rounded.History,
                    )
                }
            } else {
                itemsIndexed(data.certificateHistory, key = { _, item -> item.id }) { index, item ->
                    PatientHistoryRow(item = item, dateFormat = dateFormat, mutedColor = ext.mutedText)
                    if (index < data.certificateHistory.lastIndex) {
                        HorizontalDivider(color = ext.subtleBorder)
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientHistoryRow(
    item: PatientCertificateHistoryItem,
    dateFormat: SimpleDateFormat,
    mutedColor: androidx.compose.ui.graphics.Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CertQSpacing.small),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.certificateNumber ?: "Draft #${item.id}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CertQStatusBadge(
                label = item.status,
                tone = when (item.status.uppercase(Locale.ROOT)) {
                    "ISSUED" -> StatusBadgeTone.ENABLED
                    "VOIDED" -> StatusBadgeTone.UNAVAILABLE
                    else -> StatusBadgeTone.DISABLED
                },
            )
        }
        Text(
            text = item.certificateTypeLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "${item.instituteName} · ${item.doctorName} · ${dateFormat.format(Date(item.timestampMillis))}",
            style = MaterialTheme.typography.bodyMedium,
            color = mutedColor,
        )
        if (item.parentCertificateId != null) {
            Text(
                text = "Linked to original certificate #${item.parentCertificateId}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (item.replacedByCertificateId != null) {
            Text(
                text = "Replaced by certificate #${item.replacedByCertificateId}",
                style = MaterialTheme.typography.bodyMedium,
                color = mutedColor,
            )
        }
    }
}

@Composable
private fun PatientDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CertQTheme.colors.mutedText,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
