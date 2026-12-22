package com.certq

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.CertQMigrations
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.DeleteOutcome
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SwitchInstituteOutcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OrganizationAndMigrationTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var repo: OrganizationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        repo = OrganizationRepository(
            prefsDataStore = prefs,
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `active institute persists across repository recreation and handles archived active id`() = runBlocking {
        val inst1 = repo.saveInstitute(
            existingId = null,
            name = "Alpha Clinic",
            address = "Road 1",
            contactNumber = "9876543210",
            hfrId = null,
            ceaNumber = null,
            email = null,
            website = null,
            logoPath = null,
            customHeaderPath = null,
        )
        val inst2 = repo.saveInstitute(
            existingId = null,
            name = "Beta Hospital",
            address = "Road 2",
            contactNumber = "9876543211",
            hfrId = null,
            ceaNumber = null,
            email = "info@beta.in",
            website = "https://beta.in",
            logoPath = null,
            customHeaderPath = null,
        )

        repo.confirmSwitchActiveInstitute(inst2)

        // Recreate repository reading the same DataStore & Room instance
        val recreatedRepo = OrganizationRepository(
            prefsDataStore = OnboardingPreferencesDataStore(context),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        val activeState = recreatedRepo.activeInstituteState.first()
        assertTrue(activeState is ActiveInstituteState.Active)
        assertEquals(inst2, (activeState as ActiveInstituteState.Active).institute.id)

        // Archive inst2 -> must NOT silently switch to inst1
        recreatedRepo.archiveInstitute(inst2, currentActiveId = inst2)
        val afterArchive = recreatedRepo.activeInstituteState.first()
        assertEquals(ActiveInstituteState.NoneSelected, afterArchive)

        // Stale missing activeInstituteId -> Unavailable
        prefs.setActiveInstituteId(9999L)
        val unavailable = recreatedRepo.activeInstituteState.first()
        assertTrue(unavailable is ActiveInstituteState.Unavailable)
        assertEquals(9999L, (unavailable as ActiveInstituteState.Unavailable).instituteId)
        assertEquals("Alpha Clinic", db.instituteDao().getById(inst1)?.name)
    }

    @Test
    fun `switching institute warns when unfinished drafts exist on current institute`() = runBlocking {
        val inst1 = repo.saveInstitute(null, "Clinic A", "Addr A", "9876543210", null, null, null, null, null, null)
        val inst2 = repo.saveInstitute(null, "Clinic B", "Addr B", "9876543211", null, null, null, null, null, null)
        val docId = db.doctorDao().upsert(DoctorEntity(fullName = "Dr. X", qualification = "MBBS", medicalCouncil = "NMC", registrationNumber = "123"))
        val patId = db.patientDao().upsert(PatientEntity(title = "Mr.", fullName = "P1", dobOrAge = "30", primaryContact = "9999999999", identificationMark1 = "M1", identificationMark2 = "M2"))
        db.certificateDao().insert(
            CertificateEntity(
                certificateType = "medical_leave",
                status = "DRAFT",
                instituteId = inst1,
                doctorId = docId,
                patientId = patId,
            ),
        )

        val outcome = repo.requestSwitchActiveInstitute(currentActiveId = inst1, targetInstituteId = inst2)
        assertTrue(outcome is SwitchInstituteOutcome.RequiresDraftConfirmation)
        assertEquals(1, (outcome as SwitchInstituteOutcome.RequiresDraftConfirmation).draftCount)
    }

    @Test
    fun `duplicate department prevention uses normalized name within same institute only`() = runBlocking {
        val inst1 = repo.saveInstitute(null, "Clinic A", "Addr A", "9876543210", null, null, null, null, null, null)
        val inst2 = repo.saveInstitute(null, "Clinic B", "Addr B", "9876543211", null, null, null, null, null, null)

        val first = repo.saveDepartment(inst1, null, "General Medicine")
        assertTrue(first is SaveDepartmentOutcome.Saved)

        val dup = repo.saveDepartment(inst1, null, "  general   medicine ")
        assertEquals(SaveDepartmentOutcome.DuplicateName, dup)

        // Same name in a different institute is allowed
        val otherInst = repo.saveDepartment(inst2, null, "General Medicine")
        assertTrue(otherInst is SaveDepartmentOutcome.Saved)
    }

    @Test
    fun `cross institute department assignment is rejected and history blocks hard delete`() = runBlocking {
        val inst1 = repo.saveInstitute(null, "Clinic A", "Addr A", "9876543210", null, null, null, null, null, null)
        val inst2 = repo.saveInstitute(null, "Clinic B", "Addr B", "9876543211", null, null, null, null, null, null)
        val deptInInst2 = (repo.saveDepartment(inst2, null, "Paediatrics") as SaveDepartmentOutcome.Saved).departmentId
        val docId = db.doctorDao().upsert(DoctorEntity(fullName = "Dr. Y", qualification = "MD", medicalCouncil = "DMC", registrationNumber = "456"))

        try {
            repo.assignDoctorToInstitute(doctorId = docId, instituteId = inst1, departmentId = deptInInst2)
            fail("Expected IllegalArgumentException for cross-institute department assignment")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        // Valid assignment in inst2 blocks hard delete of deptInInst2 and inst2
        repo.assignDoctorToInstitute(doctorId = docId, instituteId = inst2, departmentId = deptInInst2)
        assertEquals(DeleteOutcome.BlockedByHistory, repo.deleteDepartmentIfSafe(deptInInst2))
        assertEquals(DeleteOutcome.BlockedByHistory, repo.deleteInstituteIfSafe(inst2, null))
    }

    @Test
    fun `migration 2 to 3 preserves institutes and backfills department normalizedName and updatedAt`() {
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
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
                        db.execSQL("CREATE TABLE IF NOT EXISTS `patients` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `fullName` TEXT NOT NULL, `dobOrAge` TEXT NOT NULL, `primaryContact` TEXT NOT NULL, `identificationMark1` TEXT NOT NULL, `identificationMark2` TEXT NOT NULL, `gender` TEXT, `address` TEXT, `alternateContact` TEXT, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateType` TEXT NOT NULL, `instituteId` INTEGER, `title` TEXT NOT NULL, `bodyWording` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_instituteId` ON `certificate_templates` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_certificateType` ON `certificate_templates` (`certificateType`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_numbering_configs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `prefix` TEXT NOT NULL, `nextSequence` INTEGER NOT NULL, `includeYear` INTEGER NOT NULL, `resetAnnually` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificate_numbering_configs_instituteId` ON `certificate_numbering_configs` (`instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateNumber` TEXT, `certificateType` TEXT NOT NULL, `status` TEXT NOT NULL, `instituteId` INTEGER NOT NULL, `departmentId` INTEGER, `doctorId` INTEGER NOT NULL, `patientId` INTEGER NOT NULL, `parentCertificateId` INTEGER, `replacedByCertificateId` INTEGER, `payloadJson` TEXT NOT NULL, `doctorSnapshotJson` TEXT, `instituteSnapshotJson` TEXT, `departmentSnapshotJson` TEXT, `patientSnapshotJson` TEXT, `pdfPath` TEXT, `issuedAt` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`patientId`) REFERENCES `patients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`parentCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`replacedByCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificates_certificateNumber` ON `certificates` (`certificateNumber`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_instituteId` ON `certificates` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_departmentId` ON `certificates` (`departmentId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_doctorId` ON `certificates` (`doctorId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_patientId` ON `certificates` (`patientId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_status` ON `certificates` (`status`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_parentCertificateId` ON `certificates` (`parentCertificateId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_replacedByCertificateId` ON `certificates` (`replacedByCertificateId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `audit_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `entityType` TEXT NOT NULL, `entityId` INTEGER NOT NULL, `action` TEXT NOT NULL, `summary` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_history_entityType_entityId` ON `audit_history` (`entityType`, `entityId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_history_timestamp` ON `audit_history` (`timestamp`)")

                        db.execSQL("INSERT INTO institutes VALUES (1, 'V2 Clinic', 'Road 2', '9876543210', NULL, NULL, NULL, NULL, 1, 1, 0, 1000, 1000)")
                        db.execSQL("INSERT INTO departments VALUES (1, 1, 'Cardiology', 0, 2000)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, CertQDatabase::class.java, dbName)
            .addMigrations(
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
            val inst = migratedDb.instituteDao().getById(1)
            assertEquals("V2 Clinic", inst?.name)
            val dept = migratedDb.departmentDao().getById(1)
            assertEquals("cardiology", dept?.normalizedName)
            assertEquals(2000L, dept?.updatedAt)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
