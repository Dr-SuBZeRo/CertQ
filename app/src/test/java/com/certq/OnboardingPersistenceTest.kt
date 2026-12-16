package com.certq

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.certq.core.data.local.CertQDatabase
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.data.repository.SetupRepositoryImpl
import com.certq.core.domain.model.OnboardingStep
import com.certq.navigation.resolveResumeSetupRoute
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingPersistenceTest {

    private lateinit var context: Context
    private lateinit var db: CertQDatabase
    private lateinit var prefs: OnboardingPreferencesDataStore
    private lateinit var repo: SetupRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CertQDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = OnboardingPreferencesDataStore(context)
        repo = SetupRepositoryImpl(
            prefsDataStore = prefs,
            doctorDao = db.doctorDao(),
            instituteDao = db.instituteDao(),
            numberingConfigDao = db.numberingConfigDao(),
            auditHistoryDao = db.auditHistoryDao(),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `partial invalid doctor draft persists in Room and blocks issuance`() = runBlocking {
        repo.saveDoctorDraft(
            fullName = "Dr. Partial",
            qualification = "",
            specialization = "",
            medicalCouncil = "",
            registrationNumber = "",
            hprId = "",
            contact = "",
            recordAudit = false,
        )
        repo.setCurrentStep(OnboardingStep.DOCTOR_PROFILE)

        val state = repo.setupState.first()
        assertNotNull(state.primaryDoctor)
        assertEquals("Dr. Partial", state.primaryDoctor?.fullName)
        assertFalse(state.isReadyToIssue)
        assertEquals(OnboardingStep.DOCTOR_PROFILE, state.prefs.currentStep)
    }

    @Test
    fun `explore before setup preserves resume step and keeps issuance blocked`() = runBlocking {
        repo.setCurrentStep(OnboardingStep.SIGNATURE_CONFIG)
        repo.exploreBeforeFinishingSetup()

        val state = repo.setupState.first()
        assertTrue(state.prefs.hasEnteredApp)
        assertFalse(state.prefs.onboardingCompleted)
        assertFalse(state.isReadyToIssue)
        assertEquals(OnboardingStep.SIGNATURE_CONFIG.route, resolveResumeSetupRoute(state))
    }
}
