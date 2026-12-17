package com.certq.core.domain.model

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
    ): String {
        val patientIdentity = buildString {
            append("${patient.title} ${patient.fullName}".trim())
            append(" (${PatientDobAgeHelper.formatDisplay(patient.dobOrAge)})")
            append(", bearing identification marks (1) ${patient.identificationMark1}")
            append(" and (2) ${patient.identificationMark2}")
        }

        val lines = mutableListOf<String>()
        when (payload) {
            is MedicalLeavePayload -> {
                lines += "This is to certify that $patientIdentity, was clinically examined on ${formatDate(payload.examinationDate)}."
                lines += "Clinical Findings / Medical Reason: ${payload.clinicalFindings.trim()}"
                val days = payload.calculatedRestDays()
                val daysSuffix = if (days != null) " ($days day(s), inclusive)" else ""
                lines += "Based on the clinical examination, medical rest / leave of absence is recommended from ${formatDate(payload.restStartDate)} to ${formatDate(payload.restEndDate)}$daysSuffix."
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is MedicalFitnessPayload -> {
                lines += "This is to certify that $patientIdentity, was clinically examined on ${formatDate(payload.examinationDate)} for ${payload.examinationPurpose.trim()}."
                lines += "Clinical Assessment: ${payload.fitnessAssessment.trim()}"
                lines += "Fitness Decision: ${payload.fitnessDecision.label}"
                if (payload.remarksOrRestrictions.isNotBlank()) {
                    lines += "Remarks / Restrictions: ${payload.remarksOrRestrictions.trim()}"
                }
            }
            is JobJoiningFitnessPayload -> {
                lines += "This is to certify that $patientIdentity, was clinically examined on ${formatDate(payload.examinationDate)} in connection with joining ${payload.employerName.trim()} as ${payload.designation.trim()}."
                lines += "Occupational Fitness Assessment: ${payload.fitnessAssessment.trim()}"
                lines += "Fitness Decision: ${payload.fitnessDecision.label}"
                if (payload.remarksOrRestrictions.isNotBlank()) {
                    lines += "Restrictions / Remarks: ${payload.remarksOrRestrictions.trim()}"
                }
            }
            is MedicalLeaveExtensionPayload -> {
                lines += "In continuation of Medical Leave Certificate reference ${payload.originalCertificateReference.trim()} (original leave period: ${formatDate(payload.originalLeaveStartDate)} to ${formatDate(payload.originalLeaveEndDate)}), $patientIdentity, was re-examined on ${formatDate(payload.extensionExaminationDate)}."
                lines += "Clinical Reason for Extension: ${payload.extensionReason.trim()}"
                val days = payload.calculatedExtendedDays()
                val daysSuffix = if (days != null) " ($days day(s), inclusive)" else ""
                lines += "Extended medical rest / leave is recommended from ${formatDate(payload.extendedLeaveStartDate)} to ${formatDate(payload.extendedLeaveEndDate)}$daysSuffix."
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is GeneralMedicalPayload -> {
                lines += "This is to certify that $patientIdentity, was clinically examined on ${formatDate(payload.examinationDate)} for ${payload.certificatePurpose.trim()}."
                lines += "Clinical Findings / Medical Information: ${payload.clinicalFindings.trim()}"
                if (payload.doctorRemarks.isNotBlank()) {
                    lines += "Doctor's Remarks: ${payload.doctorRemarks.trim()}"
                }
                if (payload.additionalInfo.isNotBlank()) {
                    lines += "Additional Information: ${payload.additionalInfo.trim()}"
                }
            }
            is HospitalAdmissionPayload -> {
                lines += "This is to certify that $patientIdentity, was admitted to ${institute.name} on ${formatDate(payload.admissionDate)}."
                lines += "Admission Purpose / Reason: ${payload.admissionPurpose.trim()}"
                if (payload.hospitalDetails.isNotBlank()) {
                    lines += "Hospital / Ward Details: ${payload.hospitalDetails.trim()}"
                }
                if (payload.dischargeDate.isNotBlank()) {
                    lines += "Discharge Date: ${formatDate(payload.dischargeDate)}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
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
                lines += "This is to certify that $patientIdentity, attended ${institute.name} $rangeText$spanSuffix for ${payload.attendancePurpose.trim()}."
                if (payload.attendanceDetails.isNotBlank()) {
                    lines += "Attendance Details: ${payload.attendanceDetails.trim()}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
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
                lines += "This is to certify that $patientIdentity, was clinically examined on ${formatDate(payload.examinationDate)} regarding intended travel $travelRange."
                if (payload.travelMode.isNotBlank()) {
                    lines += "Intended Mode of Travel: ${payload.travelMode.trim()}"
                }
                lines += "Clinical Travel Assessment: ${payload.fitnessAssessment.trim()}"
                if (payload.travelRestrictions.isNotBlank()) {
                    lines += "Travel Restrictions / Precautions: ${payload.travelRestrictions.trim()}"
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
            is SchoolCollegeMedicalPayload -> {
                val classSuffix = if (payload.classOrCourse.isNotBlank()) ", ${payload.classOrCourse.trim()}" else ""
                lines += "This is to certify that $patientIdentity, of ${payload.institutionName.trim()}$classSuffix, was clinically examined on ${formatDate(payload.examinationDate)}."
                lines += "Medical Assessment: ${payload.medicalAssessment.trim()}"
                if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                    val days = payload.calculatedAbsenceDays()
                    val daysSuffix = if (days != null) " ($days day(s), inclusive)" else ""
                    lines += "Absence / Leave Period: ${formatDate(payload.absenceStartDate)} to ${formatDate(payload.absenceEndDate)}$daysSuffix."
                }
                if (payload.additionalRemarks.isNotBlank()) {
                    lines += "Additional Remarks: ${payload.additionalRemarks.trim()}"
                }
            }
        }
        return lines.joinToString("\n\n")
    }

    fun formatDate(iso: String): String {
        val trimmed = iso.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE).format(displayDateFmt)
        }.getOrElse { trimmed }
    }
}
