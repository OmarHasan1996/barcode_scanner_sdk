package com.enoc.sdk.scanner.core.decoder.plate

data class PlateCandidate(
    val plateNumber: String,
    val plateCode: String? = null,
    val regionOrState: String? = null,
    val plateType: String = DEFAULT_PLATE_TYPE,
    val confidence: Float = 0f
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
            plateType
        ).joinToString("|")

    companion object {
        const val DEFAULT_PLATE_TYPE = "Private"
        const val HIGH_CONFIDENCE_THRESHOLD = 0.75f
    }
}
