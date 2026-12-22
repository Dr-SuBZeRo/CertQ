package com.certq

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DoctorNameFormatter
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
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.core.pdf.InstituteAssetKind
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.PdfDocumentWriter
import com.certq.core.pdf.PdfGenerationRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CertificateExperienceRefinementTest {

    @Test
    fun `DoctorNameFormatter normalizes Dr prefix without mutating stored entity`() {
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName("Siva Kumar"))
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName("Dr. Siva Kumar"))
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName("DR. Siva Kumar"))
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName("Dr Siva Kumar"))
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName("  Dr.Siva Kumar  "))
        assertEquals("", DoctorNameFormatter.formatDisplayName("   "))

        val stored = DoctorEntity(
            fullName = "Siva Kumar",
            qualification = "MBBS",
            medicalCouncil = "TNMC",
            registrationNumber = "TN-12345",
        )
        assertEquals("Dr. Siva Kumar", DoctorNameFormatter.formatDisplayName(stored.fullName))
        assertEquals("Siva Kumar", stored.fullName)
    }

    @Test
    fun `PatientSnapshot captures guardian and relationship across all types and SchoolCollege wording uses it`() {
        val fatherPatient = PatientEntity(
            id = 1L,
            title = "Master",
            fullName = "Arun Kumar",
            dobOrAge = "2012-06-15",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on cheek",
            identificationMark2 = "Scar on arm",
            relativeName = "Ramesh Kumar",
            relationshipType = "FATHER",
        )
        val snap = PatientSnapshot.fromEntity(fatherPatient)
        val roundTripped = PatientSnapshot.fromJson(snap.toJson())!!
        assertEquals("Ramesh Kumar", roundTripped.relativeName)
        assertEquals("Father", roundTripped.resolvedRelationshipLabel())

        val otherPatient = fatherPatient.copy(
            relativeName = "Lakshmi Devi",
            relationshipType = "OTHER",
            customRelationship = "Aunt",
        )
        assertEquals("Aunt", PatientSnapshot.fromEntity(otherPatient).resolvedRelationshipLabel())

        val noGuardian = fatherPatient.copy(relativeName = null, relationshipType = null)
        assertNull(PatientSnapshot.fromEntity(noGuardian).resolvedRelationshipLabel())

        val payload = SchoolCollegeMedicalPayload(
            institutionName = "ABC Higher Secondary School",
            classOrCourse = "Grade 10",
            examinationDate = "2026-12-22",
            absenceStartDate = "2026-12-22",
            absenceEndDate = "2026-12-24",
        )
        val wording = CertificateWordingRenderer.renderResult(
            payload = payload,
            patient = roundTripped,
            institute = InstituteSnapshot(1L, "SS Clinic", "Chennai", "9000000000"),
            doctor = DoctorSnapshot(1L, "Siva Kumar", "MBBS", null, "TNMC", "TN-12345", null, "MANUAL"),
        )
        assertTrue(wording.fullWording.contains("Father: Ramesh Kumar."))
    }

    @Test
    fun `PDF generation succeeds across all nine certificate types and preserves transparent PNG alpha`() {
        val context: Context = ApplicationProvider.getApplicationContext()

        // Create a 64x64 transparent PNG with an opaque center square
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        for (x in 20 until 44) {
            for (y in 20 until 44) {
                bmp.setPixel(x, y, Color.BLUE)
            }
        }
        val pngBytes = ByteArrayOutputStream().apply {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, this)
        }.toByteArray()
        bmp.recycle()

        val relLogoPath = InstituteMediaAssetManager.importFromBytes(context, pngBytes, InstituteAssetKind.LOGO).getOrThrow()
        val decodedLogo = InstituteMediaAssetManager.decodeThumbnail(
            InstituteMediaAssetManager.resolveAssetFile(context.filesDir, relLogoPath)!!.absolutePath,
        )!!
        assertEquals(0, Color.alpha(decodedLogo.getPixel(0, 0)))
        assertEquals(255, Color.alpha(decodedLogo.getPixel(32, 32)))
        decodedLogo.recycle()

        val payloads = listOf(
            CertificateType.MEDICAL_LEAVE to MedicalLeavePayload("2026-12-22", restStartDate = "2026-12-22", restEndDate = "2026-12-24"),
            CertificateType.MEDICAL_FITNESS to MedicalFitnessPayload("2026-12-22", "General fitness assessment", "Fit", FitnessDecision.FIT),
            CertificateType.JOB_JOINING_FITNESS to JobJoiningFitnessPayload("2026-12-22", "ABC Tech", "Engineer", fitnessAssessment = "Fit", fitnessDecision = FitnessDecision.FIT),
            CertificateType.MEDICAL_LEAVE_EXTENSION to MedicalLeaveExtensionPayload(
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
                extensionReason = "Continued rest",
            ),
            CertificateType.GENERAL_MEDICAL to GeneralMedicalPayload("2026-12-22", "General purpose", "Clinical summary"),
            CertificateType.HOSPITAL_ADMISSION to HospitalAdmissionPayload("2026-12-22", admissionPurpose = "Inpatient care"),
            CertificateType.MEDICAL_ATTENDANCE to MedicalAttendancePayload("2026-12-22", visitDates = listOf("2026-12-22"), attendancePurpose = "Consultation"),
            CertificateType.TRAVEL_FITNESS to TravelFitnessPayload("2026-12-22", "2026-12-25", travelDecision = TravelDecision.FIT_TO_TRAVEL, fitnessAssessment = "Fit to travel"),
            CertificateType.SCHOOL_COLLEGE_MEDICAL to SchoolCollegeMedicalPayload("ABC School", "Grade 10", "2026-12-22", "2026-12-22", "2026-12-24"),
        )

        val patient = PatientSnapshot(
            id = 5L,
            title = "Mr.",
            fullName = "Vikram Rao",
            dobOrAge = "1996-06-15",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on right arm",
            gender = "Male",
            address = "12 MG Road, Chennai",
            relativeName = "Suresh Rao",
            relationshipType = "FATHER",
        )
        val doctor = DoctorSnapshot(
            id = 2L,
            fullName = "Siva Kumar",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncil = "TNMC",
            registrationNumber = "TN-12345",
            signatureMode = "MANUAL_PRINT_AND_SIGN",
        )
        val institute = InstituteSnapshot(
            id = 1L,
            name = "SS Clinic",
            address = "Chennai",
            contactNumber = "9000000000",
            logoPath = relLogoPath,
            letterheadId = LetterheadDesign.HOSPITAL_PROFESSIONAL.id,
        )
        val issueMillis = LocalDate.of(2026, 12, 22)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val generator = CertificatePdfGenerator {
            object : PdfDocumentWriter {
                override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): Canvas = Canvas()
                override fun finishCurrentPage() = Unit
                override fun writeTo(outputStream: OutputStream) {
                    outputStream.write("%PDF-1.4\n".toByteArray())
                }
                override fun close() = Unit
            }
        }

        payloads.forEachIndexed { idx, (type, payload) ->
            val wording = CertificateWordingRenderer.renderResult(payload, patient, institute, doctor)
            val outFile = File(context.cacheDir, "test_cert_$idx.pdf")
            val (_, trace) = generator.generateToFileWithTrace(
                request = PdfGenerationRequest(
                    certificateNumber = "CERTQ-2026-0000${idx + 1}",
                    certificateType = type,
                    issuedAtMillis = issueMillis,
                    paperSize = PdfPaperSize.A4,
                    wordingText = wording.fullWording,
                    payload = payload,
                    patient = patient,
                    doctor = doctor,
                    institute = institute,
                    department = null,
                    config = IssuanceConfigSnapshot(
                        allocatedNumber = "CERTQ-2026-0000${idx + 1}",
                        prefix = "CERTQ",
                        includeYear = true,
                        resetAnnually = true,
                        paperSize = "A4",
                        logoAssetSnapshotPath = relLogoPath,
                    ),
                    assetBaseDir = context.filesDir,
                ),
                outputFile = outFile,
            ).getOrThrow()
            assertTrue(trace.pages.isNotEmpty())
            assertTrue(trace.usedLogo)
            assertNotNull(trace.logoAspectRect)
        }
    }
}
