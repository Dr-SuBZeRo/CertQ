package com.certq.feature.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.certq.R
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.domain.model.CertificateType
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    setupState: SetupSummaryState,
    onResumeSetup: () -> Unit,
    onOpenNewCertificate: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CertQSpacing.lg,
            end = CertQSpacing.lg,
            top = contentPadding.calculateTopPadding() + CertQSpacing.lg,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.lg),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CertQ Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CertQColors.MidnightMedicalBlue,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQColors.MutedGraphite,
                )
            }
        }

        if (!setupState.isReadyToIssue) {
            item {
                SetupRequiredBanner(onResumeSetup = onResumeSetup)
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = CertQColors.IceSurface,
                border = BorderStroke(1.dp, CertQColors.SubtleBorder),
            ) {
                Column(
                    modifier = Modifier.padding(CertQSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CertQSpacing.sm),
                ) {
                    Text(
                        text = "Active Practitioner & Institute",
                        style = MaterialTheme.typography.titleMedium,
                        color = CertQColors.MidnightMedicalBlue,
                    )
                    Text(
                        text = setupState.primaryDoctor?.let { doc ->
                            if (doc.fullName.isBlank()) {
                                "Doctor profile incomplete."
                            } else {
                                "${doc.fullName} · ${doc.qualification} (${doc.medicalCouncil} ${doc.registrationNumber})"
                            }
                        } ?: "No primary doctor configured yet.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = setupState.primaryInstitute?.name?.ifBlank { "Institute profile incomplete." }
                            ?: "No primary clinic / hospital configured yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CertQColors.MutedGraphite,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Certificate Workflows (9)",
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedButton(onClick = onOpenNewCertificate) {
                    Text("View All")
                }
            }
        }

        items(CertificateType.entries.take(4)) { type ->
            CertificateTypeRow(type = type, onClick = onOpenNewCertificate)
        }
    }
}

@Composable
fun PatientsScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CertQSpacing.lg,
                end = CertQSpacing.lg,
                top = contentPadding.calculateTopPadding() + CertQSpacing.lg,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
    ) {
        Text(
            text = "Patients",
            style = MaterialTheme.typography.headlineMedium,
            color = CertQColors.MidnightMedicalBlue,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = CertQColors.IceSurface,
            border = BorderStroke(1.dp, CertQColors.SubtleBorder),
        ) {
            Column(
                modifier = Modifier.padding(CertQSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.sm),
            ) {
                Text(
                    text = "Local Patient Directory Foundation",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Mandatory patient fields: Title, Name, DOB/Age, Primary Contact, Identification Mark 1, and Identification Mark 2. Aadhaar or unnecessary government IDs are never required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQColors.MutedGraphite,
                )
            }
        }
    }
}

@Composable
fun NewCertificateScreen(
    setupState: SetupSummaryState,
    onResumeSetup: () -> Unit,
    contentPadding: PaddingValues,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.lg,
                end = CertQSpacing.lg,
                top = contentPadding.calculateTopPadding() + CertQSpacing.lg,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
        ) {
            item {
                Text(
                    text = "New Certificate",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CertQColors.MidnightMedicalBlue,
                )
                Text(
                    text = "Nine dedicated certificate workflows. Certificate forms and PDF generation are planned for subsequent milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQColors.MutedGraphite,
                )
            }

            if (!setupState.isReadyToIssue) {
                item {
                    SetupRequiredBanner(onResumeSetup = onResumeSetup)
                }
            }

            items(CertificateType.entries) { type ->
                CertificateTypeRow(
                    type = type,
                    onClick = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                "${type.displayName} workflow is planned for a future milestone and cannot be issued yet.",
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
                .padding(bottom = contentPadding.calculateBottomPadding() + 88.dp),
        )
    }
}

@Composable
fun HistoryScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CertQSpacing.lg,
                end = CertQSpacing.lg,
                top = contentPadding.calculateTopPadding() + CertQSpacing.lg,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
    ) {
        Text(
            text = "Certificate History",
            style = MaterialTheme.typography.headlineMedium,
            color = CertQColors.MidnightMedicalBlue,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = CertQColors.IceSurface,
            border = BorderStroke(1.dp, CertQColors.SubtleBorder),
        ) {
            Column(
                modifier = Modifier.padding(CertQSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.sm),
            ) {
                Text(
                    text = "Immutable Issued Records & Drafts",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "No certificates have been issued yet. Issued certificates preserve historical doctor, institute, and patient snapshots.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQColors.MutedGraphite,
                )
            }
        }
    }
}

@Composable
fun MoreScreen(
    setupState: SetupSummaryState,
    onResumeSetup: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CertQSpacing.lg,
            end = CertQSpacing.lg,
            top = contentPadding.calculateTopPadding() + CertQSpacing.lg,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.md),
    ) {
        item {
            Text(
                text = "More & Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = CertQColors.MidnightMedicalBlue,
            )
        }

        item {
            MoreSectionItem(
                title = "Setup & Organization",
                subtitle = if (setupState.isReadyToIssue) "Doctor & Institute configured" else "Setup incomplete — tap to resume",
                actionLabel = if (setupState.isReadyToIssue) "Edit" else "Resume",
                onAction = onResumeSetup,
            )
            HorizontalDivider()
            MoreSectionItem(
                title = "App Lock & Encrypted Backup",
                subtitle = "Scheduled for dedicated security milestone",
            )
            HorizontalDivider()
            MoreSectionItem(
                title = "About ${stringResource(R.string.app_name)}",
                subtitle = "${stringResource(R.string.app_tagline)} · ${stringResource(R.string.splash_attribution)} · Apache License 2.0",
            )
        }
    }
}

@Composable
private fun SetupRequiredBanner(onResumeSetup: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = CertQColors.SoftAmberContainer,
        border = BorderStroke(1.dp, CertQColors.ClinicalAmber.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(CertQSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = CertQColors.ClinicalAmber,
                )
                Text(
                    text = "Setup Required Before Certificate Issuance",
                    style = MaterialTheme.typography.titleMedium,
                    color = CertQColors.Graphite,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(
                text = "You can explore CertQ now, but mandatory doctor and institute details must be completed before issuing certificates.",
                style = MaterialTheme.typography.bodyMedium,
                color = CertQColors.Graphite,
            )
            Button(onClick = onResumeSetup) {
                Text("Complete Setup")
            }
        }
    }
}

@Composable
private fun CertificateTypeRow(type: CertificateType, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CertQColors.SubtleBorder),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(CertQSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = CertQColors.ClinicalBlue,
            )
            Column(modifier = Modifier.padding(start = CertQSpacing.md)) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = type.shortDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CertQColors.MutedGraphite,
                )
            }
        }
    }
}

@Composable
private fun MoreSectionItem(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CertQSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CertQColors.MutedGraphite,
            )
        }
        if (actionLabel != null && onAction != null) {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
