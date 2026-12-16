package com.certq

import com.certq.core.domain.validation.SetupValidators
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupValidatorsTest {

    @Test
    fun `validateDoctor fails when mandatory fields are blank`() {
        val result = SetupValidators.validateDoctor(
            fullName = "  ",
            qualification = "",
            medicalCouncil = "",
            registrationNumber = "",
        )
        assertFalse(result.isValid)
        assertNotNull(result.fullNameError)
        assertNotNull(result.qualificationError)
        assertNotNull(result.medicalCouncilError)
        assertNotNull(result.registrationNumberError)
    }

    @Test
    fun `validateDoctor succeeds when all mandatory fields are provided`() {
        val result = SetupValidators.validateDoctor(
            fullName = "Dr. A. Sharma",
            qualification = "MBBS, MD",
            medicalCouncil = "Delhi Medical Council",
            registrationNumber = "DMC-12345",
        )
        assertTrue(result.isValid)
        assertNull(result.fullNameError)
        assertNull(result.qualificationError)
        assertNull(result.medicalCouncilError)
        assertNull(result.registrationNumberError)
    }

    @Test
    fun `validateInstitute rejects blank name or address and short contact numbers`() {
        val blankResult = SetupValidators.validateInstitute(
            name = "   ",
            address = "\t",
            contactNumber = "123",
        )
        assertFalse(blankResult.isValid)
        assertNotNull(blankResult.nameError)
        assertNotNull(blankResult.addressError)
        assertNotNull(blankResult.contactError)

        val formattedPhoneResult = SetupValidators.validateInstitute(
            name = "City Clinic",
            address = "MG Road, Bengaluru",
            contactNumber = "+91 98765-43210",
        )
        assertTrue(formattedPhoneResult.isValid)

        val invalidEmailWeb = SetupValidators.validateInstitute(
            name = "City Clinic",
            address = "MG Road, Bengaluru",
            contactNumber = "9876543210",
            email = "bad-email",
            website = "not a url",
        )
        assertFalse(invalidEmailWeb.isValid)
        assertNotNull(invalidEmailWeb.emailError)
        assertNotNull(invalidEmailWeb.websiteError)
    }

    @Test
    fun `canIssueCertificates requires both valid doctor and valid institute`() {
        assertFalse(
            SetupValidators.canIssueCertificates(
                doctorFullName = "Dr. A. Sharma",
                doctorQualification = "MBBS",
                doctorMedicalCouncil = "NMC",
                doctorRegistrationNumber = "12345",
                instituteName = "",
                instituteAddress = "Address",
                instituteContact = "9876543210",
            ),
        )
        assertTrue(
            SetupValidators.canIssueCertificates(
                doctorFullName = "Dr. A. Sharma",
                doctorQualification = "MBBS",
                doctorMedicalCouncil = "NMC",
                doctorRegistrationNumber = "12345",
                instituteName = "City Clinic",
                instituteAddress = "MG Road",
                instituteContact = "9876543210",
            ),
        )
    }
}
