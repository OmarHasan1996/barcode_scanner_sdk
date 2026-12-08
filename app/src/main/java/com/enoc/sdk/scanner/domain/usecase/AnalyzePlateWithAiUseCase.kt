package com.enoc.sdk.scanner.domain.usecase

import com.enoc.sdk.scanner.domain.model.VehiclePlateResult
import com.enoc.sdk.scanner.domain.repository.VehiclePlateRepository

/**
 * Use case to analyze a vehicle plate image using Google AI Vision API.
 */
class AnalyzePlateWithAiUseCase(
    private val repository: VehiclePlateRepository
) {
    suspend fun execute(imageBytes: ByteArray, apiKey: String): Result<VehiclePlateResult> {
        val result = repository.analyzePlateWithAi(imageBytes, apiKey)
        result.getOrNull()?.let { plate ->
            repository.saveScanResult(plate)
        }
        return result
    }
}
