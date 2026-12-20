package com.certq.core.domain.model

enum class CertificateType(
    val id: String,
    val displayName: String,
    val shortDescription: String,
) {
    MEDICAL_LEAVE(
        id = "medical_leave",
        displayName = "Medical Leave / Sick Leave Certificate",
        shortDescription = "Recommends medical rest for a defined date range.",
    ),
    MEDICAL_FITNESS(
        id = "medical_fitness",
        displayName = "Medical Fitness Certificate",
        shortDescription = "Certifies general medical fitness after examination or recovery.",
    ),
    JOB_JOINING_FITNESS(
        id = "job_joining_fitness",
        displayName = "Medical Fitness Certificate for Job Joining",
        shortDescription = "Certifies medical fitness for employment onboarding.",
    ),
    MEDICAL_LEAVE_EXTENSION(
        id = "medical_leave_extension",
        displayName = "Medical Leave Extension Certificate",
        shortDescription = "Extends an existing Medical Leave certificate.",
    ),
    GENERAL_MEDICAL(
        id = "general_medical",
        displayName = "General Medical Certificate",
        shortDescription = "Structured general medical certification.",
    ),
    HOSPITAL_ADMISSION(
        id = "hospital_admission",
        displayName = "Hospital Admission Certificate",
        shortDescription = "Certifies inpatient admission status and dates.",
    ),
    MEDICAL_ATTENDANCE(
        id = "medical_attendance",
        displayName = "Medical Attendance Certificate",
        shortDescription = "Certifies patient consultation/attendance on specific dates.",
    ),
    TRAVEL_FITNESS(
        id = "travel_fitness",
        displayName = "Travel Fitness Certificate",
        shortDescription = "Certifies fitness to travel with optional clinical precautions.",
    ),
    SCHOOL_COLLEGE_MEDICAL(
        id = "school_college_medical",
        displayName = "School / College Medical Certificate",
        shortDescription = "Certifies medical leave or fitness for students.",
    ),
}

enum class SignatureMode(val label: String) {
    NONE("No signature configured"),
    MANUAL_PRINT_AND_SIGN("Manual Print & Sign"),
    DRAW("Draw Signature"),
    IMPORT_IMAGE("Import Signature Image"),
}

enum class OnboardingStep(val order: Int, val route: String) {
    WELCOME(1, "onboarding/welcome"),
    INSTITUTE_PROFILE(2, "onboarding/institute"),
    DOCTOR_PROFILE(3, "onboarding/doctor"),
    SIGNATURE_CONFIG(4, "onboarding/signature"),
    NUMBERING_CONFIG(5, "onboarding/numbering"),
    SECURITY_PREFERENCES(6, "onboarding/security"),
    REVIEW(7, "onboarding/review"),
    COMPLETED(8, "main"),
    ;

    companion object {
        fun fromRoute(route: String?): OnboardingStep = when (route) {
            "onboarding/association" -> DOCTOR_PROFILE
            else -> entries.firstOrNull { it.route == route } ?: WELCOME
        }
    }
}
