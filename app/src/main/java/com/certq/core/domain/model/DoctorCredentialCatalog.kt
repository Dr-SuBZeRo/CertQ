package com.certq.core.domain.model

/**
 * Formats stored practitioner names for UI and PDF presentation with a consistent
 * "Dr." prefix without ever altering the stored database name.
 */
object DoctorNameFormatter {
    private val LEADING_DR_REGEX = Regex("^dr\\.?\\s*", RegexOption.IGNORE_CASE)

    fun formatDisplayName(rawName: String?): String {
        val trimmed = rawName?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val withoutPrefix = trimmed.replace(LEADING_DR_REGEX, "").trim()
        return if (withoutPrefix.isEmpty()) "Dr." else "Dr. $withoutPrefix"
    }
}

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
