package com.certq.core.domain.model

import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.validation.PatientRelationshipType
import org.json.JSONArray
import org.json.JSONObject

enum class CertificateLifecycleStatus(val label: String) {
    DRAFT("Draft"),
    READY_FOR_REVIEW("Ready for Review"),
    ARCHIVED_DRAFT("Archived Draft"),
    ISSUED("Issued"),
    VOIDED("Voided"),
    REPLACED("Replaced"),
    ;

    val isIssuedFamily: Boolean
        get() = this == ISSUED || this == VOIDED || this == REPLACED

    companion object {
        fun fromStored(raw: String): CertificateLifecycleStatus? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class PdfPaperSize(
    val id: String,
    val label: String,
    val widthPt: Int,
    val heightPt: Int,
) {
    A4("A4", "A4 (210 × 297 mm)", 595, 842),
    A5("A5", "A5 (148 × 210 mm)", 420, 595),
    LEGAL("LEGAL", "Legal (215.9 × 355.6 mm)", 612, 1008),
    ;

    companion object {
        fun fromStored(raw: String?): PdfPaperSize =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: A4
    }
}

enum class LetterheadDesign(
    val id: Int,
    val displayName: String,
    val description: String,
) {
    CLINICAL_BLUE(1, "Clinical Blue", "Clean medical identity with a restrained blue header."),
    HOSPITAL_PROFESSIONAL(2, "Hospital Professional", "Formal institutional layout with structured alignment."),
    MINIMAL(3, "Minimal", "White background, clean typography, and subtle divider."),
    MODERN_MEDICAL(4, "Modern Medical", "Restrained contemporary blue and aqua treatment."),
    TRADITIONAL_MEDICAL(5, "Traditional Medical", "Formal centered letterhead with prominent institute identity."),
    ;

    companion object {
        fun fromId(id: Int?): LetterheadDesign =
            entries.firstOrNull { it.id == id } ?: CLINICAL_BLUE
    }
}

data class PatientSnapshot(
    val id: Long,
    val title: String,
    val fullName: String,
    val dobOrAge: String,
    val primaryContact: String,
    val identificationMark1: String,
    val identificationMark2: String,
    val gender: String? = null,
    val address: String? = null,
    val alternateContact: String? = null,
    val relativeName: String? = null,
    val relationshipType: String? = null,
    val customRelationship: String? = null,
) {
    fun resolvedRelationshipLabel(): String? {
        if (relativeName.isNullOrBlank()) return null
        return when (val relType = PatientRelationshipType.fromStored(relationshipType)) {
            PatientRelationshipType.OTHER -> customRelationship?.trim()?.ifBlank { null } ?: relType.label
            null -> null
            else -> relType.label
        }
    }

    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("fullName", fullName)
        put("dobOrAge", dobOrAge)
        put("primaryContact", primaryContact)
        put("identificationMark1", identificationMark1)
        put("identificationMark2", identificationMark2)
        put("gender", gender ?: "")
        put("address", address ?: "")
        put("alternateContact", alternateContact ?: "")
        put("relativeName", relativeName ?: "")
        put("relationshipType", relationshipType ?: "")
        put("customRelationship", customRelationship ?: "")
    }.toString()

    companion object {
        fun fromEntity(e: PatientEntity) = PatientSnapshot(
            id = e.id,
            title = e.title,
            fullName = e.fullName,
            dobOrAge = e.dobOrAge,
            primaryContact = e.primaryContact,
            identificationMark1 = e.identificationMark1,
            identificationMark2 = e.identificationMark2,
            gender = e.gender,
            address = e.address,
            alternateContact = e.alternateContact,
            relativeName = e.relativeName,
            relationshipType = e.relationshipType,
            customRelationship = e.customRelationship,
        )

        fun fromJson(json: String?): PatientSnapshot? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                PatientSnapshot(
                    id = o.optLong("id", 0L),
                    title = o.optString("title"),
                    fullName = o.optString("fullName"),
                    dobOrAge = o.optString("dobOrAge"),
                    primaryContact = o.optString("primaryContact"),
                    identificationMark1 = o.optString("identificationMark1"),
                    identificationMark2 = o.optString("identificationMark2"),
                    gender = o.optString("gender").ifBlank { null },
                    address = o.optString("address").ifBlank { null },
                    alternateContact = o.optString("alternateContact").ifBlank { null },
                    relativeName = o.optString("relativeName").ifBlank { null },
                    relationshipType = o.optString("relationshipType").ifBlank { null },
                    customRelationship = o.optString("customRelationship").ifBlank { null },
                )
            }.getOrNull()
        }
    }
}

data class DoctorSnapshot(
    val id: Long,
    val fullName: String,
    val qualification: String,
    val specialization: String? = null,
    val medicalCouncil: String,
    val registrationNumber: String,
    val hprId: String? = null,
    val signatureMode: String,
    val signatureAssetPath: String? = null,
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("fullName", fullName)
        put("qualification", qualification)
        put("specialization", specialization ?: "")
        put("medicalCouncil", medicalCouncil)
        put("registrationNumber", registrationNumber)
        put("hprId", hprId ?: "")
        put("signatureMode", signatureMode)
        put("signatureAssetPath", signatureAssetPath ?: "")
    }.toString()

    companion object {
        fun fromEntity(e: DoctorEntity) = DoctorSnapshot(
            id = e.id,
            fullName = e.fullName,
            qualification = e.qualification,
            specialization = e.specialization,
            medicalCouncil = e.medicalCouncil,
            registrationNumber = e.registrationNumber,
            hprId = e.hprId,
            signatureMode = e.signatureMode,
            signatureAssetPath = e.signatureAssetPath,
        )

        fun fromJson(json: String?): DoctorSnapshot? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                DoctorSnapshot(
                    id = o.optLong("id", 0L),
                    fullName = o.optString("fullName"),
                    qualification = o.optString("qualification"),
                    specialization = o.optString("specialization").ifBlank { null },
                    medicalCouncil = o.optString("medicalCouncil"),
                    registrationNumber = o.optString("registrationNumber"),
                    hprId = o.optString("hprId").ifBlank { null },
                    signatureMode = o.optString("signatureMode", SignatureMode.MANUAL_PRINT_AND_SIGN.name),
                    signatureAssetPath = o.optString("signatureAssetPath").ifBlank { null },
                )
            }.getOrNull()
        }
    }
}

data class InstituteSnapshot(
    val id: Long,
    val name: String,
    val address: String,
    val contactNumber: String,
    val hfrId: String? = null,
    val ceaNumber: String? = null,
    val email: String? = null,
    val website: String? = null,
    val logoPath: String? = null,
    val customHeaderPath: String? = null,
    val letterheadId: Int = 1,
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("address", address)
        put("contactNumber", contactNumber)
        put("hfrId", hfrId ?: "")
        put("ceaNumber", ceaNumber ?: "")
        put("email", email ?: "")
        put("website", website ?: "")
        put("logoPath", logoPath ?: "")
        put("customHeaderPath", customHeaderPath ?: "")
        put("letterheadId", letterheadId)
    }.toString()

    companion object {
        fun fromEntity(e: InstituteEntity) = InstituteSnapshot(
            id = e.id,
            name = e.name,
            address = e.address,
            contactNumber = e.contactNumber,
            hfrId = e.hfrId,
            ceaNumber = e.ceaNumber,
            email = e.email,
            website = e.website,
            logoPath = e.logoPath,
            customHeaderPath = e.customHeaderPath,
            letterheadId = e.letterheadId,
        )

        fun fromJson(json: String?): InstituteSnapshot? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                InstituteSnapshot(
                    id = o.optLong("id", 0L),
                    name = o.optString("name"),
                    address = o.optString("address"),
                    contactNumber = o.optString("contactNumber"),
                    hfrId = o.optString("hfrId").ifBlank { null },
                    ceaNumber = o.optString("ceaNumber").ifBlank { null },
                    email = o.optString("email").ifBlank { null },
                    website = o.optString("website").ifBlank { null },
                    logoPath = o.optString("logoPath").ifBlank { null },
                    customHeaderPath = o.optString("customHeaderPath").ifBlank { null },
                    letterheadId = o.optInt("letterheadId", 1),
                )
            }.getOrNull()
        }
    }
}

data class DepartmentSnapshot(
    val id: Long,
    val name: String,
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
    }.toString()

    companion object {
        fun fromEntity(e: DepartmentEntity) = DepartmentSnapshot(id = e.id, name = e.name)

        fun fromJson(json: String?): DepartmentSnapshot? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                DepartmentSnapshot(
                    id = o.optLong("id", 0L),
                    name = o.optString("name"),
                )
            }.getOrNull()
        }
    }
}

data class IssuanceConfigSnapshot(
    val allocatedNumber: String,
    val prefix: String,
    val includeYear: Boolean,
    val resetAnnually: Boolean,
    val paperSize: String,
    val place: String? = null,
    val signatureAssetSnapshotPath: String? = null,
    val logoAssetSnapshotPath: String? = null,
    val headerAssetSnapshotPath: String? = null,
    val addressee: String? = null,
    val keyFacts: List<Pair<String, String>> = emptyList(),
    val editedByDoctor: Boolean = false,
) {
    fun toJson(): String = JSONObject().apply {
        put("allocatedNumber", allocatedNumber)
        put("prefix", prefix)
        put("includeYear", includeYear)
        put("resetAnnually", resetAnnually)
        put("paperSize", paperSize)
        put("place", place ?: "")
        put("signatureAssetSnapshotPath", signatureAssetSnapshotPath ?: "")
        put("logoAssetSnapshotPath", logoAssetSnapshotPath ?: "")
        put("headerAssetSnapshotPath", headerAssetSnapshotPath ?: "")
        put("addressee", addressee ?: "")
        put("editedByDoctor", editedByDoctor)
        val factsArray = JSONArray()
        keyFacts.forEach { (label, value) ->
            factsArray.put(JSONObject().apply {
                put("label", label)
                put("value", value)
            })
        }
        put("keyFacts", factsArray)
    }.toString()

    companion object {
        fun fromJson(json: String?): IssuanceConfigSnapshot? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                val factsArray = o.optJSONArray("keyFacts")
                val facts = if (factsArray != null) {
                    (0 until factsArray.length()).mapNotNull { idx ->
                        val item = factsArray.optJSONObject(idx) ?: return@mapNotNull null
                        val l = item.optString("label").trim()
                        val v = item.optString("value").trim()
                        if (l.isNotEmpty() && v.isNotEmpty()) l to v else null
                    }
                } else {
                    emptyList()
                }
                IssuanceConfigSnapshot(
                    allocatedNumber = o.optString("allocatedNumber"),
                    prefix = o.optString("prefix", "CERTQ"),
                    includeYear = o.optBoolean("includeYear", true),
                    resetAnnually = o.optBoolean("resetAnnually", true),
                    paperSize = o.optString("paperSize", PdfPaperSize.A4.id),
                    place = o.optString("place").ifBlank { null },
                    signatureAssetSnapshotPath = o.optString("signatureAssetSnapshotPath").ifBlank { null },
                    logoAssetSnapshotPath = o.optString("logoAssetSnapshotPath").ifBlank { null },
                    headerAssetSnapshotPath = o.optString("headerAssetSnapshotPath").ifBlank { null },
                    addressee = o.optString("addressee").ifBlank { null },
                    keyFacts = facts,
                    editedByDoctor = o.optBoolean("editedByDoctor", false),
                )
            }.getOrNull()
        }
    }
}
