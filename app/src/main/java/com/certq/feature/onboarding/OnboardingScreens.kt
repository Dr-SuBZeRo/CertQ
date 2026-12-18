package com.certq.feature.onboarding

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.certq.R
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DepartmentEntity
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
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import com.certq.core.domain.model.CertificateNumberPreviewFormatter
import com.certq.core.domain.model.OfflineAddressCatalog
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.model.StructuredAddress
import com.certq.core.domain.validation.DoctorValidationResult
import com.certq.core.domain.validation.InstituteValidationResult
import com.certq.core.domain.validation.SetupValidators
import com.certq.feature.doctors.MedicalCouncilSelectorScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onExploreFirst: () -> Unit,
) {
    var showRestoreDialog by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        val previousLightNavBars = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                if (previousLightStatusBars != null) {
                    controller.isAppearanceLightStatusBars = previousLightStatusBars
                }
                if (previousLightNavBars != null) {
                    controller.isAppearanceLightNavigationBars = previousLightNavBars
                }
            }
        }
    }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            bentoVisible = true
        }
    }

    val appName = stringResource(R.string.app_name)
    val tagline = stringResource(R.string.app_tagline)
    val attribution = stringResource(R.string.splash_attribution)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClinicalSlateTokens.BaseCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Upper Clinical Bento Grid (Rows 1, 2, 3)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Row 1 — Brand Identity Hero Tile
                    WelcomeHeroBentoTile(
                        appName = appName,
                        tagline = tagline,
                        animateContinuously = animateContinuously,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.bentoStaggeredEntrance(
                            visible = bentoVisible,
                            delayMs = 0L,
                            reducedMotion = reducedMotion,
                        ),
                    )

                    // Row 2 — Primary Privacy Assurance Tile
                    PrivacyAssuranceBentoTile(
                        modifier = Modifier.bentoStaggeredEntrance(
                            visible = bentoVisible,
                            delayMs = 60L,
                            reducedMotion = reducedMotion,
                        ),
                    )

                    // Row 3 — Two Equal-Width Micro-Trust Tiles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .bentoStaggeredEntrance(
                                visible = bentoVisible,
                                delayMs = 120L,
                                reducedMotion = reducedMotion,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MicroTrustBentoTile(
                            icon = Icons.Rounded.Lock,
                            iconDescription = "Local-only storage",
                            title = "Local-Only Storage",
                            description = "Data never leaves your device.",
                            accentColor = ClinicalSlateTokens.ClinicalCyan,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        MicroTrustBentoTile(
                            icon = Icons.Rounded.VisibilityOff,
                            iconDescription = "Zero telemetry",
                            title = "Zero Telemetry",
                            description = "No accounts, ads, or analytics.",
                            accentColor = ClinicalSlateTokens.ClinicalTeal,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }

                // Row 4 — Action Dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .bentoStaggeredEntrance(
                            visible = bentoVisible,
                            delayMs = 180L,
                            reducedMotion = reducedMotion,
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WelcomePrimaryCtaButton(
                        text = "Get Started",
                        onClick = onGetStarted,
                        animateSheen = animateContinuously,
                        reducedMotion = reducedMotion,
                    )

                    WelcomeSecondaryRestoreButton(
                        text = "Restore from Backup",
                        onClick = { showRestoreDialog = true },
                        reducedMotion = reducedMotion,
                    )

                    WelcomeExploreLink(
                        text = "Explore app before finishing setup",
                        onClick = onExploreFirst,
                    )

                    WelcomeAttributionFooter(
                        fullAttributionSemanticText = attribution,
                        animateHeartbeat = animateContinuously,
                        reducedMotion = reducedMotion,
                    )
                }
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
    totalSteps: Int = 7,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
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
                Surface(
                    color = ClinicalSlateTokens.BaseCanvas,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ClinicalOnboardingStepProgress(
                        currentStep = stepIndex,
                        totalSteps = totalSteps,
                        stepLabel = title,
                        subtitle = subtitle,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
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
                content()
            }
        }
    }
}

@Composable
fun InstituteProfileSetupScreen(
    institute: InstituteEntity?,
    availableInstitutes: List<InstituteEntity>,
    errors: InstituteValidationResult,
    isSaving: Boolean,
    saveSucceeded: Boolean,
    saveError: String?,
    onResetErrors: () -> Unit,
    onClearFieldError: (
        name: Boolean,
        line1: Boolean,
        city: Boolean,
        state: Boolean,
        postal: Boolean,
        country: Boolean,
        contact: Boolean,
        email: Boolean,
        website: Boolean,
    ) -> Unit,
    onDraftPersist: (
        name: String,
        streetAddressLine1: String,
        streetAddressLine2: String,
        city: String,
        stateOrProvince: String,
        postalCode: String,
        country: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) -> Unit,
    onBack: () -> Unit,
    onSaveAndContinue: (
        name: String,
        streetAddressLine1: String,
        streetAddressLine2: String,
        city: String,
        stateOrProvince: String,
        postalCode: String,
        country: String,
        contact: String,
        hfrId: String,
        ceaNumber: String,
        email: String,
        website: String,
    ) -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    var optionalExpanded by rememberSaveable { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        val previousLightNavBars = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                if (previousLightStatusBars != null) controller.isAppearanceLightStatusBars = previousLightStatusBars
                if (previousLightNavBars != null) controller.isAppearanceLightNavigationBars = previousLightNavBars
            }
        }
    }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            bentoVisible = true
        }
    }

    var name by rememberSaveable(institute?.id) { mutableStateOf(institute?.name ?: "") }
    var streetAddressLine1 by rememberSaveable(institute?.id) {
        mutableStateOf(institute?.streetAddressLine1?.ifBlank { institute.address } ?: "")
    }
    var streetAddressLine2 by rememberSaveable(institute?.id) { mutableStateOf(institute?.streetAddressLine2 ?: "") }
    var city by rememberSaveable(institute?.id) { mutableStateOf(institute?.city ?: "") }
    var stateOrProvince by rememberSaveable(institute?.id) { mutableStateOf(institute?.stateOrProvince ?: "") }
    var postalCode by rememberSaveable(institute?.id) { mutableStateOf(institute?.postalCode ?: "") }
    var country by rememberSaveable(institute?.id) {
        mutableStateOf(institute?.country?.ifBlank { StructuredAddress.DEFAULT_COUNTRY } ?: StructuredAddress.DEFAULT_COUNTRY)
    }
    var contact by rememberSaveable(institute?.id) { mutableStateOf(institute?.contactNumber ?: "") }
    var hfrId by rememberSaveable(institute?.id) { mutableStateOf(institute?.hfrId ?: "") }
    var ceaNumber by rememberSaveable(institute?.id) { mutableStateOf(institute?.ceaNumber ?: "") }
    var email by rememberSaveable(institute?.id) { mutableStateOf(institute?.email ?: "") }
    var website by rememberSaveable(institute?.id) { mutableStateOf(institute?.website ?: "") }

    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val nameRequester = remember { BringIntoViewRequester() }
    val line1Requester = remember { BringIntoViewRequester() }
    val cityRequester = remember { BringIntoViewRequester() }
    val stateRequester = remember { BringIntoViewRequester() }
    val postalRequester = remember { BringIntoViewRequester() }
    val countryRequester = remember { BringIntoViewRequester() }
    val contactRequester = remember { BringIntoViewRequester() }

    val citySuggestions = remember(availableInstitutes) {
        availableInstitutes.mapNotNull { it.city.trim().takeIf { c -> c.isNotEmpty() } }.distinct()
    }
    val stateSuggestions = remember(availableInstitutes) {
        (availableInstitutes.mapNotNull { it.stateOrProvince.trim().takeIf { s -> s.isNotEmpty() } } +
            OfflineAddressCatalog.indianStatesAndUTs).distinct()
    }
    val countrySuggestions = remember(availableInstitutes) {
        (availableInstitutes.mapNotNull { it.country.trim().takeIf { c -> c.isNotEmpty() } } +
            OfflineAddressCatalog.countries).distinct()
    }

    LaunchedEffect(Unit) {
        onResetErrors()
    }

    val latestPersist by rememberUpdatedState {
        onDraftPersist(
            name,
            streetAddressLine1,
            streetAddressLine2,
            city,
            stateOrProvince,
            postalCode,
            country,
            contact,
            hfrId,
            ceaNumber,
            email,
            website,
        )
    }

    DisposableEffect(Unit) {
        onDispose { latestPersist() }
    }

    val isIndia = country.trim().equals("India", ignoreCase = true) || country.trim().equals("IN", ignoreCase = true)
    val nameValid = name.trim().isNotEmpty()
    val line1Valid = streetAddressLine1.trim().isNotEmpty()
    val cityValid = city.trim().isNotEmpty()
    val stateValid = stateOrProvince.trim().isNotEmpty()
    val postalValid = SetupValidators.validatePostalCode(postalCode, country) == null
    val countryValid = country.trim().isNotEmpty()
    val contactValid = contact.trim().count { it.isDigit() } >= 6
    val allRequiredValid = nameValid && line1Valid && cityValid && stateValid && postalValid && countryValid && contactValid

    val submitInstitute = {
        focusManager.clearFocus()
        val validation = SetupValidators.validateInstituteStructured(
            name = name,
            streetAddressLine1 = streetAddressLine1,
            city = city,
            stateOrProvince = stateOrProvince,
            postalCode = postalCode,
            country = country,
            contactNumber = contact,
            email = email,
            website = website,
        )
        if (!validation.isValid) {
            shakeTrigger++
            if (validation.emailError != null || validation.websiteError != null) {
                optionalExpanded = true
            }
            coroutineScope.launch {
                delay(50)
                when {
                    validation.nameError != null -> nameRequester.bringIntoView()
                    validation.streetAddressLine1Error != null -> line1Requester.bringIntoView()
                    validation.cityError != null -> cityRequester.bringIntoView()
                    validation.stateOrProvinceError != null -> stateRequester.bringIntoView()
                    validation.postalCodeError != null -> postalRequester.bringIntoView()
                    validation.countryError != null -> countryRequester.bringIntoView()
                    validation.contactError != null -> contactRequester.bringIntoView()
                }
            }
        }
        onSaveAndContinue(
            name,
            streetAddressLine1,
            streetAddressLine2,
            city,
            stateOrProvince,
            postalCode,
            country,
            contact,
            hfrId,
            ceaNumber,
            email,
            website,
        )
    }

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClinicalSlateTokens.BaseCanvas)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = {
                            latestPersist()
                            onBack()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ClinicalSlateTokens.PrimaryText,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Institute Setup",
                            color = ClinicalSlateTokens.PrimaryText,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Create your clinic / hospital",
                            color = ClinicalSlateTokens.SecondaryText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                ClinicalOnboardingStepProgress(
                    currentStep = 1,
                    totalSteps = 7,
                    stepLabel = "Institute Setup",
                    subtitle = "Create your clinic / hospital",
                    reducedMotion = reducedMotion,
                    modifier = Modifier.bentoStaggeredEntrance(bentoVisible, 0L, reducedMotion),
                )
            }
        },
        bottomBar = {
            InstituteSaveActionDock(
                allRequiredValid = allRequiredValid,
                isSaving = isSaving,
                saveSucceeded = saveSucceeded,
                saveError = saveError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = submitInstitute,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .bentoStaggeredEntrance(bentoVisible, 180L, reducedMotion),
            )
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Card 1: Required Institute Details Bento Card
                ClinicalBentoSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bentoStaggeredEntrance(bentoVisible, 60L, reducedMotion),
                    backgroundColor = ClinicalSlateTokens.ElevatedTile,
                    cornerRadius = 18.dp,
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            ClinicalSlateTokens.ClinicalCyan.copy(alpha = 0.08f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width * 0.88f, 24.dp.toPx()),
                                        radius = 110.dp.toPx(),
                                    ),
                                    center = Offset(size.width * 0.88f, 24.dp.toPx()),
                                    radius = 110.dp.toPx(),
                                )
                            }
                            .padding(16.dp),
                    ) {
                        val fontScale = LocalDensity.current.fontScale
                        val useTwoCols = maxWidth >= 340.dp && fontScale <= 1.3f

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Institute Details",
                                    color = ClinicalSlateTokens.PrimaryText,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    text = "Required for official clinic letterheads and certificate records (* required)",
                                    color = ClinicalSlateTokens.SecondaryText,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                )
                            }

                            ClinicalBentoTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    if (it.isNotBlank()) onClearFieldError(true, false, false, false, false, false, false, false, false)
                                },
                                label = "Institute / Clinic / Hospital Name",
                                isRequired = true,
                                isValid = nameValid,
                                errorMessage = errors.nameError,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                imeAction = ImeAction.Next,
                                modifier = Modifier.bringIntoViewRequester(nameRequester),
                            )

                            ClinicalBentoTextField(
                                value = streetAddressLine1,
                                onValueChange = {
                                    streetAddressLine1 = it
                                    if (it.isNotBlank()) onClearFieldError(false, true, false, false, false, false, false, false, false)
                                },
                                label = "Street Address Line 1",
                                isRequired = true,
                                isValid = line1Valid,
                                errorMessage = errors.streetAddressLine1Error,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                imeAction = ImeAction.Next,
                                modifier = Modifier.bringIntoViewRequester(line1Requester),
                            )

                            ClinicalBentoTextField(
                                value = streetAddressLine2,
                                onValueChange = { streetAddressLine2 = it },
                                label = "Street Address Line 2 (Optional)",
                                isRequired = false,
                                isValid = false,
                                reducedMotion = reducedMotion,
                                imeAction = ImeAction.Next,
                            )

                            if (useTwoCols) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ClinicalBentoTextField(
                                        value = city,
                                        onValueChange = {
                                            city = it
                                            if (it.isNotBlank()) onClearFieldError(false, false, true, false, false, false, false, false, false)
                                        },
                                        label = "City",
                                        isRequired = true,
                                        isValid = cityValid,
                                        errorMessage = errors.cityError,
                                        shakeTrigger = shakeTrigger,
                                        reducedMotion = reducedMotion,
                                        offlineSuggestions = citySuggestions,
                                        modifier = Modifier
                                            .weight(1f)
                                            .bringIntoViewRequester(cityRequester),
                                    )
                                    ClinicalBentoTextField(
                                        value = stateOrProvince,
                                        onValueChange = {
                                            stateOrProvince = it
                                            if (it.isNotBlank()) onClearFieldError(false, false, false, true, false, false, false, false, false)
                                        },
                                        label = "State / Province",
                                        isRequired = true,
                                        isValid = stateValid,
                                        errorMessage = errors.stateOrProvinceError,
                                        shakeTrigger = shakeTrigger,
                                        reducedMotion = reducedMotion,
                                        offlineSuggestions = stateSuggestions,
                                        modifier = Modifier
                                            .weight(1f)
                                            .bringIntoViewRequester(stateRequester),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ClinicalBentoTextField(
                                        value = postalCode,
                                        onValueChange = {
                                            postalCode = it
                                            if (SetupValidators.validatePostalCode(it, country) == null) {
                                                onClearFieldError(false, false, false, false, true, false, false, false, false)
                                            }
                                        },
                                        label = if (isIndia) "PIN Code" else "Postal / ZIP Code",
                                        isRequired = true,
                                        isValid = postalValid,
                                        errorMessage = errors.postalCodeError,
                                        shakeTrigger = shakeTrigger,
                                        reducedMotion = reducedMotion,
                                        keyboardType = if (isIndia) KeyboardType.Number else KeyboardType.Text,
                                        capitalization = KeyboardCapitalization.Characters,
                                        modifier = Modifier
                                            .weight(1f)
                                            .bringIntoViewRequester(postalRequester),
                                    )
                                    ClinicalBentoTextField(
                                        value = country,
                                        onValueChange = {
                                            country = it
                                            if (it.isNotBlank()) onClearFieldError(false, false, false, false, false, true, false, false, false)
                                        },
                                        label = "Country",
                                        isRequired = true,
                                        isValid = countryValid,
                                        errorMessage = errors.countryError,
                                        shakeTrigger = shakeTrigger,
                                        reducedMotion = reducedMotion,
                                        offlineSuggestions = countrySuggestions,
                                        modifier = Modifier
                                            .weight(1f)
                                            .bringIntoViewRequester(countryRequester),
                                    )
                                }
                            } else {
                                ClinicalBentoTextField(
                                    value = city,
                                    onValueChange = {
                                        city = it
                                        if (it.isNotBlank()) onClearFieldError(false, false, true, false, false, false, false, false, false)
                                    },
                                    label = "City",
                                    isRequired = true,
                                    isValid = cityValid,
                                    errorMessage = errors.cityError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    offlineSuggestions = citySuggestions,
                                    modifier = Modifier.bringIntoViewRequester(cityRequester),
                                )
                                ClinicalBentoTextField(
                                    value = stateOrProvince,
                                    onValueChange = {
                                        stateOrProvince = it
                                        if (it.isNotBlank()) onClearFieldError(false, false, false, true, false, false, false, false, false)
                                    },
                                    label = "State / Province",
                                    isRequired = true,
                                    isValid = stateValid,
                                    errorMessage = errors.stateOrProvinceError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    offlineSuggestions = stateSuggestions,
                                    modifier = Modifier.bringIntoViewRequester(stateRequester),
                                )
                                ClinicalBentoTextField(
                                    value = postalCode,
                                    onValueChange = {
                                        postalCode = it
                                        if (SetupValidators.validatePostalCode(it, country) == null) {
                                            onClearFieldError(false, false, false, false, true, false, false, false, false)
                                        }
                                    },
                                    label = if (isIndia) "PIN Code" else "Postal / ZIP Code",
                                    isRequired = true,
                                    isValid = postalValid,
                                    errorMessage = errors.postalCodeError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    keyboardType = if (isIndia) KeyboardType.Number else KeyboardType.Text,
                                    capitalization = KeyboardCapitalization.Characters,
                                    modifier = Modifier.bringIntoViewRequester(postalRequester),
                                )
                                ClinicalBentoTextField(
                                    value = country,
                                    onValueChange = {
                                        country = it
                                        if (it.isNotBlank()) onClearFieldError(false, false, false, false, false, true, false, false, false)
                                    },
                                    label = "Country",
                                    isRequired = true,
                                    isValid = countryValid,
                                    errorMessage = errors.countryError,
                                    shakeTrigger = shakeTrigger,
                                    reducedMotion = reducedMotion,
                                    offlineSuggestions = countrySuggestions,
                                    modifier = Modifier.bringIntoViewRequester(countryRequester),
                                )
                            }

                            ClinicalBentoTextField(
                                value = contact,
                                onValueChange = {
                                    contact = it
                                    if (it.count { ch -> ch.isDigit() } >= 6) {
                                        onClearFieldError(false, false, false, false, false, false, true, false, false)
                                    }
                                },
                                label = "Primary Contact Number",
                                isRequired = true,
                                isValid = contactValid,
                                errorMessage = errors.contactError,
                                shakeTrigger = shakeTrigger,
                                reducedMotion = reducedMotion,
                                keyboardType = KeyboardType.Phone,
                                imeAction = if (optionalExpanded) ImeAction.Next else ImeAction.Done,
                                onImeAction = if (!optionalExpanded) submitInstitute else null,
                                modifier = Modifier.bringIntoViewRequester(contactRequester),
                            )
                        }
                    }
                }

                // Card 2: Collapsible Optional Details Bento Accordion
                AdditionalInstituteDetailsAccordion(
                    expanded = optionalExpanded,
                    onToggle = { optionalExpanded = !optionalExpanded },
                    hfrId = hfrId,
                    onHfrIdChange = { hfrId = it },
                    ceaNumber = ceaNumber,
                    onCeaNumberChange = { ceaNumber = it },
                    email = email,
                    onEmailChange = {
                        email = it
                        onClearFieldError(false, false, false, false, false, false, false, true, false)
                    },
                    emailError = errors.emailError,
                    website = website,
                    onWebsiteChange = {
                        website = it
                        onClearFieldError(false, false, false, false, false, false, false, false, true)
                    },
                    websiteError = errors.websiteError,
                    shakeTrigger = shakeTrigger,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.bentoStaggeredEntrance(bentoVisible, 120L, reducedMotion),
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun DoctorProfileSetupScreen(
    doctor: DoctorEntity?,
    instituteName: String?,
    errors: DoctorValidationResult,
    onResetErrors: () -> Unit,
    onClearFieldError: (fullName: Boolean, qualification: Boolean, council: Boolean, regNo: Boolean, email: Boolean) -> Unit,
    onDraftPersist: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contact: String,
        email: String,
    ) -> Unit,
    onBack: () -> Unit,
    onSaveAndContinue: (
        fullName: String,
        qualification: String,
        specialization: String,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String,
        hprId: String,
        contact: String,
        email: String,
    ) -> Unit,
) {
    var fullName by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.fullName ?: "") }
    var qualification by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.qualification ?: "") }
    var specialization by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.specialization ?: "") }
    var medicalCouncilId by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.medicalCouncilId) }
    var medicalCouncil by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.medicalCouncil ?: "") }
    var registrationNumber by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.registrationNumber ?: "") }
    var registrationDate by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.registrationDate ?: "") }
    var hprId by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.hprId ?: "") }
    var contact by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.contactNumber ?: "") }
    var email by rememberSaveable(doctor?.id) { mutableStateOf(doctor?.email ?: "") }
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

    if (showCouncilPicker) {
        MedicalCouncilSelectorScreen(
            selectedCouncilId = medicalCouncilId,
            selectedCouncilName = medicalCouncil,
            onSelect = { id, name ->
                medicalCouncilId = id
                medicalCouncil = name
                onClearFieldError(false, false, true, false, false)
                showCouncilPicker = false
            },
            onBack = { showCouncilPicker = false },
        )
        return
    }

    LaunchedEffect(Unit) {
        onResetErrors()
    }

    val latestPersist by rememberUpdatedState {
        onDraftPersist(
            fullName,
            qualification,
            specialization,
            medicalCouncilId,
            medicalCouncil,
            registrationNumber,
            registrationDate,
            hprId,
            contact,
            email,
        )
    }

    DisposableEffect(Unit) {
        onDispose { latestPersist() }
    }

    OnboardingScaffold(
        stepIndex = 2,
        title = "Doctor Registration",
        subtitle = if (!instituteName.isNullOrBlank()) {
            "Register practitioner for $instituteName"
        } else {
            "Required practitioner details"
        },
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
                    if (it.isNotBlank()) onClearFieldError(true, false, false, false, false)
                },
                label = "Full Registered Name *",
                errorMessage = errors.fullNameError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = qualification,
                onValueChange = {
                    qualification = it
                    if (it.isNotBlank()) onClearFieldError(false, true, false, false, false)
                },
                label = "Qualification * (e.g., MBBS, MD)",
                errorMessage = errors.qualificationError,
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = medicalCouncil,
                onValueChange = {
                    medicalCouncil = it
                    medicalCouncilId = null
                    if (it.isNotBlank()) onClearFieldError(false, false, true, false, false)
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
                    if (it.isNotBlank()) onClearFieldError(false, false, false, true, false)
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
                label = "ABDM HPR ID (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = registrationDate,
                onValueChange = { registrationDate = it },
                label = "Registration Date (Optional)",
                imeAction = ImeAction.Next,
            )
            CertQFormTextField(
                value = contact,
                onValueChange = { contact = it },
                label = "Contact Number (Optional)",
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Phone,
            )
            CertQFormTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearFieldError(false, false, false, false, true)
                },
                label = "Email (Optional)",
                errorMessage = errors.emailError,
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Email,
            )
        }

        CertQPrimaryButton(
            text = "Save & Continue to Association",
            onClick = {
                onSaveAndContinue(
                    fullName,
                    qualification,
                    specialization,
                    medicalCouncilId,
                    medicalCouncil,
                    registrationNumber,
                    registrationDate,
                    hprId,
                    contact,
                    email,
                )
            },
        )
    }
}

@Composable
fun DoctorAssociationSetupScreen(
    institute: InstituteEntity?,
    doctor: DoctorEntity?,
    departments: List<DepartmentEntity>,
    currentDepartmentId: Long?,
    associationError: String?,
    onClearError: () -> Unit,
    onCreateDepartment: (instituteId: Long, name: String, onCreated: (Long) -> Unit) -> Unit,
    onBack: () -> Unit,
    onAssociateAndContinue: (departmentId: Long?) -> Unit,
) {
    var selectedDepartmentId by rememberSaveable(institute?.id, currentDepartmentId) {
        mutableStateOf(currentDepartmentId)
    }
    var newDepartmentName by rememberSaveable { mutableStateOf("") }
    val ext = CertQTheme.colors

    LaunchedEffect(Unit) {
        onClearError()
    }

    OnboardingScaffold(
        stepIndex = 3,
        title = "Institute Association",
        subtitle = "Link doctor to the selected institute",
        onBack = onBack,
    ) {
        CertQCard {
            Text(
                text = "Association Context",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ReviewRow("Selected Institute", institute?.name ?: "No institute selected")
            ReviewRow("Registered Doctor", doctor?.fullName ?: "No doctor registered")
        }

        if (!associationError.isNullOrBlank()) {
            CertQInfoPanel(
                title = "Association Issue",
                body = associationError,
                tone = InfoPanelTone.WARNING,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
            Text(
                text = "Department Assignment (Optional)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Solo practitioners and general clinics do not require a department. Departments listed below belong exclusively to ${institute?.name ?: "the selected institute"}.",
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    1.dp,
                    if (selectedDepartmentId == null) MaterialTheme.colorScheme.primary else ext.subtleBorder,
                ),
                color = if (selectedDepartmentId == null) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                onClick = {
                    selectedDepartmentId = null
                    onClearError()
                },
            ) {
                Row(
                    modifier = Modifier.padding(CertQSpacing.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedDepartmentId == null,
                        onClick = {
                            selectedDepartmentId = null
                            onClearError()
                        },
                    )
                    Text(
                        text = "No Department (General / Solo)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selectedDepartmentId == null) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = CertQSpacing.small),
                    )
                }
            }

            departments.forEach { dept ->
                val isSelected = selectedDepartmentId == dept.id
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder),
                    color = if (isSelected) ext.selectedSurface else MaterialTheme.colorScheme.surface,
                    onClick = {
                        selectedDepartmentId = dept.id
                        onClearError()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(CertQSpacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                selectedDepartmentId = dept.id
                                onClearError()
                            },
                        )
                        Text(
                            text = dept.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) ext.onSelectedSurface else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = CertQSpacing.small),
                        )
                    }
                }
            }
        }

        if (institute != null) {
            Column(verticalArrangement = Arrangement.spacedBy(CertQSpacing.small)) {
                Text(
                    text = "Add Department to ${institute.name} (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CertQFormTextField(
                    value = newDepartmentName,
                    onValueChange = {
                        newDepartmentName = it
                        onClearError()
                    },
                    label = "New Department Name (e.g., General Medicine)",
                    imeAction = ImeAction.Done,
                )
                CertQSecondaryButton(
                    text = "Create Department",
                    enabled = newDepartmentName.isNotBlank(),
                    onClick = {
                        onCreateDepartment(institute.id, newDepartmentName) { createdId ->
                            selectedDepartmentId = createdId
                            newDepartmentName = ""
                        }
                    },
                )
            }
        }

        CertQPrimaryButton(
            text = "Associate & Continue to Signature",
            enabled = institute != null && doctor != null,
            onClick = { onAssociateAndContinue(selectedDepartmentId) },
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
        stepIndex = 4,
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
        stepIndex = 5,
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
        stepIndex = 6,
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
    reviewError: String?,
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
        stepIndex = 7,
        title = "Review & Finish",
        subtitle = "Verify your saved setup details",
        onBack = onBack,
    ) {
        if (!reviewError.isNullOrBlank()) {
            CertQInfoPanel(
                title = "Setup Incomplete",
                body = reviewError,
                tone = InfoPanelTone.WARNING,
            )
        }

        ReviewSectionCard(
            title = "Institute",
            onEdit = { onEditStep(OnboardingStep.INSTITUTE_PROFILE) },
        ) {
            ReviewRow("Name", inst?.name.orEmpty())
            ReviewRow("Address", inst?.address.orEmpty())
            ReviewRow("Contact Number", inst?.contactNumber.orEmpty())
            if (!inst?.hfrId.isNullOrBlank()) ReviewRow("HFR ID", inst?.hfrId.orEmpty())
            if (!inst?.ceaNumber.isNullOrBlank()) ReviewRow("CEA Registration", inst?.ceaNumber.orEmpty())
        }

        ReviewSectionCard(
            title = "Doctor",
            onEdit = { onEditStep(OnboardingStep.DOCTOR_PROFILE) },
        ) {
            ReviewRow("Registered Name", doc?.fullName.orEmpty())
            ReviewRow("Qualification", doc?.qualification.orEmpty())
            ReviewRow("Medical Council", doc?.medicalCouncil.orEmpty())
            ReviewRow("Registration Number", doc?.registrationNumber.orEmpty())
            if (!doc?.specialization.isNullOrBlank()) ReviewRow("Specialization", doc?.specialization.orEmpty())
            if (!doc?.hprId.isNullOrBlank()) ReviewRow("HPR ID", doc?.hprId.orEmpty())
        }

        ReviewSectionCard(
            title = "Association",
            onEdit = { onEditStep(OnboardingStep.DOCTOR_ASSOCIATION) },
        ) {
            ReviewRow("Selected Institute", inst?.name.orEmpty())
            ReviewRow(
                "Department",
                state.associatedDepartment?.name ?: "No department (General / Solo)",
            )
            ReviewRow(
                "Status",
                if (state.hasActiveAssociation) "Associated" else "Not yet associated",
            )
        }

        ReviewSectionCard(
            title = "Configuration",
            onEdit = { onEditStep(OnboardingStep.SIGNATURE_CONFIG) },
        ) {
            ReviewRow("Signature Mode", state.prefs.signatureMode.label)
            ReviewRow("Example Number Format", "$exampleFormat (preview only)")
            ReviewRow("Annual Reset", if (num?.resetAnnually != false) "Enabled" else "Disabled")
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
