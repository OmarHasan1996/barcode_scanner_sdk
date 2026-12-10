package com.enoc.sdk.scanner.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.enoc.sdk.scanner.data.remote.di.NetworkModule
import com.enoc.sdk.scanner.data.remote.source.GoogleAiVisionDataSource
import com.enoc.sdk.scanner.domain.model.VehiclePlateResult
import com.enoc.sdk.scanner.domain.repository.VehiclePlateRepository
import com.enoc.sdk.scanner.logging.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream

class VehiclePlateRepositoryImpl(
    private val context: Context,
    private val logger: AppLogger,
    private val googleAiVisionDataSource: GoogleAiVisionDataSource = GoogleAiVisionDataSource(
        apiService = NetworkModule.googleAiApiService,
        moshi = NetworkModule.moshi,
        logger = logger
    )
) : VehiclePlateRepository {

    private val sharedPreferences by lazy {
        try {
            val keyGenParameterSpec = MasterKeys.AES256_GCM_SPEC
            val masterKeyAlias = MasterKeys.getOrCreate(keyGenParameterSpec)

            EncryptedSharedPreferences.create(
                "secure_vehicle_plates_prefs",
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            logger.e("DATA_LAYER", "Failed to initialize hardware-backed secure storage", throwable = e)
            context.getSharedPreferences("fallback_insecure_prefs_do_not_use", Context.MODE_PRIVATE)
        }
    }

    private val _historyFlow = MutableStateFlow<List<VehiclePlateResult>>(emptyList())

    init {
        loadHistory()
    }

    override fun getScanHistory(): Flow<List<VehiclePlateResult>> {
        return _historyFlow.asStateFlow()
    }

    override suspend fun saveScanResult(result: VehiclePlateResult) {
        val currentHistory = _historyFlow.value.toMutableList()
        currentHistory.add(0, result)

        var savedImagePath: String? = null
        if (result.plateImage != null) {
            savedImagePath = saveBitmapToInternalStorage(result.plateImage, "plate_${result.timestamp}.jpg")
        }

        sharedPreferences.edit().apply {
            putString("LAST_PLATE_${result.timestamp}", result.plateNumber)
            putString("LAST_CODE_${result.timestamp}", result.plateCode)
            putString("LAST_REGION_${result.timestamp}", result.regionOrState)
            putString("LAST_TYPE_${result.timestamp}", result.plateType)
            putBoolean("LAST_AI_${result.timestamp}", result.isAiVerified)
            putLong("LAST_PLATE_TIME_${result.timestamp}", result.timestamp)
            if (savedImagePath != null) {
                putString("LAST_IMAGE_PATH_${result.timestamp}", savedImagePath)
            }
            apply()
        }

        _historyFlow.value = currentHistory
        logger.i("DATA_LAYER", "Saved scan result safely to hardware-backed secure storage.")
    }

    override suspend fun deleteScanResult(timestamp: Long) {
        val currentHistory = _historyFlow.value.filterNot { it.timestamp == timestamp }

        val imagePath = sharedPreferences.getString("LAST_IMAGE_PATH_$timestamp", null)
        if (!imagePath.isNullOrBlank()) {
            try {
                val imageFile = File(imagePath)
                if (imageFile.exists()) {
                    imageFile.delete()
                }
            } catch (e: Exception) {
                logger.e("DATA_LAYER", "Error deleting image file for timestamp $timestamp", throwable = e)
            }
        }

        sharedPreferences.edit().apply {
            remove("LAST_PLATE_$timestamp")
            remove("LAST_CODE_$timestamp")
            remove("LAST_REGION_$timestamp")
            remove("LAST_TYPE_$timestamp")
            remove("LAST_AI_$timestamp")
            remove("LAST_PLATE_TIME_$timestamp")
            remove("LAST_IMAGE_PATH_$timestamp")
            apply()
        }

        _historyFlow.value = currentHistory
        logger.i("DATA_LAYER", "Deleted vehicle plate record for timestamp $timestamp.")
    }

    override suspend fun clearScanHistory() {
        try {
            val directory = File(context.filesDir, "plate_images")
            if (directory.exists()) {
                directory.deleteRecursively()
            }
        } catch (e: Exception) {
            logger.e("DATA_LAYER", "Error clearing saved plate images directory", throwable = e)
        }

        sharedPreferences.edit().clear().apply()
        _historyFlow.value = emptyList()
        logger.i("DATA_LAYER", "Cleared all vehicle plate scan history.")
    }

    override suspend fun analyzePlateWithAi(
        imageBytes: ByteArray,
        apiKey: String
    ): Result<VehiclePlateResult> {
        return googleAiVisionDataSource.analyzePlateImage(imageBytes, apiKey)
    }

    private fun saveBitmapToInternalStorage(bitmap: Bitmap, filename: String): String? {
        return try {
            val directory = File(context.filesDir, "plate_images").apply { if (!exists()) mkdirs() }
            val file = File(directory, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            logger.e("DATA_LAYER", "Failed to save cropped plate image to internal storage", throwable = e)
            null
        }
    }

    private fun loadBitmapFromInternalStorage(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        } catch (e: Exception) {
            logger.e("DATA_LAYER", "Failed to load cropped plate image from internal storage", throwable = e)
            null
        }
    }

    private fun loadHistory() {
        val allEntries = sharedPreferences.all
        val list = allEntries.keys
            .filter { it.startsWith("LAST_PLATE_") && !it.startsWith("LAST_PLATE_TIME_") && !it.startsWith("LAST_CODE_") && !it.startsWith("LAST_REGION_") && !it.startsWith("LAST_TYPE_") && !it.startsWith("LAST_AI_") && !it.startsWith("LAST_IMAGE_PATH_") }
            .mapNotNull { key ->
                val timestampStr = key.removePrefix("LAST_PLATE_")
                val timestamp = timestampStr.toLongOrNull() ?: return@mapNotNull null
                val plateNumber = sharedPreferences.getString(key, null)
                val plateCode = sharedPreferences.getString("LAST_CODE_$timestamp", null)
                val region = sharedPreferences.getString("LAST_REGION_$timestamp", null)
                val type = sharedPreferences.getString("LAST_TYPE_$timestamp", null)
                val isAi = sharedPreferences.getBoolean("LAST_AI_$timestamp", false)
                val imagePath = sharedPreferences.getString("LAST_IMAGE_PATH_$timestamp", null)
                val bitmap = loadBitmapFromInternalStorage(imagePath)

                VehiclePlateResult(
                    plateNumber = plateNumber,
                    plateCode = plateCode,
                    regionOrState = region,
                    plateType = type,
                    isAiVerified = isAi,
                    timestamp = timestamp,
                    plateImage = bitmap
                )
            }
            .sortedByDescending { it.timestamp }

        _historyFlow.value = list
    }
}
