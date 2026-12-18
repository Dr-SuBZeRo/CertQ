package com.certq.core.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class CertificateDraftStatus(val label: String) {
    DRAFT("Draft"),
    READY_FOR_REVIEW("Ready for Review"),
    ARCHIVED_DRAFT("Archived Draft"),
    ;

    val isEditable: Boolean
        get() = this == DRAFT || this == READY_FOR_REVIEW

    companion object {
        fun fromStored(raw: String): CertificateDraftStatus? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }

        fun isDraftStatus(raw: String): Boolean = fromStored(raw) != null
    }
}

enum class FitnessDecision(val label: String) {
    UNSELECTED("Select fitness decision"),
    FIT("Fit"),
    FIT_WITH_RESTRICTIONS("Fit with Restrictions"),
    TEMPORARILY_UNFIT("Temporarily Unfit"),
    UNFIT("Unfit"),
    ;

    companion object {
        fun fromStored(raw: String?): FitnessDecision =
            entries.firstOrNull { it.name == raw } ?: UNSELECTED
    }
}

enum class PronounChoice(
    val label: String,
    val subject: String,
    val objectForm: String,
    val possessive: String,
) {
    NEUTRAL("Neutral (the patient)", "the patient", "the patient", "the patient's"),
    HE_HIM("He / Him / His", "he", "him", "his"),
    SHE_HER("She / Her / Hers", "she", "her", "her"),
    THEY_THEM("They / Them / Their", "they", "them", "their"),
    ;

    fun subjectCapitalized(): String = subject.replaceFirstChar { it.uppercaseChar() }

    companion object {
        fun fromStored(raw: String?): PronounChoice =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEUTRAL
    }
}

enum class MedicalLeaveBasis(val label: String) {
    EXAMINATION_ON_DATE("Clinical examination on date"),
    UNDER_TREATMENT_SINCE("Under medical care since"),
    ;

    companion object {
        fun fromStored(raw: String?): MedicalLeaveBasis =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXAMINATION_ON_DATE
    }
}

enum class HospitalAdmissionStatus(val label: String) {
    CURRENTLY_ADMITTED("Currently Admitted"),
    DISCHARGED("Discharged"),
    ;

    companion object {
        fun fromStored(raw: String?): HospitalAdmissionStatus? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class TravelDecision(val label: String) {
    FIT_TO_TRAVEL("Fit to Travel"),
    FIT_WITH_PRECAUTIONS("Fit to Travel with Precautions"),
    NOT_FIT_TO_TRAVEL("Not Fit to Travel"),
    ;

    companion object {
        fun fromStored(raw: String?): TravelDecision =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FIT_TO_TRAVEL
    }
}

enum class SchoolMedicalPurpose(val label: String) {
    MEDICAL_LEAVE("Medical Leave"),
    FITNESS_TO_RESUME("Fitness to Resume Classes"),
    SPORTS_OR_ACTIVITY("Sports / Physical Activity Fitness"),
    EXAM_EXEMPTION("Examination Exemption"),
    ;

    companion object {
        fun fromStored(raw: String?): SchoolMedicalPurpose =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDICAL_LEAVE
    }
}

sealed interface CertificatePayload {
    val type: CertificateType
    val includeDiagnosis: Boolean
    val addressee: String
    val pronounChoice: PronounChoice
}

data class MedicalLeavePayload(
    val examinationDate: String = "",
    val clinicalFindings: String = "",
    val restStartDate: String = "",
    val restEndDate: String = "",
    val additionalRemarks: String = "",
    val basis: MedicalLeaveBasis = MedicalLeaveBasis.EXAMINATION_ON_DATE,
    val treatmentStartDate: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_LEAVE

    fun calculatedRestDays(): Long? = inclusiveDaysBetween(restStartDate, restEndDate)
}

data class MedicalFitnessPayload(
    val examinationDate: String = "",
    val examinationPurpose: String = "",
    val fitnessAssessment: String = "",
    val fitnessDecision: FitnessDecision = FitnessDecision.UNSELECTED,
    val remarksOrRestrictions: String = "",
    val recoveredFrom: String = "",
    val reviewDate: String = "",
    val validUntil: String = "",
    val noInfectiousSigns: Boolean = false,
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_FITNESS
}

data class JobJoiningFitnessPayload(
    val examinationDate: String = "",
    val employerName: String = "",
    val designation: String = "",
    val fitnessAssessment: String = "",
    val fitnessDecision: FitnessDecision = FitnessDecision.UNSELECTED,
    val remarksOrRestrictions: String = "",
    val jobNature: String = "",
    val basicExamination: String = "",
    val doctorOpinion: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.JOB_JOINING_FITNESS
}

data class MedicalLeaveExtensionPayload(
    val originalCertificateId: Long? = null,
    val originalCertificateReference: String = "",
    val originalLeaveStartDate: String = "",
    val originalLeaveEndDate: String = "",
    val extensionExaminationDate: String = "",
    val extendedLeaveStartDate: String = "",
    val extendedLeaveEndDate: String = "",
    val extensionReason: String = "",
    val additionalRemarks: String = "",
    val originalRootCertificateId: Long? = null,
    val originalRootCertificateReference: String = "",
    val parentLeaveStartDate: String = "",
    val parentLeaveEndDate: String = "",
    val gapOrOverlapAcknowledged: Boolean = false,
    val acknowledgedParentCertificateId: Long? = null,
    val acknowledgedParentReference: String = "",
    val acknowledgedRootCertificateId: Long? = null,
    val acknowledgedRootReference: String = "",
    val acknowledgedParentLeaveEndDate: String = "",
    val acknowledgedExtendedStartDate: String = "",
    val acknowledgedExtendedEndDate: String = "",
    val extensionStartEditedByDoctor: Boolean = false,
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_LEAVE_EXTENSION

    fun calculatedExtendedDays(): Long? = inclusiveDaysBetween(extendedLeaveStartDate, extendedLeaveEndDate)

    fun effectiveParentLeaveEndDate(): String =
        parentLeaveEndDate.trim().ifBlank { originalLeaveEndDate.trim() }

    fun effectiveParentLeaveStartDate(): String =
        parentLeaveStartDate.trim().ifBlank { originalLeaveStartDate.trim() }

    fun isGapOrOverlapAcknowledgedForCurrentDates(): Boolean =
        gapOrOverlapAcknowledged &&
            acknowledgedParentCertificateId == originalCertificateId &&
            acknowledgedParentReference == originalCertificateReference.trim() &&
            acknowledgedRootCertificateId == originalRootCertificateId &&
            acknowledgedRootReference == originalRootCertificateReference.trim() &&
            acknowledgedParentLeaveEndDate == effectiveParentLeaveEndDate() &&
            acknowledgedExtendedStartDate == extendedLeaveStartDate.trim() &&
            acknowledgedExtendedEndDate == extendedLeaveEndDate.trim()
}

data class GeneralMedicalPayload(
    val examinationDate: String = "",
    val certificatePurpose: String = "",
    val clinicalFindings: String = "",
    val doctorRemarks: String = "",
    val additionalInfo: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.GENERAL_MEDICAL
}

data class HospitalAdmissionPayload(
    val admissionDate: String = "",
    val admissionPurpose: String = "",
    val hospitalDetails: String = "",
    val dischargeDate: String = "",
    val additionalRemarks: String = "",
    val admissionTime: String = "",
    val admissionNumber: String = "",
    val wardOrDepartment: String = "",
    val admissionStatus: HospitalAdmissionStatus = HospitalAdmissionStatus.CURRENTLY_ADMITTED,
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.HOSPITAL_ADMISSION
}

data class MedicalAttendancePayload(
    val attendanceStartDate: String = "",
    val attendanceEndDate: String = "",
    val attendancePurpose: String = "",
    val attendanceDetails: String = "",
    val additionalRemarks: String = "",
    val visitDates: List<String> = emptyList(),
    val attendanceTimeFrom: String = "",
    val attendanceTimeTo: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_ATTENDANCE

    fun effectiveVisitDates(): List<String> {
        val explicit = visitDates.map { it.trim() }.filter { it.isNotEmpty() }
        if (explicit.isNotEmpty()) return explicit
        val start = attendanceStartDate.trim()
        val end = attendanceEndDate.trim()
        return when {
            start.isNotEmpty() && end.isNotEmpty() && start != end -> listOf(start, end)
            start.isNotEmpty() -> listOf(start)
            else -> emptyList()
        }
    }

    fun calculatedAttendanceDays(): Long? {
        val explicit = visitDates.map { it.trim() }.filter { it.isNotEmpty() }
        if (explicit.isNotEmpty()) return explicit.distinct().size.toLong()
        if (attendanceStartDate.isBlank()) return null
        val end = attendanceEndDate.ifBlank { attendanceStartDate }
        return inclusiveDaysBetween(attendanceStartDate, end)
    }
}

data class TravelFitnessPayload(
    val examinationDate: String = "",
    val travelStartDate: String = "",
    val travelEndDate: String = "",
    val travelMode: String = "",
    val fitnessAssessment: String = "",
    val travelRestrictions: String = "",
    val additionalRemarks: String = "",
    val travelFrom: String = "",
    val travelTo: String = "",
    val travelDecision: TravelDecision = TravelDecision.FIT_TO_TRAVEL,
    val gestationWeeks: String = "",
    val specialAssistance: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.TRAVEL_FITNESS
}

data class SchoolCollegeMedicalPayload(
    val institutionName: String = "",
    val classOrCourse: String = "",
    val examinationDate: String = "",
    val absenceStartDate: String = "",
    val absenceEndDate: String = "",
    val medicalAssessment: String = "",
    val additionalRemarks: String = "",
    val rollOrAdmissionNo: String = "",
    val guardianName: String = "",
    val guardianRelation: String = "",
    val schoolPurpose: SchoolMedicalPurpose = SchoolMedicalPurpose.MEDICAL_LEAVE,
    val affectedExamDates: String = "",
    override val includeDiagnosis: Boolean = false,
    override val addressee: String = "",
    override val pronounChoice: PronounChoice = PronounChoice.NEUTRAL,
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.SCHOOL_COLLEGE_MEDICAL

    fun calculatedAbsenceDays(): Long? = inclusiveDaysBetween(absenceStartDate, absenceEndDate)
}

fun defaultPayloadFor(type: CertificateType): CertificatePayload = when (type) {
    CertificateType.MEDICAL_LEAVE -> MedicalLeavePayload()
    CertificateType.MEDICAL_FITNESS -> MedicalFitnessPayload()
    CertificateType.JOB_JOINING_FITNESS -> JobJoiningFitnessPayload()
    CertificateType.MEDICAL_LEAVE_EXTENSION -> MedicalLeaveExtensionPayload()
    CertificateType.GENERAL_MEDICAL -> GeneralMedicalPayload()
    CertificateType.HOSPITAL_ADMISSION -> HospitalAdmissionPayload()
    CertificateType.MEDICAL_ATTENDANCE -> MedicalAttendancePayload()
    CertificateType.TRAVEL_FITNESS -> TravelFitnessPayload()
    CertificateType.SCHOOL_COLLEGE_MEDICAL -> SchoolCollegeMedicalPayload()
}

fun parseCertificateType(raw: String): CertificateType? =
    CertificateType.entries.firstOrNull {
        it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
    }

fun inclusiveDaysBetween(startIso: String, endIso: String): Long? {
    val start = runCatching { LocalDate.parse(startIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull() ?: return null
    val end = runCatching { LocalDate.parse(endIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull() ?: return null
    if (end.isBefore(start)) return null
    return ChronoUnit.DAYS.between(start, end) + 1L
}

fun suggestNextDayIso(endIso: String): String? {
    val end = runCatching { LocalDate.parse(endIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull() ?: return null
    return end.plusDays(1L).format(DateTimeFormatter.ISO_LOCAL_DATE)
}

fun extractLeaveDatesFromPayload(type: CertificateType, payloadJson: String): Pair<String, String>? {
    val payload = CertificatePayloadCodec.deserialize(type, payloadJson).getOrNull() ?: return null
    return when (payload) {
        is MedicalLeavePayload -> payload.restStartDate to payload.restEndDate
        is MedicalLeaveExtensionPayload -> payload.extendedLeaveStartDate to payload.extendedLeaveEndDate
        else -> null
    }
}

data class ResolvedExtensionParentInfo(
    val parentId: Long,
    val parentCertificateNumber: String,
    val parentStartDate: String,
    val parentEndDate: String,
    val rootCertificateId: Long,
    val rootCertificateNumber: String,
    val rootStartDate: String,
    val rootEndDate: String,
    val suggestedNextDayStart: String?,
)

sealed interface ExtensionParentResolutionResult {
    data class Resolved(val info: ResolvedExtensionParentInfo) : ExtensionParentResolutionResult
    data class Unresolved(val reason: String) : ExtensionParentResolutionResult
}

data class VerifiedExtensionChain(
    val immediateParent: com.certq.core.data.local.entity.CertificateEntity,
    val immediateParentStart: LocalDate,
    val immediateParentEnd: LocalDate,
    val root: com.certq.core.data.local.entity.CertificateEntity,
    val rootStart: LocalDate,
    val rootEnd: LocalDate,
    val ancestorIntervals: List<Pair<LocalDate, LocalDate>>,
)

sealed interface ExtensionChainVerificationResult {
    data class Valid(val chain: VerifiedExtensionChain) : ExtensionChainVerificationResult
    data class Invalid(val reason: String) : ExtensionChainVerificationResult
}

object ExtensionChainVerifier {
    const val MAX_CHAIN_DEPTH = 10

    private data class AncestorStep(
        val entity: com.certq.core.data.local.entity.CertificateEntity,
        val payload: MedicalLeaveExtensionPayload,
        val start: LocalDate,
        val end: LocalDate,
    )

    fun verifyParentChainSync(
        parentId: Long,
        expectedPatientId: Long,
        excludedDraftId: Long? = null,
        candidatesById: Map<Long, com.certq.core.data.local.entity.CertificateEntity>,
        maxDepth: Int = MAX_CHAIN_DEPTH,
    ): ExtensionChainVerificationResult {
        if (parentId <= 0L || (excludedDraftId != null && parentId == excludedDraftId)) {
            return ExtensionChainVerificationResult.Invalid(
                "A certificate cannot reference itself as its original leave parent.",
            )
        }
        val visited = mutableSetOf<Long>()
        if (excludedDraftId != null) visited += excludedDraftId

        val intervals = mutableListOf<Pair<LocalDate, LocalDate>>()
        val extensionAncestors = mutableListOf<AncestorStep>()
        var currentId: Long? = parentId
        var hops = 0
        var immediateParent: com.certq.core.data.local.entity.CertificateEntity? = null
        var immediateParentDates: Pair<LocalDate, LocalDate>? = null
        var rootEntity: com.certq.core.data.local.entity.CertificateEntity? = null
        var rootDates: Pair<LocalDate, LocalDate>? = null

        while (currentId != null) {
            hops++
            if (hops > maxDepth) {
                return ExtensionChainVerificationResult.Invalid(
                    "Medical leave extension chain exceeds the maximum supported depth of $maxDepth.",
                )
            }
            if (!visited.add(currentId)) {
                return ExtensionChainVerificationResult.Invalid(
                    "Circular reference detected in medical leave extension chain.",
                )
            }
            val entity = candidatesById[currentId]
                ?: return ExtensionChainVerificationResult.Invalid(
                    "Referenced parent or ancestor certificate (#$currentId) was not found.",
                )
            val stepResult = inspectStep(
                entity = entity,
                expectedPatientId = expectedPatientId,
                isImmediateParent = hops == 1,
                intervals = intervals,
                extensionAncestors = extensionAncestors,
            )
            when (stepResult) {
                is StepResult.Invalid -> return ExtensionChainVerificationResult.Invalid(stepResult.reason)
                is StepResult.Root -> {
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = stepResult.start to stepResult.end
                    }
                    rootEntity = entity
                    rootDates = stepResult.start to stepResult.end
                    currentId = null
                }
                is StepResult.Extension -> {
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = stepResult.start to stepResult.end
                    }
                    currentId = stepResult.nextParentId
                }
            }
        }

        return finalizeChain(
            immediateParent = immediateParent,
            immediateParentDates = immediateParentDates,
            rootEntity = rootEntity,
            rootDates = rootDates,
            extensionAncestors = extensionAncestors,
            intervals = intervals,
        )
    }

    suspend fun verifyParentChain(
        parentId: Long,
        expectedPatientId: Long,
        excludedDraftId: Long? = null,
        maxDepth: Int = MAX_CHAIN_DEPTH,
        loadById: suspend (Long) -> com.certq.core.data.local.entity.CertificateEntity?,
    ): ExtensionChainVerificationResult {
        if (parentId <= 0L || (excludedDraftId != null && parentId == excludedDraftId)) {
            return ExtensionChainVerificationResult.Invalid(
                "A certificate cannot reference itself as its original leave parent.",
            )
        }
        val visited = mutableSetOf<Long>()
        if (excludedDraftId != null) visited += excludedDraftId

        val intervals = mutableListOf<Pair<LocalDate, LocalDate>>()
        val extensionAncestors = mutableListOf<AncestorStep>()
        var currentId: Long? = parentId
        var hops = 0
        var immediateParent: com.certq.core.data.local.entity.CertificateEntity? = null
        var immediateParentDates: Pair<LocalDate, LocalDate>? = null
        var rootEntity: com.certq.core.data.local.entity.CertificateEntity? = null
        var rootDates: Pair<LocalDate, LocalDate>? = null

        while (currentId != null) {
            hops++
            if (hops > maxDepth) {
                return ExtensionChainVerificationResult.Invalid(
                    "Medical leave extension chain exceeds the maximum supported depth of $maxDepth.",
                )
            }
            if (!visited.add(currentId)) {
                return ExtensionChainVerificationResult.Invalid(
                    "Circular reference detected in medical leave extension chain.",
                )
            }
            val entity = loadById(currentId)
                ?: return ExtensionChainVerificationResult.Invalid(
                    "Referenced parent or ancestor certificate (#$currentId) was not found.",
                )
            val stepResult = inspectStep(
                entity = entity,
                expectedPatientId = expectedPatientId,
                isImmediateParent = hops == 1,
                intervals = intervals,
                extensionAncestors = extensionAncestors,
            )
            when (stepResult) {
                is StepResult.Invalid -> return ExtensionChainVerificationResult.Invalid(stepResult.reason)
                is StepResult.Root -> {
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = stepResult.start to stepResult.end
                    }
                    rootEntity = entity
                    rootDates = stepResult.start to stepResult.end
                    currentId = null
                }
                is StepResult.Extension -> {
                    if (hops == 1) {
                        immediateParent = entity
                        immediateParentDates = stepResult.start to stepResult.end
                    }
                    currentId = stepResult.nextParentId
                }
            }
        }

        return finalizeChain(
            immediateParent = immediateParent,
            immediateParentDates = immediateParentDates,
            rootEntity = rootEntity,
            rootDates = rootDates,
            extensionAncestors = extensionAncestors,
            intervals = intervals,
        )
    }

    private sealed interface StepResult {
        data class Invalid(val reason: String) : StepResult
        data class Root(val start: LocalDate, val end: LocalDate) : StepResult
        data class Extension(val start: LocalDate, val end: LocalDate, val nextParentId: Long) : StepResult
    }

    private fun inspectStep(
        entity: com.certq.core.data.local.entity.CertificateEntity,
        expectedPatientId: Long,
        @Suppress("UNUSED_PARAMETER") isImmediateParent: Boolean,
        intervals: MutableList<Pair<LocalDate, LocalDate>>,
        extensionAncestors: MutableList<AncestorStep>,
    ): StepResult {
        val currentId = entity.id
        if (entity.patientId != expectedPatientId) {
            return StepResult.Invalid("Referenced parent or ancestor certificate (#$currentId) belongs to a different patient.")
        }
        if (entity.status != CertificateLifecycleStatus.ISSUED.name) {
            return StepResult.Invalid("Only currently issued Medical Leave or Medical Leave Extension certificates can be extended.")
        }
        val certNo = entity.certificateNumber?.trim()
        if (certNo.isNullOrEmpty()) {
            return StepResult.Invalid("Referenced parent or ancestor certificate (#$currentId) has no allocated certificate number.")
        }
        val entityType = parseCertificateType(entity.certificateType)
            ?: return StepResult.Invalid("Unknown certificate type on ancestor #$currentId.")
        if (entityType != CertificateType.MEDICAL_LEAVE && entityType != CertificateType.MEDICAL_LEAVE_EXTENSION) {
            return StepResult.Invalid("Referenced parent or ancestor certificate (#$currentId) is not a Medical Leave or Medical Leave Extension.")
        }
        val decoded = CertificatePayloadCodec.deserialize(entityType, entity.payloadJson).getOrElse {
            return StepResult.Invalid("Ancestor certificate (#$currentId) has an invalid or undecodable payload.")
        }
        return when (decoded) {
            is MedicalLeavePayload -> {
                val start = runCatching { LocalDate.parse(decoded.restStartDate.trim()) }.getOrNull()
                    ?: return StepResult.Invalid("Ancestor #$currentId has an invalid leave start date.")
                val end = runCatching { LocalDate.parse(decoded.restEndDate.trim()) }.getOrNull()
                    ?: return StepResult.Invalid("Ancestor #$currentId has an invalid leave end date.")
                if (end.isBefore(start)) {
                    return StepResult.Invalid("Ancestor #$currentId has an inverted leave date range.")
                }
                intervals += start to end
                StepResult.Root(start, end)
            }
            is MedicalLeaveExtensionPayload -> {
                val start = runCatching { LocalDate.parse(decoded.extendedLeaveStartDate.trim()) }.getOrNull()
                    ?: return StepResult.Invalid("Ancestor #$currentId has an invalid extended start date.")
                val end = runCatching { LocalDate.parse(decoded.extendedLeaveEndDate.trim()) }.getOrNull()
                    ?: return StepResult.Invalid("Ancestor #$currentId has an invalid extended end date.")
                if (end.isBefore(start)) {
                    return StepResult.Invalid("Ancestor #$currentId has an inverted extended date range.")
                }
                intervals += start to end
                extensionAncestors += AncestorStep(entity, decoded, start, end)
                val nextParentId = decoded.originalCertificateId
                if (nextParentId == null || nextParentId <= 0L) {
                    return StepResult.Invalid("Extension ancestor #$currentId does not trace back to an internal Medical Leave certificate.")
                }
                StepResult.Extension(start, end, nextParentId)
            }
            else -> StepResult.Invalid("Unsupported ancestor payload type on #$currentId.")
        }
    }

    private fun finalizeChain(
        immediateParent: com.certq.core.data.local.entity.CertificateEntity?,
        immediateParentDates: Pair<LocalDate, LocalDate>?,
        rootEntity: com.certq.core.data.local.entity.CertificateEntity?,
        rootDates: Pair<LocalDate, LocalDate>?,
        extensionAncestors: List<AncestorStep>,
        intervals: List<Pair<LocalDate, LocalDate>>,
    ): ExtensionChainVerificationResult {
        val immParent = immediateParent
            ?: return ExtensionChainVerificationResult.Invalid("Immediate parent certificate could not be verified.")
        val (immStart, immEnd) = immediateParentDates
            ?: return ExtensionChainVerificationResult.Invalid("Immediate parent leave dates could not be verified.")
        val root = rootEntity
            ?: return ExtensionChainVerificationResult.Invalid("Extension chain did not terminate at an issued Medical Leave certificate.")
        val (rootStart, rootEnd) = rootDates
            ?: return ExtensionChainVerificationResult.Invalid("Original Medical Leave dates could not be verified.")
        val rootCertNo = root.certificateNumber?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return ExtensionChainVerificationResult.Invalid("Root Medical Leave certificate has no certificate number.")
        val rootStartIso = rootStart.toString()
        val rootEndIso = rootEnd.toString()

        extensionAncestors.forEachIndexed { idx, step ->
            val nextParentEntity: com.certq.core.data.local.entity.CertificateEntity
            val nextStart: LocalDate
            val nextEnd: LocalDate
            if (idx + 1 < extensionAncestors.size) {
                val nextStep = extensionAncestors[idx + 1]
                nextParentEntity = nextStep.entity
                nextStart = nextStep.start
                nextEnd = nextStep.end
            } else {
                nextParentEntity = root
                nextStart = rootStart
                nextEnd = rootEnd
            }
            val ancId = step.entity.id
            val ancPayload = step.payload
            if (ancPayload.originalCertificateId != nextParentEntity.id) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId parent ID mismatch.")
            }
            if (ancPayload.originalCertificateReference.trim() != nextParentEntity.certificateNumber?.trim()) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId parent certificate reference mismatch.")
            }
            if (ancPayload.parentLeaveStartDate.trim() != nextStart.toString()) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId immediate-parent start date mismatch.")
            }
            if (ancPayload.parentLeaveEndDate.trim() != nextEnd.toString()) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId immediate-parent end date mismatch.")
            }
            if (ancPayload.originalRootCertificateId != root.id) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId original root ID mismatch.")
            }
            if (ancPayload.originalRootCertificateReference.trim() != rootCertNo) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId original root certificate reference mismatch.")
            }
            if (ancPayload.originalLeaveStartDate.trim() != rootStartIso) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId original leave start date mismatch.")
            }
            if (ancPayload.originalLeaveEndDate.trim() != rootEndIso) {
                return ExtensionChainVerificationResult.Invalid("Historical extension #$ancId original leave end date mismatch.")
            }
        }

        return ExtensionChainVerificationResult.Valid(
            VerifiedExtensionChain(
                immediateParent = immParent,
                immediateParentStart = immStart,
                immediateParentEnd = immEnd,
                root = root,
                rootStart = rootStart,
                rootEnd = rootEnd,
                ancestorIntervals = intervals,
            ),
        )
    }
}

fun resolveExtensionParentInfo(
    parentId: Long,
    candidatesById: Map<Long, com.certq.core.data.local.entity.CertificateEntity>,
    maxDepth: Int = ExtensionChainVerifier.MAX_CHAIN_DEPTH,
): ResolvedExtensionParentInfo? =
    (resolveExtensionParentResult(parentId, candidatesById, maxDepth) as? ExtensionParentResolutionResult.Resolved)?.info

fun resolveExtensionParentResult(
    parentId: Long,
    candidatesById: Map<Long, com.certq.core.data.local.entity.CertificateEntity>,
    maxDepth: Int = ExtensionChainVerifier.MAX_CHAIN_DEPTH,
): ExtensionParentResolutionResult {
    val parent = candidatesById[parentId]
        ?: return ExtensionParentResolutionResult.Unresolved("Selected parent certificate was not found.")
    return when (
        val res = ExtensionChainVerifier.verifyParentChainSync(
            parentId = parentId,
            expectedPatientId = parent.patientId,
            excludedDraftId = null,
            candidatesById = candidatesById,
            maxDepth = maxDepth,
        )
    ) {
        is ExtensionChainVerificationResult.Invalid -> ExtensionParentResolutionResult.Unresolved(res.reason)
        is ExtensionChainVerificationResult.Valid -> {
            val c = res.chain
            val parentStartStr = c.immediateParentStart.toString()
            val parentEndStr = c.immediateParentEnd.toString()
            ExtensionParentResolutionResult.Resolved(
                ResolvedExtensionParentInfo(
                    parentId = c.immediateParent.id,
                    parentCertificateNumber = c.immediateParent.certificateNumber?.trim().orEmpty(),
                    parentStartDate = parentStartStr,
                    parentEndDate = parentEndStr,
                    rootCertificateId = c.root.id,
                    rootCertificateNumber = c.root.certificateNumber?.trim().orEmpty(),
                    rootStartDate = c.rootStart.toString(),
                    rootEndDate = c.rootEnd.toString(),
                    suggestedNextDayStart = suggestNextDayIso(parentEndStr),
                ),
            )
        }
    }
}

object CertificatePayloadCodec {
    private const val KEY_TYPE = "type"

    fun serialize(payload: CertificatePayload): String {
        val obj = JSONObject()
        obj.put(KEY_TYPE, payload.type.id)
        obj.put("includeDiagnosis", payload.includeDiagnosis)
        obj.put("addressee", payload.addressee)
        obj.put("pronounChoice", payload.pronounChoice.name)
        when (payload) {
            is MedicalLeavePayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("clinicalFindings", payload.clinicalFindings)
                obj.put("restStartDate", payload.restStartDate)
                obj.put("restEndDate", payload.restEndDate)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("basis", payload.basis.name)
                obj.put("treatmentStartDate", payload.treatmentStartDate)
            }
            is MedicalFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("examinationPurpose", payload.examinationPurpose)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("fitnessDecision", payload.fitnessDecision.name)
                obj.put("remarksOrRestrictions", payload.remarksOrRestrictions)
                obj.put("recoveredFrom", payload.recoveredFrom)
                obj.put("reviewDate", payload.reviewDate)
                obj.put("validUntil", payload.validUntil)
                obj.put("noInfectiousSigns", payload.noInfectiousSigns)
            }
            is JobJoiningFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("employerName", payload.employerName)
                obj.put("designation", payload.designation)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("fitnessDecision", payload.fitnessDecision.name)
                obj.put("remarksOrRestrictions", payload.remarksOrRestrictions)
                obj.put("jobNature", payload.jobNature)
                obj.put("basicExamination", payload.basicExamination)
                obj.put("doctorOpinion", payload.doctorOpinion)
            }
            is MedicalLeaveExtensionPayload -> {
                if (payload.originalCertificateId != null) {
                    obj.put("originalCertificateId", payload.originalCertificateId)
                }
                obj.put("originalCertificateReference", payload.originalCertificateReference)
                obj.put("originalLeaveStartDate", payload.originalLeaveStartDate)
                obj.put("originalLeaveEndDate", payload.originalLeaveEndDate)
                if (payload.originalRootCertificateId != null) {
                    obj.put("originalRootCertificateId", payload.originalRootCertificateId)
                }
                obj.put("originalRootCertificateReference", payload.originalRootCertificateReference)
                obj.put("parentLeaveStartDate", payload.parentLeaveStartDate)
                obj.put("parentLeaveEndDate", payload.parentLeaveEndDate)
                obj.put("extensionExaminationDate", payload.extensionExaminationDate)
                obj.put("extendedLeaveStartDate", payload.extendedLeaveStartDate)
                obj.put("extendedLeaveEndDate", payload.extendedLeaveEndDate)
                obj.put("extensionReason", payload.extensionReason)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("gapOrOverlapAcknowledged", payload.gapOrOverlapAcknowledged)
                if (payload.acknowledgedParentCertificateId != null) {
                    obj.put("acknowledgedParentCertificateId", payload.acknowledgedParentCertificateId)
                }
                obj.put("acknowledgedParentReference", payload.acknowledgedParentReference)
                if (payload.acknowledgedRootCertificateId != null) {
                    obj.put("acknowledgedRootCertificateId", payload.acknowledgedRootCertificateId)
                }
                obj.put("acknowledgedRootReference", payload.acknowledgedRootReference)
                obj.put("acknowledgedParentLeaveEndDate", payload.acknowledgedParentLeaveEndDate)
                obj.put("acknowledgedExtendedStartDate", payload.acknowledgedExtendedStartDate)
                obj.put("acknowledgedExtendedEndDate", payload.acknowledgedExtendedEndDate)
                obj.put("extensionStartEditedByDoctor", payload.extensionStartEditedByDoctor)
            }
            is GeneralMedicalPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("certificatePurpose", payload.certificatePurpose)
                obj.put("clinicalFindings", payload.clinicalFindings)
                obj.put("doctorRemarks", payload.doctorRemarks)
                obj.put("additionalInfo", payload.additionalInfo)
            }
            is HospitalAdmissionPayload -> {
                obj.put("admissionDate", payload.admissionDate)
                obj.put("admissionPurpose", payload.admissionPurpose)
                obj.put("hospitalDetails", payload.hospitalDetails)
                obj.put("dischargeDate", payload.dischargeDate)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("admissionTime", payload.admissionTime)
                obj.put("admissionNumber", payload.admissionNumber)
                obj.put("wardOrDepartment", payload.wardOrDepartment)
                obj.put("admissionStatus", payload.admissionStatus.name)
            }
            is MedicalAttendancePayload -> {
                obj.put("attendanceStartDate", payload.attendanceStartDate)
                obj.put("attendanceEndDate", payload.attendanceEndDate)
                obj.put("attendancePurpose", payload.attendancePurpose)
                obj.put("attendanceDetails", payload.attendanceDetails)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("visitDates", JSONArray(payload.visitDates))
                obj.put("attendanceTimeFrom", payload.attendanceTimeFrom)
                obj.put("attendanceTimeTo", payload.attendanceTimeTo)
            }
            is TravelFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("travelStartDate", payload.travelStartDate)
                obj.put("travelEndDate", payload.travelEndDate)
                obj.put("travelMode", payload.travelMode)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("travelRestrictions", payload.travelRestrictions)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("travelFrom", payload.travelFrom)
                obj.put("travelTo", payload.travelTo)
                obj.put("travelDecision", payload.travelDecision.name)
                obj.put("gestationWeeks", payload.gestationWeeks)
                obj.put("specialAssistance", payload.specialAssistance)
            }
            is SchoolCollegeMedicalPayload -> {
                obj.put("institutionName", payload.institutionName)
                obj.put("classOrCourse", payload.classOrCourse)
                obj.put("examinationDate", payload.examinationDate)
                obj.put("absenceStartDate", payload.absenceStartDate)
                obj.put("absenceEndDate", payload.absenceEndDate)
                obj.put("medicalAssessment", payload.medicalAssessment)
                obj.put("additionalRemarks", payload.additionalRemarks)
                obj.put("rollOrAdmissionNo", payload.rollOrAdmissionNo)
                obj.put("guardianName", payload.guardianName)
                obj.put("guardianRelation", payload.guardianRelation)
                obj.put("schoolPurpose", payload.schoolPurpose.name)
                obj.put("affectedExamDates", payload.affectedExamDates)
            }
        }
        return obj.toString()
    }

    fun deserialize(type: CertificateType, json: String): Result<CertificatePayload> = runCatching {
        if (json.isBlank() || json.trim() == "{}") {
            return Result.success(defaultPayloadFor(type))
        }
        val obj = JSONObject(json)
        val storedType = obj.optString(KEY_TYPE)
        if (storedType.isNotBlank() && !storedType.equals(type.id, ignoreCase = true)) {
            throw IllegalArgumentException("Payload type '$storedType' does not match certificate type '${type.id}'.")
        }
        val includeDiagnosis = obj.optBoolean("includeDiagnosis", false)
        val addressee = obj.optString("addressee")
        val pronounChoice = PronounChoice.fromStored(obj.optString("pronounChoice"))
        when (type) {
            CertificateType.MEDICAL_LEAVE -> MedicalLeavePayload(
                examinationDate = obj.optString("examinationDate"),
                clinicalFindings = obj.optString("clinicalFindings"),
                restStartDate = obj.optString("restStartDate"),
                restEndDate = obj.optString("restEndDate"),
                additionalRemarks = obj.optString("additionalRemarks"),
                basis = MedicalLeaveBasis.fromStored(obj.optString("basis")),
                treatmentStartDate = obj.optString("treatmentStartDate"),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.MEDICAL_FITNESS -> MedicalFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                examinationPurpose = obj.optString("examinationPurpose"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                fitnessDecision = FitnessDecision.fromStored(obj.optString("fitnessDecision")),
                remarksOrRestrictions = obj.optString("remarksOrRestrictions"),
                recoveredFrom = obj.optString("recoveredFrom"),
                reviewDate = obj.optString("reviewDate"),
                validUntil = obj.optString("validUntil"),
                noInfectiousSigns = obj.optBoolean("noInfectiousSigns", false),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.JOB_JOINING_FITNESS -> JobJoiningFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                employerName = obj.optString("employerName"),
                designation = obj.optString("designation"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                fitnessDecision = FitnessDecision.fromStored(obj.optString("fitnessDecision")),
                remarksOrRestrictions = obj.optString("remarksOrRestrictions"),
                jobNature = obj.optString("jobNature"),
                basicExamination = obj.optString("basicExamination"),
                doctorOpinion = obj.optString("doctorOpinion"),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.MEDICAL_LEAVE_EXTENSION -> MedicalLeaveExtensionPayload(
                originalCertificateId = if (obj.has("originalCertificateId")) obj.optLong("originalCertificateId") else null,
                originalCertificateReference = obj.optString("originalCertificateReference"),
                originalLeaveStartDate = obj.optString("originalLeaveStartDate"),
                originalLeaveEndDate = obj.optString("originalLeaveEndDate"),
                originalRootCertificateId = if (obj.has("originalRootCertificateId")) obj.optLong("originalRootCertificateId") else null,
                originalRootCertificateReference = obj.optString("originalRootCertificateReference"),
                parentLeaveStartDate = obj.optString("parentLeaveStartDate"),
                parentLeaveEndDate = obj.optString("parentLeaveEndDate"),
                extensionExaminationDate = obj.optString("extensionExaminationDate"),
                extendedLeaveStartDate = obj.optString("extendedLeaveStartDate"),
                extendedLeaveEndDate = obj.optString("extendedLeaveEndDate"),
                extensionReason = obj.optString("extensionReason"),
                additionalRemarks = obj.optString("additionalRemarks"),
                gapOrOverlapAcknowledged = obj.optBoolean("gapOrOverlapAcknowledged", false),
                acknowledgedParentCertificateId = if (obj.has("acknowledgedParentCertificateId")) obj.optLong("acknowledgedParentCertificateId") else null,
                acknowledgedParentReference = obj.optString("acknowledgedParentReference"),
                acknowledgedRootCertificateId = if (obj.has("acknowledgedRootCertificateId")) obj.optLong("acknowledgedRootCertificateId") else null,
                acknowledgedRootReference = obj.optString("acknowledgedRootReference"),
                acknowledgedParentLeaveEndDate = obj.optString("acknowledgedParentLeaveEndDate"),
                acknowledgedExtendedStartDate = obj.optString("acknowledgedExtendedStartDate"),
                acknowledgedExtendedEndDate = obj.optString("acknowledgedExtendedEndDate"),
                extensionStartEditedByDoctor = obj.optBoolean("extensionStartEditedByDoctor", false),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.GENERAL_MEDICAL -> GeneralMedicalPayload(
                examinationDate = obj.optString("examinationDate"),
                certificatePurpose = obj.optString("certificatePurpose"),
                clinicalFindings = obj.optString("clinicalFindings"),
                doctorRemarks = obj.optString("doctorRemarks"),
                additionalInfo = obj.optString("additionalInfo"),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.HOSPITAL_ADMISSION -> {
                val discharge = obj.optString("dischargeDate")
                val status = HospitalAdmissionStatus.fromStored(obj.optString("admissionStatus"))
                    ?: if (discharge.isNotBlank()) HospitalAdmissionStatus.DISCHARGED else HospitalAdmissionStatus.CURRENTLY_ADMITTED
                HospitalAdmissionPayload(
                    admissionDate = obj.optString("admissionDate"),
                    admissionPurpose = obj.optString("admissionPurpose"),
                    hospitalDetails = obj.optString("hospitalDetails"),
                    dischargeDate = discharge,
                    additionalRemarks = obj.optString("additionalRemarks"),
                    admissionTime = obj.optString("admissionTime"),
                    admissionNumber = obj.optString("admissionNumber"),
                    wardOrDepartment = obj.optString("wardOrDepartment"),
                    admissionStatus = status,
                    includeDiagnosis = includeDiagnosis,
                    addressee = addressee,
                    pronounChoice = pronounChoice,
                )
            }
            CertificateType.MEDICAL_ATTENDANCE -> {
                val visitArray = obj.optJSONArray("visitDates")
                val visits = if (visitArray != null) {
                    (0 until visitArray.length()).mapNotNull { idx ->
                        visitArray.optString(idx).trim().takeIf { it.isNotEmpty() }
                    }
                } else {
                    emptyList()
                }
                MedicalAttendancePayload(
                    attendanceStartDate = obj.optString("attendanceStartDate"),
                    attendanceEndDate = obj.optString("attendanceEndDate"),
                    attendancePurpose = obj.optString("attendancePurpose"),
                    attendanceDetails = obj.optString("attendanceDetails"),
                    additionalRemarks = obj.optString("additionalRemarks"),
                    visitDates = visits,
                    attendanceTimeFrom = obj.optString("attendanceTimeFrom"),
                    attendanceTimeTo = obj.optString("attendanceTimeTo"),
                    includeDiagnosis = includeDiagnosis,
                    addressee = addressee,
                    pronounChoice = pronounChoice,
                )
            }
            CertificateType.TRAVEL_FITNESS -> TravelFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                travelStartDate = obj.optString("travelStartDate"),
                travelEndDate = obj.optString("travelEndDate"),
                travelMode = obj.optString("travelMode"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                travelRestrictions = obj.optString("travelRestrictions"),
                additionalRemarks = obj.optString("additionalRemarks"),
                travelFrom = obj.optString("travelFrom"),
                travelTo = obj.optString("travelTo"),
                travelDecision = TravelDecision.fromStored(obj.optString("travelDecision")),
                gestationWeeks = obj.optString("gestationWeeks"),
                specialAssistance = obj.optString("specialAssistance"),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
            CertificateType.SCHOOL_COLLEGE_MEDICAL -> SchoolCollegeMedicalPayload(
                institutionName = obj.optString("institutionName"),
                classOrCourse = obj.optString("classOrCourse"),
                examinationDate = obj.optString("examinationDate"),
                absenceStartDate = obj.optString("absenceStartDate"),
                absenceEndDate = obj.optString("absenceEndDate"),
                medicalAssessment = obj.optString("medicalAssessment"),
                additionalRemarks = obj.optString("additionalRemarks"),
                rollOrAdmissionNo = obj.optString("rollOrAdmissionNo"),
                guardianName = obj.optString("guardianName"),
                guardianRelation = obj.optString("guardianRelation"),
                schoolPurpose = SchoolMedicalPurpose.fromStored(obj.optString("schoolPurpose")),
                affectedExamDates = obj.optString("affectedExamDates"),
                includeDiagnosis = includeDiagnosis,
                addressee = addressee,
                pronounChoice = pronounChoice,
            )
        }
    }
}
