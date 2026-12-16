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
    totalSteps: Int = 6,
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
fun DoctorProfileSetupScreen(
    doctor: DoctorEntity?,
    errors: DoctorValidationResult,
    onResetErrors: () -> Unit,
    onClearFieldError: (fullName: Boolean, qualification: Boolean, council: Boolean, regNo: Boolean) -> Unit,
    onDraftPersist: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncil: String,
        registrationNumber: String,
        hprId: String,
        contact: String,
    ) -> Unit,
    onBack: () -> Unit,
    onSaveAndContinue: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncil: String,
        registrationNumber: String,
        hprId: String,
        contact: String,
    ) -> Unit,
) {
    var fullName by rememberSaveable { mutableStateOf(doctor?.fullName ?: "") }
    var qualification by rememberSaveable { mutableStateOf(doctor?.qualification ?: "") }
    var specialization by rememberSaveable { mutableStateOf(doctor?.specialization ?: "") }
    var medicalCouncil by rememberSaveable { mutableStateOf(doctor?.medicalCouncil ?: "") }
    var registrationNumber by rememberSaveable { mutableStateOf(doctor?.registrationNumber ?: "") }
    var hprId by rememberSaveable { mutableStateOf(doctor?.hprId ?: "") }
    var contact by rememberSaveable { mutableStateOf(doctor?.contactNumber ?: "") }
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

    if (showCouncilPicker) {
        MedicalCouncilSelectorScreen(
            selectedCouncilId = doctor?.medicalCouncilId,
            selectedCouncilName = medicalCouncil,
            onSelect = { _, name ->
                medicalCouncil = name
                onClearFieldError(false, false, true, false)
                showCouncilPicker = false
            },
            onBack = { showCouncilPicker = false },
        )
        return
    }

    // Ensure no validation errors show immediately on initial screen presentation
    LaunchedEffect(Unit) {
        onResetErrors()
    }

    val latestPersist by rememberUpdatedState {
        onDraftPersist(
            fullName,
            qualification,
            specialization,
            medicalCouncil,
            registrationNumber,
            hprId,
            contact,
        )
    }

    DisposableEffect(Unit) {
        onDispose { latestPersist() }
    }

    OnboardingScaffold(
        stepIndex = 1,
        title = "Doctor Profile",
        subtitle = "Required practitioner details",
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
                    if (it.isNotBlank()) onClearFieldError(true, false, false, false)
                },
                label = "Full Name *",
                errorMessage = errors.fullNameError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = qualification,
                onValueChange = {
                    qualification = it
                    if (it.isNotBlank()) onClearFieldError(false, true, false, false)
                },
                label = "Qualification * (e.g., MBBS, MD)",
                errorMessage = errors.qualificationError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = medicalCouncil,
                onValueChange = {
                    medicalCouncil = it
                    if (it.isNotBlank()) onClearFieldError(false, false, true, false)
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
                    if (it.isNotBlank()) onClearFieldError(false, false, false, true)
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
                label = "HPR ID (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = contact,
                onValueChange = { contact = it },
                label = "Contact Number (Optional)",
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Phone,
            )
        }

        CertQPrimaryButton(
            text = "Save & Continue to Institute",
            onClick = {
                onSaveAndContinue(
                    fullName,
                    qualification,
                    specialization,
                    medicalCouncil,
                    registrationNumber,
                    hprId,
                    contact,
                )
            },
        )
    }
}

@Composable
fun InstituteProfileSetupScreen(
    institute: InstituteEntity?,
    errors: InstituteValidationResult,
    onResetErrors: () -> Unit,
    onClearFieldError: (name: Boolean, address: Boolean, contact: Boolean) -> Unit,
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
    var name by rememberSaveable { mutableStateOf(institute?.name ?: "") }
    var address by rememberSaveable { mutableStateOf(institute?.address ?: "") }
    var contact by rememberSaveable { mutableStateOf(institute?.contactNumber ?: "") }
    var hfrId by rememberSaveable { mutableStateOf(institute?.hfrId ?: "") }
    var ceaNumber by rememberSaveable { mutableStateOf(institute?.ceaNumber ?: "") }
    var email by rememberSaveable { mutableStateOf(institute?.email ?: "") }
    var website by rememberSaveable { mutableStateOf(institute?.website ?: "") }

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
        stepIndex = 2,
        title = "Clinic / Hospital Profile",
        subtitle = "Required institute details (departments optional)",
        onBack = {
            latestPersist()
            onBack()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            CertQFormTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) onClearFieldError(true, false, false)
                },
                label = "Institute / Clinic Name *",
                errorMessage = errors.nameError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = address,
                onValueChange = {
                    address = it
                    if (it.isNotBlank()) onClearFieldError(false, true, false)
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
                    if (it.count { ch -> ch.isDigit() } >= 6) onClearFieldError(false, false, true)
                },
                label = "Contact Number *",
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
                label = "HFR ID (Optional)",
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
                onValueChange = { email = it },
                label = "Email (Optional)",
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Email,
            )
            CertQFormTextField(
                value = website,
                onValueChange = { website = it },
                label = "Website (Optional)",
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Uri,
            )
        }

        CertQPrimaryButton(
            text = "Save & Continue to Signature",
            onClick = { onSaveAndContinue(name, address, contact, hfrId, ceaNumber, email, website) },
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
        stepIndex = 3,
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
        stepIndex = 4,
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
        stepIndex = 5,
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
        stepIndex = 6,
        title = "Review & Finish",
        subtitle = "Verify your saved setup details",
        onBack = onBack,
    ) {
        ReviewSectionCard(
            title = "Doctor Profile",
            onEdit = { onEditStep(OnboardingStep.DOCTOR_PROFILE) },
        ) {
            ReviewRow("Full Name", doc?.fullName.orEmpty())
            ReviewRow("Qualification", doc?.qualification.orEmpty())
            ReviewRow("Medical Council", doc?.medicalCouncil.orEmpty())
            ReviewRow("Registration Number", doc?.registrationNumber.orEmpty())
            if (!doc?.specialization.isNullOrBlank()) ReviewRow("Specialization", doc?.specialization.orEmpty())
            if (!doc?.hprId.isNullOrBlank()) ReviewRow("HPR ID", doc?.hprId.orEmpty())
        }

        ReviewSectionCard(
            title = "Institute Profile",
            onEdit = { onEditStep(OnboardingStep.INSTITUTE_PROFILE) },
        ) {
            ReviewRow("Institute Name", inst?.name.orEmpty())
            ReviewRow("Address", inst?.address.orEmpty())
            ReviewRow("Contact Number", inst?.contactNumber.orEmpty())
            if (!inst?.hfrId.isNullOrBlank()) ReviewRow("HFR ID", inst?.hfrId.orEmpty())
            if (!inst?.ceaNumber.isNullOrBlank()) ReviewRow("CEA Registration", inst?.ceaNumber.orEmpty())
        }

        ReviewSectionCard(
            title = "Signature & Numbering",
            onEdit = { onEditStep(OnboardingStep.SIGNATURE_CONFIG) },
        ) {
            ReviewRow("Signature Mode", state.prefs.signatureMode.label)
            ReviewRow("Example Number Format", "$exampleFormat (preview only)")
            ReviewRow("Annual Reset", if (num?.resetAnnually != false) "Enabled" else "Disabled")
        }

        ReviewSectionCard(
            title = "Security Preferences",
            onEdit = { onEditStep(OnboardingStep.SECURITY_PREFERENCES) },
        ) {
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
