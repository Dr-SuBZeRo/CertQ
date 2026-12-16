package com.certq.core.domain.validation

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
    val contactError: String? = null,
    val emailError: String? = null,
    val websiteError: String? = null,
) {
    val isValid: Boolean
        get() = nameError == null &&
            addressError == null &&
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

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val WEBSITE_REGEX = Regex("^(https?://)?([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}(/.*)?$")

    fun normalizeDepartmentName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").lowercase()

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
