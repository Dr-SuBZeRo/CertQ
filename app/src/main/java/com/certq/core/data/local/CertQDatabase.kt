package com.certq.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.CertificateTemplateDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.NumberingConfigDao
import com.certq.core.data.local.dao.PatientDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.CertificateTemplateEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity

@Database(
    entities = [
        InstituteEntity::class,
        DepartmentEntity::class,
        DoctorEntity::class,
        DoctorInstituteAssociationEntity::class,
        PatientEntity::class,
        CertificateTemplateEntity::class,
        CertificateNumberingConfigEntity::class,
        CertificateEntity::class,
        AuditHistoryEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class CertQDatabase : RoomDatabase() {
    abstract fun instituteDao(): InstituteDao
    abstract fun departmentDao(): DepartmentDao
    abstract fun doctorDao(): DoctorDao
    abstract fun patientDao(): PatientDao
    abstract fun certificateDao(): CertificateDao
    abstract fun certificateTemplateDao(): CertificateTemplateDao
    abstract fun numberingConfigDao(): NumberingConfigDao
    abstract fun auditHistoryDao(): AuditHistoryDao
}
