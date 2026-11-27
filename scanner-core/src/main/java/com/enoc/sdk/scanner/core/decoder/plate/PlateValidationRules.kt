package com.enoc.sdk.scanner.core.decoder.plate

internal object PlateValidationRules {

    private val noiseTokens = setOf(
        "PHONE",
        "TEL",
        "DATE",
        "TIME",
        "PRICE",
        "TOTAL",
        "WWW",
        "HTTP",
        "HTTPS",
        "COM",
        "SCANNER",
        "DEBUG",
        "LATITUDE",
        "LONGITUDE",
        "SPEED",
        "KMH",
        "MPH",
        "FILE",
        "EDIT",
        "VIEW",
        "TOOLS",
        "WINDOW",
        "HELP",
        "PREVIEW",
        "SEARCH",
        "CAMERAX",
        "LIFECYCLE",
        "ALAMY"
    )

    private val unreliableSingleLetterCodes = setOf(
        "I",
        "O",
        "Q",
        "L",
        "T"
    )

    private val dateRegexes = listOf(
        Regex("""^(?:19|20)\d{2}$"""),
        Regex("""^(?:19|20)\d{2}[-/.]\d{1,2}[-/.]\d{1,2}$"""),
        Regex("""^\d{1,2}[-/.]\d{1,2}[-/.]?\d{2}$""")
    )

    private val timeRegex = Regex("""^\d{1,2}:\d{2}(?::\d{2})?$""")
    private val letterCodeRegex = Regex("^[A-Z]{1,2}$")
    private val numericCodeRegex = Regex("""^\d{1,2}$""")
    private val numericCodeArtifactRegex = Regex("""^(\d{1,2})[A-Z]$""")

    fun isNoise(token: String): Boolean {
        return token in noiseTokens
    }

    fun isDateOrTime(token: String): Boolean {
        return timeRegex.matches(token) ||
            dateRegexes.any { it.matches(token) }
    }

    fun isLikelyYear(token: String): Boolean {
        val value = token.toIntOrNull() ?: return false
        return token.length == 4 && value in 1900..2099
    }

    fun normalizePlateCode(
        token: String,
        allowNumericCode: Boolean
    ): String? {
        return when {
            letterCodeRegex.matches(token) -> token

            allowNumericCode && numericCodeRegex.matches(token) -> token

            allowNumericCode &&
                numericCodeArtifactRegex.matches(token) ->
                numericCodeArtifactRegex
                    .matchEntire(token)
                    ?.groupValues
                    ?.get(1)

            else -> null
        }
    }

    fun isUnreliableSingleLetterCode(code: String): Boolean {
        return code in unreliableSingleLetterCodes
    }

    fun isValidPlateNumber(
        token: String,
        config: PlateDecoderConfig
    ): Boolean {
        if (!token.all(Char::isDigit)) return false

        return token.length in
            config.minimumPlateDigits..config.maximumPlateDigits
    }
}
