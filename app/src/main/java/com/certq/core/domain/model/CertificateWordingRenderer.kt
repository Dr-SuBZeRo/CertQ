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

data class StyledParagraph(
    val text: String,
    val boldRanges: List<IntRange> = emptyList(),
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
    val styledParagraphs: List<StyledParagraph> = emptyList(),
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

    private val UNRESOLVED_PLACEHOLDER_PATTERNS = listOf(
        Regex("\\{\\{[^}]+\\}\\}"),
        Regex("\\$\\{[^}]+\\}"),
        Regex("\\[[A-Z0-9_]{3,}\\]"),
        Regex("<[A-Z0-9_]{3,}>"),
    )

    fun validateForIssuance(
        text: String,
        requireStandardOpening: Boolean = true,
    ): CertificateWordingValidationResult {
        val trimmed = text.trim()
        val violations = mutableListOf<String>()
        if (trimmed.isEmpty()) {
            violations += "Certificate wording cannot be empty."
        } else if (trimmed.length < 10) {
            violations += "Certificate wording is too short."
        } else if (requireStandardOpening && !trimmed.startsWith("This is to certify that")) {
            violations += "Wording must open with \"This is to certify that\"."
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        for (phrase in BANNED_PHRASES) {
            if (lower.contains(phrase)) {
                violations += "Wording contains banned phrase: \"$phrase\"."
            }
        }
        for (pattern in UNRESOLVED_PLACEHOLDER_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null) {
                violations += "Wording contains unresolved template placeholder: \"${match.value}\"."
            }
        }
        return CertificateWordingValidationResult(
            isValid = violations.isEmpty(),
            violations = violations,
        )
    }

    fun validateAgainstStructuredFacts(
        text: String,
        payload: CertificatePayload,
        patient: PatientSnapshot,
        isEditedByDoctor: Boolean,
        cumulativeLeaveDays: Long? = null,
    ): CertificateWordingValidationResult {
        val base = validateForIssuance(text = text, requireStandardOpening = !isEditedByDoctor)
        if (!isEditedByDoctor) return base

        val violations = base.violations.toMutableList()
        val normalizedText = normalizeWhitespace(text)
        val lowerText = normalizedText.lowercase(Locale.ROOT)

        // 1. Patient identity must remain represented
        val cleanPatientName = normalizeWhitespace(patient.fullName)
        if (cleanPatientName.isNotEmpty() && !lowerText.contains(cleanPatientName.lowercase(Locale.ROOT))) {
            violations += "Edited wording must retain the patient's name (${patient.fullName})."
        }

        // 2. Workflow-specific authoritative structured facts
        when (payload) {
            is MedicalLeavePayload -> {
                checkDatePresent(normalizedText, payload.restStartDate, "Leave start date", violations)
                checkDatePresent(normalizedText, payload.restEndDate, "Leave end date", violations)
                payload.calculatedRestDays()?.let { expectedDays ->
                    checkDurationConsistent(lowerText, expectedDays, null, "Leave duration", violations)
                }
            }
            is MedicalFitnessPayload -> {
                checkDatePresent(normalizedText, payload.examinationDate, "Examination date", violations)
                checkFitnessDecisionConsistent(lowerText, payload.fitnessDecision, payload.remarksOrRestrictions, violations)
            }
            is JobJoiningFitnessPayload -> {
                checkDatePresent(normalizedText, payload.examinationDate, "Examination date", violations)
                checkTextFactPresent(lowerText, payload.employerName, "Employer name", violations)
                checkTextFactPresent(lowerText, payload.designation, "Designation", violations)
                checkFitnessDecisionConsistent(lowerText, payload.fitnessDecision, payload.remarksOrRestrictions, violations)
            }
            is MedicalLeaveExtensionPayload -> {
                checkTextFactPresent(lowerText, payload.originalCertificateReference, "Original certificate reference", violations)
                checkDatePresent(normalizedText, payload.extendedLeaveStartDate, "Extension start date", violations)
                checkDatePresent(normalizedText, payload.extendedLeaveEndDate, "Extension end date", violations)
                payload.calculatedExtendedDays()?.let { extDays ->
                    checkDurationConsistent(lowerText, extDays, cumulativeLeaveDays, "Extension duration", violations)
                }
            }
            is GeneralMedicalPayload -> {
                checkDatePresent(normalizedText, payload.examinationDate, "Examination date", violations)
                checkTextFactPresent(lowerText, payload.certificatePurpose, "Certificate purpose", violations)
            }
            is HospitalAdmissionPayload -> {
                checkDatePresent(normalizedText, payload.admissionDate, "Admission date", violations)
                if (payload.dischargeDate.isNotBlank()) {
                    checkDatePresent(normalizedText, payload.dischargeDate, "Discharge date", violations)
                }
            }
            is MedicalAttendancePayload -> {
                payload.effectiveVisitDates().forEach { d ->
                    if (d.isNotBlank()) checkDatePresent(normalizedText, d, "Attendance date", violations)
                }
            }
            is TravelFitnessPayload -> {
                checkDatePresent(normalizedText, payload.examinationDate, "Examination date", violations)
                when (payload.travelDecision) {
                    TravelDecision.FIT_TO_TRAVEL -> {
                        if (Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                            violations += "Edited wording contradicts the selected Fit to Travel assessment."
                        }
                    }
                    TravelDecision.NOT_FIT_TO_TRAVEL -> {
                        if (!Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                            violations += "Edited wording must reflect the selected Not Fit to Travel assessment."
                        }
                    }
                    TravelDecision.FIT_WITH_PRECAUTIONS -> {
                        if (Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                            violations += "Edited wording contradicts the selected Fit with Precautions assessment."
                        }
                        if (payload.travelRestrictions.isNotBlank()) {
                            checkTextFactPresent(lowerText, payload.travelRestrictions, "Travel precautions", violations)
                        }
                    }
                }
            }
            is SchoolCollegeMedicalPayload -> {
                checkDatePresent(normalizedText, payload.examinationDate, "Examination date", violations)
                checkTextFactPresent(lowerText, payload.institutionName, "School/college name", violations)
                val guardian = patient.relativeName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: payload.guardianName.trim().takeIf { it.isNotEmpty() }
                if (guardian != null) {
                    checkTextFactPresent(lowerText, guardian, "Parent/guardian name", violations)
                }
            }
        }

        return CertificateWordingValidationResult(
            isValid = violations.isEmpty(),
            violations = violations,
        )
    }

    private fun normalizeWhitespace(value: String): String =
        value.trim().replace(Regex("\\s+"), " ")

    private fun checkTextFactPresent(
        lowerText: String,
        fact: String,
        label: String,
        violations: MutableList<String>,
    ) {
        val clean = normalizeWhitespace(fact).lowercase(Locale.ROOT)
        if (clean.isNotEmpty() && !lowerText.contains(clean)) {
            violations += "Edited wording must remain consistent with $label (${fact.trim()})."
        }
    }

    private fun checkDatePresent(
        normalizedText: String,
        isoDate: String,
        label: String,
        violations: MutableList<String>,
    ) {
        val clean = isoDate.trim()
        if (clean.isEmpty()) return
        val parsed = runCatching { LocalDate.parse(clean) }.getOrNull() ?: return
        val acceptedFormats = listOf(
            clean,
            parsed.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)),
            parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)),
            parsed.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH)),
            parsed.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)),
            parsed.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)),
            parsed.format(DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)),
        )
        val lower = normalizedText.lowercase(Locale.ROOT)
        if (acceptedFormats.none { lower.contains(it.lowercase(Locale.ROOT)) }) {
            violations += "Edited wording must retain $label (${acceptedFormats[1]})."
        }
    }

    private fun checkDurationConsistent(
        lowerText: String,
        expectedDays: Long,
        cumulativeDays: Long?,
        label: String,
        violations: MutableList<String>,
    ) {
        val allowed = buildSet {
            add(expectedDays)
            if (cumulativeDays != null && cumulativeDays > 0L) add(cumulativeDays)
        }
        val digitMatches = Regex("\\b(\\d+)\\s*(?:calendar\\s+)?days?\\b").findAll(lowerText)
            .mapNotNull { it.groupValues[1].toLongOrNull() }
            .toList()
        val wordMatches = Regex("\\b([a-z-]+)\\s*(?:\\(\\d+\\)\\s*)?days?\\b").findAll(lowerText)
            .mapNotNull { NumberToWordsFormatter.parseWords(it.groupValues[1]) }
            .toList()
        val allMentioned = (digitMatches + wordMatches).distinct()
        val contradictory = allMentioned.filter { it !in allowed }
        if (contradictory.isNotEmpty()) {
            violations += "$label in edited wording (${contradictory.joinToString()} day(s)) contradicts structured duration ($expectedDays day(s))."
            return
        }
        val hasExpectedDigits = Regex("\\b$expectedDays\\b").containsMatchIn(lowerText) &&
            Regex("\\b$expectedDays\\s*(?:calendar\\s+)?days?\\b").containsMatchIn(lowerText)
        val wordForm = NumberToWordsFormatter.toWords(expectedDays)
        val hasExpectedWords = wordForm != null &&
            Regex("\\b${Regex.escape(wordForm)}\\b").containsMatchIn(lowerText)
        if (!hasExpectedDigits && !hasExpectedWords) {
            violations += "Edited wording must accurately state $label ($expectedDays day(s))."
        }
    }

    private fun checkFitnessDecisionConsistent(
        lowerText: String,
        decision: FitnessDecision,
        restrictions: String,
        violations: MutableList<String>,
    ) {
        when (decision) {
            FitnessDecision.UNSELECTED -> Unit
            FitnessDecision.FIT -> {
                if (Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                    violations += "Edited wording contradicts the selected Fit assessment."
                }
            }
            FitnessDecision.UNFIT,
            FitnessDecision.TEMPORARILY_UNFIT -> {
                if (!Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                    violations += "Edited wording must reflect the selected Unfit assessment."
                }
            }
            FitnessDecision.FIT_WITH_RESTRICTIONS -> {
                if (Regex("\\bunfit\\b|\\bnot\\s+fit\\b").containsMatchIn(lowerText)) {
                    violations += "Edited wording contradicts the selected Fit with Restrictions assessment."
                }
                if (restrictions.isNotBlank()) {
                    checkTextFactPresent(lowerText, restrictions, "Recorded restrictions", violations)
                }
            }
        }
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

    fun parseWords(word: String): Long? {
        val clean = word.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null
        val oneIdx = ONES.indexOf(clean)
        if (oneIdx > 0) return oneIdx.toLong()
        val tenIdx = TENS.indexOf(clean)
        if (tenIdx >= 2) return (tenIdx * 10).toLong()
        val parts = clean.split('-')
        if (parts.size == 2) {
            val t = TENS.indexOf(parts[0])
            val o = ONES.indexOf(parts[1])
            if (t >= 2 && o in 1..9) return (t * 10 + o).toLong()
        }
        return null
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

        val styledParagraphs = mutableListOf<StyledParagraph>()
        val keyFacts = mutableListOf<Pair<String, String>>()

        fun addStyled(block: ParagraphBuilder.() -> Unit) {
            val builder = ParagraphBuilder()
            builder.block()
            styledParagraphs += builder.build()
        }

        when (payload) {
            is MedicalLeavePayload -> {
                val examDate = formatDate(payload.examinationDate)
                val startDate = formatDate(payload.restStartDate)
                val endDate = formatDate(payload.restEndDate)
                val days = payload.calculatedRestDays()
                val durationText = days?.let { NumberToWordsFormatter.formatDays(it) } ?: "the advised days"

                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    if (payload.basis == MedicalLeaveBasis.UNDER_TREATMENT_SINCE && payload.treatmentStartDate.isNotBlank()) {
                        append(" has been under medical care since ${formatDate(payload.treatmentStartDate)} and was clinically examined on $examDate. ")
                    } else {
                        append(" was clinically examined on $examDate. ")
                    }
                    if (payload.includeDiagnosis && payload.clinicalFindings.isNotBlank()) {
                        append("$pronounSubjCap is suffering from ")
                        appendBold(cleanSentenceBody(payload.clinicalFindings))
                        append(" and requires medical rest. ")
                    } else {
                        append("$pronounSubjCap requires medical rest on medical grounds. ")
                    }
                    append("A period of absence from duty for ")
                    appendBold(durationText)
                    append(" from ")
                    appendBold(startDate)
                    append(" to ")
                    appendBold(endDate)
                    append(", both days inclusive, is recommended for recovery.")
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Leave Period" to "$startDate to $endDate"
                if (days != null) {
                    keyFacts += "Total Duration" to NumberToWordsFormatter.formatDays(days)
                }
            }

            is MedicalFitnessPayload -> {
                val examDate = formatDate(payload.examinationDate)
                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" was clinically examined on $examDate for ${cleanSentenceBody(payload.examinationPurpose)}.")
                }

                if (payload.includeDiagnosis && payload.recoveredFrom.isNotBlank()) {
                    addStyled {
                        append("$pronounSubjCap has recovered from ")
                        appendBold(cleanSentenceBody(payload.recoveredFrom))
                        append(".")
                    }
                } else if (payload.includeDiagnosis && payload.fitnessAssessment.isNotBlank()) {
                    addStyled {
                        append("Clinical assessment: ")
                        appendBold(ensurePeriod(payload.fitnessAssessment))
                    }
                }

                addStyled {
                    when (payload.fitnessDecision) {
                        FitnessDecision.FIT -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically fit")
                            append(".")
                        }
                        FitnessDecision.FIT_WITH_RESTRICTIONS -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically fit subject to the stated restrictions")
                            append(".")
                        }
                        FitnessDecision.TEMPORARILY_UNFIT -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("temporarily unfit")
                            append(".")
                        }
                        FitnessDecision.UNFIT -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically unfit")
                            append(".")
                        }
                        FitnessDecision.UNSELECTED -> append("Clinical assessment has been completed.")
                    }
                }

                if (payload.noInfectiousSigns) {
                    addStyled { append("No clinical signs of infectious or communicable disease were observed at examination.") }
                }
                if (payload.reviewDate.isNotBlank()) {
                    addStyled { append("Re-evaluation is advised on ${formatDate(payload.reviewDate)}.") }
                }
                if (payload.validUntil.isNotBlank()) {
                    addStyled { append("This certificate is valid until ${formatDate(payload.validUntil)}.") }
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append("Remarks / Restrictions: ${ensurePeriod(it)}") }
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
                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" was clinically examined on $examDate for joining duty as ${payload.designation.trim()} at ${payload.employerName.trim()}.")
                }

                if (payload.jobNature.isNotBlank()) {
                    addStyled { append("Declared nature of duty: ${ensurePeriod(payload.jobNature)}") }
                }
                if (payload.includeDiagnosis && payload.basicExamination.isNotBlank()) {
                    addStyled {
                        append("Examination summary: ")
                        appendBold(ensurePeriod(payload.basicExamination))
                    }
                }

                addStyled {
                    when (payload.fitnessDecision) {
                        FitnessDecision.FIT -> {
                            append("Based on the clinical evaluation, $pronounSubj is ")
                            appendBold("medically fit")
                            append(" for the stated role.")
                        }
                        FitnessDecision.FIT_WITH_RESTRICTIONS -> {
                            append("Based on the clinical evaluation, $pronounSubj is ")
                            appendBold("medically fit for the stated role subject to restrictions")
                            append(".")
                        }
                        FitnessDecision.TEMPORARILY_UNFIT -> {
                            append("Based on the clinical evaluation, $pronounSubj is ")
                            appendBold("temporarily unfit")
                            append(" for the stated role.")
                        }
                        FitnessDecision.UNFIT -> {
                            append("Based on the clinical evaluation, $pronounSubj is ")
                            appendBold("medically unfit")
                            append(" for the stated role.")
                        }
                        FitnessDecision.UNSELECTED -> append("Medical evaluation for the stated role has been completed.")
                    }
                }

                if (payload.doctorOpinion.isNotBlank()) {
                    addStyled { append(ensurePeriod(payload.doctorOpinion)) }
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append("Remarks / Restrictions: ${ensurePeriod(it)}") }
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

                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    if (rootRefText.isNotEmpty() && rootRefText != refText) {
                        append(", initially granted medical leave from ")
                        appendBold(origStart)
                        append(" to ")
                        appendBold(origEnd)
                        append(" (Original: $rootRefText, preceding: $refText), was re-examined on $reExamDate.")
                    } else {
                        append(", previously granted medical leave from ")
                        appendBold(origStart)
                        append(" to ")
                        appendBold(origEnd)
                        append(" (Reference: $refText), was re-examined on $reExamDate.")
                    }
                }

                if (payload.includeDiagnosis && payload.extensionReason.isNotBlank()) {
                    addStyled {
                        append("Continued medical rest is required due to ")
                        appendBold(cleanSentenceBody(payload.extensionReason))
                        append(".")
                    }
                } else {
                    addStyled { append("Continued medical rest is required on medical grounds.") }
                }

                addStyled {
                    append("An extension of medical leave for ")
                    appendBold(extDuration)
                    append(" from ")
                    appendBold(extStart)
                    append(" to ")
                    appendBold(extEnd)
                    append(", both days inclusive, is recommended.")
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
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
                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" was clinically examined on $examDate in connection with ${cleanSentenceBody(payload.certificatePurpose)}.")
                }

                if (payload.includeDiagnosis && payload.clinicalFindings.isNotBlank()) {
                    addStyled { appendBold(ensurePeriod(payload.clinicalFindings)) }
                } else {
                    addStyled { append("Relevant clinical evaluation was completed on medical grounds.") }
                }
                payload.doctorRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
                }
                payload.additionalInfo.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
                }

                keyFacts += "Examination Date" to examDate
                keyFacts += "Purpose" to payload.certificatePurpose.trim()
            }

            is HospitalAdmissionPayload -> {
                val admDate = formatDate(payload.admissionDate)
                val timePart = payload.admissionTime.trim().takeIf { it.isNotEmpty() }?.let { " at $it" } ?: ""
                val wardPart = payload.wardOrDepartment.trim().takeIf { it.isNotEmpty() }?.let { " in $it" } ?: ""
                val admNoPart = payload.admissionNumber.trim().takeIf { it.isNotEmpty() }?.let { " (Admission No.: $it)" } ?: ""

                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" was admitted to ${context.institute.name} on ")
                    appendBold(admDate)
                    append("$timePart$wardPart$admNoPart.")
                }

                addStyled {
                    when (payload.admissionStatus) {
                        HospitalAdmissionStatus.CURRENTLY_ADMITTED -> {
                            append("$pronounSubjCap ")
                            appendBold("remains under inpatient care")
                            append(" at this facility.")
                        }
                        HospitalAdmissionStatus.DISCHARGED -> {
                            append("$pronounSubjCap ")
                            appendBold("was discharged on ${formatDate(payload.dischargeDate)}")
                            append(".")
                        }
                    }
                }

                if (payload.includeDiagnosis && payload.admissionPurpose.isNotBlank()) {
                    addStyled {
                        append("Clinical indication: ")
                        appendBold(ensurePeriod(payload.admissionPurpose))
                    }
                } else {
                    addStyled { append("Inpatient medical care was provided on medical grounds.") }
                }
                payload.hospitalDetails.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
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
                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" attended ${context.institute.name} on ")
                    appendBold(formattedVisits)
                    append("$timeClause for ${cleanSentenceBody(payload.attendancePurpose)}.")
                }

                if (payload.includeDiagnosis && payload.attendanceDetails.isNotBlank()) {
                    addStyled { appendBold(ensurePeriod(payload.attendanceDetails)) }
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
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

                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append(" was clinically examined on $examDate regarding fitness to travel$routeClause$modeClause $dateClause.")
                }

                if (payload.includeDiagnosis && payload.fitnessAssessment.isNotBlank()) {
                    addStyled { appendBold(ensurePeriod(payload.fitnessAssessment)) }
                }

                addStyled {
                    when (payload.travelDecision) {
                        TravelDecision.FIT_TO_TRAVEL -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically fit to undertake the planned travel")
                            append(".")
                        }
                        TravelDecision.FIT_WITH_PRECAUTIONS -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("fit to travel with medical precautions")
                            append(".")
                        }
                        TravelDecision.NOT_FIT_TO_TRAVEL -> {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("not medically fit to undertake the planned travel")
                            append(".")
                        }
                    }
                }

                if (payload.gestationWeeks.isNotBlank()) {
                    addStyled { append("Recorded gestation at examination: ${payload.gestationWeeks.trim()} weeks.") }
                }
                if (payload.specialAssistance.isNotBlank()) {
                    addStyled { append("Recommended travel assistance: ${ensurePeriod(payload.specialAssistance)}") }
                }
                payload.travelRestrictions.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append("Precautions / Restrictions: ${ensurePeriod(it)}") }
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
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
                addStyled {
                    append("This is to certify that ")
                    appendBold(patientName)
                    append("$classPart$rollPart of ${payload.institutionName.trim()} was clinically examined on $examDate.")
                }

                when (payload.schoolPurpose) {
                    SchoolMedicalPurpose.MEDICAL_LEAVE -> {
                        val start = formatDate(payload.absenceStartDate)
                        val end = formatDate(payload.absenceEndDate)
                        val days = payload.calculatedAbsenceDays()
                        val duration = days?.let { NumberToWordsFormatter.formatDays(it) } ?: "the advised days"
                        if (payload.includeDiagnosis && payload.medicalAssessment.isNotBlank()) {
                            addStyled {
                                append("$pronounSubjCap requires medical leave due to ")
                                appendBold(cleanSentenceBody(payload.medicalAssessment))
                                append(".")
                            }
                        } else {
                            addStyled { append("$pronounSubjCap requires medical leave on medical grounds.") }
                        }
                        addStyled {
                            append("Absence from classes for ")
                            appendBold(duration)
                            append(" from ")
                            appendBold(start)
                            append(" to ")
                            appendBold(end)
                            append(", both days inclusive, is recommended.")
                        }
                    }
                    SchoolMedicalPurpose.FITNESS_TO_RESUME -> {
                        addStyled {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically fit to resume regular classes")
                            append(".")
                        }
                    }
                    SchoolMedicalPurpose.SPORTS_OR_ACTIVITY -> {
                        addStyled {
                            append("Based on the clinical assessment, $pronounSubj is ")
                            appendBold("medically fit to participate in school or college sports and physical activities")
                            append(".")
                        }
                    }
                    SchoolMedicalPurpose.EXAM_EXEMPTION -> {
                        val examInfo = payload.affectedExamDates.trim().ifBlank {
                            if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                                "${formatDate(payload.absenceStartDate)} to ${formatDate(payload.absenceEndDate)}"
                            } else {
                                "the scheduled examination dates"
                            }
                        }
                        addStyled {
                            append("$pronounSubjCap was ")
                            appendBold("medically unable to attend examination(s) on $examInfo")
                            append(" on medical grounds.")
                        }
                    }
                }

                val resolvedGuardianName = context.patient.relativeName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: payload.guardianName.trim().takeIf { it.isNotEmpty() }
                if (resolvedGuardianName != null) {
                    val relation = if (!context.patient.relativeName.isNullOrBlank()) {
                        context.patient.resolvedRelationshipLabel() ?: "Parent / Guardian"
                    } else {
                        payload.guardianRelation.trim().ifBlank { "Parent / Guardian" }
                    }
                    addStyled { append("$relation: $resolvedGuardianName.") }
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let {
                    addStyled { append(ensurePeriod(it)) }
                }

                keyFacts += "Institution" to payload.institutionName.trim()
                keyFacts += "Purpose" to payload.schoolPurpose.label
                keyFacts += "Examination Date" to examDate
                if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                    keyFacts += "Absence Period" to "${formatDate(payload.absenceStartDate)} to ${formatDate(payload.absenceEndDate)}"
                }
            }
        }

        val paragraphs = styledParagraphs.map { it.text }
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
            styledParagraphs = styledParagraphs,
        )
    }

    private class ParagraphBuilder {
        private val sb = StringBuilder()
        private val ranges = mutableListOf<IntRange>()

        fun append(text: String) {
            sb.append(text)
        }

        fun appendBold(text: String) {
            if (text.isEmpty()) return
            val start = sb.length
            sb.append(text)
            ranges += start until sb.length
        }

        fun build(): StyledParagraph = StyledParagraph(sb.toString(), ranges)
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
