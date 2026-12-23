package com.certq

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.PatientRepository
import com.certq.core.data.repository.StartupMaintenanceRunner
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.CertificateWordingValidation
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SignatureMode
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.DoctorAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import com.certq.core.pdf.TemporaryPdfCacheManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemainingDefectRemediationTest {
    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var doctorRepo: DoctorRepository
    private lateinit var patientRepo: PatientRepository
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private lateinit var startupRunner: StartupMaintenanceRunner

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
        val pdfGenerator = CertificatePdfGenerator {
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
        startupRunner = StartupMaintenanceRunner(
            context = context,
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, InstituteMediaAssetManager.DOCTOR_ASSETS_DIR).deleteRecursively()
        File(context.filesDir, InstituteMediaAssetManager.INSTITUTE_ASSETS_DIR).deleteRecursively()
        File(context.filesDir, "certificates").deleteRecursively()
        TemporaryPdfCacheManager.APPROVED_SUBDIRS.forEach {
            File(context.cacheDir, it).deleteRecursively()
        }
    }

    // --- Defect 1: Temporary PDF Cache Cleanup ---

    @Test
    fun tempPdfCache_cleansExpiredOnly_preservesRecentUnrelatedPermanentAndActive() {
        val now = 10_000_000L
        val twoHoursAgo = now - (2L * 60L * 60L * 1000L)
        val tenMinutesAgo = now - (10L * 60L * 1000L)

        val sharedExpired = File(context.cacheDir, "shared_pdfs/old.pdf").apply {
            parentFile?.mkdirs()
            writeText("old")
            setLastModified(twoHoursAgo)
        }
        val previewExpired = File(context.cacheDir, "preview_pdfs/old_preview.pdf").apply {
            parentFile?.mkdirs()
            writeText("old")
            setLastModified(twoHoursAgo)
        }
        val stagedRecent = File(context.cacheDir, "staged_pdfs/recent.pdf").apply {
            parentFile?.mkdirs()
            writeText("recent")
            setLastModified(tenMinutesAgo)
        }
        val protectedActive = File(context.cacheDir, "shared_pdfs/active_share.pdf").apply {
            parentFile?.mkdirs()
            writeText("active")
            setLastModified(twoHoursAgo)
        }
        val unrelatedCache = File(context.cacheDir, "other_cache/keep.txt").apply {
            parentFile?.mkdirs()
            writeText("keep")
            setLastModified(twoHoursAgo)
        }
        val permanentIssued = File(context.filesDir, "certificates/cert_1.pdf").apply {
            parentFile?.mkdirs()
            writeText("issued")
            setLastModified(twoHoursAgo)
        }

        val deleted = TemporaryPdfCacheManager.cleanupExpiredCaches(
            cacheDir = context.cacheDir,
            nowMillis = now,
            protectedCanonicalPaths = setOf(protectedActive.canonicalPath),
        )

        assertEquals(2, deleted)
        assertFalse(sharedExpired.exists())
        assertFalse(previewExpired.exists())
        assertTrue(stagedRecent.exists())
        assertTrue(protectedActive.exists())
        assertTrue(unrelatedCache.exists())
        assertTrue(permanentIssued.exists())
        unrelatedCache.parentFile?.deleteRecursively()
    }

    @Test
    fun tempPdfCache_handlesMissingDirsAndRejectsSymlinkEscapes() {
        val tempRoot = Files.createTempDirectory("certq_cache_symlink_").toFile()
        try {
            val cacheDir = File(tempRoot, "cache").apply { mkdirs() }
            // Missing dirs do not crash
            assertEquals(0, TemporaryPdfCacheManager.cleanupExpiredCaches(cacheDir))

            val outsideDir = File(tempRoot, "outside").apply { mkdirs() }
            val outsideFile = File(outsideDir, "important.pdf").apply {
                writeText("do-not-delete")
                setLastModified(0L)
            }
            val symlinkSubdir = File(cacheDir, "shared_pdfs")
            val created = runCatching {
                Files.createSymbolicLink(symlinkSubdir.toPath(), outsideDir.toPath())
                true
            }.getOrDefault(false)
            assumeTrue("OS/user cannot create symbolic links in this environment", created)

            assertEquals(0, TemporaryPdfCacheManager.cleanupExpiredCaches(cacheDir, nowMillis = 10_000_000L))
            assertTrue(outsideFile.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    // --- Defect 2: Edited Wording Consistency & editedByDoctor Snapshot Flag ---

    @Test
    fun editedWording_enforcesStructuredFactsAndRejectsContradictions() {
        val patient = PatientSnapshot(
            id = 1L,
            title = "Mr.",
            fullName = "Suresh Babu",
            dobOrAge = "34",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on elbow",
        )

        val leave3Days = MedicalLeavePayload("2026-12-20", restStartDate = "2026-12-20", restEndDate = "2026-12-22")
        assertTrue(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu requires 3 days of medical rest from 20 Dec 2026 to 22 Dec 2026 for recovery.",
                payload = leave3Days,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu requires 5 days of medical rest from 20 Dec 2026 to 22 Dec 2026.",
                payload = leave3Days,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Another Patient requires 3 days of medical rest from 20 Dec 2026 to 22 Dec 2026.",
                payload = leave3Days,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu requires 3 days of medical rest from 21 Dec 2026 to 22 Dec 2026.",
                payload = leave3Days,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )

        val fitWithRestr = MedicalFitnessPayload("2026-12-20", "Checkup", "Fit with restrictions", FitnessDecision.FIT_WITH_RESTRICTIONS, "No heavy lifting")
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu examined on 20 Dec 2026 is unfit for duty.",
                payload = fitWithRestr,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu examined on 20 Dec 2026 is fit for duty.",
                payload = fitWithRestr,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )

        val jobPayload = JobJoiningFitnessPayload("2026-12-20", "ABC Corp", "Engineer", fitnessAssessment = "Fit", fitnessDecision = FitnessDecision.FIT)
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu examined on 20 Dec 2026 is fit to join XYZ Corp as Engineer.",
                payload = jobPayload,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )

        val extPayload = MedicalLeaveExtensionPayload(
            originalCertificateId = 1L,
            originalCertificateReference = "CERTQ-2026-00001",
            originalRootCertificateId = 1L,
            originalRootCertificateReference = "CERTQ-2026-00001",
            originalLeaveStartDate = "2026-12-18",
            originalLeaveEndDate = "2026-12-19",
            parentLeaveStartDate = "2026-12-18",
            parentLeaveEndDate = "2026-12-19",
            extendedLeaveStartDate = "2026-12-20",
            extendedLeaveEndDate = "2026-12-22",
            extensionReason = "Continued rest",
        )
        assertFalse(
            CertificateWordingValidation.validateAgainstStructuredFacts(
                text = "Mr. Suresh Babu requires 3 days extension from 20 Dec 2026 to 22 Dec 2026.",
                payload = extPayload,
                patient = patient,
                isEditedByDoctor = true,
            ).isValid,
        )
    }

    @Test
    fun issuanceSnapshot_recordsEditedByDoctorFlag_andDeserializesLegacySnapshots() = runBlocking {
        val instId = orgRepo.saveInstitute(
            existingId = null, name = "Sri Clinic", contactNumber = "9876543210",
            hfrId = null, ceaNumber = null, email = null, website = null,
            logoPath = null, customHeaderPath = null,
            streetAddressLine1 = "10 Main Road", city = "Erode", stateOrProvince = "Tamil Nadu",
            postalCode = "638001", country = "India",
        )
        val docId = doctorRepo.saveDoctor(
            existingId = null, fullName = "Aravind Kumar", qualification = "MBBS",
            specialization = null, medicalCouncilId = "tnmc", medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716", registrationDate = null, hprId = null,
            contactNumber = null, email = null, photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN, signatureAssetPath = null,
        )
        doctorRepo.associateDoctorWithInstitute(docId, instId, null, true)
        val patId = patientRepo.savePatient(
            patientId = null, title = "Mr.", fullName = "Suresh Babu", dobOrAge = "34",
            primaryContact = "9876543210", identificationMark1 = "Mole", identificationMark2 = "Scar",
            gender = "Male", address = null, alternateContact = null,
        )

        val draft1 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draft1, GeneralMedicalPayload("2026-12-20", "Medical consultation", "Stable"))
        val unedited = issuanceRepo.issueDraft(draft1, PdfPaperSize.A4, "Erode", null, true).getOrThrow()
        assertFalse(unedited.config.editedByDoctor)

        val draft2 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draft2, GeneralMedicalPayload("2026-12-20", "Medical consultation", "Stable"))
        val edited = issuanceRepo.issueDraft(
            draft2,
            PdfPaperSize.A4,
            "Erode",
            "Custom clinical note: Mr. Suresh Babu was examined on 20 Dec 2026 for Medical consultation.",
            true,
        ).getOrThrow()
        assertTrue(edited.config.editedByDoctor)

        // Backward-compatible deserialization without editedByDoctor field
        val legacyJson = """{"allocatedNumber":"CERTQ-2026-00001","prefix":"CERTQ","includeYear":true,"resetAnnually":true,"paperSize":"A4"}"""
        val legacyParsed = IssuanceConfigSnapshot.fromJson(legacyJson)!!
        assertFalse(legacyParsed.editedByDoctor)
    }

    // --- Defects 3 & 4: Startup Orphan Cleanup & Lightweight Asset Projection ---

    @Test
    fun startupMaintenance_cleansOrphansUsingLightweightProjection_andPreservesReferenced() = runBlocking {
        val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val bytes = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        bmp.recycle()

        val activePhoto = InstituteMediaAssetManager.importDoctorAssetFromBytes(context, bytes, DoctorAssetKind.PHOTOGRAPH).getOrThrow()
        val orphanPhoto = InstituteMediaAssetManager.importDoctorAssetFromBytes(context, bytes, DoctorAssetKind.PHOTOGRAPH).getOrThrow()
        val expiredCache = File(context.cacheDir, "shared_pdfs/stale.pdf").apply {
            parentFile?.mkdirs()
            writeText("stale")
            setLastModified(System.currentTimeMillis() - 3 * 60 * 60 * 1000L)
        }

        doctorRepo.saveDoctor(
            existingId = null, fullName = "Aravind Kumar", qualification = "MBBS",
            specialization = null, medicalCouncilId = "tnmc", medicalCouncil = "Tamil Nadu Medical Council",
            registrationNumber = "135716", registrationDate = null, hprId = null,
            contactNumber = null, email = null, photoPath = activePhoto,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN, signatureAssetPath = null,
        )

        assertTrue(startupRunner.runMaintenanceNow())
        assertTrue(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, activePhoto)!!.exists())
        assertFalse(InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, orphanPhoto)!!.exists())
        assertFalse(expiredCache.exists())
        assertEquals(0, db.certificateDao().getAllAssetReferenceSnapshots().size)
    }

    // --- Defect 5: CI Hardening Verification ---

    @Test
    fun ciWorkflow_usesFullShaPinsLeastPrivilegeAndTimeout() {
        val ciFile = File("../.github/workflows/android-ci.yml").takeIf { it.exists() }
            ?: File(".github/workflows/android-ci.yml")
        assertTrue("CI workflow file must exist", ciFile.exists())
        val content = ciFile.readText()
        assertTrue(content.contains("contents: read"))
        assertTrue(content.contains("timeout-minutes:"))
        assertTrue(content.contains("validate-wrappers: true"))
        assertTrue(content.contains("./gradlew testDebugUnitTest"))
        assertTrue(content.contains("./gradlew lintDebug"))
        assertTrue(content.contains("./gradlew assembleDebug"))
        val usesLines = content.lines().filter { it.trim().startsWith("uses:") }
        assertTrue(usesLines.isNotEmpty())
        usesLines.forEach { line ->
            assertTrue("Action must be pinned to 40-char SHA: $line", Regex("@[0-9a-f]{40}").containsMatchIn(line))
        }
    }
}
