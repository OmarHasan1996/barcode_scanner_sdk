package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Rect
import com.enoc.sdk.scanner.core.utils.Logger
import com.google.mlkit.vision.text.Text

internal class PlateOcrExtractor {

    fun extract(
        visionText: Text,
        roiRect: Rect?
    ): List<PlateOcrElement> {
        val results = ArrayList<PlateOcrElement>()

        visionText.textBlocks.forEachIndexed { blockIndex, block ->
            block.lines.forEachIndexed lineLoop@{ lineIndex, line ->
                val lineBox = line.boundingBox

                if (
                    roiRect != null &&
                    lineBox != null &&
                    !intersectsSufficiently(lineBox, roiRect)
                ) {
                    Logger.d(
                        "[PLATE_OCR] Ignored line outside ROI: \"${line.text.trim()}\""
                    )
                    return@lineLoop
                }

                line.elements.forEachIndexed { elementIndex, element ->
                    val normalized = PlateTextNormalizer.normalizeToken(
                        element.text
                    )

                    if (normalized.isBlank()) {
                        return@forEachIndexed
                    }

                    val elementBox = element.boundingBox

                    if (
                        roiRect != null &&
                        elementBox != null &&
                        !intersectsSufficiently(elementBox, roiRect)
                    ) {
                        return@forEachIndexed
                    }

                    results += PlateOcrElement(
                        rawText = element.text,
                        normalizedText = normalized,
                        boundingBox = elementBox,
                        blockIndex = blockIndex,
                        lineIndex = lineIndex,
                        elementIndex = elementIndex
                    )
                }
            }
        }

        return results
    }

    private fun intersectsSufficiently(
        detectedBox: Rect,
        roi: Rect
    ): Boolean {
        val intersection = Rect()

        if (!intersection.setIntersect(detectedBox, roi)) {
            return false
        }

        val detectedArea = detectedBox.width().toLong() *
            detectedBox.height().toLong()

        if (detectedArea <= 0L) {
            return false
        }

        val intersectionArea = intersection.width().toLong() *
            intersection.height().toLong()

        val overlapRatio = intersectionArea.toFloat() / detectedArea

        return overlapRatio >= MINIMUM_ROI_OVERLAP
    }

    companion object {
        private const val MINIMUM_ROI_OVERLAP = 0.50f
    }
}
