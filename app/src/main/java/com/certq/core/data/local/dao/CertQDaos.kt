package com.certq.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.CertificateTemplateEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InstituteDao {
    @Query("SELECT * FROM institutes WHERE isArchived = 0 ORDER BY name ASC")
    fun observeActiveInstitutes(): Flow<List<InstituteEntity>>

    @Query("SELECT * FROM institutes WHERE isArchived = 1 ORDER BY name ASC")
    fun observeArchivedInstitutes(): Flow<List<InstituteEntity>>

    @Query("SELECT * FROM institutes")
    suspend fun getAllInstitutes(): List<InstituteEntity>

    @Query(
        "SELECT * FROM institutes WHERE isArchived = 0 AND " +
            "(name LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' OR " +
            "streetAddressLine1 LIKE '%' || :query || '%' OR city LIKE '%' || :query || '%' OR " +
            "stateOrProvince LIKE '%' || :query || '%' OR postalCode LIKE '%' || :query || '%' OR " +
            "country LIKE '%' || :query || '%' OR contactNumber LIKE '%' || :query || '%') " +
            "ORDER BY name ASC",
    )
    fun searchActive(query: String): Flow<List<InstituteEntity>>

    @Query("SELECT * FROM institutes WHERE isArchived = 0 ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryInstitute(): InstituteEntity?

    @Query("SELECT * FROM institutes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): InstituteEntity?

    @Query("SELECT * FROM institutes WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<InstituteEntity?>

    @Query("SELECT COUNT(*) FROM certificates WHERE instituteId = :instituteId")
    suspend fun countLinkedCertificates(instituteId: Long): Int

    @Query("SELECT COUNT(*) FROM departments WHERE instituteId = :instituteId")
    suspend fun countLinkedDepartments(instituteId: Long): Int

    @Query("SELECT COUNT(*) FROM doctor_institute_associations WHERE instituteId = :instituteId")
    suspend fun countLinkedAssociations(instituteId: Long): Int

    @Query("SELECT COUNT(*) FROM certificate_templates WHERE instituteId = :instituteId")
    suspend fun countLinkedTemplates(instituteId: Long): Int

    @Query("SELECT COUNT(*) FROM certificate_numbering_configs WHERE instituteId = :instituteId")
    suspend fun countLinkedNumberingConfigs(instituteId: Long): Int

    @Query("DELETE FROM institutes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Upsert
    suspend fun upsert(institute: InstituteEntity): Long

    @Update
    suspend fun update(institute: InstituteEntity)
}

@Dao
interface DepartmentDao {
    @Query("SELECT * FROM departments WHERE instituteId = :instituteId AND isArchived = 0 ORDER BY name ASC")
    fun observeByInstitute(instituteId: Long): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments WHERE instituteId = :instituteId AND isArchived = 1 ORDER BY name ASC")
    fun observeArchivedByInstitute(instituteId: Long): Flow<List<DepartmentEntity>>

    @Query(
        "SELECT * FROM departments WHERE instituteId = :instituteId AND isArchived = 0 " +
            "AND name LIKE '%' || :query || '%' ORDER BY name ASC",
    )
    fun searchByInstitute(instituteId: Long, query: String): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DepartmentEntity?

    @Query("SELECT * FROM departments WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<DepartmentEntity?>

    @Query(
        "SELECT COUNT(*) FROM departments " +
            "WHERE instituteId = :instituteId AND normalizedName = :normalizedName AND isArchived = 0 AND id != :excludeId",
    )
    suspend fun countActiveWithNormalizedName(
        instituteId: Long,
        normalizedName: String,
        excludeId: Long = 0L,
    ): Int

    @Query("SELECT COUNT(*) FROM certificates WHERE departmentId = :departmentId")
    suspend fun countLinkedCertificates(departmentId: Long): Int

    @Query("SELECT COUNT(*) FROM doctor_institute_associations WHERE departmentId = :departmentId")
    suspend fun countLinkedAssociations(departmentId: Long): Int

    @Query("DELETE FROM departments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Upsert
    suspend fun upsert(department: DepartmentEntity): Long
}

@Dao
interface DoctorDao {
    @Query("SELECT * FROM doctors WHERE isArchived = 0 ORDER BY fullName ASC")
    fun observeActiveDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE isArchived = 1 ORDER BY fullName ASC")
    fun observeArchivedDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors")
    suspend fun getAllDoctors(): List<DoctorEntity>

    @Query(
        "SELECT * FROM doctors WHERE isArchived = 0 AND " +
            "(fullName LIKE '%' || :query || '%' OR qualification LIKE '%' || :query || '%' " +
            "OR medicalCouncil LIKE '%' || :query || '%' OR registrationNumber LIKE '%' || :query || '%') " +
            "ORDER BY fullName ASC",
    )
    fun searchDoctors(query: String): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<DoctorEntity?>

    @Query("SELECT * FROM doctor_institute_associations WHERE doctorId = :doctorId ORDER BY isPrimary DESC, id ASC")
    fun observeAssociationsForDoctor(doctorId: Long): Flow<List<DoctorInstituteAssociationEntity>>

    @Query("SELECT COUNT(*) FROM certificates WHERE doctorId = :doctorId")
    suspend fun countLinkedCertificates(doctorId: Long): Int

    @Query("SELECT COUNT(*) FROM doctor_institute_associations WHERE doctorId = :doctorId")
    suspend fun countLinkedAssociations(doctorId: Long): Int

    @Query("SELECT COUNT(*) FROM certificates WHERE doctorId = :doctorId AND instituteId = :instituteId")
    suspend fun countLinkedCertificatesForAssociation(doctorId: Long, instituteId: Long): Int

    @Query("DELETE FROM doctors WHERE id = :doctorId")
    suspend fun deleteDoctorById(doctorId: Long)

    @Query("DELETE FROM doctor_institute_associations WHERE id = :associationId")
    suspend fun deleteAssociationById(associationId: Long)

    @Query(
        "SELECT d.* FROM doctors d " +
            "INNER JOIN doctor_institute_associations a ON d.id = a.doctorId " +
            "WHERE a.instituteId = :instituteId AND a.isActive = 1 AND d.isArchived = 0 " +
            "ORDER BY a.isPrimary DESC, d.fullName ASC",
    )
    fun observeDoctorsForInstitute(instituteId: Long): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctor_institute_associations WHERE instituteId = :instituteId AND isActive = 1")
    fun observeAssociationsForInstitute(instituteId: Long): Flow<List<DoctorInstituteAssociationEntity>>

    @Query("SELECT * FROM doctors WHERE isArchived = 0 ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryDoctor(): DoctorEntity?

    @Query("SELECT * FROM doctors WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DoctorEntity?

    @Upsert
    suspend fun upsert(doctor: DoctorEntity): Long

    @Query("SELECT * FROM doctor_institute_associations WHERE doctorId = :doctorId AND instituteId = :instituteId LIMIT 1")
    suspend fun getAssociation(doctorId: Long, instituteId: Long): DoctorInstituteAssociationEntity?

    @Query("SELECT * FROM doctor_institute_associations WHERE doctorId = :doctorId AND instituteId = :instituteId LIMIT 1")
    fun observeAssociation(doctorId: Long, instituteId: Long): Flow<DoctorInstituteAssociationEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAssociation(association: DoctorInstituteAssociationEntity): Long

    @Update
    suspend fun updateAssociation(association: DoctorInstituteAssociationEntity)

    @Transaction
    suspend fun upsertAssociation(association: DoctorInstituteAssociationEntity): Long {
        val existing = getAssociation(association.doctorId, association.instituteId)
        return if (existing == null) {
            insertAssociation(association)
        } else {
            updateAssociation(
                association.copy(
                    id = existing.id,
                    createdAt = existing.createdAt,
                ),
            )
            existing.id
        }
    }
}

@Dao
interface PatientDao {
    @Query("SELECT * FROM patients WHERE isArchived = 0 ORDER BY fullName ASC")
    fun observeActivePatients(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients ORDER BY isArchived ASC, fullName ASC")
    fun observeAllPatients(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients WHERE isArchived = 1 ORDER BY fullName ASC")
    fun observeArchivedPatients(): Flow<List<PatientEntity>>

    @Query(
        "SELECT * FROM patients WHERE isArchived = 0 AND " +
            "(fullName LIKE '%' || :query || '%' OR primaryContact LIKE '%' || :query || '%' " +
            "OR COALESCE(relativeName, '') LIKE '%' || :query || '%' " +
            "OR CAST(id AS TEXT) = :query) " +
            "ORDER BY fullName ASC",
    )
    fun searchActivePatients(query: String): Flow<List<PatientEntity>>

    @Query(
        "SELECT * FROM patients WHERE " +
            "(fullName LIKE '%' || :query || '%' OR primaryContact LIKE '%' || :query || '%' " +
            "OR COALESCE(relativeName, '') LIKE '%' || :query || '%' " +
            "OR CAST(id AS TEXT) = :query) " +
            "ORDER BY isArchived ASC, fullName ASC",
    )
    fun searchAllPatients(query: String): Flow<List<PatientEntity>>

    @Query(
        "SELECT * FROM patients WHERE isArchived = 1 AND " +
            "(fullName LIKE '%' || :query || '%' OR primaryContact LIKE '%' || :query || '%' " +
            "OR COALESCE(relativeName, '') LIKE '%' || :query || '%' " +
            "OR CAST(id AS TEXT) = :query) " +
            "ORDER BY fullName ASC",
    )
    fun searchArchivedPatients(query: String): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PatientEntity?

    @Query("SELECT * FROM patients WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<PatientEntity?>

    @Query("SELECT * FROM patients WHERE isArchived = 0 AND id != :excludeId")
    suspend fun getActivePatientsExcept(excludeId: Long): List<PatientEntity>

    @Query("SELECT COUNT(*) FROM certificates WHERE patientId = :patientId")
    suspend fun countLinkedCertificates(patientId: Long): Int

    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Upsert
    suspend fun upsert(patient: PatientEntity): Long
}

@Dao
interface CertificateDao {
    @Query("SELECT * FROM certificates ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM certificates")
    suspend fun getAllCertificates(): List<CertificateEntity>

    @Query(
        "SELECT * FROM certificates WHERE patientId = :patientId " +
            "ORDER BY COALESCE(issuedAt, updatedAt) DESC, id DESC",
    )
    fun observeByPatient(patientId: Long): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM certificates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CertificateEntity?

    @Query("SELECT * FROM certificates WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<CertificateEntity?>

    @Query(
        "SELECT * FROM certificates WHERE status IN ('DRAFT', 'READY_FOR_REVIEW', 'ARCHIVED_DRAFT') " +
            "ORDER BY updatedAt DESC, id DESC",
    )
    fun observeDrafts(): Flow<List<CertificateEntity>>

    @Query(
        "SELECT * FROM certificates WHERE status IN ('ISSUED', 'VOIDED', 'REPLACED') " +
            "ORDER BY COALESCE(issuedAt, updatedAt) DESC, id DESC",
    )
    fun observeIssuedHistory(): Flow<List<CertificateEntity>>

    @Query(
        "SELECT * FROM certificates WHERE patientId = :patientId AND status = 'ISSUED' " +
            "ORDER BY issuedAt DESC, id DESC",
    )
    fun observeIssuedForPatient(patientId: Long): Flow<List<CertificateEntity>>

    @Query(
        "SELECT * FROM certificates WHERE doctorId = :doctorId AND status IN ('ISSUED', 'VOIDED', 'REPLACED') " +
            "ORDER BY COALESCE(issuedAt, updatedAt) DESC, id DESC",
    )
    fun observeIssuedForDoctor(doctorId: Long): Flow<List<CertificateEntity>>

    @Query("SELECT COUNT(*) FROM certificates WHERE instituteId = :instituteId AND status IN ('DRAFT', 'READY_FOR_REVIEW')")
    suspend fun countDraftsForInstitute(instituteId: Long): Int

    @Query("SELECT COUNT(*) FROM certificates WHERE doctorId = :doctorId AND status IN ('DRAFT', 'READY_FOR_REVIEW')")
    suspend fun countDraftsForDoctor(doctorId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(certificate: CertificateEntity): Long

    @Update
    suspend fun update(certificate: CertificateEntity)

    @Query("DELETE FROM certificates WHERE id = :id AND status IN ('DRAFT', 'READY_FOR_REVIEW', 'ARCHIVED_DRAFT')")
    suspend fun deleteDraftById(id: Long): Int
}

@Dao
interface CertificateTemplateDao {
    @Query("SELECT * FROM certificate_templates ORDER BY id ASC")
    fun observeAll(): Flow<List<CertificateTemplateEntity>>

    @Upsert
    suspend fun upsert(template: CertificateTemplateEntity): Long
}

@Dao
interface NumberingConfigDao {
    @Query("SELECT * FROM certificate_numbering_configs WHERE instituteId = :instituteId LIMIT 1")
    suspend fun getForInstitute(instituteId: Long): CertificateNumberingConfigEntity?

    @Query("SELECT * FROM certificate_numbering_configs WHERE instituteId = :instituteId LIMIT 1")
    fun observeForInstitute(instituteId: Long): Flow<CertificateNumberingConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(config: CertificateNumberingConfigEntity): Long

    @Update
    suspend fun update(config: CertificateNumberingConfigEntity)

    @Transaction
    suspend fun upsertForInstitute(config: CertificateNumberingConfigEntity): Long {
        val existing = getForInstitute(config.instituteId)
        return if (existing == null) {
            insert(config)
        } else {
            update(config.copy(id = existing.id))
            existing.id
        }
    }
}

@Dao
interface AuditHistoryDao {
    @Query("SELECT * FROM audit_history ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<AuditHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: AuditHistoryEntity): Long
}
