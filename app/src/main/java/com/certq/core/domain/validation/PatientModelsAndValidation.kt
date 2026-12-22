package com.certq.core.domain.validation

import com.certq.core.data.local.entity.PatientEntity
import com.certq.core.domain.model.AddressFormatter
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

enum class PatientTitle(val label: String) {
    MR("Mr."),
    MRS("Mrs."),
    MS("Ms."),
    MISS("Miss"),
    MASTER("Master"),
    DR("Dr."),
    PROF("Prof."),
    OTHER("Other"),
    ;

    companion object {
        fun fromStored(raw: String): Pair<PatientTitle, String> {
            val trimmed = raw.trim()
            val match = entries.firstOrNull { it != OTHER && it.label.equals(trimmed, ignoreCase = true) }
            return if (match != null) {
                match to ""
            } else if (trimmed.isNotEmpty()) {
                OTHER to trimmed
            } else {
                MR to ""
            }
        }
    }
}

enum class PatientGender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other"),
    PREFER_NOT_TO_SAY("Prefer not to say"),
}

enum class PatientRelationshipType(val label: String) {
    FATHER("Father"),
    HUSBAND("Husband"),
    GUARDIAN("Guardian"),
    OTHER("Other"),
    ;

    companion object {
        fun fromStored(raw: String?): PatientRelationshipType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true)
            }
        }
    }
}

enum class DobOrAgeMode {
    DATE_OF_BIRTH,
    AGE_AT_REGISTRATION,
}

sealed interface ParsedDobOrAge {
    data class DateOfBirth(val date: LocalDate) : ParsedDobOrAge
    data class AgeAtRegistration(val years: Int) : ParsedDobOrAge
    data class RawLegacy(val value: String) : ParsedDobOrAge
}

sealed interface PatientAgeDisplay {
    data class CurrentAge(val years: Int, val dob: LocalDate) : PatientAgeDisplay
    data class AgeAtRegistration(val years: Int) : PatientAgeDisplay
    data class LegacyRaw(val raw: String) : PatientAgeDisplay
    data object Unavailable : PatientAgeDisplay
}

object PatientAgeCalculator {
    /**
     * Calculates completed years of age using calendar-exact [Period.between].
     * Accounts for birthdays already passed, occurring today, upcoming, and
     * Feb 29 DOBs in both leap years (29 Feb -> birthday on 29 Feb) and
     * non-leap years (29 Feb -> completed year reached on 1 Mar).
     */
    fun calculateCompletedYears(dob: LocalDate, today: LocalDate = LocalDate.now()): Int? {
        if (dob.isAfter(today)) return null
        return Period.between(dob, today).years
    }

    fun resolveDisplay(rawDobOrAge: String, today: LocalDate = LocalDate.now()): PatientAgeDisplay {
        return when (val parsed = PatientDobAgeHelper.parse(rawDobOrAge)) {
            is ParsedDobOrAge.DateOfBirth -> {
                val years = calculateCompletedYears(parsed.date, today)
                if (years != null) {
                    PatientAgeDisplay.CurrentAge(years = years, dob = parsed.date)
                } else {
                    PatientAgeDisplay.LegacyRaw(rawDobOrAge.trim())
                }
            }
            is ParsedDobOrAge.AgeAtRegistration -> PatientAgeDisplay.AgeAtRegistration(parsed.years)
            is ParsedDobOrAge.RawLegacy -> PatientAgeDisplay.LegacyRaw(parsed.value)
            null -> PatientAgeDisplay.Unavailable
        }
    }
}

data class PatientAddressParts(
    val street1: String = "",
    val street2: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val country: String = "",
) {
    val isEmpty: Boolean
        get() = street1.isBlank() &&
            street2.isBlank() &&
            city.isBlank() &&
            state.isBlank() &&
            pinCode.isBlank() &&
            country.isBlank()

    /**
     * A structured replacement for a legacy single-string address requires at least
     * the primary street line ([street1]) so partial entries (e.g. only city or PIN)
     * cannot silently discard legacy address details.
     */
    val isValidStructuredReplacement: Boolean
        get() = street1.isNotBlank()
}

object PatientAddressCodec {
    fun format(street1: String, street2: String, city: String, state: String): String =
        listOf(street1, street2, city, state)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")

    fun formatCanonical(
        street1: String,
        street2: String = "",
        city: String = "",
        state: String = "",
        pinCode: String = "",
        country: String = "",
        legacyFallback: String = "",
    ): String = AddressFormatter.formatCanonical(
        streetAddressLine1 = street1,
        streetAddressLine2 = street2,
        city = city,
        stateOrProvince = state,
        postalCode = pinCode,
        country = country,
        legacyFallback = legacyFallback,
    )

    fun fromEntity(patient: PatientEntity): PatientAddressParts {
        val parts = PatientAddressParts(
            street1 = patient.street1.orEmpty(),
            street2 = patient.street2.orEmpty(),
            city = patient.city.orEmpty(),
            state = patient.state.orEmpty(),
            pinCode = patient.pinCode.orEmpty(),
            country = patient.country.orEmpty(),
        )
        return parts
    }

    fun parse(raw: String?): PatientAddressParts {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return PatientAddressParts()
        val parts = trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return when (parts.size) {
            0 -> PatientAddressParts()
            1 -> PatientAddressParts(street1 = parts[0])
            2 -> PatientAddressParts(street1 = parts[0], city = parts[1])
            3 -> PatientAddressParts(street1 = parts[0], city = parts[1], state = parts[2])
            else -> PatientAddressParts(
                street1 = parts[0],
                street2 = parts[1],
                city = parts[2],
                state = parts.drop(3).joinToString(", "),
            )
        }
    }
}

object PatientDobAgeHelper {
    private val displayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun parse(raw: String): ParsedDobOrAge? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        try {
            return ParsedDobOrAge.DateOfBirth(LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE))
        } catch (_: DateTimeParseException) {
            // Not an ISO date
        }
        val ageMatch = Regex("^(\\d{1,3})(?:\\s*(?:yrs?|years?))?$", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)
        if (ageMatch != null) {
            val years = ageMatch.groupValues[1].toIntOrNull()
            if (years != null) {
                return ParsedDobOrAge.AgeAtRegistration(years)
            }
        }
        return ParsedDobOrAge.RawLegacy(trimmed)
    }

    fun formatStorageFromDob(dobInput: String): String = dobInput.trim()

    fun formatStorageFromAge(ageInput: String): String {
        val years = ageInput.trim().toIntOrNull() ?: return ageInput.trim()
        return "$years yrs"
    }

    fun calculateAgeYears(dob: LocalDate, today: LocalDate = LocalDate.now()): Int? =
        PatientAgeCalculator.calculateCompletedYears(dob, today)

    fun formatDisplay(raw: String, today: LocalDate = LocalDate.now()): String {
        return when (val parsed = parse(raw)) {
            is ParsedDobOrAge.DateOfBirth -> {
                val age = calculateAgeYears(parsed.date, today)
                val dateText = parsed.date.format(displayDateFormatter)
                if (age != null) "DOB: $dateText ($age yrs)" else "DOB: $dateText"
            }
            is ParsedDobOrAge.AgeAtRegistration -> "Age at registration: ${parsed.years} yrs"
            is ParsedDobOrAge.RawLegacy -> raw.trim()
            null -> "Not specified"
        }
    }
}

data class PatientValidationResult(
    val titleError: String? = null,
    val fullNameError: String? = null,
    val dobOrAgeError: String? = null,
    val primaryContactError: String? = null,
    val alternateContactError: String? = null,
    val identificationMark1Error: String? = null,
    val identificationMark2Error: String? = null,
    val customRelationshipError: String? = null,
) {
    val isValid: Boolean
        get() = titleError == null &&
            fullNameError == null &&
            dobOrAgeError == null &&
            primaryContactError == null &&
            alternateContactError == null &&
            identificationMark1Error == null &&
            identificationMark2Error == null &&
            customRelationshipError == null
}

object PatientValidator {
    private val PHONE_ALLOWED_REGEX = Regex("^\\+?[0-9\\s\\-()]{7,20}$")
    private const val MAX_REASONABLE_AGE_YEARS = 130
    private const val MAX_CUSTOM_RELATIONSHIP_LENGTH = 60

    fun validate(
        selectedTitle: PatientTitle,
        customTitle: String,
        fullName: String,
        dobOrAgeMode: DobOrAgeMode,
        dobInput: String,
        ageInput: String,
        primaryContact: String,
        alternateContact: String,
        identificationMark1: String,
        identificationMark2: String,
        relativeName: String = "",
        relationshipType: PatientRelationshipType? = null,
        customRelationship: String = "",
        today: LocalDate = LocalDate.now(),
    ): PatientValidationResult {
        val resolvedTitle = if (selectedTitle == PatientTitle.OTHER) customTitle.trim() else selectedTitle.label
        val titleError = when {
            resolvedTitle.isEmpty() -> "Enter a custom title."
            resolvedTitle.equals("M/s.", ignoreCase = true) || resolvedTitle.equals("M/s", ignoreCase = true) ->
                "M/s. is reserved for organizational records, not individual patients."
            else -> null
        }

        val fullNameError = if (fullName.trim().isEmpty()) "Patient full name is required." else null

        val dobOrAgeError = when (dobOrAgeMode) {
            DobOrAgeMode.DATE_OF_BIRTH -> validateDob(dobInput, today)
            DobOrAgeMode.AGE_AT_REGISTRATION -> validateAge(ageInput)
        }

        val primaryContactError = validatePhone(primaryContact, required = true)
        val alternateContactError = validatePhone(alternateContact, required = false)

        val mark1Error = if (identificationMark1.trim().isEmpty()) {
            "Identification mark 1 is required."
        } else {
            null
        }
        val mark2Error = if (identificationMark2.trim().isEmpty()) {
            "Identification mark 2 is required."
        } else {
            null
        }

        val customRelationshipError = if (relativeName.trim().isNotEmpty() && relationshipType == PatientRelationshipType.OTHER) {
            val trimmedCustom = customRelationship.trim()
            when {
                trimmedCustom.isEmpty() -> "Enter a custom relationship."
                trimmedCustom.length > MAX_CUSTOM_RELATIONSHIP_LENGTH ->
                    "Custom relationship must be $MAX_CUSTOM_RELATIONSHIP_LENGTH characters or fewer."
                else -> null
            }
        } else {
            null
        }

        return PatientValidationResult(
            titleError = titleError,
            fullNameError = fullNameError,
            dobOrAgeError = dobOrAgeError,
            primaryContactError = primaryContactError,
            alternateContactError = alternateContactError,
            identificationMark1Error = mark1Error,
            identificationMark2Error = mark2Error,
            customRelationshipError = customRelationshipError,
        )
    }

    private fun validateDob(dobInput: String, today: LocalDate): String? {
        val trimmed = dobInput.trim()
        if (trimmed.isEmpty()) return "Date of birth is required (YYYY-MM-DD)."
        val parsed = try {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: DateTimeParseException) {
            return "Enter date of birth in YYYY-MM-DD format."
        }
        if (parsed.isAfter(today)) {
            return "Date of birth cannot be in the future."
        }
        val age = Period.between(parsed, today).years
        if (age > MAX_REASONABLE_AGE_YEARS) {
            return "Enter a valid date of birth within $MAX_REASONABLE_AGE_YEARS years."
        }
        return null
    }

    private fun validateAge(ageInput: String): String? {
        val trimmed = ageInput.trim()
        if (trimmed.isEmpty()) return "Age is required."
        val years = trimmed.toIntOrNull() ?: return "Enter age as a whole number."
        if (years < 0 || years > MAX_REASONABLE_AGE_YEARS) {
            return "Age must be between 0 and $MAX_REASONABLE_AGE_YEARS years."
        }
        return null
    }

    private fun validatePhone(raw: String, required: Boolean): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "Primary contact number is required." else null
        }
        val digitCount = trimmed.count { it.isDigit() }
        if (!PHONE_ALLOWED_REGEX.matches(trimmed) || digitCount < 7 || digitCount > 15) {
            return "Enter a valid contact number (7 to 15 digits)."
        }
        return null
    }

    fun normalizeName(name: String): String =
        name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun normalizePhoneDigits(phone: String): String =
        phone.filter { it.isDigit() }
}
