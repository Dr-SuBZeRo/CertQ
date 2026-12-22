package com.certq

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.CertQMigrations
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.CertificateNumberingConfigEntity
import com.certq.core.data.local.entity.CertificateTemplateEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CertQDatabaseAndMigrationTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `upsert updates referenced entities without deleting or violating foreign keys`() = runBlocking {
        val instId = db.instituteDao().upsert(
            InstituteEntity(name = "City Clinic", address = "MG Road", contactNumber = "9876543210"),
        )
        val deptId = db.departmentDao().upsert(
            DepartmentEntity(instituteId = instId, name = "General Medicine"),
        )
        val docId = db.doctorDao().upsert(
            DoctorEntity(
                fullName = "Dr. A. Sharma",
                qualification = "MBBS",
                medicalCouncil = "DMC",
                registrationNumber = "DMC-100",
            ),
        )
        val assocId = db.doctorDao().upsertAssociation(
            DoctorInstituteAssociationEntity(
                doctorId = docId,
                instituteId = instId,
                departmentId = deptId,
                isPrimary = true,
            ),
        )
        val patientId = db.patientDao().upsert(
            PatientEntity(
                title = "Mr.",
                fullName = "R. Kumar",
                dobOrAge = "32",
                primaryContact = "9988776655",
                identificationMark1 = "Mole on left cheek",
                identificationMark2 = "Scar on right forearm",
            ),
        )
        val templateId = db.certificateTemplateDao().upsert(
            CertificateTemplateEntity(
                certificateType = "medical_leave",
                instituteId = instId,
                title = "Medical Leave",
                bodyWording = "Initial wording",
            ),
        )
        val numId = db.numberingConfigDao().upsertForInstitute(
            CertificateNumberingConfigEntity(instituteId = instId, prefix = "CERTQ"),
        )

        val certId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-2026-00001",
                certificateType = "medical_leave",
                status = "ISSUED",
                instituteId = instId,
                departmentId = deptId,
                doctorId = docId,
                patientId = patientId,
                doctorSnapshotJson = """{"name":"Dr. A. Sharma"}""",
                instituteSnapshotJson = """{"name":"City Clinic"}""",
                departmentSnapshotJson = """{"name":"General Medicine"}""",
                patientSnapshotJson = """{"name":"R. Kumar"}""",
                issuedAt = 1000L,
            ),
        )

        // Update all referenced records via upsert — must preserve PKs and NOT fail FK constraints
        db.instituteDao().upsert(
            InstituteEntity(id = instId, name = "City Multi-Specialty", address = "MG Road 2", contactNumber = "9876543211"),
        )
        db.doctorDao().upsert(
            DoctorEntity(
                id = docId,
                fullName = "Dr. A. Sharma MD",
                qualification = "MBBS, MD",
                medicalCouncil = "DMC",
                registrationNumber = "DMC-100",
            ),
        )
        db.patientDao().upsert(
            PatientEntity(
                id = patientId,
                title = "Mr.",
                fullName = "R. Kumar Updated",
                dobOrAge = "33",
                primaryContact = "9988776655",
                identificationMark1 = "Mole on left cheek",
                identificationMark2 = "Scar on right forearm",
                updatedAt = 2000L,
            ),
        )
        val assocId2 = db.doctorDao().upsertAssociation(
            DoctorInstituteAssociationEntity(
                doctorId = docId,
                instituteId = instId,
                departmentId = deptId,
                isPrimary = false,
            ),
        )
        db.certificateTemplateDao().upsert(
            CertificateTemplateEntity(
                id = templateId,
                certificateType = "medical_leave",
                instituteId = instId,
                title = "Medical Leave",
                bodyWording = "Updated wording",
            ),
        )
        val numId2 = db.numberingConfigDao().upsertForInstitute(
            CertificateNumberingConfigEntity(instituteId = instId, prefix = "CC", nextSequence = 5L),
        )

        assertEquals(assocId, assocId2)
        assertEquals(numId, numId2)
        assertEquals("City Multi-Specialty", db.instituteDao().getById(instId)?.name)
        assertEquals("Dr. A. Sharma MD", db.doctorDao().getById(docId)?.fullName)
        assertEquals("R. Kumar Updated", db.patientDao().getById(patientId)?.fullName)
        assertEquals("CC", db.numberingConfigDao().getForInstitute(instId)?.prefix)

        // Historical certificate snapshots remain completely unchanged
        val cert = db.certificateDao().getById(certId)
        assertNotNull(cert)
        assertEquals("""{"name":"Dr. A. Sharma"}""", cert?.doctorSnapshotJson)
        assertEquals("""{"name":"City Clinic"}""", cert?.instituteSnapshotJson)
        assertEquals("""{"name":"General Medicine"}""", cert?.departmentSnapshotJson)
        assertEquals("""{"name":"R. Kumar"}""", cert?.patientSnapshotJson)
    }

    @Test
    fun `foreign key restrict blocks deleting referenced department`() = runBlocking {
        val instId = db.instituteDao().upsert(
            InstituteEntity(name = "Clinic", address = "Addr", contactNumber = "9876543210"),
        )
        val deptId = db.departmentDao().upsert(
            DepartmentEntity(instituteId = instId, name = "Ortho"),
        )
        val docId = db.doctorDao().upsert(
            DoctorEntity(fullName = "Dr. B", qualification = "MBBS", medicalCouncil = "NMC", registrationNumber = "123"),
        )
        val patId = db.patientDao().upsert(
            PatientEntity(
                title = "Ms.",
                fullName = "S. Devi",
                dobOrAge = "28",
                primaryContact = "9876500000",
                identificationMark1 = "Mark 1",
                identificationMark2 = "Mark 2",
            ),
        )
        db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-1",
                certificateType = "medical_fitness",
                status = "ISSUED",
                instituteId = instId,
                departmentId = deptId,
                doctorId = docId,
                patientId = patId,
            ),
        )

        try {
            db.openHelper.writableDatabase.execSQL("DELETE FROM departments WHERE id = $deptId")
            fail("Expected SQLiteConstraintException when deleting referenced department")
        } catch (_: SQLiteConstraintException) {
            // Expected
        }
    }

    @Test
    fun `migration 1 to 2 preserves existing records and backfills patient updatedAt`() {
        val dbName = "migration_test.db"
        context.deleteDatabase(dbName)

        // Create v1 database manually matching schema v1
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `institutes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `contactNumber` TEXT NOT NULL, `hfrId` TEXT, `ceaNumber` TEXT, `email` TEXT, `website` TEXT, `letterheadId` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `departments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId` ON `departments` (`instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `doctors` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fullName` TEXT NOT NULL, `qualification` TEXT NOT NULL, `specialization` TEXT, `medicalCouncil` TEXT NOT NULL, `registrationNumber` TEXT NOT NULL, `hprId` TEXT, `contactNumber` TEXT, `signatureMode` TEXT NOT NULL, `signatureAssetPath` TEXT, `isActive` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `doctor_institute_associations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `doctorId` INTEGER NOT NULL, `instituteId` INTEGER NOT NULL, `departmentId` INTEGER, `isPrimary` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_doctorId` ON `doctor_institute_associations` (`doctorId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_instituteId` ON `doctor_institute_associations` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_departmentId` ON `doctor_institute_associations` (`departmentId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_doctor_institute_associations_doctorId_instituteId` ON `doctor_institute_associations` (`doctorId`, `instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `patients` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `fullName` TEXT NOT NULL, `dobOrAge` TEXT NOT NULL, `primaryContact` TEXT NOT NULL, `identificationMark1` TEXT NOT NULL, `identificationMark2` TEXT NOT NULL, `gender` TEXT, `address` TEXT, `alternateContact` TEXT, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateType` TEXT NOT NULL, `instituteId` INTEGER, `title` TEXT NOT NULL, `bodyWording` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_instituteId` ON `certificate_templates` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_certificateType` ON `certificate_templates` (`certificateType`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_numbering_configs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `prefix` TEXT NOT NULL, `nextSequence` INTEGER NOT NULL, `includeYear` INTEGER NOT NULL, `resetAnnually` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificate_numbering_configs_instituteId` ON `certificate_numbering_configs` (`instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateNumber` TEXT, `certificateType` TEXT NOT NULL, `status` TEXT NOT NULL, `instituteId` INTEGER NOT NULL, `departmentId` INTEGER, `doctorId` INTEGER NOT NULL, `patientId` INTEGER NOT NULL, `parentCertificateId` INTEGER, `replacedByCertificateId` INTEGER, `payloadJson` TEXT NOT NULL, `doctorSnapshotJson` TEXT, `instituteSnapshotJson` TEXT, `patientSnapshotJson` TEXT, `pdfPath` TEXT, `issuedAt` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`patientId`) REFERENCES `patients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificates_certificateNumber` ON `certificates` (`certificateNumber`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_instituteId` ON `certificates` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_departmentId` ON `certificates` (`departmentId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_doctorId` ON `certificates` (`doctorId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_patientId` ON `certificates` (`patientId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_status` ON `certificates` (`status`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `audit_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `entityType` TEXT NOT NULL, `entityId` INTEGER NOT NULL, `action` TEXT NOT NULL, `summary` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_history_entityType_entityId` ON `audit_history` (`entityType`, `entityId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_history_timestamp` ON `audit_history` (`timestamp`)")

                        db.execSQL("INSERT INTO institutes VALUES (1, 'V1 Clinic', 'Road 1', '9876543210', NULL, NULL, NULL, NULL, 1, 1, 0, 1111, 1111)")
                        db.execSQL("INSERT INTO doctors VALUES (1, 'Dr. V1', 'MBBS', NULL, 'NMC', 'REG1', NULL, NULL, 'MANUAL_PRINT_AND_SIGN', NULL, 1, 0, 1111, 1111)")
                        db.execSQL("INSERT INTO patients VALUES (1, 'Mr.', 'Pat V1', '30', '9876500001', 'M1', 'M2', NULL, NULL, NULL, 0, 2222)")
                        db.execSQL("INSERT INTO certificates VALUES (1, 'CERTQ-V1', 'general_medical', 'ISSUED', 1, NULL, 1, 1, NULL, NULL, '{}', '{}', '{}', '{}', NULL, 3333, 3333, 3333)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, CertQDatabase::class.java, dbName)
            .addMigrations(
                CertQMigrations.MIGRATION_1_2,
                CertQMigrations.MIGRATION_2_3,
                CertQMigrations.MIGRATION_3_4,
                CertQMigrations.MIGRATION_4_5,
                CertQMigrations.MIGRATION_5_6,
                CertQMigrations.MIGRATION_6_7,
                CertQMigrations.MIGRATION_7_8,
            )
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val patient = migratedDb.patientDao().getById(1)
            assertNotNull(patient)
            assertEquals(2222L, patient?.updatedAt)

            val cert = migratedDb.certificateDao().getById(1)
            assertNotNull(cert)
            assertEquals("CERTQ-V1", cert?.certificateNumber)
            assertTrue(cert?.status == "ISSUED")
            assertEquals(false, cert?.includeDiagnosis)
            assertEquals(false, cert?.doctorReviewConfirmed)
            assertEquals(null, cert?.templateId)
            assertEquals(null, cert?.templateVersion)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
