package com.certq.core.domain.validation

import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.HospitalAdmissionStatus
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveBasis
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SchoolMedicalPurpose
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

enum class ExtensionTimingStatus {
    CONSECUTIVE,
    GAP,
    OVERLAP,
    UNKNOWN,
}

data class CertificateValidationResult(
    val associationError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val warnings: List<String> = emptyList(),
) {
    val isValid: Boolean
        get() = associationError == null && fieldErrors.isEmpty()

    fun errorFor(field: String): String? = fieldErrors[field]
}

object CertificateValidator {
    private const val MAX_SHORT_TEXT = 200
    private const val MAX_LONG_TEXT = 2000
    private val SENSITIVE_STATUTORY_REGEX = Regex(
        """\b(mlc|medico[- ]?legal|police|disability|insurance|claim|compensation)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun validate(
        patientId: Long?,
        doctorId: Long?,
        instituteId: Long?,
        payload: CertificatePayload,
        issueDate: LocalDate = LocalDate.now(),
    ): CertificateValidationResult {
        val associationError = when {
            patientId == null || patientId <= 0L -> "A valid patient must be associated with this draft."
            instituteId == null || instituteId <= 0L -> "A valid institute must be associated with this draft."
            doctorId == null || doctorId <= 0L -> "A valid doctor must be associated with this draft."
            else -> null
        }

        val errors = mutableMapOf<String, String>()
        val warnings = mutableListOf<String>()

        checkMaxLength(payload.addressee, "addressee", MAX_SHORT_TEXT, errors)

        when (payload) {
            is MedicalLeavePayload -> validateMedicalLeave(payload, issueDate, errors, warnings)
            is MedicalFitnessPayload -> validateMedicalFitness(payload, issueDate, errors)
            is JobJoiningFitnessPayload -> validateJobJoining(payload, issueDate, errors)
            is MedicalLeaveExtensionPayload -> validateLeaveExtension(payload, issueDate, errors, warnings)
            is GeneralMedicalPayload -> validateGeneralMedical(payload, issueDate, errors)
            is HospitalAdmissionPayload -> validateHospitalAdmission(payload, issueDate, errors)
            is MedicalAttendancePayload -> validateMedicalAttendance(payload, issueDate, errors)
            is TravelFitnessPayload -> validateTravelFitness(payload, issueDate, errors)
            is SchoolCollegeMedicalPayload -> validateSchoolCollege(payload, issueDate, errors)
        }

        if (containsStatutoryKeywords(payload)) {
            warnings += "Caution: This draft mentions medico-legal, disability, or insurance terms. Ensure any required statutory or institutional format is followed."
        }

        return CertificateValidationResult(
            associationError = associationError,
            fieldErrors = errors,
            warnings = warnings,
        )
    }

    private fun validateMedicalLeave(
        p: MedicalLeavePayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
        warnings: MutableList<String>,
    ) {
        val examDate = parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Clinical examination date is required.",
            maxDate = issueDate,
            futureMsg = "Clinical examination date cannot be after the issue date.",
            errors = errors,
        )
        if (p.basis == MedicalLeaveBasis.UNDER_TREATMENT_SINCE) {
            val treatStart = parseDate(
                p.treatmentStartDate,
                "treatmentStartDate",
                "Treatment start date is required for retrospective care.",
                errors,
            )
            if (treatStart != null && examDate != null && treatStart.isAfter(examDate)) {
                errors["treatmentStartDate"] = "Treatment start date cannot be after examination date."
            }
        }
        if (p.includeDiagnosis) {
            requireText(
                p.clinicalFindings,
                "clinicalFindings",
                "Clinical findings or medical reason is required when diagnosis disclosure is enabled.",
                MAX_LONG_TEXT,
                errors,
            )
        } else {
            checkMaxLength(p.clinicalFindings, "clinicalFindings", MAX_LONG_TEXT, errors)
        }
        val start = parseDate(p.restStartDate, "restStartDate", "Recommended rest start date is required.", errors)
        val end = parseDate(p.restEndDate, "restEndDate", "Recommended rest end date is required.", errors)
        if (start != null && end != null && end.isBefore(start)) {
            errors["restEndDate"] = "Rest end date cannot precede rest start date."
        }
        val days = p.calculatedRestDays()
        if (days != null && days > 30L) {
            warnings += "The recommended leave period exceeds 30 days. Please review the clinical justification and any applicable employer or institutional requirements before issuing."
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateMedicalFitness(
        p: MedicalFitnessPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Examination date is required.",
            maxDate = issueDate,
            futureMsg = "Examination date cannot be after the issue date.",
            errors = errors,
        )
        requireText(p.examinationPurpose, "examinationPurpose", "Examination purpose is required.", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        if (p.fitnessDecision == FitnessDecision.UNSELECTED) {
            errors["fitnessDecision"] = "Doctor must explicitly select a fitness decision."
        }
        checkMaxLength(p.recoveredFrom, "recoveredFrom", MAX_SHORT_TEXT, errors)
        if (p.reviewDate.trim().isNotEmpty()) {
            parseDate(p.reviewDate, "reviewDate", "Use YYYY-MM-DD date format.", errors)
        }
        if (p.validUntil.trim().isNotEmpty()) {
            parseDate(p.validUntil, "validUntil", "Use YYYY-MM-DD date format.", errors)
        }
        if (p.fitnessDecision == FitnessDecision.FIT_WITH_RESTRICTIONS) {
            requireText(
                p.remarksOrRestrictions,
                "remarksOrRestrictions",
                "Restrictions or explanation is required when Fit with Restrictions is selected.",
                MAX_LONG_TEXT,
                errors,
            )
        } else {
            checkMaxLength(p.remarksOrRestrictions, "remarksOrRestrictions", MAX_LONG_TEXT, errors)
        }
    }

    private fun validateJobJoining(
        p: JobJoiningFitnessPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Examination date is required.",
            maxDate = issueDate,
            futureMsg = "Examination date cannot be after the issue date.",
            errors = errors,
        )
        requireText(p.employerName, "employerName", "Employer or organisation name is required.", MAX_SHORT_TEXT, errors)
        requireText(p.designation, "designation", "Designation or job role is required.", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        if (p.fitnessDecision == FitnessDecision.UNSELECTED) {
            errors["fitnessDecision"] = "Doctor must explicitly select a fitness decision."
        }
        checkMaxLength(p.jobNature, "jobNature", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.basicExamination, "basicExamination", MAX_LONG_TEXT, errors)
        checkMaxLength(p.doctorOpinion, "doctorOpinion", MAX_LONG_TEXT, errors)
        if (p.fitnessDecision == FitnessDecision.FIT_WITH_RESTRICTIONS) {
            requireText(
                p.remarksOrRestrictions,
                "remarksOrRestrictions",
                "Restrictions or explanation is required when Fit with Restrictions is selected.",
                MAX_LONG_TEXT,
                errors,
            )
        } else {
            checkMaxLength(p.remarksOrRestrictions, "remarksOrRestrictions", MAX_LONG_TEXT, errors)
        }
    }

    private fun validateLeaveExtension(
        p: MedicalLeaveExtensionPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
        warnings: MutableList<String>,
    ) {
        val hasIdRef = p.originalCertificateId != null && p.originalCertificateId > 0L
        val hasTextRef = p.originalCertificateReference.trim().isNotEmpty()
        if (!hasIdRef && !hasTextRef) {
            errors["originalCertificateReference"] = "Select or enter the original certificate reference."
        }
        if (hasIdRef) {
            if (!hasTextRef) {
                errors["originalCertificateReference"] = "Parent certificate number is required for an internal extension."
            }
            if (p.originalRootCertificateId == null || p.originalRootCertificateId <= 0L) {
                errors["originalRootCertificateId"] = "Original root Medical Leave certificate ID is required."
            }
            if (p.originalRootCertificateReference.trim().isEmpty()) {
                errors["originalRootCertificateReference"] = "Original root Medical Leave certificate number is required."
            }
        } else if (p.originalRootCertificateId != null) {
            errors["originalCertificateReference"] = "External certificate references cannot carry an internal CertQ root ID."
        }
        checkMaxLength(p.originalCertificateReference, "originalCertificateReference", MAX_SHORT_TEXT, errors)
        val origStart = parseDate(p.originalLeaveStartDate, "originalLeaveStartDate", "Original leave start date is required.", errors)
        val origEnd = parseDate(p.originalLeaveEndDate, "originalLeaveEndDate", "Original leave end date is required.", errors)
        if (origStart != null && origEnd != null && origEnd.isBefore(origStart)) {
            errors["originalLeaveEndDate"] = "Original leave end date cannot precede start date."
        }
        val parentStart = if (hasIdRef || p.parentLeaveStartDate.trim().isNotEmpty()) {
            parseDate(p.parentLeaveStartDate, "parentLeaveStartDate", "Immediate parent leave start date is required.", errors)
        } else null
        val parentEnd = if (hasIdRef || p.parentLeaveEndDate.trim().isNotEmpty()) {
            parseDate(p.parentLeaveEndDate, "parentLeaveEndDate", "Immediate parent leave end date is required.", errors)
        } else null
        if (parentStart != null && parentEnd != null && parentEnd.isBefore(parentStart)) {
            errors["parentLeaveEndDate"] = "Immediate parent leave end date cannot precede its start date."
        }
        parseDateNotAfter(
            raw = p.extensionExaminationDate,
            key = "extensionExaminationDate",
            requiredMsg = "Extension examination date is required.",
            maxDate = issueDate,
            futureMsg = "Extension examination date cannot be after the issue date.",
            errors = errors,
        )
        val extStart = parseDate(p.extendedLeaveStartDate, "extendedLeaveStartDate", "Extended leave start date is required.", errors)
        val extEnd = parseDate(p.extendedLeaveEndDate, "extendedLeaveEndDate", "Extended leave end date is required.", errors)
        if (extStart != null && extEnd != null && extEnd.isBefore(extStart)) {
            errors["extendedLeaveEndDate"] = "Extended leave end date cannot precede start date."
        }
        val effectiveParentEnd = parentEnd ?: origEnd
        val effectiveParentEndStr = p.effectiveParentLeaveEndDate()
        when (analyzeExtensionTiming(effectiveParentEnd, extStart)) {
            ExtensionTimingStatus.GAP -> {
                warnings += "There is a gap between the previous leave end date ($effectiveParentEndStr) and the proposed extension start date (${p.extendedLeaveStartDate}). Explicit doctor acknowledgement is required."
                if (!p.isGapOrOverlapAcknowledgedForCurrentDates()) {
                    errors["gapOrOverlapAcknowledged"] = "Please acknowledge the gap between the previous leave and the extension before proceeding."
                }
            }
            ExtensionTimingStatus.OVERLAP -> {
                warnings += "The proposed extension start date (${p.extendedLeaveStartDate}) overlaps with the previous leave period ending $effectiveParentEndStr. Explicit doctor acknowledgement is required."
                if (!p.isGapOrOverlapAcknowledgedForCurrentDates()) {
                    errors["gapOrOverlapAcknowledged"] = "Please acknowledge the overlapping leave dates before proceeding."
                }
            }
            ExtensionTimingStatus.CONSECUTIVE, ExtensionTimingStatus.UNKNOWN -> Unit
        }
        requireText(p.extensionReason, "extensionReason", "Reason for extension is required.", MAX_LONG_TEXT, errors)
        val extDays = p.calculatedExtendedDays()
        if (extDays != null && extDays > 30L) {
            warnings += "The extended leave period exceeds 30 days. Please review the clinical justification before issuing."
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateGeneralMedical(
        p: GeneralMedicalPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Examination date is required.",
            maxDate = issueDate,
            futureMsg = "Examination date cannot be after the issue date.",
            errors = errors,
        )
        requireText(p.certificatePurpose, "certificatePurpose", "Certificate purpose is required.", MAX_SHORT_TEXT, errors)
        if (p.includeDiagnosis) {
            requireText(
                p.clinicalFindings,
                "clinicalFindings",
                "Relevant findings or medical information is required when diagnosis disclosure is enabled.",
                MAX_LONG_TEXT,
                errors,
            )
        } else {
            checkMaxLength(p.clinicalFindings, "clinicalFindings", MAX_LONG_TEXT, errors)
        }
        checkMaxLength(p.doctorRemarks, "doctorRemarks", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalInfo, "additionalInfo", MAX_LONG_TEXT, errors)
    }

    private fun validateHospitalAdmission(
        p: HospitalAdmissionPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        val admission = parseDateNotAfter(
            raw = p.admissionDate,
            key = "admissionDate",
            requiredMsg = "Admission date is required.",
            maxDate = issueDate,
            futureMsg = "Admission date cannot be after the issue date.",
            errors = errors,
        )
        requireText(p.admissionPurpose, "admissionPurpose", "Admission purpose or reason is required.", MAX_LONG_TEXT, errors)
        checkMaxLength(p.hospitalDetails, "hospitalDetails", MAX_LONG_TEXT, errors)
        checkMaxLength(p.admissionNumber, "admissionNumber", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.wardOrDepartment, "wardOrDepartment", MAX_SHORT_TEXT, errors)
        if (p.admissionTime.trim().isNotEmpty()) {
            parseTime(p.admissionTime, "admissionTime", errors)
        }
        if (p.admissionStatus == HospitalAdmissionStatus.DISCHARGED) {
            val discharge = parseDate(
                p.dischargeDate,
                "dischargeDate",
                "Discharge date is required when status is Discharged.",
                errors,
            )
            if (admission != null && discharge != null && discharge.isBefore(admission)) {
                errors["dischargeDate"] = "Discharge date cannot precede admission date."
            }
        } else if (p.dischargeDate.trim().isNotEmpty()) {
            val discharge = parseDate(p.dischargeDate, "dischargeDate", "Enter discharge date in YYYY-MM-DD format.", errors)
            if (admission != null && discharge != null && discharge.isBefore(admission)) {
                errors["dischargeDate"] = "Discharge date cannot precede admission date."
            }
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateMedicalAttendance(
        p: MedicalAttendancePayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        val explicitVisits = p.visitDates.map { it.trim() }.filter { it.isNotEmpty() }
        if (explicitVisits.isNotEmpty()) {
            val seen = mutableSetOf<LocalDate>()
            for (raw in explicitVisits) {
                val parsed = try {
                    LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
                } catch (_: DateTimeParseException) {
                    errors["visitDates"] = "All visit dates must use YYYY-MM-DD format."
                    break
                }
                if (parsed.isAfter(issueDate)) {
                    errors["visitDates"] = "Visit dates cannot be after the issue date."
                    break
                }
                if (!seen.add(parsed)) {
                    errors["visitDates"] = "Duplicate visit dates are not allowed."
                    break
                }
            }
        } else {
            val start = parseDateNotAfter(
                raw = p.attendanceStartDate,
                key = "attendanceStartDate",
                requiredMsg = "At least one attendance date is required.",
                maxDate = issueDate,
                futureMsg = "Attendance date cannot be after the issue date.",
                errors = errors,
            )
            if (p.attendanceEndDate.trim().isNotEmpty()) {
                val end = parseDateNotAfter(
                    raw = p.attendanceEndDate,
                    key = "attendanceEndDate",
                    requiredMsg = "Enter attendance end date in YYYY-MM-DD format.",
                    maxDate = issueDate,
                    futureMsg = "Attendance end date cannot be after the issue date.",
                    errors = errors,
                )
                if (start != null && end != null && end.isBefore(start)) {
                    errors["attendanceEndDate"] = "Attendance end date cannot precede start date."
                }
            }
        }
        val tFrom = if (p.attendanceTimeFrom.trim().isNotEmpty()) {
            parseTime(p.attendanceTimeFrom, "attendanceTimeFrom", errors)
        } else null
        val tTo = if (p.attendanceTimeTo.trim().isNotEmpty()) {
            parseTime(p.attendanceTimeTo, "attendanceTimeTo", errors)
        } else null
        if (tFrom != null && tTo != null && tTo.isBefore(tFrom)) {
            errors["attendanceTimeTo"] = "End time cannot precede start time."
        }
        requireText(p.attendancePurpose, "attendancePurpose", "Examination or attendance purpose is required.", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.attendanceDetails, "attendanceDetails", MAX_LONG_TEXT, errors)
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun validateTravelFitness(
        p: TravelFitnessPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Examination date is required.",
            maxDate = issueDate,
            futureMsg = "Examination date cannot be after the issue date.",
            errors = errors,
        )
        val start = parseDate(p.travelStartDate, "travelStartDate", "Intended travel date is required.", errors)
        if (p.travelEndDate.trim().isNotEmpty()) {
            val end = parseDate(p.travelEndDate, "travelEndDate", "Enter travel end date in YYYY-MM-DD format.", errors)
            if (start != null && end != null && end.isBefore(start)) {
                errors["travelEndDate"] = "Travel end date cannot precede travel start date."
            }
        }
        checkMaxLength(p.travelFrom, "travelFrom", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.travelTo, "travelTo", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.travelMode, "travelMode", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.gestationWeeks, "gestationWeeks", 40, errors)
        checkMaxLength(p.specialAssistance, "specialAssistance", MAX_SHORT_TEXT, errors)
        requireText(p.fitnessAssessment, "fitnessAssessment", "Fitness assessment is required.", MAX_LONG_TEXT, errors)
        if (p.travelDecision == TravelDecision.FIT_WITH_PRECAUTIONS) {
            requireText(
                p.travelRestrictions,
                "travelRestrictions",
                "Travel precautions are required when Fit to Travel with Precautions is selected.",
                MAX_LONG_TEXT,
                errors,
            )
        } else {
            checkMaxLength(p.travelRestrictions, "travelRestrictions", MAX_LONG_TEXT, errors)
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    fun analyzeExtensionTiming(originalEndIso: String, extendedStartIso: String): ExtensionTimingStatus {
        val origEnd = runCatching { LocalDate.parse(originalEndIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        val extStart = runCatching { LocalDate.parse(extendedStartIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        return analyzeExtensionTiming(origEnd, extStart)
    }

    private fun analyzeExtensionTiming(origEnd: LocalDate?, extStart: LocalDate?): ExtensionTimingStatus {
        if (origEnd == null || extStart == null) return ExtensionTimingStatus.UNKNOWN
        val expectedNextDay = origEnd.plusDays(1L)
        return when {
            extStart == expectedNextDay -> ExtensionTimingStatus.CONSECUTIVE
            extStart.isAfter(expectedNextDay) -> ExtensionTimingStatus.GAP
            else -> ExtensionTimingStatus.OVERLAP
        }
    }

    private fun validateSchoolCollege(
        p: SchoolCollegeMedicalPayload,
        issueDate: LocalDate,
        errors: MutableMap<String, String>,
    ) {
        requireText(p.institutionName, "institutionName", "School or college name is required.", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.classOrCourse, "classOrCourse", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.rollOrAdmissionNo, "rollOrAdmissionNo", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.guardianName, "guardianName", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.guardianRelation, "guardianRelation", MAX_SHORT_TEXT, errors)
        checkMaxLength(p.affectedExamDates, "affectedExamDates", MAX_SHORT_TEXT, errors)
        parseDateNotAfter(
            raw = p.examinationDate,
            key = "examinationDate",
            requiredMsg = "Examination date is required.",
            maxDate = issueDate,
            futureMsg = "Examination date cannot be after the issue date.",
            errors = errors,
        )
        val hasStart = p.absenceStartDate.trim().isNotEmpty()
        val hasEnd = p.absenceEndDate.trim().isNotEmpty()
        if (p.schoolPurpose == SchoolMedicalPurpose.MEDICAL_LEAVE || hasStart || hasEnd) {
            val start = parseDate(p.absenceStartDate, "absenceStartDate", "Absence start date is required.", errors)
            val end = parseDate(p.absenceEndDate, "absenceEndDate", "Absence end date is required.", errors)
            if (start != null && end != null && end.isBefore(start)) {
                errors["absenceEndDate"] = "Absence end date cannot precede start date."
            }
        } else if (p.schoolPurpose == SchoolMedicalPurpose.EXAM_EXEMPTION && p.affectedExamDates.trim().isEmpty()) {
            errors["affectedExamDates"] = "Affected exam date(s) or absence period is required for examination exemption."
        }
        if (p.includeDiagnosis || p.schoolPurpose == SchoolMedicalPurpose.FITNESS_TO_RESUME || p.schoolPurpose == SchoolMedicalPurpose.SPORTS_OR_ACTIVITY) {
            requireText(p.medicalAssessment, "medicalAssessment", "Medical assessment is required.", MAX_LONG_TEXT, errors)
        } else {
            checkMaxLength(p.medicalAssessment, "medicalAssessment", MAX_LONG_TEXT, errors)
        }
        checkMaxLength(p.additionalRemarks, "additionalRemarks", MAX_LONG_TEXT, errors)
    }

    private fun containsStatutoryKeywords(payload: CertificatePayload): Boolean {
        val text = when (payload) {
            is MedicalLeavePayload -> "${payload.clinicalFindings} ${payload.additionalRemarks}"
            is MedicalFitnessPayload -> "${payload.examinationPurpose} ${payload.fitnessAssessment} ${payload.remarksOrRestrictions}"
            is JobJoiningFitnessPayload -> "${payload.employerName} ${payload.fitnessAssessment} ${payload.remarksOrRestrictions}"
            is MedicalLeaveExtensionPayload -> "${payload.extensionReason} ${payload.additionalRemarks}"
            is GeneralMedicalPayload -> "${payload.certificatePurpose} ${payload.clinicalFindings} ${payload.doctorRemarks}"
            is HospitalAdmissionPayload -> "${payload.admissionPurpose} ${payload.hospitalDetails} ${payload.additionalRemarks}"
            is MedicalAttendancePayload -> "${payload.attendancePurpose} ${payload.attendanceDetails} ${payload.additionalRemarks}"
            is TravelFitnessPayload -> "${payload.fitnessAssessment} ${payload.travelRestrictions} ${payload.additionalRemarks}"
            is SchoolCollegeMedicalPayload -> "${payload.medicalAssessment} ${payload.additionalRemarks}"
        }
        return SENSITIVE_STATUTORY_REGEX.containsMatchIn(text)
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

    private fun parseDateNotAfter(
        raw: String,
        key: String,
        requiredMsg: String,
        maxDate: LocalDate,
        futureMsg: String,
        errors: MutableMap<String, String>,
    ): LocalDate? {
        val parsed = parseDate(raw, key, requiredMsg, errors) ?: return null
        if (parsed.isAfter(maxDate)) {
            errors[key] = futureMsg
            return null
        }
        return parsed
    }

    private fun parseTime(
        raw: String,
        key: String,
        errors: MutableMap<String, String>,
    ): LocalTime? {
        val trimmed = raw.trim()
        return try {
            LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("H:mm"))
        } catch (_: DateTimeParseException) {
            errors[key] = "Use HH:mm time format (e.g., 09:30)."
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
