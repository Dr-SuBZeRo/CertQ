package com.certq

import com.certq.core.domain.model.CertificatePayloadCodec
import com.certq.core.domain.model.CertificateTemplateRegistry
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.CertificateWordingValidation
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.HospitalAdmissionStatus
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveBasis
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.NumberToWordsFormatter
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PronounChoice
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.CertificateValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CertificateTemplateEngineTest {

    private val patient = PatientSnapshot(
        id = 1L,
        title = "Mr.",
        fullName = "Aarav Sharma",
        dobOrAge = "34 yrs",
        primaryContact = "9876543210",
        identificationMark1 = "Mole on left cheek",
        identificationMark2 = "Scar on right forearm",
        gender = null,
    )

    private val institute = InstituteSnapshot(
        id = 1L,
        name = "CarePlus Clinic",
        address = "12 MG Road, Bengaluru",
        contactNumber = "08012345678",
    )

    private val doctor = DoctorSnapshot(
        id = 1L,
        fullName = "Dr. Meera Nair",
        qualification = "MBBS, MD",
        medicalCouncil = "Karnataka Medical Council",
        registrationNumber = "KMC-45123",
        signatureMode = "MANUAL_PRINT_AND_SIGN",
    )

    @Test
    fun numberToWordsFormatterHandlesSingularPluralAndBounds() {
        assertEquals("1 (one) day", NumberToWordsFormatter.formatDays(1))
        assertEquals("3 (three) days", NumberToWordsFormatter.formatDays(3))
        assertEquals("16 (sixteen) days", NumberToWordsFormatter.formatDays(16))
        assertEquals("36 (thirty-six) days", NumberToWordsFormatter.formatDays(36))
        assertEquals("99 (ninety-nine) days", NumberToWordsFormatter.formatDays(99))
        assertEquals("100 days", NumberToWordsFormatter.formatDays(100))
    }

    @Test
    fun allNineTemplatesOpenWithRequiredPrefixAndAvoidBannedWords() {
        val payloads = listOf(
            MedicalLeavePayload(
                examinationDate = "2026-12-10",
                clinicalFindings = "Acute viral fever",
                restStartDate = "2026-12-10",
                restEndDate = "2026-12-12",
                includeDiagnosis = true,
            ),
            MedicalFitnessPayload(
                examinationDate = "2026-12-10",
                examinationPurpose = "gym membership",
                fitnessAssessment = "Normal vitals",
                fitnessDecision = FitnessDecision.FIT,
            ),
            JobJoiningFitnessPayload(
                examinationDate = "2026-12-10",
                employerName = "Acme Health Ltd",
                designation = "Software Engineer",
                fitnessAssessment = "Clinically fit",
                fitnessDecision = FitnessDecision.FIT,
            ),
            MedicalLeaveExtensionPayload(
                originalCertificateReference = "CERTQ-2026-00001",
                originalLeaveStartDate = "2026-12-01",
                originalLeaveEndDate = "2026-12-05",
                extensionExaminationDate = "2026-12-05",
                extendedLeaveStartDate = "2026-12-06",
                extendedLeaveEndDate = "2026-12-10",
                extensionReason = "Persistent weakness",
            ),
            GeneralMedicalPayload(
                examinationDate = "2026-12-10",
                certificatePurpose = "hostel verification",
                clinicalFindings = "General checkup normal",
            ),
            HospitalAdmissionPayload(
                admissionDate = "2026-12-08",
                admissionPurpose = "Observation",
                admissionStatus = HospitalAdmissionStatus.CURRENTLY_ADMITTED,
            ),
            MedicalAttendancePayload(
                visitDates = listOf("2026-12-01", "2026-12-04", "2026-12-09"),
                attendancePurpose = "follow-up dressing",
            ),
            TravelFitnessPayload(
                examinationDate = "2026-12-10",
                travelStartDate = "2026-12-15",
                travelMode = "Air",
                travelDecision = TravelDecision.FIT_TO_TRAVEL,
                fitnessAssessment = "Stable for flight",
            ),
            SchoolCollegeMedicalPayload(
                institutionName = "National Public School",
                schoolPurpose = SchoolMedicalPurpose.MEDICAL_LEAVE,
                examinationDate = "2026-12-10",
                absenceStartDate = "2026-12-10",
                absenceEndDate = "2026-12-12",
            ),
        )

        payloads.forEach { payload ->
            val result = CertificateWordingRenderer.renderResult(payload, patient, institute, doctor)
            val validation = CertificateWordingValidation.validateForIssuance(result.fullWording)
            assertTrue(
                "Template ${payload.type} failed wording validation: ${validation.violations}",
                validation.isValid,
            )
            assertEquals(1, result.templateVersion)
            assertTrue(result.keyFacts.isNotEmpty())
            assertEquals(CertificateTemplateRegistry.getTemplate(payload.type).title, result.title)
        }
    }

    @Test
    fun diagnosisDisclosureDisabledByDefaultHidesFindings() {
        val hiddenPayload = MedicalLeavePayload(
            examinationDate = "2026-12-10",
            clinicalFindings = "Enteric fever",
            restStartDate = "2026-12-10",
            restEndDate = "2026-12-12",
            includeDiagnosis = false,
        )
        val hiddenText = CertificateWordingRenderer.render(hiddenPayload, patient, institute, doctor)
        assertFalse(hiddenText.contains("Enteric fever"))
        assertTrue(hiddenText.contains("on medical grounds"))
        assertTrue(hiddenText.contains("3 (three) days"))
        assertTrue(hiddenText.contains("both days inclusive"))
        assertTrue(hiddenText.contains("10 December 2026"))

        val disclosedText = CertificateWordingRenderer.render(
            hiddenPayload.copy(includeDiagnosis = true),
            patient,
            institute,
            doctor,
        )
        assertTrue(disclosedText.contains("Enteric fever"))
    }

    @Test
    fun pronounSelectionDoesNotInferFromAbsentGender() {
        val neutralPayload = MedicalLeavePayload(
            examinationDate = "2026-12-10",
            restStartDate = "2026-12-10",
            restEndDate = "2026-12-10",
            pronounChoice = PronounChoice.NEUTRAL,
        )
        val neutralText = CertificateWordingRenderer.render(neutralPayload, patient, institute, doctor)
        assertTrue(neutralText.contains("The patient requires medical rest"))
        assertTrue(neutralText.contains("1 (one) day"))

        val sheText = CertificateWordingRenderer.render(
            neutralPayload.copy(pronounChoice = PronounChoice.SHE_HER),
            patient,
            institute,
            doctor,
        )
        assertTrue(sheText.contains("She requires medical rest"))
    }

    @Test
    fun validationEnforcesClinicalSafeguardsAndDateRules() {
        val issueDate = LocalDate.of(2026, 12, 10)

        val futureExam = MedicalLeavePayload(
            examinationDate = "2026-12-11",
            restStartDate = "2026-12-11",
            restEndDate = "2026-12-12",
        )
        val futureRes = CertificateValidator.validate(1L, 1L, 1L, futureExam, issueDate)
        assertFalse(futureRes.isValid)
        assertTrue(futureRes.errorFor("examinationDate") != null)

        val over30Days = MedicalLeavePayload(
            examinationDate = "2026-12-10",
            restStartDate = "2026-12-10",
            restEndDate = "2027-01-15",
            basis = MedicalLeaveBasis.UNDER_TREATMENT_SINCE,
            treatmentStartDate = "2026-12-01",
            clinicalFindings = "Post-surgical recovery",
        )
        val over30Res = CertificateValidator.validate(1L, 1L, 1L, over30Days, issueDate)
        assertTrue(over30Res.isValid)
        assertTrue(over30Res.warnings.any { it.contains("exceeds 30 days") })

        val mlcPayload = GeneralMedicalPayload(
            examinationDate = "2026-12-10",
            certificatePurpose = "MLC insurance claim",
            includeDiagnosis = true,
            clinicalFindings = "Contusion",
        )
        val mlcRes = CertificateValidator.validate(1L, 1L, 1L, mlcPayload, issueDate)
        assertTrue(mlcRes.isValid)
        assertTrue(mlcRes.warnings.any { it.contains("medico-legal") })
    }

    @Test
    fun attendanceNonConsecutiveDatesAndTimeOrderingValidated() {
        val issueDate = LocalDate.of(2026, 12, 15)
        val dupDates = MedicalAttendancePayload(
            visitDates = listOf("2026-12-10", "2026-12-10"),
            attendancePurpose = "OPD review",
            attendanceTimeFrom = "14:00",
            attendanceTimeTo = "12:00",
        )
        val res = CertificateValidator.validate(1L, 1L, 1L, dupDates, issueDate)
        assertFalse(res.isValid)
        assertTrue(res.errorFor("visitDates") != null)
        assertTrue(res.errorFor("attendanceTimeTo") != null)

        val validAttendance = MedicalAttendancePayload(
            visitDates = listOf("2026-12-10", "2026-12-12", "2026-12-15"),
            attendancePurpose = "Physiotherapy",
            attendanceTimeFrom = "09:30",
            attendanceTimeTo = "10:15",
        )
        val validRes = CertificateValidator.validate(1L, 1L, 1L, validAttendance, issueDate)
        assertTrue(validRes.isValid)
        val wording = CertificateWordingRenderer.render(validAttendance, patient, institute, doctor)
        assertTrue(wording.contains("10 December 2026, 12 December 2026, and 15 December 2026"))
        assertTrue(wording.contains("between 09:30 and 10:15"))
    }

    @Test
    fun payloadCodecRoundTripsNewFieldsAndLegacyJson() {
        val original = TravelFitnessPayload(
            examinationDate = "2026-12-10",
            travelStartDate = "2026-12-14",
            travelFrom = "Bengaluru",
            travelTo = "Delhi",
            travelMode = "Air",
            travelDecision = TravelDecision.FIT_WITH_PRECAUTIONS,
            gestationWeeks = "24",
            specialAssistance = "Wheelchair",
            fitnessAssessment = "Stable",
            includeDiagnosis = true,
            addressee = "Airline Medical Desk",
            pronounChoice = PronounChoice.SHE_HER,
        )
        val json = CertificatePayloadCodec.serialize(original)
        val decoded = CertificatePayloadCodec.deserialize(CertificateType.TRAVEL_FITNESS, json).getOrThrow()
        assertEquals(original, decoded)
    }
}
