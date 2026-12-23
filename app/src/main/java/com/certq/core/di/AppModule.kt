package com.certq.core.di

import android.content.Context
import androidx.room.Room
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.CertQMigrations
import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.CertificateTemplateDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.dao.NumberingConfigDao
import com.certq.core.data.local.dao.PatientDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCertQDatabase(@ApplicationContext context: Context): CertQDatabase {
        // Explicit Room migrations required for all future schema changes; never use destructive fallback.
        return Room.databaseBuilder(
            context,
            CertQDatabase::class.java,
            "certq.db",
        ).addMigrations(
            CertQMigrations.MIGRATION_1_2,
            CertQMigrations.MIGRATION_2_3,
            CertQMigrations.MIGRATION_3_4,
            CertQMigrations.MIGRATION_4_5,
            CertQMigrations.MIGRATION_5_6,
            CertQMigrations.MIGRATION_6_7,
            CertQMigrations.MIGRATION_7_8,
        ).build()
    }

    @Provides fun provideInstituteDao(db: CertQDatabase): InstituteDao = db.instituteDao()
    @Provides fun provideDepartmentDao(db: CertQDatabase): DepartmentDao = db.departmentDao()
    @Provides fun provideDoctorDao(db: CertQDatabase): DoctorDao = db.doctorDao()
    @Provides fun providePatientDao(db: CertQDatabase): PatientDao = db.patientDao()
    @Provides fun provideCertificateDao(db: CertQDatabase): CertificateDao = db.certificateDao()
    @Provides fun provideCertificateTemplateDao(db: CertQDatabase): CertificateTemplateDao = db.certificateTemplateDao()
    @Provides fun provideNumberingConfigDao(db: CertQDatabase): NumberingConfigDao = db.numberingConfigDao()
    @Provides fun provideAuditHistoryDao(db: CertQDatabase): AuditHistoryDao = db.auditHistoryDao()
}
