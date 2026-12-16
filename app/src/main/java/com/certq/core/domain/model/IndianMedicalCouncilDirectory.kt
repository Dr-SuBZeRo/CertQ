package com.certq.core.domain.model

enum class AuthorityCategory(val label: String) {
    STATE_MEDICAL_COUNCIL("State Medical Council"),
    NATIONAL_COMMISSION("National Medical Commission (NMC)"),
    AUTONOMOUS_BOARD("NMC Autonomous Board (EMRB)"),
    NATIONAL_REGISTER("National Register (NMR — not an SMC)"),
    HISTORICAL_COUNCIL("Historical Central Authority"),
    CUSTOM("Custom / Other Authority"),
}

enum class AuthorityStatus(val label: String) {
    ACTIVE("Active"),
    HISTORICAL("Historical"),
    UNCONFIRMED("Unconfirmed / Review"),
}

data class MedicalCouncilEntry(
    val id: String,
    val officialName: String,
    val stateOrUt: String,
    val category: AuthorityCategory,
    val sourceUrl: String,
    val directoryVersion: String,
    val lastReviewedDate: String,
    val status: AuthorityStatus,
    val notes: String? = null,
)

/**
 * Bundled offline directory of recognized Indian modern-medicine registration authorities.
 * Dental and AYUSH councils are outside CertQ v1.0 scope.
 * Selecting a council does not independently verify a practitioner's registration.
 */
object IndianMedicalCouncilDirectory {
    const val DIRECTORY_VERSION = "2026.12.1"
    const val SOURCE_URL = "https://nmc.org.in/list-of-state-medical-councils"
    const val LAST_REVIEWED_DATE = "2026-12-16"
    const val CUSTOM_ID = "custom_other"

    val entries: List<MedicalCouncilEntry> = listOf(
        // National Bodies & Register (Explicitly Distinguished)
        MedicalCouncilEntry(
            id = "nmc_national",
            officialName = "National Medical Commission (NMC)",
            stateOrUt = "National (India)",
            category = AuthorityCategory.NATIONAL_COMMISSION,
            sourceUrl = "https://nmc.org.in",
            directoryVersion = DIRECTORY_VERSION,
            lastReviewedDate = LAST_REVIEWED_DATE,
            status = AuthorityStatus.ACTIVE,
            notes = "Apex statutory regulator for modern medicine in India.",
        ),
        MedicalCouncilEntry(
            id = "nmc_emrb",
            officialName = "Ethics and Medical Registration Board (EMRB)",
            stateOrUt = "National (India)",
            category = AuthorityCategory.AUTONOMOUS_BOARD,
            sourceUrl = "https://nmc.org.in",
            directoryVersion = DIRECTORY_VERSION,
            lastReviewedDate = LAST_REVIEWED_DATE,
            status = AuthorityStatus.ACTIVE,
            notes = "Autonomous board under NMC responsible for medical registration & ethics.",
        ),
        MedicalCouncilEntry(
            id = "nmc_nmr",
            officialName = "National Medical Register (NMR)",
            stateOrUt = "National (India)",
            category = AuthorityCategory.NATIONAL_REGISTER,
            sourceUrl = "https://nmc.org.in",
            directoryVersion = DIRECTORY_VERSION,
            lastReviewedDate = LAST_REVIEWED_DATE,
            status = AuthorityStatus.ACTIVE,
            notes = "Centralized national register maintained by EMRB — not a State Medical Council.",
        ),
        MedicalCouncilEntry(
            id = "mci_historical",
            officialName = "Medical Council of India (MCI) — Historical",
            stateOrUt = "National (India)",
            category = AuthorityCategory.HISTORICAL_COUNCIL,
            sourceUrl = "https://nmc.org.in",
            directoryVersion = DIRECTORY_VERSION,
            lastReviewedDate = LAST_REVIEWED_DATE,
            status = AuthorityStatus.HISTORICAL,
            notes = "Erstwhile central council replaced by NMC; retained for historical registrations.",
        ),

        // Official State Medical Councils (Source: nmc.org.in)
        smc("smc_andhra_pradesh", "Andhra Pradesh Medical Council", "Andhra Pradesh"),
        smc("smc_arunachal_pradesh", "Arunachal Pradesh Medical Council", "Arunachal Pradesh"),
        smc("smc_assam", "Assam Medical Council", "Assam"),
        smc("smc_bihar", "Bihar Medical Council", "Bihar"),
        smc("smc_chhattisgarh", "Chhattisgarh Medical Council", "Chhattisgarh"),
        smc("smc_delhi", "Delhi Medical Council", "Delhi (NCT)"),
        smc("smc_goa", "Goa Medical Council", "Goa"),
        smc("smc_gujarat", "Gujarat Medical Council", "Gujarat"),
        smc("smc_haryana", "Haryana Medical Council", "Haryana"),
        smc("smc_himachal_pradesh", "Himachal Pradesh Medical Council", "Himachal Pradesh"),
        smc("smc_jammu_kashmir", "Jammu & Kashmir Medical Council", "Jammu & Kashmir"),
        smc("smc_jharkhand", "Jharkhand Medical Council", "Jharkhand"),
        smc("smc_karnataka", "Karnataka Medical Council", "Karnataka"),
        smc(
            id = "smc_kerala_tcmc",
            name = "Travancore Cochin Medical Council, Trivandrum",
            stateOrUt = "Kerala",
            notes = "Official NMC-listed council covering Kerala.",
        ),
        smc("smc_madhya_pradesh", "Madhya Pradesh Medical Council", "Madhya Pradesh"),
        smc("smc_maharashtra", "Maharashtra Medical Council", "Maharashtra"),
        smc("smc_manipur", "Manipur Medical Council", "Manipur"),
        smc("smc_meghalaya", "Meghalaya Medical Council", "Meghalaya"),
        smc("smc_mizoram", "Mizoram Medical Council", "Mizoram"),
        smc("smc_nagaland", "Nagaland Medical Council", "Nagaland"),
        smc("smc_odisha", "Odisha Council of Medical Registration", "Odisha"),
        smc("smc_punjab", "Punjab Medical Council", "Punjab"),
        smc("smc_rajasthan", "Rajasthan Medical Council", "Rajasthan"),
        smc("smc_sikkim", "Sikkim Medical Council", "Sikkim"),
        smc("smc_tamil_nadu", "Tamil Nadu Medical Council", "Tamil Nadu"),
        smc("smc_telangana", "Telangana State Medical Council", "Telangana"),
        smc("smc_tripura", "Tripura State Medical Council", "Tripura"),
        smc("smc_uttar_pradesh", "Uttar Pradesh Medical Council", "Uttar Pradesh"),
        smc("smc_uttarakhand", "Uttarakhand Medical Council", "Uttarakhand"),
        smc("smc_west_bengal", "West Bengal Medical Council", "West Bengal"),

        // Union Territories without a separate SMC listed on nmc.org.in (flagged unconfirmed)
        MedicalCouncilEntry(
            id = "ut_unconfirmed_jurisdictions",
            officialName = "Other Union Territories (Chandigarh, Puducherry, Ladakh, A&N Islands, DNH&DD, Lakshadweep)",
            stateOrUt = "Union Territories",
            category = AuthorityCategory.STATE_MEDICAL_COUNCIL,
            sourceUrl = SOURCE_URL,
            directoryVersion = DIRECTORY_VERSION,
            lastReviewedDate = LAST_REVIEWED_DATE,
            status = AuthorityStatus.UNCONFIRMED,
            notes = "No separate SMC listed in NMC directory; use Custom/Other or applicable neighboring/central registration.",
        ),
    )

    private fun smc(
        id: String,
        name: String,
        stateOrUt: String,
        notes: String? = null,
    ) = MedicalCouncilEntry(
        id = id,
        officialName = name,
        stateOrUt = stateOrUt,
        category = AuthorityCategory.STATE_MEDICAL_COUNCIL,
        sourceUrl = SOURCE_URL,
        directoryVersion = DIRECTORY_VERSION,
        lastReviewedDate = LAST_REVIEWED_DATE,
        status = AuthorityStatus.ACTIVE,
        notes = notes,
    )

    fun findById(id: String?): MedicalCouncilEntry? =
        if (id.isNullOrBlank()) null else entries.firstOrNull { it.id == id }

    fun search(query: String): List<MedicalCouncilEntry> {
        val clean = query.trim()
        if (clean.isEmpty()) return entries
        return entries.filter { entry ->
            entry.officialName.contains(clean, ignoreCase = true) ||
                entry.stateOrUt.contains(clean, ignoreCase = true) ||
                entry.category.label.contains(clean, ignoreCase = true)
        }
    }

    fun groupedByStateOrUt(query: String = ""): Map<String, List<MedicalCouncilEntry>> =
        search(query).groupBy { it.stateOrUt }
}
