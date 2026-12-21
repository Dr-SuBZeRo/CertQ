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
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.InstituteAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import com.certq.core.pdf.PdfGenerationRequest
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
        assertTrue(InstituteMediaAssetManager.resolveAssetFile(context.filesDir, pngPath)!!.exists())
        assertNotNull(InstituteMediaAssetManager.decodeThumbnail(context, pngPath))

        val jpgRes = InstituteMediaAssetManager.importFromBytes(context, createTestJpegBytes(), InstituteAssetKind.CUSTOM_HEADER)
        assertTrue(jpgRes.isSuccess)
        assertTrue(InstituteMediaAssetManager.resolveAssetFile(context.filesDir, jpgRes.getOrThrow())!!.exists())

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
            val pdfFile = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued.entity.pdfPath!!)!!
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
        val origPdfBytes = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued1.entity.pdfPath!!)!!.readBytes()
        val origLogoSnap = issued1.config.logoAssetSnapshotPath!!
        assertTrue(InstituteMediaAssetManager.resolveAssetFile(context.filesDir, origLogoSnap)!!.exists())

        // Mutate institute: switch to TRADITIONAL_MEDICAL and remove/delete original logo file
        InstituteMediaAssetManager.resolveAssetFile(context.filesDir, logoA)!!.delete()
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
        assertTrue(InstituteMediaAssetManager.resolveAssetFile(context.filesDir, reloaded.config.logoAssetSnapshotPath!!)!!.exists())
        assertArrayEquals(origPdfBytes, InstituteMediaAssetManager.resolveAssetFile(context.filesDir, reloaded.entity.pdfPath!!)!!.readBytes())
        assertFalse(reloaded.wordingText.contains("Sunrise Super Specialty"))

        // Future certificate uses updated letterheadId
        val draft2 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draft2, GeneralMedicalPayload(today, "Checkup", "Normal"), true).getOrThrow()
        val issued2 = issuanceRepo.issueDraft(draft2, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals(LetterheadDesign.TRADITIONAL_MEDICAL.id, issued2.institute.letterheadId)
        assertEquals("Sunrise Super Specialty", issued2.institute.name)
    }

    @Test
    fun structuralLayoutTracesVerifyDesignDistinctionLogoAspectCustomHeaderAndPagination() {
        val wideLogo = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(240, 60), InstituteAssetKind.LOGO).getOrThrow()
        val squareLogo = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(120, 120), InstituteAssetKind.LOGO).getOrThrow()
        val customHeader = InstituteMediaAssetManager.importFromBytes(context, createTestJpegBytes(800, 120), InstituteAssetKind.CUSTOM_HEADER).getOrThrow()
        val corruptHeader = File(context.filesDir, "corrupt_header.jpg").apply {
            writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))
        }.absolutePath

        val patientSnap = PatientSnapshot(
            id = 1L,
            title = "Mr.",
            fullName = "Vikram Joshi",
            dobOrAge = "40 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on left temple",
            identificationMark2 = "Scar on right elbow",
        )
        val doctorSnap = DoctorSnapshot(
            id = 1L,
            fullName = "Dr. Neha Kapoor",
            qualification = "MBBS, MD",
            medicalCouncil = "Delhi Medical Council",
            registrationNumber = "DMC-34567",
            signatureMode = "MANUAL_PRINT_AND_SIGN",
        )

        val headerBottoms = mutableSetOf<Float>()
        LetterheadDesign.entries.forEach { design ->
            val instSnap = InstituteSnapshot(
                id = 1L,
                name = "Sri Venkateswara Multi-Specialty Medical Centre & Research Institute",
                address = "No. 42, Cathedral Garden Road, Nungambakkam, Chennai, Tamil Nadu 600034",
                contactNumber = "+91 44 2822 1234",
                hfrId = "IN3310001234",
                ceaNumber = "TN-CEA-9981",
                email = "desk@svmc.example.org",
                website = "www.svmc.example.org",
                logoPath = wideLogo,
                customHeaderPath = customHeader,
                letterheadId = design.id,
            )
            val req = PdfGenerationRequest(
                certificateNumber = "CERTQ-2026-000${design.id}",
                certificateType = CertificateType.MEDICAL_LEAVE,
                issuedAtMillis = System.currentTimeMillis(),
                paperSize = PdfPaperSize.A4,
                wordingText = "This is to certify that Mr. Vikram Joshi was clinically examined on 18 December 2026 and requires medical rest.",
                patient = patientSnap,
                doctor = doctorSnap,
                institute = instSnap,
                department = DepartmentSnapshot(1L, "General Medicine"),
                config = IssuanceConfigSnapshot(
                    allocatedNumber = "CERTQ-2026-000${design.id}",
                    prefix = "CERTQ",
                    includeYear = true,
                    resetAnnually = true,
                    paperSize = "A4",
                    logoAssetSnapshotPath = wideLogo,
                    headerAssetSnapshotPath = customHeader,
                ),
                assetBaseDir = context.filesDir,
            )
            val outFile = File(context.cacheDir, "trace_${design.name}.pdf")
            val (_, trace) = pdfGenerator.generateToFileWithTrace(req, outFile).getOrThrow()
            assertEquals(design, trace.design)
            assertTrue("Custom header must not suppress logo for ${design.name}", trace.usedCustomHeader && trace.usedLogo)
            assertTrue(trace.bodyFontSizePt >= 10.5f)
            val logoRect = trace.logoAspectRect!!
            assertTrue("Wide logo aspect ratio must stay wider than tall", logoRect.width() > logoRect.height())
            headerBottoms += trace.pages.first().headerBottomY

            // Verify non-overlap on page 1
            val p1 = trace.pages.first()
            assertTrue(p1.headerBottomY < p1.bodyStartY)
            assertTrue(p1.bodyStartY < p1.bodyEndY)
            assertTrue(p1.bodyEndY <= p1.signatureTopY!!)
            assertTrue(p1.signatureBottomY!! <= p1.footerTopY)
            assertFalse(p1.hasContinuationHeader)
        }
        assertTrue("Designs must produce distinct header geometry", headerBottoms.size >= 3)

        // Square logo preserves square aspect ratio & corrupt custom header falls back gracefully
        val sqReq = PdfGenerationRequest(
            certificateNumber = "CERTQ-2026-0099",
            certificateType = CertificateType.GENERAL_MEDICAL,
            issuedAtMillis = System.currentTimeMillis(),
            paperSize = PdfPaperSize.A5,
            wordingText = List(45) { "Paragraph $it: Detailed clinical evaluation and follow-up instructions for patient recovery across multiple pages." }.joinToString("\n\n"),
            patient = patientSnap,
            doctor = doctorSnap,
            institute = InstituteSnapshot(1L, "City Clinic", "MG Road", "9876543210", letterheadId = LetterheadDesign.TRADITIONAL_MEDICAL.id),
            department = null,
            config = IssuanceConfigSnapshot(
                allocatedNumber = "CERTQ-2026-0099",
                prefix = "CERTQ",
                includeYear = true,
                resetAnnually = true,
                paperSize = "A5",
                logoAssetSnapshotPath = squareLogo,
                headerAssetSnapshotPath = corruptHeader,
            ),
            assetBaseDir = context.filesDir,
        )
        val multiFile = File(context.cacheDir, "trace_multipage_a5.pdf")
        val (_, multiTrace) = pdfGenerator.generateToFileWithTrace(sqReq, multiFile).getOrThrow()
        assertFalse("Corrupt custom header must fall back cleanly", multiTrace.usedCustomHeader)
        assertTrue(multiTrace.usedLogo)
        assertTrue("A5 body font must remain >= 10.5pt", multiTrace.bodyFontSizePt >= 10.5f)
        val sqRect = multiTrace.logoAspectRect!!
        assertEquals(sqRect.width(), sqRect.height())
        assertTrue("Long A5 body must paginate across multiple pages", multiTrace.pages.size >= 2)
        assertFalse(multiTrace.pages.first().hasContinuationHeader)
        multiTrace.pages.drop(1).forEach { contPage ->
            assertTrue("Continuation page ${contPage.pageNumber} must render continuation header", contPage.hasContinuationHeader)
            assertTrue(contPage.bodyEndY <= (contPage.signatureTopY ?: contPage.footerTopY))
        }
        val lastPage = multiTrace.pages.last()
        assertNotNull(lastPage.signatureTopY)
        assertTrue(lastPage.signatureBottomY!! <= lastPage.footerTopY)
    }

    @Test
    fun contentAwareCompositionClinicalBoldingAndVectorIconsWorkCorrectly() {
        val wideLogo = InstituteMediaAssetManager.importFromBytes(context, createTestPngBytes(240, 60), InstituteAssetKind.LOGO).getOrThrow()
        val patientSnap = PatientSnapshot(
            id = 1L,
            title = "Mr.",
            fullName = "Vikram Joshi",
            dobOrAge = "40 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on left temple",
            identificationMark2 = "Scar on right elbow",
        )
        val doctorSnap = DoctorSnapshot(
            id = 1L,
            fullName = "Dr. Neha Kapoor",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncil = "Delhi Medical Council",
            registrationNumber = "DMC-34567",
            hprId = "HPR-998877",
            signatureMode = "MANUAL_PRINT_AND_SIGN",
        )
        val instSnap = InstituteSnapshot(
            id = 1L,
            name = "Apex Clinical Centre",
            address = "100 Health Avenue, Bengaluru",
            contactNumber = "+91 80 2222 3333",
            hfrId = "HFR-100",
            ceaNumber = "CEA-200",
            email = "desk@apex.org",
            website = "www.apex.org",
            logoPath = wideLogo,
            letterheadId = LetterheadDesign.CLINICAL_BLUE.id,
        )

        val today = LocalDate.now().toString()
        val leavePayload = MedicalLeavePayload(
            examinationDate = today,
            clinicalFindings = "Enteric Fever",
            restStartDate = today,
            restEndDate = LocalDate.now().plusDays(4).toString(),
            includeDiagnosis = true,
        )
        val renderedWithDiag = com.certq.core.domain.model.CertificateWordingRenderer.renderResult(
            payload = leavePayload,
            patient = patientSnap,
            institute = instSnap,
            doctor = doctorSnap,
        )
        assertTrue(renderedWithDiag.styledParagraphs.isNotEmpty())
        assertTrue(renderedWithDiag.styledParagraphs.sumOf { it.boldRanges.size } >= 3)
        assertTrue(renderedWithDiag.fullWording.contains("Enteric Fever"))

        val leaveNoDiag = leavePayload.copy(includeDiagnosis = false)
        val renderedNoDiag = com.certq.core.domain.model.CertificateWordingRenderer.renderResult(
            payload = leaveNoDiag,
            patient = patientSnap,
            institute = instSnap,
            doctor = doctorSnap,
        )
        assertFalse(renderedNoDiag.fullWording.contains("Enteric Fever"))

        val req = PdfGenerationRequest(
            certificateNumber = "CERTQ-2026-0101",
            certificateType = CertificateType.MEDICAL_LEAVE,
            issuedAtMillis = System.currentTimeMillis(),
            paperSize = PdfPaperSize.A4,
            wordingText = renderedWithDiag.fullWording,
            payload = leavePayload,
            patient = patientSnap,
            doctor = doctorSnap,
            institute = instSnap,
            department = DepartmentSnapshot(1L, "Internal Medicine"),
            config = IssuanceConfigSnapshot(
                allocatedNumber = "CERTQ-2026-0101",
                prefix = "CERTQ",
                includeYear = true,
                resetAnnually = true,
                paperSize = "A4",
                logoAssetSnapshotPath = wideLogo,
                keyFacts = renderedWithDiag.keyFacts,
            ),
            assetBaseDir = context.filesDir,
        )
        val outFile = File(context.cacheDir, "trace_3d2_balanced.pdf")
        val (_, trace) = pdfGenerator.generateToFileWithTrace(req, outFile).getOrThrow()

        assertEquals("Expected 1 page but got ${trace.pages}", 1, trace.pages.size)
        val p1 = trace.pages.first()
        // Signature must follow content with deliberate spacing, NOT be pinned to the bottom of A4
        assertTrue(
            "Signature should stay visually connected to body (gap=${p1.signatureTopY!! - p1.bodyEndY})",
            (p1.signatureTopY!! - p1.bodyEndY) <= 36f,
        )
        assertTrue(p1.signatureBottomY!! <= p1.footerTopY)
        assertTrue("Bold clinical spans must be applied", trace.boldSpansApplied >= 4)
        assertTrue("Vector info icons must be drawn in institute header", trace.vectorIconsDrawn >= 4)
        assertTrue("A4 wide logo should be substantially larger (>=65pt)", trace.logoAspectRect!!.width() >= 65)

        // On Legal paper (1008pt tall), surplus is large; signature must follow content, NOT anchor to bottom
        val legalOut = File(context.cacheDir, "trace_3d2_legal.pdf")
        val (_, legalTrace) = pdfGenerator.generateToFileWithTrace(
            req.copy(paperSize = PdfPaperSize.LEGAL),
            legalOut,
        ).getOrThrow()
        assertEquals(1, legalTrace.pages.size)
        val legalP1 = legalTrace.pages.first()
        assertTrue(
            "Signature must not be pinned to bottom on Legal page (footerGap=${legalP1.footerTopY - legalP1.signatureBottomY!!})",
            (legalP1.footerTopY - legalP1.signatureBottomY!!) > 80f,
        )
        assertTrue(
            "Signature must stay connected to body on Legal page (bodyGap=${legalP1.signatureTopY!! - legalP1.bodyEndY})",
            (legalP1.signatureTopY!! - legalP1.bodyEndY) <= 36f,
        )
    }
}
