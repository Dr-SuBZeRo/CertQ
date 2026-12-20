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
import androidx.compose.material.icons.rounded.Description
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
import com.certq.core.domain.model.DoctorCredentialCatalog
import com.certq.core.domain.model.IndianMedicalCouncilDirectory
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                    reducedMotion = reducedMotion,
                    totalSteps = 6,
                    stepLabel = "Institute Setup",
                    subtitle = "Create or select your clinic / hospital.",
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
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                        .clinicalCardEntrance(
                            visible = bentoVisible,
                            reducedMotion = reducedMotion,
                            offsetDp = 10.dp,
                            durationMs = 250,
                        ),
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
                    modifier = Modifier.clinicalCardEntrance(
                        visible = bentoVisible,
                        reducedMotion = reducedMotion,
                        offsetDp = 10.dp,
                        durationMs = 260,
                    ),
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun DoctorProfileSetupScreen(
    doctor: DoctorEntity?,
    institute: InstituteEntity?,
    existingDepartments: List<DepartmentEntity> = emptyList(),
    associatedDepartment: DepartmentEntity? = null,
    errors: DoctorValidationResult,
    isSaving: Boolean = false,
    saveSucceeded: Boolean = false,
    saveError: String? = null,
    currentStep: Int = OnboardingStep.DOCTOR_PROFILE.order,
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
        instituteId: Long?,
        departmentName: String,
    ) -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    var optionalExpanded by rememberSaveable { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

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
    var assignDepartment by rememberSaveable(doctor?.id, associatedDepartment?.id) {
        mutableStateOf(associatedDepartment != null)
    }
    var departmentName by rememberSaveable(doctor?.id, associatedDepartment?.id) {
        mutableStateOf(associatedDepartment?.name ?: "")
    }
    var showCouncilPicker by rememberSaveable { mutableStateOf(false) }

    val view = LocalView.current
    DisposableEffect(view, showCouncilPicker) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        val previousLightNavBars = controller?.isAppearanceLightNavigationBars
        if (controller != null && !showCouncilPicker) {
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

    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val fullNameRequester = remember { BringIntoViewRequester() }
    val qualificationRequester = remember { BringIntoViewRequester() }
    val councilRequester = remember { BringIntoViewRequester() }
    val regNoRequester = remember { BringIntoViewRequester() }

    val fullNameValid = fullName.trim().isNotEmpty()
    val qualificationValid = qualification.trim().isNotEmpty()
    val councilValid = medicalCouncil.trim().isNotEmpty()
    val regNoValid = registrationNumber.trim().isNotEmpty()
    val allRequiredValid = fullNameValid && qualificationValid && councilValid && regNoValid

    val effectiveDepartmentName = if (assignDepartment) departmentName else ""
    val existingDepartmentNames = remember(existingDepartments) {
        existingDepartments.filter { !it.isArchived }.map { it.name }
    }

    val submitDoctor = {
        focusManager.clearFocus()
        val validation = SetupValidators.validateDoctor(
            fullName = fullName,
            qualification = qualification,
            medicalCouncil = medicalCouncil,
            registrationNumber = registrationNumber,
            email = email,
        )
        if (!validation.isValid) {
            shakeTrigger++
            if (validation.emailError != null) {
                optionalExpanded = true
            }
            coroutineScope.launch {
                delay(50)
                when {
                    validation.fullNameError != null -> fullNameRequester.bringIntoView()
                    validation.qualificationError != null -> qualificationRequester.bringIntoView()
                    validation.medicalCouncilError != null -> councilRequester.bringIntoView()
                    validation.registrationNumberError != null -> regNoRequester.bringIntoView()
                }
            }
        }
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
            institute?.id,
            effectiveDepartmentName,
        )
    }

    val resolvedStep = 2
    val contextSubtitle = "Register your professional credentials and institute association."

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                            text = "Doctor Profile",
                            color = ClinicalSlateTokens.PrimaryText,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Enter practitioner credentials for doctor registration.",
                            color = ClinicalSlateTokens.SecondaryText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                ClinicalOnboardingStepProgress(
                    currentStep = resolvedStep,
                    reducedMotion = reducedMotion,
                    totalSteps = 6,
                    stepLabel = "Doctor Registration",
                    subtitle = contextSubtitle,
                )
            }
        },
        bottomBar = {
            ClinicalSaveActionDock(
                buttonText = "Save & Continue to Signature",
                loadingText = "Saving Doctor & Association...",
                allRequiredValid = allRequiredValid,
                isSaving = isSaving,
                saveSucceeded = saveSucceeded,
                saveError = saveError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = submitDoctor,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Card 1: Required Doctor Credentials Bento Card
                ClinicalBentoSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clinicalCardEntrance(
                            visible = bentoVisible,
                            reducedMotion = reducedMotion,
                            offsetDp = 10.dp,
                            durationMs = 250,
                        ),
                    backgroundColor = ClinicalSlateTokens.ElevatedTile,
                    cornerRadius = 18.dp,
                ) {
                    Column(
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Practitioner Credentials",
                                color = ClinicalSlateTokens.PrimaryText,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = "Required for medical certificate attestation and signature (* required)",
                                color = ClinicalSlateTokens.SecondaryText,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                            )
                        }

                        ClinicalBentoTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                if (it.isNotBlank()) onClearFieldError(true, false, false, false, false)
                            },
                            label = "Full Registered Name",
                            isRequired = true,
                            isValid = fullNameValid,
                            errorMessage = errors.fullNameError,
                            shakeTrigger = shakeTrigger,
                            reducedMotion = reducedMotion,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.bringIntoViewRequester(fullNameRequester),
                        )

                        ClinicalBentoTextField(
                            value = qualification,
                            onValueChange = {
                                qualification = it
                                if (it.isNotBlank()) onClearFieldError(false, true, false, false, false)
                            },
                            label = "Qualification",
                            isRequired = true,
                            isValid = qualificationValid,
                            errorMessage = errors.qualificationError,
                            shakeTrigger = shakeTrigger,
                            reducedMotion = reducedMotion,
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                            offlineSuggestions = DoctorCredentialCatalog.commonQualifications,
                            supportingHint = "Common offline suggestions (e.g., MBBS, MD); custom qualifications supported.",
                            modifier = Modifier.bringIntoViewRequester(qualificationRequester),
                        )

                        MedicalCouncilAutocompleteField(
                            councilName = medicalCouncil,
                            councilId = medicalCouncilId,
                            onCouncilTextChange = {
                                medicalCouncil = it
                                if (medicalCouncilId != IndianMedicalCouncilDirectory.CUSTOM_ID) {
                                    medicalCouncilId = null
                                }
                                if (it.isNotBlank()) onClearFieldError(false, false, true, false, false)
                            },
                            onSelectDirectoryEntry = { entry ->
                                medicalCouncilId = entry.id
                                medicalCouncil = entry.officialName
                                onClearFieldError(false, false, true, false, false)
                            },
                            onSelectCustomAuthority = {
                                medicalCouncilId = IndianMedicalCouncilDirectory.CUSTOM_ID
                                onClearFieldError(false, false, true, false, false)
                            },
                            onBrowseDirectory = { showCouncilPicker = true },
                            errorMessage = errors.medicalCouncilError,
                            shakeTrigger = shakeTrigger,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.bringIntoViewRequester(councilRequester),
                        )

                        ClinicalBentoTextField(
                            value = registrationNumber,
                            onValueChange = {
                                registrationNumber = it
                                if (it.isNotBlank()) onClearFieldError(false, false, false, true, false)
                            },
                            label = "Registration Number",
                            isRequired = true,
                            isValid = regNoValid,
                            errorMessage = errors.registrationNumberError,
                            shakeTrigger = shakeTrigger,
                            reducedMotion = reducedMotion,
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = if (optionalExpanded) ImeAction.Next else ImeAction.Done,
                            onImeAction = if (!optionalExpanded) submitDoctor else null,
                            modifier = Modifier.bringIntoViewRequester(regNoRequester),
                        )
                    }
                }

                // Card 2: Collapsible Optional Details Bento Accordion (includes Department Assignment)
                AdditionalDoctorDetailsAccordion(
                    expanded = optionalExpanded,
                    onToggle = { optionalExpanded = !optionalExpanded },
                    specialization = specialization,
                    onSpecializationChange = { specialization = it },
                    hprId = hprId,
                    onHprIdChange = { hprId = it },
                    registrationDate = registrationDate,
                    onRegistrationDateChange = { registrationDate = it },
                    contact = contact,
                    onContactChange = { contact = it },
                    email = email,
                    onEmailChange = {
                        email = it
                        onClearFieldError(false, false, false, false, true)
                    },
                    emailError = errors.emailError,
                    assignDepartment = assignDepartment,
                    onAssignDepartmentChange = { enabled ->
                        assignDepartment = enabled
                        if (!enabled) {
                            departmentName = ""
                        }
                    },
                    departmentName = departmentName,
                    onDepartmentNameChange = { departmentName = it },
                    existingDepartmentNames = existingDepartmentNames,
                    shakeTrigger = shakeTrigger,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.clinicalCardEntrance(
                        visible = bentoVisible,
                        reducedMotion = reducedMotion,
                        offsetDp = 10.dp,
                        durationMs = 260,
                    ),
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun SignatureConfigSetupScreen(
    prefs: OnboardingPreferencesState,
    isSaving: Boolean = false,
    saveSucceeded: Boolean = false,
    saveError: String? = null,
    onResetState: () -> Unit = {},
    onBack: () -> Unit,
    onContinue: (SignatureMode) -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    var selectedMode by rememberSaveable { mutableStateOf(prefs.signatureMode) }

    ClinicalSlateSystemBarsEffect()
    LaunchedEffect(Unit) {
        onResetState()
    }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ClinicalSetupTopBar(
                stepIndex = 3,
                title = "Signature Configuration",
                subtitle = "Configure how your certificates will be signed.",
                reducedMotion = reducedMotion,
                onBack = onBack,
            )
        },
        bottomBar = {
            ClinicalSaveActionDock(
                buttonText = "Save & Continue to Numbering",
                loadingText = "Saving Signature...",
                allRequiredValid = true,
                isSaving = isSaving,
                saveSucceeded = saveSucceeded,
                saveError = saveError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = { onContinue(selectedMode) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ClinicalBentoNoticeTile(
                title = "Visual Signature Preference",
                body = "Choose how you prefer to sign printed or exported certificates. Visual signatures are for document presentation and are not cryptographic digital signatures.",
                icon = Icons.Rounded.Edit,
                accentColor = ClinicalSlateTokens.ClinicalCyan,
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion),
            )

            ClinicalBentoSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clinicalCardEntrance(bentoVisible, reducedMotion, offsetDp = 10.dp, durationMs = 260),
                backgroundColor = ClinicalSlateTokens.ElevatedTile,
                cornerRadius = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Signature Mode",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    SignatureMode.entries.forEach { mode ->
                        val isSelected = selectedMode == mode
                        val isAvailableNow = mode == SignatureMode.MANUAL_PRINT_AND_SIGN
                        ClinicalBentoSelectionTile(
                            title = mode.label,
                            badgeLabel = if (isAvailableNow) "Available now" else "Planned (preference saved)",
                            badgeActive = isAvailableNow,
                            selected = isSelected,
                            reducedMotion = reducedMotion,
                            onClick = { selectedMode = mode },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun NumberingConfigSetupScreen(
    numberingConfig: CertificateNumberingConfigEntity?,
    isSaving: Boolean = false,
    saveSucceeded: Boolean = false,
    saveError: String? = null,
    onResetState: () -> Unit = {},
    onBack: () -> Unit,
    onContinue: (prefix: String, includeYear: Boolean, resetAnnually: Boolean) -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    var prefix by rememberSaveable { mutableStateOf(numberingConfig?.prefix ?: "CERTQ") }
    var includeYear by rememberSaveable { mutableStateOf(numberingConfig?.includeYear ?: true) }
    var resetAnnually by rememberSaveable { mutableStateOf(numberingConfig?.resetAnnually ?: true) }
    var prefixTouched by rememberSaveable { mutableStateOf(false) }

    ClinicalSlateSystemBarsEffect()
    LaunchedEffect(Unit) {
        onResetState()
    }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    val prefixValid = prefix.trim().isNotEmpty()
    val prefixError = if ((prefixTouched || saveError != null) && !prefixValid) {
        "Certificate prefix is required."
    } else {
        null
    }
    val exampleNumber = CertificateNumberPreviewFormatter.formatExample(
        prefix = prefix,
        includeYear = includeYear,
    )

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ClinicalSetupTopBar(
                stepIndex = 4,
                title = "Certificate Numbering",
                subtitle = "Set up your institute's certificate numbering.",
                reducedMotion = reducedMotion,
                onBack = onBack,
            )
        },
        bottomBar = {
            ClinicalSaveActionDock(
                buttonText = "Save & Continue to Security",
                loadingText = "Saving Numbering...",
                allRequiredValid = prefixValid,
                isSaving = isSaving,
                saveSucceeded = saveSucceeded,
                saveError = saveError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = {
                    prefixTouched = true
                    onContinue(prefix, includeYear, resetAnnually)
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ClinicalBentoSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clinicalCardEntrance(bentoVisible, reducedMotion),
                backgroundColor = ClinicalSlateTokens.ElevatedTile,
                cornerRadius = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Numbering Format",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    ClinicalBentoTextField(
                        value = prefix,
                        onValueChange = {
                            prefix = it
                            prefixTouched = true
                            if (saveError != null) onResetState()
                        },
                        label = "Certificate Prefix",
                        isRequired = true,
                        isValid = prefixValid,
                        errorMessage = prefixError,
                        reducedMotion = reducedMotion,
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    )
                    ClinicalBentoToggleRow(
                        title = "Include year in certificate number",
                        subtitle = "Appends the issue year to keep annual records clear",
                        checked = includeYear,
                        onCheckedChange = { includeYear = it },
                    )
                    HorizontalDivider(color = ClinicalSlateTokens.HairlineBorder)
                    ClinicalBentoToggleRow(
                        title = "Reset sequence annually",
                        subtitle = "Starts sequence from 00001 at the beginning of each calendar year",
                        checked = resetAnnually,
                        onCheckedChange = { resetAnnually = it },
                    )
                }
            }

            ClinicalBentoNoticeTile(
                title = "Example Format: $exampleNumber",
                body = "Preview only — does not reserve or allocate a real certificate number. Actual numbers are assigned sequentially only when a certificate is issued and are never reused.",
                icon = Icons.Rounded.Description,
                accentColor = ClinicalSlateTokens.ClinicalTeal,
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion, offsetDp = 10.dp, durationMs = 260),
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun SecurityPreferencesSetupScreen(
    prefs: OnboardingPreferencesState,
    isSaving: Boolean = false,
    saveSucceeded: Boolean = false,
    saveError: String? = null,
    onResetState: () -> Unit = {},
    onBack: () -> Unit,
    onContinue: (appLockPreferred: Boolean, biometricPreferred: Boolean, backupAcknowledged: Boolean) -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }
    var appLockPreferred by rememberSaveable { mutableStateOf(prefs.appLockPreferred) }
    var biometricPreferred by rememberSaveable { mutableStateOf(prefs.biometricPreferred) }
    var backupAcknowledged by rememberSaveable { mutableStateOf(prefs.backupAcknowledged) }

    ClinicalSlateSystemBarsEffect()
    LaunchedEffect(Unit) {
        onResetState()
    }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ClinicalSetupTopBar(
                stepIndex = 5,
                title = "Security & Backup",
                subtitle = "Protect your data and configure backup.",
                reducedMotion = reducedMotion,
                onBack = onBack,
            )
        },
        bottomBar = {
            ClinicalSaveActionDock(
                buttonText = "Continue to Review",
                loadingText = "Saving Preferences...",
                allRequiredValid = true,
                isSaving = isSaving,
                saveSucceeded = saveSucceeded,
                saveError = saveError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = { onContinue(appLockPreferred, biometricPreferred, backupAcknowledged) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ClinicalBentoNoticeTile(
                title = "Security Features Not Yet Active",
                body = "Application PIN/biometric lock and password-encrypted .certqbackup are separate controls scheduled for their dedicated security milestones. Your preferences below are saved locally.",
                icon = Icons.Rounded.Lock,
                accentColor = ClinicalSlateTokens.ClinicalCyan,
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion),
            )

            ClinicalBentoSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clinicalCardEntrance(bentoVisible, reducedMotion, offsetDp = 10.dp, durationMs = 260),
                backgroundColor = ClinicalSlateTokens.ElevatedTile,
                cornerRadius = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Protection & Backup Preferences",
                        color = ClinicalSlateTokens.PrimaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    ClinicalBentoToggleRow(
                        title = "Optional Application Lock (PIN / Password)",
                        subtitle = if (appLockPreferred) "Preference: Enabled (Not yet active)" else "Disabled",
                        checked = appLockPreferred,
                        onCheckedChange = { appLockPreferred = it },
                    )
                    HorizontalDivider(color = ClinicalSlateTokens.HairlineBorder)
                    ClinicalBentoToggleRow(
                        title = "Biometric Unlock",
                        subtitle = if (biometricPreferred) "Preference: Enabled (Not yet active)" else "Disabled",
                        checked = biometricPreferred,
                        onCheckedChange = { biometricPreferred = it },
                    )
                    HorizontalDivider(color = ClinicalSlateTokens.HairlineBorder)
                    ClinicalBentoToggleRow(
                        title = "Encrypted Backup Reminder",
                        subtitle = if (backupAcknowledged) "Preference: Enabled (Not yet active)" else "Disabled",
                        checked = backupAcknowledged,
                        onCheckedChange = { backupAcknowledged = it },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun SetupReviewScreen(
    state: SetupSummaryState,
    reviewError: String?,
    isCompleting: Boolean = false,
    completeSucceeded: Boolean = false,
    onEditStep: (OnboardingStep) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animateContinuously = rememberWelcomeAnimationsActive(reducedMotion)
    var bentoVisible by remember { mutableStateOf(reducedMotion) }

    ClinicalSlateSystemBarsEffect()
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) bentoVisible = true
    }

    val doc = state.primaryDoctor
    val inst = state.primaryInstitute
    val num = state.numberingConfig
    val exampleFormat = CertificateNumberPreviewFormatter.formatExample(
        prefix = num?.prefix ?: "CERTQ",
        includeYear = num?.includeYear ?: true,
    )

    Scaffold(
        containerColor = ClinicalSlateTokens.BaseCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ClinicalSetupTopBar(
                stepIndex = 6,
                title = "Review & Finish",
                subtitle = "Review your setup before opening CertQ.",
                reducedMotion = reducedMotion,
                onBack = onBack,
            )
        },
        bottomBar = {
            ClinicalSaveActionDock(
                buttonText = "Finish & Open Dashboard",
                loadingText = "Finalizing Setup...",
                allRequiredValid = state.isReadyToIssue,
                isSaving = isCompleting,
                saveSucceeded = completeSucceeded,
                saveError = reviewError,
                animateContinuously = animateContinuously,
                reducedMotion = reducedMotion,
                onSaveClick = onFinish,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReviewSectionCard(
                title = "Institute",
                onEdit = { onEditStep(OnboardingStep.INSTITUTE_PROFILE) },
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion),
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
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion, offsetDp = 10.dp, durationMs = 255),
            ) {
                ReviewRow("Registered Name", doc?.fullName.orEmpty())
                ReviewRow("Qualification", doc?.qualification.orEmpty())
                ReviewRow("Medical Council", doc?.medicalCouncil.orEmpty())
                ReviewRow("Registration Number", doc?.registrationNumber.orEmpty())
                if (!doc?.specialization.isNullOrBlank()) ReviewRow("Specialization", doc?.specialization.orEmpty())
                if (!doc?.hprId.isNullOrBlank()) ReviewRow("HPR ID", doc?.hprId.orEmpty())
                ReviewRow(
                    "Associated Institute",
                    if (state.hasActiveAssociation && !inst?.name.isNullOrBlank()) {
                        inst?.name.orEmpty()
                    } else {
                        "Not yet associated"
                    },
                )
                ReviewRow(
                    "Department",
                    state.associatedDepartment?.name ?: "No Department (General / Solo)",
                )
            }

            ReviewSectionCard(
                title = "Configuration",
                onEdit = { onEditStep(OnboardingStep.SIGNATURE_CONFIG) },
                modifier = Modifier.clinicalCardEntrance(bentoVisible, reducedMotion, offsetDp = 10.dp, durationMs = 260),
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

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ReviewSectionCard(
    title: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ClinicalBentoSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = ClinicalSlateTokens.ElevatedTile,
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = ClinicalSlateTokens.PrimaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = ClinicalSlateTokens.ClinicalCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Edit",
                        color = ClinicalSlateTokens.ClinicalCyan,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            HorizontalDivider(color = ClinicalSlateTokens.HairlineBorder)
            content()
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = ClinicalSlateTokens.SecondaryText,
            fontSize = 12.sp,
        )
        Text(
            text = value.ifBlank { "Not provided" },
            color = ClinicalSlateTokens.PrimaryText,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        )
    }
}
