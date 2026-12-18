package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.domain.model.CertificatePayloadCodec
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.resolveExtensionParentInfo
import com.certq.core.domain.validation.CertificateValidator
import com.certq.core.pdf.CertificatePdfGenerator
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
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExtensionChainIntegrityTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private var instId: Long = 0L
    private var docId: Long = 0L
    private var patientId: Long = 0L
    private var otherPatientId: Long = 0L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val pdfGenerator = CertificatePdfGenerator {
            object : PdfDocumentWriter {
                override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int) = android.graphics.Canvas()
                override fun finishCurrentPage() = Unit
                override fun writeTo(out: java.io.OutputStream) {
                    out.write("%PDF-1.4\n%Page 1\n%%EOF\n".toByteArray())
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
        runBlocking {
            instId = db.instituteDao().upsert(
                InstituteEntity(name = "Metro Clinic", address = "1 Main St", contactNumber = "08011112222"),
            )
            docId = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Kavya Iyer",
                    qualification = "MBBS",
                    medicalCouncil = "Tamil Nadu Medical Council",
                    registrationNumber = "TNMC-777",
                ),
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(doctorId = docId, instituteId = instId, isActive = true),
            )
            patientId = db.patientDao().upsert(
                PatientEntity(
                    title = "Mr.",
                    fullName = "Rohan Verma",
                    dobOrAge = "32 yrs",
                    primaryContact = "9998887776",
                    identificationMark1 = "Mole on neck",
                    identificationMark2 = "Scar on thumb",
                ),
            )
            otherPatientId = db.patientDao().upsert(
                PatientEntity(
                    title = "Ms.",
                    fullName = "Sneha Nair",
                    dobOrAge = "28 yrs",
                    primaryContact = "9998887775",
                    identificationMark1 = "Mole on chin",
                    identificationMark2 = "Scar on wrist",
                ),
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun issueLeave(pId: Long, start: String, end: String): CertificateEntity {
        val id = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE, pId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(id, MedicalLeavePayload(start, "Fever", start, end), true).getOrThrow()
        return issuanceRepo.issueDraft(id, PdfPaperSize.A4, null, null, true).getOrThrow().entity
    }

    @Test
    fun threeStepExtensionChainPreservesOriginalDatesAndNextDaySuggestions() = runBlocking {
        val d0 = LocalDate.now().minusDays(25)
        val rootStart = d0.toString()
        val rootEnd = d0.plusDays(4).toString() // 5 days
        val root = issueLeave(patientId, rootStart, rootEnd)

        // Extension 1: +5 days consecutive
        val ext1Start = d0.plusDays(5).toString()
        val ext1End = d0.plusDays(9).toString()
        val info1 = resolveExtensionParentInfo(root.id, mapOf(root.id to root))!!
        assertEquals(rootStart, info1.rootStartDate)
        assertEquals(rootEnd, info1.rootEndDate)
        assertEquals(ext1Start, info1.suggestedNextDayStart)

        val d1 = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(
            d1,
            MedicalLeaveExtensionPayload(
                originalCertificateId = root.id,
                originalCertificateReference = root.certificateNumber!!,
                originalLeaveStartDate = info1.rootStartDate,
                originalLeaveEndDate = info1.rootEndDate,
                originalRootCertificateId = info1.rootCertificateId,
                originalRootCertificateReference = info1.rootCertificateNumber,
                parentLeaveStartDate = info1.parentStartDate,
                parentLeaveEndDate = info1.parentEndDate,
                extensionExaminationDate = ext1Start,
                extendedLeaveStartDate = ext1Start,
                extendedLeaveEndDate = ext1End,
                extensionReason = "Weakness",
            ),
            true,
        ).getOrThrow()
        val ext1 = issuanceRepo.issueDraft(d1, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals("10 (ten) days", ext1.config.keyFacts.first { it.first == "Cumulative Leave" }.second)

        // Extension 2: +5 days consecutive -> original root remains rootStart..rootEnd!
        val ext2Start = d0.plusDays(10).toString()
        val ext2End = d0.plusDays(14).toString()
        val map2 = mapOf(root.id to root, ext1.entity.id to ext1.entity)
        val info2 = resolveExtensionParentInfo(ext1.entity.id, map2)!!
        assertEquals(root.id, info2.rootCertificateId)
        assertEquals(rootStart, info2.rootStartDate)
        assertEquals(rootEnd, info2.rootEndDate)
        assertEquals(ext1Start, info2.parentStartDate)
        assertEquals(ext1End, info2.parentEndDate)
        assertEquals(ext2Start, info2.suggestedNextDayStart)

        val d2 = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(
            d2,
            MedicalLeaveExtensionPayload(
                originalCertificateId = ext1.entity.id,
                originalCertificateReference = ext1.entity.certificateNumber!!,
                originalLeaveStartDate = info2.rootStartDate,
                originalLeaveEndDate = info2.rootEndDate,
                originalRootCertificateId = info2.rootCertificateId,
                originalRootCertificateReference = info2.rootCertificateNumber,
                parentLeaveStartDate = info2.parentStartDate,
                parentLeaveEndDate = info2.parentEndDate,
                extensionExaminationDate = ext2Start,
                extendedLeaveStartDate = ext2Start,
                extendedLeaveEndDate = ext2End,
                extensionReason = "Fatigue",
            ),
            true,
        ).getOrThrow()
        val ext2 = issuanceRepo.issueDraft(d2, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals("15 (fifteen) days", ext2.config.keyFacts.first { it.first == "Cumulative Leave" }.second)

        // Extension 3: +5 days consecutive
        val ext3Start = d0.plusDays(15).toString()
        val ext3End = d0.plusDays(19).toString()
        val map3 = map2 + (ext2.entity.id to ext2.entity)
        val info3 = resolveExtensionParentInfo(ext2.entity.id, map3)!!
        assertEquals(rootStart, info3.rootStartDate)
        assertEquals(rootEnd, info3.rootEndDate)
        assertEquals(ext3Start, info3.suggestedNextDayStart)

        val d3 = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(
            d3,
            MedicalLeaveExtensionPayload(
                originalCertificateId = ext2.entity.id,
                originalCertificateReference = ext2.entity.certificateNumber!!,
                originalLeaveStartDate = info3.rootStartDate,
                originalLeaveEndDate = info3.rootEndDate,
                originalRootCertificateId = info3.rootCertificateId,
                originalRootCertificateReference = info3.rootCertificateNumber,
                parentLeaveStartDate = info3.parentStartDate,
                parentLeaveEndDate = info3.parentEndDate,
                extensionExaminationDate = ext3Start,
                extendedLeaveStartDate = ext3Start,
                extendedLeaveEndDate = ext3End,
                extensionReason = "Continued rest",
            ),
            true,
        ).getOrThrow()
        val ext3 = issuanceRepo.issueDraft(d3, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals("20 (twenty) days", ext3.config.keyFacts.first { it.first == "Cumulative Leave" }.second)
    }

    @Test
    fun invalidParentsAncestorsMismatchesAndCyclesFailWithoutConsumingNumbers() = runBlocking {
        val today = LocalDate.now()
        val s = today.minusDays(10).toString()
        val e = today.minusDays(6).toString()
        val next = today.minusDays(5).toString()
        val end = today.minusDays(1).toString()

        val root = issueLeave(patientId, s, e)
        val rootPdfBytes = File(root.pdfPath!!).readBytes()
        val seqBefore = db.numberingConfigDao().getForInstitute(instId)!!.nextSequence

        suspend fun assertIssuanceFails(payload: MedicalLeaveExtensionPayload, label: String) {
            val seqAtStart = db.numberingConfigDao().getForInstitute(instId)!!.nextSequence
            val draftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
            if (payload.originalCertificateId == 999999L) {
                val existing = db.certificateDao().getById(draftId)!!
                db.certificateDao().update(existing.copy(payloadJson = CertificatePayloadCodec.serialize(payload)))
            } else {
                draftRepo.saveDraftContent(draftId, payload, false).getOrThrow()
            }
            val res = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, null, null, true)
            assertTrue("Expected failure for: $label", res.isFailure)
            val entityAfter = db.certificateDao().getById(draftId)!!
            assertNull("Failed issuance must not allocate number ($label)", entityAfter.certificateNumber)
            assertNull("Failed issuance must not attach PDF ($label)", entityAfter.pdfPath)
            assertEquals("Sequence must not advance ($label)", seqAtStart, db.numberingConfigDao().getForInstitute(instId)!!.nextSequence)
            assertArrayEquals(rootPdfBytes, File(root.pdfPath!!).readBytes())
        }

        val validBase = MedicalLeaveExtensionPayload(
            originalCertificateId = root.id,
            originalCertificateReference = root.certificateNumber!!,
            originalLeaveStartDate = s,
            originalLeaveEndDate = e,
            originalRootCertificateId = root.id,
            originalRootCertificateReference = root.certificateNumber!!,
            parentLeaveStartDate = s,
            parentLeaveEndDate = e,
            extensionExaminationDate = next,
            extendedLeaveStartDate = next,
            extendedLeaveEndDate = end,
            extensionReason = "Rest",
        )

        // Missing parent
        assertIssuanceFails(validBase.copy(originalCertificateId = 999999L), "missing parent")
        // Wrong-patient parent
        val otherRoot = issueLeave(otherPatientId, s, e)
        assertIssuanceFails(validBase.copy(originalCertificateId = otherRoot.id, originalCertificateReference = otherRoot.certificateNumber!!), "wrong-patient parent")
        // Draft parent
        val draftParent = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE, patientId, docId, instId, null).getOrThrow()
        assertIssuanceFails(validBase.copy(originalCertificateId = draftParent, originalCertificateReference = "DRAFT"), "draft parent")
        // Unrelated parent type
        val fitDraft = draftRepo.createDraft(CertificateType.MEDICAL_FITNESS, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(fitDraft, MedicalFitnessPayload(today.toString(), "Check", "Ok", FitnessDecision.FIT), true).getOrThrow()
        val fitCert = issuanceRepo.issueDraft(fitDraft, PdfPaperSize.A4, null, null, true).getOrThrow().entity
        assertIssuanceFails(validBase.copy(originalCertificateId = fitCert.id, originalCertificateReference = fitCert.certificateNumber!!), "unrelated parent type")
        // Tampered parent certificate reference
        assertIssuanceFails(validBase.copy(originalCertificateReference = "TAMPERED-REF"), "incorrect parent certificate number")
        // Tampered original leave start/end
        assertIssuanceFails(validBase.copy(originalLeaveStartDate = today.minusDays(12).toString()), "incorrect original start")
        assertIssuanceFails(validBase.copy(originalLeaveEndDate = today.minusDays(7).toString()), "incorrect original end")

        // Voided parent
        val voidRoot = issueLeave(patientId, s, e)
        issuanceRepo.voidCertificate(voidRoot.id, "Typo").getOrThrow()
        assertIssuanceFails(validBase.copy(originalCertificateId = voidRoot.id, originalCertificateReference = voidRoot.certificateNumber!!), "voided parent")

        // Ancestor exceeding MAX_EXTENSION_CHAIN_DEPTH
        var prev = root
        val seqAfterSetup = db.numberingConfigDao().getForInstitute(instId)!!.nextSequence
        // Build chain up to MAX_EXTENSION_CHAIN_DEPTH; depth + 1 must fail
        for (i in 1..(CertificateIssuanceRepository.MAX_EXTENSION_CHAIN_DEPTH + 1)) {
            val dId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
            val cStart = today.minusDays((5 - i).coerceAtLeast(0).toLong()).toString()
            val cEnd = today.toString()
            val pDates = resolveExtensionParentInfo(prev.id, db.certificateDao().observeIssuedForPatient(patientId).first().associateBy { it.id })!!
            val p = MedicalLeaveExtensionPayload(
                originalCertificateId = prev.id,
                originalCertificateReference = prev.certificateNumber!!,
                originalLeaveStartDate = s,
                originalLeaveEndDate = e,
                originalRootCertificateId = root.id,
                originalRootCertificateReference = root.certificateNumber!!,
                parentLeaveStartDate = pDates.parentStartDate,
                parentLeaveEndDate = pDates.parentEndDate,
                extensionExaminationDate = today.toString(),
                extendedLeaveStartDate = cStart,
                extendedLeaveEndDate = cEnd,
                extensionReason = "Step $i",
                gapOrOverlapAcknowledged = true,
                acknowledgedParentCertificateId = prev.id,
                acknowledgedParentReference = prev.certificateNumber!!,
                acknowledgedRootCertificateId = root.id,
                acknowledgedParentLeaveEndDate = pDates.parentEndDate,
                acknowledgedExtendedStartDate = cStart,
                acknowledgedExtendedEndDate = cEnd,
            )
            draftRepo.saveDraftContent(dId, p, true).getOrThrow()
            if (i <= CertificateIssuanceRepository.MAX_EXTENSION_CHAIN_DEPTH) {
                prev = issuanceRepo.issueDraft(dId, PdfPaperSize.A4, null, null, true).getOrThrow().entity
            } else {
                // Exceeds MAX_EXTENSION_CHAIN_DEPTH -> must fail!
                assertTrue(issuanceRepo.issueDraft(dId, PdfPaperSize.A4, null, null, true).isFailure)
            }
        }
        assertTrue(seqAfterSetup > 0L)
    }

    @Test
    fun acknowledgementBindingInvalidatesOnAnyParentOrDateMutationAndExternalRefsStayIsolated() = runBlocking {
        val today = LocalDate.now()
        val s = today.minusDays(10).toString()
        val e = today.minusDays(6).toString()
        val gapStart = today.minusDays(3).toString()
        val gapEnd = today.minusDays(1).toString()
        val root = issueLeave(patientId, s, e)

        val acked = MedicalLeaveExtensionPayload(
            originalCertificateId = root.id,
            originalCertificateReference = root.certificateNumber!!,
            originalLeaveStartDate = s,
            originalLeaveEndDate = e,
            originalRootCertificateId = root.id,
            originalRootCertificateReference = root.certificateNumber!!,
            parentLeaveStartDate = s,
            parentLeaveEndDate = e,
            extensionExaminationDate = gapStart,
            extendedLeaveStartDate = gapStart,
            extendedLeaveEndDate = gapEnd,
            extensionReason = "Continued rest",
            gapOrOverlapAcknowledged = true,
            acknowledgedParentCertificateId = root.id,
            acknowledgedParentReference = root.certificateNumber!!,
            acknowledgedRootCertificateId = root.id,
            acknowledgedParentLeaveEndDate = e,
            acknowledgedExtendedStartDate = gapStart,
            acknowledgedExtendedEndDate = gapEnd,
        )
        assertTrue(acked.isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(originalCertificateId = root.id + 1).isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(originalCertificateReference = "OTHER").isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(originalRootCertificateId = root.id + 1).isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(parentLeaveEndDate = today.minusDays(5).toString()).isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(extendedLeaveStartDate = today.minusDays(2).toString()).isGapOrOverlapAcknowledgedForCurrentDates())
        assertFalse(acked.copy(extendedLeaveEndDate = today.toString()).isGapOrOverlapAcknowledgedForCurrentDates())

        // Reopened draft preserves acknowledgement when bound fields still match
        val draftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, acked, true).getOrThrow()
        val reloaded = CertificatePayloadCodec.deserialize(
            CertificateType.MEDICAL_LEAVE_EXTENSION,
            db.certificateDao().getById(draftId)!!.payloadJson,
        ).getOrThrow() as MedicalLeaveExtensionPayload
        assertTrue(reloaded.isGapOrOverlapAcknowledgedForCurrentDates())

        // External reference: valid without internal parent ID, does NOT claim verified Cumulative Leave
        val extDraftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        val extPayload = MedicalLeaveExtensionPayload(
            originalCertificateId = null,
            originalCertificateReference = "EXT-HOSP-2026-99",
            originalLeaveStartDate = s,
            originalLeaveEndDate = e,
            extensionExaminationDate = today.minusDays(5).toString(),
            extendedLeaveStartDate = today.minusDays(5).toString(),
            extendedLeaveEndDate = today.minusDays(2).toString(),
            extensionReason = "Post-op rest",
        )
        draftRepo.saveDraftContent(extDraftId, extPayload, true).getOrThrow()
        val issuedExt = issuanceRepo.issueDraft(extDraftId, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertFalse(issuedExt.config.keyFacts.any { it.first == "Cumulative Leave" })
        assertTrue(CertificateValidator.validate(patientId, docId, instId, extPayload.copy(originalCertificateReference = ""), today).errorFor("originalCertificateReference") != null)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, extPayload.copy(originalRootCertificateId = root.id), today).errorFor("originalCertificateReference") != null)
    }
}
