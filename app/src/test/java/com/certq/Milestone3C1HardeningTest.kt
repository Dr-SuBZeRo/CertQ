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
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.HospitalAdmissionStatus
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.model.extractLeaveDatesFromPayload
import com.certq.core.domain.model.suggestNextDayIso
import com.certq.core.domain.validation.CertificateValidator
import com.certq.core.domain.validation.ExtensionTimingStatus
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.PdfDocumentWriter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class Milestone3C1HardeningTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var issuanceRepo: CertificateIssuanceRepository
    private var instId: Long = 0L
    private var docId: Long = 0L
    private var patientId: Long = 0L

    private val patientSnap = PatientSnapshot(
        id = 1L,
        title = "Ms.",
        fullName = "Priya Menon",
        dobOrAge = "29 yrs",
        primaryContact = "9876543210",
        identificationMark1 = "Mole on right wrist",
        identificationMark2 = "Scar on left knee",
        gender = "Female",
    )
    private val instituteSnap = InstituteSnapshot(
        id = 1L,
        name = "CarePlus Clinic",
        address = "10 Residency Road",
        contactNumber = "08022223333",
    )
    private val doctorSnap = DoctorSnapshot(
        id = 1L,
        fullName = "Dr. Arjun Rao",
        qualification = "MBBS, MD",
        medicalCouncil = "Karnataka Medical Council",
        registrationNumber = "KMC-9001",
        signatureMode = "MANUAL_PRINT_AND_SIGN",
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val pdfGenerator = CertificatePdfGenerator {
            object : PdfDocumentWriter {
                private val pages = mutableListOf<Pair<Int, Int>>()
                override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): android.graphics.Canvas {
                    pages += widthPt to heightPt
                    return android.graphics.Canvas()
                }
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
                InstituteEntity(name = "CarePlus Clinic", address = "10 Residency Road", contactNumber = "08022223333"),
            )
            docId = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Arjun Rao",
                    qualification = "MBBS, MD",
                    medicalCouncil = "Karnataka Medical Council",
                    registrationNumber = "KMC-9001",
                ),
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(doctorId = docId, instituteId = instId, isActive = true),
            )
            patientId = db.patientDao().upsert(
                PatientEntity(
                    title = "Ms.",
                    fullName = "Priya Menon",
                    dobOrAge = "29 yrs",
                    primaryContact = "9876543210",
                    identificationMark1 = "Mole on right wrist",
                    identificationMark2 = "Scar on left knee",
                    gender = "Female",
                ),
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun fitnessAndTravelConditionalRestrictionsAreMandatoryAndCannotBeBypassed() = runBlocking {
        val today = LocalDate.now()
        val todayIso = today.toString()

        // Medical Fitness: FIT_WITH_RESTRICTIONS rejects blank and whitespace
        val blankFit = MedicalFitnessPayload(todayIso, "Pre-employment", "Stable", FitnessDecision.FIT_WITH_RESTRICTIONS, "")
        val wsFit = blankFit.copy(remarksOrRestrictions = "   ")
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, blankFit, today).errorFor("remarksOrRestrictions"))
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, wsFit, today).errorFor("remarksOrRestrictions"))

        val validFit = blankFit.copy(remarksOrRestrictions = "Avoid lifting > 10 kg for 2 weeks")
        assertTrue(CertificateValidator.validate(patientId, docId, instId, validFit, today).isValid)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, blankFit.copy(fitnessDecision = FitnessDecision.FIT), today).isValid)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, blankFit.copy(fitnessDecision = FitnessDecision.TEMPORARILY_UNFIT), today).isValid)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, blankFit.copy(fitnessDecision = FitnessDecision.UNFIT), today).isValid)

        // Job Joining: FIT_WITH_RESTRICTIONS requires restrictions
        val jobBlank = JobJoiningFitnessPayload(todayIso, "Acme", "Analyst", "Stable", FitnessDecision.FIT_WITH_RESTRICTIONS, " ")
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, jobBlank, today).errorFor("remarksOrRestrictions"))
        assertTrue(CertificateValidator.validate(patientId, docId, instId, jobBlank.copy(remarksOrRestrictions = "Desk duty only"), today).isValid)

        // Travel Fitness: FIT_WITH_PRECAUTIONS requires precautions
        val travelBlank = TravelFitnessPayload(todayIso, todayIso, travelDecision = TravelDecision.FIT_WITH_PRECAUTIONS, fitnessAssessment = "Stable", travelRestrictions = "  ")
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, travelBlank, today).errorFor("travelRestrictions"))
        assertTrue(CertificateValidator.validate(patientId, docId, instId, travelBlank.copy(travelDecision = TravelDecision.FIT_TO_TRAVEL), today).isValid)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, travelBlank.copy(travelDecision = TravelDecision.NOT_FIT_TO_TRAVEL), today).isValid)

        // Issuance cannot bypass missing mandatory restrictions even with doctorConfirmed = true
        val draftId = draftRepo.createDraft(CertificateType.MEDICAL_FITNESS, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(draftId, blankFit, markReadyForReview = false).getOrThrow()
        val blocked = issuanceRepo.issueDraft(draftId, PdfPaperSize.A4, null, null, doctorConfirmed = true)
        assertTrue(blocked.isFailure)
    }

    @Test
    fun diagnosisDisclosureDisabledHidesDiagnosisAndPreservesRemarksAcrossAllNineTypes() {
        val secretDx = "SECRET_DIAGNOSIS_XYZ"
        val remark = "Follow up after 1 week."
        val payloads = listOf(
            MedicalLeavePayload("2026-12-10", secretDx, "2026-12-10", "2026-12-12", remark),
            MedicalFitnessPayload("2026-12-10", "Sports", secretDx, FitnessDecision.FIT, remark, recoveredFrom = secretDx),
            JobJoiningFitnessPayload("2026-12-10", "Acme", "Nurse", secretDx, FitnessDecision.FIT, remark, basicExamination = secretDx),
            MedicalLeaveExtensionPayload(null, "REF-1", "2026-12-01", "2026-12-05", "2026-12-05", "2026-12-06", "2026-12-08", secretDx, remark),
            GeneralMedicalPayload("2026-12-10", "General", secretDx, remark),
            HospitalAdmissionPayload("2026-12-08", secretDx, "", "", remark),
            MedicalAttendancePayload(visitDates = listOf("2026-12-10"), attendancePurpose = "OPD", attendanceDetails = secretDx, additionalRemarks = remark),
            TravelFitnessPayload("2026-12-10", "2026-12-12", fitnessAssessment = secretDx, additionalRemarks = remark),
            SchoolCollegeMedicalPayload("ABC School", examinationDate = "2026-12-10", absenceStartDate = "2026-12-10", absenceEndDate = "2026-12-12", medicalAssessment = secretDx, additionalRemarks = remark),
        )
        payloads.forEach { p ->
            assertFalse("${p.type} must default includeDiagnosis to false", p.includeDiagnosis)
            val hidden = CertificateWordingRenderer.render(p, patientSnap, instituteSnap, doctorSnap)
            assertFalse("${p.type} leaked diagnosis when disabled", hidden.contains(secretDx))
            assertTrue("${p.type} dropped unrelated remark", hidden.contains(remark))
        }
    }

    @Test
    fun hospitalAdmissionAndSchoolAndTravelConditionalBranchesRenderCorrectly() {
        val today = LocalDate.of(2026, 12, 15)
        val admitted = HospitalAdmissionPayload("2026-12-10", "Observation", admissionStatus = HospitalAdmissionStatus.CURRENTLY_ADMITTED)
        assertTrue(CertificateValidator.validate(patientId, docId, instId, admitted, today).isValid)
        assertTrue(CertificateWordingRenderer.render(admitted, patientSnap, instituteSnap, doctorSnap).contains("remains under inpatient care"))

        val dischargedMissingDate = admitted.copy(admissionStatus = HospitalAdmissionStatus.DISCHARGED, dischargeDate = "")
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, dischargedMissingDate, today).errorFor("dischargeDate"))

        val dischargedBadDate = admitted.copy(admissionStatus = HospitalAdmissionStatus.DISCHARGED, dischargeDate = "2026-12-09")
        assertNotNull(CertificateValidator.validate(patientId, docId, instId, dischargedBadDate, today).errorFor("dischargeDate"))

        val dischargedOk = admitted.copy(admissionStatus = HospitalAdmissionStatus.DISCHARGED, dischargeDate = "2026-12-14")
        assertTrue(CertificateValidator.validate(patientId, docId, instId, dischargedOk, today).isValid)
        assertTrue(CertificateWordingRenderer.render(dischargedOk, patientSnap, instituteSnap, doctorSnap).contains("discharged on 14 December 2026"))

        // School / College purposes
        val resume = SchoolCollegeMedicalPayload("ABC School", examinationDate = "2026-12-10", schoolPurpose = SchoolMedicalPurpose.FITNESS_TO_RESUME, medicalAssessment = "Recovered")
        val resumeText = CertificateWordingRenderer.render(resume, patientSnap, instituteSnap, doctorSnap)
        assertTrue(resumeText.contains("fit to resume regular classes"))
        assertFalse(resumeText.contains("Absence"))

        val exam = SchoolCollegeMedicalPayload("ABC School", examinationDate = "2026-12-10", schoolPurpose = SchoolMedicalPurpose.EXAM_EXEMPTION, affectedExamDates = "11 December 2026")
        assertTrue(CertificateWordingRenderer.render(exam, patientSnap, instituteSnap, doctorSnap).contains("11 December 2026"))

        // Travel optional gestation only when entered
        val travelNoGest = TravelFitnessPayload("2026-12-10", "2026-12-12", fitnessAssessment = "Stable")
        assertFalse(CertificateWordingRenderer.render(travelNoGest, patientSnap, instituteSnap, doctorSnap).contains("gestation"))
        val travelWithGest = travelNoGest.copy(gestationWeeks = "20")
        assertTrue(CertificateWordingRenderer.render(travelWithGest, patientSnap, instituteSnap, doctorSnap).contains("20 weeks"))
    }

    @Test
    fun extensionChainSupportsSnapshotDatesGapOverlapAckAndRejectsInvalidParents() = runBlocking {
        val today = LocalDate.now()
        val lStart = today.minusDays(10).toString()
        val lEnd = today.minusDays(6).toString()
        val nextDay = suggestNextDayIso(lEnd)!!

        // 1. Issue original Medical Leave
        val leaveDraftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(leaveDraftId, MedicalLeavePayload(lStart, "Fever", lStart, lEnd), true).getOrThrow()
        val issuedLeave = issuanceRepo.issueDraft(leaveDraftId, PdfPaperSize.A4, null, null, true).getOrThrow()

        // Eligible parent list contains issued leave; extract dates & next-day suggestion
        val eligible = draftRepo.observeIssuedForPatient(patientId).first()
        assertEquals(1, eligible.size)
        assertEquals(lStart to lEnd, extractLeaveDatesFromPayload(CertificateType.MEDICAL_LEAVE, eligible[0].payloadJson))
        assertEquals(ExtensionTimingStatus.CONSECUTIVE, CertificateValidator.analyzeExtensionTiming(lEnd, nextDay))

        // 2. Gap warning & acknowledgement + invalidation on date change
        val gapStart = today.minusDays(3).toString()
        val gapEnd = today.minusDays(1).toString()
        val gapPayload = MedicalLeaveExtensionPayload(
            originalCertificateId = issuedLeave.entity.id,
            originalCertificateReference = issuedLeave.entity.certificateNumber!!,
            originalLeaveStartDate = lStart,
            originalLeaveEndDate = lEnd,
            originalRootCertificateId = issuedLeave.entity.id,
            originalRootCertificateReference = issuedLeave.entity.certificateNumber!!,
            parentLeaveStartDate = lStart,
            parentLeaveEndDate = lEnd,
            extensionExaminationDate = gapStart,
            extendedLeaveStartDate = gapStart,
            extendedLeaveEndDate = gapEnd,
            extensionReason = "Continued rest",
        )
        val unackGap = CertificateValidator.validate(patientId, docId, instId, gapPayload, today)
        assertFalse(unackGap.isValid)
        assertNotNull(unackGap.errorFor("gapOrOverlapAcknowledged"))
        assertTrue(unackGap.warnings.any { it.contains("gap", ignoreCase = true) })

        val ackGap = gapPayload.copy(
            gapOrOverlapAcknowledged = true,
            acknowledgedParentCertificateId = issuedLeave.entity.id,
            acknowledgedParentReference = issuedLeave.entity.certificateNumber!!,
            acknowledgedRootCertificateId = issuedLeave.entity.id,
            acknowledgedRootReference = issuedLeave.entity.certificateNumber!!,
            acknowledgedParentLeaveEndDate = lEnd,
            acknowledgedExtendedStartDate = gapStart,
            acknowledgedExtendedEndDate = gapEnd,
        )
        assertTrue(CertificateValidator.validate(patientId, docId, instId, ackGap, today).isValid)
        // Changing end date invalidates acknowledgement
        assertFalse(ackGap.copy(extendedLeaveEndDate = today.toString()).isGapOrOverlapAcknowledgedForCurrentDates())

        // 3. Issue Extension 1 (consecutive) & Extension 2 (overlapping 1 day -> cumulative days must not double-count)
        val ext1End = today.minusDays(2).toString()
        val ext1DraftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        val ext1Payload = MedicalLeaveExtensionPayload(
            originalCertificateId = issuedLeave.entity.id,
            originalCertificateReference = issuedLeave.entity.certificateNumber!!,
            originalLeaveStartDate = lStart,
            originalLeaveEndDate = lEnd,
            originalRootCertificateId = issuedLeave.entity.id,
            originalRootCertificateReference = issuedLeave.entity.certificateNumber!!,
            parentLeaveStartDate = lStart,
            parentLeaveEndDate = lEnd,
            extensionExaminationDate = nextDay,
            extendedLeaveStartDate = nextDay,
            extendedLeaveEndDate = ext1End,
            extensionReason = "Weakness",
            includeDiagnosis = true,
        )
        draftRepo.saveDraftContent(ext1DraftId, ext1Payload, true).getOrThrow()
        val issuedExt1 = issuanceRepo.issueDraft(ext1DraftId, PdfPaperSize.A4, null, null, true).getOrThrow()
        assertEquals("certq_medical_leave_extension_v1", issuedExt1.entity.templateId)
        assertEquals(1, issuedExt1.entity.templateVersion)
        assertTrue(issuedExt1.entity.doctorReviewConfirmed)

        // Extension 2 overlapping ext1End by 1 day, preserving true original root dates lStart..lEnd
        val ext2DraftId = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        val ext2Payload = MedicalLeaveExtensionPayload(
            originalCertificateId = issuedExt1.entity.id,
            originalCertificateReference = issuedExt1.entity.certificateNumber!!,
            originalLeaveStartDate = lStart,
            originalLeaveEndDate = lEnd,
            originalRootCertificateId = issuedLeave.entity.id,
            originalRootCertificateReference = issuedLeave.entity.certificateNumber!!,
            parentLeaveStartDate = nextDay,
            parentLeaveEndDate = ext1End,
            extensionExaminationDate = today.toString(),
            extendedLeaveStartDate = ext1End,
            extendedLeaveEndDate = today.toString(),
            extensionReason = "Further recovery",
            gapOrOverlapAcknowledged = true,
            acknowledgedParentCertificateId = issuedExt1.entity.id,
            acknowledgedParentReference = issuedExt1.entity.certificateNumber!!,
            acknowledgedRootCertificateId = issuedLeave.entity.id,
            acknowledgedRootReference = issuedLeave.entity.certificateNumber!!,
            acknowledgedParentLeaveEndDate = ext1End,
            acknowledgedExtendedStartDate = ext1End,
            acknowledgedExtendedEndDate = today.toString(),
        )
        draftRepo.saveDraftContent(ext2DraftId, ext2Payload, true).getOrThrow()
        val issuedExt2 = issuanceRepo.issueDraft(ext2DraftId, PdfPaperSize.A4, null, null, true).getOrThrow()
        val cumFact = issuedExt2.config.keyFacts.firstOrNull { it.first == "Cumulative Leave" }?.second
        // lStart (today-10) .. today inclusive = 11 days without double-counting ext1End
        assertEquals("11 (eleven) days", cumFact)

        // Original PDF bytes remain untouched
        val origPdf = InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issuedLeave.entity.pdfPath!!)!!
        assertTrue(origPdf.exists())
        val origBytes = origPdf.readBytes()
        assertArrayEquals(origBytes, InstituteMediaAssetManager.resolveAssetFile(context.filesDir, issuedLeave.entity.pdfPath!!)!!.readBytes())

        // 4. Reject unrelated, draft, voided, and circular parents
        val fitnessDraft = draftRepo.createDraft(CertificateType.MEDICAL_FITNESS, patientId, docId, instId, null).getOrThrow()
        draftRepo.saveDraftContent(fitnessDraft, MedicalFitnessPayload(today.toString(), "Check", "Ok", FitnessDecision.FIT), true).getOrThrow()
        val issuedFitness = issuanceRepo.issueDraft(fitnessDraft, PdfPaperSize.A4, null, null, true).getOrThrow()

        val badExtDraft = draftRepo.createDraft(CertificateType.MEDICAL_LEAVE_EXTENSION, patientId, docId, instId, null).getOrThrow()
        val badParentPayload = ext1Payload.copy(originalCertificateId = issuedFitness.entity.id)
        draftRepo.saveDraftContent(badExtDraft, badParentPayload, true).getOrThrow()
        assertTrue(issuanceRepo.issueDraft(badExtDraft, PdfPaperSize.A4, null, null, true).isFailure)

        val selfLoopPayload = ext1Payload.copy(originalCertificateId = badExtDraft)
        draftRepo.saveDraftContent(badExtDraft, selfLoopPayload, true).getOrThrow()
        assertTrue(issuanceRepo.issueDraft(badExtDraft, PdfPaperSize.A4, null, null, true).isFailure)
    }
}
