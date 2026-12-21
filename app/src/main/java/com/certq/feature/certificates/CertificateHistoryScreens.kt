package com.certq.feature.certificates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.repository.IssuedHistoryFilter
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
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.pdf.CertificatePrintAndShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CertificateHistoryScreen(
    viewModel: CertificateHistoryViewModel,
    onOpenDetail: (Long) -> Unit,
    onOpenSavedDrafts: () -> Unit,
    contentPadding: PaddingValues,
) {
    val history by viewModel.issuedHistory.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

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
                    text = "Certificate History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Issued, voided, and replaced certificates with immutable snapshots",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
                CertQSecondaryButton(
                    text = "Saved Drafts",
                    leadingIcon = Icons.Rounded.History,
                    onClick = onOpenSavedDrafts,
                )
            }
        }

        item {
            CertQFormTextField(
                value = query,
                onValueChange = viewModel::updateSearch,
                label = "Search by number, patient, type, institute, or doctor",
                imeAction = ImeAction.Search,
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CertQSpacing.small),
                verticalArrangement = Arrangement.spacedBy(CertQSpacing.small),
            ) {
                IssuedHistoryFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { viewModel.updateFilter(option) },
                        label = { Text(option.label) },
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                CertQEmptyState(
                    title = "No Issued Certificates",
                    body = "Issued certificates appear here with their permanent certificate number, snapshot, and preserved PDF.",
                    icon = Icons.Rounded.Description,
                )
            }
        } else {
            itemsIndexed(history, key = { _, item -> item.id }) { index, item ->
                CertQListRow(
                    title = "${item.certificateNumber} · ${item.patientName}",
                    subtitle = "${item.certificateType.displayName} · ${item.status.label} · ${item.instituteName} · ${dateFormat.format(Date(item.issuedAt))}",
                    leadingIcon = Icons.Rounded.PictureAsPdf,
                    onClick = { onOpenDetail(item.id) },
                    showDivider = index < history.lastIndex,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificateDetailScreen(
    certificateId: Long,
    viewModel: CertificateHistoryViewModel,
    onBack: () -> Unit,
    onOpenCertificate: (Long) -> Unit,
    onOpenReplacementDraft: (Long) -> Unit,
) {
    val detail by viewModel.observeDetail(certificateId).collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH) }

    var showVoidDialog by remember { mutableStateOf(false) }
    var voidReason by remember { mutableStateOf("") }
    var showReplaceDialog by remember { mutableStateOf(false) }
    var replaceReason by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is HistoryUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    if (showVoidDialog) {
        AlertDialog(
            onDismissRequest = { showVoidDialog = false },
            title = { Text("Void Certificate?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        "Voiding preserves the original record, certificate number, and PDF bytes permanently. Exports will carry a VOIDED watermark.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    CertQFormTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = "Void Reason *",
                        singleLine = false,
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = voidReason.isNotBlank(),
                    onClick = {
                        val reason = voidReason
                        showVoidDialog = false
                        voidReason = ""
                        viewModel.voidCertificate(certificateId, reason)
                    },
                ) {
                    Text("Confirm Void")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text("Create Replacement Certificate?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        "Creates a linked replacement draft with a new certificate number upon issuance. The original certificate and its PDF remain preserved.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    CertQFormTextField(
                        value = replaceReason,
                        onValueChange = { replaceReason = it },
                        label = "Replacement Reason *",
                        singleLine = false,
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = replaceReason.isNotBlank(),
                    onClick = {
                        val reason = replaceReason
                        showReplaceDialog = false
                        replaceReason = ""
                        viewModel.createReplacementDraft(certificateId, reason, onOpenReplacementDraft)
                    },
                ) {
                    Text("Create Draft")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Issued Certificate", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val data = detail
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CertQEmptyState(
                    title = "Certificate Not Found",
                    body = "The requested issued certificate could not be loaded.",
                    icon = Icons.Rounded.Description,
                )
            }
            return@Scaffold
        }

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
                CertQCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = data.entity.certificateNumber ?: "Issued",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        CertQStatusBadge(
                            label = data.status.label,
                            tone = when (data.status) {
                                CertificateLifecycleStatus.ISSUED -> StatusBadgeTone.ENABLED
                                CertificateLifecycleStatus.VOIDED -> StatusBadgeTone.UNAVAILABLE
                                else -> StatusBadgeTone.DISABLED
                            },
                        )
                    }
                    DetailRow("Certificate Type", data.certificateType.displayName)
                    DetailRow("Issue Date", dateFormat.format(Date(data.entity.issuedAt ?: data.entity.updatedAt)))
                    DetailRow("Paper Size", data.paperSize.label)
                    data.config.place?.let { DetailRow("Place", it) }
                    if (data.entity.voidReason != null) {
                        DetailRow("Void Reason", data.entity.voidReason)
                    }
                    if (data.entity.replacementReason != null) {
                        DetailRow("Replacement Reason", data.entity.replacementReason)
                    }
                    data.entity.parentCertificateId?.let { parentId ->
                        CertQGhostButton(
                            text = "View Original Certificate (#$parentId)",
                            onClick = { onOpenCertificate(parentId) },
                        )
                    }
                    data.entity.replacedByCertificateId?.let { repId ->
                        CertQGhostButton(
                            text = "View Replacement Certificate (#$repId)",
                            onClick = { onOpenCertificate(repId) },
                        )
                    }
                }
            }

            item {
                CertQCard {
                    Text("Immutable Issuance Snapshot", style = MaterialTheme.typography.titleMedium)
                    DetailRow("Patient", "${data.patient.title} ${data.patient.fullName} (${PatientDobAgeHelper.formatDisplay(data.patient.dobOrAge)})")
                    DetailRow("Identification Marks", "(1) ${data.patient.identificationMark1}\n(2) ${data.patient.identificationMark2}")
                    HorizontalDivider(color = CertQTheme.colors.subtleBorder)
                    DetailRow("Institute", "${data.institute.name}\n${data.institute.address}\nContact: ${data.institute.contactNumber}")
                    data.department?.let { DetailRow("Department", it.name) }
                    DetailRow("Doctor", "${data.doctor.fullName} (${data.doctor.qualification})\n${data.doctor.medicalCouncil} · Reg: ${data.doctor.registrationNumber}")
                }
            }

            item {
                CertQCard {
                    Text("Final Certificate Wording", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = data.wordingText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertQPrimaryButton(
                        text = "Preview PDF",
                        leadingIcon = Icons.Rounded.PictureAsPdf,
                        onClick = {
                            viewModel.preparePdf(certificateId) { file, _ ->
                                CertificatePrintAndShareHelper.openPdfPreview(context, file)
                                    .onFailure { viewModel.emitMessage(it.message ?: "No PDF viewer found.") }
                            }
                        },
                    )
                    CertQSecondaryButton(
                        text = "Print PDF",
                        leadingIcon = Icons.Rounded.Print,
                        onClick = {
                            viewModel.preparePdf(certificateId) { file, d ->
                                CertificatePrintAndShareHelper.printPdf(
                                    context = context,
                                    jobName = d.entity.certificateNumber ?: "CertQ_Certificate",
                                    pdfFile = file,
                                ).onFailure { viewModel.emitMessage(it.message ?: "Unable to start print job.") }
                            }
                        },
                    )
                    CertQSecondaryButton(
                        text = "Share PDF",
                        leadingIcon = Icons.Rounded.Share,
                        onClick = {
                            viewModel.preparePdf(certificateId) { file, d ->
                                CertificatePrintAndShareHelper.sharePdf(
                                    context = context,
                                    certificateNumber = d.entity.certificateNumber ?: "",
                                    pdfFile = file,
                                ).onFailure { viewModel.emitMessage(it.message ?: "No share app found.") }
                            }
                        },
                    )

                    if (data.status == CertificateLifecycleStatus.ISSUED) {
                        CertQGhostButton(
                            text = "Void Certificate",
                            leadingIcon = Icons.Rounded.Block,
                            onClick = { showVoidDialog = true },
                        )
                    }
                    if (data.status == CertificateLifecycleStatus.ISSUED || data.status == CertificateLifecycleStatus.VOIDED) {
                        CertQGhostButton(
                            text = "Create Replacement Certificate",
                            leadingIcon = Icons.Rounded.FindReplace,
                            onClick = { showReplaceDialog = true },
                        )
                    }
                }
            }

            if (data.status == CertificateLifecycleStatus.VOIDED || data.status == CertificateLifecycleStatus.REPLACED) {
                item {
                    CertQInfoPanel(
                        title = "Watermarked Export Policy",
                        body = "The original issued PDF bytes remain preserved. Previewing, printing, or sharing this ${data.status.label.lowercase(Locale.ROOT)} certificate exports a copy with a ${data.status.name} watermark.",
                        tone = InfoPanelTone.WARNING,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CertQTheme.colors.mutedText,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
