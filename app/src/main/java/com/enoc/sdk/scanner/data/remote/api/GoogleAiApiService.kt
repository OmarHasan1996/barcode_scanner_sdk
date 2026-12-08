package com.enoc.sdk.scanner.data.remote.api

import com.enoc.sdk.scanner.data.remote.dto.GeminiRequest
import com.enoc.sdk.scanner.data.remote.dto.GeminiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit REST service interface for Google AI Gemini Vision Model API calls.
 */
interface GoogleAiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun analyzeImageWithVisionModel(
        @Path("model") model: String = "gemini-2.5-flash",
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}
