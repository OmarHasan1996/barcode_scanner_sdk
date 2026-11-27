package com.enoc.sdk.scanner.core.decoder.plate

internal object PlateRegionDetector {

    private data class RegionDefinition(
        val canonicalName: String,
        val patterns: List<Regex>
    )

    private val regionDefinitions = listOf(
        RegionDefinition(
            canonicalName = "Abu Dhabi",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])DH[EAI]*B[I1E]*(?![A-Z0-9])"""),
                Regex("""(?<![A-Z0-9])(?:ABU?|ABA|ABI|KBA|JEBA|AB|A)[\s.\-/]*DH[EAI]*B[I1E]*(?![A-Z0-9])"""),
                Regex("""(?<![A-Z0-9])A[\s.\-/]*D\.?(?![A-Z0-9])"""),
                phraseRegex("ABU DHABI"),
                phraseRegex("ABUDHABI"),
                phraseRegex("AB DHAB"),
                phraseRegex("AB DHABI"),
                phraseRegex("ABU DHAB"),
                tokenRegex("AD"),
                Regex("""أبو\s*ظبي"""),
                Regex("""ابو\s*ظبي""")
            )
        ),
        RegionDefinition(
            canonicalName = "Dubai",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])DUBA[I1L]?(?![A-Z0-9])"""),
                tokenRegex("DUBAI"),
                tokenRegex("DXB"),
                Regex("دبي")
            )
        ),
        RegionDefinition(
            canonicalName = "Sharjah",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])SHARJA?H?(?![A-Z0-9])"""),
                tokenRegex("SHARJAH"),
                tokenRegex("SHJ"),
                Regex("الشارقة")
            )
        ),
        RegionDefinition(
            canonicalName = "Ajman",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])AJMA?N(?![A-Z0-9])"""),
                tokenRegex("AJMAN"),
                tokenRegex("AJ"),
                Regex("عجمان")
            )
        ),
        RegionDefinition(
            canonicalName = "Ras Al Khaimah",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])RAS\s*AL\s*KHAIMAH(?![A-Z0-9])"""),
                phraseRegex("RAS AL KHAIMAH"),
                tokenRegex("RAK"),
                Regex("""رأس\s*الخيمة""")
            )
        ),
        RegionDefinition(
            canonicalName = "Fujairah",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])FUJAIRA?H(?![A-Z0-9])"""),
                tokenRegex("FUJAIRAH"),
                tokenRegex("FUJ"),
                Regex("الفجيرة")
            )
        ),
        RegionDefinition(
            canonicalName = "Umm Al Quwain",
            patterns = listOf(
                Regex("""(?<![A-Z0-9])UMM\s*AL\s*QUWAIN(?![A-Z0-9])"""),
                phraseRegex("UMM AL QUWAIN"),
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
        "JEBADHEABI"
    )
}
