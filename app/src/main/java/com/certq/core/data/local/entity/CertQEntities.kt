package com.certq.core.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "institutes")
data class InstituteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String,
    val streetAddressLine1: String = "",
    val streetAddressLine2: String? = null,
    val city: String = "",
    val stateOrProvince: String = "",
    val postalCode: String = "",
    val country: String = "",
    val contactNumber: String,
    val hfrId: String? = null,
    val ceaNumber: String? = null,
    val email: String? = null,
    val website: String? = null,
    val logoPath: String? = null,
    val customHeaderPath: String? = null,
    val letterheadId: Int = 1,
    val isActive: Boolean = true,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "departments",
    foreignKeys = [
        ForeignKey(
            entity = InstituteEntity::class,
            parentColumns = ["id"],
            childColumns = ["instituteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("instituteId"), Index("instituteId", "normalizedName")],
)
data class DepartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instituteId: Long,
    val name: String,
    val normalizedName: String = name.trim().replace(Regex("\\s+"), " ").lowercase(),
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val qualification: String,
    val specialization: String? = null,
    val medicalCouncilId: String? = null,
    val medicalCouncil: String,
    val registrationNumber: String,
    val registrationDate: String? = null,
    val hprId: String? = null,
    val contactNumber: String? = null,
    val email: String? = null,
    val photoPath: String? = null,
    val signatureMode: String = "MANUAL_PRINT_AND_SIGN",
    val signatureAssetPath: String? = null,
    val isActive: Boolean = true,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "doctor_institute_associations",
    foreignKeys = [
        ForeignKey(
            entity = DoctorEntity::class,
            parentColumns = ["id"],
            childColumns = ["doctorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = InstituteEntity::class,
            parentColumns = ["id"],
            childColumns = ["instituteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = DepartmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["departmentId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("doctorId"),
        Index("instituteId"),
        Index("departmentId"),
        Index(value = ["doctorId", "instituteId"], unique = true),
    ],
)
data class DoctorInstituteAssociationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val doctorId: Long,
    val instituteId: Long,
    val departmentId: Long? = null,
    val isPrimary: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val street1: String? = null,
    val street2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pinCode: String? = null,
    val country: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "certificate_templates",
    foreignKeys = [
        ForeignKey(
            entity = InstituteEntity::class,
            parentColumns = ["id"],
            childColumns = ["instituteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("instituteId"), Index("certificateType")],
)
data class CertificateTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val certificateType: String,
    val instituteId: Long? = null,
    val title: String,
    val bodyWording: String,
    val isDefault: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "certificate_numbering_configs",
    foreignKeys = [
        ForeignKey(
            entity = InstituteEntity::class,
            parentColumns = ["id"],
            childColumns = ["instituteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["instituteId"], unique = true)],
)
data class CertificateNumberingConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instituteId: Long,
    val prefix: String = "CERTQ",
    val nextSequence: Long = 1L,
    val includeYear: Boolean = true,
    val resetAnnually: Boolean = true,
    val lastIssuedYear: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "certificates",
    foreignKeys = [
        ForeignKey(
            entity = InstituteEntity::class,
            parentColumns = ["id"],
            childColumns = ["instituteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = DepartmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["departmentId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = DoctorEntity::class,
            parentColumns = ["id"],
            childColumns = ["doctorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = CertificateEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentCertificateId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = CertificateEntity::class,
            parentColumns = ["id"],
            childColumns = ["replacedByCertificateId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["certificateNumber"], unique = true),
        Index("instituteId"),
        Index("departmentId"),
        Index("doctorId"),
        Index("patientId"),
        Index("status"),
        Index("parentCertificateId"),
        Index("replacedByCertificateId"),
    ],
)
data class CertificateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val certificateNumber: String? = null,
    val certificateType: String,
    val status: String = "DRAFT",
    val instituteId: Long,
    val departmentId: Long? = null,
    val doctorId: Long,
    val patientId: Long,
    val parentCertificateId: Long? = null,
    val replacedByCertificateId: Long? = null,
    val payloadJson: String = "{}",
    val doctorSnapshotJson: String? = null,
    val instituteSnapshotJson: String? = null,
    val departmentSnapshotJson: String? = null,
    val patientSnapshotJson: String? = null,
    val configSnapshotJson: String? = null,
    val templateId: String? = null,
    val templateVersion: Int? = null,
    val includeDiagnosis: Boolean = false,
    val doctorReviewConfirmed: Boolean = false,
    val wordingText: String? = null,
    val paperSize: String? = null,
    val pdfPath: String? = null,
    val issuedAt: Long? = null,
    val voidReason: String? = null,
    val voidedAt: Long? = null,
    val replacementReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "audit_history",
    indices = [Index("entityType", "entityId"), Index("timestamp")],
)
data class AuditHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val action: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis(),
)
