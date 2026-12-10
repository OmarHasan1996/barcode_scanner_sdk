package com.enoc.sdk.scanner.core.analysis

import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.enoc.sdk.scanner.core.decoder.VehiclePlateDecoder
import com.enoc.sdk.scanner.core.decoder.plate.PlateCandidate
import com.enoc.sdk.scanner.core.decoder.plate.PlateType
import com.enoc.sdk.scanner.core.model.BarcodeFormat
import com.enoc.sdk.scanner.core.model.BarcodeResult
import com.enoc.sdk.scanner.core.utils.ImageUtils
import com.enoc.sdk.scanner.core.utils.Logger
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Dedicated 2D Vehicle License Plate Analyzer powered by ML Kit OCR.
 * Requires 3 matching consecutive frame results before emitting a successful scan.
 */
class VehiclePlateAnalyzer(
    private val continueScan: Boolean = false,
    private val onResult: (BarcodeResult) -> Unit
) : ImageAnalysis.Analyzer {

    private val vehiclePlateDecoder = VehiclePlateDecoder()

    // On-device ML Kit Text Recognizer for fast 2D plate detection
    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val isMlKitProcessing = AtomicBoolean(false)
    private val frameCounter = AtomicLong(0)

    private var lastCandidatePlate: String? = null
    private var lastCandidateCode: String? = null
    private var lastCandidateRegion: String? = null
    private var lastCandidateType: PlateType? = null
    private var candidateMatchCount: Int = 0

    @Volatile
    private var hasScanned = false

    private fun resetLastCandidate() {
        lastCandidatePlate = null
        lastCandidateCode = null
        lastCandidateRegion = null
        lastCandidateType = null
        candidateMatchCount = 0
    }

    fun reset() {
        Logger.d("[ANALYZER RESET] VehiclePlateAnalyzer reset")
        hasScanned = false
        isMlKitProcessing.set(false)
        frameCounter.set(0)
        resetLastCandidate()
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (hasScanned) {
            imageProxy.close()
            return
        }

        val frameNum = frameCounter.incrementAndGet()

        if (isMlKitProcessing.get()) {
            Logger.d("[STEP 2 - FRAME SKIPPED] Frame #$frameNum skipped (ML Kit is busy processing previous frame)")
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        isMlKitProcessing.set(true)

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val rotatedWidth = if (rotationDegrees == 90 || rotationDegrees == 270) mediaImage.height else mediaImage.width
        val rotatedHeight = if (rotationDegrees == 90 || rotationDegrees == 270) mediaImage.width else mediaImage.height

        // Calculate Viewfinder ROI rectangle (90% width, 35% height, centered)
        val roiWidth = (rotatedWidth * 0.90).toInt()
        val roiHeight = (rotatedHeight * 0.35).toInt()
        val roiLeft = (rotatedWidth - roiWidth) / 2
        val roiTop = (rotatedHeight - roiHeight) / 2
        val roiRight = roiLeft + roiWidth
        val roiBottom = roiTop + roiHeight
        val viewfinderRect = Rect(roiLeft, roiTop, roiRight, roiBottom)

        Logger.d("[STEP 2 - FRAME CAPTURED] Frame #$frameNum captured (${mediaImage.width}x${mediaImage.height}, rotation=$rotationDegrees°, ROI: ${viewfinderRect.toShortString()})")

        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)
        Logger.d("[STEP 3 - MLKIT DISPATCH] Dispatching Frame #$frameNum to ML Kit Text Recognizer")

        textRecognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val rawText = visionText.text
                if (rawText.isBlank()) {
                    Logger.d("[STEP 4 - OCR OUTPUT] Frame #$frameNum: ML Kit detected NO text")
                } else {
                    Logger.i("[STEP 4 - OCR OUTPUT] Frame #$frameNum: ML Kit raw output: \"${rawText.replace("\n", " | ")}\"")
                }

                if (!hasScanned && rawText.isNotBlank()) {
                    val fullFrameBitmap = ImageUtils.imageProxyToBitmap(imageProxy, cropRect = null)
                    val candidate = vehiclePlateDecoder.extractPlateCandidateFromVisionText(visionText, viewfinderRect, fullFrameBitmap)
                    if (candidate != null) {
                        val verified = verifyCandidate(candidate)
                        if (verified != null) {
                            val finalBitmap = fullFrameBitmap ?: verified.plateImage
                            val finalVerified = verified.copy(plateImage = finalBitmap)
                            val payload = finalVerified.encodedPayload
                            Logger.i("[STEP 7 - RESULT DISPATCH] Frame #$frameNum SUCCESS: Vehicle plate confirmed across 3 consecutive scans: \"$payload\"")
                            if (!continueScan) {
                                hasScanned = true
                            }
                            onResult(BarcodeResult(text = payload, format = BarcodeFormat.VEHICLE_PLATE, bitmap = finalBitmap))
                        }
                    } else {
                        // Reset pending candidate if frame yields no valid plate candidate
                        resetLastCandidate()
                    }
                }
            }
            .addOnFailureListener { e ->
                Logger.e("[STEP 4 - OCR ERROR] Frame #$frameNum ML Kit failure: ${e.message}", e)
            }
            .addOnCompleteListener {
                isMlKitProcessing.set(false)
                imageProxy.close()
            }
    }

    private fun verifyCandidate(candidate: PlateCandidate): PlateCandidate? {
        val currentPlateNumber = candidate.plateNumber
        val currentCode = candidate.plateCode
        val currentRegion = candidate.regionOrState

        // Match against pending candidate across frames
        val isSamePlateNumber = currentPlateNumber == lastCandidatePlate
        val isCodeCompatible = currentCode == lastCandidateCode
            || lastCandidateCode == null
            || currentCode == null
        val isRegionCompatible = lastCandidateRegion.takeIf { it != "Unknown" }.isNullOrBlank().not() &&
                (currentRegion.takeIf { it != "Unknown" }.isNullOrBlank() || currentRegion == lastCandidateRegion)

        Logger.d("currentRegion=$currentRegion, lastCandidateRegion=$lastCandidateRegion, isRegionCompatible=$isRegionCompatible")
        if (isSamePlateNumber && isCodeCompatible && isRegionCompatible) {
            candidateMatchCount++

            // Consolidate non-null code or region from earlier or current frames
            val effectiveCandidate = candidate.copy(
                plateCode = lastCandidateCode ?: currentCode,
                regionOrState = lastCandidateRegion ?: currentRegion
            )

            Logger.d("[STEP 6 - PENDING] Candidate \"${effectiveCandidate.fullFormattedPlate}\" match ($candidateMatchCount/3) across consecutive frames")

            if (candidateMatchCount >= 3) {
                Logger.i("[STEP 6 - VERIFIED] Candidate \"${effectiveCandidate.fullFormattedPlate}\" confirmed across 3 consecutive frames")
                resetLastCandidate()
                return effectiveCandidate
            }
        } else {
            lastCandidatePlate = currentPlateNumber
            lastCandidateCode = currentCode
            lastCandidateRegion = currentRegion.takeIf { it != "Unknown" } ?: lastCandidateRegion
            lastCandidateType = candidate.plateType.takeIf { it != PlateType.UNKNOWN } ?: lastCandidateType
            candidateMatchCount = 1
            Logger.d("[STEP 6 - PENDING] New candidate \"${candidate.fullFormattedPlate}\" pending frame confirmation (1/3)")
        }

        return null
    }

    fun close() {
        try {
            textRecognizer.close()
        } catch (_: Exception) {}
    }
}
