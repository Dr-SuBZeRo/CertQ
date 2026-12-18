package com.certq.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQProgressIndicator
import com.certq.core.designsystem.component.FloatingIslandNavBar
import com.certq.core.designsystem.component.TopLevelDestination
import com.certq.core.domain.model.OnboardingStep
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
import com.certq.feature.onboarding.DoctorAssociationSetupScreen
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
            state.primaryInstitute != null && state.primaryDoctor != null && !state.hasActiveAssociation ->
                OnboardingStep.DOCTOR_ASSOCIATION.route
            state.primaryInstitute != null && state.primaryDoctor == null ->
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
        TopLevelDestination.HOME.route
    } else {
        state.prefs.currentStep.route
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }

    val navigateToResumeSetup: () -> Unit = {
        navController.navigate(resolveResumeSetupRoute(state))
    }

    Scaffold(
        bottomBar = {
            if (currentTopLevel != null) {
                FloatingIslandNavBar(
                    currentDestination = currentTopLevel,
                    onNavigate = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
        ) {
            composable(OnboardingStep.WELCOME.route) {
                WelcomeScreen(
                    onGetStarted = {
                        viewModel.setCurrentStep(OnboardingStep.INSTITUTE_PROFILE)
                        navController.navigate(OnboardingStep.INSTITUTE_PROFILE.route)
                    },
                    onExploreFirst = {
                        viewModel.exploreAppFirst {
                            navController.navigate(TopLevelDestination.HOME.route) {
                                popUpTo(OnboardingStep.WELCOME.route) { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable(OnboardingStep.INSTITUTE_PROFILE.route) {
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

            composable(OnboardingStep.DOCTOR_PROFILE.route) {
                DoctorProfileSetupScreen(
                    doctor = state.primaryDoctor,
                    instituteName = state.primaryInstitute?.name,
                    errors = doctorErrors,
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
                    onSaveAndContinue = { fullName, qualification, specialization, councilId, council, regNo, regDate, hprId, contact, email ->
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
                        ) {
                            navController.navigate(OnboardingStep.DOCTOR_ASSOCIATION.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.DOCTOR_ASSOCIATION.route) {
                DoctorAssociationSetupScreen(
                    institute = state.primaryInstitute,
                    doctor = state.primaryDoctor,
                    departments = state.selectedInstituteDepartments,
                    currentDepartmentId = state.activeAssociation?.departmentId,
                    associationError = associationError,
                    onClearError = { viewModel.clearAssociationError() },
                    onCreateDepartment = { instId, deptName, onCreated ->
                        viewModel.createDepartmentForAssociation(instId, deptName, onCreated)
                    },
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.DOCTOR_PROFILE.route)
                        }
                    },
                    onAssociateAndContinue = { departmentId ->
                        viewModel.associateDoctorAndContinue(departmentId) {
                            navController.navigate(OnboardingStep.SIGNATURE_CONFIG.route)
                        }
                    },
                )
            }

            composable(OnboardingStep.SIGNATURE_CONFIG.route) {
                SignatureConfigSetupScreen(
                    prefs = state.prefs,
                    onBack = {
                        viewModel.setCurrentStep(OnboardingStep.DOCTOR_ASSOCIATION)
                        if (!navController.popBackStack()) {
                            navController.navigate(OnboardingStep.DOCTOR_ASSOCIATION.route)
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
                NumberingConfigSetupScreen(
                    numberingConfig = state.numberingConfig,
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
                SecurityPreferencesSetupScreen(
                    prefs = state.prefs,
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
                SetupReviewScreen(
                    state = state,
                    reviewError = reviewError,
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
                            navController.navigate(TopLevelDestination.HOME.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable(TopLevelDestination.HOME.route) {
                HomeScreen(
                    setupState = state,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    onResumeSetup = navigateToResumeSetup,
                    onManageInstitutes = { navController.navigate("organization/institutes") },
                    onManageDoctors = { navController.navigate("doctors/list") },
                    onOpenNewCertificate = {
                        navController.navigate(TopLevelDestination.NEW_CERTIFICATE.route) {
                            launchSingleTop = true
                        }
                    },
                    contentPadding = innerPadding,
                )
            }

            composable(TopLevelDestination.PATIENTS.route) {
                PatientListScreen(
                    viewModel = patientViewModel,
                    onAddPatient = { navController.navigate("patients/edit") },
                    onOpenDetails = { patientId -> navController.navigate("patients/details/$patientId") },
                    contentPadding = innerPadding,
                )
            }

            composable(TopLevelDestination.NEW_CERTIFICATE.route) {
                NewCertificateWorkflowScreen(
                    viewModel = certificateDraftViewModel,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    onManageInstitutes = { navController.navigate("organization/institutes") },
                    onManageDoctors = { navController.navigate("doctors/list") },
                    onRegisterNewPatient = { navController.navigate("patients/edit") },
                    onOpenDraftForm = { draftId -> navController.navigate("certificates/draft/$draftId") },
                    onOpenDraftList = { navController.navigate("certificates/drafts") },
                    contentPadding = innerPadding,
                )
            }

            composable(TopLevelDestination.HISTORY.route) {
                CertificateHistoryScreen(
                    viewModel = certificateHistoryViewModel,
                    onOpenDetail = { certId -> navController.navigate("certificates/detail/$certId") },
                    onOpenSavedDrafts = { navController.navigate("certificates/drafts") },
                    contentPadding = innerPadding,
                )
            }

            composable(TopLevelDestination.MORE.route) {
                MoreScreen(
                    setupState = state,
                    activeInstituteState = activeInstituteState,
                    activeDoctorState = activeDoctorState,
                    onResumeSetup = navigateToResumeSetup,
                    onManageInstitutes = { navController.navigate("organization/institutes") },
                    onManageDepartments = { instId -> navController.navigate("organization/departments/$instId") },
                    onManageDoctors = { navController.navigate("doctors/list") },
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
                            popUpTo(TopLevelDestination.NEW_CERTIFICATE.route) { inclusive = false }
                        }
                    },
                    onIssued = { issuedId ->
                        navController.navigate("certificates/detail/$issuedId") {
                            popUpTo(TopLevelDestination.NEW_CERTIFICATE.route) { inclusive = false }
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
                )
            }
        }
    }
}
