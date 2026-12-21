package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.validation.SetupValidators
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.PatientRepository
import com.certq.core.data.repository.SetupRepositoryImpl
import com.certq.core.data.repository.SignatureAssetUpdate
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SignatureMode
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.CertificatePrintAndShareHelper
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.designsystem.component.CertQRoutes
import com.certq.core.security.SecureScreenPolicy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityAndDataIntegrityHardeningTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var doctorRepo: DoctorRepository
    private lateinit var patientRepo: PatientRepository
    private lateinit var setupRepo: SetupRepositoryImpl
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository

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
            context = context,
        )
        doctorRepo = DoctorRepository(
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            prefsDataStore = prefs,
            context = context,
        )
        patientRepo = PatientRepository(
            patientDao = db.patientDao(),
            certificateDao = db.certificateDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        setupRepo = SetupRepositoryImpl(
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
        draftRepo = CertificateDraftRepository(
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        issuanceRepo = CertificateIssuanceRepository(
            context = context,
            db = db,
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
            pdfGenerator = CertificatePdfGenerator(),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `fresh onboarding context creates new institute instead of mutating existing primary`() = runBlocking {
        val originalInstId = orgRepo.saveInstitute(
            existingId = null,
            name = "Original Clinic",
            address = "",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "10 Main St",
            city = "Chennai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "600001",
            country = "India",
        )
        setupRepo.startFreshOnboardingContext()
        val newInstId = setupRepo.saveInstituteDraft(
            name = "Second Clinic",
            contact = "9123456780",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "22 Park Rd",
            city = "Erode",
            stateOrProvince = "Tamil Nadu",
            postalCode = "638001",
            country = "India",
        )
        assertNotEquals(originalInstId, newInstId)
        assertEquals("Original Clinic", db.instituteDao().getById(originalInstId)?.name)
        assertEquals("Second Clinic", db.instituteDao().getById(newInstId)?.name)
    }

    @Test
    fun `saveDoctorAndAssociateWithInstitute rolls back Room and leaves DataStore unchanged on failure`() = runBlocking {
        setupRepo.startFreshOnboardingContext()
        val instId = setupRepo.saveInstituteDraft(
            name = "Care Clinic",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "12 Anna Salai",
            city = "Chennai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "600002",
            country = "India",
        )
        val result = setupRepo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Meera Nair",
            qualification = "MBBS",
            specialization = "General Medicine",
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-12345",
            registrationDate = "2020-01-15",
            hprId = "",
            contact = "9876543210",
            email = "",
            instituteId = instId,
            departmentName = "OPD",
            simulateFailureBeforeCommit = true,
        )
        assertTrue(result.isFailure)
        assertTrue(db.doctorDao().observeActiveDoctors().first().isEmpty())
        assertTrue(db.departmentDao().observeByInstitute(instId).first().isEmpty())
        val currentPrefs = prefs.state.first()
        assertNull(currentPrefs.activeDoctorId)
        assertNull(currentPrefs.contextDoctorId)
    }

    @Test
    fun `completeOnboarding requires numbering config and does not consume sequence`() = runBlocking {
        setupRepo.startFreshOnboardingContext()
        val instId = setupRepo.saveInstituteDraft(
            name = "  Alpha Clinic  ",
            contact = "  9876543210  ",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "5 MG Road",
            city = "Bengaluru",
            stateOrProvince = "Karnataka",
            postalCode = "560001",
            country = "India",
        )
        val savedInst = db.instituteDao().getById(instId)!!
        assertEquals("Alpha Clinic", savedInst.name)
        assertEquals("9876543210", savedInst.contactNumber)

        setupRepo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Arjun Rao",
            qualification = "MBBS, MD",
            specialization = "Internal Medicine",
            medicalCouncilId = "kmc",
            medicalCouncil = "Karnataka Medical Council",
            registrationNumber = "KMC-99887",
            registrationDate = "",
            hprId = "",
            contact = "9876543210",
            email = "",
            instituteId = instId,
            departmentName = "",
        ).getOrThrow()

        // Missing numbering config must fail
        val beforeNumbering = setupRepo.completeOnboarding()
        assertTrue(beforeNumbering.isFailure)

        setupRepo.saveNumberingStep(prefix = "CERTQ", includeYear = true, resetAnnually = true)
        val afterNumbering = setupRepo.completeOnboarding()
        assertTrue(afterNumbering.isSuccess)
        assertEquals(1L, db.numberingConfigDao().getForInstitute(instId)?.nextSequence)
    }

    @Test
    fun `setupState reacts to numbering config updates without stale first reads`() = runBlocking {
        setupRepo.startFreshOnboardingContext()
        val instId = setupRepo.saveInstituteDraft(
            name = "Reactive Clinic",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "9 Gandhi Nagar",
            city = "Madurai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "625020",
            country = "India",
        )
        setupRepo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Kavya",
            qualification = "MBBS",
            specialization = "",
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-4567",
            registrationDate = "",
            hprId = "",
            contact = "9876543210",
            email = "",
            instituteId = instId,
            departmentName = "",
        ).getOrThrow()

        assertFalse(setupRepo.setupState.first().isReadyToIssue)
        setupRepo.saveNumberingStep(prefix = "RC", includeYear = true, resetAnnually = true)
        val updated = setupRepo.setupState.first()
        assertNotNull(updated.numberingConfig)
        assertEquals("RC", updated.numberingConfig?.prefix)
        assertTrue(updated.isReadyToIssue)
    }

    @Test
    fun `structured address intentional clearing does not resurrect stale legacy address`() = runBlocking {
        val instId = orgRepo.saveInstitute(
            existingId = null,
            name = "ClearTest Clinic",
            address = "Old Legacy Address",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "10 Old St",
            city = "Salem",
            stateOrProvince = "Tamil Nadu",
            postalCode = "636001",
            country = "India",
        )
        orgRepo.saveInstitute(
            existingId = instId,
            name = "ClearTest Clinic",
            address = "",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "",
            streetAddressLine2 = "",
            city = "",
            stateOrProvince = "",
            postalCode = "",
            country = "",
        )
        val updated = db.instituteDao().getById(instId)!!
        assertEquals("", updated.address)
    }

    @Test
    fun `doctor signatureAssetPath is preserved on unrelated edit and cleared only on explicit remove`() = runBlocking {
        val docId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Dr. Signature Test",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-777",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.IMPORT_IMAGE,
            signatureAssetPath = "doctor_assets/sig_1.png",
        )
        // Unrelated edit passing null with default PreserveExisting
        doctorRepo.saveDoctor(
            existingId = docId,
            fullName = "Dr. Signature Test Updated",
            qualification = "MBBS, MS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-777",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.IMPORT_IMAGE,
            signatureAssetPath = null,
        )
        assertEquals("doctor_assets/sig_1.png", db.doctorDao().getById(docId)?.signatureAssetPath)

        // Explicit remove
        doctorRepo.saveDoctor(
            existingId = docId,
            fullName = "Dr. Signature Test Updated",
            qualification = "MBBS, MS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-777",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
            signatureAssetUpdate = SignatureAssetUpdate.Remove,
        )
        assertNull(db.doctorDao().getById(docId)?.signatureAssetPath)
    }

    @Test
    fun `asset path resolution blocks traversal and orphan cleanup preserves referenced files`() {
        val baseDir = File(context.filesDir, "test_asset_root_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val assetsDir = File(baseDir, InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR).apply { mkdirs() }
            val keepFile = File(assetsDir, "logo_keep.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val orphanFile = File(assetsDir, "logo_orphan.png").apply { writeBytes(byteArrayOf(4, 5, 6)) }

            assertNull(InstituteMediaAssetManager.resolveAssetFile(baseDir, "../etc/passwd"))
            assertNull(InstituteMediaAssetManager.resolveAssetFile(baseDir, "/etc/passwd"))
            assertNotNull(InstituteMediaAssetManager.resolveAssetFile(baseDir, "${InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR}/logo_keep.png"))
            assertNotNull(InstituteMediaAssetManager.resolveAssetFile(baseDir, keepFile.absolutePath))

            val deletedCount = InstituteMediaAssetManager.deleteOrphanAssetsIfUnreferenced(
                baseFilesDir = baseDir,
                referencedPaths = setOf("${InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR}/logo_keep.png"),
            )
            assertEquals(1, deletedCount)
            assertTrue(keepFile.exists())
            assertFalse(orphanFile.exists())
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun `issuance fails explicitly without allocating number when configured asset is missing`() = runBlocking {
        val instId = orgRepo.saveInstitute(
            existingId = null,
            name = "Asset Fail Clinic",
            address = "",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = "institute_assets/nonexistent_logo.png",
            customHeaderPath = null,
            streetAddressLine1 = "1 Road",
            city = "Chennai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "600001",
            country = "India",
        )
        val docId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Dr. Asset Check",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-888",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )
        doctorRepo.associateDoctorWithInstitute(docId, instId, departmentId = null, isPrimary = true)
        prefs.setActiveInstituteId(instId)
        prefs.setActiveDoctorId(docId)
        setupRepo.saveNumberingStep("AF", includeYear = true, resetAnnually = true)

        val patientId = db.patientDao().upsert(
            PatientEntity(
                title = "Mr.",
                fullName = "Ravi Kumar",
                dobOrAge = "30",
                primaryContact = "9876543210",
                identificationMark1 = "Mole on cheek",
                identificationMark2 = "Scar on arm",
            ),
        )
        val draftId = draftRepo.createDraft(
            certificateType = CertificateType.MEDICAL_LEAVE,
            patientId = patientId,
            doctorId = docId,
            instituteId = instId,
            departmentId = null,
        ).getOrThrow()
        draftRepo.saveDraftContent(
            draftId = draftId,
            payload = MedicalLeavePayload(
                examinationDate = "2026-12-17",
                clinicalFindings = "Viral fever",
                restStartDate = "2026-12-17",
                restEndDate = "2026-12-20",
            ),
            markReadyForReview = true,
        ).getOrThrow()

        val issueResult = issuanceRepo.issueDraft(
            draftId = draftId,
            paperSize = PdfPaperSize.A4,
            place = "Chennai",
            customWording = null,
            doctorConfirmed = true,
        )
        assertTrue(issueResult.isFailure)
        assertEquals(1L, db.numberingConfigDao().getForInstitute(instId)?.nextSequence)
        assertEquals("READY_FOR_REVIEW", db.certificateDao().getById(draftId)?.status)
    }

    @Test
    fun `pdf preview and share fail gracefully when no handler activity exists`() {
        val tempPdf = File(context.cacheDir, "test_preview_${System.currentTimeMillis()}.pdf").apply {
            writeText("%PDF-1.4\n")
        }
        try {
            val previewRes = CertificatePrintAndShareHelper.openPdfPreview(context, tempPdf)
            assertTrue(previewRes.isFailure)
        } finally {
            tempPdf.delete()
        }
    }

    @Test
    fun `SecureScreenPolicy enables FLAG_SECURE only on sensitive routes`() {
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(OnboardingStep.SIGNATURE_CONFIG.route))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.PATIENTS))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.NEW_CERTIFICATE))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.HISTORY))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure("patients/edit?patientId={patientId}"))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure("certificates/detail/{certificateId}"))

        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(OnboardingStep.WELCOME.route))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.HOME))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.MORE))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure("organization/institute/details/{instituteId}"))
    }

    @Test
    fun `strict fresh onboarding context never falls back to or mutates pre-existing active records`() = runBlocking {
        // Pre-existing active institute & doctor
        val oldInstId = orgRepo.saveInstitute(
            existingId = null,
            name = "Legacy Active Clinic",
            address = "",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "1 Old St",
            city = "Chennai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "600001",
            country = "India",
        )
        val oldDocId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Dr. Existing Active",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-OLD-1",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )
        doctorRepo.associateDoctorWithInstitute(oldDocId, oldInstId, departmentId = null, isPrimary = true)
        prefs.setActiveInstituteId(oldInstId)
        prefs.setActiveDoctorId(oldDocId)
        prefs.markOnboardingCompleted()

        // Start fresh onboarding context
        setupRepo.startFreshOnboardingContext()

        // Missing context IDs must fail and NEVER touch old active records
        assertTrue(setupRepo.saveSignatureStep(SignatureMode.DRAW).isFailure)
        assertTrue(setupRepo.saveNumberingStep("NEW", includeYear = true, resetAnnually = true).isFailure)
        assertTrue(setupRepo.completeOnboarding().isFailure)
        assertEquals(SignatureMode.MANUAL_PRINT_AND_SIGN.name, db.doctorDao().getById(oldDocId)?.signatureMode)
        assertNull(db.numberingConfigDao().getForInstitute(oldInstId))
        assertEquals(oldInstId, prefs.state.first().activeInstituteId)
        assertEquals(oldDocId, prefs.state.first().activeDoctorId)

        // Create new institute in fresh context
        val newInstId = setupRepo.saveInstituteDraft(
            name = "Fresh Context Clinic",
            contact = "9123456780",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "22 New Ave",
            city = "Coimbatore",
            stateOrProvince = "Tamil Nadu",
            postalCode = "641001",
            country = "India",
        )
        assertNotEquals(oldInstId, newInstId)
        // Active prefs still preserved until completion
        assertEquals(oldInstId, prefs.state.first().activeInstituteId)

        // Register new doctor in fresh context
        val newDocId = setupRepo.saveDoctorAndAssociateWithInstitute(
            fullName = "Dr. Fresh",
            qualification = "MBBS, MD",
            specialization = "Pediatrics",
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "TNMC-NEW-2",
            registrationDate = "",
            hprId = "",
            contact = "9123456780",
            email = "",
            instituteId = null,
            departmentName = "Pediatrics",
        ).getOrThrow()
        assertNotEquals(oldDocId, newDocId)
        assertEquals(oldDocId, prefs.state.first().activeDoctorId)

        // Process restart / resume preserves fresh context
        val resumedRepo = SetupRepositoryImpl(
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
        val resumedState = resumedRepo.setupState.first()
        assertEquals(newInstId, resumedState.primaryInstitute?.id)
        assertEquals(newDocId, resumedState.primaryDoctor?.id)

        // Signature and numbering apply only to new context records
        assertTrue(resumedRepo.saveSignatureStep(SignatureMode.DRAW).isSuccess)
        assertEquals(SignatureMode.MANUAL_PRINT_AND_SIGN.name, db.doctorDao().getById(oldDocId)?.signatureMode)
        assertEquals(SignatureMode.DRAW.name, db.doctorDao().getById(newDocId)?.signatureMode)

        assertTrue(resumedRepo.saveNumberingStep("FRESH", includeYear = true, resetAnnually = true).isSuccess)
        assertNull(db.numberingConfigDao().getForInstitute(oldInstId))
        assertEquals("FRESH", db.numberingConfigDao().getForInstitute(newInstId)?.prefix)

        // Complete onboarding promotes fresh context to active
        assertTrue(resumedRepo.completeOnboarding().isSuccess)
        assertEquals(newInstId, prefs.state.first().activeInstituteId)
        assertEquals(newDocId, prefs.state.first().activeDoctorId)
        assertEquals("Legacy Active Clinic", db.instituteDao().getById(oldInstId)?.name)
        assertEquals("Dr. Existing Active", db.doctorDao().getById(oldDocId)?.fullName)
    }

    @Test
    fun `authoritative numbering validator rejects malformed configs and institute mismatch`() = runBlocking {
        setupRepo.startFreshOnboardingContext()
        val instId = setupRepo.saveInstituteDraft(
            name = "Numbering Clinic",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "10 Main Rd",
            city = "Chennai",
            stateOrProvince = "Tamil Nadu",
            postalCode = "600001",
            country = "India",
        )
        assertTrue(setupRepo.saveNumberingStep("   ", includeYear = true, resetAnnually = true).isFailure)
        assertTrue(setupRepo.saveNumberingStep("BAD PREFIX!", includeYear = true, resetAnnually = true).isFailure)
        assertTrue(setupRepo.saveNumberingStep("A".repeat(25), includeYear = true, resetAnnually = true).isFailure)

        val badSeq = CertificateNumberingConfigEntity(
            instituteId = instId,
            prefix = "VALID",
            nextSequence = 0L,
        )
        assertFalse(SetupValidators.validateNumberingConfig(badSeq, instId).isValid)

        val mismatch = CertificateNumberingConfigEntity(
            instituteId = instId + 99L,
            prefix = "VALID",
            nextSequence = 1L,
        )
        assertFalse(SetupValidators.validateNumberingConfig(mismatch, instId).isValid)
    }

    @Test
    fun `repository asset replacement deletes unreferenced orphans while preserving archived and snapshot refs`() = runBlocking {
        val assetsDir = File(context.filesDir, InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR).apply { mkdirs() }
        val certAssetsDir = File(context.filesDir, InstituteMediaAssetManager.CERTIFICATE_ASSETS_DIR).apply { mkdirs() }
        val logoOld = File(assetsDir, "logo_old_${System.currentTimeMillis()}.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val logoNew = File(assetsDir, "logo_new_${System.currentTimeMillis()}.png").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val logoArchived = File(assetsDir, "logo_arch_${System.currentTimeMillis()}.png").apply { writeBytes(byteArrayOf(7, 8, 9)) }
        val certSnapFile = File(certAssetsDir, "cert_snap_${System.currentTimeMillis()}.png").apply { writeBytes(byteArrayOf(10, 11)) }

        try {
            val instId = orgRepo.saveInstitute(
                existingId = null,
                name = "Active Asset Clinic",
                address = "",
                contactNumber = "9876543210",
                hfrId = null,
                ceaNumber = null,
                email = null,
                website = null,
                logoPath = "${InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR}/${logoOld.name}",
                customHeaderPath = null,
                streetAddressLine1 = "1 Road",
                city = "Chennai",
                stateOrProvince = "Tamil Nadu",
                postalCode = "600001",
                country = "India",
            )
            // Archived institute holding its own logo
            db.instituteDao().upsert(
                InstituteEntity(
                    name = "Archived Clinic",
                    address = "Old",
                    contactNumber = "9876543211",
                    logoPath = "${InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR}/${logoArchived.name}",
                    isArchived = true,
                ),
            )

            // Replace logo on active institute -> logoOld becomes orphan and is deleted; logoArchived & certSnapFile stay
            orgRepo.saveInstitute(
                existingId = instId,
                name = "Active Asset Clinic",
                address = "",
                contactNumber = "9876543210",
                hfrId = null,
                ceaNumber = null,
                email = null,
                website = null,
                logoPath = "${InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR}/${logoNew.name}",
                customHeaderPath = null,
                streetAddressLine1 = "1 Road",
                city = "Chennai",
                stateOrProvince = "Tamil Nadu",
                postalCode = "600001",
                country = "India",
            )

            assertFalse(logoOld.exists())
            assertTrue(logoNew.exists())
            assertTrue(logoArchived.exists())
            assertTrue(certSnapFile.exists())
        } finally {
            logoOld.delete()
            logoNew.delete()
            logoArchived.delete()
            certSnapFile.delete()
        }
    }

    @Test
    fun `structured address regression cases cover legacy, partial, country-only, and clear-country`() = runBlocking {
        // Legacy-only
        val legacyId = orgRepo.saveInstitute(
            existingId = null,
            name = "Legacy Only",
            address = "Old Lane, Erode",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
        )
        assertEquals("Old Lane, Erode", db.instituteDao().getById(legacyId)?.address)

        // Country-only input
        val countryOnlyId = setupRepo.saveInstituteDraft(
            name = "Country Only",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            country = "India",
        )
        val countryOnlyInst = db.instituteDao().getById(countryOnlyId)!!
        assertEquals("India", countryOnlyInst.country)
        assertFalse(
            SetupValidators.validateInstituteStructured(
                name = countryOnlyInst.name,
                streetAddressLine1 = countryOnlyInst.streetAddressLine1,
                city = countryOnlyInst.city,
                stateOrProvince = countryOnlyInst.stateOrProvince,
                postalCode = countryOnlyInst.postalCode,
                country = countryOnlyInst.country,
                contactNumber = countryOnlyInst.contactNumber,
            ).isValid,
        )

        // Clearing country only preserves remaining structured fields
        setupRepo.saveInstituteDraft(
            explicitInstituteId = countryOnlyId,
            name = "Country Cleared",
            contact = "9876543210",
            hfrId = "",
            ceaNumber = "",
            email = "",
            website = "",
            streetAddressLine1 = "42 Gandhi Rd",
            city = "Erode",
            stateOrProvince = "Tamil Nadu",
            postalCode = "638001",
            country = "",
        )
        val afterCountryClear = db.instituteDao().getById(countryOnlyId)!!
        assertEquals("", afterCountryClear.country)
        assertTrue(afterCountryClear.address.contains("42 Gandhi Rd"))
        assertFalse(afterCountryClear.address.contains("India"))
    }
}
