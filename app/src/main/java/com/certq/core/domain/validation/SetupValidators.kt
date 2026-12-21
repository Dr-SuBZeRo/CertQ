package com.certq.core.domain.validation

import com.certq.core.data.local.entity.CertificateNumberingConfigEntity

data class DoctorValidationResult(
    val fullNameError: String? = null,
    val qualificationError: String? = null,
    val medicalCouncilError: String? = null,
    val registrationNumberError: String? = null,
    val emailError: String? = null,
) {
    val isValid: Boolean
        get() = fullNameError == null &&
            qualificationError == null &&
            medicalCouncilError == null &&
            registrationNumberError == null &&
            emailError == null
}

data class InstituteValidationResult(
    val nameError: String? = null,
    val addressError: String? = null,
    val streetAddressLine1Error: String? = null,
    val cityError: String? = null,
    val stateOrProvinceError: String? = null,
    val postalCodeError: String? = null,
    val countryError: String? = null,
    val contactError: String? = null,
    val emailError: String? = null,
    val websiteError: String? = null,
) {
    val isValid: Boolean
        get() = nameError == null &&
            addressError == null &&
            streetAddressLine1Error == null &&
            cityError == null &&
            stateOrProvinceError == null &&
            postalCodeError == null &&
            countryError == null &&
            contactError == null &&
            emailError == null &&
            websiteError == null
}

data class DepartmentValidationResult(
    val nameError: String? = null,
) {
    val isValid: Boolean
        get() = nameError == null
}

data class NumberingValidationResult(
    val prefixError: String? = null,
    val sequenceError: String? = null,
    val yearError: String? = null,
    val instituteError: String? = null,
) {
    val isValid: Boolean
        get() = prefixError == null && sequenceError == null && yearError == null && instituteError == null

    val firstErrorMessage: String?
        get() = prefixError ?: sequenceError ?: yearError ?: instituteError
}

object SetupValidators {
    fun validateDoctor(
        fullName: String,
        qualification: String,
        medicalCouncil: String,
        registrationNumber: String,
        email: String = "",
    ): DoctorValidationResult {
        val cleanEmail = email.trim()
        val emailError = if (cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail)) {
            "Enter a valid email address."
        } else {
            null
        }
        return DoctorValidationResult(
            fullNameError = if (fullName.trim().isEmpty()) "Doctor full name is required." else null,
            qualificationError = if (qualification.trim().isEmpty()) "Qualification (e.g., MBBS, MD) is required." else null,
            medicalCouncilError = if (medicalCouncil.trim().isEmpty()) "Medical council name is required." else null,
            registrationNumberError = if (registrationNumber.trim().isEmpty()) "Registration number is required." else null,
            emailError = emailError,
        )
    }

    private val NUMBERING_PREFIX_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9/_-]{0,19}$")
    const val MAX_SEQUENCE_NUMBER = 999_999_999L

    fun validateNumberingInput(
        prefix: String,
        nextSequence: Long = 1L,
        lastIssuedYear: Int? = null,
        instituteId: Long? = null,
        expectedInstituteId: Long? = null,
    ): NumberingValidationResult {
        val cleanPrefix = prefix.trim()
        val prefixError = when {
            cleanPrefix.isEmpty() -> "Please enter a certificate numbering prefix."
            cleanPrefix.length > 20 -> "Prefix must be 20 characters or fewer."
            !NUMBERING_PREFIX_REGEX.matches(cleanPrefix) ->
                "Prefix may only contain letters, digits, '-', '_', or '/'."
            else -> null
        }
        val sequenceError = if (nextSequence !in 1L..MAX_SEQUENCE_NUMBER) {
            "Next sequence number must be between 1 and $MAX_SEQUENCE_NUMBER."
        } else {
            null
        }
        val yearError = if (lastIssuedYear != null && lastIssuedYear !in 2000..2100) {
            "Last issued year must be between 2000 and 2100."
        } else {
            null
        }
        val instituteError = when {
            instituteId != null && instituteId <= 0L -> "Numbering configuration must belong to a valid institute."
            expectedInstituteId != null && instituteId != null && instituteId != expectedInstituteId ->
                "Numbering configuration does not belong to the active institute."
            else -> null
        }
        return NumberingValidationResult(
            prefixError = prefixError,
            sequenceError = sequenceError,
            yearError = yearError,
            instituteError = instituteError,
        )
    }

    fun validateNumberingConfig(
        config: CertificateNumberingConfigEntity?,
        expectedInstituteId: Long,
    ): NumberingValidationResult {
        if (config == null) {
            return NumberingValidationResult(
                prefixError = "Configure certificate numbering for the institute before proceeding.",
            )
        }
        return validateNumberingInput(
            prefix = config.prefix,
            nextSequence = config.nextSequence,
            lastIssuedYear = config.lastIssuedYear,
            instituteId = config.instituteId,
            expectedInstituteId = expectedInstituteId,
        )
    }

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val WEBSITE_REGEX = Regex("^(https?://)?([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}(/.*)?$")
    private val INDIA_PIN_REGEX = Regex("^[1-9][0-9]{5}$")
    private val INTL_POSTAL_REGEX = Regex("^[A-Za-z0-9\\s-]{2,12}$")

    fun normalizeDepartmentName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").lowercase()

    fun validatePostalCode(postalCode: String, country: String): String? {
        val cleanPostal = postalCode.trim()
        val cleanCountry = country.trim()
        if (cleanPostal.isEmpty()) {
            return if (cleanCountry.equals("India", ignoreCase = true)) {
                "PIN code is required."
            } else {
                "Postal / ZIP code is required."
            }
        }
        return if (cleanCountry.equals("India", ignoreCase = true) || cleanCountry.equals("IN", ignoreCase = true)) {
            if (!INDIA_PIN_REGEX.matches(cleanPostal)) {
                "Enter a valid 6-digit Indian PIN code."
            } else {
                null
            }
        } else {
            if (!INTL_POSTAL_REGEX.matches(cleanPostal)) {
                "Enter a valid postal / ZIP code."
            } else {
                null
            }
        }
    }

    fun validateInstituteStructured(
        name: String,
        streetAddressLine1: String,
        city: String,
        stateOrProvince: String,
        postalCode: String,
        country: String,
        contactNumber: String,
        email: String = "",
        website: String = "",
    ): InstituteValidationResult {
        val cleanContact = contactNumber.trim()
        val contactError = when {
            cleanContact.isEmpty() -> "Contact number is required."
            cleanContact.count { it.isDigit() } < 6 -> "Enter a valid contact number."
            else -> null
        }
        val cleanEmail = email.trim()
        val emailError = if (cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail)) {
            "Enter a valid email address."
        } else {
            null
        }
        val cleanWebsite = website.trim()
        val websiteError = if (cleanWebsite.isNotEmpty() && !WEBSITE_REGEX.matches(cleanWebsite)) {
            "Enter a valid website URL (e.g., https://clinic.in)."
        } else {
            null
        }
        val cleanLine1 = streetAddressLine1.trim()
        val cleanCity = city.trim()
        val cleanState = stateOrProvince.trim()
        val cleanCountry = country.trim()
        return InstituteValidationResult(
            nameError = if (name.trim().isEmpty()) "Clinic / hospital name is required." else null,
            streetAddressLine1Error = if (cleanLine1.isEmpty()) "Street address line 1 is required." else null,
            cityError = if (cleanCity.isEmpty()) "City is required." else null,
            stateOrProvinceError = if (cleanState.isEmpty()) "State / province is required." else null,
            postalCodeError = validatePostalCode(postalCode, cleanCountry),
            countryError = if (cleanCountry.isEmpty()) "Country is required." else null,
            contactError = contactError,
            emailError = emailError,
            websiteError = websiteError,
        )
    }

    fun validateInstitute(
        name: String,
        address: String,
        contactNumber: String,
        email: String = "",
        website: String = "",
    ): InstituteValidationResult {
        val cleanContact = contactNumber.trim()
        val contactError = when {
            cleanContact.isEmpty() -> "Contact number is required."
            cleanContact.count { it.isDigit() } < 6 -> "Enter a valid contact number."
            else -> null
        }
        val cleanEmail = email.trim()
        val emailError = if (cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail)) {
            "Enter a valid email address."
        } else {
            null
        }
        val cleanWebsite = website.trim()
        val websiteError = if (cleanWebsite.isNotEmpty() && !WEBSITE_REGEX.matches(cleanWebsite)) {
            "Enter a valid website URL (e.g., https://clinic.in)."
        } else {
            null
        }
        return InstituteValidationResult(
            nameError = if (name.trim().isEmpty()) "Clinic / hospital name is required." else null,
            addressError = if (address.trim().isEmpty()) "Full address is required." else null,
            contactError = contactError,
            emailError = emailError,
            websiteError = websiteError,
        )
    }

    fun validateDepartment(name: String): DepartmentValidationResult =
        DepartmentValidationResult(
            nameError = if (name.trim().isEmpty()) "Department name is required." else null,
        )

    fun canIssueCertificates(
        doctorFullName: String,
        doctorQualification: String,
        doctorMedicalCouncil: String,
        doctorRegistrationNumber: String,
        instituteName: String,
        instituteAddress: String,
        instituteContact: String,
    ): Boolean {
        val docOk = validateDoctor(
            fullName = doctorFullName,
            qualification = doctorQualification,
            medicalCouncil = doctorMedicalCouncil,
            registrationNumber = doctorRegistrationNumber,
        ).isValid
        val instOk = validateInstitute(
            name = instituteName,
            address = instituteAddress,
            contactNumber = instituteContact,
        ).isValid
        return docOk && instOk
    }
}
