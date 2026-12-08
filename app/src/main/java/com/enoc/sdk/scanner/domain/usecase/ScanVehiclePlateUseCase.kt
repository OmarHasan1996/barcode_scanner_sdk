package com.enoc.sdk.scanner.domain.usecase

import android.graphics.Bitmap
import com.enoc.sdk.scanner.domain.model.VehiclePlateResult
import com.enoc.sdk.scanner.domain.repository.VehiclePlateRepository

class ScanVehiclePlateUseCase(
    private val repository: VehiclePlateRepository
) {
    suspend fun execute(plateText: String, bitmap: Bitmap? = null): VehiclePlateResult {
        val result = VehiclePlateResult.fromScannedText(plateText, bitmap)
        repository.saveScanResult(result)
        return result
    }
}
