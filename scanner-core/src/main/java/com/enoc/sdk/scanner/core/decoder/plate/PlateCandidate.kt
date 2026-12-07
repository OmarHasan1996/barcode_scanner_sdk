package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Bitmap

data class PlateCandidate(
    val plateNumber: String,
    val plateCode: String? = null,
    val regionOrState: String? = null,
    val plateCategory: String? = null,
    val plateType: PlateType = PlateType.UNKNOWN,
    val detectedColor: PlateColor = PlateColor.UNKNOWN,
    val confidence: Float = 0f,
    val typeConfidence: Float = 0f,
    val typeEvidence: Set<TypeEvidence> = emptySet(),
    val plateImage: Bitmap? = null
) {
    val isHighConfidence: Boolean
        get() = confidence >= HIGH_CONFIDENCE_THRESHOLD

    val fullFormattedPlate: String
        get() = plateCode
            ?.takeIf(String::isNotBlank)
            ?.let { "$it-$plateNumber" }
            ?: plateNumber

    val encodedPayload: String
        get() = listOf(
            regionOrState.orEmpty(),
            plateCode.orEmpty(),
            plateNumber,
            plateType.name
        ).joinToString("|")

    companion object {
        const val HIGH_CONFIDENCE_THRESHOLD = 0.75f
    }
}
