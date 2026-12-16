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
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQEmptyState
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
    activeInstituteState: ActiveInstituteState?,
    activeDoctorState: ActiveDoctorState?,
    onResumeSetup: () -> Unit,
    onManageInstitutes: () -> Unit,
    onManageDoctors: () -> Unit,
    onOpenNewCertificate: () -> Unit,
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
                    CertQGhostButton(text = "Switch", onClick = onManageInstitutes)
                }
                HorizontalDivider(color = ext.subtleBorder)
                when (activeInstituteState) {
                    is ActiveInstituteState.Active -> {
                        Text(
                            text = activeInstituteState.institute.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${activeInstituteState.institute.address} · ${activeInstituteState.departments.size} dept(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                        val activeDocText = when (activeDoctorState) {
                            is ActiveDoctorState.Active -> "Active Doctor: ${activeDoctorState.doctor.fullName} (${activeDoctorState.doctor.qualification})"
                            is ActiveDoctorState.Unavailable -> activeDoctorState.reason
                            ActiveDoctorState.NoneSelected -> "No active doctor selected."
                            ActiveDoctorState.NoDoctors, null -> "No doctors configured yet."
                        }
                        Text(
                            text = activeDocText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (activeDoctorState is ActiveDoctorState.Unavailable) ext.onWarningSurface else ext.mutedText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                            CertQGhostButton(text = "Select Doctor", onClick = onManageDoctors)
                        }
                    }
                    is ActiveInstituteState.Unavailable -> {
                        Text(
                            text = "Previously selected institute is archived or unavailable. Tap Switch to select an active institute.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.onWarningSurface,
                        )
                    }
                    ActiveInstituteState.NoneSelected -> {
                        Text(
                            text = "No active institute selected. Tap Switch to choose an institute.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                    ActiveInstituteState.NoInstitutes, null -> {
                        Text(
                            text = "No institutes configured yet. Add an institute to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                }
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

                HorizontalDivider(color = ext.subtleBorder)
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
        CertQEmptyState(
            title = "Local Patient Directory",
            body = "No patients added yet. Mandatory fields for patient records: Title, Name, DOB/Age, Primary Contact, Identification Mark 1, and Identification Mark 2. Aadhaar or unnecessary government IDs are never required.",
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
                Column {
                    HorizontalDivider(color = ext.subtleBorder)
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
        CertQEmptyState(
            title = "No Certificates Issued Yet",
            body = "Issued certificates and saved drafts will appear here. Issued records preserve historical doctor, institute, department, and patient snapshots.",
            icon = Icons.Rounded.History,
        )
    }
}

@Composable
fun MoreScreen(
    setupState: SetupSummaryState,
    activeInstituteState: ActiveInstituteState?,
    activeDoctorState: ActiveDoctorState?,
    onResumeSetup: () -> Unit,
    onManageInstitutes: () -> Unit,
    onManageDepartments: (Long) -> Unit,
    onManageDoctors: () -> Unit,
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
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.medium)) {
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
                            text = "Institutes & Departments",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val orgSubtitle = when (activeInstituteState) {
                            is ActiveInstituteState.Active -> "Active: ${activeInstituteState.institute.name}"
                            is ActiveInstituteState.Unavailable -> "Active institute unavailable"
                            ActiveInstituteState.NoneSelected -> "Select an active institute"
                            ActiveInstituteState.NoInstitutes, null -> "No institutes configured"
                        }
                        Text(
                            text = orgSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                        if (activeInstituteState is ActiveInstituteState.Active) {
                            CertQGhostButton(
                                text = "Depts",
                                onClick = { onManageDepartments(activeInstituteState.institute.id) },
                            )
                        }
                        CertQGhostButton(
                            text = "Institutes",
                            onClick = onManageInstitutes,
                        )
                    }
                }

                HorizontalDivider(color = ext.subtleBorder)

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
                            text = "Doctors & Medical Councils",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val docSubtitle = when (activeDoctorState) {
                            is ActiveDoctorState.Active -> "Active: ${activeDoctorState.doctor.fullName}"
                            is ActiveDoctorState.Unavailable -> activeDoctorState.reason
                            ActiveDoctorState.NoneSelected -> "Select an active doctor"
                            ActiveDoctorState.NoDoctors, null -> "No doctors configured"
                        }
                        Text(
                            text = docSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                    CertQGhostButton(text = "Doctors", onClick = onManageDoctors)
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
