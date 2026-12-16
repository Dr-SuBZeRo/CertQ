package com.certq.feature.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.certq.R
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQCard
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
import com.certq.core.domain.model.CertificateType
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    setupState: SetupSummaryState,
    onResumeSetup: () -> Unit,
    onOpenNewCertificate: () -> Unit,
    contentPadding: PaddingValues,
) {
    val ext = CertQTheme.colors
    val doc = setupState.primaryDoctor
    val inst = setupState.primaryInstitute

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CertQSpacing.screenHorizontalMargin,
            end = CertQSpacing.screenHorizontalMargin,
            top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                Text(
                    text = "CertQ Dashboard",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ext.mutedText,
                )
            }
        }

        if (!setupState.isReadyToIssue) {
            item {
                SetupRequiredBanner(onResumeSetup = onResumeSetup)
            }
        }

        item {
            CertQCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Active Practitioner & Institute",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(color = ext.subtleBorder)
                Text(
                    text = if (doc != null && doc.fullName.isNotBlank()) {
                        buildString {
                            append(doc.fullName)
                            if (doc.qualification.isNotBlank()) append(" · ${doc.qualification}")
                        }
                    } else {
                        "No primary doctor configured yet."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (doc != null && (doc.medicalCouncil.isNotBlank() || doc.registrationNumber.isNotBlank())) {
                    Text(
                        text = "${doc.medicalCouncil.ifBlank { "Council pending" }} · Reg: ${doc.registrationNumber.ifBlank { "Pending" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }
                Text(
                    text = if (inst != null && inst.name.isNotBlank()) {
                        inst.name
                    } else {
                        "No primary clinic / hospital configured yet."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Certificate Workflows (9)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CertQGhostButton(
                        text = "View All",
                        onClick = onOpenNewCertificate,
                    )
                }

                CertQCard {
                    val previewTypes = CertificateType.entries.take(4)
                    previewTypes.forEachIndexed { index, type ->
                        CertQListRow(
                            title = type.displayName,
                            subtitle = type.shortDescription,
                            leadingIcon = Icons.Rounded.Description,
                            onClick = onOpenNewCertificate,
                            showDivider = index < previewTypes.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PatientsScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
    ) {
        Text(
            text = "Patients",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        CertQInfoPanel(
            title = "Local Patient Directory Foundation",
            body = "Mandatory patient fields: Title, Name, DOB/Age, Primary Contact, Identification Mark 1, and Identification Mark 2. Aadhaar or unnecessary government IDs are never required.",
            tone = InfoPanelTone.INFO,
            icon = Icons.Rounded.People,
        )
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
    val ext = CertQTheme.colors

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        text = "New Certificate",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Nine dedicated certificate workflows. Certificate forms and PDF generation are planned for subsequent milestones.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ext.mutedText,
                    )
                }
            }

            if (!setupState.isReadyToIssue) {
                item {
                    SetupRequiredBanner(onResumeSetup = onResumeSetup)
                }
            }

            item {
                CertQCard {
                    val types = CertificateType.entries
                    types.forEachIndexed { index, type ->
                        CertQListRow(
                            title = type.displayName,
                            subtitle = type.shortDescription,
                            leadingIcon = Icons.Rounded.MedicalInformation,
                            onClick = {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        "${type.displayName} workflow is planned for a future milestone and cannot be issued yet.",
                                    )
                                }
                            },
                            showDivider = index < types.lastIndex,
                        )
                    }
                }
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
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
    ) {
        Text(
            text = "Certificate History",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        CertQInfoPanel(
            title = "Immutable Issued Records & Drafts",
            body = "No certificates have been issued yet. Issued certificates preserve historical doctor, institute, department, and patient snapshots.",
            tone = InfoPanelTone.INFO,
            icon = Icons.Rounded.History,
        )
    }
}

@Composable
fun MoreScreen(
    setupState: SetupSummaryState,
    onResumeSetup: () -> Unit,
    contentPadding: PaddingValues,
) {
    val ext = CertQTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CertQSpacing.screenHorizontalMargin,
            end = CertQSpacing.screenHorizontalMargin,
            top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(CertQSpacing.large),
    ) {
        item {
            Text(
                text = "More & Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        item {
            CertQCard {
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
                        Text(
                            text = "Setup & Organization",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        CertQStatusBadge(
                            label = if (setupState.isReadyToIssue) "Configured" else "Incomplete",
                            tone = if (setupState.isReadyToIssue) StatusBadgeTone.ENABLED else StatusBadgeTone.UNAVAILABLE,
                        )
                    }
                    CertQSecondaryButton(
                        text = if (setupState.isReadyToIssue) "Edit Setup" else "Resume Setup",
                        onClick = onResumeSetup,
                        modifier = Modifier.fillMaxWidth(0.45f),
                    )
                }

                HorizontalDivider(color = ext.subtleBorder)

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                    Text(
                        text = "App Lock & Encrypted Backup",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    CertQStatusBadge(
                        label = "Not yet available",
                        tone = StatusBadgeTone.UNAVAILABLE,
                    )
                    Text(
                        text = "Scheduled for dedicated security & backup milestones.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }

                HorizontalDivider(color = ext.subtleBorder)

                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.fine)) {
                    Text(
                        text = "About ${stringResource(R.string.app_name)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${stringResource(R.string.app_tagline)} · ${stringResource(R.string.splash_attribution)} · Apache License 2.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupRequiredBanner(onResumeSetup: () -> Unit) {
    CertQInfoPanel(
        title = "Setup Required Before Certificate Issuance",
        body = "You can explore CertQ now, but mandatory doctor and institute details must be completed before issuing certificates.",
        tone = InfoPanelTone.WARNING,
        icon = Icons.Rounded.WarningAmber,
        action = {
            CertQPrimaryButton(
                text = "Complete Setup",
                onClick = onResumeSetup,
            )
        },
    )
}
