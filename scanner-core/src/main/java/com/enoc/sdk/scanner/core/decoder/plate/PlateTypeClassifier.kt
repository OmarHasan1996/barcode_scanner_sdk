package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Bitmap

data class PlateTypeResult(
    val type: PlateType,
    val confidence: Float
)

interface PlateTypeClassifier {
    fun classify(
        region: String?,
        elements: List<PlateOcrElement>,
        plateImage: Bitmap? = null
    ): PlateTypeResult
}

class DefaultPlateTypeClassifier : PlateTypeClassifier {
    override fun classify(
        region: String?,
        elements: List<PlateOcrElement>,
        plateImage: Bitmap?
    ): PlateTypeResult {
        ///TODO
        // Text OCR alone cannot reliably distinguish visual plate types (e.g. Private vs Taxi vs Commercial).
        // Returns UNKNOWN with 0f type confidence until visual crop/color classifier is enabled.
        return PlateTypeResult(
            type = PlateType.UNKNOWN,
            confidence = 0f
        )
    }
}
