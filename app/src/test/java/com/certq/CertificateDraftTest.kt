package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.CertificateDraftRepository
import com.certq.core.data.repository.DraftDeleteOutcome
import com.certq.core.data.repository.DraftListFilter
import com.certq.core.data.repository.PatientRepository
import com.certq.core.domain.model.CertificateDraftStatus
import com.certq.core.domain.model.CertificatePayloadCodec
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.CertificateValidator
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CertificateDraftTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var draftRepo: CertificateDraftRepository
    private lateinit var patientRepo: PatientRepository
    private lateinit var prefs: OnboardingPreferencesDataStore

    private var instId1: Long = 0L
    private var instId2: Long = 0L
    private var docId1: Long = 0L
    private var docId2: Long = 0L
    private var patientId: Long = 0L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        draftRepo = CertificateDraftRepository(
            certificateDao = db.certificateDao(),
            patientDao = db.patientDao(),
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            departmentDao = db.departmentDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
        patientRepo = PatientRepository(
            patientDao = db.patientDao(),
            certificateDao = db.certificateDao(),
            instituteDao = db.instituteDao(),
            doctorDao = db.doctorDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )

        runBlocking {
            prefs.clearAllForTesting()
            instId1 = db.instituteDao().upsert(
                InstituteEntity(name = "City Clinic", address = "MG Road", contactNumber = "9876543210"),
            )
            instId2 = db.instituteDao().upsert(
                InstituteEntity(name = "Metro Hospital", address = "Park Street", contactNumber = "9876543211"),
            )
            docId1 = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Asha Rao",
                    qualification = "MBBS, MD",
                    medicalCouncil = "Karnataka Medical Council",
                    registrationNumber = "KMC-1001",
                ),
            )
            docId2 = db.doctorDao().upsert(
                DoctorEntity(
                    fullName = "Dr. Vikram Sen",
                    qualification = "MBBS",
                    medicalCouncil = "Delhi Medical Council",
                    registrationNumber = "DMC-2002",
                ),
            )
            db.doctorDao().upsertAssociation(
                DoctorInstituteAssociationEntity(
                    doctorId = docId1,
                    instituteId = instId1,
                    isPrimary = true,
                    isActive = true,
                ),
            )
            patientId = db.patientDao().upsert(
                PatientEntity(
                    title = "Mr.",
                    fullName = "Rohan Sharma",
                    dobOrAge = "1992-05-10",
                    primaryContact = "9123456789",
                    identificationMark1 = "Mole on left cheek",
                    identificationMark2 = "Scar on right forearm",
                ),
            )
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `all nine certificate payloads serialize and deserialize losslessly`() {
        val payloads = listOf(
            MedicalLeavePayload("2026-12-10", "Acute viral fever", "2026-12-10", "2026-12-14", "Hydration"),
            MedicalFitnessPayload("2026-12-10", "Sports participation", "Normal vitals", FitnessDecision.FIT, "None"),
            JobJoiningFitnessPayload("2026-12-10", "Acme Corp", "Engineer", "Clinically fit", FitnessDecision.FIT_WITH_RESTRICTIONS, "Avoid heavy lifting"),
            MedicalLeaveExtensionPayload(12L, "CERTQ-2026-0012", "2026-12-01", "2026-12-05", "2026-12-05", "2026-12-06", "2026-12-10", "Ongoing recovery", "Review"),
            GeneralMedicalPayload("2026-12-10", "General consultation", "Stable", "Advised rest", "Follow-up"),
            HospitalAdmissionPayload("2026-12-01", "Observation", "Ward 3", "2026-12-04", "Discharged stable"),
            MedicalAttendancePayload("2026-12-10", "2026-12-11", "OPD evaluation", "Attended both days", "None"),
            TravelFitnessPayload("2026-12-10", "2026-12-15", "2026-12-18", "Air", "Fit for flight", "Avoid dehydration", "None"),
            SchoolCollegeMedicalPayload("National Public School", "Class 10", "2026-12-10", "2026-12-08", "2026-12-10", "Recovered from fever", "Fit to resume"),
        )
        assertEquals(9, payloads.size)
        payloads.forEach { original ->
            val json = CertificatePayloadCodec.serialize(original)
            val restored = CertificatePayloadCodec.deserialize(original.type, json).getOrThrow()
            assertEquals(original, restored)
        }

        // Mismatched type is rejected
        val mismatch = CertificatePayloadCodec.deserialize(
            CertificateType.MEDICAL_FITNESS,
            CertificatePayloadCodec.serialize(payloads.first()),
        )
        assertTrue(mismatch.isFailure)
    }

    @Test
    fun `validation checks associations, mandatory fields, date ranges, and extension references`() {
        val missingAssoc = CertificateValidator.validate(
            patientId = null,
            doctorId = docId1,
            instituteId = instId1,
            payload = GeneralMedicalPayload("2026-12-10", "Checkup", "Normal"),
        )
        assertFalse(missingAssoc.isValid)
        assertNotNull(missingAssoc.associationError)

        val invalidLeave = CertificateValidator.validate(
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            payload = MedicalLeavePayload("2026-12-10", "Fever", "2026-12-15", "2026-12-12"),
        )
        assertFalse(invalidLeave.isValid)
        assertNotNull(invalidLeave.errorFor("restEndDate"))

        val unselectedFitness = CertificateValidator.validate(
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            payload = MedicalFitnessPayload("2026-12-10", "Gym", "Good", FitnessDecision.UNSELECTED),
        )
        assertFalse(unselectedFitness.isValid)
        assertNotNull(unselectedFitness.errorFor("fitnessDecision"))

        val invalidAdmission = CertificateValidator.validate(
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            payload = HospitalAdmissionPayload("2026-12-10", "Surgery", "", "2026-12-08"),
        )
        assertFalse(invalidAdmission.isValid)
        assertNotNull(invalidAdmission.errorFor("dischargeDate"))

        val invalidExtension = CertificateValidator.validate(
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            payload = MedicalLeaveExtensionPayload(
                originalCertificateReference = "",
                originalLeaveStartDate = "2026-12-01",
                originalLeaveEndDate = "2026-12-05",
                extensionExaminationDate = "2026-12-05",
                extendedLeaveStartDate = "2026-12-04",
                extendedLeaveEndDate = "2026-12-03",
                extensionReason = "",
            ),
        )
        assertFalse(invalidExtension.isValid)
        assertNotNull(invalidExtension.errorFor("originalCertificateReference"))
        assertNotNull(invalidExtension.errorFor("gapOrOverlapAcknowledged"))
        assertNotNull(invalidExtension.errorFor("extendedLeaveEndDate"))
        assertNotNull(invalidExtension.errorFor("extensionReason"))
    }

    @Test
    fun `draft lifecycle creates, updates, reopens, and never consumes certificate number`() = runBlocking {
        // Unassociated doctor cannot create draft
        val badDraft = draftRepo.createDraft(
            certificateType = CertificateType.MEDICAL_LEAVE,
            patientId = patientId,
            doctorId = docId2,
            instituteId = instId1,
            departmentId = null,
        )
        assertTrue(badDraft.isFailure)

        // Valid draft creation
        val draftId = draftRepo.createDraft(
            certificateType = CertificateType.MEDICAL_LEAVE,
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            departmentId = null,
        ).getOrThrow()

        val payload = MedicalLeavePayload(
            examinationDate = "2026-12-10",
            clinicalFindings = "Acute bronchitis",
            restStartDate = "2026-12-10",
            restEndDate = "2026-12-14",
            additionalRemarks = "Rest advised",
        )
        val saveStatus = draftRepo.saveDraftContent(draftId, payload, markReadyForReview = true).getOrThrow()
        assertEquals(CertificateDraftStatus.READY_FOR_REVIEW, saveStatus)

        val reopened = draftRepo.observeDraftDetails(draftId).first()!!
        assertEquals(CertificateType.MEDICAL_LEAVE, reopened.certificateType)
        assertEquals(CertificateDraftStatus.READY_FOR_REVIEW, reopened.draftStatus)
        assertEquals(payload, reopened.payload)
        assertNull(reopened.entity.certificateNumber)
        assertNull(reopened.entity.issuedAt)
        assertTrue(reopened.validation.isValid)
        assertEquals(5L, (reopened.payload as MedicalLeavePayload).calculatedRestDays())

        val list = draftRepo.observeDrafts("Rohan", DraftListFilter.READY).first()
        assertEquals(1, list.size)
        assertEquals("City Clinic", list.first().instituteName)
    }

    @Test
    fun `active context changes and patient edits do not mutate existing draft associations or content`() = runBlocking {
        val draftId = draftRepo.createDraft(
            certificateType = CertificateType.GENERAL_MEDICAL,
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            departmentId = null,
        ).getOrThrow()

        val originalPayload = GeneralMedicalPayload("2026-12-10", "Visa medical", "Healthy")
        draftRepo.saveDraftContent(draftId, originalPayload, markReadyForReview = true).getOrThrow()

        // Switch active institute and doctor in DataStore
        prefs.setActiveInstituteId(instId2)
        prefs.setActiveDoctorId(docId2)

        // Edit patient profile
        patientRepo.savePatient(
            patientId = patientId,
            title = "Dr.",
            fullName = "Rohan K. Sharma",
            dobOrAge = "1992-05-10",
            primaryContact = "9999988888",
            identificationMark1 = "Mole on left cheek",
            identificationMark2 = "Scar on right forearm",
            gender = null,
            address = null,
            alternateContact = null,
        )

        val reopened = draftRepo.observeDraftDetails(draftId).first()!!
        assertEquals(instId1, reopened.entity.instituteId)
        assertEquals(docId1, reopened.entity.doctorId)
        assertEquals(originalPayload, reopened.payload)
    }

    @Test
    fun `safe draft deletion deletes drafts but refuses issued certificates`() = runBlocking {
        val draftId = draftRepo.createDraft(
            certificateType = CertificateType.TRAVEL_FITNESS,
            patientId = patientId,
            doctorId = docId1,
            instituteId = instId1,
            departmentId = null,
        ).getOrThrow()
        assertEquals(DraftDeleteOutcome.Deleted, draftRepo.deleteDraftSafely(draftId))
        assertNull(db.certificateDao().getById(draftId))

        val issuedId = db.certificateDao().insert(
            CertificateEntity(
                certificateNumber = "CERTQ-2026-0001",
                certificateType = CertificateType.GENERAL_MEDICAL.id,
                status = "ISSUED",
                instituteId = instId1,
                doctorId = docId1,
                patientId = patientId,
                issuedAt = 1700000000000L,
            ),
        )
        assertEquals(DraftDeleteOutcome.BlockedIssuedRecord, draftRepo.deleteDraftSafely(issuedId))
        assertNotNull(db.certificateDao().getById(issuedId))
    }
}
