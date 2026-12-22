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
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.DeleteOutcome
import com.certq.core.data.repository.DoctorRepository
import com.certq.core.data.repository.OrganizationRepository
import com.certq.core.data.repository.SaveDepartmentOutcome
import com.certq.core.data.repository.SwitchDoctorOutcome
import com.certq.core.domain.model.AuthorityCategory
import com.certq.core.domain.model.IndianMedicalCouncilDirectory
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.validation.SetupValidators
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class DoctorAndCouncilTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var orgRepo: OrganizationRepository
    private lateinit var docRepo: DoctorRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        orgRepo = OrganizationRepository(
            prefsDataStore = prefs,
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            doctorDao = db.doctorDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        docRepo = DoctorRepository(
            prefsDataStore = prefs,
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            certificateDao = db.certificateDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `council directory distinguishes NMC, EMRB, NMR, and State Medical Councils`() {
        assertEquals("2026.12.1", IndianMedicalCouncilDirectory.DIRECTORY_VERSION)
        assertTrue(IndianMedicalCouncilDirectory.entries.size >= 34)

        val nmr = IndianMedicalCouncilDirectory.findById("nmc_nmr")
        assertNotNull(nmr)
        assertEquals(AuthorityCategory.NATIONAL_REGISTER, nmr?.category)

        val emrb = IndianMedicalCouncilDirectory.findById("nmc_emrb")
        assertEquals(AuthorityCategory.AUTONOMOUS_BOARD, emrb?.category)

        val nmc = IndianMedicalCouncilDirectory.findById("nmc_national")
        assertEquals(AuthorityCategory.NATIONAL_COMMISSION, nmc?.category)

        val keralaSearch = IndianMedicalCouncilDirectory.search("Kerala")
        assertTrue(keralaSearch.any { it.officialName.contains("Travancore Cochin", ignoreCase = true) })

        val mahaSearch = IndianMedicalCouncilDirectory.search("Maharashtra")
        assertTrue(mahaSearch.any { it.id == "smc_maharashtra" })
    }

    @Test
    fun `doctor registration number is retained verbatim and email is validated`() = runBlocking {
        val badEmail = SetupValidators.validateDoctor("Dr. A", "MBBS", "DMC", "DMC/2020/0012-A", email = "invalid")
        assertFalse(badEmail.isValid)
        assertNotNull(badEmail.emailError)

        val docId = docRepo.saveDoctor(
            existingId = null,
            fullName = "Dr. A. Nair",
            qualification = "MBBS, MD",
            specialization = "General Medicine",
            medicalCouncilId = "smc_kerala_tcmc",
            medicalCouncil = "Travancore Cochin Medical Council, Trivandrum",
            registrationNumber = "  TCMC-1998/0451-K  ",
            registrationDate = "1998-06-15",
            hprId = "12-3456-7890-1234",
            contactNumber = "9876543210",
            email = "dr.nair@clinic.in",
            photoPath = null,
            signatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
            signatureAssetPath = null,
        )

        val saved = docRepo.getDoctor(docId)
        assertEquals("TCMC-1998/0451-K", saved?.registrationNumber)
        assertEquals("12-3456-7890-1234", saved?.hprId)
        assertEquals("smc_kerala_tcmc", saved?.medicalCouncilId)
    }

    @Test
    fun `multiple institutes and departments associate cleanly and reject cross-institute department`() = runBlocking {
        val inst1 = orgRepo.saveInstitute(null, "Clinic 1", "Addr 1", "9876543210", null, null, null, null, null, null)
        val inst2 = orgRepo.saveInstitute(null, "Clinic 2", "Addr 2", "9876543211", null, null, null, null, null, null)
        val dept1 = (orgRepo.saveDepartment(inst1, null, "Medicine") as SaveDepartmentOutcome.Saved).departmentId
        val dept2 = (orgRepo.saveDepartment(inst2, null, "Paediatrics") as SaveDepartmentOutcome.Saved).departmentId

        val docId = docRepo.saveDoctor(
            null, "Dr. Multi", "MBBS", null, null, "Maharashtra Medical Council", "MMC-99",
            null, null, null, null, null, SignatureMode.NONE, null,
        )

        val assoc1 = docRepo.associateDoctorWithInstitute(docId, inst1, dept1, isPrimary = true)
        val assoc2 = docRepo.associateDoctorWithInstitute(docId, inst2, dept2, isPrimary = false)
        // Updating association preserves PK
        val assoc1Updated = docRepo.associateDoctorWithInstitute(docId, inst1, null, isPrimary = true)
        assertEquals(assoc1, assoc1Updated)

        // Cross-institute department rejected
        try {
            docRepo.associateDoctorWithInstitute(docId, inst1, dept2)
            fail("Expected cross-institute department rejection")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val details = docRepo.observeDoctorDetails(docId).first()
        assertEquals(2, details?.associations?.size)
        assertTrue(assoc2 > 0L)
    }

    @Test
    fun `active doctor validates institute association, persists restart, and warns on drafts`() = runBlocking {
        val inst1 = orgRepo.saveInstitute(null, "Inst 1", "Addr 1", "9876543210", null, null, null, null, null, null)
        val inst2 = orgRepo.saveInstitute(null, "Inst 2", "Addr 2", "9876543211", null, null, null, null, null, null)
        val doc1 = docRepo.saveDoctor(null, "Dr. One", "MBBS", null, null, "NMC", "REG-1", null, null, null, null, null, SignatureMode.MANUAL_PRINT_AND_SIGN, null)
        val doc2 = docRepo.saveDoctor(null, "Dr. Two", "MD", null, null, "NMC", "REG-2", null, null, null, null, null, SignatureMode.MANUAL_PRINT_AND_SIGN, null)

        docRepo.associateDoctorWithInstitute(doc1, inst1, null, isPrimary = true)
        docRepo.associateDoctorWithInstitute(doc2, inst1, null, isPrimary = false)
        orgRepo.confirmSwitchActiveInstitute(inst1)
        docRepo.confirmSwitchActiveDoctor(doc1)

        // Restart simulation
        val recreatedDocRepo = DoctorRepository(
            OnboardingPreferencesDataStore(context),
            db.doctorDao(),
            db.instituteDao(),
            db.departmentDao(),
            db.certificateDao(),
            db.auditHistoryDao(),
        )
        val activeState = recreatedDocRepo.activeDoctorState.first()
        assertTrue(activeState is ActiveDoctorState.Active)
        assertEquals(doc1, (activeState as ActiveDoctorState.Active).doctor.id)

        // Switching to inst2 where doc1 is NOT associated -> Unavailable (never silently switches)
        orgRepo.confirmSwitchActiveInstitute(inst2)
        val unavailable = recreatedDocRepo.activeDoctorState.first()
        assertTrue(unavailable is ActiveDoctorState.Unavailable)

        // Switch back to inst1 & create draft under doc1 -> switching to doc2 warns
        orgRepo.confirmSwitchActiveInstitute(inst1)
        val patId = db.patientDao().upsert(PatientEntity(title = "Mr.", fullName = "Pat", dobOrAge = "25", primaryContact = "9999999999", identificationMark1 = "M1", identificationMark2 = "M2"))
        db.certificateDao().insert(CertificateEntity(certificateType = "medical_leave", status = "DRAFT", instituteId = inst1, doctorId = doc1, patientId = patId))

        val switchOutcome = recreatedDocRepo.requestSwitchActiveDoctor(doc2)
        assertTrue(switchOutcome is SwitchDoctorOutcome.RequiresDraftConfirmation)

        // Archive doc1 -> activeDoctorState becomes NoneSelected (never silently picks doc2)
        recreatedDocRepo.archiveDoctor(doc1)
        assertEquals(ActiveDoctorState.NoneSelected, recreatedDocRepo.activeDoctorState.first())
    }

    @Test
    fun `editing, archiving, or deactivating association preserves issued certificate snapshots`() = runBlocking {
        val instId = orgRepo.saveInstitute(null, "Inst", "Addr", "9876543210", null, null, null, null, null, null)
        val docId = docRepo.saveDoctor(null, "Dr. Original", "MBBS", null, null, "DMC", "DMC-1", null, null, null, null, null, SignatureMode.MANUAL_PRINT_AND_SIGN, null)
        docRepo.associateDoctorWithInstitute(docId, instId, null)
        val patId = db.patientDao().upsert(PatientEntity(title = "Mr.", fullName = "Pat", dobOrAge = "30", primaryContact = "9999999999", identificationMark1 = "M1", identificationMark2 = "M2"))
        val certId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-1",
                certificateType = "general_medical",
                status = "ISSUED",
                instituteId = instId,
                doctorId = docId,
                patientId = patId,
                doctorSnapshotJson = """{"name":"Dr. Original"}""",
            ),
        )

        // Hard delete blocked
        assertEquals(DeleteOutcome.BlockedByHistory, docRepo.deleteDoctorIfSafe(docId))

        // Deactivate association & archive doctor
        docRepo.deactivateOrRemoveAssociation(docId, instId)
        docRepo.archiveDoctor(docId)

        val cert = db.certificateDao().getById(certId)
        assertEquals("""{"name":"Dr. Original"}""", cert?.doctorSnapshotJson)
    }

    @Test
    fun `migration 3 to 4 adds doctor columns while preserving existing doctor records`() {
        val dbName = "migration_3_4_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `institutes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `contactNumber` TEXT NOT NULL, `hfrId` TEXT, `ceaNumber` TEXT, `email` TEXT, `website` TEXT, `logoPath` TEXT, `customHeaderPath` TEXT, `letterheadId` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `departments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `normalizedName` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId` ON `departments` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId_normalizedName` ON `departments` (`instituteId`, `normalizedName`)")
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

                        db.execSQL("INSERT INTO doctors VALUES (1, 'Dr. V3', 'MBBS', NULL, 'Delhi Medical Council', 'DMC-V3', NULL, NULL, 'MANUAL_PRINT_AND_SIGN', NULL, 1, 0, 1000, 1000)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, CertQDatabase::class.java, dbName)
            .addMigrations(
                CertQMigrations.MIGRATION_3_4,
                CertQMigrations.MIGRATION_4_5,
                CertQMigrations.MIGRATION_5_6,
                CertQMigrations.MIGRATION_6_7,
                CertQMigrations.MIGRATION_7_8,
            )
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val doc = migratedDb.doctorDao().getById(1)
            assertEquals("Dr. V3", doc?.fullName)
            assertEquals("DMC-V3", doc?.registrationNumber)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
