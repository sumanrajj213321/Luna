package com.example.util

import java.util.Locale

data class CountryOption(
    val name: String,
    val code: String,
    val flag: String
)

private fun flagForCode(code: String): String {
    val normalized = code.uppercase(Locale.ROOT)
    if (normalized.length != 2 || normalized.any { it !in 'A'..'Z' }) return ""
    return normalized.map { char ->
        String(Character.toChars(0x1F1E6 + (char.code - 'A'.code)))
    }.joinToString("")
}

val countryOptions: List<CountryOption> by lazy {
    Locale.getISOCountries()
        .mapNotNull { code ->
            val name = Locale("", code).getDisplayCountry(Locale.ENGLISH).trim()
            if (name.isBlank()) null else CountryOption(name, code, flagForCode(code))
        }
        .distinctBy { it.code }
        .sortedBy { it.name.lowercase(Locale.ROOT) }
}

fun countryOptionForName(name: String): CountryOption? {
    val value = name.trim()
    if (value.isBlank()) return null

    // Older profiles may contain a flag beside the saved country name,
    // or an ISO code appended to the country label.
    val cleaned = value.filter { it.isLetterOrDigit() || it.isWhitespace() || it == ',' || it == '(' || it == ')' || it == '-' }
        .trim()
    val candidates = buildList {
        add(value)
        add(cleaned)
        add(cleaned.substringAfterLast(',', "").trim())
        add(cleaned.substringBefore('(').trim())
        add(cleaned.substringAfterLast('-', "").trim())
        add(cleaned.substringBeforeLast(' ').trim())
    }.filter { it.isNotBlank() }.distinct()

    return candidates.firstNotNullOfOrNull { candidate ->
        countryOptions.firstOrNull {
            it.name.equals(candidate, ignoreCase = true) || it.code.equals(candidate, ignoreCase = true)
        }
    }
}

fun countryFlagEmoji(countryName: String): String =
    countryOptionForName(countryName)?.flag.orEmpty()
