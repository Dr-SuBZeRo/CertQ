package com.certq.core.domain.model

import com.certq.core.domain.validation.ParsedDobOrAge
import com.certq.core.domain.validation.PatientDobAgeHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object CertificateWordingRenderer {
    private val displayDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun render(
        payload: CertificatePayload,
        patient: PatientSnapshot,
        institute: InstituteSnapshot,
        doctor: DoctorSnapshot? = null,
    ): String {
        val practitionerIntro = buildPractitionerIntro(doctor, institute)
        val patientDesc = buildPatientDescriptor(patient)

        val paragraphs = mutableListOf<String>()
        when (payload) {
            is MedicalLeavePayload -> {
                val condition = payload.clinicalFindings.trim().trimEnd('.')
                val days = payload.calculatedRestDays()
                val durationPhrase = if (days != null) "$days day(s)" else "the specified period"
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, identified by the identification marks mentioned below, was examined by me on " +
                    "${formatDate(payload.examinationDate)} ($condition). I consider that a period of absence from duty of " +
                    "$durationPhrase, with effect from ${formatDate(payload.restStartDate)} until ${formatDate(payload.restEndDate)}, " +
                    "is necessary for the restoration of the patient's health."
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is MedicalFitnessPayload -> {
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, identified by the identification marks mentioned below, was examined by me on " +
                    "${formatDate(payload.examinationDate)} for ${payload.examinationPurpose.trim().trimEnd('.')}."
                paragraphs += "Based on my clinical assessment (${payload.fitnessAssessment.trim().trimEnd('.')}), " +
                    "the patient is certified as: ${payload.fitnessDecision.label}."
                if (payload.remarksOrRestrictions.isNotBlank()) {
                    paragraphs += "Remarks / Restrictions: ${payload.remarksOrRestrictions.trim()}"
                }
            }
            is JobJoiningFitnessPayload -> {
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, identified by the identification marks mentioned below, was examined by me on " +
                    "${formatDate(payload.examinationDate)} in connection with joining ${payload.employerName.trim()} " +
                    "as ${payload.designation.trim()}."
                paragraphs += "Based on my occupational fitness assessment (${payload.fitnessAssessment.trim().trimEnd('.')}), " +
                    "the candidate is certified as: ${payload.fitnessDecision.label}."
                if (payload.remarksOrRestrictions.isNotBlank()) {
                    paragraphs += "Restrictions / Remarks: ${payload.remarksOrRestrictions.trim()}"
                }
            }
            is MedicalLeaveExtensionPayload -> {
                val days = payload.calculatedExtendedDays()
                val durationPhrase = if (days != null) "$days day(s)" else "the specified period"
                paragraphs += "In continuation of Medical Leave Certificate reference ${payload.originalCertificateReference.trim()} " +
                    "(original leave period: ${formatDate(payload.originalLeaveStartDate)} to ${formatDate(payload.originalLeaveEndDate)}), " +
                    "$practitionerIntro, hereby certify that $patientDesc, identified by the identification marks mentioned below, " +
                    "was re-examined by me on ${formatDate(payload.extensionExaminationDate)} " +
                    "(${payload.extensionReason.trim().trimEnd('.')})."
                paragraphs += "I consider that an extended period of absence from duty of $durationPhrase, " +
                    "with effect from ${formatDate(payload.extendedLeaveStartDate)} until ${formatDate(payload.extendedLeaveEndDate)}, " +
                    "is necessary for the restoration of the patient's health."
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is GeneralMedicalPayload -> {
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, identified by the identification marks mentioned below, was examined by me on " +
                    "${formatDate(payload.examinationDate)} for ${payload.certificatePurpose.trim().trimEnd('.')}."
                paragraphs += "Clinical Findings / Medical Information: ${payload.clinicalFindings.trim()}"
                if (payload.doctorRemarks.isNotBlank()) {
                    paragraphs += "Doctor's Remarks: ${payload.doctorRemarks.trim()}"
                }
                if (payload.additionalInfo.isNotBlank()) {
                    paragraphs += "Additional Information: ${payload.additionalInfo.trim()}"
                }
            }
            is HospitalAdmissionPayload -> {
                paragraphs += "$practitionerIntro, hereby certify that $patientDesc, identified by the identification marks " +
                    "mentioned below, was admitted to ${institute.name} on ${formatDate(payload.admissionDate)} " +
                    "for ${payload.admissionPurpose.trim().trimEnd('.')}."
                if (payload.hospitalDetails.isNotBlank()) {
                    paragraphs += "Hospital / Ward Details: ${payload.hospitalDetails.trim()}"
                }
                if (payload.dischargeDate.isNotBlank()) {
                    paragraphs += "Discharge Date: ${formatDate(payload.dischargeDate)}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is MedicalAttendancePayload -> {
                val rangeText = if (payload.attendanceEndDate.isNotBlank() &&
                    payload.attendanceEndDate.trim() != payload.attendanceStartDate.trim()
                ) {
                    "from ${formatDate(payload.attendanceStartDate)} to ${formatDate(payload.attendanceEndDate)}"
                } else {
                    "on ${formatDate(payload.attendanceStartDate)}"
                }
                val days = payload.calculatedAttendanceDays()
                val spanSuffix = if (days != null) " ($days day(s))" else ""
                paragraphs += "$practitionerIntro, hereby certify that $patientDesc, identified by the identification marks " +
                    "mentioned below, attended ${institute.name} $rangeText$spanSuffix for " +
                    "${payload.attendancePurpose.trim().trimEnd('.')}."
                if (payload.attendanceDetails.isNotBlank()) {
                    paragraphs += "Attendance Details: ${payload.attendanceDetails.trim()}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is TravelFitnessPayload -> {
                val travelRange = if (payload.travelEndDate.isNotBlank() &&
                    payload.travelEndDate.trim() != payload.travelStartDate.trim()
                ) {
                    "from ${formatDate(payload.travelStartDate)} to ${formatDate(payload.travelEndDate)}"
                } else {
                    "on ${formatDate(payload.travelStartDate)}"
                }
                val modePart = if (payload.travelMode.isNotBlank()) " by ${payload.travelMode.trim()}" else ""
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, identified by the identification marks mentioned below, was examined by me on " +
                    "${formatDate(payload.examinationDate)} regarding intended travel $travelRange$modePart."
                paragraphs += "Travel Fitness Assessment: ${payload.fitnessAssessment.trim()}"
                if (payload.travelRestrictions.isNotBlank()) {
                    paragraphs += "Travel Restrictions / Precautions: ${payload.travelRestrictions.trim()}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is SchoolCollegeMedicalPayload -> {
                val classPart = if (payload.classOrCourse.isNotBlank()) ", ${payload.classOrCourse.trim()}" else ""
                paragraphs += "$practitionerIntro, after careful personal examination of the case, hereby certify that " +
                    "$patientDesc, of ${payload.institutionName.trim()}$classPart, identified by the identification marks " +
                    "mentioned below, was examined by me on ${formatDate(payload.examinationDate)}."
                paragraphs += "Medical Assessment: ${payload.medicalAssessment.trim()}"
                if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                    val days = payload.calculatedAbsenceDays()
                    val daysSuffix = if (days != null) " ($days day(s), inclusive)" else ""
                    paragraphs += "Absence / Leave Period: ${formatDate(payload.absenceStartDate)} to " +
                        "${formatDate(payload.absenceEndDate)}$daysSuffix."
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    paragraphs += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
        }
        return paragraphs.joinToString("\n\n")
    }

    private fun buildPractitionerIntro(doctor: DoctorSnapshot?, institute: InstituteSnapshot): String {
        if (doctor == null) {
            return "I, the undersigned Registered Medical Practitioner, ${institute.name}"
        }
        val parts = buildList {
            add(doctor.fullName.trim())
            if (doctor.qualification.isNotBlank()) add(doctor.qualification.trim())
            if (!doctor.specialization.isNullOrBlank()) add(doctor.specialization.trim())
            add(institute.name.trim())
        }
        return "I, ${parts.joinToString(", ")}"
    }

    private fun buildPatientDescriptor(patient: PatientSnapshot): String {
        val name = "${patient.title} ${patient.fullName}".trim()
        val ageOrDob = when (val parsed = PatientDobAgeHelper.parse(patient.dobOrAge)) {
            is ParsedDobOrAge.DateOfBirth -> {
                val age = PatientDobAgeHelper.calculateAgeYears(parsed.date)
                if (age != null) "$age yrs" else "DOB ${parsed.date.format(displayDateFmt)}"
            }
            is ParsedDobOrAge.AgeAtRegistration -> "${parsed.years} yrs"
            is ParsedDobOrAge.RawLegacy -> parsed.value
            null -> ""
        }
        val demoParts = listOfNotNull(
            patient.gender?.trim()?.takeIf { it.isNotEmpty() },
            ageOrDob.takeIf { it.isNotEmpty() },
        )
        return if (demoParts.isNotEmpty()) {
            "$name (${demoParts.joinToString(" / ")})"
        } else {
            name
        }
    }

    fun formatDate(iso: String): String {
        val trimmed = iso.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE).format(displayDateFmt)
        }.getOrElse { trimmed }
    }
}
