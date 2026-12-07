package com.enoc.sdk.scanner.core.decoder.plate

class PlateTypeClassifier {

    fun classifyFromText(
        rawText: String,
        region: String?
    ): PlateTypeResult {
        val normalized = normalizeForTypeDetection(rawText)

        TYPE_TEXT_RULES.firstOrNull { rule ->
            rule.patterns.any { pattern ->
                pattern.containsMatchIn(normalized)
            }
        }?.let { match ->
            return PlateTypeResult(
                type = match.type,
                confidence = match.confidence,
                matchedText = match.label,
                evidence = setOf(TypeEvidence.OCR_EXPLICIT_TEXT)
            )
        }

        return PlateTypeResult(
            type = PlateType.UNKNOWN,
            confidence = 0f
        )
    }

    private fun normalizeForTypeDetection(text: String): String {
        return text
            .uppercase()
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private data class TextRule(
        val type: PlateType,
        val label: String,
        val confidence: Float,
        val patterns: List<Regex>
    )

    companion object {

        private fun token(value: String): Regex {
            return Regex(
                """(?<![\p{L}\p{N}])${Regex.escape(value)}(?![\p{L}\p{N}])"""
            )
        }

        private val TYPE_TEXT_RULES = listOf(
            TextRule(
                type = PlateType.CLASSIC,
                label = "CLASSIC",
                confidence = 0.98f,
                patterns = listOf(
                    token("CLASSIC"),
                    token("كلاسيكية"),
                    token("كلاسيكي")
                )
            ),
            TextRule(
                type = PlateType.EXPORT,
                label = "EXPORT",
                confidence = 0.98f,
                patterns = listOf(
                    token("EXPORT"),
                    token("تصدير")
                )
            ),
            TextRule(
                type = PlateType.TRANSIT,
                label = "TRANSIT",
                confidence = 0.96f,
                patterns = listOf(
                    token("TRANSIT"),
                    token("عبور")
                )
            ),
            TextRule(
                type = PlateType.TEMPORARY,
                label = "TEMPORARY",
                confidence = 0.96f,
                patterns = listOf(
                    token("TEMPORARY"),
                    token("TEMP"),
                    token("مؤقت"),
                    token("مؤقتة")
                )
            ),
            TextRule(
                type = PlateType.TAXI,
                label = "TAXI",
                confidence = 0.97f,
                patterns = listOf(
                    token("TAXI"),
                    token("أجرة"),
                    token("تاكسي")
                )
            ),
            TextRule(
                type = PlateType.POLICE,
                label = "POLICE",
                confidence = 0.98f,
                patterns = listOf(
                    token("POLICE"),
                    token("شرطة")
                )
            ),
            TextRule(
                type = PlateType.GOVERNMENT,
                label = "GOVERNMENT",
                confidence = 0.97f,
                patterns = listOf(
                    token("GOVERNMENT"),
                    token("GOVT"),
                    token("حكومي"),
                    token("حكومية")
                )
            ),
            TextRule(
                type = PlateType.DIPLOMATIC,
                label = "DIPLOMATIC",
                confidence = 0.98f,
                patterns = listOf(
                    token("DIPLOMATIC"),
                    token("DIPLOMAT"),
                    token("دبلوماسي"),
                    token("دبلوماسية")
                )
            ),
            TextRule(
                type = PlateType.INTERNATIONAL_ORGANIZATION,
                label = "INTERNATIONAL ORGANIZATION",
                confidence = 0.98f,
                patterns = listOf(
                    Regex(
                        """(?<![\p{L}\p{N}])INTERNATIONAL\s+ORGANIZATION(?![\p{L}\p{N}])"""
                    ),
                    Regex(
                        """(?<![\p{L}\p{N}])منظمة\s+دولية(?![\p{L}\p{N}])"""
                    )
                )
            ),
            TextRule(
                type = PlateType.MOTORCYCLE,
                label = "MOTORCYCLE",
                confidence = 0.95f,
                patterns = listOf(
                    token("MOTORCYCLE"),
                    token("MOTORBIKE"),
                    token("دراجة"),
                    token("دراجة نارية")
                )
            )
        )
    }
}
