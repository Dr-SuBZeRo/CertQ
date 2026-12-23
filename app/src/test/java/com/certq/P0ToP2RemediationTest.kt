package com.certq

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.PatientRepository
import com.certq.core.data.repository.SignatureAssetUpdate
import com.certq.core.designsystem.component.CertQRoutes
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.CertificateWordingValidation
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.CertificatePrintAndShareHelper
import com.certq.core.pdf.DoctorAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import com.certq.core.security.SecureScreenPolicy
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class P0ToP2RemediationTest {
    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var doctorRepo: DoctorRepository
    private lateinit var patientRepo: PatientRepository
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private lateinit var pdfGenerator: CertificatePdfGenerator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        orgRepo = OrganizationRepository(
            prefsDataStore = prefs,
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            context = context,
        )
        doctorRepo = DoctorRepository(
            prefsDataStore = prefs,
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            context = context,
        )
        patientRepo = PatientRepository(
            patientDao = db.patientDao(),
            certificateDao = db.certificateDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        draftRepo = CertificateDraftRepository(
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            departmentDao = db.departmentDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        pdfGenerator = CertificatePdfGenerator {
            object : PdfDocumentWriter {
                override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): Canvas = Canvas()
                override fun finishCurrentPage() = Unit
                override fun writeTo(outputStream: OutputStream) {
                    outputStream.write("%PDF-1.4\n%%EOF\n".toByteArray(Charsets.UTF_8))
                }
                override fun close() = Unit
            }
        }
        issuanceRepo = CertificateIssuanceRepository(
            context = context,
            db = db,
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            departmentDao = db.departmentDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
            pdfGenerator = pdfGenerator,
        )
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, InstituteMediaAssetManager.DOCTOR_ASSETS_DIR).deleteRecursively()
        File(context.filesDir, InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR).deleteRecursively()
        File(context.filesDir, "certificates").deleteRecursively()
        File(context.cacheDir, "shared_pdfs").deleteRecursively()
    }

    private fun createPngBytes(width: Int = 64, height: Int = 64): ByteArray {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.argb(180, 20, 100, 180))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }

    // --- P0-01 & P0-02: Doctor asset portability, traversal, and safe orphan cleanup ---

    @Test
    fun doctorAssets_useRelativePath_acceptLegacyInSandbox_rejectExternalAndTraversal() {
        val relPath = InstituteMediaAssetManager.importDoctorAssetFromBytes(
            context,
            createPngBytes(),
            DoctorAssetKind.PHOTOGRAPH,
        ).getOrThrow()

        assertTrue(relPath.startsWith("doctor_assets/"))
        assertFalse(File(relPath).isAbsolute)

        val resolved = InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, relPath)
        assertNotNull(resolved)
        assertTrue(resolved!!.exists())

        val legacyAbs = resolved.absolutePath
        assertNotNull(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, legacyAbs))
        assertEquals(relPath, InstituteMediaAssetManager.normalizeDoctorAssetPath(context.filesDir, legacyAbs))

        assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, "/etc/passwd"))
        assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, "../doctor_assets/x.png"))
        assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, "doctor_assets/../../secret.png"))
        assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, "institute_assets/logo.png"))
        assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(null, legacyAbs))
        assertNull(InstituteMediaAssetManager.normalizeDoctorAssetPath(context.filesDir, "/tmp/outside.png"))
    }

    @Test
    fun doctorAssets_orphanCleanupPreservesReferencedAndCertificateAssets() = runBlocking {
        val activePhoto = InstituteMediaAssetManager.importDoctorAssetFromBytes(
            context, createPngBytes(), DoctorAssetKind.PHOTOGRAPH,
        ).getOrThrow()
        val snapSig = InstituteMediaAssetManager.importDoctorAssetFromBytes(
            context, createPngBytes(), DoctorAssetKind.SIGNATURE,
        ).getOrThrow()
        val orphanSig = InstituteMediaAssetManager.importDoctorAssetFromBytes(
            context, createPngBytes(), DoctorAssetKind.SIGNATURE,
        ).getOrThrow()

        doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Aravind Kumar",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = activePhoto,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )

        val certPdf = File(context.filesDir, "certificates/cert_99.pdf").apply {
            parentFile?.mkdirs()
            writeText("pdf-bytes")
        }
        val refs = InstituteMediaAssetManager.collectReferencedAssetPaths(
            institutes = emptyList(),
            doctors = db.doctorDao().getAllDoctors(),
            certificates = listOf(
                CertificateEntity(
                    patientId = 1L,
                    instituteId = 1L,
                    doctorId = 1L,
                    certificateType = CertificateType.MEDICAL_LEAVE.name,
                    status = CertificateLifecycleStatus.ISSUED.name,
                    payloadJson = "{}",
                    configSnapshotJson = IssuanceConfigSnapshot(
                        allocatedNumber = "CERTQ-2026-00099",
                        prefix = "CERTQ",
                        includeYear = true,
                        resetAnnually = true,
                        paperSize = PdfPaperSize.A4.name,
                        signatureAssetSnapshotPath = snapSig,
                    ).toJson(),
                ),
            ),
        )

        val deleted = InstituteMediaAssetManager.deleteOrphanAssetsIfUnreferenced(context.filesDir, refs)
        assertEquals(1, deleted)
        assertTrue(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, activePhoto)!!.exists())
        assertTrue(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, snapSig)!!.exists())
        assertFalse(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, orphanSig)!!.exists())
        assertTrue(certPdf.exists())
    }

    @Test
    fun doctorAssets_failedSave_retainsExistingAssetAndRejectsExternalPath() = runBlocking {
        val originalPhoto = InstituteMediaAssetManager.importDoctorAssetFromBytes(
            context, createPngBytes(), DoctorAssetKind.PHOTOGRAPH,
        ).getOrThrow()
        val docId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Meera Nair",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "ksmc",
            medicalCouncil = "Travancore-Cochin Medical Council",
            registrationNumber = "991122",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = originalPhoto,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )

        val result = runCatching {
            doctorRepo.saveDoctor(
                existingId = docId,
                fullName = "Meera Nair",
                qualification = "MBBS",
                specialization = null,
                medicalCouncilId = "ksmc",
                medicalCouncil = "Travancore-Cochin Medical Council",
                registrationNumber = "991122",
                registrationDate = null,
                hprId = null,
                contactNumber = null,
                email = null,
                photoPath = "/outside/untrusted.png",
                signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
                signatureAssetPath = null,
                signatureAssetUpdate = SignatureAssetUpdate.PreserveExisting,
            )
        }
        assertTrue(result.isFailure)
        val preserved = db.doctorDao().getById(docId)!!
        assertEquals(originalPhoto, preserved.photoPath)
        assertTrue(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, originalPhoto)!!.exists())
    }

    // --- P0-03: FLAG_SECURE coverage ---

    @Test
    fun flagSecure_protectsDoctorAndOnboardingRoutes_andClearsElsewhere() {
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.DOCTORS))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure("doctors/edit?doctorId=1"))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure("doctors/details/1"))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure("doctors/associate?doctorId=1"))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(OnboardingStep.DOCTOR_PROFILE.route))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(OnboardingStep.SIGNATURE_CONFIG.route))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.PATIENTS))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.NEW_CERTIFICATE))
        assertTrue(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.HISTORY))

        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.HOME))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(OnboardingStep.WELCOME.route))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(CertQRoutes.INSTITUTES))
        assertFalse(SecureScreenPolicy.shouldEnableFlagSecure(null))
    }

    // --- P0-04: Patient structured address clearing ---

    @Test
    fun patientStructuredAddress_clearingSingleOrAllFields_doesNotRestoreLegacy() = runBlocking {
        val patientId = patientRepo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Karthik Raja",
            dobOrAge = "30",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on right forearm",
            identificationMark2 = "Scar on left knee",
            gender = "Male",
            address = null,
            alternateContact = null,
            street1 = "12 Anna Salai",
            street2 = "2nd Floor",
            city = "Chennai",
            state = "Tamil Nadu",
            pinCode = "600002",
            country = "India",
        )

        patientRepo.savePatient(
            patientId = patientId,
            title = "Mr.",
            fullName = "Karthik Raja",
            dobOrAge = "30",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on right forearm",
            identificationMark2 = "Scar on left knee",
            gender = "Male",
            address = null,
            alternateContact = null,
            street1 = "12 Anna Salai",
            street2 = "",
            city = "Chennai",
            state = "Tamil Nadu",
            pinCode = "600002",
            country = "India",
        )
        val afterSingleClear = patientRepo.getPatient(patientId)!!
        assertNull(afterSingleClear.street2)
        assertEquals("12 Anna Salai", afterSingleClear.street1)

        patientRepo.savePatient(
            patientId = patientId,
            title = "Mr.",
            fullName = "Karthik Raja",
            dobOrAge = "30",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on right forearm",
            identificationMark2 = "Scar on left knee",
            gender = "Male",
            address = "",
            alternateContact = null,
            street1 = "",
            street2 = "",
            city = "",
            state = "",
            pinCode = "",
            country = "",
        )
        val afterAllCleared = patientRepo.getPatient(patientId)!!
        assertNull(afterAllCleared.street1)
        assertNull(afterAllCleared.street2)
        assertNull(afterAllCleared.city)
        assertNull(afterAllCleared.state)
        assertNull(afterAllCleared.pinCode)
        assertNull(afterAllCleared.country)
        assertNull(afterAllCleared.address)

        val legacyId = db.patientDao().upsert(
            PatientEntity(
                title = "Mrs.",
                fullName = "Lakshmi Devi",
                dobOrAge = "45",
                primaryContact = "9123456789",
                identificationMark1 = "Mole on chin",
                identificationMark2 = "Scar on wrist",
                address = "Old Clinic Road, Madurai",
            ),
        )
        patientRepo.savePatient(
            patientId = legacyId,
            title = "Mrs.",
            fullName = "Lakshmi Devi",
            dobOrAge = "45",
            primaryContact = "9123456789",
            identificationMark1 = "Mole on chin",
            identificationMark2 = "Scar on wrist",
            gender = null,
            address = "Old Clinic Road, Madurai",
            alternateContact = null,
            street1 = "",
            street2 = "",
            city = "Madurai",
            state = "",
            pinCode = "",
            country = "",
        )
        val legacyReloaded = patientRepo.getPatient(legacyId)!!
        assertEquals("Old Clinic Road, Madurai", legacyReloaded.address)
    }

    // --- P1-01: Certificate wording validation across all 9 workflows and issuance enforcement ---

    @Test
    fun certificateWording_allNineTemplatesValid_andPlaceholdersOrMalformedRejected() {
        val patient = PatientSnapshot(
            id = 1L,
            title = "Mr.",
            fullName = "Suresh Babu",
            dobOrAge = "34",
            gender = "Male",
            primaryContact = "9876543210",
            identificationMark1 = "Black mole on neck",
            identificationMark2 = "Scar on right elbow",
            relativeName = "Ramesh Babu",
            relationshipType = "FATHER",
        )
        val doctor = DoctorSnapshot(
            id = 1L,
            fullName = "E. Suriyanarayanan",
            qualification = "MBBS",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716",
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN.name,
        )
        val institute = InstituteSnapshot(
            id = 1L,
            name = "Sri Clinic",
            address = "10 Main Road, Erode, Tamil Nadu - 638001",
            contactNumber = "9876543210",
        )

        val payloads = listOf(
            MedicalLeavePayload("2026-12-20", restStartDate = "2026-12-20", restEndDate = "2026-12-25"),
            MedicalFitnessPayload("2026-12-20", "General fitness assessment", "Fit", FitnessDecision.FIT),
            JobJoiningFitnessPayload("2026-12-20", "ABC Corp", "Office duties", fitnessAssessment = "Fit", fitnessDecision = FitnessDecision.FIT),
            MedicalLeaveExtensionPayload(
                originalCertificateId = 1L,
                originalCertificateReference = "CERTQ-2026-00001",
                originalRootCertificateId = 1L,
                originalRootCertificateReference = "CERTQ-2026-00001",
                originalLeaveStartDate = "2026-12-18",
                originalLeaveEndDate = "2026-12-21",
                parentLeaveStartDate = "2026-12-18",
                parentLeaveEndDate = "2026-12-21",
                extendedLeaveStartDate = "2026-12-22",
                extendedLeaveEndDate = "2026-12-24",
                extensionReason = "Continued recovery required",
            ),
            GeneralMedicalPayload("2026-12-20", "General purpose", "Mild viral fever"),
            HospitalAdmissionPayload("2026-12-20", admissionPurpose = "Inpatient care"),
            MedicalAttendancePayload("2026-12-20", visitDates = listOf("2026-12-20"), attendancePurpose = "OPD consultation"),
            TravelFitnessPayload("2026-12-20", "2026-12-22", travelDecision = TravelDecision.FIT_TO_TRAVEL, fitnessAssessment = "Fit for air travel"),
            SchoolCollegeMedicalPayload("St. Mary's School", "Annual sports", "2026-12-20", "2026-12-20", "2026-12-22"),
        )

        payloads.forEach { payload ->
            val rendered = CertificateWordingRenderer.renderResult(payload, patient, institute, doctor)
            val validation = CertificateWordingValidation.validateForIssuance(rendered.fullWording)
            assertTrue("Expected valid wording for ${payload::class.simpleName}: ${validation.violations}", validation.isValid)
        }

        assertFalse(CertificateWordingValidation.validateForIssuance("This is to certify that {{patientName}} is fit.").isValid)
        assertFalse(CertificateWordingValidation.validateForIssuance("This is to certify that \${doctorName} examined.").isValid)
        assertFalse(CertificateWordingValidation.validateForIssuance("This is to certify that [PATIENT_NAME] is fit.").isValid)
        assertFalse(CertificateWordingValidation.validateForIssuance("This is to certify that <DATE> is valid.").isValid)
        assertFalse(CertificateWordingValidation.validateForIssuance("Missing opening phrase").isValid)

        assertTrue(
            CertificateWordingValidation.validateForIssuance(
                "This is to certify that Mr. Suresh Babu has CRP <5 mg/dL [1] and is clinically stable.",
            ).isValid,
        )
    }

    @Test
    fun issuanceRepository_cannotBypassWordingValidation_andCorruptPayloadFailsExport() = runBlocking {
        val instId = orgRepo.saveInstitute(
            existingId = null,
            name = "Sri Clinic",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "10 Main Road",
            city = "Erode",
            stateOrProvince = "Tamil Nadu",
            postalCode = "638001",
            country = "India",
        )
        val docId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Aravind Kumar",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )
        doctorRepo.associateDoctorWithInstitute(docId, instId, null, true)
        val patId = patientRepo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Suresh Babu",
            dobOrAge = "34",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on elbow",
            gender = "Male",
            address = null,
            alternateContact = null,
        )
        val draftId = draftRepo.createDraft(
            certificateType = CertificateType.GENERAL_MEDICAL,
            patientId = patId,
            doctorId = docId,
            instituteId = instId,
            departmentId = null,
        ).getOrThrow()
        draftRepo.saveDraftContent(draftId, GeneralMedicalPayload("2026-12-20", "General purpose", "Viral fever"))

        val blocked = issuanceRepo.issueDraft(
            draftId = draftId,
            paperSize = PdfPaperSize.A4,
            place = "Erode",
            customWording = "This is to certify that {{UNRESOLVED_TOKEN}}.",
            doctorConfirmed = true,
        )
        assertTrue(blocked.isFailure)
        assertEquals(CertificateDraftStatus.DRAFT.name, db.certificateDao().getById(draftId)!!.status)
    }

    // --- P1-03 & P2-04: Narrow FileProvider staging & corrupted payload export failure ---

    @Test
    fun fileProviderHelper_stagesIntoSharedPdfsOnly_andCorruptPayloadFailsExport() = runBlocking {
        val rawPdf = File(context.filesDir, "certificates/cert_10.pdf").apply {
            parentFile?.mkdirs()
            writeText("sample-pdf")
        }
        val staged = CertificatePrintAndShareHelper.stageSharePdfFile(context, rawPdf)
        assertTrue(staged.canonicalPath.startsWith(File(context.cacheDir, "shared_pdfs").canonicalPath))
        assertTrue(staged.exists())

        val instId = orgRepo.saveInstitute(
            existingId = null,
            name = "Sri Clinic",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
            streetAddressLine1 = "10 Main Road",
            city = "Erode",
            stateOrProvince = "Tamil Nadu",
            postalCode = "638001",
            country = "India",
        )
        val docId = doctorRepo.saveDoctor(
            existingId = null,
            fullName = "Aravind Kumar",
            qualification = "MBBS",
            specialization = null,
            medicalCouncilId = "tnmc",
            medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716",
            registrationDate = null,
            hprId = null,
            contactNumber = null,
            email = null,
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )
        val patId = patientRepo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Test",
            dobOrAge = "30",
            primaryContact = "9999999999",
            identificationMark1 = "M1",
            identificationMark2 = "M2",
            gender = "Male",
            address = null,
            alternateContact = null,
        )
        val corruptCertId = db.certificateDao().insert(
            CertificateEntity(
                patientId = patId,
                instituteId = instId,
                doctorId = docId,
                certificateType = CertificateType.GENERAL_MEDICAL.name,
                certificateNumber = "CERTQ-2026-99999",
                status = CertificateLifecycleStatus.VOIDED.name,
                payloadJson = "{not-valid-json",
                wordingText = "This is to certify that Mr. Test.",
                pdfPath = "certificates/cert_10.pdf",
                patientSnapshotJson = PatientSnapshot(1L, "Mr.", "Test", "30", "9999999999", "M1", "M2").toJson(),
                doctorSnapshotJson = DoctorSnapshot(1L, "Doc", "MBBS", null, "TNMC", "123", signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN.name).toJson(),
                instituteSnapshotJson = InstituteSnapshot(1L, "Clinic", "Addr", "9999999999").toJson(),
                configSnapshotJson = IssuanceConfigSnapshot(
                    allocatedNumber = "CERTQ-2026-99999",
                    prefix = "CERTQ",
                    includeYear = true,
                    resetAnnually = true,
                    paperSize = PdfPaperSize.A4.name,
                ).toJson(),
            ),
        )
        val exportResult = issuanceRepo.preparePdfForDisplayOrExport(corruptCertId)
        assertTrue(exportResult.isFailure)
    }

    // --- Doctor asset symlink containment & orphan cleanup ---

    @Test
    fun doctorAssets_rejectSymlinkedDirectoryAndSymlinkedFileEscapingSandbox() {
        val tempRoot = Files.createTempDirectory("certq_symlink_test_").toFile()
        try {
            val filesDir = File(tempRoot, "files").apply { mkdirs() }
            val outsideDir = File(tempRoot, "outside").apply { mkdirs() }
            val outsideSecret = File(outsideDir, "secret.png").apply { writeText("secret") }

            // 1. Symlinked doctor_assets directory pointing outside filesDir
            val symlinkDoctorDir = File(filesDir, InstituteMediaAssetManager.DOCTOR_ASSETS_DIR)
            val dirLinkCreated = runCatching {
                Files.createSymbolicLink(symlinkDoctorDir.toPath(), outsideDir.toPath())
                true
            }.getOrDefault(false)
            assumeTrue("OS/user cannot create symbolic links in this environment", dirLinkCreated)

            assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(filesDir, "doctor_assets/secret.png"))
            assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(filesDir, outsideSecret.absolutePath))
            assertNull(InstituteMediaAssetManager.normalizeDoctorAssetPath(filesDir, "doctor_assets/secret.png"))
            assertEquals(0, InstituteMediaAssetManager.deleteOrphanAssetsIfUnreferenced(filesDir, emptySet()))
            assertTrue("Outside file must not be deleted via symlinked directory", outsideSecret.exists())

            // 2. Real doctor_assets directory with an individual asset symlink pointing outside
            Files.deleteIfExists(symlinkDoctorDir.toPath())
            val realDoctorDir = File(filesDir, InstituteMediaAssetManager.DOCTOR_ASSETS_DIR).apply { mkdirs() }
            val regularOrphan = File(realDoctorDir, "orphan_photo.png").apply { writeText("orphan") }
            val symlinkAsset = File(realDoctorDir, "evil_link.png")
            Files.createSymbolicLink(symlinkAsset.toPath(), outsideSecret.toPath())

            assertNull(InstituteMediaAssetManager.resolveDoctorAssetFile(filesDir, "doctor_assets/evil_link.png"))
            assertNull(InstituteMediaAssetManager.normalizeDoctorAssetPath(filesDir, symlinkAsset.absolutePath))
            assertNotNull(InstituteMediaAssetManager.resolveDoctorAssetFile(filesDir, "doctor_assets/orphan_photo.png"))

            // Cleanup deletes only the genuine unreferenced regular file, never the symlink target
            val deleted = InstituteMediaAssetManager.deleteOrphanAssetsIfUnreferenced(filesDir, emptySet())
            assertEquals(1, deleted)
            assertFalse(regularOrphan.exists())
            assertTrue(outsideSecret.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
