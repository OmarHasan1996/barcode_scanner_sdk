package com.enoc.sdk.scanner.core.decoder

import android.graphics.Bitmap
import android.graphics.Rect
import com.enoc.sdk.scanner.core.core.RowRuns
import com.enoc.sdk.scanner.core.decoder.plate.PlateCandidate
import com.enoc.sdk.scanner.core.decoder.plate.PlateDecoderConfig
import com.enoc.sdk.scanner.core.decoder.plate.PlateOcrElement
import com.enoc.sdk.scanner.core.decoder.plate.PlateOcrExtractor
import com.enoc.sdk.scanner.core.decoder.plate.PlateParser
import com.enoc.sdk.scanner.core.decoder.plate.PlateTextNormalizer
import com.enoc.sdk.scanner.core.decoder.plate.PlateTypeResolver
import com.enoc.sdk.scanner.core.model.BarcodeResult
import com.enoc.sdk.scanner.core.utils.Logger
import com.google.mlkit.vision.text.Text

class VehiclePlateDecoder(
    config: PlateDecoderConfig = PlateDecoderConfig(),
    private val plateTypeResolver: PlateTypeResolver = PlateTypeResolver()
) : Decoder {

    private val ocrExtractor = PlateOcrExtractor()
    private val parser = ParserWrapper(config)

    private class ParserWrapper(config: PlateDecoderConfig) {
        val internalParser = PlateParser(config)
    }

    override fun decode(rowRuns: RowRuns): BarcodeResult? {
        // Vehicle plates use OCR rather than 1D barcode row runs.
        return null
    }

    fun extractPlateCandidateFromVisionText(
        visionText: Text,
        roiRect: Rect? = null,
        plateBitmap: Bitmap? = null
    ): PlateCandidate? {
        if (visionText.text.isBlank()) {
            Logger.d("[PLATE_DECODER] Empty ML Kit OCR result")
            return null
        }

        val elements = ocrExtractor.extract(
            visionText = visionText,
            roiRect = roiRect
        )

        val candidate = parser.internalParser.parse(
            elements = elements,
            sourceText = visionText.text
        ) ?: return null

        val typeResult = plateTypeResolver.resolve(
            rawText = visionText.text,
            region = candidate.regionOrState,
            plateBitmap = plateBitmap
        )

        return candidate.copy(
            plateType = typeResult.type,
            detectedColor = typeResult.detectedColor,
            typeConfidence = typeResult.confidence,
            typeEvidence = typeResult.evidence,
            plateImage = plateBitmap
        )
    }

    /**
     * Parses raw text without OCR geometry.
     *
     * This method is useful for testing and backward compatibility.
     * VisionText parsing is more accurate because bounding boxes are preserved.
     */
    fun extractPlateCandidate(
        rawText: String
    ): PlateCandidate? {
        if (rawText.isBlank()) {
            Logger.d("[PLATE_DECODER] Empty raw OCR text")
            return null
        }

        val elements = rawText
            .lineSequence()
            .flatMap { line ->
                line.splitToSequence(TOKEN_SEPARATOR_REGEX)
            }
            .map(String::trim)
            .filter(String::isNotBlank)
            .mapIndexed { index, token ->
                PlateOcrElement(
                    rawText = token,
                    normalizedText =
                        PlateTextNormalizer.normalizeToken(token),
                    boundingBox = null,
                    blockIndex = 0,
                    lineIndex = 0,
                    elementIndex = index
                )
            }
            .toList()

        val candidate = parser.internalParser.parse(
            elements = elements,
            sourceText = rawText
        ) ?: return null

        val typeResult = plateTypeResolver.resolve(
            rawText = rawText,
            region = candidate.regionOrState,
            plateBitmap = null
        )

        return candidate.copy(
            plateType = typeResult.type,
            detectedColor = typeResult.detectedColor,
            typeConfidence = typeResult.confidence,
            typeEvidence = typeResult.evidence
        )
    }

    /**
     * Returns only the detected plate number.
     */
    fun extractPlateNumber(
        rawText: String
    ): String? {
        return extractPlateCandidate(rawText)?.plateNumber
    }

    /**
     * Returns the SDK payload expected by downstream consumers.
     */
    fun extractEncodedPayload(
        rawText: String
    ): String? {
        return extractPlateCandidate(rawText)?.encodedPayload
    }

    companion object {
        private val TOKEN_SEPARATOR_REGEX =
            Regex("""[\s\-/|,:;]+""")
    }
}
