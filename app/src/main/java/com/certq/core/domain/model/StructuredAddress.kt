package com.certq.core.domain.model

data class StructuredAddress(
    val streetAddressLine1: String = "",
    val streetAddressLine2: String = "",
    val city: String = "",
    val stateOrProvince: String = "",
    val postalCode: String = "",
    val country: String = DEFAULT_COUNTRY,
) {
    val hasStructuredComponents: Boolean
        get() = streetAddressLine1.isNotBlank() ||
            streetAddressLine2.isNotBlank() ||
            city.isNotBlank() ||
            stateOrProvince.isNotBlank() ||
            postalCode.isNotBlank()

    companion object {
        const val DEFAULT_COUNTRY = "India"
    }
}

object AddressFormatter {
    /**
     * Produces the single canonical formatted address string consumed by PDF generation,
     * historical snapshots, and summary displays while preserving readable line breaks.
     */
    fun formatCanonical(
        streetAddressLine1: String,
        streetAddressLine2: String = "",
        city: String = "",
        stateOrProvince: String = "",
        postalCode: String = "",
        country: String = "",
        legacyFallback: String = "",
    ): String {
        val line1 = streetAddressLine1.trim()
        val line2 = streetAddressLine2.trim()
        val cleanCity = city.trim()
        val cleanState = stateOrProvince.trim()
        val cleanPostal = postalCode.trim()
        val cleanCountry = country.trim()

        val hasAnyStructured = line1.isNotEmpty() ||
            line2.isNotEmpty() ||
            cleanCity.isNotEmpty() ||
            cleanState.isNotEmpty() ||
            cleanPostal.isNotEmpty()

        if (!hasAnyStructured) {
            return legacyFallback.trim()
        }

        val localityPart = listOf(cleanCity, cleanState)
            .filter { it.isNotEmpty() }
            .joinToString(", ")
        val regionLine = when {
            localityPart.isNotEmpty() && cleanPostal.isNotEmpty() -> "$localityPart - $cleanPostal"
            localityPart.isNotEmpty() -> localityPart
            cleanPostal.isNotEmpty() -> cleanPostal
            else -> ""
        }

        return buildList {
            if (line1.isNotEmpty()) add(line1)
            if (line2.isNotEmpty()) add(line2)
            if (regionLine.isNotEmpty()) add(regionLine)
            if (cleanCountry.isNotEmpty()) add(cleanCountry)
        }.joinToString("\n")
    }
}

/**
 * Offline-first local suggestions for Indian states/UTs and common countries.
 * Zero network calls or external geocoding dependencies.
 */
object OfflineAddressCatalog {
    val countries: List<String> = listOf(
        "India",
        "United Arab Emirates",
        "Singapore",
        "United Kingdom",
        "United States",
        "Canada",
        "Australia",
        "Nepal",
        "Sri Lanka",
        "Bangladesh",
    )

    val indianStatesAndUTs: List<String> = listOf(
        "Andhra Pradesh",
        "Arunachal Pradesh",
        "Assam",
        "Bihar",
        "Chhattisgarh",
        "Delhi",
        "Goa",
        "Gujarat",
        "Haryana",
        "Himachal Pradesh",
        "Jammu and Kashmir",
        "Jharkhand",
        "Karnataka",
        "Kerala",
        "Ladakh",
        "Madhya Pradesh",
        "Maharashtra",
        "Manipur",
        "Meghalaya",
        "Mizoram",
        "Nagaland",
        "Odisha",
        "Puducherry",
        "Punjab",
        "Rajasthan",
        "Sikkim",
        "Tamil Nadu",
        "Telangana",
        "Tripura",
        "Uttar Pradesh",
        "Uttarakhand",
        "West Bengal",
    )
}
