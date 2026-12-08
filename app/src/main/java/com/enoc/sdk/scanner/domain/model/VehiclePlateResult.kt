package com.enoc.sdk.scanner.domain.model

import android.graphics.Bitmap

/**
 * Domain Model representing analyzed Vehicle License Plate details.
 */
data class VehiclePlateResult(
    val plateNumber: String? = null,
    val plateCode: String? = null,
    val regionOrState: String? = null,
    val plateType: String? = null,
    val isAiVerified: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val plateImage: Bitmap? = null
) {
    val fullFormattedPlate: String
        get() = when {
            !plateCode.isNullOrBlank() && !plateNumber.isNullOrBlank() -> "$plateCode-$plateNumber"
            !plateNumber.isNullOrBlank() -> plateNumber
            else -> "N/A"
        }

    companion object {
        fun fromScannedText(text: String, bitmap: Bitmap? = null): VehiclePlateResult {
            val trimmed = text.trim()
            val pipeParts = trimmed.split("|")
            if (pipeParts.size >= 4) {
                val region = pipeParts[0].ifBlank { "Unknown" }
                val code = pipeParts[1].ifBlank { null }
                val number = pipeParts[2].ifBlank { null }
                val type = pipeParts[3].ifBlank { "UNKNOWN" }
                return VehiclePlateResult(
                    plateNumber = number,
                    plateCode = code,
                    regionOrState = region,
                    plateType = type,
                    isAiVerified = false,
                    plateImage = bitmap
                )
            }
            val parts = trimmed.split("-")
            return if (parts.size == 2 && parts[0].length in 1..3 && parts[1].all { it.isDigit() }) {
                VehiclePlateResult(
                    plateCode = parts[0].uppercase(),
                    plateNumber = parts[1],
                    regionOrState = "Unknown",
                    plateType = "UNKNOWN",
                    isAiVerified = false,
                    plateImage = bitmap
                )
            } else {
                VehiclePlateResult(
                    plateNumber = trimmed,
                    regionOrState = "Unknown",
                    plateType = "UNKNOWN",
                    isAiVerified = false,
                    plateImage = bitmap
                )
            }
        }
    }
}
