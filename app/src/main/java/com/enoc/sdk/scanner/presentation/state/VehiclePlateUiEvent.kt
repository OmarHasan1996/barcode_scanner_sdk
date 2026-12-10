package com.enoc.sdk.scanner.presentation.state

import android.graphics.Bitmap

sealed class VehiclePlateUiEvent {
    object StartScanSession : VehiclePlateUiEvent()
    object StopScanSession : VehiclePlateUiEvent()
    data class PlateDetected(val text: String, val bitmap: Bitmap? = null) : VehiclePlateUiEvent()
    data class ScanError(val error: String) : VehiclePlateUiEvent()
    object ClearError : VehiclePlateUiEvent()
    object ClearHistory : VehiclePlateUiEvent()
    data class DeleteHistoryItem(val timestamp: Long) : VehiclePlateUiEvent()
}
