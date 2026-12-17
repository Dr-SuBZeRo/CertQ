package com.certq.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.certq.R
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesState
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.CertificateNumberPreviewFormatter
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.feature.doctors.MedicalCouncilSelectorScreen
import com.certq.core.domain.validation.DoctorValidationResult
import com.certq.core.domain.validation.InstituteValidationResult

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onExploreFirst: () -> Unit,
) {
    var showRestoreDialog by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.large),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CertQSpacing.extraLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.certq_welcome_icon),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(108.dp),
                    contentScale = ContentScale.Fit,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = ext.mutedText,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(CertQSpacing.small))

                CertQInfoPanel(
                    title = "Offline-First & Account-Free",
                    body = "CertQ works 100% offline with local-only storage. No registration, no cloud account, no analytics, and no advertisements.",
                    tone = InfoPanelTone.INFO,
                    icon = Icons.Rounded.Shield,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CertQSpacing.large),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CertQPrimaryButton(
                    text = "Get Started",
                    onClick = onGetStarted,
                )

                CertQSecondaryButton(
                    text = "Restore from Backup",
                    onClick = { showRestoreDialog = true },
                    leadingIcon = Icons.Rounded.Restore,
                )

                CertQGhostButton(
                    text = "Explore app before finishing setup",
                    onClick = onExploreFirst,
                )

                Text(
                    text = stringResource(R.string.splash_attribution),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = CertQSpacing.small),
                )
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore from Backup (Unavailable)") },
            text = {
                Text(
                    "Encrypted .certqbackup restoration is not implemented yet and is scheduled for a dedicated security milestone. No backup data can be restored in this build.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("OK")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingScaffold(
    stepIndex: Int,
    totalSteps: Int = 7,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
                LinearProgressIndicator(
                    progress = { stepIndex.toFloat() / totalSteps.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = CertQTheme.colors.infoSurface,
                )
            }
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
                Text(
                    text = "Step $stepIndex of $totalSteps — $subtitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                content()
            }
        }
    }
}

@Composable
fun InstituteProfileSetupScreen(
    institute: InstituteEntity?,
    availableInstitutes: List<InstituteEntity>,
    errors: InstituteValidationResult,
    onResetErrors: () -> Unit,
    onClearFieldError: (name: Boolean, address: Boolean, contact: Boolean, email: Boolean, website: Boolean) -> Unit,
    onSelectExistingInstitute: (Long) -> Unit,
    onDraftPersist: (
        name: String,
        address: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) -> Unit,
    onBack: () -> Unit,
    onSaveAndContinue: (
        name: String,
        address: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) -> Unit,
) {
    var name by rememberSaveable(institute?.id) { mutableStateOf(institute?.name ?: "") }
    var address by rememberSaveable(institute?.id) { mutableStateOf(institute?.address ?: "") }
    var contact by rememberSaveable(institute?.id) { mutableStateOf(institute?.contactNumber ?: "") }
    var hfrId by rememberSaveable(institute?.id) { mutableStateOf(institute?.hfrId ?: "") }
    var ceaNumber by rememberSaveable(institute?.id) { mutableStateOf(institute?.ceaNumber ?: "") }
    var email by rememberSaveable(institute?.id) { mutableStateOf(institute?.email ?: "") }
    var website by rememberSaveable(institute?.id) { mutableStateOf(institute?.website ?: "") }
    var selectedExistingId by rememberSaveable(institute?.id) { mutableStateOf(institute?.id) }

    LaunchedEffect(Unit) {
        onResetErrors()
    }

    val latestPersist by rememberUpdatedState {
        onDraftPersist(name, address, contact, hfrId, ceaNumber, email, website)
    }

    DisposableEffect(Unit) {
        onDispose { latestPersist() }
    }

    OnboardingScaffold(
        stepIndex = 1,
        title = "Institute Setup",
        subtitle = "Create or select your clinic / hospital",
        onBack = {
            latestPersist()
            onBack()
        },
    ) {
        if (availableInstitutes.isNotEmpty()) {
            val ext = CertQTheme.colors
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Text(
                    text = "Existing Institutes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Select an existing institute to continue, or update its details below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
                availableInstitutes.forEach { item ->
                    val isSelected = selectedExistingId == item.id
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder),
                        color = if (isSelected) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                        onClick = { selectedExistingId = item.id },
                    ) {
                        Row(
                            modifier = Modifier.padding(CertQSpacing.cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedExistingId = item.id },
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = CertQSpacing.small),
                                verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
                            ) {
                                Text(
                                    text = item.name.ifBlank { "Unnamed Institute Draft" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                                )
                                if (item.address.isNotBlank()) {
                                    Text(
                                        text = item.address,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
                val chosenValid = availableInstitutes.firstOrNull {
                    it.id == selectedExistingId &&
                        it.name.isNotBlank() &&
                        it.address.isNotBlank() &&
                        it.contactNumber.isNotBlank()
                }
                if (chosenValid != null) {
                    CertQSecondaryButton(
                        text = "Use Selected Institute",
                        onClick = { onSelectExistingInstitute(chosenValid.id) },
                    )
                }
            }
            HorizontalDivider(color = CertQTheme.colors.subtleBorder)
        }

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Text(
                text = if (availableInstitutes.isNotEmpty()) "Institute Details" else "Required Institute Details",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CertQFormTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) onClearFieldError(true, false, false, false, false)
                },
                label = "Institute / Clinic Name *",
                errorMessage = errors.nameError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = address,
                onValueChange = {
                    address = it
                    if (it.isNotBlank()) onClearFieldError(false, true, false, false, false)
                },
                label = "Full Address *",
                errorMessage = errors.addressError,
                singleLine = false,
                minLines = 2,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = contact,
                onValueChange = {
                    contact = it
                    if (it.count { ch -> ch.isDigit() } >= 6) onClearFieldError(false, false, true, false, false)
                },
                label = "Primary Contact Number *",
                errorMessage = errors.contactError,
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Phone,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Text(
                text = "Optional Details",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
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
                    onClearFieldError(false, false, false, true, false)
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
                    onClearFieldError(false, false, false, false, true)
                },
                label = "Website (Optional)",
                errorMessage = errors.websiteError,
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Uri,
            )
        }

        CertQPrimaryButton(
            text = "Save & Continue to Doctor",
            onClick = { onSaveAndContinue(name, address, contact, hfrId, ceaNumber, email, website) },
        )
    }
}

@Composable
fun DoctorProfileSetupScreen(
    doctor: DoctorEntity?,
    instituteName: String?,
    errors: DoctorValidationResult,
    onResetErrors: () -> Unit,
    onClearFieldError: (fullName: Boolean, qualification: Boolean, council: Boolean, regNo: Boolean, email: Boolean) -> Unit,
    onDraftPersist: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contact: String,
        email: String,
    ) -> Unit,
    onBack: () -> Unit,
    onSaveAndContinue: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contact: String,
        email: String,
    ) -> Unit,
) {
    var fullName by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.fullName ?: "") }
    var qualification by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.qualification ?: "") }
    var specialization by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.specialization ?: "") }
    var medicalCouncilId by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.medicalCouncilId) }
    var medicalCouncil by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.medicalCouncil ?: "") }
    var registrationNumber by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.registrationNumber ?: "") }
    var registrationDate by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.registrationDate ?: "") }
    var hprId by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.hprId ?: "") }
    var contact by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.contactNumber ?: "") }
    var email by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.email ?: "") }
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

    if (showCouncilPicker) {
        MedicalCouncilSelectorScreen(
            selectedCouncilId = medicalCouncilId,
            selectedCouncilName = medicalCouncil,
            onSelect = { id, name ->
                medicalCouncilId = id
                medicalCouncil = name
                onClearFieldError(false, false, true, false, false)
                showCouncilPicker = false
            },
            onBack = { showCouncilPicker = false },
        )
        return
    }

    LaunchedEffect(Unit) {
        onResetErrors()
    }

    val latestPersist by rememberUpdatedState {
        onDraftPersist(
            fullName,
            qualification,
            specialization,
            medicalCouncilId,
            medicalCouncil,
            registrationNumber,
            registrationDate,
            hprId,
            contact,
            email,
        )
    }

    DisposableEffect(Unit) {
        onDispose { latestPersist() }
    }

    OnboardingScaffold(
        stepIndex = 2,
        title = "Doctor Registration",
        subtitle = if (!instituteName.isNullOrBlank()) {
            "Register practitioner for $instituteName"
        } else {
            "Required practitioner details"
        },
        onBack = {
            latestPersist()
            onBack()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            CertQFormTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    if (it.isNotBlank()) onClearFieldError(true, false, false, false, false)
                },
                label = "Full Registered Name *",
                errorMessage = errors.fullNameError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = qualification,
                onValueChange = {
                    qualification = it
                    if (it.isNotBlank()) onClearFieldError(false, true, false, false, false)
                },
                label = "Qualification * (e.g., MBBS, MD)",
                errorMessage = errors.qualificationError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = medicalCouncil,
                onValueChange = {
                    medicalCouncil = it
                    medicalCouncilId = null
                    if (it.isNotBlank()) onClearFieldError(false, false, true, false, false)
                },
                label = "Medical Council *",
                errorMessage = errors.medicalCouncilError,
                supportingHint = "Select from the offline NMC directory or enter a custom authority",
                imeAction = ImeAction.Next,
            )
            CertQGhostButton(
                text = "Browse Indian Medical Councils",
                onClick = { showCouncilPicker = true },
                leadingIcon = Icons.Rounded.Badge,
            )
            CertQFormTextField(
                value = registrationNumber,
                onValueChange = {
                    registrationNumber = it
                    if (it.isNotBlank()) onClearFieldError(false, false, false, true, false)
                },
                label = "Registration Number *",
                errorMessage = errors.registrationNumberError,
                imeAction = ImeAction.Next,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Text(
                text = "Optional Details",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CertQFormTextField(
                value = specialization,
                onValueChange = { specialization = it },
                label = "Specialization (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = hprId,
                onValueChange = { hprId = it },
                label = "ABDM HPR ID (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = registrationDate,
                onValueChange = { registrationDate = it },
                label = "Registration Date (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = contact,
                onValueChange = { contact = it },
                label = "Contact Number (Optional)",
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Phone,
            )
            CertQFormTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearFieldError(false, false, false, false, true)
                },
                label = "Email (Optional)",
                errorMessage = errors.emailError,
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Email,
            )
        }

        CertQPrimaryButton(
            text = "Save & Continue to Association",
            onClick = {
                onSaveAndContinue(
                    fullName,
                    qualification,
                    specialization,
                    medicalCouncilId,
                    medicalCouncil,
                    registrationNumber,
                    registrationDate,
                    hprId,
                    contact,
                    email,
                )
            },
        )
    }
}

@Composable
fun DoctorAssociationSetupScreen(
    institute: InstituteEntity?,
    doctor: DoctorEntity?,
    departments: List<DepartmentEntity>,
    currentDepartmentId: Long?,
    associationError: String?,
    onClearError: () -> Unit,
    onCreateDepartment: (instituteId: Long, name: String, onCreated: (Long) -> Unit) -> Unit,
    onBack: () -> Unit,
    onAssociateAndContinue: (departmentId: Long?) -> Unit,
) {
    var selectedDepartmentId by rememberSaveable(institute?.id, currentDepartmentId) {
        mutableStateOf(currentDepartmentId)
    }
    var newDepartmentName by rememberSaveable { mutableStateOf("") }
    val ext = CertQTheme.colors

    LaunchedEffect(Unit) {
        onClearError()
    }

    OnboardingScaffold(
        stepIndex = 3,
        title = "Institute Association",
        subtitle = "Link doctor to the selected institute",
        onBack = onBack,
    ) {
        CertQCard {
            Text(
                text = "Association Context",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ReviewRow("Selected Institute", institute?.name ?: "No institute selected")
            ReviewRow("Registered Doctor", doctor?.fullName ?: "No doctor registered")
        }

        if (!associationError.isNullOrBlank()) {
            CertQInfoPanel(
                title = "Association Issue",
                body = associationError,
                tone = InfoPanelTone.WARNING,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Text(
                text = "Department Assignment (Optional)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Solo practitioners and general clinics do not require a department. Departments listed below belong exclusively to ${institute?.name ?: "the selected institute"}.",
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    1.dp,
                    if (selectedDepartmentId == null) MaterialTheme.colorScheme.primary else ext.subtleBorder,
                ),
                color = if (selectedDepartmentId == null) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                onClick = {
                    selectedDepartmentId = null
                    onClearError()
                },
            ) {
                Row(
                    modifier = Modifier.padding(CertQSpacing.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedDepartmentId == null,
                        onClick = {
                            selectedDepartmentId = null
                            onClearError()
                        },
                    )
                    Text(
                        text = "No Department (General / Solo)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selectedDepartmentId == null) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = CertQSpacing.small),
                    )
                }
            }

            departments.forEach { dept ->
                val isSelected = selectedDepartmentId == dept.id
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder),
                    color = if (isSelected) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                    onClick = {
                        selectedDepartmentId = dept.id
                        onClearError()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(CertQSpacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                selectedDepartmentId = dept.id
                                onClearError()
                            },
                        )
                        Text(
                            text = dept.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = CertQSpacing.small),
                        )
                    }
                }
            }
        }

        if (institute != null) {
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Text(
                    text = "Add Department to ${institute.name} (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CertQFormTextField(
                    value = newDepartmentName,
                    onValueChange = {
                        newDepartmentName = it
                        onClearError()
                    },
                    label = "New Department Name (e.g., General Medicine)",
                    imeAction = ImeAction.Done,
                )
                CertQSecondaryButton(
                    text = "Create Department",
                    enabled = newDepartmentName.isNotBlank(),
                    onClick = {
                        onCreateDepartment(institute.id, newDepartmentName) { createdId ->
                            selectedDepartmentId = createdId
                            newDepartmentName = ""
                        }
                    },
                )
            }
        }

        CertQPrimaryButton(
            text = "Associate & Continue to Signature",
            enabled = institute != null && doctor != null,
            onClick = { onAssociateAndContinue(selectedDepartmentId) },
        )
    }
}

@Composable
fun SignatureConfigSetupScreen(
    prefs: OnboardingPreferencesState,
    onBack: () -> Unit,
    onContinue: (SignatureMode) -> Unit,
) {
    var selectedMode by rememberSaveable { mutableStateOf(prefs.signatureMode) }
    val ext = CertQTheme.colors

    OnboardingScaffold(
        stepIndex = 4,
        title = "Signature Configuration",
        subtitle = "Visual signature preference for v1.0",
        onBack = onBack,
    ) {
        Text(
            text = "Choose how you prefer to sign printed or exported certificates. Visual signatures are for document presentation and are not cryptographic digital signatures.",
            style = MaterialTheme.typography.bodyLarge,
            color = ext.mutedText,
        )

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            SignatureMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                val isAvailableNow = mode == SignatureMode.MANUAL_PRINT_AND_SIGN
                val bg = if (isSelected) ext.selectedSurface else MaterialTheme.colorScheme.surface
                val fg = if (isSelected) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface
                val border = if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "${mode.label}, ${if (isSelected) "selected" else "not selected"}"
                        },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, border),
                    color = bg,
                    contentColor = fg,
                    onClick = { selectedMode = mode },
                ) {
                    Row(
                        modifier = Modifier.padding(CertQSpacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedMode = mode },
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = CertQSpacing.small),
                            verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = fg,
                            )
                            CertQStatusBadge(
                                label = if (isAvailableNow) "Available now" else "Planned (preference saved)",
                                tone = if (isAvailableNow) StatusBadgeTone.ENABLED else StatusBadgeTone.UNAVAILABLE,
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

        CertQPrimaryButton(
            text = "Save & Continue to Numbering",
            onClick = { onContinue(selectedMode) },
        )
    }
}

@Composable
fun NumberingConfigSetupScreen(
    numberingConfig: CertificateNumberingConfigEntity?,
    onBack: () -> Unit,
    onContinue: (prefix: String, includeYear: Boolean, resetAnnually: Boolean) -> Unit,
) {
    var prefix by rememberSaveable { mutableStateOf(numberingConfig?.prefix ?: "CERTQ") }
    var includeYear by rememberSaveable { mutableStateOf(numberingConfig?.includeYear ?: true) }
    var resetAnnually by rememberSaveable { mutableStateOf(numberingConfig?.resetAnnually ?: true) }

    val exampleNumber = CertificateNumberPreviewFormatter.formatExample(
        prefix = prefix,
        includeYear = includeYear,
    )

    OnboardingScaffold(
        stepIndex = 5,
        title = "Certificate Numbering",
        subtitle = "Institute-scoped sequence preferences",
        onBack = onBack,
    ) {
        CertQFormTextField(
            value = prefix,
            onValueChange = { prefix = it },
            label = "Certificate Prefix",
            imeAction = ImeAction.Done,
        )

        CertQInfoPanel(
            title = "Illustrative Example Format: $exampleNumber",
            body = "Preview only — does not reserve or allocate a real certificate number. Actual numbers are assigned sequentially only when a certificate is issued and are never reused.",
            tone = InfoPanelTone.INFO,
        )

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Include year in certificate number", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = includeYear, onCheckedChange = { includeYear = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Reset sequence annually", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = resetAnnually, onCheckedChange = { resetAnnually = it })
            }
        }

        CertQPrimaryButton(
            text = "Save & Continue to Security",
            onClick = { onContinue(prefix, includeYear, resetAnnually) },
        )
    }
}

@Composable
fun SecurityPreferencesSetupScreen(
    prefs: OnboardingPreferencesState,
    onBack: () -> Unit,
    onContinue: (appLockPreferred: Boolean, biometricPreferred: Boolean, backupAcknowledged: Boolean) -> Unit,
) {
    var appLockPreferred by rememberSaveable { mutableStateOf(prefs.appLockPreferred) }
    var biometricPreferred by rememberSaveable { mutableStateOf(prefs.biometricPreferred) }
    var backupAcknowledged by rememberSaveable { mutableStateOf(prefs.backupAcknowledged) }

    OnboardingScaffold(
        stepIndex = 6,
        title = "Security & Backup",
        subtitle = "Preferences for upcoming lock & backup modules",
        onBack = onBack,
    ) {
        CertQInfoPanel(
            title = "Security Features Not Yet Active",
            body = "Application PIN/biometric lock and password-encrypted .certqbackup are separate security controls scheduled for their dedicated security milestones. Your preferences below are saved for when those modules are enabled.",
            tone = InfoPanelTone.WARNING,
            icon = Icons.Rounded.Lock,
        )

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium)) {
            PreferenceStatusRow(
                title = "Optional Application Lock (PIN / Password)",
                statusLabel = if (appLockPreferred) "Preference: Enabled (Not yet available)" else "Disabled",
                tone = if (appLockPreferred) StatusBadgeTone.UNAVAILABLE else StatusBadgeTone.DISABLED,
                checked = appLockPreferred,
                onCheckedChange = { appLockPreferred = it },
            )
            HorizontalDivider(color = CertQTheme.colors.subtleBorder)
            PreferenceStatusRow(
                title = "Biometric Unlock",
                statusLabel = if (biometricPreferred) "Preference: Enabled (Not yet available)" else "Disabled",
                tone = if (biometricPreferred) StatusBadgeTone.UNAVAILABLE else StatusBadgeTone.DISABLED,
                checked = biometricPreferred,
                onCheckedChange = { biometricPreferred = it },
            )
            HorizontalDivider(color = CertQTheme.colors.subtleBorder)
            PreferenceStatusRow(
                title = "Encrypted Backup Reminder",
                statusLabel = if (backupAcknowledged) "Preference: Enabled (Not yet available)" else "Disabled",
                tone = if (backupAcknowledged) StatusBadgeTone.UNAVAILABLE else StatusBadgeTone.DISABLED,
                checked = backupAcknowledged,
                onCheckedChange = { backupAcknowledged = it },
            )
        }

        CertQPrimaryButton(
            text = "Continue to Review",
            onClick = { onContinue(appLockPreferred, biometricPreferred, backupAcknowledged) },
        )
    }
}

@Composable
private fun PreferenceStatusRow(
    title: String,
    statusLabel: String,
    tone: StatusBadgeTone,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = CertQSpacing.small),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine),
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            CertQStatusBadge(label = statusLabel, tone = tone)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SetupReviewScreen(
    state: SetupSummaryState,
    reviewError: String?,
    onEditStep: (OnboardingStep) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    val doc = state.primaryDoctor
    val inst = state.primaryInstitute
    val num = state.numberingConfig
    val exampleFormat = CertificateNumberPreviewFormatter.formatExample(
        prefix = num?.prefix ?: "CERTQ",
        includeYear = num?.includeYear ?: true,
    )

    OnboardingScaffold(
        stepIndex = 7,
        title = "Review & Finish",
        subtitle = "Verify your saved setup details",
        onBack = onBack,
    ) {
        if (!reviewError.isNullOrBlank()) {
            CertQInfoPanel(
                title = "Setup Incomplete",
                body = reviewError,
                tone = InfoPanelTone.WARNING,
            )
        }

        ReviewSectionCard(
            title = "Institute",
            onEdit = { onEditStep(OnboardingStep.INSTITUTE_PROFILE) },
        ) {
            ReviewRow("Name", inst?.name.orEmpty())
            ReviewRow("Address", inst?.address.orEmpty())
            ReviewRow("Contact Number", inst?.contactNumber.orEmpty())
            if (!inst?.hfrId.isNullOrBlank()) ReviewRow("HFR ID", inst?.hfrId.orEmpty())
            if (!inst?.ceaNumber.isNullOrBlank()) ReviewRow("CEA Registration", inst?.ceaNumber.orEmpty())
        }

        ReviewSectionCard(
            title = "Doctor",
            onEdit = { onEditStep(OnboardingStep.DOCTOR_PROFILE) },
        ) {
            ReviewRow("Registered Name", doc?.fullName.orEmpty())
            ReviewRow("Qualification", doc?.qualification.orEmpty())
            ReviewRow("Medical Council", doc?.medicalCouncil.orEmpty())
            ReviewRow("Registration Number", doc?.registrationNumber.orEmpty())
            if (!doc?.specialization.isNullOrBlank()) ReviewRow("Specialization", doc?.specialization.orEmpty())
            if (!doc?.hprId.isNullOrBlank()) ReviewRow("HPR ID", doc?.hprId.orEmpty())
        }

        ReviewSectionCard(
            title = "Association",
            onEdit = { onEditStep(OnboardingStep.DOCTOR_ASSOCIATION) },
        ) {
            ReviewRow("Selected Institute", inst?.name.orEmpty())
            ReviewRow(
                "Department",
                state.associatedDepartment?.name ?: "No department (General / Solo)",
            )
            ReviewRow(
                "Status",
                if (state.hasActiveAssociation) "Associated" else "Not yet associated",
            )
        }

        ReviewSectionCard(
            title = "Configuration",
            onEdit = { onEditStep(OnboardingStep.SIGNATURE_CONFIG) },
        ) {
            ReviewRow("Signature Mode", state.prefs.signatureMode.label)
            ReviewRow("Example Number Format", "$exampleFormat (preview only)")
            ReviewRow("Annual Reset", if (num?.resetAnnually != false) "Enabled" else "Disabled")
            ReviewRow(
                "Application Lock",
                if (state.prefs.appLockPreferred) "Preferred (Not yet active)" else "Disabled",
            )
            ReviewRow(
                "Biometric Unlock",
                if (state.prefs.biometricPreferred) "Preferred (Not yet active)" else "Disabled",
            )
        }

        CertQPrimaryButton(
            text = "Finish & Open Dashboard",
            onClick = onFinish,
            leadingIcon = Icons.Rounded.CheckCircle,
            containerColor = CertQColors.ClinicalGreen,
            contentColor = CertQColors.PureWhite,
        )
    }
}

@Composable
private fun ReviewSectionCard(
    title: String,
    onEdit: () -> Unit,
    content: @Composable () -> Unit,
) {
    CertQCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CertQGhostButton(
                text = "Edit",
                onClick = onEdit,
                leadingIcon = Icons.Rounded.Edit,
            )
        }
        HorizontalDivider(color = CertQTheme.colors.subtleBorder)
        content()
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CertQTheme.colors.mutedText,
        )
        Text(
            text = value.ifBlank { "Not provided" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
