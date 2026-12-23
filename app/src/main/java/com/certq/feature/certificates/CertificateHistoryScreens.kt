package com.certq.feature.certificates

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.CertificateDraftSummary
import com.certq.core.data.repository.IssuedCertificateSummary
import com.certq.core.data.repository.IssuedHistoryFilter
import com.certq.core.designsystem.component.CertQEmptyState
import com.certq.core.designsystem.component.CertQFormTextField
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQInfoPanel
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.component.CertQSecondaryButton
import com.certq.core.designsystem.component.InfoPanelTone
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.DoctorNameFormatter
import com.certq.core.domain.validation.PatientAgeCalculator
import com.certq.core.domain.validation.PatientAgeDisplay
import com.certq.core.pdf.CertificatePrintAndShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private enum class CertificateLandingFilter(val label: String) {
    ALL("All"),
    ISSUED("Issued"),
    DRAFTS("Drafts"),
    ARCHIVED("Archived"),
}

private sealed interface CertificateLandingRecord {
    val sortKey: String
    val timestampMillis: Long

    data class Issued(val item: IssuedCertificateSummary) : CertificateLandingRecord {
        override val sortKey: String = "issued_${item.id}"
        override val timestampMillis: Long = item.issuedAt
    }

    data class Draft(val item: CertificateDraftSummary) : CertificateLandingRecord {
        override val sortKey: String = "draft_${item.id}"
        override val timestampMillis: Long = item.updatedAt
    }
}

@Composable
fun CertificateHistoryScreen(
    viewModel: CertificateHistoryViewModel,
    activeInstituteState: ActiveInstituteState? = null,
    activeDoctorState: ActiveDoctorState? = null,
    allDrafts: List<CertificateDraftSummary> = emptyList(),
    onOpenDetail: (Long) -> Unit,
    onOpenDraft: (Long) -> Unit = {},
    onNewCertificate: () -> Unit = {},
    onQuickStartWorkflow: (CertificateType) -> Unit = { onNewCertificate() },
    onOpenSavedDrafts: () -> Unit,
    contentPadding: PaddingValues,
) {
    val issuedHistory by viewModel.issuedHistory.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val reducedMotion = rememberReducedMotionEnabled()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val listState = rememberLazyListState()
    var selectedFilter by rememberSaveable { mutableStateOf(CertificateLandingFilter.ALL) }
    var pendingShareItem by remember { mutableStateOf<IssuedCertificateSummary?>(null) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }

    val safeNavigate: (() -> Unit) -> Unit = { action ->
        val now = System.currentTimeMillis()
        if (now - lastTapMillis > 450L) {
            lastTapMillis = now
            action()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.updateFilter(IssuedHistoryFilter.ALL)
        viewModel.events.collect { event ->
            if (event is HistoryUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val activeInstitute = (activeInstituteState as? ActiveInstituteState.Active)?.institute
    val activeDoctor = (activeDoctorState as? ActiveDoctorState.Active)?.doctor

    val activeDraftCount = remember(allDrafts) {
        allDrafts.count { it.status != CertificateDraftStatus.ARCHIVED_DRAFT }
    }

    val cleanQuery = remember(query) { query.trim().lowercase(Locale.ROOT) }
    val filteredRecords = remember(issuedHistory, allDrafts, selectedFilter, cleanQuery) {
        val issuedRecords = issuedHistory.map { CertificateLandingRecord.Issued(it) }
        val nonArchivedDrafts = allDrafts
            .filter { it.status != CertificateDraftStatus.ARCHIVED_DRAFT }
            .map { CertificateLandingRecord.Draft(it) }
        val archivedDrafts = allDrafts
            .filter { it.status == CertificateDraftStatus.ARCHIVED_DRAFT }
            .map { CertificateLandingRecord.Draft(it) }

        val byTab = when (selectedFilter) {
            CertificateLandingFilter.ALL -> issuedRecords + nonArchivedDrafts
            CertificateLandingFilter.ISSUED -> issuedRecords
            CertificateLandingFilter.DRAFTS -> nonArchivedDrafts
            CertificateLandingFilter.ARCHIVED -> archivedDrafts
        }

        val searched = if (cleanQuery.isEmpty()) {
            byTab
        } else {
            byTab.filter { record ->
                when (record) {
                    is CertificateLandingRecord.Issued -> {
                        val i = record.item
                        i.patientName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            i.certificateNumber.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            i.certificateType.displayName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            i.doctorName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            i.id.toString() == cleanQuery
                    }
                    is CertificateLandingRecord.Draft -> {
                        val d = record.item
                        d.patientName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            d.certificateType.displayName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            d.doctorName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                            d.id.toString() == cleanQuery
                    }
                }
            }
        }
        searched.sortedByDescending { it.timestampMillis }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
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
            // 1. Dynamic Context Header
            item(key = "cert_landing_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Certificate History",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Manage templates, drafts, and issued records.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.selectedSurface,
                        border = BorderStroke(0.6.dp, ext.interactiveAccent.copy(alpha = 0.30f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalHospital,
                                contentDescription = null,
                                tint = ext.interactiveAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            val contextLabel = when {
                                activeInstitute != null && activeDoctor != null ->
                                    "${activeInstitute.name} • ${DoctorNameFormatter.formatDisplayName(activeDoctor.fullName)}, ${activeDoctor.qualification}"
                                activeInstitute != null ->
                                    "${activeInstitute.name} • Select active doctor"
                                else ->
                                    "Active institute & doctor not configured"
                            }
                            Text(
                                text = contextLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.onSelectedSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    CertificatePrimaryGradientButton(
                        text = "New Certificate",
                        leadingIcon = Icons.Rounded.Add,
                        onClick = { safeNavigate(onNewCertificate) },
                    )
                }
            }

            // 2. Quick Statistics Bento Row
            item(key = "cert_kpi_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CertificateKpiTile(
                        label = "Issued",
                        value = issuedHistory.size.toString(),
                        accent = CertQColors.ClinicalGreen,
                        modifier = Modifier.weight(1f),
                    )
                    CertificateKpiTile(
                        label = "Drafts",
                        value = activeDraftCount.toString(),
                        accent = CertBentoTokens.AmberAccent,
                        modifier = Modifier.weight(1f),
                    )
                    CertificateKpiTile(
                        label = "Templates",
                        value = CertificateType.entries.size.toString(),
                        accent = ext.interactiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 3. Unified Search & 4-Option Segmented Filter
            item(key = "cert_search_filter") {
                CertificateBentoCard {
                    CertificateSearchField(
                        query = query,
                        onQueryChange = viewModel::updateSearch,
                        reducedMotion = reducedMotion,
                    )
                    CertificateSegmentedFilterBar(
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        reducedMotion = reducedMotion,
                    )
                }
            }

            // 4. Preserved Saved Drafts Section
            item(key = "cert_saved_drafts_section") {
                CertificateBentoCard(
                    eyebrow = "Draft Workspace",
                    title = "Saved Certificate Drafts",
                    subtitle = "$activeDraftCount active draft(s) saved locally without consuming certificate numbers",
                    icon = Icons.Rounded.History,
                ) {
                    CertQSecondaryButton(
                        text = "Open Saved Drafts",
                        leadingIcon = Icons.Rounded.History,
                        onClick = { safeNavigate(onOpenSavedDrafts) },
                    )
                }
            }

            // 6. Recent & Filtered Certificate List
            if (filteredRecords.isEmpty()) {
                item(key = "cert_landing_empty") {
                    CertificateBentoCard {
                        when {
                            cleanQuery.isNotEmpty() -> {
                                CertQEmptyState(
                                    title = "No Matching Certificates",
                                    body = "No certificates match \"$query\" in ${selectedFilter.label.lowercase(Locale.ROOT)} records.",
                                    icon = Icons.Rounded.Search,
                                )
                            }
                            selectedFilter != CertificateLandingFilter.ALL -> {
                                CertQEmptyState(
                                    title = "No ${selectedFilter.label} Records",
                                    body = "There are no records in the ${selectedFilter.label.lowercase(Locale.ROOT)} view yet.",
                                    icon = Icons.Rounded.Description,
                                )
                            }
                            else -> {
                                CertQEmptyState(
                                    title = "No Certificates Created Yet",
                                    body = "Create a new draft or issue a medical certificate to see records here.",
                                    icon = Icons.Rounded.Description,
                                )
                            }
                        }
                        if (cleanQuery.isNotEmpty() || selectedFilter != CertificateLandingFilter.ALL) {
                            CertQSecondaryButton(
                                text = "Clear Filters",
                                onClick = {
                                    viewModel.updateSearch("")
                                    selectedFilter = CertificateLandingFilter.ALL
                                },
                            )
                        }
                        CertificatePrimaryGradientButton(
                            text = "New Certificate",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { safeNavigate(onNewCertificate) },
                        )
                    }
                }
            } else {
                itemsIndexed(filteredRecords, key = { _, rec -> rec.sortKey }) { _, record ->
                    when (record) {
                        is CertificateLandingRecord.Issued -> {
                            IssuedCertificateBentoCard(
                                item = record.item,
                                dateText = dateFormat.format(Date(record.item.issuedAt)),
                                reducedMotion = reducedMotion,
                                onClick = { safeNavigate { onOpenDetail(record.item.id) } },
                                onSharePdf = {
                                    pendingShareItem = record.item
                                },
                                onPrintPdf = {
                                    viewModel.preparePdf(record.item.id) { file, d ->
                                        CertificatePrintAndShareHelper.printPdf(
                                            context = context,
                                            jobName = d.entity.certificateNumber ?: "CertQ_Certificate",
                                            pdfFile = file,
                                        ).onFailure { viewModel.emitMessage(it.message ?: "Unable to start print job.") }
                                    }
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        is CertificateLandingRecord.Draft -> {
                            DraftCertificateLandingCard(
                                item = record.item,
                                dateText = dateFormat.format(Date(record.item.updatedAt)),
                                reducedMotion = reducedMotion,
                                onClick = { safeNavigate { onOpenDraft(record.item.id) } },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + CertQSpacing.medium),
        )

        pendingShareItem?.let { target ->
            com.certq.core.designsystem.component.BentoConfirmationDialog(
                title = "Share Certificate ${target.certificateNumber}?",
                message = "Certificate Type: ${target.certificateType.displayName}\n\nThis opens the Android share sheet for the PDF file. Cancelling leaves the certificate unchanged.",
                confirmText = "Share PDF",
                onConfirm = {
                    val certId = target.id
                    pendingShareItem = null
                    viewModel.preparePdf(certId) { file, d ->
                        CertificatePrintAndShareHelper.sharePdf(
                            context = context,
                            certificateNumber = d.entity.certificateNumber ?: "",
                            pdfFile = file,
                        ).onFailure { viewModel.emitMessage(it.message ?: "No share app found.") }
                    }
                },
                onDismiss = { pendingShareItem = null },
            )
        }
    }
}

@Composable
private fun CertificateKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, ext.subtleBorder),
        shadowElevation = CertQElevation.subtle,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                ),
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CertificateSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    reducedMotion: Boolean,
) {
    val ext = CertQTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) ext.interactiveAccent else ext.subtleBorder,
        animationSpec = if (reducedMotion) tween(0) else tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "cert_search_border",
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = "Search by patient, number, ID, or type",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = ext.interactiveAccent,
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(150)),
                exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)),
            ) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
            focusedBorderColor = borderColor,
            unfocusedBorderColor = borderColor,
            cursorColor = ext.interactiveAccent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusEvent { isFocused = it.isFocused },
    )
}

@Composable
private fun CertificateSegmentedFilterBar(
    selectedFilter: CertificateLandingFilter,
    onSelectFilter: (CertificateLandingFilter) -> Unit,
    reducedMotion: Boolean,
) {
    val ext = CertQTheme.colors
    val density = LocalDensity.current
    val options = remember { CertificateLandingFilter.entries }
    val selectedIndex = options.indexOf(selectedFilter).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, ext.subtleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            val segmentWidth = (maxWidth / options.size).coerceAtLeast(48.dp)
            val targetX = with(density) { (segmentWidth * selectedIndex).toPx() }
            val indicatorX by animateFloatAsState(
                targetValue = targetX,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = 380f)
                },
                label = "cert_filter_slide",
            )

            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .height(44.dp)
                    .graphicsLayer { translationX = indicatorX }
                    .clip(RoundedCornerShape(18.dp))
                    .background(ext.interactiveAccent.copy(alpha = 0.18f))
                    .border(
                        width = 0.8.dp,
                        color = ext.interactiveAccent.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp),
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEach { option ->
                    val isSelected = option == selectedFilter
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) ext.interactiveAccent else ext.mutedText,
                        animationSpec = tween(150),
                        label = "cert_filter_text",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .certificateBentoPressScale(pressed, reducedMotion)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectFilter(option) },
                            )
                            .semantics { contentDescription = "${option.label} certificates filter" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun QuickWorkflowTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (pressed) ext.interactiveAccent.copy(alpha = 0.50f) else ext.subtleBorder,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 84.dp)
            .certificateBentoPressScale(pressed, reducedMotion),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ext.interactiveAccent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IssuedCertificateBentoCard(
    item: IssuedCertificateSummary,
    dateText: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val badgeTone = when (item.status) {
        CertificateLifecycleStatus.ISSUED -> CertificateBadgeTone.ISSUED
        CertificateLifecycleStatus.VOIDED -> CertificateBadgeTone.VOIDED
        else -> CertificateBadgeTone.ARCHIVED
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certificateBentoPressScale(pressed, reducedMotion)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.certificateNumber,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = ext.interactiveAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CertificateBentoStatusBadge(
                            label = item.status.label,
                            tone = badgeTone,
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
                        text = "${DoctorNameFormatter.formatDisplayName(item.doctorName)} · $dateText",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                        ),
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

            if (item.status == CertificateLifecycleStatus.ISSUED) {
                HorizontalDivider(color = ext.subtleBorder, thickness = 0.6.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CertQGhostButton(
                        text = "Share PDF",
                        leadingIcon = Icons.Rounded.Share,
                        onClick = onSharePdf,
                    )
                    CertQGhostButton(
                        text = "Print PDF",
                        leadingIcon = Icons.Rounded.Print,
                        onClick = onPrintPdf,
                    )
                }
            }
        }

    }
}

@Composable
private fun DraftCertificateLandingCard(
    item: CertificateDraftSummary,
    dateText: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val badgeTone = if (item.status == CertificateDraftStatus.ARCHIVED_DRAFT) {
        CertificateBadgeTone.ARCHIVED
    } else {
        CertificateBadgeTone.DRAFT
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .certificateBentoPressScale(pressed, reducedMotion)
            .semantics {
                contentDescription = "Resume ${item.certificateType.displayName} draft for ${item.patientName}"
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.certificateType.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CertificateBentoStatusBadge(
                            label = item.status.label,
                            tone = badgeTone,
                        )
                    }

                    Text(
                        text = item.patientName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "Draft — Not Issued · Updated $dateText · ${DoctorNameFormatter.formatDisplayName(item.doctorName)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                        ),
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

            HorizontalDivider(color = ext.subtleBorder, thickness = 0.6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                CertQGhostButton(
                    text = "Resume Draft",
                    leadingIcon = Icons.Rounded.Edit,
                    onClick = onClick,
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
    onOpenHistory: () -> Unit = onBack,
) {
    val detailState by viewModel.observeDetailState(certificateId)
        .collectAsStateWithLifecycle(initialValue = CertificateDetailUiState.Loading)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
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
    var showShareConfirmDialog by remember { mutableStateOf(false) }
    var replaceReason by remember { mutableStateOf("") }
    var isSavingLocalPdf by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isSavingLocalPdf = true
        viewModel.preparePdf(certificateId) { file, _ ->
            coroutineScope.launch {
                val writeResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            FileInputStream(file).use { input ->
                                input.copyTo(out)
                            }
                        } ?: error("Unable to open selected save destination.")
                    }
                }
                isSavingLocalPdf = false
                writeResult
                    .onSuccess { viewModel.emitMessage("PDF saved to selected location.") }
                    .onFailure { viewModel.emitMessage(it.message ?: "Failed to save PDF locally.") }
            }
        }
    }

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
            shape = RoundedCornerShape(22.dp),
            containerColor = ext.heroSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = ext.mutedText,
            title = {
                Text(
                    "Void Certificate?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        "Voiding preserves the original record, certificate number, and PDF bytes permanently. Exports will carry a VOIDED watermark.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    CertificateBentoTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = "Void Reason",
                        isRequired = true,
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
                    Text("Confirm Void", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidDialog = false }) {
                    Text("Cancel", color = ext.mutedText)
                }
            },
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = ext.heroSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = ext.mutedText,
            title = {
                Text(
                    "Create Replacement Certificate?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        "Creates a linked replacement draft with a new certificate number upon issuance. The original certificate and its PDF remain preserved.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    CertificateBentoTextField(
                        value = replaceReason,
                        onValueChange = { replaceReason = it },
                        label = "Replacement Reason",
                        isRequired = true,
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
                    Text("Create Draft", color = ext.interactiveAccent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceDialog = false }) {
                    Text("Cancel", color = ext.mutedText)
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

        val badgeTone = when (data.status) {
            CertificateLifecycleStatus.ISSUED -> CertificateBadgeTone.ISSUED
            CertificateLifecycleStatus.VOIDED -> CertificateBadgeTone.VOIDED
            else -> CertificateBadgeTone.ARCHIVED
        }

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
            // Issued Status Header + Identity & Context Card
            item(key = "cert_identity") {
                CertificateBentoCard(
                    eyebrow = if (data.status == CertificateLifecycleStatus.ISSUED) {
                        "Certificate Successfully Issued"
                    } else {
                        "Immutable Certificate Record"
                    },
                    title = data.entity.certificateNumber ?: "Issued",
                    subtitle = data.certificateType.displayName,
                    icon = Icons.Rounded.CheckCircle,
                    highlighted = data.status == CertificateLifecycleStatus.ISSUED,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Status",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                        CertificateBentoStatusBadge(
                            label = data.status.label,
                            tone = badgeTone,
                        )
                    }
                    HorizontalDivider(color = ext.subtleBorder)
                    DetailRow("Issue Date", dateFormat.format(Date(data.entity.issuedAt ?: data.entity.updatedAt)), tabular = true)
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

            // Patient, Practitioner, and Institute Card (no "Immutable Snapshot" heading)
            item(key = "cert_snapshot") {
                val issueMillis = data.entity.issuedAt ?: data.entity.updatedAt
                val issueLocalDate = remember(issueMillis) {
                    Instant.ofEpochMilli(issueMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                }
                val ageText = remember(data.patient.dobOrAge, issueLocalDate) {
                    when (val disp = PatientAgeCalculator.resolveDisplay(data.patient.dobOrAge, issueLocalDate)) {
                        is PatientAgeDisplay.CurrentAge -> "${disp.years} years"
                        is PatientAgeDisplay.AgeAtRegistration -> "${disp.years} years (at registration)"
                        is PatientAgeDisplay.LegacyRaw -> disp.raw
                        PatientAgeDisplay.Unavailable -> null
                    }
                }
                CertificateBentoCard(
                    title = "Patient, Practitioner, and Institute",
                    icon = Icons.Rounded.Badge,
                ) {
                    DetailRow("Patient Name", "${data.patient.title} ${data.patient.fullName}".trim())
                    DetailRow("Patient ID", "#${data.entity.patientId}", tabular = true)
                    if (!ageText.isNullOrBlank()) {
                        DetailRow("Age", ageText, tabular = true)
                    }
                    data.patient.gender?.takeIf { it.isNotBlank() }?.let { DetailRow("Sex", it) }
                    data.patient.relativeName?.takeIf { it.isNotBlank() }?.let { relName ->
                        val relLabel = data.patient.resolvedRelationshipLabel() ?: "Guardian / Relative"
                        DetailRow(relLabel, relName)
                    }
                    data.patient.address?.takeIf { it.isNotBlank() }?.let { DetailRow("Address", it) }
                    DetailRow("Identification Marks", "(1) ${data.patient.identificationMark1}\n(2) ${data.patient.identificationMark2}")
                    HorizontalDivider(color = ext.subtleBorder)
                    val formattedDoctor = DoctorNameFormatter.formatDisplayName(data.doctor.fullName)
                    DetailRow(
                        "Practitioner",
                        buildString {
                            append("$formattedDoctor, ${data.doctor.qualification}")
                            data.doctor.specialization?.takeIf { it.isNotBlank() }?.let { append("\n$it") }
                            append("\n${data.doctor.medicalCouncil}")
                            append("\nReg. No.: ${data.doctor.registrationNumber}")
                        },
                    )
                    HorizontalDivider(color = ext.subtleBorder)
                    DetailRow(
                        "Institute",
                        buildString {
                            append(data.institute.name)
                            if (data.institute.address.isNotBlank()) append("\n${data.institute.address}")
                            if (data.institute.contactNumber.isNotBlank()) append("\nContact: ${data.institute.contactNumber}")
                        },
                    )
                    data.department?.let { DetailRow("Department", it.name) }
                }
            }

            // Final Certificate Summary & Wording
            item(key = "cert_wording") {
                CertificateBentoCard(
                    eyebrow = "Final Certificate Summary",
                    title = "Issued Clinical Wording",
                    icon = Icons.Rounded.Description,
                ) {
                    Text(
                        text = data.wordingText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Document Actions (Save PDF Locally, Preview, Share, Print, Void, Replace, History)
            item(key = "cert_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertificatePrimaryGradientButton(
                        text = "Save PDF Locally",
                        leadingIcon = Icons.Rounded.Download,
                        loading = isSavingLocalPdf,
                        onClick = {
                            val safeName = (data.entity.certificateNumber ?: "CertQ_Certificate")
                                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                            savePdfLauncher.launch("$safeName.pdf")
                        },
                    )
                    CertQSecondaryButton(
                        text = "Preview PDF",
                        leadingIcon = Icons.Rounded.PictureAsPdf,
                        onClick = {
                            viewModel.preparePdf(certificateId) { file, _ ->
                                CertificatePrintAndShareHelper.openPdfPreview(context, file)
                                    .onFailure { viewModel.emitMessage(it.message ?: "No PDF viewer found.") }
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CertQSecondaryButton(
                            text = "Share PDF",
                            leadingIcon = Icons.Rounded.Share,
                            onClick = { showShareConfirmDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                        CertQSecondaryButton(
                            text = "Print",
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
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (showShareConfirmDialog) {
                        com.certq.core.designsystem.component.BentoConfirmationDialog(
                            title = "Share Certificate ${data.entity.certificateNumber.orEmpty()}?",
                            message = "Certificate Type: ${data.certificateType.displayName}\n\nThis opens the Android share sheet for the PDF file. Cancelling leaves the certificate unchanged.",
                            confirmText = "Share PDF",
                            onConfirm = {
                                showShareConfirmDialog = false
                                viewModel.preparePdf(certificateId) { file, d ->
                                    CertificatePrintAndShareHelper.sharePdf(
                                        context = context,
                                        certificateNumber = d.entity.certificateNumber ?: "",
                                        pdfFile = file,
                                    ).onFailure { viewModel.emitMessage(it.message ?: "No share app found.") }
                                }
                            },
                            onDismiss = { showShareConfirmDialog = false },
                        )
                    }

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
                    CertQGhostButton(
                        text = "Back to Certificates",
                        leadingIcon = Icons.Rounded.History,
                        onClick = onOpenHistory,
                    )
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
private fun DetailRow(
    label: String,
    value: String,
    tabular: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CertQTheme.colors.mutedText,
        )
        Text(
            text = value.ifBlank { "—" },
            style = if (tabular) {
                MaterialTheme.typography.bodyLarge.copy(
                    fontFeatureSettings = CertBentoTokens.TabularFeatureSettings,
                )
            } else {
                MaterialTheme.typography.bodyLarge
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
