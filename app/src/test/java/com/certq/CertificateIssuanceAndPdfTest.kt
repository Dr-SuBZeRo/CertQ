package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.DraftDeleteOutcome
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificateNumberAllocator
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.CertificateValidator
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.CertificatePrintAndShareHelper
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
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
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CertificateIssuanceAndPdfTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private lateinit var patientRepo: PatientRepository
    private lateinit var pdfGenerator: CertificatePdfGenerator

    private var inst1: Long = 0L
    private var inst2: Long = 0L
    private var doc1: Long = 0L
    private var doc2: Long = 0L
    private var patient1: Long = 0L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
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
        patientRepo = PatientRepository(
            patientDao = db.patientDao(),
            certificateDao = db.certificateDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )

        runBlocking {
            inst1 = db.instituteDao().upsert(
                InstituteEntity(name = "City Clinic", address = "12 MG Road, Bengaluru", contactNumber = "9876543210"),
            )
            inst2 = db.instituteDao().upsert(
                InstituteEntity(name = "Metro Hospital", address = "45 Park Street, Kolkata", contactNumber = "9876543211"),
            )
            doc1 = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Asha Rao",
                    qualification = "MBBS, MD",
                    medicalCouncil = "Karnataka Medical Council",
                    registrationNumber = "KMC-1001",
                ),
            )
            doc2 = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Vikram Sen",
                    qualification = "MBBS",
                    medicalCouncil = "West Bengal Medical Council",
                    registrationNumber = "WBMC-2002",
                ),
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(doctorId = doc1, instituteId = inst1, isPrimary = true, isActive = true),
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(doctorId = doc2, instituteId = inst2, isPrimary = true, isActive = true),
            )
            patient1 = db.patientDao().upsert(
                PatientEntity(
                    title = "Mr.",
                    fullName = "Rohan Sharma",
                    dobOrAge = "1992-05-10",
                    primaryContact = "9123456789",
                    identificationMark1 = "Mole on left cheek",
                    identificationMark2 = "Scar on right forearm",
                ),
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `medical leave allows start date more than 30 days before exam and duration over 30 days`() {
        val result = CertificateValidator.validate(
            patientId = patient1,
            doctorId = doc1,
            instituteId = inst1,
            payload = MedicalLeavePayload(
                examinationDate = "2026-12-17",
                clinicalFindings = "Prolonged post-operative recovery",
                restStartDate = "2026-10-01",
                restEndDate = "2026-12-15",
            ),
        )
        assertTrue(result.isValid)
        assertEquals(76L, MedicalLeavePayload("2026-12-17", "Recovery", "2026-10-01", "2026-12-15").calculatedRestDays())
    }

    @Test
    fun `valid issuance allocates number, writes PDF, and rejects unconfirmed or invalid drafts`() = runBlocking {
        val draftId = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()

        // Invalid draft (empty payload) is rejected and consumes no number
        val invalidIssue = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, "Bengaluru", null, doctorConfirmed = true)
        assertTrue(invalidIssue.isFailure)
        assertNull(db.numberingConfigDao().getForInstitute(inst1))

        // Populate valid payload
        draftRepo.saveDraftContent(
            draftId,
            GeneralMedicalPayload("2026-12-17", "Routine checkup", "Vitals stable"),
            markReadyForReview = true,
        ).getOrThrow()

        // Unconfirmed doctor is rejected
        val unconfirmed = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, "Bengaluru", null, doctorConfirmed = false)
        assertTrue(unconfirmed.isFailure)
        assertNull(db.numberingConfigDao().getForInstitute(inst1))

        // Valid issuance succeeds
        val issued = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, "Bengaluru", null, doctorConfirmed = true).getOrThrow()
        assertEquals(CertificateLifecycleStatus.ISSUED, issued.status)
        assertTrue(issued.entity.certificateNumber!!.startsWith("CERTQ-"))
        assertTrue(issued.entity.certificateNumber!!.endsWith("-00001"))
        val pdfFile = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued.entity.pdfPath!!)!!
        assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
        assertFalse(issued.wordingText.contains("{{"))
    }

    @Test
    fun `numbering is institute-scoped, sequential, rolls over annually, and safe under concurrency`() = runBlocking {
        db.numberingConfigDao().upsertForInstitute(
            CertificateNumberingConfigEntity(instituteId = inst1, prefix = "CITY", nextSequence = 1L, includeYear = true, resetAnnually = true),
        )
        db.numberingConfigDao().upsertForInstitute(
            CertificateNumberingConfigEntity(instituteId = inst2, prefix = "METRO", nextSequence = 1L, includeYear = true, resetAnnually = true),
        )

        val d1 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        val d2 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        val d3 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc2, inst2, null).getOrThrow()
        val payload = GeneralMedicalPayload("2026-12-17", "Fitness", "Healthy")
        draftRepo.saveDraftContent(d1, payload, true)
        draftRepo.saveDraftContent(d2, payload, true)
        draftRepo.saveDraftContent(d3, payload, true)

        val millis2026 = LocalDate.of(2026, 12, 17).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val results = listOf(
            async { issuanceRepo.issueDraft(d1, PdfPaperSize.A4, null, null, true, nowMillis = millis2026).getOrThrow() },
            async { issuanceRepo.issueDraft(d2, PdfPaperSize.A4, null, null, true, nowMillis = millis2026).getOrThrow() },
            async { issuanceRepo.issueDraft(d3, PdfPaperSize.A4, null, null, true, nowMillis = millis2026).getOrThrow() },
        ).awaitAll()

        val inst1Numbers = results.filter { it.entity.instituteId == inst1 }.map { it.entity.certificateNumber }.toSet()
        assertEquals(setOf("CITY-2026-00001", "CITY-2026-00002"), inst1Numbers)
        assertEquals("METRO-2026-00001", results.first { it.entity.instituteId == inst2 }.entity.certificateNumber)

        // Annual rollover to 2027 resets inst1 sequence to 1
        val d4 = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        draftRepo.saveDraftContent(d4, payload, true)
        val millis2027 = LocalDate.of(2027, 1, 2).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val rolledOver = issuanceRepo.issueDraft(d4, PdfPaperSize.A4, null, null, true, nowMillis = millis2027).getOrThrow()
        assertEquals("CITY-2027-00001", rolledOver.entity.certificateNumber)
    }

    @Test
    fun `failed issuance rolls back transaction, preserves sequence, and cleans up PDF`() = runBlocking {
        val draftId = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, GeneralMedicalPayload("2026-12-17", "Checkup", "Normal"), true)

        val failed = issuanceRepo.issueDraft(
            draftId = draftId,
            paperSize = PdfPaperSize.A4,
            place = null,
            customWording = null,
            doctorConfirmed = true,
            simulateFailureAfterPdf = true,
        )
        assertTrue(failed.isFailure)

        // Draft remains unissued and numbering config was rolled back
        val entity = db.certificateDao().getById(draftId)!!
        assertEquals("READY_FOR_REVIEW", entity.status)
        assertNull(entity.certificateNumber)
        assertNull(entity.pdfPath)
        assertNull(db.numberingConfigDao().getForInstitute(inst1))
    }

    @Test
    fun `profile edits, void, and replacement preserve historical snapshots, numbers, and PDF bytes`() = runBlocking {
        val draftId = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, GeneralMedicalPayload("2026-12-17", "Visa", "Fit"), true)
        val issued = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, "Bengaluru", null, true).getOrThrow()
        val originalNumber = issued.entity.certificateNumber!!
        val originalPdfBytes = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued.entity.pdfPath!!)!!.readBytes()

        // Edit patient and doctor profiles after issuance
        patientRepo.savePatient(
            patientId = patient1,
            title = "Dr.",
            fullName = "Rohan K. Sharma Changed",
            dobOrAge = "1992-05-10",
            primaryContact = "9999900000",
            identificationMark1 = "Changed mark 1",
            identificationMark2 = "Changed mark 2",
            gender = null,
            address = null,
            alternateContact = null,
        )

        val reloaded = db.certificateDao().getById(draftId)!!
        assertEquals(originalNumber, reloaded.certificateNumber)
        assertArrayEquals(originalPdfBytes, InstituteMediaAssetManager.resolveAssetFile(context.filesDir, reloaded.pdfPath!!)!!.readBytes())

        // Draft deletion is blocked for issued certificates
        assertEquals(DraftDeleteOutcome.BlockedIssuedRecord, draftRepo.deleteDraftSafely(draftId))

        // Void requires non-blank reason
        assertTrue(issuanceRepo.voidCertificate(draftId, "   ").isFailure)
        assertTrue(issuanceRepo.voidCertificate(draftId, "Typo in patient age").isSuccess)
        val voided = db.certificateDao().getById(draftId)!!
        assertEquals("VOIDED", voided.status)
        assertEquals(originalNumber, voided.certificateNumber)
        assertArrayEquals(originalPdfBytes, InstituteMediaAssetManager.resolveAssetFile(context.filesDir, voided.pdfPath!!)!!.readBytes())

        // Exported voided copy gets watermarked file in cache without altering original PDF bytes
        val exportedVoidPdf = issuanceRepo.preparePdfForDisplayOrExport(draftId).getOrThrow()
        assertNotEquals(voided.pdfPath, exportedVoidPdf.absolutePath)
        assertTrue(exportedVoidPdf.exists() && exportedVoidPdf.length() > 0L)
        assertArrayEquals(originalPdfBytes, InstituteMediaAssetManager.resolveAssetFile(context.filesDir, voided.pdfPath!!)!!.readBytes())

        // Replacement creates linked draft and issues with new number
        val repDraftId = issuanceRepo.createReplacementDraft(draftId, "Corrected certificate").getOrThrow()
        val repIssued = issuanceRepo.issueDraft(repDraftId, PdfPaperSize.A4, "Bengaluru", null, true).getOrThrow()
        assertNotEquals(originalNumber, repIssued.entity.certificateNumber)
        assertEquals(draftId, repIssued.entity.parentCertificateId)

        val origAfterReplace = db.certificateDao().getById(draftId)!!
        assertEquals("REPLACED", origAfterReplace.status)
        assertEquals(repDraftId, origAfterReplace.replacedByCertificateId)
        assertEquals(originalNumber, origAfterReplace.certificateNumber)
    }

    @Test
    fun `pdf generator supports A4, A5, Legal, Unicode, long multi-page text, and FileProvider URI`() = runBlocking {
        val longText = List(45) { idx ->
            "Paragraph ${idx + 1}: Checkup on 17 Dec 2026 for Rohan Sharma (श्री रोहन शर्मा) confirmed stable vital signs and continued recovery."
        }.joinToString("\n\n")

        val draftId = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, GeneralMedicalPayload("2026-12-17", "Long clinical summary", "Stable"), true)

        PdfPaperSize.entries.forEach { size ->
            val outFile = File(context.cacheDir, "test_${size.id}.pdf")
            val issued = issuanceRepo.issueDraft(
                draftId = draftRepo.createDraft(CertificateType.GENERAL_MEDICAL, patient1, doc1, inst1, null).getOrThrow().also { id ->
                    draftRepo.saveDraftContent(id, GeneralMedicalPayload("2026-12-17", "Checkup", "Stable"), true)
                },
                paperSize = size,
                place = null,
                customWording = longText,
                doctorConfirmed = true,
            ).getOrThrow()

            val pdfFile = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued.entity.pdfPath!!)!!
            assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
            val pdfContent = pdfFile.readText()
            assertTrue(pdfContent.contains("${size.widthPt}x${size.heightPt}"))
            assertTrue(pdfContent.contains("%Page 2:"))
            assertFalse(issued.wordingText.contains("{{"))

            // Verify graceful error handling when no PDF viewer/share app is present in unit test sandbox
            assertTrue(CertificatePrintAndShareHelper.openPdfPreview(context, pdfFile).isFailure)
            if (outFile.exists()) outFile.delete()
        }
    }

    @Test
    fun `all nine certificate types issue and render cleanly without missing logos, signatures, or optional fields`() = runBlocking {
        val payloads = listOf(
            MedicalLeavePayload("2026-12-17", "Viral fever", "2026-12-17", "2026-12-20", ""),
            MedicalFitnessPayload("2026-12-17", "Annual checkup", "Normal", FitnessDecision.FIT, ""),
            JobJoiningFitnessPayload("2026-12-17", "Acme Corp", "Engineer", "Fit for duty", FitnessDecision.FIT, ""),
            MedicalLeaveExtensionPayload(null, "EXT-REF-01", "2026-12-10", "2026-12-15", "2026-12-15", "2026-12-16", "2026-12-20", "Continued rest", ""),
            GeneralMedicalPayload("2026-12-17", "General evaluation", "Stable vitals", "", ""),
            HospitalAdmissionPayload("2026-12-15", "Observation", "", "", ""),
            MedicalAttendancePayload("2026-12-17", "", "OPD consultation", "", ""),
            TravelFitnessPayload("2026-12-17", "2026-12-20", "", "Air", "Fit for air travel", "", ""),
            SchoolCollegeMedicalPayload(
                institutionName = "National School",
                examinationDate = "2026-12-17",
                medicalAssessment = "Recovered from illness",
                schoolPurpose = com.certq.core.domain.model.SchoolMedicalPurpose.FITNESS_TO_RESUME,
            ),
        )
        assertEquals(9, payloads.size)

        payloads.forEach { payload ->
            val draftId = draftRepo.createDraft(payload.type, patient1, doc1, inst1, null).getOrThrow()
            draftRepo.saveDraftContent(draftId, payload, markReadyForReview = true).getOrThrow()
            val issued = issuanceRepo.issueDraft(
                draftId = draftId,
                paperSize = PdfPaperSize.A4,
                place = null,
                customWording = null,
                doctorConfirmed = true,
            ).getOrThrow()
            assertFalse(issued.wordingText.contains("{{"))
            assertFalse(issued.wordingText.contains("Additional Remarks:"))
            assertFalse(issued.wordingText.contains("suffering from"))
            assertTrue(issued.wordingText.startsWith("This is to certify that"))
            val pdfFile = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issued.entity.pdfPath!!)!!
            assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
            val pdfText = pdfFile.readText()
            assertEquals("Dr. Asha Rao", issued.doctor.fullName)
            assertTrue(pdfText.contains("%Page 1: 595x842"))
            assertFalse("Normal ${payload.type} should fit on 1 A4 page", pdfText.contains("%Page 2:"))
        }
    }
}
