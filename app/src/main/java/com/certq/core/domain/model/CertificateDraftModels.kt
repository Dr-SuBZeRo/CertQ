package com.certq.core.domain.model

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

sealed interface CertificatePayload {
    val type: CertificateType
}

data class MedicalLeavePayload(
    val examinationDate: String = "",
    val clinicalFindings: String = "",
    val restStartDate: String = "",
    val restEndDate: String = "",
    val additionalRemarks: String = "",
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
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_LEAVE_EXTENSION

    fun calculatedExtendedDays(): Long? = inclusiveDaysBetween(extendedLeaveStartDate, extendedLeaveEndDate)
}

data class GeneralMedicalPayload(
    val examinationDate: String = "",
    val certificatePurpose: String = "",
    val clinicalFindings: String = "",
    val doctorRemarks: String = "",
    val additionalInfo: String = "",
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.GENERAL_MEDICAL
}

data class HospitalAdmissionPayload(
    val admissionDate: String = "",
    val admissionPurpose: String = "",
    val hospitalDetails: String = "",
    val dischargeDate: String = "",
    val additionalRemarks: String = "",
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.HOSPITAL_ADMISSION
}

data class MedicalAttendancePayload(
    val attendanceStartDate: String = "",
    val attendanceEndDate: String = "",
    val attendancePurpose: String = "",
    val attendanceDetails: String = "",
    val additionalRemarks: String = "",
) : CertificatePayload {
    override val type: CertificateType get() = CertificateType.MEDICAL_ATTENDANCE

    fun calculatedAttendanceDays(): Long? {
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

object CertificatePayloadCodec {
    private const val KEY_TYPE = "type"

    fun serialize(payload: CertificatePayload): String {
        val obj = JSONObject()
        obj.put(KEY_TYPE, payload.type.id)
        when (payload) {
            is MedicalLeavePayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("clinicalFindings", payload.clinicalFindings)
                obj.put("restStartDate", payload.restStartDate)
                obj.put("restEndDate", payload.restEndDate)
                obj.put("additionalRemarks", payload.additionalRemarks)
            }
            is MedicalFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("examinationPurpose", payload.examinationPurpose)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("fitnessDecision", payload.fitnessDecision.name)
                obj.put("remarksOrRestrictions", payload.remarksOrRestrictions)
            }
            is JobJoiningFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("employerName", payload.employerName)
                obj.put("designation", payload.designation)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("fitnessDecision", payload.fitnessDecision.name)
                obj.put("remarksOrRestrictions", payload.remarksOrRestrictions)
            }
            is MedicalLeaveExtensionPayload -> {
                if (payload.originalCertificateId != null) {
                    obj.put("originalCertificateId", payload.originalCertificateId)
                }
                obj.put("originalCertificateReference", payload.originalCertificateReference)
                obj.put("originalLeaveStartDate", payload.originalLeaveStartDate)
                obj.put("originalLeaveEndDate", payload.originalLeaveEndDate)
                obj.put("extensionExaminationDate", payload.extensionExaminationDate)
                obj.put("extendedLeaveStartDate", payload.extendedLeaveStartDate)
                obj.put("extendedLeaveEndDate", payload.extendedLeaveEndDate)
                obj.put("extensionReason", payload.extensionReason)
                obj.put("additionalRemarks", payload.additionalRemarks)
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
            }
            is MedicalAttendancePayload -> {
                obj.put("attendanceStartDate", payload.attendanceStartDate)
                obj.put("attendanceEndDate", payload.attendanceEndDate)
                obj.put("attendancePurpose", payload.attendancePurpose)
                obj.put("attendanceDetails", payload.attendanceDetails)
                obj.put("additionalRemarks", payload.additionalRemarks)
            }
            is TravelFitnessPayload -> {
                obj.put("examinationDate", payload.examinationDate)
                obj.put("travelStartDate", payload.travelStartDate)
                obj.put("travelEndDate", payload.travelEndDate)
                obj.put("travelMode", payload.travelMode)
                obj.put("fitnessAssessment", payload.fitnessAssessment)
                obj.put("travelRestrictions", payload.travelRestrictions)
                obj.put("additionalRemarks", payload.additionalRemarks)
            }
            is SchoolCollegeMedicalPayload -> {
                obj.put("institutionName", payload.institutionName)
                obj.put("classOrCourse", payload.classOrCourse)
                obj.put("examinationDate", payload.examinationDate)
                obj.put("absenceStartDate", payload.absenceStartDate)
                obj.put("absenceEndDate", payload.absenceEndDate)
                obj.put("medicalAssessment", payload.medicalAssessment)
                obj.put("additionalRemarks", payload.additionalRemarks)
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
        when (type) {
            CertificateType.MEDICAL_LEAVE -> MedicalLeavePayload(
                examinationDate = obj.optString("examinationDate"),
                clinicalFindings = obj.optString("clinicalFindings"),
                restStartDate = obj.optString("restStartDate"),
                restEndDate = obj.optString("restEndDate"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
            CertificateType.MEDICAL_FITNESS -> MedicalFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                examinationPurpose = obj.optString("examinationPurpose"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                fitnessDecision = FitnessDecision.fromStored(obj.optString("fitnessDecision")),
                remarksOrRestrictions = obj.optString("remarksOrRestrictions"),
            )
            CertificateType.JOB_JOINING_FITNESS -> JobJoiningFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                employerName = obj.optString("employerName"),
                designation = obj.optString("designation"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                fitnessDecision = FitnessDecision.fromStored(obj.optString("fitnessDecision")),
                remarksOrRestrictions = obj.optString("remarksOrRestrictions"),
            )
            CertificateType.MEDICAL_LEAVE_EXTENSION -> MedicalLeaveExtensionPayload(
                originalCertificateId = if (obj.has("originalCertificateId")) obj.optLong("originalCertificateId") else null,
                originalCertificateReference = obj.optString("originalCertificateReference"),
                originalLeaveStartDate = obj.optString("originalLeaveStartDate"),
                originalLeaveEndDate = obj.optString("originalLeaveEndDate"),
                extensionExaminationDate = obj.optString("extensionExaminationDate"),
                extendedLeaveStartDate = obj.optString("extendedLeaveStartDate"),
                extendedLeaveEndDate = obj.optString("extendedLeaveEndDate"),
                extensionReason = obj.optString("extensionReason"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
            CertificateType.GENERAL_MEDICAL -> GeneralMedicalPayload(
                examinationDate = obj.optString("examinationDate"),
                certificatePurpose = obj.optString("certificatePurpose"),
                clinicalFindings = obj.optString("clinicalFindings"),
                doctorRemarks = obj.optString("doctorRemarks"),
                additionalInfo = obj.optString("additionalInfo"),
            )
            CertificateType.HOSPITAL_ADMISSION -> HospitalAdmissionPayload(
                admissionDate = obj.optString("admissionDate"),
                admissionPurpose = obj.optString("admissionPurpose"),
                hospitalDetails = obj.optString("hospitalDetails"),
                dischargeDate = obj.optString("dischargeDate"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
            CertificateType.MEDICAL_ATTENDANCE -> MedicalAttendancePayload(
                attendanceStartDate = obj.optString("attendanceStartDate"),
                attendanceEndDate = obj.optString("attendanceEndDate"),
                attendancePurpose = obj.optString("attendancePurpose"),
                attendanceDetails = obj.optString("attendanceDetails"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
            CertificateType.TRAVEL_FITNESS -> TravelFitnessPayload(
                examinationDate = obj.optString("examinationDate"),
                travelStartDate = obj.optString("travelStartDate"),
                travelEndDate = obj.optString("travelEndDate"),
                travelMode = obj.optString("travelMode"),
                fitnessAssessment = obj.optString("fitnessAssessment"),
                travelRestrictions = obj.optString("travelRestrictions"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
            CertificateType.SCHOOL_COLLEGE_MEDICAL -> SchoolCollegeMedicalPayload(
                institutionName = obj.optString("institutionName"),
                classOrCourse = obj.optString("classOrCourse"),
                examinationDate = obj.optString("examinationDate"),
                absenceStartDate = obj.optString("absenceStartDate"),
                absenceEndDate = obj.optString("absenceEndDate"),
                medicalAssessment = obj.optString("medicalAssessment"),
                additionalRemarks = obj.optString("additionalRemarks"),
            )
        }
    }
}
