package com.certq

import com.certq.core.designsystem.component.TopLevelDestination
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.OnboardingStep
import org.junit.Assert.assertEquals
import org.junit.Test

class DomainAndNavigationTest {

    @Test
    fun `exactly nine certificate types are defined`() {
        assertEquals(9, CertificateType.entries.size)
        assertEquals(9, CertificateType.entries.map { it.id }.toSet().size)
    }

    @Test
    fun `five floating island destinations are defined`() {
        assertEquals(
            listOf("Home", "Patients", "New Certificate", "History", "More"),
            TopLevelDestination.entries.map { it.label },
        )
    }

    @Test
    fun `onboarding step resolves safely from persisted route`() {
        assertEquals(OnboardingStep.INSTITUTE_PROFILE, OnboardingStep.fromRoute("onboarding/institute"))
        assertEquals(OnboardingStep.WELCOME, OnboardingStep.fromRoute(null))
        assertEquals(OnboardingStep.WELCOME, OnboardingStep.fromRoute("unknown"))
    }
}
