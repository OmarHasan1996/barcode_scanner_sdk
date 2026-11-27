package com.enoc.sdk.scanner.core.decoder.plate

import com.enoc.sdk.scanner.core.utils.Logger
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal class PlateParser(
    private val config: PlateDecoderConfig
) {

    fun parse(
        elements: List<PlateOcrElement>,
        sourceText: String,
        regionHint: String? = null
    ): PlateCandidate? {
        if (elements.isEmpty()) {
            return null
        }

        val detectedRegion =
            PlateRegionDetector.detect(sourceText) ?:
            regionHint ?:
            config.defaultRegion

        if (config.requireRegion && detectedRegion == null) {
            Logger.d("[PLATE_PARSER] Rejected because region was not detected")
            return null
        }

        val usableElements = elements.filter(::isUsableElement)

        if (usableElements.isEmpty()) {
            return null
        }

        val codeCandidates = usableElements.mapNotNull { element ->
            PlateValidationRules.normalizePlateCode(
                token = element.normalizedText,
                allowNumericCode = config.allowNumericPlateCode
            )?.let { code ->
                CodeCandidate(
                    value = code,
                    element = element,
                    baseScore = calculateCodeBaseScore(code, element)
                )
            }
        }

        val numberCandidates = usableElements
            .filter { element ->
                PlateValidationRules.isValidPlateNumber(
                    token = element.normalizedText,
                    config = config
                )
            }
            .map { element ->
                NumberCandidate(
                    value = element.normalizedText,
                    element = element,
                    baseScore = calculateNumberBaseScore(element)
                )
            }

        if (numberCandidates.isEmpty()) {
            return null
        }

        val combinations = buildCombinations(
            codes = codeCandidates,
            numbers = numberCandidates,
            regionDetected = detectedRegion != null
        )

        Logger.d("[PLATE_PARSER_DEBUG] Combinations size: ${combinations.size}")

        val bestCombination = combinations.maxByOrNull {
            it.score
        } ?: run {
            Logger.d("[PLATE_PARSER_DEBUG] bestCombination is null")
            return null
        }

        val confidence = scoreToConfidence(bestCombination.score)
        Logger.d("[PLATE_PARSER_DEBUG] bestCombination: code=${bestCombination.code?.value}, num=${bestCombination.number.value}, score=${bestCombination.score}, confidence=$confidence, minAccepted=${config.minimumAcceptedConfidence}")

        if (confidence < config.minimumAcceptedConfidence) {
            Logger.d(
                "[PLATE_PARSER] Candidate rejected due to low confidence: " +
                    "code=${bestCombination.code?.value}, " +
                    "number=${bestCombination.number.value}, " +
                    "score=${bestCombination.score}, " +
                    "confidence=$confidence"
            )
            return null
        }

        val result = PlateCandidate(
            plateNumber = bestCombination.number.value,
            plateCode = bestCombination.code?.value,
            regionOrState = detectedRegion,
            plateType = PlateCandidate.DEFAULT_PLATE_TYPE,
            confidence = confidence
        )

        Logger.i(
            "[PLATE_DETECTED] " +
                "plate=${result.fullFormattedPlate}, " +
                "region=${result.regionOrState}, " +
                "confidence=${result.confidence}"
        )

        return result
    }

    private fun isUsableElement(element: PlateOcrElement): Boolean {
        val token = element.normalizedText

        return token.isNotBlank() &&
            !PlateValidationRules.isNoise(token) &&
            !PlateValidationRules.isDateOrTime(token) &&
            !PlateRegionDetector.isRegionMarker(token)
    }

    private fun buildCombinations(
        codes: List<CodeCandidate>,
        numbers: List<NumberCandidate>,
        regionDetected: Boolean
    ): List<Combination> {
        val results = ArrayList<Combination>()

        codes.forEach { code ->
            numbers.forEach { number ->
                if (code.element == number.element) {
                    return@forEach
                }

                var score = code.baseScore + number.baseScore

                score += calculateSpatialScore(
                    code = code.element,
                    number = number.element
                )

                if (regionDetected) {
                    score += SCORE_REGION_DETECTED
                }

                if (
                    PlateValidationRules
                        .isUnreliableSingleLetterCode(code.value)
                ) {
                    score -= SCORE_UNRELIABLE_CODE_PENALTY
                }

                results += Combination(
                    code = code,
                    number = number,
                    score = score
                )
            }
        }

        if (config.allowStandaloneNumber) {
            numbers.forEach { number ->
                var score = number.baseScore

                if (regionDetected) {
                    score += SCORE_REGION_DETECTED
                }

                score -= SCORE_MISSING_CODE_PENALTY

                results += Combination(
                    code = null,
                    number = number,
                    score = score
                )
            }
        }

        return results
    }

    private fun calculateCodeBaseScore(
        code: String,
        element: PlateOcrElement
    ): Int {
        var score = when {
            code.matches(LETTER_CODE_REGEX) -> 25
            code.matches(NUMERIC_CODE_REGEX) -> 18
            else -> 0
        }

        score += relativeSizeScore(element)

        return score
    }

    private fun calculateNumberBaseScore(
        element: PlateOcrElement
    ): Int {
        val value = element.normalizedText

        var score = when (value.length) {
            1 -> 15
            2 -> 25
            3 -> 40
            4 -> 50
            5 -> 55
            6 -> 50
            else -> 0
        }

        if (PlateValidationRules.isLikelyYear(value)) {
            score -= SCORE_YEAR_PENALTY
        }

        score += relativeSizeScore(element)

        return score
    }

    private fun calculateSpatialScore(
        code: PlateOcrElement,
        number: PlateOcrElement
    ): Int {
        val codeBox = code.boundingBox ?: return 0
        val numberBox = number.boundingBox ?: return 0

        var score = 0

        // Most plate layouts place the main number to the right of the code.
        if (numberBox.centerX() > codeBox.centerX()) {
            score += 12
        } else {
            score -= 5
        }

        val averageHeight = max(
            1,
            (codeBox.height() + numberBox.height()) / 2
        )

        val verticalDistance = abs(
            codeBox.centerY() - numberBox.centerY()
        )

        val verticalRatio = verticalDistance.toFloat() / averageHeight

        score += when {
            verticalRatio <= 0.35f -> 22
            verticalRatio <= 0.75f -> 14
            verticalRatio <= 1.25f -> 5
            else -> -15
        }

        val horizontalGap = when {
            numberBox.left >= codeBox.right ->
                numberBox.left - codeBox.right

            codeBox.left >= numberBox.right ->
                codeBox.left - numberBox.right

            else -> 0
        }

        val horizontalRatio = horizontalGap.toFloat() / averageHeight

        score += when {
            horizontalRatio <= 1.5f -> 15
            horizontalRatio <= 4f -> 8
            horizontalRatio <= 8f -> 2
            else -> -8
        }

        val heightSimilarity =
            min(codeBox.height(), numberBox.height()).toFloat() /
                max(1, max(codeBox.height(), numberBox.height()))

        score += when {
            heightSimilarity >= 0.70f -> 15
            heightSimilarity >= 0.45f -> 7
            else -> -5
        }

        return score
    }

    private fun relativeSizeScore(element: PlateOcrElement): Int {
        val height = element.height

        return when {
            height >= 80 -> 15
            height >= 50 -> 10
            height >= 30 -> 5
            height in 1..14 -> -10
            else -> 0
        }
    }

    private fun scoreToConfidence(score: Int): Float {
        return (score.toFloat() / MAX_EXPECTED_SCORE)
            .coerceIn(0f, 1f)
    }

    private data class CodeCandidate(
        val value: String,
        val element: PlateOcrElement,
        val baseScore: Int
    )

    private data class NumberCandidate(
        val value: String,
        val element: PlateOcrElement,
        val baseScore: Int
    )

    private data class Combination(
        val code: CodeCandidate?,
        val number: NumberCandidate,
        val score: Int
    )

    companion object {
        private val LETTER_CODE_REGEX = Regex("^[A-Z]{1,2}$")
        private val NUMERIC_CODE_REGEX = Regex("""^\d{1,2}$""")

        private const val SCORE_REGION_DETECTED = 10
        private const val SCORE_YEAR_PENALTY = 65
        private const val SCORE_MISSING_CODE_PENALTY = 20
        private const val SCORE_UNRELIABLE_CODE_PENALTY = 12

        private const val MAX_EXPECTED_SCORE = 110f
    }
}
