package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Bitmap

class PlateTypeResolver(
    private val textClassifier: PlateTypeClassifier = PlateTypeClassifier(),
    private val colorAnalyzer: PlateColorAnalyzer = PlateColorAnalyzer()
) {

    fun resolve(
        rawText: String,
        region: String?,
        plateBitmap: Bitmap?
    ): PlateTypeResult {
        val textResult = textClassifier.classifyFromText(
            rawText = rawText,
            region = region
        )

        // Explicit printed type is generally the strongest signal.
        if (textResult.confidence >= 0.90f) {
            return textResult
        }

        val colorResult = plateBitmap
            ?.let(colorAnalyzer::analyze)
            ?: PlateColorObservation(
                color = PlateColor.UNKNOWN,
                confidence = 0f,
                saturation = 0f,
                brightness = 0f,
                coloredPixelRatio = 0f
            )

        return when (region) {
            "Dubai" -> resolveDubai(
                textResult = textResult,
                colorResult = colorResult
            )

            "Abu Dhabi" -> {
                // Do not infer current Abu Dhabi type using the old
                // red/blue/grey/green color classifications.
                textResult.copy(
                    detectedColor = colorResult.color
                )
            }

            else -> textResult.copy(
                detectedColor = colorResult.color
            )
        }
    }

    private fun resolveDubai(
        textResult: PlateTypeResult,
        colorResult: PlateColorObservation
    ): PlateTypeResult {
        if (textResult.type != PlateType.UNKNOWN) {
            return textResult.copy(
                detectedColor = colorResult.color
            )
        }

        /*
         * White is consistent with a standard private Dubai plate,
         * but white alone is insufficient because lighting and partial
         * plate designs can produce the same result.
         */
        if (
            colorResult.color == PlateColor.WHITE &&
            colorResult.confidence >= 0.65f
        ) {
            return PlateTypeResult(
                type = PlateType.PRIVATE,
                confidence = 0.65f,
                detectedColor = PlateColor.WHITE,
                evidence = setOf(
                    TypeEvidence.COLOR_PATTERN,
                    TypeEvidence.EMIRATE_LAYOUT
                )
            )
        }

        return PlateTypeResult(
            type = PlateType.UNKNOWN,
            confidence = 0f,
            detectedColor = colorResult.color
        )
    }
}
