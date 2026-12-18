package com.certq.core.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CertificateTemplateVersion(
    val templateId: String,
    val version: Int,
)

data class CertificateClause(
    val id: String,
    val required: Boolean = false,
    val conditionDescription: String = "",
)

data class CertificateTemplate(
    val versionInfo: CertificateTemplateVersion,
    val type: CertificateType,
    val title: String,
    val clauses: List<CertificateClause>,
    val keyFactLabels: List<String>,
    val closingStatement: String = "",
    val requiredInputFields: List<String>,
    val optionalInputFields: List<String>,
)

data class CertificateWordingContext(
    val payload: CertificatePayload,
    val patient: PatientSnapshot,
    val institute: InstituteSnapshot,
    val doctor: DoctorSnapshot,
    val cumulativeLeaveDays: Long? = null,
)

data class CertificateWordingResult(
    val templateId: String,
    val templateVersion: Int,
    val title: String,
    val addressee: String?,
    val paragraphs: List<String>,
    val fullWording: String,
    val keyFacts: List<Pair<String, String>>,
    val includeDiagnosis: Boolean,
)

data class CertificateWordingValidationResult(
    val isValid: Boolean,
    val violations: List<String>,
)

object CertificateWordingValidation {
    private val BANNED_PHRASES = listOf(
        "hereby",
        "undersigned",
        "aforementioned",
        "restoration of health",
        "the specified period",
        "day(s)",
    )

    fun validateText(text: String): CertificateWordingValidationResult {
        val trimmed = text.trim()
        val violations = mutableListOf<String>()
        if (!trimmed.startsWith("This is to certify that")) {
            violations += "Wording must open with \"This is to certify that\"."
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        for (phrase in BANNED_PHRASES) {
            if (lower.contains(phrase)) {
                violations += "Wording contains banned phrase: \"$phrase\"."
            }
        }
        return CertificateWordingValidationResult(
            isValid = violations.isEmpty(),
            violations = violations,
        )
    }
}

object NumberToWordsFormatter {
    private val ONES = arrayOf(
        "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen",
    )
    private val TENS = arrayOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety",
    )

    fun toWords(n: Long): String? {
        if (n < 1L || n > 99L) return null
        val v = n.toInt()
        return when {
            v < 20 -> ONES[v]
            v % 10 == 0 -> TENS[v / 10]
            else -> "${TENS[v / 10]}-${ONES[v % 10]}"
        }
    }

    fun formatDays(days: Long): String {
        val unit = if (days == 1L) "day" else "days"
        val words = toWords(days)
        return if (words != null) "$days ($words) $unit" else "$days $unit"
    }
}

object CertificatePronounResolver {
    fun subject(choice: PronounChoice): String = choice.subject
    fun subjectCapitalized(choice: PronounChoice): String = choice.subjectCapitalized()
    fun possessive(choice: PronounChoice): String = choice.possessive
    fun possessiveCapitalized(choice: PronounChoice): String =
        choice.possessive.replaceFirstChar { it.uppercaseChar() }
}

object CertificateTemplateRegistry {
    private val templates: Map<CertificateType, CertificateTemplate> = mapOf(
        CertificateType.MEDICAL_LEAVE to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_medical_leave_v1", 1),
            type = CertificateType.MEDICAL_LEAVE,
            title = "MEDICAL CERTIFICATE FOR LEAVE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("clinical_need", required = true),
                CertificateClause("leave_period", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Examination Date", "Leave Period", "Total Duration"),
            requiredInputFields = listOf("examinationDate", "restStartDate", "restEndDate"),
            optionalInputFields = listOf("basis", "treatmentStartDate", "clinicalFindings", "additionalRemarks", "addressee"),
        ),
        CertificateType.MEDICAL_FITNESS to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_medical_fitness_v1", 1),
            type = CertificateType.MEDICAL_FITNESS,
            title = "MEDICAL FITNESS CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("recovery", required = false),
                CertificateClause("fitness_decision", required = true),
                CertificateClause("infectious_clearance", required = false),
                CertificateClause("validity_review", required = false),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Examination Date", "Purpose", "Fitness Decision"),
            requiredInputFields = listOf("examinationDate", "examinationPurpose", "fitnessAssessment", "fitnessDecision"),
            optionalInputFields = listOf("recoveredFrom", "reviewDate", "validUntil", "noInfectiousSigns", "remarksOrRestrictions", "addressee"),
        ),
        CertificateType.JOB_JOINING_FITNESS to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_job_joining_fitness_v1", 1),
            type = CertificateType.JOB_JOINING_FITNESS,
            title = "MEDICAL FITNESS CERTIFICATE FOR JOB JOINING",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("job_context", required = false),
                CertificateClause("fitness_decision", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Examination Date", "Employer", "Designation", "Fitness Decision"),
            requiredInputFields = listOf("examinationDate", "employerName", "designation", "fitnessAssessment", "fitnessDecision"),
            optionalInputFields = listOf("jobNature", "basicExamination", "doctorOpinion", "remarksOrRestrictions", "addressee"),
        ),
        CertificateType.MEDICAL_LEAVE_EXTENSION to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_medical_leave_extension_v1", 1),
            type = CertificateType.MEDICAL_LEAVE_EXTENSION,
            title = "MEDICAL LEAVE EXTENSION CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("extension_need", required = true),
                CertificateClause("extended_period", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Original Reference", "Re-examination Date", "Extended Period", "Extension Duration"),
            requiredInputFields = listOf("originalCertificateReference", "originalLeaveStartDate", "originalLeaveEndDate", "extensionExaminationDate", "extendedLeaveStartDate", "extendedLeaveEndDate"),
            optionalInputFields = listOf("originalCertificateId", "extensionReason", "additionalRemarks", "addressee"),
        ),
        CertificateType.GENERAL_MEDICAL to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_general_medical_v1", 1),
            type = CertificateType.GENERAL_MEDICAL,
            title = "GENERAL MEDICAL CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("clinical_summary", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Examination Date", "Purpose"),
            requiredInputFields = listOf("examinationDate", "certificatePurpose"),
            optionalInputFields = listOf("clinicalFindings", "doctorRemarks", "additionalInfo", "addressee"),
        ),
        CertificateType.HOSPITAL_ADMISSION to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_hospital_admission_v1", 1),
            type = CertificateType.HOSPITAL_ADMISSION,
            title = "HOSPITAL ADMISSION CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("status_clause", required = true),
                CertificateClause("clinical_clause", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Admission Date", "Status"),
            requiredInputFields = listOf("admissionDate", "admissionPurpose", "admissionStatus"),
            optionalInputFields = listOf("admissionTime", "admissionNumber", "wardOrDepartment", "hospitalDetails", "dischargeDate", "additionalRemarks", "addressee"),
        ),
        CertificateType.MEDICAL_ATTENDANCE to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_medical_attendance_v1", 1),
            type = CertificateType.MEDICAL_ATTENDANCE,
            title = "MEDICAL ATTENDANCE CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("attendance_details", required = false),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Attendance Date(s)", "Total Visits", "Purpose"),
            requiredInputFields = listOf("visitDates", "attendancePurpose"),
            optionalInputFields = listOf("attendanceTimeFrom", "attendanceTimeTo", "attendanceDetails", "additionalRemarks", "addressee"),
        ),
        CertificateType.TRAVEL_FITNESS to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_travel_fitness_v1", 1),
            type = CertificateType.TRAVEL_FITNESS,
            title = "TRAVEL FITNESS CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("travel_decision", required = true),
                CertificateClause("precautions", required = false),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Examination Date", "Travel Date(s)", "Travel Decision"),
            requiredInputFields = listOf("examinationDate", "travelStartDate", "travelDecision", "fitnessAssessment"),
            optionalInputFields = listOf("travelEndDate", "travelFrom", "travelTo", "travelMode", "gestationWeeks", "specialAssistance", "travelRestrictions", "additionalRemarks", "addressee"),
        ),
        CertificateType.SCHOOL_COLLEGE_MEDICAL to CertificateTemplate(
            versionInfo = CertificateTemplateVersion("certq_school_college_medical_v1", 1),
            type = CertificateType.SCHOOL_COLLEGE_MEDICAL,
            title = "SCHOOL / COLLEGE MEDICAL CERTIFICATE",
            clauses = listOf(
                CertificateClause("opening", required = true),
                CertificateClause("purpose_clause", required = true),
                CertificateClause("remarks", required = false),
            ),
            keyFactLabels = listOf("Institution", "Purpose", "Examination Date"),
            requiredInputFields = listOf("institutionName", "examinationDate", "schoolPurpose"),
            optionalInputFields = listOf("classOrCourse", "rollOrAdmissionNo", "guardianName", "guardianRelation", "absenceStartDate", "absenceEndDate", "affectedExamDates", "medicalAssessment", "additionalRemarks", "addressee"),
        ),
    )

    fun getTemplate(type: CertificateType): CertificateTemplate =
        templates.getValue(type)
}

object CertificateWordingRenderer {
    private val LONG_DATE_FMT = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH)

    fun render(
        payload: CertificatePayload,
        patient: PatientSnapshot,
        institute: InstituteSnapshot,
        doctor: DoctorSnapshot,
        cumulativeLeaveDays: Long? = null,
    ): String = renderResult(
        CertificateWordingContext(
            payload = payload,
            patient = patient,
            institute = institute,
            doctor = doctor,
            cumulativeLeaveDays = cumulativeLeaveDays,
        ),
    ).fullWording

    fun renderResult(
        payload: CertificatePayload,
        patient: PatientSnapshot,
        institute: InstituteSnapshot,
        doctor: DoctorSnapshot,
        cumulativeLeaveDays: Long? = null,
    ): CertificateWordingResult = renderResult(
        CertificateWordingContext(
            payload = payload,
            patient = patient,
            institute = institute,
            doctor = doctor,
            cumulativeLeaveDays = cumulativeLeaveDays,
        ),
    )

    fun renderResult(context: CertificateWordingContext): CertificateWordingResult {
        val payload = context.payload
        val template = CertificateTemplateRegistry.getTemplate(payload.type)
        val patientName = "${context.patient.title} ${context.patient.fullName}".trim()
        val pronounSubjCap = CertificatePronounResolver.subjectCapitalized(payload.pronounChoice)
        val pronounSubj = CertificatePronounResolver.subject(payload.pronounChoice)
        val addressee = payload.addressee.trim().takeIf { it.isNotEmpty() }

        val paragraphs = mutableListOf<String>()
        val keyFacts = mutableListOf<Pair<String, String>>()

        when (payload) {
            is MedicalLeavePayload -> {
                val examDate = formatDate(payload.examinationDate)
                val startDate = formatDate(payload.restStartDate)
                val endDate = formatDate(payload.restEndDate)
                val days = payload.calculatedRestDays()
                val durationText = days?.let { NumberToWordsFormatter.formatDays(it) } ?: "the advised days"

                val opening = if (payload.basis == MedicalLeaveBasis.UNDER_TREATMENT_SINCE && payload.treatmentStartDate.isNotBlank()) {
                    "This is to certify that $patientName has been under medical care since ${formatDate(payload.treatmentStartDate)} and was clinically examined on $examDate."
                } else {
                    "This is to certify that $patientName was clinically examined on $examDate."
                }
                val clinical = if (payload.includeDiagnosis && payload.clinicalFindings.isNotBlank()) {
                    "$pronounSubjCap is suffering from ${cleanSentenceBody(payload.clinicalFindings)} and requires medical rest."
                } else {
                    "$pronounSubjCap requires medical rest on medical grounds."
                }
                paragraphs += listOf(
                    opening,
                    clinical,
                    "A period of absence from duty for $durationText from $startDate to $endDate, both days inclusive, is recommended for recovery.",
                ).joinToString(" ")
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Leave Period" to "$startDate to $endDate"
                if (days != null) {
                    keyFacts += "Total Duration" to NumberToWordsFormatter.formatDays(days)
                }
            }

            is MedicalFitnessPayload -> {
                val examDate = formatDate(payload.examinationDate)
                paragraphs += "This is to certify that $patientName was clinically examined on $examDate for ${cleanSentenceBody(payload.examinationPurpose)}."

                if (payload.includeDiagnosis && payload.recoveredFrom.isNotBlank()) {
                    paragraphs += "$pronounSubjCap has recovered from ${cleanSentenceBody(payload.recoveredFrom)}."
                } else if (payload.includeDiagnosis && payload.fitnessAssessment.isNotBlank()) {
                    paragraphs += "Clinical assessment: ${ensurePeriod(payload.fitnessAssessment)}"
                }

                val decisionSentence = when (payload.fitnessDecision) {
                    FitnessDecision.FIT -> "Based on the clinical assessment, $pronounSubj is medically fit."
                    FitnessDecision.FIT_WITH_RESTRICTIONS -> "Based on the clinical assessment, $pronounSubj is medically fit subject to the stated restrictions."
                    FitnessDecision.TEMPORARILY_UNFIT -> "Based on the clinical assessment, $pronounSubj is temporarily unfit."
                    FitnessDecision.UNFIT -> "Based on the clinical assessment, $pronounSubj is medically unfit."
                    FitnessDecision.UNSELECTED -> "Clinical assessment has been completed."
                }
                paragraphs += decisionSentence

                if (payload.noInfectiousSigns) {
                    paragraphs += "No clinical signs of infectious or communicable disease were observed at examination."
                }
                if (payload.reviewDate.isNotBlank()) {
                    paragraphs += "Re-evaluation is advised on ${formatDate(payload.reviewDate)}."
                }
                if (payload.validUntil.isNotBlank()) {
                    paragraphs += "This certificate is valid until ${formatDate(payload.validUntil)}."
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += "Remarks / Restrictions: ${ensurePeriod(it)}"
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Purpose" to payload.examinationPurpose.trim()
                keyFacts += "Fitness Decision" to payload.fitnessDecision.label
                if (payload.validUntil.isNotBlank()) {
                    keyFacts += "Valid Until" to formatDate(payload.validUntil)
                }
            }

            is JobJoiningFitnessPayload -> {
                val examDate = formatDate(payload.examinationDate)
                paragraphs += "This is to certify that $patientName was clinically examined on $examDate for joining duty as ${payload.designation.trim()} at ${payload.employerName.trim()}."

                if (payload.jobNature.isNotBlank()) {
                    paragraphs += "Declared nature of duty: ${ensurePeriod(payload.jobNature)}"
                }
                if (payload.includeDiagnosis && payload.basicExamination.isNotBlank()) {
                    paragraphs += "Examination summary: ${ensurePeriod(payload.basicExamination)}"
                }

                val decisionSentence = when (payload.fitnessDecision) {
                    FitnessDecision.FIT -> "Based on the clinical evaluation, $pronounSubj is medically fit for the stated role."
                    FitnessDecision.FIT_WITH_RESTRICTIONS -> "Based on the clinical evaluation, $pronounSubj is medically fit for the stated role subject to restrictions."
                    FitnessDecision.TEMPORARILY_UNFIT -> "Based on the clinical evaluation, $pronounSubj is temporarily unfit for the stated role."
                    FitnessDecision.UNFIT -> "Based on the clinical evaluation, $pronounSubj is medically unfit for the stated role."
                    FitnessDecision.UNSELECTED -> "Medical evaluation for the stated role has been completed."
                }
                paragraphs += decisionSentence

                if (payload.doctorOpinion.isNotBlank()) {
                    paragraphs += ensurePeriod(payload.doctorOpinion)
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += "Remarks / Restrictions: ${ensurePeriod(it)}"
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Employer" to payload.employerName.trim()
                keyFacts += "Designation" to payload.designation.trim()
                keyFacts += "Fitness Decision" to payload.fitnessDecision.label
            }

            is MedicalLeaveExtensionPayload -> {
                val origStart = formatDate(payload.originalLeaveStartDate)
                val origEnd = formatDate(payload.originalLeaveEndDate)
                val reExamDate = formatDate(payload.extensionExaminationDate)
                val extStart = formatDate(payload.extendedLeaveStartDate)
                val extEnd = formatDate(payload.extendedLeaveEndDate)
                val extDays = payload.calculatedExtendedDays()
                val extDuration = extDays?.let { NumberToWordsFormatter.formatDays(it) } ?: "the advised days"
                val refText = payload.originalCertificateReference.trim().ifBlank {
                    payload.originalCertificateId?.let { "CertQ #$it" } ?: "previous medical certificate"
                }
                val rootRefText = payload.originalRootCertificateReference.trim()
                val periodPhrase = if (rootRefText.isNotEmpty() && rootRefText != refText) {
                    "initially granted medical leave from $origStart to $origEnd (Original: $rootRefText, preceding: $refText)"
                } else {
                    "previously granted medical leave from $origStart to $origEnd (Reference: $refText)"
                }

                paragraphs += "This is to certify that $patientName, $periodPhrase, was re-examined on $reExamDate."

                val reasonClause = if (payload.includeDiagnosis && payload.extensionReason.isNotBlank()) {
                    "Continued medical rest is required due to ${cleanSentenceBody(payload.extensionReason)}."
                } else {
                    "Continued medical rest is required on medical grounds."
                }
                paragraphs += reasonClause

                paragraphs += "An extension of medical leave for $extDuration from $extStart to $extEnd, both days inclusive, is recommended."
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Original Reference" to refText
                keyFacts += "Re-examination Date" to reExamDate
                keyFacts += "Extended Period" to "$extStart to $extEnd"
                if (extDays != null) {
                    keyFacts += "Extension Duration" to NumberToWordsFormatter.formatDays(extDays)
                }
                context.cumulativeLeaveDays?.let { total ->
                    keyFacts += "Cumulative Leave" to NumberToWordsFormatter.formatDays(total)
                }
            }

            is GeneralMedicalPayload -> {
                val examDate = formatDate(payload.examinationDate)
                paragraphs += "This is to certify that $patientName was clinically examined on $examDate in connection with ${cleanSentenceBody(payload.certificatePurpose)}."

                if (payload.includeDiagnosis && payload.clinicalFindings.isNotBlank()) {
                    paragraphs += ensurePeriod(payload.clinicalFindings)
                } else {
                    paragraphs += "Relevant clinical evaluation was completed on medical grounds."
                }
                payload.doctorRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }
                payload.additionalInfo.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Purpose" to payload.certificatePurpose.trim()
            }

            is HospitalAdmissionPayload -> {
                val admDate = formatDate(payload.admissionDate)
                val timePart = payload.admissionTime.trim().takeIf { it.isNotEmpty() }?.let { " at $it" } ?: ""
                val wardPart = payload.wardOrDepartment.trim().takeIf { it.isNotEmpty() }?.let { " in $it" } ?: ""
                val admNoPart = payload.admissionNumber.trim().takeIf { it.isNotEmpty() }?.let { " (Admission No.: $it)" } ?: ""

                paragraphs += "This is to certify that $patientName was admitted to ${context.institute.name} on $admDate$timePart$wardPart$admNoPart."

                paragraphs += when (payload.admissionStatus) {
                    HospitalAdmissionStatus.CURRENTLY_ADMITTED -> "$pronounSubjCap remains under inpatient care at this facility."
                    HospitalAdmissionStatus.DISCHARGED -> "$pronounSubjCap was discharged on ${formatDate(payload.dischargeDate)}."
                }

                if (payload.includeDiagnosis && payload.admissionPurpose.isNotBlank()) {
                    paragraphs += "Clinical indication: ${ensurePeriod(payload.admissionPurpose)}"
                } else {
                    paragraphs += "Inpatient medical care was provided on medical grounds."
                }
                payload.hospitalDetails.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Admission Date" to admDate
                keyFacts += "Status" to payload.admissionStatus.label
                if (payload.admissionNumber.isNotBlank()) {
                    keyFacts += "Admission No." to payload.admissionNumber.trim()
                }
                if (payload.admissionStatus == HospitalAdmissionStatus.DISCHARGED && payload.dischargeDate.isNotBlank()) {
                    keyFacts += "Discharge Date" to formatDate(payload.dischargeDate)
                }
            }

            is MedicalAttendancePayload -> {
                val visits = payload.effectiveVisitDates()
                val formattedVisits = formatVisitDates(visits)
                val timeClause = buildTimeClause(payload.attendanceTimeFrom, payload.attendanceTimeTo)
                paragraphs += "This is to certify that $patientName attended ${context.institute.name} on $formattedVisits$timeClause for ${cleanSentenceBody(payload.attendancePurpose)}."

                if (payload.includeDiagnosis && payload.attendanceDetails.isNotBlank()) {
                    paragraphs += ensurePeriod(payload.attendanceDetails)
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Attendance Date(s)" to formattedVisits
                payload.calculatedAttendanceDays()?.let { count ->
                    keyFacts += "Total Visits" to NumberToWordsFormatter.formatDays(count).replace("day", "visit")
                }
                keyFacts += "Purpose" to payload.attendancePurpose.trim()
            }

            is TravelFitnessPayload -> {
                val examDate = formatDate(payload.examinationDate)
                val travelStart = formatDate(payload.travelStartDate)
                val travelEnd = payload.travelEndDate.trim().takeIf { it.isNotEmpty() }?.let { formatDate(it) }
                val routeClause = when {
                    payload.travelFrom.isNotBlank() && payload.travelTo.isNotBlank() ->
                        " from ${payload.travelFrom.trim()} to ${payload.travelTo.trim()}"
                    payload.travelTo.isNotBlank() -> " to ${payload.travelTo.trim()}"
                    else -> ""
                }
                val modeClause = payload.travelMode.trim().takeIf { it.isNotEmpty() }?.let { " by $it" } ?: ""
                val dateClause = if (travelEnd != null && travelEnd != travelStart) {
                    "from $travelStart to $travelEnd"
                } else {
                    "starting on $travelStart"
                }

                paragraphs += "This is to certify that $patientName was clinically examined on $examDate regarding fitness to travel$routeClause$modeClause $dateClause."

                if (payload.includeDiagnosis && payload.fitnessAssessment.isNotBlank()) {
                    paragraphs += ensurePeriod(payload.fitnessAssessment)
                }

                val decisionSentence = when (payload.travelDecision) {
                    TravelDecision.FIT_TO_TRAVEL -> "Based on the clinical assessment, $pronounSubj is medically fit to undertake the planned travel."
                    TravelDecision.FIT_WITH_PRECAUTIONS -> "Based on the clinical assessment, $pronounSubj is fit to travel with medical precautions."
                    TravelDecision.NOT_FIT_TO_TRAVEL -> "Based on the clinical assessment, $pronounSubj is not medically fit to undertake the planned travel."
                }
                paragraphs += decisionSentence

                if (payload.gestationWeeks.isNotBlank()) {
                    paragraphs += "Recorded gestation at examination: ${payload.gestationWeeks.trim()} weeks."
                }
                if (payload.specialAssistance.isNotBlank()) {
                    paragraphs += "Recommended travel assistance: ${ensurePeriod(payload.specialAssistance)}"
                }
                payload.travelRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += "Precautions / Restrictions: ${ensurePeriod(it)}"
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Travel Date(s)" to (travelEnd?.let { "$travelStart to $it" } ?: travelStart)
                if (payload.travelMode.isNotBlank()) {
                    keyFacts += "Travel Mode" to payload.travelMode.trim()
                }
                keyFacts += "Travel Decision" to payload.travelDecision.label
            }

            is SchoolCollegeMedicalPayload -> {
                val examDate = formatDate(payload.examinationDate)
                val classPart = payload.classOrCourse.trim().takeIf { it.isNotEmpty() }?.let { ", $it" } ?: ""
                val rollPart = payload.rollOrAdmissionNo.trim().takeIf { it.isNotEmpty() }?.let { " (Roll/Admission No.: $it)" } ?: ""
                paragraphs += "This is to certify that $patientName$classPart$rollPart of ${payload.institutionName.trim()} was clinically examined on $examDate."

                when (payload.schoolPurpose) {
                    SchoolMedicalPurpose.MEDICAL_LEAVE -> {
                        val start = formatDate(payload.absenceStartDate)
                        val end = formatDate(payload.absenceEndDate)
                        val days = payload.calculatedAbsenceDays()
                        val duration = days?.let { NumberToWordsFormatter.formatDays(it) } ?: "the advised days"
                        if (payload.includeDiagnosis && payload.medicalAssessment.isNotBlank()) {
                            paragraphs += "$pronounSubjCap requires medical leave due to ${cleanSentenceBody(payload.medicalAssessment)}."
                        } else {
                            paragraphs += "$pronounSubjCap requires medical leave on medical grounds."
                        }
                        paragraphs += "Absence from classes for $duration from $start to $end, both days inclusive, is recommended."
                    }
                    SchoolMedicalPurpose.FITNESS_TO_RESUME -> {
                        paragraphs += "Based on the clinical assessment, $pronounSubj is medically fit to resume regular classes."
                    }
                    SchoolMedicalPurpose.SPORTS_OR_ACTIVITY -> {
                        paragraphs += "Based on the clinical assessment, $pronounSubj is medically fit to participate in school or college sports and physical activities."
                    }
                    SchoolMedicalPurpose.EXAM_EXEMPTION -> {
                        val examInfo = payload.affectedExamDates.trim().ifBlank {
                            if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                                "${formatDate(payload.absenceStartDate)} to ${formatDate(payload.absenceEndDate)}"
                            } else {
                                "the scheduled examination dates"
                            }
                        }
                        paragraphs += "$pronounSubjCap was medically unable to attend examination(s) on $examInfo on medical grounds."
                    }
                }

                if (payload.guardianName.isNotBlank()) {
                    val relation = payload.guardianRelation.trim().ifBlank { "Parent / Guardian" }
                    paragraphs += "Parent / Guardian recorded: ${payload.guardianName.trim()} ($relation)."
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    paragraphs += ensurePeriod(it)
                }

                keyFacts += "Institution" to payload.institutionName.trim()
                keyFacts += "Purpose" to payload.schoolPurpose.label
                keyFacts += "Examination Date" to examDate
                if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                    keyFacts += "Absence Period" to "${formatDate(payload.absenceStartDate)} to ${formatDate(payload.absenceEndDate)}"
                }
            }
        }

        val fullWording = paragraphs.joinToString("\n\n")
        return CertificateWordingResult(
            templateId = template.versionInfo.templateId,
            templateVersion = template.versionInfo.version,
            title = template.title,
            addressee = addressee,
            paragraphs = paragraphs,
            fullWording = fullWording,
            keyFacts = keyFacts,
            includeDiagnosis = payload.includeDiagnosis,
        )
    }

    private fun formatVisitDates(dates: List<String>): String {
        if (dates.isEmpty()) return "the recorded date"
        val formatted = dates.map { formatDate(it) }
        return when (formatted.size) {
            1 -> formatted[0]
            2 -> "${formatted[0]} and ${formatted[1]}"
            else -> formatted.dropLast(1).joinToString(", ") + ", and " + formatted.last()
        }
    }

    private fun buildTimeClause(from: String, to: String): String {
        val f = from.trim()
        val t = to.trim()
        return when {
            f.isNotEmpty() && t.isNotEmpty() -> " between $f and $t"
            f.isNotEmpty() -> " at $f"
            else -> ""
        }
    }

    private fun cleanSentenceBody(raw: String): String =
        raw.trim().trimEnd('.', ',', ';')

    private fun ensurePeriod(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")) {
            trimmed
        } else {
            "$trimmed."
        }
    }

    fun formatDate(isoDate: String): String {
        val trimmed = isoDate.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE).format(LONG_DATE_FMT)
        }.getOrDefault(trimmed)
    }
}
