package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Rect

data class PlateOcrElement(
    val rawText: String,
    val normalizedText: String,
    val boundingBox: Rect?,
    val blockIndex: Int,
    val lineIndex: Int,
    val elementIndex: Int
) {
    val width: Int
        get() = boundingBox?.width() ?: 0

    val height: Int
        get() = boundingBox?.height() ?: 0

    val centerX: Int?
        get() = boundingBox?.centerX()

    val centerY: Int?
        get() = boundingBox?.centerY()

    fun isInside(roi: Rect): Boolean {
        val box = boundingBox ?: return false
        return roi.contains(box.centerX(), box.centerY())
    }

    fun horizontalDistanceTo(other: PlateOcrElement): Int? {
        val firstCenter = centerX ?: return null
        val secondCenter = other.centerX ?: return null
        return kotlin.math.abs(firstCenter - secondCenter)
    }

    fun verticalDistanceTo(other: PlateOcrElement): Int? {
        val firstCenter = centerY ?: return null
        val secondCenter = other.centerY ?: return null
        return kotlin.math.abs(firstCenter - secondCenter)
    }
}
