package com.enoc.sdk.scanner.core.model

import android.graphics.Bitmap

/**
 * Result of a successful decode.
 *
 * @param text decoded barcode value (digits for EAN/UPC, ASCII payload for Code128)
 * @param format the symbology that matched
 * @param rowY the pixel row (in analyzer coordinates) the scan succeeded on, useful for debugging/overlay
 * @param bitmap optional cropped bitmap of the detected barcode/plate
 */
data class BarcodeResult(
    val text: String,
    val format: BarcodeFormat,
    val rowY: Int = -1,
    val bitmap: Bitmap? = null
)
