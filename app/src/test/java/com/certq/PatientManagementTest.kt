package com.certq

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.repository.PatientDeleteOutcome
import com.certq.core.data.repository.PatientFilter
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.validation.DobOrAgeMode
import com.certq.core.domain.validation.PatientDobAgeHelper
import com.certq.core.domain.validation.PatientTitle
import com.certq.core.domain.validation.PatientValidator
import com.certq.feature.patients.PatientViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
}
