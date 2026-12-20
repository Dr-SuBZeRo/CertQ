package com.certq.core.domain.model

/**
 * Curated offline convenience suggestions for practitioner qualifications and specialties.
 * These lists are not exhaustive official accreditation directories; users may freely
 * enter any custom qualification, specialty, or subspecialty.
 */
object DoctorCredentialCatalog {
    val commonQualifications: List<String> = listOf(
        "MBBS",
        "MD",
        "MS",
        "DNB",
        "DM",
        "MCh",
        "Diploma",
        "Other",
    )

    val commonSpecialties: List<String> = listOf(
        "General Medicine",
        "General Surgery",
        "Pediatrics",
        "Cardiology",
        "Dermatology",
        "Orthopedics",
        "Neurology",
        "Psychiatry",
        "Radiology",
        "Ophthalmology",
        "Obstetrics and Gynecology",
        "Anesthesiology",
        "Emergency Medicine",
        "Pathology",
        "Pulmonology",
        "Nephrology",
        "Gastroenterology",
        "Urology",
        "Oncology",
        "ENT",
    )

    val commonDepartments: List<String> = commonSpecialties
}
