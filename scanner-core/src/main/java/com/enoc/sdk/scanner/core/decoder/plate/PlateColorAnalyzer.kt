package com.enoc.sdk.scanner.core.decoder.plate

import android.graphics.Bitmap
import android.graphics.Color

data class PlateColorObservation(
    val color: PlateColor,
    val confidence: Float,
    val saturation: Float,
    val brightness: Float,
    val coloredPixelRatio: Float
)

class PlateColorAnalyzer {

    fun analyze(bitmap: Bitmap): PlateColorObservation {
        if (bitmap.width == 0 || bitmap.height == 0) {
            return unknown()
        }

        val histogram = mutableMapOf<PlateColor, Int>()
        var validPixels = 0
        var coloredPixels = 0
        var saturationTotal = 0f
        var brightnessTotal = 0f

        val hsv = FloatArray(3)

        val stepX = maxOf(1, bitmap.width / 80)
        val stepY = maxOf(1, bitmap.height / 30)

        for (y in 0 until bitmap.height step stepY) {
            for (x in 0 until bitmap.width step stepX) {
                val pixel = bitmap.getPixel(x, y)

                Color.colorToHSV(pixel, hsv)

                val hue = hsv[0]
                val saturation = hsv[1]
                val brightness = hsv[2]

                // Ignore extremely dark pixels, usually characters,
                // frames, shadows, or the vehicle body.
                if (brightness < 0.18f) continue

                validPixels++
                saturationTotal += saturation
                brightnessTotal += brightness

                val color = classifyPixel(
                    hue = hue,
                    saturation = saturation,
                    brightness = brightness
                )

                if (color != PlateColor.UNKNOWN) {
                    histogram[color] = histogram.getOrDefault(color, 0) + 1
                }

                if (
                    color != PlateColor.WHITE &&
                    color != PlateColor.GREY &&
                    color != PlateColor.BLACK &&
                    color != PlateColor.UNKNOWN
                ) {
                    coloredPixels++
                }
            }
        }

        if (validPixels == 0) {
            return unknown()
        }

        val dominant = histogram.maxByOrNull { it.value }
            ?: return unknown()

        val dominantRatio =
            dominant.value.toFloat() / validPixels.toFloat()

        return PlateColorObservation(
            color = dominant.key,
            confidence = dominantRatio.coerceIn(0f, 1f),
            saturation = saturationTotal / validPixels,
            brightness = brightnessTotal / validPixels,
            coloredPixelRatio = coloredPixels.toFloat() / validPixels
        )
    }

    private fun classifyPixel(
        hue: Float,
        saturation: Float,
        brightness: Float
    ): PlateColor {
        return when {
            brightness >= 0.78f && saturation <= 0.18f ->
                PlateColor.WHITE

            brightness <= 0.20f ->
                PlateColor.BLACK

            saturation <= 0.15f ->
                PlateColor.GREY

            hue < 15f || hue >= 345f ->
                PlateColor.RED

            hue in 15f..<45f ->
                if (brightness >= 0.75f) {
                    PlateColor.YELLOW
                } else {
                    PlateColor.ORANGE
                }

            hue in 45f..<70f ->
                PlateColor.YELLOW

            hue in 70f..<165f ->
                PlateColor.GREEN

            hue in 165f..<260f ->
                PlateColor.BLUE

            hue in 260f..<345f ->
                PlateColor.BROWN

            else ->
                PlateColor.UNKNOWN
        }
    }

    private fun unknown() = PlateColorObservation(
        color = PlateColor.UNKNOWN,
        confidence = 0f,
        saturation = 0f,
        brightness = 0f,
        coloredPixelRatio = 0f
    )
}
