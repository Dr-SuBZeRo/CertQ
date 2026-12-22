package com.certq.feature.certificates

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.repository.IssuedCertificateSummary
import com.certq.core.data.repository.IssuedHistoryFilter
import com.certq.core.designsystem.component.CertQCard
import com.certq.core.designsystem.component.CertQEmptyState
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.designsystem.theme.certQPressScale
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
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
    val reducedMotion = rememberReducedMotionEnabled()
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val listState = rememberLazyListState()
    var lastTapMillis by remember { mutableLongStateOf(0L) }

    val safeNavigate: (() -> Unit) -> Unit = { action ->
        val now = System.currentTimeMillis()
        if (now - lastTapMillis > 450L) {
            lastTapMillis = now
            action()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CertQSpacing.screenHorizontalMargin,
            end = CertQSpacing.screenHorizontalMargin,
            top = contentPadding.calculateTopPadding() + CertQSpacing.medium,
            bottom = contentPadding.calculateBottomPadding() + CertQSpacing.large,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "history_header") {
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Text(
                    text = "Certificate History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Issued, voided, and replaced certificates with immutable snapshots",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
                CertQSecondaryButton(
                    text = "Saved Drafts",
                    leadingIcon = Icons.Rounded.History,
                    onClick = { safeNavigate(onOpenSavedDrafts) },
                )
            }
        }

        item(key = "history_search_filter") {
            CertQCard {
                CertQFormTextField(
                    value = query,
                    onValueChange = viewModel::updateSearch,
                    label = "Search by number, patient, type, institute, or doctor",
                    imeAction = ImeAction.Search,
                )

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
        }

        if (history.isEmpty()) {
            item(key = "history_empty") {
                CertQCard {
                    CertQEmptyState(
                        title = "No Issued Certificates",
                        body = "Issued certificates appear here with their permanent certificate number, snapshot, and preserved PDF.",
                        icon = Icons.Rounded.Description,
                    )
                }
            }
        } else {
            itemsIndexed(history, key = { _, item -> item.id }) { _, item ->
                IssuedCertificateBentoCard(
                    item = item,
                    dateText = dateFormat.format(Date(item.issuedAt)),
                    reducedMotion = reducedMotion,
                    onClick = { safeNavigate { onOpenDetail(item.id) } },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun IssuedCertificateBentoCard(
    item: IssuedCertificateSummary,
    dateText: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val statusTone = when (item.status) {
        CertificateLifecycleStatus.ISSUED -> StatusBadgeTone.ENABLED
        CertificateLifecycleStatus.VOIDED -> StatusBadgeTone.UNAVAILABLE
        else -> StatusBadgeTone.DISABLED
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certQPressScale(pressed && !reducedMotion)
            .semantics {
                contentDescription = "Open ${item.certificateType.displayName}, ${item.certificateNumber} for ${item.patientName}"
            },
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = CertQElevation.subtle,
        border = BorderStroke(
            width = 0.8.dp,
            color = if (pressed) ext.interactiveAccent.copy(alpha = 0.45f) else ext.subtleBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.selectedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = ext.interactiveAccent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.certificateNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.interactiveAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CertQStatusBadge(
                        label = item.status.label,
                        tone = statusTone,
                    )
                }

                Text(
                    text = "${item.patientName} · ${item.certificateType.displayName}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "${item.instituteName} · $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = ext.mutedText,
                modifier = Modifier.size(20.dp),
            )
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
    val detailState by viewModel.observeDetailState(certificateId)
        .collectAsStateWithLifecycle(initialValue = CertificateDetailUiState.Loading)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH) }
    val ext = CertQTheme.colors
    val reducedMotion = rememberReducedMotionEnabled()

    var sectionsVisible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) sectionsVisible = true
    }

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
        val data = when (val state = detailState) {
            CertificateDetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CertQProgressIndicator(description = "Loading certificate details")
                }
                return@Scaffold
            }
            CertificateDetailUiState.NotFound -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(CertQSpacing.screenHorizontalMargin),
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
            is CertificateDetailUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(CertQSpacing.screenHorizontalMargin),
                    contentAlignment = Alignment.Center,
                ) {
                    CertQInfoPanel(
                        title = "Unable to Load Certificate",
                        body = state.message,
                        tone = InfoPanelTone.WARNING,
                        icon = Icons.Rounded.Description,
                    )
                }
                return@Scaffold
            }
            is CertificateDetailUiState.Loaded -> state.detail
        }

        val entranceAlpha by animateFloatAsState(
            targetValue = if (sectionsVisible || reducedMotion) 1f else 0f,
            animationSpec = if (reducedMotion) tween(0) else tween(220, easing = FastOutSlowInEasing),
            label = "cert_detail_alpha",
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = entranceAlpha },
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = innerPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = innerPadding.calculateBottomPadding() + CertQSpacing.extraLarge,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "cert_identity") {
                CertQCard {
                    Text(
                        text = "CERTIFICATE IDENTITY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.interactiveAccent,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = data.entity.certificateNumber ?: "Issued",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CertQStatusBadge(
                            label = data.status.label,
                            tone = when (data.status) {
                                CertificateLifecycleStatus.ISSUED -> StatusBadgeTone.ENABLED
                                CertificateLifecycleStatus.VOIDED -> StatusBadgeTone.UNAVAILABLE
                                else -> StatusBadgeTone.DISABLED
                            },
                        )
                    }
                    HorizontalDivider(color = ext.subtleBorder)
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

            item(key = "cert_snapshot") {
                CertQCard {
                    Text(
                        text = "IMMUTABLE ISSUANCE SNAPSHOT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.interactiveAccent,
                    )
                    Text(
                        text = "Patient, Practitioner & Institute",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    DetailRow("Patient", "${data.patient.title} ${data.patient.fullName} (${PatientDobAgeHelper.formatDisplay(data.patient.dobOrAge)})")
                    DetailRow("Identification Marks", "(1) ${data.patient.identificationMark1}\n(2) ${data.patient.identificationMark2}")
                    HorizontalDivider(color = ext.subtleBorder)
                    DetailRow("Institute", "${data.institute.name}\n${data.institute.address}\nContact: ${data.institute.contactNumber}")
                    data.department?.let { DetailRow("Department", it.name) }
                    DetailRow("Doctor", "${data.doctor.fullName} (${data.doctor.qualification})\n${data.doctor.medicalCouncil} · Reg: ${data.doctor.registrationNumber}")
                }
            }

            item(key = "cert_wording") {
                CertQCard {
                    Text(
                        text = "FINAL CERTIFICATE WORDING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.interactiveAccent,
                    )
                    Text(
                        text = data.wordingText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            item(key = "cert_actions") {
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
                item(key = "cert_watermark_notice") {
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
