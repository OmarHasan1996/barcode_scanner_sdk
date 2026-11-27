package com.enoc.sdk.scanner.core.decoder.plate

data class PlateDecoderConfig(
    val defaultRegion: String? = "Dubai",
    val minimumPlateDigits: Int = 1,
    val maximumPlateDigits: Int = 6,
    val minimumAcceptedConfidence: Float = 0.30f,
    val highConfidenceThreshold: Float = 0.65f,
    val requireRegion: Boolean = false,
    val allowNumericPlateCode: Boolean = true,
    val allowStandaloneNumber: Boolean = true
)
