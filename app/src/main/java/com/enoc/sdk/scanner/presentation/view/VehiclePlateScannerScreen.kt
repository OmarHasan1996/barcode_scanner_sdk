package com.enoc.sdk.scanner.presentation.view

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.enoc.sdk.scanner.core.Scanner
import com.enoc.sdk.scanner.core.ScannerSdk
import com.enoc.sdk.scanner.core.ScannerView
import com.enoc.sdk.scanner.domain.model.VehiclePlateResult
import com.enoc.sdk.scanner.presentation.state.VehiclePlateUiEvent
import com.enoc.sdk.scanner.presentation.state.VehiclePlateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VehiclePlateScannerScreen(
    state: VehiclePlateUiState,
    onEvent: (VehiclePlateUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedRegionFilter by remember { mutableStateOf("All") }
    var selectedImageItemForPopup by remember { mutableStateOf<VehiclePlateResult?>(null) }

    val regions = listOf(
        "All",
        "Dubai",
        "Abu Dhabi",
        "Sharjah",
        "Ajman",
        "Ras Al Khaimah",
        "Fujairah",
        "Umm Al Quwain"
    )

    val filteredHistory = remember(state.history, searchQuery, selectedRegionFilter) {
        state.history.filter { item ->
            val matchesRegion = when (selectedRegionFilter) {
                "All" -> true
                "Ras Al Khaimah", "RAK" -> item.regionOrState?.equals("Ras Al Khaimah", ignoreCase = true) == true || item.regionOrState?.equals("RAK", ignoreCase = true) == true
                "Umm Al Quwain", "UAQ" -> item.regionOrState?.equals("Umm Al Quwain", ignoreCase = true) == true || item.regionOrState?.equals("UAQ", ignoreCase = true) == true
                else -> item.regionOrState?.equals(selectedRegionFilter, ignoreCase = true) == true
            }

            val query = searchQuery.trim().lowercase()
            val matchesSearch = query.isEmpty() ||
                    item.fullFormattedPlate.lowercase().contains(query) ||
                    (item.plateNumber?.lowercase()?.contains(query) == true) ||
                    (item.plateCode?.lowercase()?.contains(query) == true) ||
                    (item.regionOrState?.lowercase()?.contains(query) == true)

            matchesRegion && matchesSearch
        }
    }

    LaunchedEffect(state.showScanner) {
        if (state.showScanner) {
            val scanner = ScannerSdk.getScanner()
            scanner.enableAllCodeType(false)
            scanner.setCodeTypeOn(Scanner.CodeType.PLATE)
        }
    }

    // Full-Screen Zoomable Image Preview Popup Dialog
    selectedImageItemForPopup?.let { popupItem ->
        Dialog(
            onDismissRequest = { selectedImageItemForPopup = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                popupItem.plateImage?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Full Screen Zoomable Plate Image",
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    val maxOffsetX = (bitmap.width * newScale - bitmap.width) / 2f
                                    val maxOffsetY = (bitmap.height * newScale - bitmap.height) / 2f
                                    val newOffsetX = if (newScale > 1f) (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX) else 0f
                                    val newOffsetY = if (newScale > 1f) (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY) else 0f
                                    scale = newScale
                                    offset = Offset(newOffsetX, newOffsetY)
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            ),
                        contentScale = ContentScale.Fit
                    )
                } ?: Text(
                    text = "No image available.",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.Center)
                )

                // Floating Top Right Close Button
                IconButton(
                    onClick = { selectedImageItemForPopup = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 36.dp, end = 16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Fullscreen Preview",
                        tint = Color.White
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.showScanner) {
            Box(modifier = Modifier.fillMaxSize()) {
                ScannerView(
                    onClose = { onEvent(VehiclePlateUiEvent.StopScanSession) },
                    onBarcodeDetected = { result ->
                        onEvent(VehiclePlateUiEvent.PlateDetected(result.text, result.bitmap))
                    }
                )

                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Vehicle Plate Scanner",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Last Scan Status Banner
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Status / Last Scan Result:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.lastScannedPlate ?: "No vehicle plate scanned yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Button(
                    onClick = { onEvent(VehiclePlateUiEvent.StartScanSession) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Scan Vehicle Plate")
                }

                Spacer(modifier = Modifier.height(8.dp))

                // History Header with Clear Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Plate History (${filteredHistory.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (state.history.isNotEmpty()) {
                        TextButton(onClick = { onEvent(VehiclePlateUiEvent.ClearHistory) }) {
                            Text("Clear All", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }

                // Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by number, code, or state...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear Search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Region Filter Chips
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(regions) { region ->
                        FilterChip(
                            selected = selectedRegionFilter == region,
                            onClick = { selectedRegionFilter = region },
                            label = { Text(region, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // History List
                if (filteredHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isNotEmpty() || selectedRegionFilter != "All") "No matching scan records found." else "No scan history recorded yet.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredHistory) { item ->
                            UaePlateGraphicCard(
                                item = item,
                                formattedTime = sdf.format(Date(item.timestamp)),
                                onImageClick = {
                                    if (item.plateImage != null) {
                                        selectedImageItemForPopup = item
                                    }
                                },
                                onCopy = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Vehicle Plate", item.fullFormattedPlate)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied ${item.fullFormattedPlate} to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                onDelete = {
                                    onEvent(VehiclePlateUiEvent.DeleteHistoryItem(item.timestamp))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Realistic UAE / Dubai / Abu Dhabi License Plate Visual Component.
 */
@Composable
private fun UaePlateGraphicCard(
    item: VehiclePlateResult,
    formattedTime: String,
    onImageClick: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Realistic License Plate Outer Graphic Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAFAFA), RoundedCornerShape(8.dp))
                    .border(width = 2.dp, color = Color(0xFF212121), shape = RoundedCornerShape(8.dp))
                    .clickable { onImageClick() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Top Region / State Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val regionName = (item.regionOrState ?: "DUBAI").uppercase()
                        val arabicRegion = when (regionName) {
                            "ABU DHABI", "AD", "A.D" -> "أبو ظبي"
                            "SHARJAH", "SHJ" -> "الشارقة"
                            "AJMAN", "AJ" -> "عجمان"
                            "RAK", "RAS AL KHAIMAH" -> "رأس الخيمة"
                            "FUJAIRAH", "FUJ" -> "الفجيرة"
                            "UAQ", "UMM AL QUWAIN" -> "أم القيوين"
                            else -> "دبي"
                        }

                        Text(
                            text = regionName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = Color(0xFF1B5E20),
                            letterSpacing = 1.sp
                        )

                        Text(
                            text = arabicRegion,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF1B5E20)
                        )
                    }

                    // Main Plate Typography (Code & Number)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item.plateCode?.let { code ->
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFE0E0E0), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = code,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF111111)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Text(
                            text = item.plateNumber ?: "N/A",
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF111111),
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            item.plateImage?.let { bitmap ->
                Spacer(modifier = Modifier.height(8.dp))
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Scanned Plate Image Crop",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onImageClick() },
                    contentScale = ContentScale.Fit
                )
            }

            // Bottom Info Bar (Metadata & Badges)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // AI Verified Badge
                    Box(
                        modifier = Modifier
                            .background(
                                if (item.isAiVerified) Color(0xFF2E7D32) else Color(0xFF1565C0),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (item.isAiVerified) "AI Verified ✨" else "Local OCR",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Type Badge
                    Box(
                        modifier = Modifier
                            .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.plateType ?: "UNKNOWN",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formattedTime,
                        fontSize = 10.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(end = 4.dp)
                    )

                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.padding(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Plate Number",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(2.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.padding(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Plate Record",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                }
            }
        }
    }
}
