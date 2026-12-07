package com.enoc.sdk.scanner.core.decoder.plate

data class PlateTypeResult(
    val type: PlateType,
    val confidence: Float,
    val detectedColor: PlateColor = PlateColor.UNKNOWN,
    val matchedText: String? = null,
    val evidence: Set<TypeEvidence> = emptySet()
)
