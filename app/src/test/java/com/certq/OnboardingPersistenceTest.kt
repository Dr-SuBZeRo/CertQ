package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SetupRepositoryImpl
import com.certq.core.domain.model.OnboardingStep
import com.certq.navigation.resolveResumeSetupRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingPersistenceTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var doctorRepo: DoctorRepository
    private lateinit var repo: SetupRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        runBlocking { prefs.clearAllForTesting() }
        orgRepo = OrganizationRepository(
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            prefsDataStore = prefs,
        )
        doctorRepo = DoctorRepository(
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            prefsDataStore = prefs,
        )
        repo = SetupRepositoryImpl(
            prefsDataStore = prefs,
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
            organizationRepository = orgRepo,
            doctorRepository = doctorRepo,
            db = db,
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `onboarding step sequence is seven-step with merged doctor and association`() {
        val ordered = OnboardingStep.entries.sortedBy { it.order }
        assertEquals(
            listOf(
                OnboardingStep.WELCOME,
                OnboardingStep.INSTITUTE_PROFILE,
                OnboardingStep.DOCTOR_PROFILE,
                OnboardingStep.SIGNATURE_CONFIG,
                OnboardingStep.NUMBERING_CONFIG,
                OnboardingStep.SECURITY_PREFERENCES,
                OnboardingStep.REVIEW,
                OnboardingStep.COMPLETED,
            ),
            ordered,
        )
    }

    @Test
    fun `partial invalid doctor draft persists in Room and blocks issuance`() = runBlocking {
        repo.saveDoctorDraft(
            fullName = "Dr. Partial",
            qualification = "",
            specialization = "",
            medicalCouncil = "",
            registrationNumber = "",
            hprId = "",
            contact = "",
            recordAudit = false,
        )
        repo.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)

        val state = repo.setupState.first()
        assertNotNull(state.primaryDoctor)
        assertEquals("Dr. Partial", state.primaryDoctor?.fullName)
        assertFalse(state.isReadyToIssue)
        assertEquals(OnboardingStep.DOCTOR_PROFILE, state.prefs.currentStep)
    }

    @Test
    fun `explore before setup preserves resume step and keeps issuance blocked`() = runBlocking {
        repo.setCurrentStep(OnboardingStep.SIGNATURE_CONFIG)
        repo.exploreBeforeFinishingSetup()

        val state = repo.setupState.first()
        assertTrue(state.prefs.hasEnteredApp)
        assertFalse(state.prefs.onboardingCompleted)
        assertFalse(state.isReadyToIssue)
        assertEquals(OnboardingStep.SIGNATURE_CONFIG.route, resolveResumeSetupRoute(state))
    }

    @Test
    fun `new institute then doctor registration updates in place without duplicates`() = runBlocking {
        val instId1 = repo.saveInstituteDraft(
            name = "City Clinic",
            address = "12 MG Road, Bengaluru",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )
        // Re-saving during resumed onboarding updates the same institute instead of creating a duplicate
        val instId2 = repo.saveInstituteDraft(
            name = "City Clinic & Diagnostics",
            address = "12 MG Road, Bengaluru",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )
        assertEquals(instId1, instId2)
        assertEquals(1, db.instituteDao().observeActiveInstitutes().first().size)

        val docId = repo.saveDoctorDraft(
            fullName = "Dr. Asha Rao",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncilId = "karnataka_mc",
            medicalCouncil = "Karnataka Medical Council",
            registrationNumber = "KMC-44210",
            hprId = "",
            contact = "",
            recordAudit = true,
        )
        assertTrue(docId > 0L)

        // Not yet associated -> cannot complete onboarding or issue certificates
        val preAssocState = repo.setupState.first()
        assertFalse(preAssocState.hasActiveAssociation)
        assertFalse(preAssocState.isReadyToIssue)
        assertTrue(repo.completeOnboarding().isFailure)
        assertFalse(repo.setupState.first().prefs.onboardingCompleted)
    }

    @Test
    fun `selecting existing institute and associating doctor with optional department succeeds`() = runBlocking {
        val existingInstId = db.instituteDao().upsert(
            InstituteEntity(
                name = "Metro Hospital",
                address = "45 Park Street, Kolkata, West Bengal 700016, India",
                streetAddressLine1 = "45 Park Street",
                city = "Kolkata",
                stateOrProvince = "West Bengal",
                postalCode = "700016",
                country = "India",
                contactNumber = "9123456780",
            ),
        )
        assertTrue(repo.selectInstituteForOnboarding(existingInstId).isSuccess)

        repo.saveDoctorDraft(
            fullName = "Dr. Sen",
            qualification = "MBBS",
            specialization = "",
            medicalCouncilId = "west_bengal_mc",
            medicalCouncil = "West Bengal Medical Council",
            registrationNumber = "WBMC-9910",
            hprId = "",
            contact = "",
            recordAudit = true,
        )

        // Create department during association step without losing doctor draft
        val deptOutcome = repo.createDepartmentForOnboarding(existingInstId, "General Medicine")
        assertTrue(deptOutcome is SaveDepartmentOutcome.Saved)
        val deptId = (deptOutcome as SaveDepartmentOutcome.Saved).departmentId

        val assocResult = repo.associateDoctorWithSelectedInstitute(deptId)
        assertTrue(assocResult.isSuccess)
        repo.saveNumberingStep(prefix = "MH", includeYear = true, resetAnnually = true)

        val state = repo.setupState.first()
        assertEquals(existingInstId, state.primaryInstitute?.id)
        assertEquals("Dr. Sen", state.primaryDoctor?.fullName)
        assertEquals(deptId, state.associatedDepartment?.id)
        assertTrue(state.hasActiveAssociation)
        assertTrue(state.isReadyToIssue)

        assertTrue(repo.completeOnboarding().isSuccess)
        assertTrue(repo.setupState.first().prefs.onboardingCompleted)
    }

    @Test
    fun `cross-institute department assignment is rejected and does not complete onboarding`() = runBlocking {
        val instA = repo.saveInstituteDraft(
            name = "Institute A",
            address = "Address A",
            contact = "9000000001",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )
        val instB = db.instituteDao().upsert(
            InstituteEntity(
                name = "Institute B",
                address = "Address B",
                contactNumber = "9000000002",
            ),
        )
        val deptInB = (orgRepo.saveDepartment(instB, null, "Cardiology") as SaveDepartmentOutcome.Saved).departmentId

        repo.saveDoctorDraft(
            fullName = "Dr. Vikram",
            qualification = "MBBS",
            specialization = "",
            medicalCouncil = "Delhi Medical Council",
            registrationNumber = "DMC-1234",
            hprId = "",
            contact = "",
            recordAudit = true,
        )

        val failedAssoc = repo.associateDoctorWithSelectedInstitute(deptInB)
        assertTrue(failedAssoc.isFailure)
        assertFalse(repo.setupState.first().hasActiveAssociation)
        assertTrue(repo.completeOnboarding().isFailure)
        assertFalse(repo.setupState.first().prefs.onboardingCompleted)
        assertEquals(instA, repo.setupState.first().primaryInstitute?.id)
    }

    @Test
    fun `onboarding resume after process recreation restores step and drafts`() = runBlocking {
        repo.saveInstituteDraft(
            name = "Sunrise Clinic",
            address = "10 Residency Road",
            contact = "9988776655",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )
        repo.saveDoctorDraft(
            fullName = "Dr. Meera",
            qualification = "MBBS, DGO",
            specialization = "",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-7788",
            hprId = "",
            contact = "",
            recordAudit = true,
        )
        repo.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)

        // Recreate repository/preferences wrapper against the same DataStore & Room DB
        val recreatedRepo = SetupRepositoryImpl(
            prefsDataStore = OnboardingPreferencesDataStore(context),
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
            organizationRepository = orgRepo,
            doctorRepository = doctorRepo,
            db = db,
        )
        val state = recreatedRepo.setupState.first()
        assertEquals(OnboardingStep.DOCTOR_PROFILE, state.prefs.currentStep)
        assertEquals(OnboardingStep.DOCTOR_PROFILE.route, resolveResumeSetupRoute(state))
        assertEquals("Sunrise Clinic", state.primaryInstitute?.name)
        assertEquals("Dr. Meera", state.primaryDoctor?.fullName)
    }

    @Test
    fun `existing institute without doctor association recovers safely without losing certificate history`() = runBlocking {
        val instId = repo.saveInstituteDraft(
            name = "Legacy Clinic",
            address = "Old Town",
            contact = "9111122233",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )
        val docId = repo.saveDoctorDraft(
            fullName = "Dr. Legacy",
            qualification = "MBBS",
            specialization = "",
            medicalCouncil = "Maharashtra Medical Council",
            registrationNumber = "MMC-5555",
            hprId = "",
            contact = "",
            recordAudit = true,
        )
        val patientId = db.patientDao().upsert(
            PatientEntity(
                title = "Mr.",
                fullName = "Test Patient",
                dobOrAge = "30",
                primaryContact = "9000011111",
                identificationMark1 = "Mole on cheek",
                identificationMark2 = "Scar on wrist",
            ),
        )
        val certId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-2026-0001",
                certificateType = "GENERAL_MEDICAL",
                doctorId = docId,
                instituteId = instId,
                patientId = patientId,
                doctorSnapshotJson = """{"fullName":"Dr. Legacy","qualification":"MBBS","reg":"MMC-5555"}""",
                instituteSnapshotJson = """{"name":"Legacy Clinic","address":"Old Town"}""",
                patientSnapshotJson = """{"fullName":"Test Patient"}""",
                status = "ISSUED",
            ),
        )
        // Simulate legacy/partial state: user entered app or completed setup, but association is missing
        prefs.setHasEnteredApp(true)
        prefs.setCurrentStep(OnboardingStep.COMPLETED)

        val stateBeforeRecovery = repo.setupState.first()
        assertFalse(stateBeforeRecovery.hasActiveAssociation)
        assertFalse(stateBeforeRecovery.isReadyToIssue)
        assertEquals(OnboardingStep.DOCTOR_PROFILE.route, resolveResumeSetupRoute(stateBeforeRecovery))

        // Recover by associating without altering existing records or certificate snapshots
        assertTrue(repo.associateDoctorWithSelectedInstitute(null).isSuccess)
        repo.saveNumberingStep(prefix = "CERTQ", includeYear = true, resetAnnually = true)
        val stateAfter = repo.setupState.first()
        assertTrue(stateAfter.hasActiveAssociation)
        assertTrue(stateAfter.isReadyToIssue)
        assertNull(stateAfter.associatedDepartment)
        assertEquals(instId, stateAfter.primaryInstitute?.id)
        assertEquals(docId, stateAfter.primaryDoctor?.id)
        val preservedCert = db.certificateDao().observeAll().first().first { it.id == certId }
        assertEquals("CERTQ-2026-0001", preservedCert.certificateNumber)
    }

    @Test
    fun `merged doctor and association save supports null department, department reuse, and missing institute failure`() = runBlocking {
        // Fails cleanly when no institute is persisted
        val failRes = repo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. No Inst",
            qualification = "MBBS",
            specialization = "",
            medicalCouncilId = null,
            medicalCouncil = "Delhi Medical Council",
            registrationNumber = "DMC-001",
            registrationDate = "",
            hprId = "",
            contact = "",
            email = "",
            instituteId = null,
            departmentName = "General Medicine",
        )
        assertTrue(failRes.isFailure)
        assertNull(db.doctorDao().getPrimaryDoctor())

        // Save institute first
        val instId = repo.saveInstituteDraft(
            name = "Apex Clinic",
            streetAddressLine1 = "10 MG Road",
            city = "Bengaluru",
            stateOrProvince = "Karnataka",
            postalCode = "560001",
            country = "India",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            recordAudit = true,
        )

        // Blank department -> valid null-department association, zero department rows created
        val res1 = repo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Priya",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncilId = "smc_karnataka",
            medicalCouncil = "Karnataka Medical Council",
            registrationNumber = "KMC-1001",
            registrationDate = "2020-05-01",
            hprId = "",
            contact = "",
            email = "",
            instituteId = instId,
            departmentName = "",
        )
        assertTrue(res1.isSuccess)
        val state1 = repo.setupState.first()
        assertTrue(state1.hasActiveAssociation)
        assertNull(state1.associatedDepartment)
        assertTrue(state1.selectedInstituteDepartments.isEmpty())

        // Re-submit with department name -> creates department and reuses on normalized duplicate
        val res2 = repo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Priya",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncilId = "smc_karnataka",
            medicalCouncil = "Karnataka Medical Council",
            registrationNumber = "KMC-1001",
            registrationDate = "2020-05-01",
            hprId = "",
            contact = "",
            email = "",
            instituteId = instId,
            departmentName = "  General   Medicine ",
        )
        assertTrue(res2.isSuccess)
        val res3 = repo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Priya",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncilId = "smc_karnataka",
            medicalCouncil = "Karnataka Medical Council",
            registrationNumber = "KMC-1001",
            registrationDate = "2020-05-01",
            hprId = "",
            contact = "",
            email = "",
            instituteId = instId,
            departmentName = "general medicine",
        )
        assertTrue(res3.isSuccess)
        val state3 = repo.setupState.first()
        assertEquals(1, state3.selectedInstituteDepartments.size)
        assertEquals("General Medicine", state3.associatedDepartment?.name)
    }

    @Test
    fun `legacy onboarding route maps association to merged doctor step`() {
        assertEquals(OnboardingStep.DOCTOR_PROFILE, OnboardingStep.fromRoute("onboarding/association"))
    }
}
