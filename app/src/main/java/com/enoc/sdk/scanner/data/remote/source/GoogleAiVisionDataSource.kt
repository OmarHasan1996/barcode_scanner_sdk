package com.enoc.sdk.scanner.data.remote.source

import android.util.Base64
import com.enoc.sdk.scanner.data.remote.api.GoogleAiApiService
import com.enoc.sdk.scanner.data.remote.dto.GeminiContent
import com.enoc.sdk.scanner.data.remote.dto.GeminiInlineData
import com.enoc.sdk.scanner.data.remote.dto.GeminiPart
import com.enoc.sdk.scanner.data.remote.dto.GeminiPlateAnalysisDto
import com.enoc.sdk.scanner.data.remote.dto.GeminiRequest
import com.enoc.sdk.scanner.domain.model.VehiclePlateResult
import com.enoc.sdk.scanner.logging.AppLogger
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Remote Data Source for analyzing vehicle license plate images using Google AI Gemini Vision.
 */
class GoogleAiVisionDataSource(
    private val apiService: GoogleAiApiService,
    private val moshi: Moshi,
    private val logger: AppLogger
) {
    companion object {
        private const val PROMPT_TEXT =
            "Analyze this vehicle license plate image. Extract and return JSON with keys: plateNumber, plateCode, regionOrState, plateType. If any field cannot be extracted, set its value to null."
    }

    suspend fun analyzePlateImage(
        imageBytes: ByteArray,
        apiKey: String,
        model: String = "gemini-2.5-flash"
    ): Result<VehiclePlateResult> = withContext(Dispatchers.IO) {
        try {
            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = PROMPT_TEXT),
                            GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Image))
                        )
                    )
                )
            )

            logger.i("NETWORK", "Sending vehicle plate image to Google AI Vision Model ($model)...")
            val response = apiService.analyzeImageWithVisionModel(model = model, apiKey = apiKey, request = request)

            if (!response.isSuccessful) {
                val err = "Google AI API Call failed with code ${response.code()}: ${response.errorBody()?.string()}"
                logger.e("NETWORK", err)
                return@withContext Result.failure(Exception(err))
            }

            val candidateText = response.body()
                ?.candidates?.firstOrNull()
                ?.content?.parts?.firstOrNull()
                ?.text

            if (candidateText.isNullOrBlank()) {
                logger.w("NETWORK", "Google AI returned empty candidate text.")
                return@withContext Result.failure(Exception("Empty AI model response"))
            }

            logger.i("NETWORK", "Google AI Vision raw output: $candidateText")

            val jsonAdapter = moshi.adapter(GeminiPlateAnalysisDto::class.java)
            val analysisDto = jsonAdapter.fromJson(candidateText)

            val result = VehiclePlateResult(
                plateNumber = analysisDto?.plateNumber,
                plateCode = analysisDto?.plateCode,
                regionOrState = analysisDto?.regionOrState,
                plateType = analysisDto?.plateType,
                isAiVerified = true
            )

            logger.i("NETWORK", "Google AI Vision successfully parsed plate: ${result.fullFormattedPlate}")
            Result.success(result)
        } catch (e: Exception) {
            logger.e("NETWORK", "Google AI Vision request threw an exception", throwable = e)
            Result.failure(e)
        }
    }
}
