package com.certq

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.InstituteAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LetterheadAndPdfBrandingTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private lateinit var pdfGenerator: CertificatePdfGenerator

    private var docId: Long = 0L
    private var patientId: Long = 0L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        pdfGenerator = CertificatePdfGenerator {
            object : PdfDocumentWriter {
                private val pages = mutableListOf<Pair<Int, Int>>()
                override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): android.graphics.Canvas {
                    pages += widthPt to heightPt
                    return android.graphics.Canvas()
                }
                override fun finishCurrentPage() = Unit
                override fun writeTo(out: java.io.OutputStream) {
                    val summary = buildString {
                        append("%PDF-1.4\n")
                        pages.forEachIndexed { idx, (w, h) ->
                            append("%Page ${idx + 1}: ${w}x${h}\n")
                        }
                        append("%%EOF\n")
                    }
                    out.write(summary.toByteArray(Charsets.UTF_8))
                }
                override fun close() = Unit
            }
        }
        orgRepo = OrganizationRepository(
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
            prefsDataStore = prefs,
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
            pdfGenerator = pdfGenerator,
        )
        runBlocking {
            prefs.clearAllForTesting()
            docId = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Neha Kapoor",
                    qualification = "MBBS, MD",
                    medicalCouncil = "Delhi Medical Council",
                    registrationNumber = "DMC-34567",
                ),
            )
            patientId = db.patientDao().upsert(
                PatientEntity(
                    title = "Mr.",
                    fullName = "Vikram Joshi",
                    dobOrAge = "40 yrs",
                    primaryContact = "9876543210",
                    identificationMark1 = "Mole on left temple",
                    identificationMark2 = "Scar on right elbow",
                ),
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun createTestPngBytes(width: Int = 120, height: Int = 60): ByteArray {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }

    private fun createTestJpegBytes(width: Int = 200, height: Int = 80): ByteArray {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun mediaAssetManagerValidatesFormatsSizesDimensionsAndHandlesCorruptInputs() {
        val pngRes = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(), InstituteAssetKind.LOGO)
        assertTrue(pngRes.isSuccess)
        val pngPath = pngRes.getOrThrow()
        assertTrue(File(pngPath).exists())
        assertNotNull(InstituteMediaAssetManager.decodeThumbnail(pngPath))

        val jpgRes = InstituteMediaAssetManager.importFromBytes(context, createTestJpegBytes(), InstituteAssetKind.CUSTOM_HEADER)
        assertTrue(jpgRes.isSuccess)
        assertTrue(File(jpgRes.getOrThrow()).exists())

        // Reject unsupported format
        val svgBytes = "<svg xmlns='http://www.w3.org/2000/svg'></svg>".toByteArray()
        assertTrue(InstituteMediaAssetManager.importFromBytes(context, svgBytes, InstituteAssetKind.LOGO).isFailure)

        // Reject empty
        assertTrue(InstituteMediaAssetManager.importFromBytes(context, ByteArray(0), InstituteAssetKind.LOGO).isFailure)

        // Reject oversized > 5 MB
        val huge = ByteArray(InstituteMediaAssetManager.MAX_INPUT_BYTES + 10)
        assertTrue(InstituteMediaAssetManager.importFromBytes(context, huge, InstituteAssetKind.LOGO).isFailure)

        // Reject corrupt PNG header
        val corruptPng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01)
        assertTrue(InstituteMediaAssetManager.importFromBytes(context, corruptPng, InstituteAssetKind.LOGO).isFailure)

        // Missing file returns null thumbnail gracefully
        assertNull(InstituteMediaAssetManager.decodeThumbnail(File(context.filesDir, "missing_logo.png").absolutePath))
    }

    @Test
    fun allFiveLetterheadDesignsRenderAcrossNineTypesAndThreePaperSizes() = runBlocking {
        val logoPath = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(160, 80), InstituteAssetKind.LOGO).getOrThrow()
        val headerPath = InstituteMediaAssetManager.importFromBytes(context, createTestJpegBytes(800, 120), InstituteAssetKind.CUSTOM_HEADER).getOrThrow()
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()

        val payloads = listOf(
            MedicalLeavePayload(today, "Fever", today, today),
            MedicalFitnessPayload(today, "Fitness", "Normal", FitnessDecision.FIT),
            JobJoiningFitnessPayload(today, "Acme", "Engineer", "Fit", FitnessDecision.FIT),
            MedicalLeaveExtensionPayload(null, "EXT-01", yesterday, yesterday, today, today, today, "Continued rest"),
            GeneralMedicalPayload(today, "Checkup", "Normal"),
            HospitalAdmissionPayload(today, "Observation"),
            MedicalAttendancePayload(visitDates = listOf(today), attendancePurpose = "OPD"),
            TravelFitnessPayload(today, today, fitnessAssessment = "Stable"),
            SchoolCollegeMedicalPayload("ABC School", examinationDate = today, schoolPurpose = SchoolMedicalPurpose.FITNESS_TO_RESUME, medicalAssessment = "Fit"),
        )

        LetterheadDesign.entries.forEachIndexed { idx, design ->
            val instId = orgRepo.saveInstitute(
                existingId = null,
                name = "Clinic ${design.displayName}",
                address = "100 Health Ave",
                contactNumber = "9876543210",
                hfrId = if (idx % 2 == 0) "HFR-100" else null,
                ceaNumber = if (idx % 2 == 0) "CEA-200" else null,
                email = if (idx % 2 == 0) "info@clinic.org" else null,
                website = null,
                logoPath = if (idx % 2 == 0) logoPath else null,
                customHeaderPath = if (design == LetterheadDesign.HOSPITAL_PROFESSIONAL) headerPath else null,
                letterheadId = design.id,
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(doctorId = docId, instituteId = instId, isActive = true),
            )
            db.numberingConfigDao().upsertForInstitute(
                CertificateNumberingConfigEntity(instituteId = instId, prefix = "LH${design.id}"),
            )

            val payload = payloads[idx % payloads.size]
            val draftId = draftRepo.createDraft(payload.type, patientId, docId, instId, null).getOrThrow()
            draftRepo.saveDraftContent(draftId, payload, true).getOrThrow()

            // Pre-issuance preview generates PDF without consuming certificate number
            val previewRes = issuanceRepo.previewDraftPdf(draftId, PdfPaperSize.entries[idx % 3], "Bengaluru")
            assertTrue("Preview failed for ${design.name}", previewRes.isSuccess)
            assertNull(db.certificateDao().getById(draftId)!!.certificateNumber)

            // Issue & verify all 3 paper sizes and letterhead snapshot
            val issued = issuanceRepo.issueDraft(draftId, PdfPaperSize.entries[idx % 3], "Bengaluru", null, true).getOrThrow()
            assertEquals(design.id, issued.institute.letterheadId)
            val pdfFile = File(issued.entity.pdfPath!!)
            assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
        }

        // Verify remaining certificate types also issue cleanly
        val instDefault = orgRepo.saveInstitute(null, "General Clinic", "1 Road", "9876543211", null, null, null, null, null, null, LetterheadDesign.MODERN_MEDICAL.id)
        db.doctorDao().upsertAssociation(DoctorInstituteAssociationEntity(doctorId = docId, instituteId = instDefault, isActive = true))
        db.numberingConfigDao().upsertForInstitute(CertificateNumberingConfigEntity(instituteId = instDefault, prefix = "GEN"))
        payloads.forEach { p ->
            val dId = draftRepo.createDraft(p.type, patientId, docId, instDefault, null).getOrThrow()
            draftRepo.saveDraftContent(dId, p, true).getOrThrow()
            val issued = issuanceRepo.issueDraft(dId, PdfPaperSize.A4, null, null, true).getOrThrow()
            assertEquals(LetterheadDesign.MODERN_MEDICAL.id, issued.institute.letterheadId)
        }
    }

    @Test
    fun historicalBrandingAndPdfBytesRemainImmutableAfterInstituteEditsOrAssetRemoval() = runBlocking {
        val logoA = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(100, 100), InstituteAssetKind.LOGO).getOrThrow()
        val instId = orgRepo.saveInstitute(
            existingId = null,
            name = "Sunrise Clinic",
            address = "42 Park Rd",
            contactNumber = "9876543210",
            hfrId = "HFR-1",
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = logoA,
            customHeaderPath = null,
            letterheadId = LetterheadDesign.CLINICAL_BLUE.id,
        )
        db.doctorDao().upsertAssociation(DoctorInstituteAssociationEntity(doctorId = docId, instituteId = instId, isActive = true))

        val today = LocalDate.now().toString()
        val draftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, MedicalLeavePayload(today, "Fever", today, today), true).getOrThrow()
        val issued1 = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, null, null, true).getOrThrow()
        val origPdfBytes = File(issued1.entity.pdfPath!!).readBytes()
        val origLogoSnap = issued1.config.logoAssetSnapshotPath!!
        assertTrue(File(origLogoSnap).exists())

        // Mutate institute: switch to TRADITIONAL_MEDICAL and remove/delete original logo file
        File(logoA).delete()
        orgRepo.saveInstitute(
            existingId = instId,
            name = "Sunrise Super Specialty",
            address = "99 New Rd",
            contactNumber = "9876543299",
            hfrId = "HFR-2",
            ceaNumber = "CEA-9",
            email = "new@clinic.org",
            website = "clinic.org",
            logoPath = null,
            customHeaderPath = null,
            letterheadId = LetterheadDesign.TRADITIONAL_MEDICAL.id,
        )

        // Historical issued certificate retains original letterheadId, snapshot logo, and exact PDF bytes
        val reloaded = issuanceRepo.observeIssuedDetail(issued1.entity.id).first()!!
        assertEquals(LetterheadDesign.CLINICAL_BLUE.id, reloaded.institute.letterheadId)
        assertEquals("Sunrise Clinic", reloaded.institute.name)
        assertTrue(File(reloaded.config.logoAssetSnapshotPath!!).exists())
        assertArrayEquals(origPdfBytes, File(reloaded.entity.pdfPath!!).readBytes())
        assertFalse(reloaded.wordingText.contains("Sunrise Super Specialty"))

        // Future certificate uses updated letterheadId
        val draft2 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draft2, GeneralMedicalPayload(today, "Checkup", "Normal"), true).getOrThrow()
        val issued2 = issuanceRepo.issueDraft(draft2, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals(LetterheadDesign.TRADITIONAL_MEDICAL.id, issued2.institute.letterheadId)
        assertEquals("Sunrise Super Specialty", issued2.institute.name)
    }
}
