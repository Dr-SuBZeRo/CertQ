package com.certq.feature.patients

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.repository.PatientCertificateHistoryItem
import com.certq.core.data.repository.PatientFilter
import com.certq.core.designsystem.component.CertQEmptyState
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
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import com.certq.core.domain.model.OfflineAddressCatalog
import com.certq.core.domain.validation.DobOrAgeMode
import com.certq.core.domain.validation.ParsedDobOrAge
import com.certq.core.domain.validation.PatientAddressCodec
import com.certq.core.domain.validation.PatientAgeCalculator
import com.certq.core.domain.validation.PatientAgeDisplay
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientGender
import com.certq.core.domain.validation.PatientRelationshipType
import com.certq.core.domain.validation.PatientTitle
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val PatientDisplayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

@Composable
fun PatientListScreen(
    viewModel: PatientViewModel,
    onAddPatient: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    val patients by viewModel.patients.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val loadError by viewModel.loadError.collectAsStateWithLifecycle()
    val ext = CertQTheme.colors
    val reducedMotion = rememberReducedMotionEnabled()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var lastTapMillis by remember { mutableLongStateOf(0L) }

    val safeNavigate: (() -> Unit) -> Unit = { action ->
        val now = System.currentTimeMillis()
        if (now - lastTapMillis > 450L) {
            lastTapMillis = now
            action()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PatientUiEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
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
            item(key = "patient_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Patients",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        val countSummary = if (isLoading && patients.isEmpty()) {
                            "Loading local patient directory..."
                        } else {
                            "${patients.size} ${filter.label.lowercase(Locale.ROOT)} record(s)"
                        }
                        Text(
                            text = countSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    val registerInteraction = remember { MutableInteractionSource() }
                    val registerPressed by registerInteraction.collectIsPressedAsState()
                    Surface(
                        onClick = { safeNavigate(onAddPatient) },
                        interactionSource = registerInteraction,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
                            .patientBentoPressScale(registerPressed, reducedMotion),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Register Patient",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            item(key = "patient_search_filter_card") {
                PatientBentoCard {
                    PatientBentoSearchBar(
                        query = query,
                        onQueryChange = viewModel::updateSearch,
                        reducedMotion = reducedMotion,
                    )
                    PatientSegmentedFilter(
                        selectedFilter = filter,
                        onSelectFilter = viewModel::updateFilter,
                        reducedMotion = reducedMotion,
                    )
                }
            }

            if (isLoading && patients.isEmpty()) {
                item(key = "patient_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = CertQSpacing.extraLarge),
                        contentAlignment = Alignment.Center,
                    ) {
                        CertQProgressIndicator(description = "Loading patients")
                    }
                }
            } else if (loadError != null) {
                item(key = "patient_error") {
                    CertQInfoPanel(
                        title = "Unable to Load Patients",
                        body = loadError ?: "An unexpected local database error occurred.",
                        tone = InfoPanelTone.WARNING,
                        icon = Icons.Rounded.People,
                    )
                }
            } else if (patients.isEmpty()) {
                item(key = "patient_empty") {
                    var emptyVisible by remember { mutableStateOf(reducedMotion) }
                    LaunchedEffect(reducedMotion) {
                        if (!reducedMotion) emptyVisible = true
                    }
                    PatientBentoCard(
                        modifier = Modifier.patientBentoEntrance(
                            visible = emptyVisible,
                            reducedMotion = reducedMotion,
                        ),
                    ) {
                        when {
                            query.isNotBlank() -> {
                                CertQEmptyState(
                                    title = "No Matching Patients",
                                    body = "Try adjusting your search or filter.",
                                    icon = Icons.Rounded.Search,
                                )
                                CertQSecondaryButton(
                                    text = "Clear Search",
                                    onClick = { viewModel.updateSearch("") },
                                )
                                CertQPrimaryButton(
                                    text = "Register New Patient",
                                    leadingIcon = Icons.Rounded.Add,
                                    onClick = { safeNavigate(onAddPatient) },
                                )
                            }
                            filter == PatientFilter.ARCHIVED -> {
                                CertQEmptyState(
                                    title = "No Archived Patients",
                                    body = "Archived patient records will appear here when moved out of the active directory.",
                                    icon = Icons.Rounded.Archive,
                                )
                            }
                            else -> {
                                CertQEmptyState(
                                    title = "No Patients Registered Yet",
                                    body = "Register a patient once and reuse their verified identity across medical certificates.",
                                    icon = Icons.Rounded.People,
                                )
                                CertQPrimaryButton(
                                    text = "Register Patient",
                                    leadingIcon = Icons.Rounded.Add,
                                    onClick = { safeNavigate(onAddPatient) },
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(patients, key = { _, patient -> patient.id }) { _, patient ->
                    PatientBentoListCard(
                        patient = patient,
                        reducedMotion = reducedMotion,
                        onClick = { safeNavigate { onOpenDetails(patient.id) } },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + CertQSpacing.medium),
        )
    }
}

@Composable
private fun PatientBentoSearchBar(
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
        label = "patient_search_border",
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = "Search by name, relative, contact, or ID",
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
            if (reducedMotion) {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                ) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                        )
                    }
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
private fun PatientSegmentedFilter(
    selectedFilter: PatientFilter,
    onSelectFilter: (PatientFilter) -> Unit,
    reducedMotion: Boolean,
) {
    val ext = CertQTheme.colors
    val density = LocalDensity.current
    val orderedFilters = remember {
        listOf(PatientFilter.ALL, PatientFilter.ACTIVE, PatientFilter.ARCHIVED)
    }
    val selectedIndex = orderedFilters.indexOf(selectedFilter).coerceAtLeast(0)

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
            val segmentWidth = (maxWidth / orderedFilters.size).coerceAtLeast(48.dp)
            val targetX = with(density) { (segmentWidth * selectedIndex).toPx() }
            val indicatorX by animateFloatAsState(
                targetValue = targetX,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = 380f)
                },
                label = "patientFilterSlide",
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
                orderedFilters.forEach { option ->
                    val isSelected = option == selectedFilter
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) ext.interactiveAccent else ext.mutedText,
                        animationSpec = tween(150),
                        label = "segmentTextColor",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .patientBentoPressScale(pressed, reducedMotion)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectFilter(option) },
                            )
                            .semantics { contentDescription = "${option.label} patients filter" },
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
private fun PatientBentoListCard(
    patient: PatientEntity,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val ageSummary = remember(patient.dobOrAge) {
        when (val ageDisplay = PatientAgeCalculator.resolveDisplay(patient.dobOrAge)) {
            is PatientAgeDisplay.CurrentAge -> "Age ${ageDisplay.years} yrs"
            is PatientAgeDisplay.AgeAtRegistration -> "Age ${ageDisplay.years} yrs (at registration)"
            is PatientAgeDisplay.LegacyRaw -> ageDisplay.raw
            PatientAgeDisplay.Unavailable -> null
        }
    }

    val secondaryMeta = remember(patient.gender, ageSummary, patient.primaryContact) {
        buildList {
            patient.gender?.takeIf { it.isNotBlank() }?.let(::add)
            ageSummary?.let(::add)
            add(patient.primaryContact)
        }.joinToString(" · ")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .patientBentoPressScale(pressed, reducedMotion)
            .semantics {
                contentDescription = "Open details for ${patient.title} ${patient.fullName}, ID ${patient.id}"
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
                    imageVector = Icons.Rounded.Person,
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
                        text = "${patient.title} ${patient.fullName}".trim(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.selectedSurface,
                        border = BorderStroke(0.6.dp, ext.interactiveAccent.copy(alpha = 0.30f)),
                    ) {
                        Text(
                            text = "ID #${patient.id}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.interactiveAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Text(
                    text = secondaryMeta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (patient.isArchived) {
                    CertQStatusBadge(
                        label = "Archived",
                        tone = StatusBadgeTone.DISABLED,
                    )
                }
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
fun AddEditPatientScreen(
    patientId: Long?,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
    onOpenExistingPatient: (Long) -> Unit,
    onSaved: (Long) -> Unit = onOpenExistingPatient,
) {
    val errors by viewModel.errors.collectAsStateWithLifecycle()
    val duplicateMatches by viewModel.duplicateMatches.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()

    var loaded by rememberSaveable { mutableStateOf(patientId == null) }
    var selectedTitle by rememberSaveable { mutableStateOf(PatientTitle.MR) }
    var customTitle by rememberSaveable { mutableStateOf("") }
    var fullName by rememberSaveable { mutableStateOf("") }
    var dobOrAgeMode by rememberSaveable { mutableStateOf(DobOrAgeMode.DATE_OF_BIRTH) }
    var dobInput by rememberSaveable { mutableStateOf("") }
    var ageInput by rememberSaveable { mutableStateOf("") }
    var primaryContact by rememberSaveable { mutableStateOf("") }
    var alternateContact by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf<String?>(null) }
    var relativeName by rememberSaveable { mutableStateOf("") }
    var relationshipType by rememberSaveable { mutableStateOf<PatientRelationshipType?>(null) }
    var customRelationship by rememberSaveable { mutableStateOf("") }
    var street1 by rememberSaveable { mutableStateOf("") }
    var street2 by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("") }
    var pinCode by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("") }
    var legacyAddress by rememberSaveable { mutableStateOf("") }
    var mark1 by rememberSaveable { mutableStateOf("") }
    var mark2 by rememberSaveable { mutableStateOf("") }

    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    LaunchedEffect(patientId) {
        viewModel.resetErrors()
        viewModel.dismissDuplicateWarning()
        if (patientId != null && !loaded) {
            viewModel.loadPatient(patientId)?.let { existing ->
                val (parsedTitle, parsedCustom) = PatientTitle.fromStored(existing.title)
                selectedTitle = parsedTitle
                customTitle = parsedCustom
                fullName = existing.fullName
                when (val parsedAge = PatientDobAgeHelper.parse(existing.dobOrAge)) {
                    is ParsedDobOrAge.DateOfBirth -> {
                        dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH
                        dobInput = parsedAge.date.toString()
                        ageInput = PatientAgeCalculator.calculateCompletedYears(parsedAge.date)?.toString().orEmpty()
                    }
                    is ParsedDobOrAge.AgeAtRegistration -> {
                        dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION
                        ageInput = parsedAge.years.toString()
                    }
                    is ParsedDobOrAge.RawLegacy -> {
                        dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION
                        ageInput = parsedAge.value
                    }
                    null -> Unit
                }
                primaryContact = existing.primaryContact
                alternateContact = existing.alternateContact ?: ""
                gender = existing.gender
                relativeName = existing.relativeName.orEmpty()
                relationshipType = PatientRelationshipType.fromStored(existing.relationshipType)
                customRelationship = existing.customRelationship.orEmpty()
                val structured = PatientAddressCodec.fromEntity(existing)
                if (!structured.isEmpty) {
                    street1 = structured.street1
                    street2 = structured.street2
                    city = structured.city
                    state = structured.state
                    pinCode = structured.pinCode
                    country = structured.country
                    legacyAddress = ""
                } else {
                    legacyAddress = existing.address.orEmpty()
                }
                mark1 = existing.identificationMark1
                mark2 = existing.identificationMark2
            }
            loaded = true
        }
    }

    val saveAction: (Boolean) -> Unit = { bypassDuplicate ->
        viewModel.savePatient(
            patientId = patientId,
            selectedTitle = selectedTitle,
            customTitle = customTitle,
            fullName = fullName,
            dobOrAgeMode = dobOrAgeMode,
            dobInput = dobInput,
            ageInput = ageInput,
            primaryContact = primaryContact,
            alternateContact = alternateContact,
            gender = gender,
            address = legacyAddress,
            identificationMark1 = mark1,
            identificationMark2 = mark2,
            relativeName = relativeName,
            relationshipType = relationshipType,
            customRelationship = customRelationship,
            street1 = street1,
            street2 = street2,
            city = city,
            state = state,
            pinCode = pinCode,
            country = country,
            bypassDuplicateWarning = bypassDuplicate,
            onSaved = onSaved,
        )
    }

    if (duplicateMatches.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDuplicateWarning() },
            title = { Text("Possible Existing Patient") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    Text(
                        "A patient record with similar details already exists locally. Review before creating a duplicate:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    duplicateMatches.take(3).forEach { match ->
                        TextButton(
                            onClick = {
                                viewModel.dismissDuplicateWarning()
                                onOpenExistingPatient(match.patient.id)
                            },
                        ) {
                            Text(
                                "Open: ${match.patient.title} ${match.patient.fullName} (ID #${match.patient.id}) — ${match.reason}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissDuplicateWarning()
                        saveAction(true)
                    },
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDuplicateWarning() }) {
                    Text("Review")
                }
            },
        )
    }

    val titleOptions = remember { PatientTitle.entries.map { it to it.label } }
    val genderOptions = remember {
        listOf<Pair<String?, String>>(null to "Not specified") +
            PatientGender.entries.map { it.label to it.label }
    }
    val relationshipOptions = remember {
        PatientRelationshipType.entries.map { it to it.label }
    }

    val parsedDob = remember(dobInput) {
        runCatching { LocalDate.parse(dobInput.trim()) }.getOrNull()
    }
    val calculatedAge = remember(parsedDob) {
        parsedDob?.let { PatientAgeCalculator.calculateCompletedYears(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (patientId == null) "Register Patient" else "Edit Patient",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = {
            PatientFormActionDock(
                primaryLabel = if (patientId == null) "Save Patient" else "Update Patient",
                isSaving = isSaving,
                onSaveClick = { saveAction(false) },
                onCancelClick = onBack,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            val isWideScreen = maxWidth >= 720.dp

            val personalInfoCard: @Composable () -> Unit = {
                PatientBentoCard(
                    eyebrow = "Section 01",
                    title = "Personal Information",
                    subtitle = "Patient identity and age details (* required)",
                    icon = Icons.Rounded.Person,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 0),
                ) {
                    PatientBentoDropdownField(
                        label = "Title",
                        selectedText = selectedTitle.label,
                        placeholder = "Select title",
                        options = titleOptions,
                        onSelect = { chosen ->
                            selectedTitle = chosen
                            if (chosen != PatientTitle.OTHER) customTitle = ""
                            viewModel.clearFieldError(clearTitle = true)
                        },
                        isRequired = true,
                        errorMessage = if (selectedTitle != PatientTitle.OTHER) errors.titleError else null,
                        reducedMotion = reducedMotion,
                    )

                    if (selectedTitle == PatientTitle.OTHER) {
                        PatientBentoTextField(
                            value = customTitle,
                            onValueChange = {
                                customTitle = it
                                viewModel.clearFieldError(clearTitle = true)
                            },
                            label = "Custom Title",
                            isRequired = true,
                            isValid = customTitle.trim().isNotEmpty() && errors.titleError == null,
                            errorMessage = errors.titleError,
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                        )
                    }

                    PatientBentoTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearFullName = true)
                        },
                        label = "Full Name",
                        isRequired = true,
                        isValid = fullName.trim().isNotEmpty() && errors.fullNameError == null,
                        errorMessage = errors.fullNameError,
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                    )

                    PatientBentoDropdownField(
                        label = "Gender (Optional)",
                        selectedText = gender ?: "",
                        placeholder = "Select gender",
                        options = genderOptions,
                        onSelect = { chosen -> gender = chosen },
                        reducedMotion = reducedMotion,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Date of Birth or Age *",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = dobOrAgeMode == DobOrAgeMode.DATE_OF_BIRTH,
                                onClick = {
                                    dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH
                                    viewModel.clearFieldError(clearDobOrAge = true)
                                },
                                label = { Text("Date of Birth") },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            )
                            FilterChip(
                                selected = dobOrAgeMode == DobOrAgeMode.AGE_AT_REGISTRATION,
                                onClick = {
                                    dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION
                                    viewModel.clearFieldError(clearDobOrAge = true)
                                },
                                label = { Text("Age") },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            )
                        }

                        if (dobOrAgeMode == DobOrAgeMode.DATE_OF_BIRTH) {
                            PatientDobPickerField(
                                dobIsoValue = dobInput,
                                calculatedAgeYears = calculatedAge,
                                onDateSelected = { pickedIso ->
                                    dobInput = pickedIso
                                    if (pickedIso.isNotBlank()) {
                                        val pickedDate = runCatching { LocalDate.parse(pickedIso) }.getOrNull()
                                        ageInput = pickedDate?.let {
                                            PatientAgeCalculator.calculateCompletedYears(it)?.toString()
                                        }.orEmpty()
                                        viewModel.clearFieldError(clearDobOrAge = true)
                                    }
                                },
                                errorMessage = errors.dobOrAgeError,
                                reducedMotion = reducedMotion,
                                displayFormatter = PatientDisplayDateFormatter,
                            )
                        } else {
                            PatientBentoTextField(
                                value = ageInput,
                                onValueChange = { raw ->
                                    ageInput = raw.filter { it.isDigit() }.take(3)
                                    viewModel.clearFieldError(clearDobOrAge = true)
                                },
                                label = "Age",
                                isRequired = true,
                                isValid = ageInput.isNotBlank() && errors.dobOrAgeError == null,
                                supportingHint = "Years at registration (0–130)",
                                errorMessage = errors.dobOrAgeError,
                                reducedMotion = reducedMotion,
                                imeAction = ImeAction.Next,
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }

                    PatientBentoTextField(
                        value = relativeName,
                        onValueChange = { raw ->
                            relativeName = raw
                            if (raw.trim().isEmpty()) {
                                relationshipType = null
                                customRelationship = ""
                                viewModel.clearFieldError(clearCustomRelationship = true)
                            }
                        },
                        label = "Guardian / Relative Name (Optional)",
                        isValid = relativeName.trim().isNotEmpty(),
                        supportingHint = "Father, Husband, Guardian, or Relative",
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                    )

                    val hasRelativeName = relativeName.trim().isNotEmpty()
                    PatientBentoDropdownField(
                        label = "Relationship",
                        selectedText = relationshipType?.label.orEmpty(),
                        placeholder = if (hasRelativeName) "Select relationship" else "Enter relative name first",
                        options = relationshipOptions,
                        enabled = hasRelativeName,
                        onSelect = { chosen ->
                            relationshipType = chosen
                            if (chosen != PatientRelationshipType.OTHER) {
                                customRelationship = ""
                                viewModel.clearFieldError(clearCustomRelationship = true)
                            }
                        },
                        reducedMotion = reducedMotion,
                    )

                    if (hasRelativeName && relationshipType == PatientRelationshipType.OTHER) {
                        PatientBentoTextField(
                            value = customRelationship,
                            onValueChange = {
                                customRelationship = it
                                viewModel.clearFieldError(clearCustomRelationship = true)
                            },
                            label = "Custom Relationship",
                            isRequired = true,
                            isValid = customRelationship.trim().isNotEmpty() && errors.customRelationshipError == null,
                            errorMessage = errors.customRelationshipError,
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                        )
                    }
                }
            }

            val contactCard: @Composable () -> Unit = {
                PatientBentoCard(
                    eyebrow = "Section 02",
                    title = "Contact Details",
                    subtitle = "Phone numbers for patient communication",
                    icon = Icons.Rounded.Phone,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 40),
                ) {
                    PatientBentoTextField(
                        value = primaryContact,
                        onValueChange = {
                            primaryContact = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearPrimaryContact = true)
                        },
                        label = "Primary Contact Number",
                        isRequired = true,
                        isValid = primaryContact.trim().isNotEmpty() && errors.primaryContactError == null,
                        errorMessage = errors.primaryContactError,
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                    PatientBentoTextField(
                        value = alternateContact,
                        onValueChange = {
                            alternateContact = it
                            viewModel.clearFieldError(clearAlternateContact = true)
                        },
                        label = "Alternate Contact Number (Optional)",
                        isValid = alternateContact.trim().isNotEmpty() && errors.alternateContactError == null,
                        errorMessage = errors.alternateContactError,
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                        keyboardType = KeyboardType.Phone,
                    )
                }
            }

            val addressCard: @Composable () -> Unit = {
                PatientBentoCard(
                    eyebrow = "Section 03",
                    title = "Address",
                    subtitle = "Optional structured residential address",
                    icon = Icons.Rounded.LocationOn,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 80),
                ) {
                    if (legacyAddress.isNotBlank() && street1.isBlank()) {
                        CertQInfoPanel(
                            title = "Preserved Legacy Address",
                            body = "Current address on record: $legacyAddress. Enter Street 1 (and any additional details) below to replace it with a structured address.",
                            tone = InfoPanelTone.INFO,
                        )
                    }
                    PatientBentoTextField(
                        value = street1,
                        onValueChange = { street1 = it },
                        label = "Street 1",
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                    )
                    PatientBentoTextField(
                        value = street2,
                        onValueChange = { street2 = it },
                        label = "Street 2 (Optional)",
                        reducedMotion = reducedMotion,
                        imeAction = ImeAction.Next,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PatientBentoTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = "City",
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                        PatientBentoTextField(
                            value = state,
                            onValueChange = { state = it },
                            label = "State / Province",
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                            offlineSuggestions = OfflineAddressCatalog.indianStatesAndUTs,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PatientBentoTextField(
                            value = pinCode,
                            onValueChange = { pinCode = it },
                            label = "PIN / Postal Code",
                            reducedMotion = reducedMotion,
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                        PatientBentoTextField(
                            value = country,
                            onValueChange = { country = it },
                            label = "Country",
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                            offlineSuggestions = OfflineAddressCatalog.countries,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val marksCard: @Composable () -> Unit = {
                PatientBentoCard(
                    eyebrow = "Section 04",
                    title = "Identification Marks",
                    subtitle = "Required for formal medical certificates",
                    icon = Icons.Rounded.Badge,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 120),
                ) {
                    PatientBentoTextField(
                        value = mark1,
                        onValueChange = {
                            mark1 = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearMark1 = true)
                        },
                        label = "Identification Mark 1",
                        isRequired = true,
                        isValid = mark1.trim().isNotEmpty() && errors.identificationMark1Error == null,
                        errorMessage = errors.identificationMark1Error,
                        reducedMotion = reducedMotion,
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    )
                    PatientBentoTextField(
                        value = mark2,
                        onValueChange = {
                            mark2 = it
                            if (it.isNotBlank()) viewModel.clearFieldError(clearMark2 = true)
                        },
                        label = "Identification Mark 2",
                        isRequired = true,
                        isValid = mark2.trim().isNotEmpty() && errors.identificationMark2Error == null,
                        errorMessage = errors.identificationMark2Error,
                        reducedMotion = reducedMotion,
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CertQSpacing.screenHorizontalMargin, vertical = CertQSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            personalInfoCard()
                            contactCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            addressCard()
                            marksCard()
                        }
                    }
                } else {
                    personalInfoCard()
                    contactCard()
                    addressCard()
                    marksCard()
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailsScreen(
    patientId: Long,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
    onEditPatient: (Long) -> Unit,
    onViewHistory: (Long) -> Unit,
) {
    val details by viewModel.observePatientDetails(patientId).collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val ext = CertQTheme.colors
    val reducedMotion = rememberReducedMotionEnabled()

    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PatientUiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                PatientUiEvent.Deleted -> onBack()
            }
        }
    }

    val data = details
    if (showArchiveConfirm && data != null) {
        val archiving = !data.patient.isArchived
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(if (archiving) "Archive Patient?" else "Restore Patient?") },
            text = {
                Text(
                    if (archiving) {
                        "Archived patients are hidden from new certificate creation while preserving all historical certificates."
                    } else {
                        "Restoring makes this patient available again for new certificates."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveConfirm = false
                        if (archiving) {
                            viewModel.archivePatient(data.patient.id)
                        } else {
                            viewModel.restorePatient(data.patient.id)
                        }
                    },
                ) {
                    Text(if (archiving) "Archive" else "Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm && data != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Patient Record?") },
            text = { Text("This patient has no linked certificates. Deleting will permanently remove this record.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deletePatientIfSafe(data.patient.id)
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patient Details", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(CertQSpacing.screenHorizontalMargin),
            ) {
                CertQEmptyState(
                    title = "Patient unavailable",
                    body = "This patient record could not be loaded.",
                    icon = Icons.Rounded.Person,
                )
            }
            return@Scaffold
        }

        val patient = data.patient
        val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
        val ageDisplay = remember(patient.dobOrAge) {
            PatientAgeCalculator.resolveDisplay(patient.dobOrAge)
        }
        val addressParts = remember(patient.street1, patient.street2, patient.city, patient.state, patient.pinCode, patient.country) {
            PatientAddressCodec.fromEntity(patient)
        }
        val legacyAddressText = patient.address?.trim().orEmpty()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = innerPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = innerPadding.calculateBottomPadding() + CertQSpacing.extraLarge,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header Summary Card
            item(key = "details_header") {
                PatientBentoCard(
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 0),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${patient.title} ${patient.fullName}".trim(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.selectedSurface,
                            border = BorderStroke(0.6.dp, ext.interactiveAccent.copy(alpha = 0.30f)),
                        ) {
                            Text(
                                text = "ID #${patient.id}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.interactiveAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CertQStatusBadge(
                            label = if (patient.isArchived) "Archived" else "Active Patient",
                            tone = if (patient.isArchived) StatusBadgeTone.DISABLED else StatusBadgeTone.ENABLED,
                        )
                        val ageChip = when (ageDisplay) {
                            is PatientAgeDisplay.CurrentAge -> "${ageDisplay.years} yrs"
                            is PatientAgeDisplay.AgeAtRegistration -> "${ageDisplay.years} yrs (at registration)"
                            is PatientAgeDisplay.LegacyRaw -> ageDisplay.raw
                            PatientAgeDisplay.Unavailable -> null
                        }
                        val meta = buildList {
                            ageChip?.let(::add)
                            patient.gender?.takeIf { it.isNotBlank() }?.let(::add)
                        }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText,
                            )
                        }
                    }
                }
            }

            // Personal Information Card
            item(key = "details_personal") {
                PatientBentoCard(
                    eyebrow = "Identity",
                    title = "Personal Information",
                    icon = Icons.Rounded.Person,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 35),
                ) {
                    PatientDetailRow("Title", patient.title)
                    PatientDetailRow("Full Name", patient.fullName)
                    if (!patient.gender.isNullOrBlank()) {
                        PatientDetailRow("Gender", patient.gender)
                    }
                    when (ageDisplay) {
                        is PatientAgeDisplay.CurrentAge -> {
                            PatientDetailRow("Current Age", "${ageDisplay.years} yrs")
                            PatientDetailRow("Date of Birth", ageDisplay.dob.format(PatientDisplayDateFormatter))
                        }
                        is PatientAgeDisplay.AgeAtRegistration -> {
                            PatientDetailRow("Age at Registration", "${ageDisplay.years} yrs")
                        }
                        is PatientAgeDisplay.LegacyRaw -> {
                            PatientDetailRow("Recorded Age / DOB", ageDisplay.raw)
                        }
                        PatientAgeDisplay.Unavailable -> Unit
                    }
                    if (!patient.relativeName.isNullOrBlank()) {
                        PatientDetailRow("Guardian / Relative", patient.relativeName)
                        val relLabel = when (val relType = PatientRelationshipType.fromStored(patient.relationshipType)) {
                            PatientRelationshipType.OTHER -> patient.customRelationship?.takeIf { it.isNotBlank() } ?: relType.label
                            null -> null
                            else -> relType.label
                        }
                        if (!relLabel.isNullOrBlank()) {
                            PatientDetailRow("Relationship", relLabel)
                        }
                    }
                }
            }

            // Contact Details Card
            item(key = "details_contact") {
                PatientBentoCard(
                    eyebrow = "Communication",
                    title = "Contact Details",
                    icon = Icons.Rounded.Phone,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 70),
                ) {
                    PatientDetailRow("Primary Contact", patient.primaryContact)
                    if (!patient.alternateContact.isNullOrBlank()) {
                        PatientDetailRow("Alternate Contact", patient.alternateContact)
                    }
                }
            }

            // Address Card (hidden if both structured and legacy addresses are blank)
            if (!addressParts.isEmpty || legacyAddressText.isNotBlank()) {
                item(key = "details_address") {
                    PatientBentoCard(
                        eyebrow = "Residence",
                        title = "Address",
                        icon = Icons.Rounded.LocationOn,
                        modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 105),
                    ) {
                        if (!addressParts.isEmpty) {
                            if (addressParts.street1.isNotBlank()) {
                                PatientDetailRow("Street 1", addressParts.street1)
                            }
                            if (addressParts.street2.isNotBlank()) {
                                PatientDetailRow("Street 2", addressParts.street2)
                            }
                            if (addressParts.city.isNotBlank()) {
                                PatientDetailRow("City", addressParts.city)
                            }
                            if (addressParts.state.isNotBlank()) {
                                PatientDetailRow("State / Province", addressParts.state)
                            }
                            if (addressParts.pinCode.isNotBlank()) {
                                PatientDetailRow("PIN / Postal Code", addressParts.pinCode)
                            }
                            if (addressParts.country.isNotBlank()) {
                                PatientDetailRow("Country", addressParts.country)
                            }
                        } else {
                            PatientDetailRow("Address", legacyAddressText)
                        }
                    }
                }
            }

            // Identification Marks Card
            item(key = "details_identification") {
                PatientBentoCard(
                    eyebrow = "Clinical Record",
                    title = "Identification Marks",
                    icon = Icons.Rounded.Badge,
                    modifier = Modifier.patientBentoEntrance(bentoVisible, reducedMotion, delayMs = 140),
                ) {
                    PatientDetailRow("Identification Mark 1", patient.identificationMark1)
                    PatientDetailRow("Identification Mark 2", patient.identificationMark2)
                    HorizontalDivider(color = ext.subtleBorder)
                    PatientDetailRow("Created", dateFormat.format(Date(patient.createdAt)))
                    PatientDetailRow("Last Updated", dateFormat.format(Date(patient.updatedAt)))
                }
            }

            // Actions
            item(key = "details_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                    CertQPrimaryButton(
                        text = "Edit Patient",
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = { onEditPatient(patient.id) },
                    )
                    CertQSecondaryButton(
                        text = "Certificate History (${data.linkedCertificateCount})",
                        leadingIcon = Icons.Rounded.History,
                        onClick = { onViewHistory(patient.id) },
                    )
                    CertQGhostButton(
                        text = if (patient.isArchived) "Restore Patient" else "Archive Patient",
                        leadingIcon = if (patient.isArchived) Icons.Rounded.Restore else Icons.Rounded.Archive,
                        onClick = { showArchiveConfirm = true },
                    )
                    if (data.linkedCertificateCount == 0) {
                        CertQGhostButton(
                            text = "Delete Patient (No Linked Certificates)",
                            leadingIcon = Icons.Rounded.DeleteOutline,
                            onClick = { showDeleteConfirm = true },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHistoryScreen(
    patientId: Long,
    viewModel: PatientViewModel,
    onBack: () -> Unit,
    onOpenCertificateDetail: (Long) -> Unit = {},
    onOpenDraft: (Long) -> Unit = {},
) {
    val details by viewModel.observePatientDetails(patientId).collectAsStateWithLifecycle(initialValue = null)
    val ext = CertQTheme.colors
    val reducedMotion = rememberReducedMotionEnabled()
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }

    val safeNavigate: (() -> Unit) -> Unit = { action ->
        val now = System.currentTimeMillis()
        if (now - lastTapMillis > 450L) {
            lastTapMillis = now
            action()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patient Certificate History", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        val data = details
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = CertQSpacing.screenHorizontalMargin,
                end = CertQSpacing.screenHorizontalMargin,
                top = innerPadding.calculateTopPadding() + CertQSpacing.medium,
                bottom = innerPadding.calculateBottomPadding() + CertQSpacing.extraLarge,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (data == null) {
                item(key = "history_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = CertQSpacing.extraLarge),
                        contentAlignment = Alignment.Center,
                    ) {
                        CertQProgressIndicator(description = "Loading patient certificate history")
                    }
                }
            } else {
                item(key = "history_patient_summary") {
                    PatientBentoCard(
                        eyebrow = "Patient Context",
                        title = "${data.patient.title} ${data.patient.fullName}".trim(),
                        subtitle = "Patient ID #${data.patient.id} · ${data.linkedCertificateCount} linked certificate(s)",
                        icon = Icons.Rounded.Person,
                    ) {}
                }

                if (data.certificateHistory.isEmpty()) {
                    item(key = "history_empty") {
                        PatientBentoCard {
                            CertQEmptyState(
                                title = "No Certificates Linked Yet",
                                body = "Drafts and issued medical certificates for this patient will appear here.",
                                icon = Icons.Rounded.History,
                            )
                        }
                    }
                } else {
                    itemsIndexed(data.certificateHistory, key = { _, item -> item.id }) { _, item ->
                        PatientHistoryBentoCard(
                            item = item,
                            dateText = dateFormat.format(Date(item.timestampMillis)),
                            reducedMotion = reducedMotion,
                            onClick = {
                                safeNavigate {
                                    if (item.status.equals("Draft", ignoreCase = true) || item.certificateNumber.isNullOrBlank()) {
                                        onOpenDraft(item.id)
                                    } else {
                                        onOpenCertificateDetail(item.id)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientHistoryBentoCard(
    item: PatientCertificateHistoryItem,
    dateText: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val ext = CertQTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val statusTone = when {
        item.status.equals("Issued", ignoreCase = true) -> StatusBadgeTone.ENABLED
        item.status.equals("Voided", ignoreCase = true) -> StatusBadgeTone.UNAVAILABLE
        else -> StatusBadgeTone.DISABLED
    }
    val headerNumber = item.certificateNumber?.takeIf { it.isNotBlank() } ?: "Draft — Not Issued"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .patientBentoPressScale(pressed, reducedMotion)
            .semantics {
                contentDescription = "Open ${item.certificateTypeLabel}, $headerNumber, status ${item.status}"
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
                    imageVector = Icons.Rounded.Description,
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
                        text = item.certificateTypeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CertQStatusBadge(
                        label = item.status,
                        tone = statusTone,
                    )
                }

                Text(
                    text = "$headerNumber · $dateText",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = ext.interactiveAccent,
                )

                val doctorAndInst = buildList {
                    if (item.doctorName.isNotBlank()) add(item.doctorName)
                    if (item.instituteName.isNotBlank()) add(item.instituteName)
                }.joinToString(" · ")
                if (doctorAndInst.isNotBlank()) {
                    Text(
                        text = doctorAndInst,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (item.replacedByCertificateId != null) {
                    Text(
                        text = "Replaced by certificate #${item.replacedByCertificateId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                } else if (item.parentCertificateId != null) {
                    Text(
                        text = "Linked to certificate #${item.parentCertificateId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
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

@Composable
private fun PatientDetailRow(
    label: String,
    value: String,
) {
    val ext = CertQTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
