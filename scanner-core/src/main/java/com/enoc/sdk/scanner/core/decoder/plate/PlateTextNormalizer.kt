package com.enoc.sdk.scanner.core.decoder.plate

import java.util.Locale

internal object PlateTextNormalizer {

    private val nonAlphaNumericRegex = Regex("[^A-Z0-9\u0600-\u06FF]")
    private val whitespaceRegex = Regex("""\s+""")

    fun normalizeToken(value: String): String {
        return value
            .trim()
            .uppercase(Locale.ROOT)
            .replace(nonAlphaNumericRegex, "")
    }

    fun normalizeText(value: String): String {
        return value
            .trim()
            .uppercase(Locale.ROOT)
            .replace(whitespaceRegex, " ")
    }
}
