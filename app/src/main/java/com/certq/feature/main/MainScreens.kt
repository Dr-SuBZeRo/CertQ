package com.certq.feature.main

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.certq.BuildConfig
import com.certq.R
import com.certq.core.data.preferences.AppThemeMode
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
import com.certq.core.designsystem.component.CertQWordmark
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.domain.model.CertificateType
import kotlinx.coroutines.launch

@Composable
fun PatientsScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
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
                bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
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
                .padding(bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large),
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
                bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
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
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val ext = CertQTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun openExternalUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbarHostState.showSnackbar("No browser application found to open link.")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = maxOf(contentPadding.calculateTopPadding(), scaffoldPadding.calculateTopPadding()) + CertQSpacing.medium,
                bottom = maxOf(contentPadding.calculateBottomPadding(), scaffoldPadding.calculateBottomPadding()) + CertQSpacing.large,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "settings_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CertQWordmark(style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }
            }

            // A. Appearance
            item(key = "appearance") {
                SettingsGroupCard(title = "Appearance", icon = Icons.Rounded.ColorLens) {
                    Text(
                        text = "Theme Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    listOf(
                        AppThemeMode.SYSTEM to "System Default",
                        AppThemeMode.LIGHT to "Light",
                        AppThemeMode.DARK to "Dark",
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
                                .clickable { onSelectThemeMode(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = setupState.prefs.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    HorizontalDivider(color = ext.subtleBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Dynamic Color",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (dynamicColorSupported) {
                                    "Adapts surface accents to your device wallpaper on Android 12+."
                                } else {
                                    "Requires Android 12 or higher. Using CertQ clinical palette."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        Switch(
                            checked = setupState.prefs.dynamicColorEnabled && dynamicColorSupported,
                            onCheckedChange = onToggleDynamicColor,
                            enabled = dynamicColorSupported,
                        )
                    }
                }
            }

            // Practice & Organization
            item(key = "practice_org") {
                SettingsGroupCard(title = "Practice & Organization", icon = Icons.Rounded.LocalHospital) {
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
                                text = "Onboarding & Setup",
                                style = MaterialTheme.typography.titleSmall,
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

                    val orgSubtitle = when (activeInstituteState) {
                        is ActiveInstituteState.Active -> "Active: ${activeInstituteState.institute.name}"
                        is ActiveInstituteState.Unavailable -> "Active institute unavailable"
                        ActiveInstituteState.NoneSelected -> "Select an active institute"
                        ActiveInstituteState.NoInstitutes, null -> "No institutes configured"
                    }
                    CertQListRow(
                        title = "Institutes & Departments",
                        subtitle = orgSubtitle,
                        leadingIcon = Icons.Rounded.AccountTree,
                        onClick = onManageInstitutes,
                        showDivider = true,
                    )
                    if (activeInstituteState is ActiveInstituteState.Active) {
                        CertQListRow(
                            title = "Manage Departments",
                            subtitle = "${activeInstituteState.departments.size} department(s) in ${activeInstituteState.institute.name}",
                            leadingIcon = Icons.Rounded.AccountTree,
                            onClick = { onManageDepartments(activeInstituteState.institute.id) },
                            showDivider = true,
                        )
                    }

                    val docSubtitle = when (activeDoctorState) {
                        is ActiveDoctorState.Active -> "Active: ${activeDoctorState.doctor.fullName}"
                        is ActiveDoctorState.Unavailable -> activeDoctorState.reason
                        ActiveDoctorState.NoneSelected -> "Select an active doctor"
                        ActiveDoctorState.NoDoctors, null -> "No doctors configured"
                    }
                    CertQListRow(
                        title = "Doctors & Medical Councils",
                        subtitle = docSubtitle,
                        leadingIcon = Icons.Rounded.Badge,
                        onClick = onManageDoctors,
                        showDivider = false,
                    )
                }
            }

            // B. Security
            item(key = "security") {
                SettingsGroupCard(title = "Security", icon = Icons.Rounded.Lock) {
                    CertQStatusBadge(
                        label = "App Lock enforcement not yet active",
                        tone = StatusBadgeTone.UNAVAILABLE,
                    )
                    Text(
                        text = "App Lock (PIN / Biometric) preferences are captured during setup, while active lock enforcement is scheduled for a dedicated security milestone. App Lock is separate from encrypted backup protection; no PINs are stored in plain-text preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    HorizontalDivider(color = ext.subtleBorder)
                    Text(
                        text = "Screen-capture protection (FLAG_SECURE) is active on patient, certificate, and signature screens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }

            // C. Backup & Restore
            item(key = "backup_restore") {
                SettingsGroupCard(title = "Backup & Restore", icon = Icons.Rounded.Backup) {
                    CertQStatusBadge(
                        label = "Encrypted .certqbackup export/import not yet available",
                        tone = StatusBadgeTone.UNAVAILABLE,
                    )
                    Text(
                        text = "Portable password-protected AES-256-GCM (.certqbackup) export and verified restore are planned for a dedicated milestone. CertQ never simulates backup or restore success.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }

            // D. Application Updates
            item(key = "updates") {
                SettingsGroupCard(title = "Application Updates", icon = Icons.Rounded.SystemUpdate) {
                    Text(
                        text = "Installed Version: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "CertQ operates strictly offline without background update checks or INTERNET permission. Tap below to inspect official releases in your browser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    CertQSecondaryButton(
                        text = "Check for Updates",
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { openExternalUrl("https://github.com/Dr-SuBZeRo/CertQ/releases") },
                    )
                }
            }

            // E. About & Developer Information
            item(key = "about") {
                SettingsGroupCard(title = "About ${stringResource(R.string.app_name)}", icon = Icons.Rounded.Info) {
                    Text(
                        text = "${stringResource(R.string.app_name)} — ${stringResource(R.string.app_tagline)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · ${stringResource(R.string.splash_attribution)} · Apache License 2.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    HorizontalDivider(color = ext.subtleBorder)
                    CertQListRow(
                        title = "Developer Website",
                        subtitle = "https://dr-subzero.github.io/",
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { openExternalUrl("https://dr-subzero.github.io/") },
                        showDivider = true,
                    )
                    CertQListRow(
                        title = "Privacy Policy",
                        subtitle = "https://dr-subzero.github.io/privacy.html",
                        leadingIcon = Icons.Rounded.Policy,
                        onClick = { openExternalUrl("https://dr-subzero.github.io/privacy.html") },
                        showDivider = true,
                    )
                    CertQListRow(
                        title = "Source Repository",
                        subtitle = "https://github.com/Dr-SuBZeRo/CertQ",
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { openExternalUrl("https://github.com/Dr-SuBZeRo/CertQ") },
                        showDivider = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    val ext = CertQTheme.colors
    CertQCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(ext.selectedSurface, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ext.interactiveAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        HorizontalDivider(color = ext.subtleBorder)
        content()
    }
}

@Composable
internal fun SetupRequiredBanner(onResumeSetup: () -> Unit) {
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
