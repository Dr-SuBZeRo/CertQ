package com.certq.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.certq.R
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesState
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.DoctorValidationResult
import com.certq.core.domain.validation.InstituteValidationResult

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onExploreFirst: () -> Unit,
) {
    var showRestoreDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CertQSpacing.xl, vertical = CertQSpacing.lg),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.lg),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.certq_logo),
                    contentDescription = "${stringResource(R.string.app_name)} — ${stringResource(R.string.app_tagline)}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentScale = ContentScale.Fit,
                )

                Surface(
                    color = CertQColors.IceSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CertQColors.SubtleBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(CertQSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CertQSpacing.sm),
                    ) {
                        Text(
                            text = "Offline-First & Account-Free",
                            style = MaterialTheme.typography.titleMedium,
                            color = CertQColors.MidnightMedicalBlue,
                        )
                        Text(
                            text = "CertQ works 100% offline with local-only storage. No registration, no cloud account, no analytics, and no advertisements.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CertQColors.Graphite,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CertQColors.ClinicalBlue),
                ) {
                    Text("Get Started")
                }

                OutlinedButton(
                    onClick = { showRestoreDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text("Restore from Backup")
                }

                TextButton(onClick = onExploreFirst) {
                    Text("Explore app before finishing setup")
                }

                Text(
                    text = stringResource(R.string.splash_attribution),
                    style = MaterialTheme.typography.labelMedium,
                    color = CertQColors.MutedGraphite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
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
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
                LinearProgressIndicator(
                    progress = { stepIndex.toFloat() / totalSteps.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = CertQColors.ClinicalBlue,
                    trackColor = CertQColors.IceSurface,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CertQSpacing.lg, vertical = CertQSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
        ) {
            Text(
                text = "Step $stepIndex of $totalSteps — $subtitle",
                style = MaterialTheme.typography.labelLarge,
                color = CertQColors.ClinicalBlue,
            )
            content()
        }
    }
}

@Composable
fun DoctorProfileSetupScreen(
    doctor: DoctorEntity?,
    errors: DoctorValidationResult,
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
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name *") },
            isError = errors.fullNameError != null,
            supportingText = errors.fullNameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = qualification,
            onValueChange = { qualification = it },
            label = { Text("Qualification * (e.g., MBBS, MD)") },
            isError = errors.qualificationError != null,
            supportingText = errors.qualificationError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = medicalCouncil,
            onValueChange = { medicalCouncil = it },
            label = { Text("Medical Council *") },
            isError = errors.medicalCouncilError != null,
            supportingText = (errors.medicalCouncilError ?: "Enter your registering medical council").let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = registrationNumber,
            onValueChange = { registrationNumber = it },
            label = { Text("Registration Number *") },
            isError = errors.registrationNumberError != null,
            supportingText = errors.registrationNumberError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = specialization,
            onValueChange = { specialization = it },
            label = { Text("Specialization (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = hprId,
            onValueChange = { hprId = it },
            label = { Text("HPR ID (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = contact,
            onValueChange = { contact = it },
            label = { Text("Contact Number (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))
        Button(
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
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Save & Continue")
        }
    }
}

@Composable
fun InstituteProfileSetupScreen(
    institute: InstituteEntity?,
    errors: InstituteValidationResult,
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
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Institute / Clinic Name *") },
            isError = errors.nameError != null,
            supportingText = errors.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Full Address *") },
            isError = errors.addressError != null,
            supportingText = errors.addressError?.let { msg -> { Text(msg) } },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = contact,
            onValueChange = { contact = it },
            label = { Text("Contact Number *") },
            isError = errors.contactError != null,
            supportingText = errors.contactError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = hfrId,
            onValueChange = { hfrId = it },
            label = { Text("HFR ID (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = ceaNumber,
            onValueChange = { ceaNumber = it },
            label = { Text("CEA Registration Number (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = website,
            onValueChange = { website = it },
            label = { Text("Website (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onSaveAndContinue(name, address, contact, hfrId, ceaNumber, email, website) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Save & Continue")
        }
    }
}

@Composable
fun SignatureConfigSetupScreen(
    prefs: OnboardingPreferencesState,
    onBack: () -> Unit,
    onContinue: (SignatureMode) -> Unit,
) {
    var selectedMode by rememberSaveable { mutableStateOf(prefs.signatureMode) }

    OnboardingScaffold(
        stepIndex = 3,
        title = "Signature Configuration",
        subtitle = "Visual signature preference for v1.0",
        onBack = onBack,
    ) {
        Text(
            text = "Choose how you prefer to sign printed or exported certificates. Visual signatures are for document presentation and are not cryptographic digital signatures.",
            style = MaterialTheme.typography.bodyMedium,
            color = CertQColors.MutedGraphite,
        )

        SignatureMode.entries.forEach { mode ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    1.dp,
                    if (selectedMode == mode) CertQColors.ClinicalBlue else CertQColors.SubtleBorder,
                ),
                color = if (selectedMode == mode) CertQColors.IceSurface else MaterialTheme.colorScheme.surface,
                onClick = { selectedMode = mode },
            ) {
                Row(
                    modifier = Modifier.padding(CertQSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                    )
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onContinue(selectedMode) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Save & Continue")
        }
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

    OnboardingScaffold(
        stepIndex = 4,
        title = "Certificate Numbering",
        subtitle = "Optional numbering preferences",
        onBack = onBack,
    ) {
        OutlinedTextField(
            value = prefix,
            onValueChange = { prefix = it },
            label = { Text("Certificate Prefix") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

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

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onContinue(prefix, includeYear, resetAnnually) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Save & Continue")
        }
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
        Surface(
            color = CertQColors.IceSurface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, CertQColors.SubtleBorder),
        ) {
            Row(
                modifier = Modifier.padding(CertQSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CertQColors.MidnightMedicalBlue)
                Text(
                    text = "App Lock and password-encrypted Backup are separate security controls and will be activated in their dedicated security milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Enable optional App Lock when available", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = appLockPreferred, onCheckedChange = { appLockPreferred = it })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Allow Biometric unlock when available", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = biometricPreferred, onCheckedChange = { biometricPreferred = it })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Remind me to create encrypted backups", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = backupAcknowledged, onCheckedChange = { backupAcknowledged = it })
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onContinue(appLockPreferred, biometricPreferred, backupAcknowledged) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Review Setup")
        }
    }
}

@Composable
fun SetupReviewScreen(
    state: SetupSummaryState,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    val doc = state.primaryDoctor
    val inst = state.primaryInstitute

    OnboardingScaffold(
        stepIndex = 6,
        title = "Review & Finish",
        subtitle = "Confirm initial configuration",
        onBack = onBack,
    ) {
        ReviewRow("Doctor", if (doc != null) "${doc.fullName} (${doc.qualification})" else "Not provided")
        ReviewRow("Council & Reg No.", if (doc != null) "${doc.medicalCouncil} · ${doc.registrationNumber}" else "Not provided")
        HorizontalDivider()
        ReviewRow("Institute", inst?.name ?: "Not provided")
        ReviewRow("Address", inst?.address ?: "Not provided")
        ReviewRow("Contact", inst?.contactNumber ?: "Not provided")
        HorizontalDivider()
        ReviewRow("Signature Mode", state.prefs.signatureMode.label)
        ReviewRow("Numbering Prefix", state.numberingConfig?.prefix ?: "CERTQ")

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CertQColors.ClinicalGreen),
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Finish & Open Dashboard", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = CertQColors.MutedGraphite,
        )
        Text(
            text = value.ifBlank { "Not provided" },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
