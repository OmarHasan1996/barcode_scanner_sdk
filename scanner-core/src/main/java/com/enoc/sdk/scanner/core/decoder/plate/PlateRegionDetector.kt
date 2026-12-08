package com.enoc.sdk.scanner.core.decoder.plate

internal object PlateRegionDetector {

    private data class RegionDefinition(
        val canonicalName: String,
        val patterns: List<Regex>
    )

    private val ocrSimilarCharacters = mapOf(
        'A' to "A4RHK",
        'B' to "B8PDR",
        'C' to "CGO0",
        'D' to "DBO0P",
        'E' to "E3F",
        'F' to "FEP",
        'G' to "G6C9",
        'H' to "HANK",
        'I' to "I1LT",
        'J' to "JI1",
        'K' to "KHXR",
        'L' to "L1IT",
        'M' to "MNW",
        'N' to "NHM",
        'O' to "O0QDCG",
        'P' to "PBFRD",
        'Q' to "QO0G",
        'R' to "RAPBK",
        'S' to "S5",
        'T' to "T7I1L",
        'U' to "UV",
        'V' to "VUWY",
        'W' to "WMVV",
        'X' to "XKY",
        'Y' to "YVX",
        'Z' to "Z2",

        '0' to "0OQDC",
        '1' to "1ILTJ",
        '2' to "2Z",
        '3' to "3E8",
        '4' to "4AH",
        '5' to "5S",
        '6' to "6G8",
        '7' to "7T1",
        '8' to "8B36",
        '9' to "9GQ"
    )

    private fun ocrRegex(
        text: String,
        allowSpaces: Boolean = true
    ): Regex {

        val pattern = buildString {

            append("(?<![A-Z0-9])")

            text.uppercase().forEach { char ->

                when {
                    char.isWhitespace() -> {
                        append(if (allowSpaces) "[\\s.\\-/]*" else "\\s+")
                    }

                    ocrSimilarCharacters.containsKey(char) -> {
                        append("[")
                        append(ocrSimilarCharacters[char])
                        append("]")
                    }

                    else -> {
                        append(Regex.escape(char.toString()))
                    }
                }
            }

            append("(?![A-Z0-9])")
        }

        return Regex(pattern, RegexOption.IGNORE_CASE)
    }
    private val regionDefinitions = listOf(
        RegionDefinition(
            canonicalName = "Abu Dhabi",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])DH[EAI]*B[I1E]*(?![A-Z0-9])"""),
                Regex("""(?<![A-Z0-9])(?:ABU?|ABA|ABI|KBA|JEBA|AB|A)[\s.\-/]*DH[EAI]*B[I1E]*(?![A-Z0-9])"""),
                Regex("""(?<![A-Z0-9])A[\s.\-/]*D\.?(?![A-Z0-9])"""),
                ocrRegex("ABU DHABI"),
                ocrRegex("ABUDHABI"),
                ocrRegex("AB DHAB"),
                ocrRegex("AB DHABI"),
                ocrRegex("ABU DHAB"),
                tokenRegex("AD"),
                Regex("""أبو\s*ظبي"""),
                Regex("""ابو\s*ظبي""")
            )
        ),
        RegionDefinition(
            canonicalName = "Dubai",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])DUBA[I1L]?(?![A-Z0-9])"""),
                ocrRegex("DUBAI"),
                tokenRegex("DXB"),
                Regex("دبي")
            )
        ),
        RegionDefinition(
            canonicalName = "Sharjah",
            patterns = listOf(
                Regex("""SHARJ[AO]H?"""),
                ocrRegex("SHARJAH"),
                ocrRegex("SHARJOH"),
                tokenRegex("SHJ"),
                Regex("الشارقة")
            )
        ),
        RegionDefinition(
            canonicalName = "Ajman",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])AJMA?N(?![A-Z0-9])"""),
                ocrRegex("AJMAN"),
                ocrRegex("AdMAN"),
                tokenRegex("AJ"),
                Regex("عجمان")
            )
        ),
        RegionDefinition(
            canonicalName = "Ras Al Khaimah",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])RAS\s*AL\s*KHAIMAH(?![A-Z0-9])"""),
                ocrRegex("RAS AL KHAIMAH"),
                tokenRegex("RAK"),
                Regex("""رأس\s*الخيمة""")
            )
        ),
        RegionDefinition(
            canonicalName = "Fujairah",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])FUJAIRA?H(?![A-Z0-9])"""),
                ocrRegex("FUJAIRAH"),
                ocrRegex("FUJAIRA"),
                ocrRegex("FUJAYRAH"),
                ocrRegex("FUJEIRAH"),
                tokenRegex("FUJ"),
                Regex("الفجيرة"),
                Regex("فجيرة")
            )
        ),
        RegionDefinition(
            canonicalName = "Umm Al Quwain",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])UMM\s*AL\s*QUWAIN(?![A-Z0-9])"""),
                ocrRegex("UMM AL QUWAIN"),
                tokenRegex("UAQ"),
                Regex("""أم\s*القيوين""")
            )
        )
    )

    fun detect(text: String): String? {
        val normalized = PlateTextNormalizer.normalizeText(text)

        return regionDefinitions.firstOrNull { definition ->
            definition.patterns.any { pattern ->
                pattern.containsMatchIn(normalized)
            }
        }?.canonicalName
    }

    fun isRegionMarker(token: String): Boolean {
        return regionDefinitions.any { definition ->
            definition.patterns.any { pattern ->
                pattern.matches(token) || pattern.containsMatchIn(token)
            }
        } || token in UAE_MARKERS || token in REGION_PARTIAL_TOKENS
    }

    private fun tokenRegex(value: String): Regex {
        return Regex("""(?<![A-Z0-9])${Regex.escape(value)}(?![A-Z0-9])""")
    }

    private fun phraseRegex(value: String): Regex {
        val pattern = value
            .split(" ")
            .joinToString("""\s+""") { Regex.escape(it) }

        return Regex("""(?<![A-Z0-9])$pattern(?![A-Z0-9])""")
    }

    private val UAE_MARKERS = setOf(
        "UAE",
        "UAЕ",
        "U.A.E",
        "U.A.E."
    )

    private val REGION_PARTIAL_TOKENS = setOf(
        "AB",
        "DHAB",
        "DHABI",
        "ABU",
        "DHEABI",
        "DHEBI",
        "KBA",
        "ABA",
        "JEBA",
        "ABADHEABI",
        "JEBADHEABI",
        "SHARJOH",
        "5SHARJOH",
        "SHARJAH",
        "SHJ",
        "AJMAN",
        "AdMAN",
        "AJ",
    )
}
