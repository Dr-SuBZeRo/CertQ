package com.certq.core.domain.validation

import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.TravelFitnessPayload
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class CertificateValidationResult(
    val associationError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
) {
    val isValid: Boolean
        get() = associationError == null && fieldErrors.isEmpty()

    fun errorFor(field: String): String? = fieldErrors[field]
}

object CertificateValidator {
    private const val MAX_SHORT_TEXT = 200
    private const val MAX_LONG_TEXT = 2000

    fun validate(
        patientId: Long?,
        doctorId: Long?,
        instituteId: Long?,
        payload: CertificatePayload,
    ): CertificateValidationResult {
        val associationError = when {
            patientId == null || patientId <= 0L -> "A valid patient must be associated with this draft."
            instituteId == null || instituteId <= 0L -> "A valid institute must be associated with this draft."
            doctorId == null || doctorId <= 0L -> "A valid doctor must be associated with this draft."
            else -> null
        }

        val errors = mutableMapOf<String, String>()
        when (payload) {
            is MedicalLeavePayload -> validateMedicalLeave(payload, errors)
            is MedicalFitnessPayload -> validateMedicalFitness(payload, errors)
            is JobJoiningFitnessPayload -> validateJobJoining(payload, errors)
            is MedicalLeaveExtensionPayload -> validateLeaveExtension(payload, errors)
            is GeneralMedicalPayload -> validateGeneralMedical(payload, errors)
            is HospitalAdmissionPayload -> validateHospitalAdmission(payload, errors)
            is MedicalAttendancePayload -> validateMedicalAttendance(payload, errors)
            is TravelFitnessPayload -> validateTravelFitness(payload, errors)
            is SchoolCollegeMedicalPayload -> validateSchoolCollege(payload, errors)
        }

        return CertificateValidationResult(
            associationError = associationError,
            fieldErrors = errors,
        )
    }

    private fun validateMedicalLeave(p: MedicalLeavePayload, errors: MutableMap<String, String>) {
        val examDate = parseDate(p.examinationDate, "examinationDate", "Clinical examination date is required.", errors)
        requireText(p.clinicalFindings, "clinicalFindings", "Clinical findings or medical reason is required.", MAX_LONG_TEXT, errors)
        val start = parseDate(p.restStartDate, "restStartDate", "Recommended rest start date is required.", errors)
        val end = parseDate(p.restEndDate, "restEndDate", "Recommended rest end date is required.", errors)
        if (start != null && end != null && end.isBefore(start)) {
            errors["restEndDate"] = "Rest end date cannot precede rest start date."
        }
        if (examDate != null && start != null && start.isBefore(examDate.minusDays(30))) {
            errors["restStartDate"] = "Rest start date is too far before examination date."
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateMedicalFitness(p: MedicalFitnessPayload, errors: MutableMap<String, String>) {
        parseDate(p.examinationDate, "examinationDate", "Examination date is required.", errors)
        requireText(p.examinationPurpose, "examinationPurpose", "Examination purpose is required.", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        if (p.fitnessDecision == FitnessDecision.UNSELECTED) {
            errors["fitnessDecision"] = "Doctor must explicitly select a fitness decision."
        }
        checkMaxLength(p.remarksOrRestrictions, "remarksOrRestrictions", MAX_LONG_TEXT, errors)
    }

    private fun validateJobJoining(p: JobJoiningFitnessPayload, errors: MutableMap<String, String>) {
        parseDate(p.examinationDate, "examinationDate", "Examination date is required.", errors)
        requireText(p.employerName, "employerName", "Employer or organisation name is required.", MAX_SHORT_TEXT, errors)
        requireText(p.designation, "designation", "Designation or job role is required.", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        if (p.fitnessDecision == FitnessDecision.UNSELECTED) {
            errors["fitnessDecision"] = "Doctor must explicitly select a fitness decision."
        }
        checkMaxLength(p.remarksOrRestrictions, "remarksOrRestrictions", MAX_LONG_TEXT, errors)
    }

    private fun validateLeaveExtension(p: MedicalLeaveExtensionPayload, errors: MutableMap<String, String>) {
        val hasIdRef = p.originalCertificateId != null && p.originalCertificateId > 0L
        val hasTextRef = p.originalCertificateReference.trim().isNotEmpty()
        if (!hasIdRef && !hasTextRef) {
            errors["originalCertificateReference"] = "Select or enter the original certificate reference."
        }
        checkMaxLength(p.originalCertificateReference, "originalCertificateReference", MAX_SHORT_TEXT, errors)
        val origStart = parseDate(p.originalLeaveStartDate, "originalLeaveStartDate", "Original leave start date is required.", errors)
        val origEnd = parseDate(p.originalLeaveEndDate, "originalLeaveEndDate", "Original leave end date is required.", errors)
        if (origStart != null && origEnd != null && origEnd.isBefore(origStart)) {
            errors["originalLeaveEndDate"] = "Original leave end date cannot precede start date."
        }
        parseDate(p.extensionExaminationDate, "extensionExaminationDate", "Extension examination date is required.", errors)
        val extStart = parseDate(p.extendedLeaveStartDate, "extendedLeaveStartDate", "Extended leave start date is required.", errors)
        val extEnd = parseDate(p.extendedLeaveEndDate, "extendedLeaveEndDate", "Extended leave end date is required.", errors)
        if (extStart != null && extEnd != null && extEnd.isBefore(extStart)) {
            errors["extendedLeaveEndDate"] = "Extended leave end date cannot precede start date."
        }
        if (origEnd != null && extStart != null && extStart.isBefore(origEnd)) {
            errors["extendedLeaveStartDate"] = "Extended leave start date cannot precede original leave end date."
        }
        requireText(p.extensionReason, "extensionReason", "Reason for extension is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateGeneralMedical(p: GeneralMedicalPayload, errors: MutableMap<String, String>) {
        parseDate(p.examinationDate, "examinationDate", "Examination date is required.", errors)
        requireText(p.certificatePurpose, "certificatePurpose", "Certificate purpose is required.", MAX_SHORT_TEXT, errors)
        requireText(p.clinicalFindings, "clinicalFindings", "Relevant findings or medical information is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.doctorRemarks, "doctorRemarks", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalInfo, "additionalInfo", MAX_LONG_TEXT, errors)
    }

    private fun validateHospitalAdmission(p: HospitalAdmissionPayload, errors: MutableMap<String, String>) {
        val admission = parseDate(p.admissionDate, "admissionDate", "Admission date is required.", errors)
        requireText(p.admissionPurpose, "admissionPurpose", "Admission purpose or reason is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.hospitalDetails, "hospitalDetails", MAX_LONG_TEXT, errors)
        if (p.dischargeDate.trim().isNotEmpty()) {
            val discharge = parseDate(p.dischargeDate, "dischargeDate", "Enter discharge date in YYYY-MM-DD format.", errors)
            if (admission != null && discharge != null && discharge.isBefore(admission)) {
                errors["dischargeDate"] = "Discharge date cannot precede admission date."
            }
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateMedicalAttendance(p: MedicalAttendancePayload, errors: MutableMap<String, String>) {
        val start = parseDate(p.attendanceStartDate, "attendanceStartDate", "Attendance date is required.", errors)
        if (p.attendanceEndDate.trim().isNotEmpty()) {
            val end = parseDate(p.attendanceEndDate, "attendanceEndDate", "Enter attendance end date in YYYY-MM-DD format.", errors)
            if (start != null && end != null && end.isBefore(start)) {
                errors["attendanceEndDate"] = "Attendance end date cannot precede start date."
            }
        }
        requireText(p.attendancePurpose, "attendancePurpose", "Examination or attendance purpose is required.", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.attendanceDetails, "attendanceDetails", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateTravelFitness(p: TravelFitnessPayload, errors: MutableMap<String, String>) {
        parseDate(p.examinationDate, "examinationDate", "Examination date is required.", errors)
        val start = parseDate(p.travelStartDate, "travelStartDate", "Intended travel date is required.", errors)
        if (p.travelEndDate.trim().isNotEmpty()) {
            val end = parseDate(p.travelEndDate, "travelEndDate", "Enter travel end date in YYYY-MM-DD format.", errors)
            if (start != null && end != null && end.isBefore(start)) {
                errors["travelEndDate"] = "Travel end date cannot precede travel start date."
            }
        }
        checkMaxLength(p.travelMode, "travelMode", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.travelRestrictions, "travelRestrictions", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateSchoolCollege(p: SchoolCollegeMedicalPayload, errors: MutableMap<String, String>) {
        requireText(p.institutionName, "institutionName", "School or college name is required.", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.classOrCourse, "classOrCourse", MAX_SHORT_TEXT, errors)
        parseDate(p.examinationDate, "examinationDate", "Examination date is required.", errors)
        val hasStart = p.absenceStartDate.trim().isNotEmpty()
        val hasEnd = p.absenceEndDate.trim().isNotEmpty()
        if (hasStart || hasEnd) {
            val start = parseDate(p.absenceStartDate, "absenceStartDate", "Absence start date is required when specifying a period.", errors)
            val end = parseDate(p.absenceEndDate, "absenceEndDate", "Absence end date is required when specifying a period.", errors)
            if (start != null && end != null && end.isBefore(start)) {
                errors["absenceEndDate"] = "Absence end date cannot precede start date."
            }
        }
        requireText(p.medicalAssessment, "medicalAssessment", "Medical assessment is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun parseDate(
        raw: String,
        key: String,
        requiredMsg: String,
        errors: MutableMap<String, String>,
    ): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            errors[key] = requiredMsg
            return null
        }
        return try {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: DateTimeParseException) {
            errors[key] = "Use YYYY-MM-DD date format."
            null
        }
    }

    private fun requireText(
        raw: String,
        key: String,
        requiredMsg: String,
        maxLen: Int,
        errors: MutableMap<String, String>,
    ) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            errors[key] = requiredMsg
        } else if (trimmed.length > maxLen) {
            errors[key] = "Must be $maxLen characters or fewer."
        }
    }

    private fun checkMaxLength(
        raw: String,
        key: String,
        maxLen: Int,
        errors: MutableMap<String, String>,
    ) {
        if (raw.trim().length > maxLen) {
            errors[key] = "Must be $maxLen characters or fewer."
        }
    }
}
