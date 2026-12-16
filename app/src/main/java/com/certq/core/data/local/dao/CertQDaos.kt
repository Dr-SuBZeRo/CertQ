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
    @Query("SELECT * FROM institutes WHERE isArchived = 0 ORDER BY id ASC")
    fun observeActiveInstitutes(): Flow<List<InstituteEntity>>

    @Query("SELECT * FROM institutes WHERE isArchived = 0 ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryInstitute(): InstituteEntity?

    @Query("SELECT * FROM institutes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): InstituteEntity?

    @Upsert
    suspend fun upsert(institute: InstituteEntity): Long

    @Update
    suspend fun update(institute: InstituteEntity)
}

@Dao
interface DepartmentDao {
    @Query("SELECT * FROM departments WHERE instituteId = :instituteId AND isArchived = 0 ORDER BY name ASC")
    fun observeByInstitute(instituteId: Long): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DepartmentEntity?

    @Upsert
    suspend fun upsert(department: DepartmentEntity): Long
}

@Dao
interface DoctorDao {
    @Query("SELECT * FROM doctors WHERE isArchived = 0 ORDER BY id ASC")
    fun observeActiveDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE isArchived = 0 ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryDoctor(): DoctorEntity?

    @Query("SELECT * FROM doctors WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DoctorEntity?

    @Upsert
    suspend fun upsert(doctor: DoctorEntity): Long

    @Query("SELECT * FROM doctor_institute_associations WHERE doctorId = :doctorId AND instituteId = :instituteId LIMIT 1")
    suspend fun getAssociation(doctorId: Long, instituteId: Long): DoctorInstituteAssociationEntity?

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

    @Query("SELECT * FROM patients WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PatientEntity?

    @Upsert
    suspend fun upsert(patient: PatientEntity): Long
}

@Dao
interface CertificateDao {
    @Query("SELECT * FROM certificates ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM certificates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CertificateEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(certificate: CertificateEntity): Long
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
