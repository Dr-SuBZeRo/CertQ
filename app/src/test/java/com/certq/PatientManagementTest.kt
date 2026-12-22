package com.certq

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.CertQMigrations
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.repository.CertificateIssuanceRepository
import com.certq.core.data.repository.PatientDeleteOutcome
import com.certq.core.data.repository.PatientFilter
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.validation.DobOrAgeMode
import com.certq.core.domain.validation.PatientAddressCodec
import com.certq.core.domain.validation.PatientAgeCalculator
import com.certq.core.domain.validation.PatientAgeDisplay
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientRelationshipType
import com.certq.core.domain.validation.PatientTitle
import com.certq.core.domain.validation.PatientValidator
import com.certq.core.pdf.CertificatePdfGenerator
import com.certq.feature.certificates.CertificateDetailUiState
import com.certq.feature.certificates.CertificateHistoryViewModel
import com.certq.feature.patients.PatientViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PatientManagementTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var repo: PatientRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = PatientRepository(
            patientDao = db.patientDao(),
            certificateDao = db.certificateDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `patient validation rejects missing or invalid fields and M-s title`() {
        val today = LocalDate.of(2026, 12, 16)

        val missingCustomTitle = PatientValidator.validate(
            selectedTitle = PatientTitle.OTHER,
            customTitle = "  ",
            fullName = "Rohan Sharma",
            dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION,
            dobInput = "",
            ageInput = "28",
            primaryContact = "9876543210",
            alternateContact = "",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on right forearm",
            today = today,
        )
        assertNotNull(missingCustomTitle.titleError)

        val msTitleRejected = PatientValidator.validate(
            selectedTitle = PatientTitle.OTHER,
            customTitle = "M/s.",
            fullName = "Rohan Sharma",
            dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION,
            dobInput = "",
            ageInput = "28",
            primaryContact = "9876543210",
            alternateContact = "",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on right forearm",
            today = today,
        )
        assertNotNull(msTitleRejected.titleError)

        val futureDob = PatientValidator.validate(
            selectedTitle = PatientTitle.MR,
            customTitle = "",
            fullName = "",
            dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH,
            dobInput = "2027-01-01",
            ageInput = "",
            primaryContact = "123",
            alternateContact = "abc",
            identificationMark1 = "",
            identificationMark2 = "",
            today = today,
        )
        assertFalse(futureDob.isValid)
        assertNotNull(futureDob.fullNameError)
        assertNotNull(futureDob.dobOrAgeError)
        assertNotNull(futureDob.primaryContactError)
        assertNotNull(futureDob.alternateContactError)
        assertNotNull(futureDob.identificationMark1Error)
        assertNotNull(futureDob.identificationMark2Error)

        val invalidAge = PatientValidator.validate(
            selectedTitle = PatientTitle.MRS,
            customTitle = "",
            fullName = "Anita Verma",
            dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION,
            dobInput = "",
            ageInput = "150",
            primaryContact = "+91 98765 43210",
            alternateContact = "",
            identificationMark1 = "Mole on chin",
            identificationMark2 = "Birthmark on shoulder",
            today = today,
        )
        assertNotNull(invalidAge.dobOrAgeError)
        assertEquals(null, invalidAge.primaryContactError)
    }

    @Test
    fun `dob and age helper distinguishes DOB from age at registration without overwriting DOB`() {
        val today = LocalDate.of(2026, 12, 16)
        val dobDisplay = PatientDobAgeHelper.formatDisplay("1994-05-18", today)
        assertTrue(dobDisplay.startsWith("DOB: 18 May 1994"))
        assertTrue(dobDisplay.contains("32 yrs"))

        val ageDisplay = PatientDobAgeHelper.formatDisplay("32 yrs", today)
        assertEquals("Age at registration: 32 yrs", ageDisplay)
    }

    @Test
    fun `create, retrieve, search by name or phone, archive and restore patient`() = runBlocking {
        val id1 = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Arjun Menon",
            dobOrAge = "1990-08-10",
            primaryContact = "+91 98765 43210",
            identificationMark1 = "Mole on right hand",
            identificationMark2 = "Scar on forehead",
            gender = "Male",
            address = "MG Road, Kochi",
            alternateContact = null,
        )
        val id2 = repo.savePatient(
            patientId = null,
            title = "Ms.",
            fullName = "Priya Nair",
            dobOrAge = "29 yrs",
            primaryContact = "9123456789",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on left wrist",
            gender = "Female",
            address = null,
            alternateContact = null,
        )

        assertEquals("Arjun Menon", repo.getPatient(id1)?.fullName)
        assertEquals(1, repo.observePatients("Arjun", PatientFilter.ACTIVE).first().size)
        assertEquals(1, repo.observePatients("91234", PatientFilter.ACTIVE).first().size)

        assertTrue(repo.archivePatient(id1))
        assertEquals(1, repo.observePatients("", PatientFilter.ACTIVE).first().size)
        assertEquals(1, repo.observePatients("", PatientFilter.ARCHIVED).first().size)
        assertEquals(2, repo.observePatients("", PatientFilter.ALL).first().size)

        assertTrue(repo.restorePatient(id1))
        assertEquals(2, repo.observePatients("", PatientFilter.ACTIVE).first().size)
        assertEquals(id2, repo.observePatients("Priya", PatientFilter.ACTIVE).first().first().id)
    }

    @Test
    fun `patient update preserves ID and does not modify issued certificate snapshots or block archival`() = runBlocking {
        val instId = db.instituteDao().upsert(
            InstituteEntity(name = "Care Clinic", address = "Pune", contactNumber = "9000000000"),
        )
        val docId = db.doctorDao().upsert(
            DoctorEntity(
                fullName = "Dr. Kulkarni",
                qualification = "MBBS",
                medicalCouncil = "Maharashtra Medical Council",
                registrationNumber = "MMC-1001",
            ),
        )
        val patientId = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Suresh Patil",
            dobOrAge = "1985-03-12",
            primaryContact = "9888877777",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = "Old Address",
            alternateContact = null,
        )
        val snapshotJson = """{"title":"Mr.","fullName":"Suresh Patil","dobOrAge":"1985-03-12"}"""
        val certId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-2026-0001",
                certificateType = "medical_leave",
                status = "ISSUED",
                instituteId = instId,
                doctorId = docId,
                patientId = patientId,
                doctorSnapshotJson = """{"fullName":"Dr. Kulkarni"}""",
                instituteSnapshotJson = """{"name":"Care Clinic"}""",
                patientSnapshotJson = snapshotJson,
                issuedAt = 1700000000000L,
            ),
        )

        // Update patient profile
        val updatedId = repo.savePatient(
            patientId = patientId,
            title = "Dr.",
            fullName = "Suresh V. Patil",
            dobOrAge = "1985-03-12",
            primaryContact = "9888877778",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = "New Address",
            alternateContact = null,
        )
        assertEquals(patientId, updatedId)
        assertEquals("Suresh V. Patil", repo.getPatient(patientId)?.fullName)

        // Issued certificate snapshot remains untouched
        val cert = db.certificateDao().getById(certId)!!
        assertEquals(snapshotJson, cert.patientSnapshotJson)

        // Dependent patient cannot be hard-deleted
        val deleteOutcome = repo.deletePatientIfSafe(patientId)
        assertTrue(deleteOutcome is PatientDeleteOutcome.BlockedByHistory)
        assertNotNull(repo.getPatient(patientId))

        // Archiving preserves certificate history
        assertTrue(repo.archivePatient(patientId))
        val details = repo.observePatientDetails(patientId).first()!!
        assertTrue(details.patient.isArchived)
        assertEquals(1, details.linkedCertificateCount)
        assertEquals("CERTQ-2026-0001", details.certificateHistory.first().certificateNumber)
        assertEquals("Care Clinic", details.certificateHistory.first().instituteName)
        assertEquals("Dr. Kulkarni", details.certificateHistory.first().doctorName)
    }

    @Test
    fun `safe deletion succeeds only when patient has no linked certificates`() = runBlocking {
        val patientId = repo.savePatient(
            patientId = null,
            title = "Miss",
            fullName = "Kavya Rao",
            dobOrAge = "19 yrs",
            primaryContact = "9777766666",
            identificationMark1 = "Mole on chin",
            identificationMark2 = "Scar on thumb",
            gender = "Female",
            address = null,
            alternateContact = null,
        )
        assertEquals(PatientDeleteOutcome.Deleted, repo.deletePatientIfSafe(patientId))
        assertEquals(null, repo.getPatient(patientId))
    }

    @Test
    fun `duplicate warning detects potential match without auto-merging and ViewModel allows override`() = runBlocking {
        val existingId = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Vikram Das",
            dobOrAge = "1992-01-15",
            primaryContact = "9666655555",
            identificationMark1 = "Mole on ear",
            identificationMark2 = "Scar on arm",
            gender = null,
            address = null,
            alternateContact = null,
        )

        val vm = PatientViewModel(repo)
        var savedCallbackCalled = false
        vm.savePatient(
            patientId = null,
            selectedTitle = PatientTitle.MR,
            customTitle = "",
            fullName = "Vikram Das",
            dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH,
            dobInput = "1992-01-15",
            ageInput = "",
            primaryContact = "9666655555",
            alternateContact = "",
            gender = null,
            address = "",
            identificationMark1 = "Different mark 1",
            identificationMark2 = "Different mark 2",
            bypassDuplicateWarning = false,
            onSaved = { savedCallbackCalled = true },
        )
        repeat(20) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (vm.duplicateMatches.value.isNotEmpty()) return@repeat
            delay(20)
        }
        assertFalse(savedCallbackCalled)
        assertEquals(1, vm.duplicateMatches.value.size)
        assertEquals(existingId, vm.duplicateMatches.value.first().patient.id)

        // Confirming "Save as New Patient" creates a distinct second record without merging
        var newId = 0L
        vm.savePatient(
            patientId = null,
            selectedTitle = PatientTitle.MR,
            customTitle = "",
            fullName = "Vikram Das",
            dobOrAgeMode = DobOrAgeMode.DATE_OF_BIRTH,
            dobInput = "1992-01-15",
            ageInput = "",
            primaryContact = "9666655555",
            alternateContact = "",
            gender = null,
            address = "",
            identificationMark1 = "Different mark 1",
            identificationMark2 = "Different mark 2",
            bypassDuplicateWarning = true,
            onSaved = { newId = it },
        )
        repeat(20) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (newId > 0L) return@repeat
            delay(20)
        }
        assertTrue(newId > 0L && newId != existingId)
        assertEquals(2, repo.observePatients("", PatientFilter.ACTIVE).first().size)
    }

    @Test
    fun `PatientAgeCalculator handles before and after birthday, leap year, future DOB, and age-only legacy records`() {
        val dob = LocalDate.of(1996, 6, 15)
        assertEquals(29, PatientAgeCalculator.calculateCompletedYears(dob, LocalDate.of(2026, 6, 14)))
        assertEquals(30, PatientAgeCalculator.calculateCompletedYears(dob, LocalDate.of(2026, 6, 15)))
        assertEquals(30, PatientAgeCalculator.calculateCompletedYears(dob, LocalDate.of(2026, 6, 16)))

        // Leap-year birthday
        val leapDob = LocalDate.of(2000, 2, 29)
        assertEquals(23, PatientAgeCalculator.calculateCompletedYears(leapDob, LocalDate.of(2024, 2, 28)))
        assertEquals(24, PatientAgeCalculator.calculateCompletedYears(leapDob, LocalDate.of(2024, 2, 29)))
        assertEquals(24, PatientAgeCalculator.calculateCompletedYears(leapDob, LocalDate.of(2025, 2, 28)))
        assertEquals(25, PatientAgeCalculator.calculateCompletedYears(leapDob, LocalDate.of(2025, 3, 1)))

        // Future DOB rejected
        assertNull(PatientAgeCalculator.calculateCompletedYears(LocalDate.of(2030, 1, 1), LocalDate.of(2026, 12, 22)))

        // Age-only legacy presentation
        val ageOnly = PatientAgeCalculator.resolveDisplay("42 yrs", LocalDate.of(2026, 12, 22))
        assertTrue(ageOnly is PatientAgeDisplay.AgeAtRegistration)
        assertEquals(42, (ageOnly as PatientAgeDisplay.AgeAtRegistration).years)

        // Invalid legacy string handled gracefully
        val invalid = PatientAgeCalculator.resolveDisplay("Unknown", LocalDate.of(2026, 12, 22))
        assertTrue(invalid is PatientAgeDisplay.LegacyRaw)
    }

    @Test
    fun `PatientAddressCodec preserves legacy single-string and formats structured fields`() {
        val formatted = PatientAddressCodec.format("12 MG Road", "Apt 4B", "Bengaluru", "Karnataka")
        assertEquals("12 MG Road, Apt 4B, Bengaluru, Karnataka", formatted)
        val parsed = PatientAddressCodec.parse(formatted)
        assertEquals("12 MG Road", parsed.street1)
        assertEquals("Apt 4B", parsed.street2)
        assertEquals("Bengaluru", parsed.city)
        assertEquals("Karnataka", parsed.state)

        val legacy = PatientAddressCodec.parse("42 Old Market Lane")
        assertEquals("42 Old Market Lane", legacy.street1)
        assertEquals("", legacy.city)
    }

    @Test
    fun `combined search by name, contact, ID and status filters preserve editing ID and history`() = runBlocking {
        val p1 = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Karthik M",
            dobOrAge = "1990-04-10",
            primaryContact = "9876500001",
            identificationMark1 = "Mole on chin",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = "10 Park St, Chennai, Tamil Nadu",
            alternateContact = null,
        )
        val p2 = repo.savePatient(
            patientId = null,
            title = "Ms.",
            fullName = "Priya S",
            dobOrAge = "31 yrs",
            primaryContact = "9876500002",
            identificationMark1 = "Birthmark on arm",
            identificationMark2 = "Mole on neck",
            gender = "Female",
            address = null,
            alternateContact = null,
        )
        repo.archivePatient(p2)

        assertEquals(2, repo.observePatients("", PatientFilter.ALL).first().size)
        assertEquals(listOf(p1), repo.observePatients("", PatientFilter.ACTIVE).first().map { it.id })
        assertEquals(listOf(p2), repo.observePatients("", PatientFilter.ARCHIVED).first().map { it.id })

        // Search by ID, name, and contact across filters
        assertEquals(listOf(p1), repo.observePatients(p1.toString(), PatientFilter.ACTIVE).first().map { it.id })
        assertEquals(listOf(p2), repo.observePatients("Priya", PatientFilter.ARCHIVED).first().map { it.id })
        assertEquals(listOf(p2), repo.observePatients("9876500002", PatientFilter.ALL).first().map { it.id })

        // Edit p1 preserves ID
        val updatedId = repo.savePatient(
            patientId = p1,
            title = "Mr.",
            fullName = "Karthik M Updated",
            dobOrAge = "1990-04-10",
            primaryContact = "9876500001",
            identificationMark1 = "Mole on chin",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = "10 Park St, Chennai, Tamil Nadu",
            alternateContact = "9876500099",
        )
        assertEquals(p1, updatedId)
        assertEquals("Karthik M Updated", repo.getPatient(p1)?.fullName)
    }

    @Test
    fun `guardian relative and six-field structured address persist and clear cleanly`() = runBlocking {
        val invalidOther = PatientValidator.validate(
            selectedTitle = PatientTitle.MR,
            customTitle = "",
            fullName = "Suresh Kumar",
            dobOrAgeMode = DobOrAgeMode.AGE_AT_REGISTRATION,
            dobInput = "",
            ageInput = "40",
            primaryContact = "9876543210",
            alternateContact = "",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on arm",
            relativeName = "Ramesh Kumar",
            relationshipType = PatientRelationshipType.OTHER,
            customRelationship = "  ",
        )
        assertNotNull(invalidOther.customRelationshipError)

        val savedId = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "  Suresh   Kumar ",
            dobOrAge = "40 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on arm",
            gender = "Male",
            address = null,
            alternateContact = null,
            relativeName = "  Ramesh   Kumar ",
            relationshipType = PatientRelationshipType.OTHER,
            customRelationship = "  Brother-in-law  ",
            street1 = "22 Baker Street",
            street2 = "Apt 4B",
            city = "London",
            state = "Greater London",
            pinCode = "NW1 6XE",
            country = "United Kingdom",
        )

        val loaded = repo.getPatient(savedId)!!
        assertEquals("Suresh Kumar", loaded.fullName)
        assertEquals("Ramesh Kumar", loaded.relativeName)
        assertEquals("OTHER", loaded.relationshipType)
        assertEquals("Brother-in-law", loaded.customRelationship)
        assertEquals("22 Baker Street", loaded.street1)
        assertEquals("Apt 4B", loaded.street2)
        assertEquals("London", loaded.city)
        assertEquals("Greater London", loaded.state)
        assertEquals("NW1 6XE", loaded.pinCode)
        assertEquals("United Kingdom", loaded.country)
        assertTrue(loaded.address.orEmpty().contains("NW1 6XE"))
        assertTrue(loaded.address.orEmpty().contains("United Kingdom"))

        // Clearing relativeName clears relationshipType and customRelationship
        repo.savePatient(
            patientId = savedId,
            title = "Mr.",
            fullName = "Suresh Kumar",
            dobOrAge = "40 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on neck",
            identificationMark2 = "Scar on arm",
            gender = "Male",
            address = null,
            alternateContact = null,
            relativeName = "   ",
            relationshipType = PatientRelationshipType.OTHER,
            customRelationship = "Brother-in-law",
            street1 = "22 Baker Street",
            street2 = "Apt 4B",
            city = "London",
            state = "Greater London",
            pinCode = "NW1 6XE",
            country = "United Kingdom",
        )
        val cleared = repo.getPatient(savedId)!!
        assertNull(cleared.relativeName)
        assertNull(cleared.relationshipType)
        assertNull(cleared.customRelationship)
    }

    @Test
    fun `search supports relative name case-insensitively from first character without duplicates`() = runBlocking {
        val p1 = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Aarav Patel",
            dobOrAge = "25 yrs",
            primaryContact = "9876501111",
            identificationMark1 = "Mole 1",
            identificationMark2 = "Scar 2",
            gender = "Male",
            address = null,
            alternateContact = null,
            relativeName = "Maheshbhai Patel",
            relationshipType = PatientRelationshipType.FATHER,
        )
        val p2 = repo.savePatient(
            patientId = null,
            title = "Mrs.",
            fullName = "Meera Iyer",
            dobOrAge = "32 yrs",
            primaryContact = "9876502222",
            identificationMark1 = "Mole 3",
            identificationMark2 = "Scar 4",
            gender = "Female",
            address = null,
            alternateContact = null,
            relativeName = "Sundar Iyer",
            relationshipType = PatientRelationshipType.HUSBAND,
        )
        repo.archivePatient(p2)

        assertEquals(listOf(p1), repo.observePatients("m", PatientFilter.ACTIVE).first().map { it.id })
        assertEquals(listOf(p1), repo.observePatients("maheshbhai", PatientFilter.ACTIVE).first().map { it.id })
        assertEquals(listOf(p2), repo.observePatients("sundar", PatientFilter.ARCHIVED).first().map { it.id })
        assertEquals(listOf(p2), repo.observePatients("sundar", PatientFilter.ALL).first().map { it.id })
    }

    @Test
    fun `migration 7 to 8 preserves legacy patient address, IDs, and certificate foreign keys`() {
        val dbName = "certq_migration_7_8_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `institutes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `streetAddressLine1` TEXT NOT NULL, `streetAddressLine2` TEXT, `city` TEXT NOT NULL, `stateOrProvince` TEXT NOT NULL, `postalCode` TEXT NOT NULL, `country` TEXT NOT NULL, `contactNumber` TEXT NOT NULL, `hfrId` TEXT, `ceaNumber` TEXT, `email` TEXT, `website` TEXT, `logoPath` TEXT, `customHeaderPath` TEXT, `letterheadId` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `departments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `normalizedName` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId` ON `departments` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId_normalizedName` ON `departments` (`instituteId`, `normalizedName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `doctors` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fullName` TEXT NOT NULL, `qualification` TEXT NOT NULL, `specialization` TEXT, `medicalCouncilId` TEXT, `medicalCouncil` TEXT NOT NULL, `registrationNumber` TEXT NOT NULL, `registrationDate` TEXT, `hprId` TEXT, `contactNumber` TEXT, `email` TEXT, `photoPath` TEXT, `signatureMode` TEXT NOT NULL, `signatureAssetPath` TEXT, `isActive` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `doctor_institute_associations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `doctorId` INTEGER NOT NULL, `instituteId` INTEGER NOT NULL, `departmentId` INTEGER, `isPrimary` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_doctorId` ON `doctor_institute_associations` (`doctorId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_instituteId` ON `doctor_institute_associations` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_doctor_institute_associations_departmentId` ON `doctor_institute_associations` (`departmentId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_doctor_institute_associations_doctorId_instituteId` ON `doctor_institute_associations` (`doctorId`, `instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `patients` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `fullName` TEXT NOT NULL, `dobOrAge` TEXT NOT NULL, `primaryContact` TEXT NOT NULL, `identificationMark1` TEXT NOT NULL, `identificationMark2` TEXT NOT NULL, `gender` TEXT, `address` TEXT, `alternateContact` TEXT, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateType` TEXT NOT NULL, `instituteId` INTEGER, `title` TEXT NOT NULL, `bodyWording` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_instituteId` ON `certificate_templates` (`instituteId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificate_templates_certificateType` ON `certificate_templates` (`certificateType`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificate_numbering_configs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `instituteId` INTEGER NOT NULL, `prefix` TEXT NOT NULL, `nextSequence` INTEGER NOT NULL, `includeYear` INTEGER NOT NULL, `resetAnnually` INTEGER NOT NULL, `lastIssuedYear` INTEGER, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificate_numbering_configs_instituteId` ON `certificate_numbering_configs` (`instituteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `certificates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `certificateNumber` TEXT, `certificateType` TEXT NOT NULL, `status` TEXT NOT NULL, `instituteId` INTEGER NOT NULL, `departmentId` INTEGER, `doctorId` INTEGER NOT NULL, `patientId` INTEGER NOT NULL, `parentCertificateId` INTEGER, `replacedByCertificateId` INTEGER, `payloadJson` TEXT NOT NULL, `doctorSnapshotJson` TEXT, `instituteSnapshotJson` TEXT, `departmentSnapshotJson` TEXT, `patientSnapshotJson` TEXT, `configSnapshotJson` TEXT, `templateId` TEXT, `templateVersion` INTEGER, `includeDiagnosis` INTEGER NOT NULL, `doctorReviewConfirmed` INTEGER NOT NULL, `wordingText` TEXT, `paperSize` TEXT, `pdfPath` TEXT, `issuedAt` INTEGER, `voidReason` TEXT, `voidedAt` INTEGER, `replacementReason` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`patientId`) REFERENCES `patients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`parentCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`replacedByCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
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

                        db.execSQL("INSERT INTO institutes (`id`, `name`, `address`, `streetAddressLine1`, `streetAddressLine2`, `city`, `stateOrProvince`, `postalCode`, `country`, `contactNumber`, `hfrId`, `ceaNumber`, `email`, `website`, `logoPath`, `customHeaderPath`, `letterheadId`, `isActive`, `isArchived`, `createdAt`, `updatedAt`) VALUES (1, 'Clinic V7', 'Road 7', 'Road 7', NULL, '', '', '', '', '9000000000', NULL, NULL, NULL, NULL, NULL, NULL, 1, 1, 0, 1000, 1000)")
                        db.execSQL("INSERT INTO doctors (`id`, `fullName`, `qualification`, `specialization`, `medicalCouncilId`, `medicalCouncil`, `registrationNumber`, `registrationDate`, `hprId`, `contactNumber`, `email`, `photoPath`, `signatureMode`, `signatureAssetPath`, `isActive`, `isArchived`, `createdAt`, `updatedAt`) VALUES (1, 'Dr. Rao', 'MBBS', NULL, NULL, 'TNMC', 'REG-1', NULL, NULL, NULL, NULL, NULL, 'MANUAL', NULL, 1, 0, 1000, 1000)")
                        db.execSQL("INSERT INTO patients (`id`, `title`, `fullName`, `dobOrAge`, `primaryContact`, `identificationMark1`, `identificationMark2`, `gender`, `address`, `alternateContact`, `isArchived`, `createdAt`, `updatedAt`) VALUES (10, 'Mr.', 'Legacy Patient', '45 yrs', '9876543210', 'Mole', 'Scar', 'Male', 'Old House, Anna Nagar, Chennai', NULL, 0, 1000, 1000)")
                        db.execSQL("INSERT INTO certificates (`id`, `certificateNumber`, `certificateType`, `status`, `instituteId`, `departmentId`, `doctorId`, `patientId`, `parentCertificateId`, `replacedByCertificateId`, `payloadJson`, `doctorSnapshotJson`, `instituteSnapshotJson`, `departmentSnapshotJson`, `patientSnapshotJson`, `configSnapshotJson`, `templateId`, `templateVersion`, `includeDiagnosis`, `doctorReviewConfirmed`, `wordingText`, `paperSize`, `pdfPath`, `issuedAt`, `voidReason`, `voidedAt`, `replacementReason`, `createdAt`, `updatedAt`) VALUES (99, 'CERTQ-2026-00001', 'medical_leave', 'ISSUED', 1, NULL, 1, 10, NULL, NULL, '{}', '{}', '{}', NULL, '{}', '{}', 'medical_leave', 1, 0, 1, 'Wording', 'A4', NULL, 2000, NULL, NULL, NULL, 1000, 2000)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, CertQDatabase::class.java, dbName)
            .addMigrations(CertQMigrations.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val patient = migratedDb.patientDao().getById(10L)!!
            assertEquals("Legacy Patient", patient.fullName)
            assertEquals("Old House, Anna Nagar, Chennai", patient.address)
            assertNull(patient.relativeName)
            assertNull(patient.street1)
            assertTrue(PatientAddressCodec.fromEntity(patient).isEmpty)
            assertEquals(1, migratedDb.patientDao().countLinkedCertificates(10L))
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `certificate detail state handles missing certificate and loaded issued snapshot cleanly`() = runBlocking {
        val instId = db.instituteDao().upsert(
            InstituteEntity(name = "Care Clinic", address = "Pune", contactNumber = "9000000000"),
        )
        val docId = db.doctorDao().upsert(
            DoctorEntity(
                fullName = "Dr. Kulkarni",
                qualification = "MBBS",
                medicalCouncil = "Maharashtra Medical Council",
                registrationNumber = "MMC-55555",
            ),
        )
        val patId = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Vikram Rao",
            dobOrAge = "35 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on cheek",
            identificationMark2 = "Scar on arm",
            gender = "Male",
            address = "Pune",
            alternateContact = null,
        )
        val certId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-2026-00077",
                certificateType = "medical_leave",
                status = "ISSUED",
                instituteId = instId,
                doctorId = docId,
                patientId = patId,
                payloadJson = "{}",
                doctorSnapshotJson = """{"id":$docId,"fullName":"Dr. Kulkarni","qualification":"MBBS","medicalCouncil":"Maharashtra Medical Council","registrationNumber":"MMC-55555","signatureMode":"MANUAL"}""",
                instituteSnapshotJson = """{"id":$instId,"name":"Care Clinic","address":"Pune","contactNumber":"9000000000","letterheadType":1}""",
                patientSnapshotJson = """{"id":$patId,"title":"Mr.","fullName":"Vikram Rao","dobOrAge":"35 yrs","primaryContact":"9876543210","identificationMark1":"Mole on cheek","identificationMark2":"Scar on arm"}""",
                configSnapshotJson = """{"allocatedNumber":"CERTQ-2026-00077","prefix":"CERTQ","includeYear":true,"resetAnnually":true,"paperSize":"A4"}""",
                wordingText = "This is to certify that Mr. Vikram Rao...",
                paperSize = "A4",
                issuedAt = 1_700_000_000_000L,
            ),
        )

        val issuanceRepo = CertificateIssuanceRepository(
            context = context,
            db = db,
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
            pdfGenerator = CertificatePdfGenerator(),
        )
        val historyVm = CertificateHistoryViewModel(issuanceRepo)

        val missingState = historyVm.observeDetailState(99999L).first { it !is CertificateDetailUiState.Loading }
        assertTrue(missingState is CertificateDetailUiState.NotFound)

        val loadedState = historyVm.observeDetailState(certId).first { it !is CertificateDetailUiState.Loading }
        assertTrue(loadedState is CertificateDetailUiState.Loaded)
        val detail = (loadedState as CertificateDetailUiState.Loaded).detail
        assertEquals("CERTQ-2026-00077", detail.entity.certificateNumber)
        assertEquals("Vikram Rao", detail.patient.fullName)
        assertEquals("Dr. Kulkarni", detail.doctor.fullName)
        assertEquals("Care Clinic", detail.institute.name)
        assertEquals("This is to certify that Mr. Vikram Rao...", detail.wordingText)
    }

    @Test
    fun `partial structured address does not overwrite legacy address until Street 1 is provided`() = runBlocking {
        val legacyId = repo.savePatient(
            patientId = null,
            title = "Mr.",
            fullName = "Legacy Resident",
            dobOrAge = "50 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on hand",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = "Old House, Anna Nagar, Chennai",
            alternateContact = null,
        )

        // Partial structured update (only city, missing Street 1) must preserve legacy address
        repo.savePatient(
            patientId = legacyId,
            title = "Mr.",
            fullName = "Legacy Resident",
            dobOrAge = "50 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on hand",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = null,
            alternateContact = null,
            street1 = "",
            city = "Chennai",
        )
        val afterPartial = repo.getPatient(legacyId)!!
        assertEquals("Old House, Anna Nagar, Chennai", afterPartial.address)
        assertNull(afterPartial.city)
        assertTrue(PatientAddressCodec.fromEntity(afterPartial).isEmpty)

        // Valid structured replacement (with Street 1) updates structured fields and canonical address
        repo.savePatient(
            patientId = legacyId,
            title = "Mr.",
            fullName = "Legacy Resident",
            dobOrAge = "50 yrs",
            primaryContact = "9876543210",
            identificationMark1 = "Mole on hand",
            identificationMark2 = "Scar on knee",
            gender = "Male",
            address = null,
            alternateContact = null,
            street1 = "15 Anna Nagar Main Rd",
            city = "Chennai",
            state = "Tamil Nadu",
            pinCode = "600040",
            country = "India",
        )
        val afterStructured = repo.getPatient(legacyId)!!
        assertEquals("15 Anna Nagar Main Rd", afterStructured.street1)
        assertEquals("Chennai", afterStructured.city)
        assertEquals("600040", afterStructured.pinCode)
        assertTrue(afterStructured.address.orEmpty().contains("15 Anna Nagar Main Rd"))
        assertTrue(afterStructured.address.orEmpty().contains("Chennai, Tamil Nadu - 600040"))
    }
}
