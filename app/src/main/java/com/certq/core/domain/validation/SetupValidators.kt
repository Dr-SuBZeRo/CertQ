package com.certq.core.domain.validation

data class DoctorValidationResult(
    val fullNameError: String? = null,
    val qualificationError: String? = null,
    val medicalCouncilError: String? = null,
    val registrationNumberError: String? = null,
) {
    val isValid: Boolean
        get() = fullNameError == null &&
            qualificationError == null &&
            medicalCouncilError == null &&
            registrationNumberError == null
}

data class InstituteValidationResult(
    val nameError: String? = null,
    val addressError: String? = null,
    val contactError: String? = null,
) {
    val isValid: Boolean
        get() = nameError == null &&
            addressError == null &&
            contactError == null
}

object SetupValidators {
    fun validateDoctor(
        fullName: String,
        qualification: String,
        medicalCouncil: String,
        registrationNumber: String,
    ): DoctorValidationResult = DoctorValidationResult(
        fullNameError = if (fullName.trim().isEmpty()) "Doctor full name is required." else null,
        qualificationError = if (qualification.trim().isEmpty()) "Qualification (e.g., MBBS, MD) is required." else null,
        medicalCouncilError = if (medicalCouncil.trim().isEmpty()) "Medical council name is required." else null,
        registrationNumberError = if (registrationNumber.trim().isEmpty()) "Registration number is required." else null,
    )

    fun validateInstitute(
        name: String,
        address: String,
        contactNumber: String,
    ): InstituteValidationResult {
        val cleanContact = contactNumber.trim()
        val contactError = when {
            cleanContact.isEmpty() -> "Contact number is required."
            cleanContact.count { it.isDigit() } < 6 -> "Enter a valid contact number."
            else -> null
        }
        return InstituteValidationResult(
            nameError = if (name.trim().isEmpty()) "Clinic / hospital name is required." else null,
            addressError = if (address.trim().isEmpty()) "Full address is required." else null,
            contactError = contactError,
        )
    }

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
