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
                phraseRegex("ABU DHABI"),
                phraseRegex("ABUDHABI"),
                tokenRegex("AD"),
                Regex("""(?<![A-Z0-9])A.?D.?(?![A-Z0-9])"""),
                Regex("""أبو\sظبي""")
            )
        ),
        RegionDefinition(
            canonicalName = "Dubai",
            patterns = listOf(
                tokenRegex("DUBAI"),
                tokenRegex("DXB"),
                Regex("دبي")
            )
        ),
        RegionDefinition(
            canonicalName = "Sharjah",
            patterns = listOf(
                tokenRegex("SHARJAH"),
                tokenRegex("SHJ"),
                Regex("الشارقة")
            )
        ),
        RegionDefinition(
            canonicalName = "Ajman",
            patterns = listOf(
                tokenRegex("AJMAN"),
                tokenRegex("AJ"),
                Regex("عجمان")
            )
        ),
        RegionDefinition(
            canonicalName = "Ras Al Khaimah",
            patterns = listOf(
                phraseRegex("RAS AL KHAIMAH"),
                tokenRegex("RAK"),
                Regex("""رأس\sالخيمة""")
            )
        ),
        RegionDefinition(
            canonicalName = "Fujairah",
            patterns = listOf(
                tokenRegex("FUJAIRAH"),
                tokenRegex("FUJ"),
                Regex("الفجيرة")
            )
        ),
        RegionDefinition(
            canonicalName = "Umm Al Quwain",
            patterns = listOf(
                phraseRegex("UMM AL QUWAIN"),
                tokenRegex("UAQ"),
                Regex("""أم\sالقيوين""")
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
                pattern.matches(token)
            }
        } || token in UAE_MARKERS
    }

    private fun tokenRegex(value: String): Regex {
        return Regex("""(?<![A-Z0-9])${Regex.escape(value)}(?![A-Z0-9])""")
    }

    private fun phraseRegex(value: String): Regex {
        val pattern = value
            .split(" ")
            .joinToString("""\s""") { Regex.escape(it) }

        return Regex("""(?<![A-Z0-9])$pattern(?![A-Z0-9])""")
    }

    private val UAE_MARKERS = setOf(
        "UAE",
        "UAЕ"
    )
}
