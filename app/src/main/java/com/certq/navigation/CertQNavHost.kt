package com.certq.navigation

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.component.CertQRoutes
import com.certq.core.designsystem.component.FloatingQLauncher
import com.certq.core.designsystem.component.GlobalNavDestination
import com.certq.core.designsystem.component.GlobalNavigationOverlay
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.security.SecureScreenPolicy
import com.certq.feature.main.HistoryScreen
import com.certq.feature.certificates.CertificateDetailScreen
import com.certq.feature.certificates.CertificateDraftFormScreen
import com.certq.feature.certificates.CertificateDraftListScreen
import com.certq.feature.certificates.CertificateDraftReviewScreen
import com.certq.feature.certificates.CertificateDraftViewModel
import com.certq.feature.certificates.CertificateHistoryScreen
import com.certq.feature.certificates.CertificateHistoryViewModel
import com.certq.feature.certificates.NewCertificateWorkflowScreen
import com.certq.feature.main.HomeScreen
import com.certq.feature.main.MoreScreen
import com.certq.feature.patients.AddEditPatientScreen
import com.certq.feature.patients.PatientDetailsScreen
import com.certq.feature.patients.PatientHistoryScreen
import com.certq.feature.patients.PatientListScreen
import com.certq.feature.patients.PatientViewModel
import com.certq.feature.doctors.AddEditDoctorScreen
import com.certq.feature.doctors.DoctorAssociationScreen
import com.certq.feature.doctors.DoctorDetailsScreen
import com.certq.feature.doctors.DoctorListScreen
import com.certq.feature.doctors.DoctorViewModel
import com.certq.feature.onboarding.ClinicalSlateTokens
import com.certq.feature.onboarding.DoctorProfileSetupScreen
import com.certq.feature.onboarding.InstituteProfileSetupScreen
import com.certq.feature.onboarding.NumberingConfigSetupScreen
import com.certq.feature.onboarding.OnboardingViewModel
import com.certq.feature.onboarding.SecurityPreferencesSetupScreen
import com.certq.feature.onboarding.SetupReviewScreen
import com.certq.feature.onboarding.SignatureConfigSetupScreen
import com.certq.feature.onboarding.WelcomeScreen
import com.certq.feature.organization.AddEditDepartmentScreen
import com.certq.feature.organization.AddEditInstituteScreen
import com.certq.feature.organization.DepartmentListScreen
import com.certq.feature.organization.InstituteDetailsScreen
import com.certq.feature.organization.InstituteListScreen
import com.certq.feature.organization.OrganizationViewModel

fun resolveResumeSetupRoute(state: SetupSummaryState): String {
    val saved = state.prefs.currentStep
    return if (saved == OnboardingStep.COMPLETED || saved == OnboardingStep.WELCOME) {
        when {
            state.primaryInstitute != null && (state.primaryDoctor == null || !state.hasActiveAssociation) ->
                OnboardingStep.DOCTOR_PROFILE.route
            else -> OnboardingStep.INSTITUTE_PROFILE.route
        }
    } else {
        saved.route
    }
}

@Composable
fun CertQNavHost(
    viewModel: OnboardingViewModel = hiltViewModel(),
    orgViewModel: OrganizationViewModel = hiltViewModel(),
    doctorViewModel: DoctorViewModel = hiltViewModel(),
    patientViewModel: PatientViewModel = hiltViewModel(),
    certificateDraftViewModel: CertificateDraftViewModel = hiltViewModel(),
    certificateHistoryViewModel: CertificateHistoryViewModel = hiltViewModel(),
) {
    val setupState by viewModel.setupState.collectAsStateWithLifecycle()
    val activeInstituteState by orgViewModel.activeInstituteState.collectAsStateWithLifecycle()
    val activeDoctorState by doctorViewModel.activeDoctorState.collectAsStateWithLifecycle()
    val issuedHistory by certificateHistoryViewModel.issuedHistory.collectAsStateWithLifecycle()
    val drafts by certificateDraftViewModel.drafts.collectAsStateWithLifecycle()
    val allDrafts by certificateDraftViewModel.allDrafts.collectAsStateWithLifecycle()
    val activePatients by certificateDraftViewModel.activePatients.collectAsStateWithLifecycle()
    val doctorErrors by viewModel.doctorErrors.collectAsStateWithLifecycle()
    val instituteErrors by viewModel.instituteErrors.collectAsStateWithLifecycle()
    val associationError by viewModel.associationError.collectAsStateWithLifecycle()
    val reviewError by viewModel.reviewError.collectAsStateWithLifecycle()

    val state = setupState
    if (state == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CertQProgressIndicator(description = "Loading CertQ")
        }
        return
    }

    val startDestination = if (state.prefs.onboardingCompleted || state.prefs.hasEnteredApp) {
        CertQRoutes.HOME
    } else {
        state.prefs.currentStep.route
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current
    DisposableEffect(currentRoute, context) {
        SecureScreenPolicy.applyForRoute(context, currentRoute)
        onDispose {
            if (SecureScreenPolicy.shouldEnableFlagSecure(currentRoute)) {
                SecureScreenPolicy.applyForRoute(context, null)
            }
        }
    }
    var isGlobalNavExpanded by rememberSaveable { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotionEnabled()
    val isClinicalSlateRoute =
        currentRoute == OnboardingStep.WELCOME.route ||
            currentRoute == OnboardingStep.INSTITUTE_PROFILE.route ||
            currentRoute == OnboardingStep.DOCTOR_PROFILE.route ||
            currentRoute == OnboardingStep.SIGNATURE_CONFIG.route ||
            currentRoute == OnboardingStep.NUMBERING_CONFIG.route ||
            currentRoute == OnboardingStep.SECURITY_PREFERENCES.route ||
            currentRoute == OnboardingStep.REVIEW.route
    val showGlobalQLauncher = currentRoute != null && !isClinicalSlateRoute

    LaunchedEffect(currentRoute) {
        if (!showGlobalQLauncher) {
            isGlobalNavExpanded = false
        }
    }
    BackHandler(enabled = isGlobalNavExpanded) {
        isGlobalNavExpanded = false
    }

    val navigateToResumeSetup: () -> Unit = {
        navController.navigate(resolveResumeSetupRoute(state))
    }

    CertQTheme(
        themeMode = state.prefs.themeMode,
        dynamicColor = state.prefs.dynamicColorEnabled,
    ) {
        Scaffold(
            containerColor = if (isClinicalSlateRoute) {
                ClinicalSlateTokens.BaseCanvas
            } else {
                MaterialTheme.colorScheme.background
            },
        ) { innerPadding ->
            val blurRadius by animateDpAsState(
                targetValue = if (isGlobalNavExpanded && !reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 8.dp else 0.dp,
                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200, easing = FastOutSlowInEasing),
                label = "global_nav_bg_blur",
            )
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier,
                ) {
            composable(
                route = OnboardingStep.WELCOME.route,
                exitTransition = {
                    when (targetState.destination.route) {
                        OnboardingStep.INSTITUTE_PROFILE.route -> if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth / 4 } +
                                fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        }
                        else -> null
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route == OnboardingStep.INSTITUTE_PROFILE.route) {
                        if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth / 4 } +
                                fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
            ) {
                WelcomeScreen(
                    onGetStarted = {
                        viewModel.startFreshOnboarding {
                            navController.navigate(OnboardingStep.INSTITUTE_PROFILE.route)
                        }
                    },
                    onExploreFirst = {
                        viewModel.exploreAppFirst {
                            navController.navigate(CertQRoutes.HOME) {
                                popUpTo(OnboardingStep.WELCOME.route) { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable(
                route = OnboardingStep.INSTITUTE_PROFILE.route,
                enterTransition = {
                    when (initialState.destination.route) {
                        OnboardingStep.WELCOME.route -> if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> fullWidth } +
                                fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        }
                        else -> null
                    }
                },
                exitTransition = {
                    if (targetState.destination.route == OnboardingStep.DOCTOR_PROFILE.route) {
                        if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth / 4 } +
                                fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route == OnboardingStep.DOCTOR_PROFILE.route) {
                        if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth / 4 } +
                                fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
                popExitTransition = {
                    if (targetState.destination.route == OnboardingStep.WELCOME.route) {
                        if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> fullWidth } +
                                fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
            ) {
                val isSavingInstitute by viewModel.isSavingInstitute.collectAsStateWithLifecycle()
                val instituteSaveSucceeded by viewModel.instituteSaveSucceeded.collectAsStateWithLifecycle()
                val instituteSaveError by viewModel.instituteSaveError.collectAsStateWithLifecycle()
                InstituteProfileSetupScreen(
                    institute = state.primaryInstitute,
                    availableInstitutes = state.availableInstitutes,
                    errors = instituteErrors,
                    isSaving = isSavingInstitute,
                    saveSucceeded = instituteSaveSucceeded,
                    saveError = instituteSaveError,
                    onResetErrors = { viewModel.resetInstituteErrors() },
                    onClearFieldError = { name, line1, city, stateField, postal, country, contact, email, website ->
                        viewModel.clearInstituteFieldError(
                            clearName = name,
                            clearLine1 = line1,
                            clearCity = city,
                            clearState = stateField,
                            clearPostal = postal,
                            clearCountry = country,
                            clearContact = contact,
                            clearEmail = email,
                            clearWebsite = website,
                        )
                    },
                    onDraftPersist = { name, line1, line2, city, stateField, postal, country, contact, hfrId, cea, email, website ->
                        viewModel.persistInstituteDraft(
                            name = name,
                            streetAddressLine1 = line1,
                            streetAddressLine2 = line2,
                            city = city,
                            stateOrProvince = stateField,
                            postalCode = postal,
                            country = country,
                            contact = contact,
                            hfrId = hfrId,
                            ceaNumber = cea,
                            email = email,
                            website = website,
                        )
                    },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.WELCOME)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.WELCOME.route)
                        }
                    },
                    onSaveAndContinue = { name, line1, line2, city, stateField, postal, country, contact, hfrId, cea, email, website ->
                        viewModel.saveInstituteAndContinue(
                            name = name,
                            streetAddressLine1 = line1,
                            streetAddressLine2 = line2,
                            city = city,
                            stateOrProvince = stateField,
                            postalCode = postal,
                            country = country,
                            contact = contact,
                            hfrId = hfrId,
                            ceaNumber = cea,
                            email = email,
                            website = website,
                        ) {
                            navController.navigate(OnboardingStep.DOCTOR_PROFILE.route)
                        }
                    },
                )
            }

            composable(
                route = OnboardingStep.DOCTOR_PROFILE.route,
                enterTransition = {
                    if (initialState.destination.route == OnboardingStep.INSTITUTE_PROFILE.route) {
                        if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> fullWidth } +
                                fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
                popExitTransition = {
                    if (targetState.destination.route == OnboardingStep.INSTITUTE_PROFILE.route) {
                        if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            ) { fullWidth -> fullWidth } +
                                fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        }
                    } else {
                        null
                    }
                },
            ) {
                val isSavingDoctor by viewModel.isSavingDoctor.collectAsStateWithLifecycle()
                val doctorSaveSucceeded by viewModel.doctorSaveSucceeded.collectAsStateWithLifecycle()
                val doctorSaveError by viewModel.doctorSaveError.collectAsStateWithLifecycle()
                DoctorProfileSetupScreen(
                    doctor = state.primaryDoctor,
                    institute = state.primaryInstitute,
                    existingDepartments = state.selectedInstituteDepartments,
                    associatedDepartment = state.associatedDepartment,
                    errors = doctorErrors,
                    isSaving = isSavingDoctor,
                    saveSucceeded = doctorSaveSucceeded,
                    saveError = doctorSaveError,
                    currentStep = OnboardingStep.DOCTOR_PROFILE.order,
                    onResetErrors = { viewModel.resetDoctorErrors() },
                    onClearFieldError = { fullName, qualification, council, regNo, email ->
                        viewModel.clearDoctorFieldError(
                            clearFullName = fullName,
                            clearQualification = qualification,
                            clearCouncil = council,
                            clearRegNo = regNo,
                            clearEmail = email,
                        )
                    },
                    onDraftPersist = { fullName, qualification, specialization, councilId, council, regNo, regDate, hprId, contact, email ->
                        viewModel.persistDoctorDraft(
                            fullName = fullName,
                            qualification = qualification,
                            specialization = specialization,
                            medicalCouncilId = councilId,
                            medicalCouncil = council,
                            registrationNumber = regNo,
                            registrationDate = regDate,
                            hprId = hprId,
                            contact = contact,
                            email = email,
                        )
                    },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.INSTITUTE_PROFILE)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.INSTITUTE_PROFILE.route)
                        }
                    },
                    onSaveAndContinue = { fullName, qualification, specialization, councilId, council, regNo, regDate, hprId, contact, email, instituteId, departmentName ->
                        viewModel.saveDoctorAndContinue(
                            fullName = fullName,
                            qualification = qualification,
                            specialization = specialization,
                            medicalCouncilId = councilId,
                            medicalCouncil = council,
                            registrationNumber = regNo,
                            registrationDate = regDate,
                            hprId = hprId,
                            contact = contact,
                            email = email,
                            instituteId = instituteId,
                            departmentName = departmentName,
                        ) {
                            navController.navigate(OnboardingStep.SIGNATURE_CONFIG.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.SIGNATURE_CONFIG.route) {
                val isSavingSig by viewModel.isSavingSignature.collectAsStateWithLifecycle()
                val sigSucceeded by viewModel.signatureSaveSucceeded.collectAsStateWithLifecycle()
                val sigError by viewModel.signatureSaveError.collectAsStateWithLifecycle()
                SignatureConfigSetupScreen(
                    prefs = state.prefs,
                    isSaving = isSavingSig,
                    saveSucceeded = sigSucceeded,
                    saveError = sigError,
                    onResetState = { viewModel.resetSignatureState() },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.DOCTOR_PROFILE.route)
                        }
                    },
                    onContinue = { mode ->
                        viewModel.saveSignatureAndContinue(mode) {
                            navController.navigate(OnboardingStep.NUMBERING_CONFIG.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.NUMBERING_CONFIG.route) {
                val isSavingNum by viewModel.isSavingNumbering.collectAsStateWithLifecycle()
                val numSucceeded by viewModel.numberingSaveSucceeded.collectAsStateWithLifecycle()
                val numError by viewModel.numberingSaveError.collectAsStateWithLifecycle()
                NumberingConfigSetupScreen(
                    numberingConfig = state.numberingConfig,
                    isSaving = isSavingNum,
                    saveSucceeded = numSucceeded,
                    saveError = numError,
                    onResetState = { viewModel.resetNumberingState() },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.SIGNATURE_CONFIG)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.SIGNATURE_CONFIG.route)
                        }
                    },
                    onContinue = { prefix, includeYear, resetAnnually ->
                        viewModel.saveNumberingAndContinue(prefix, includeYear, resetAnnually) {
                            navController.navigate(OnboardingStep.SECURITY_PREFERENCES.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.SECURITY_PREFERENCES.route) {
                val isSavingSec by viewModel.isSavingSecurity.collectAsStateWithLifecycle()
                val secSucceeded by viewModel.securitySaveSucceeded.collectAsStateWithLifecycle()
                val secError by viewModel.securitySaveError.collectAsStateWithLifecycle()
                SecurityPreferencesSetupScreen(
                    prefs = state.prefs,
                    isSaving = isSavingSec,
                    saveSucceeded = secSucceeded,
                    saveError = secError,
                    onResetState = { viewModel.resetSecurityState() },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.NUMBERING_CONFIG)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.NUMBERING_CONFIG.route)
                        }
                    },
                    onContinue = { appLock, biometric, backupAck ->
                        viewModel.saveSecurityAndContinue(appLock, biometric, backupAck) {
                            navController.navigate(OnboardingStep.REVIEW.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.REVIEW.route) {
                val isCompleting by viewModel.isCompletingSetup.collectAsStateWithLifecycle()
                val completeSucceeded by viewModel.setupCompleteSucceeded.collectAsStateWithLifecycle()
                SetupReviewScreen(
                    state = state,
                    reviewError = reviewError,
                    isCompleting = isCompleting,
                    completeSucceeded = completeSucceeded,
                    onEditStep = { targetStep ->
                        viewModel.clearReviewError()
                        viewModel.setCurrentStep(targetStep)
                        navController.navigate(targetStep.route)
                    },
                    onBack = {
                        viewModel.clearReviewError()
                        viewModel.setCurrentStep(OnboardingStep.SECURITY_PREFERENCES)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.SECURITY_PREFERENCES.route)
                        }
                    },
                    onFinish = {
                        viewModel.finishSetup {
                            navController.navigate(CertQRoutes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable(CertQRoutes.HOME) {
                HomeScreen(
                    setupState = state,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    issuedHistory = issuedHistory,
                    drafts = drafts,
                    activePatientsCount = activePatients.size,
                    onResumeSetup = navigateToResumeSetup,
                    onManageInstitutes = { navController.navigate("organization/institutes") },
                    onManageDoctors = { navController.navigate("doctors/list") },
                    onOpenPatientRegistration = {
                        navController.navigate(CertQRoutes.PATIENT_REGISTRATION)
                    },
                    onOpenNewCertificate = {
                        certificateDraftViewModel.selectCertificateType(null)
                        navController.navigate(CertQRoutes.NEW_CERTIFICATE) {
                            launchSingleTop = true
                        }
                    },
                    onOpenHistory = {
                        navController.navigate(CertQRoutes.HISTORY) {
                            launchSingleTop = true
                        }
                    },
                    onOpenCertificateDetail = { certId ->
                        navController.navigate("certificates/detail/$certId")
                    },
                    onOpenDrafts = {
                        navController.navigate("certificates/drafts")
                    },
                    contentPadding = innerPadding,
                )
            }

            composable(CertQRoutes.PATIENTS) {
                PatientListScreen(
                    viewModel = patientViewModel,
                    onAddPatient = { navController.navigate(CertQRoutes.PATIENT_REGISTRATION) },
                    onOpenDetails = { patientId -> navController.navigate("patients/details/$patientId") },
                    contentPadding = innerPadding,
                )
            }

            composable(CertQRoutes.NEW_CERTIFICATE) {
                NewCertificateWorkflowScreen(
                    viewModel = certificateDraftViewModel,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    onManageInstitutes = { navController.navigate("organization/institutes") },
                    onManageDoctors = { navController.navigate("doctors/list") },
                    onRegisterNewPatient = { navController.navigate(CertQRoutes.PATIENT_REGISTRATION) },
                    onOpenDraftForm = { draftId -> navController.navigate("certificates/draft/$draftId") },
                    onOpenDraftList = { navController.navigate("certificates/drafts") },
                    contentPadding = innerPadding,
                )
            }

            composable(CertQRoutes.HISTORY) {
                CertificateHistoryScreen(
                    viewModel = certificateHistoryViewModel,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    allDrafts = allDrafts,
                    onOpenDetail = { certId -> navController.navigate("certificates/detail/$certId") },
                    onOpenDraft = { draftId -> navController.navigate("certificates/draft/$draftId") },
                    onNewCertificate = {
                        certificateDraftViewModel.selectCertificateType(null)
                        navController.navigate(CertQRoutes.NEW_CERTIFICATE) {
                            launchSingleTop = true
                        }
                    },
                    onQuickStartWorkflow = { type ->
                        certificateDraftViewModel.selectCertificateType(type)
                        navController.navigate(CertQRoutes.NEW_CERTIFICATE) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSavedDrafts = { navController.navigate("certificates/drafts") },
                    contentPadding = innerPadding,
                )
            }

            composable(CertQRoutes.MORE) {
                MoreScreen(
                    setupState = state,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    onResumeSetup = navigateToResumeSetup,
                    onManageInstitutes = { navController.navigate(CertQRoutes.INSTITUTES) },
                    onManageDepartments = { instId -> navController.navigate("${CertQRoutes.DEPARTMENTS_BASE}/$instId") },
                    onManageDoctors = { navController.navigate(CertQRoutes.DOCTORS) },
                    onSelectThemeMode = viewModel::setThemeMode,
                    onToggleDynamicColor = viewModel::setDynamicColorEnabled,
                    contentPadding = innerPadding,
                )
            }

            composable("organization/institutes") {
                InstituteListScreen(
                    viewModel = orgViewModel,
                    onBack = { navController.popBackStack() },
                    onAddInstitute = { navController.navigate("organization/institute/edit") },
                    onOpenDetails = { instId -> navController.navigate("organization/institute/details/$instId") },
                    onEditInstitute = { instId -> navController.navigate("organization/institute/edit?instituteId=$instId") },
                )
            }

            composable(
                route = "organization/institute/edit?instituteId={instituteId}",
                arguments = listOf(navArgument("instituteId") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val rawId = entry.arguments?.getLong("instituteId") ?: -1L
                AddEditInstituteScreen(
                    instituteId = rawId.takeIf { it > 0L },
                    viewModel = orgViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = "organization/institute/details/{instituteId}",
                arguments = listOf(navArgument("instituteId") { type = NavType.LongType }),
            ) { entry ->
                val instId = entry.arguments?.getLong("instituteId") ?: return@composable
                InstituteDetailsScreen(
                    instituteId = instId,
                    viewModel = orgViewModel,
                    onBack = { navController.popBackStack() },
                    onEditInstitute = { id -> navController.navigate("organization/institute/edit?instituteId=$id") },
                    onManageDepartments = { id -> navController.navigate("organization/departments/$id") },
                    onAddDepartment = { id -> navController.navigate("organization/department/edit/$id") },
                    onAssignDoctor = { id -> navController.navigate("doctors/associate?instituteId=$id") },
                    onOpenDoctor = { docId -> navController.navigate("doctors/details/$docId") },
                )
            }

            composable("doctors/list") {
                DoctorListScreen(
                    viewModel = doctorViewModel,
                    onBack = { navController.popBackStack() },
                    onAddDoctor = { navController.navigate("doctors/edit") },
                    onOpenDetails = { docId -> navController.navigate("doctors/details/$docId") },
                    onEditDoctor = { docId -> navController.navigate("doctors/edit?doctorId=$docId") },
                )
            }

            composable(
                route = "doctors/edit?doctorId={doctorId}",
                arguments = listOf(navArgument("doctorId") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val rawId = entry.arguments?.getLong("doctorId") ?: -1L
                AddEditDoctorScreen(
                    doctorId = rawId.takeIf { it > 0L },
                    viewModel = doctorViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = "doctors/details/{doctorId}",
                arguments = listOf(navArgument("doctorId") { type = NavType.LongType }),
            ) { entry ->
                val docId = entry.arguments?.getLong("doctorId") ?: return@composable
                DoctorDetailsScreen(
                    doctorId = docId,
                    viewModel = doctorViewModel,
                    onBack = { navController.popBackStack() },
                    onEditDoctor = { id -> navController.navigate("doctors/edit?doctorId=$id") },
                    onAddAssociation = { id -> navController.navigate("doctors/associate?doctorId=$id") },
                    issuedCertificates = issuedHistory,
                    onOpenCertificate = { certId -> navController.navigate("certificates/detail/$certId") },
                )
            }

            composable(
                route = "doctors/associate?doctorId={doctorId}&instituteId={instituteId}",
                arguments = listOf(
                    navArgument("doctorId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("instituteId") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { entry ->
                val docId = (entry.arguments?.getLong("doctorId") ?: -1L).takeIf { it > 0L }
                val instId = (entry.arguments?.getLong("instituteId") ?: -1L).takeIf { it > 0L }
                DoctorAssociationScreen(
                    fixedDoctorId = docId,
                    fixedInstituteId = instId,
                    viewModel = doctorViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = "organization/departments/{instituteId}",
                arguments = listOf(navArgument("instituteId") { type = NavType.LongType }),
            ) { entry ->
                val instId = entry.arguments?.getLong("instituteId") ?: return@composable
                DepartmentListScreen(
                    instituteId = instId,
                    viewModel = orgViewModel,
                    onBack = { navController.popBackStack() },
                    onAddDepartment = { navController.navigate("organization/department/edit/$instId") },
                    onEditDepartment = { deptId -> navController.navigate("organization/department/edit/$instId?departmentId=$deptId") },
                )
            }

            composable(
                route = "organization/department/edit/{instituteId}?departmentId={departmentId}",
                arguments = listOf(
                    navArgument("instituteId") { type = NavType.LongType },
                    navArgument("departmentId") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { entry ->
                val instId = entry.arguments?.getLong("instituteId") ?: return@composable
                val rawDeptId = entry.arguments?.getLong("departmentId") ?: -1L
                AddEditDepartmentScreen(
                    instituteId = instId,
                    departmentId = rawDeptId.takeIf { it > 0L },
                    viewModel = orgViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = "patients/edit?patientId={patientId}",
                arguments = listOf(navArgument("patientId") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val rawId = entry.arguments?.getLong("patientId") ?: -1L
                AddEditPatientScreen(
                    patientId = rawId.takeIf { it > 0L },
                    viewModel = patientViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenExistingPatient = { existingId ->
                        navController.navigate("patients/details/$existingId") {
                            popUpTo("patients/edit?patientId={patientId}") { inclusive = true }
                        }
                    },
                )
            }

            composable(
                route = "patients/details/{patientId}",
                arguments = listOf(navArgument("patientId") { type = NavType.LongType }),
            ) { entry ->
                val patientId = entry.arguments?.getLong("patientId") ?: return@composable
                PatientDetailsScreen(
                    patientId = patientId,
                    viewModel = patientViewModel,
                    onBack = { navController.popBackStack() },
                    onEditPatient = { id -> navController.navigate("patients/edit?patientId=$id") },
                    onViewHistory = { id -> navController.navigate("patients/history/$id") },
                )
            }

            composable(
                route = "patients/history/{patientId}",
                arguments = listOf(navArgument("patientId") { type = NavType.LongType }),
            ) { entry ->
                val patientId = entry.arguments?.getLong("patientId") ?: return@composable
                PatientHistoryScreen(
                    patientId = patientId,
                    viewModel = patientViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCertificateDetail = { certId -> navController.navigate("certificates/detail/$certId") },
                    onOpenDraft = { draftId -> navController.navigate("certificates/draft/$draftId") },
                )
            }

            composable("certificates/drafts") {
                CertificateDraftListScreen(
                    viewModel = certificateDraftViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenDraft = { draftId -> navController.navigate("certificates/draft/$draftId") },
                )
            }

            composable(
                route = "certificates/draft/{draftId}",
                arguments = listOf(navArgument("draftId") { type = NavType.LongType }),
            ) { entry ->
                val draftId = entry.arguments?.getLong("draftId") ?: return@composable
                CertificateDraftFormScreen(
                    draftId = draftId,
                    viewModel = certificateDraftViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenReview = { id -> navController.navigate("certificates/review/$id") },
                )
            }

            composable(
                route = "certificates/review/{draftId}",
                arguments = listOf(navArgument("draftId") { type = NavType.LongType }),
            ) { entry ->
                val draftId = entry.arguments?.getLong("draftId") ?: return@composable
                CertificateDraftReviewScreen(
                    draftId = draftId,
                    viewModel = certificateDraftViewModel,
                    onBack = { navController.popBackStack() },
                    onEditDraft = { id ->
                        navController.navigate("certificates/draft/$id") {
                            popUpTo("certificates/draft/$id") { inclusive = true }
                        }
                    },
                    onOpenDraftList = {
                        navController.navigate("certificates/drafts") {
                            popUpTo(CertQRoutes.NEW_CERTIFICATE) { inclusive = false }
                        }
                    },
                    onIssued = { issuedId ->
                        navController.navigate("certificates/detail/$issuedId") {
                            popUpTo(CertQRoutes.NEW_CERTIFICATE) { inclusive = false }
                        }
                    },
                )
            }

            composable(
                route = "certificates/detail/{certificateId}",
                arguments = listOf(navArgument("certificateId") { type = NavType.LongType }),
            ) { entry ->
                val certId = entry.arguments?.getLong("certificateId") ?: return@composable
                CertificateDetailScreen(
                    certificateId = certId,
                    viewModel = certificateHistoryViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCertificate = { linkedId -> navController.navigate("certificates/detail/$linkedId") },
                    onOpenReplacementDraft = { draftId -> navController.navigate("certificates/draft/$draftId") },
                    onOpenHistory = {
                        navController.navigate(CertQRoutes.HISTORY) {
                            popUpTo(CertQRoutes.HISTORY) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }
        }

            if (showGlobalQLauncher) {
                GlobalNavigationOverlay(
                    visible = isGlobalNavExpanded,
                    currentRoute = currentRoute,
                    onDismiss = { isGlobalNavExpanded = false },
                    onSelectDestination = { destination ->
                        isGlobalNavExpanded = false
                        val targetRoute = when (destination) {
                            GlobalNavDestination.DEPARTMENT -> {
                                val inst = (activeInstituteState as? ActiveInstituteState.Active)?.institute
                                if (inst != null) "${CertQRoutes.DEPARTMENTS_BASE}/${inst.id}" else CertQRoutes.INSTITUTES
                            }
                            else -> destination.route
                        }
                        if (currentRoute != targetRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
                FloatingQLauncher(
                    expanded = isGlobalNavExpanded,
                    visible = true,
                    onToggle = { isGlobalNavExpanded = !isGlobalNavExpanded },
                )
            }
        }
    }
    }
}
