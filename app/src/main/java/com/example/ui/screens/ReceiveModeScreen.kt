package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.protocol.ChunkSolveState
import com.example.ui.components.AcousticOscilloscopeCanvas
import com.example.ui.components.ChunkPeelingMatrixCanvas
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ReceiverChartTelemetryDashboard
import com.example.ui.components.SolitonDegreeHistogramCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryStatTile
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.MonoDigestTextStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.viewmodel.LumenUiState
import com.example.viewmodel.LumenViewModel
import java.util.concurrent.Executors

@Composable
fun ReceiveModeScreen(
    state: LumenUiState,
    viewModel: LumenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cameraPermissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    var audioPermissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    var showHexView by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDeniedMessage = null
            viewModel.setCameraScannerActive(true)
        } else {
            cameraPermissionDeniedMessage = "Camera permission declined. Use Burst Feed or grant CAMERA permission for optical scanning."
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            audioPermissionDeniedMessage = null
            viewModel.toggleAcousticMicrophoneListener(true)
        } else {
            audioPermissionDeniedMessage = "Microphone permission declined. Use Burst Feed or grant RECORD_AUDIO permission for acoustic demodulation."
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        if (targetUri != null) {
            viewModel.exportRecoveredFileToUri(context, targetUri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            // 1. Real-Time Chart.js-Style Telemetry Dashboard (Live FPS Line, Unique vs Duplicate Doughnut, Peeling Progress)
            item {
                ReceiverChartTelemetryDashboard(
                    currentFps = state.rxMeasuredFps,
                    fpsHistory = state.rxFpsHistory,
                    uniqueCount = state.rxUsefulSymbols,
                    duplicateCount = state.rxDuplicateSymbols,
                    corruptCount = state.rxCorruptedCrcFrames,
                    directSolvedChunks = state.rxDirectSolvedChunks,
                    rippleSolvedChunks = state.rxRippleSolvedChunks,
                    pendingEquations = state.rxPendingEquations,
                    totalChunks = (state.rxManifest?.totalChunks ?: state.currentManifest?.totalChunks ?: 12),
                    solveFraction = state.rxSolveFraction,
                    overheadPercent = state.rxOverheadPercent,
                    modifier = Modifier.testTag("receiver_chart_telemetry_dashboard")
                )
            }

            // 2. Sensor Acquisition Control Card (CameraX Optical Scanner / Acoustic Mic / Local Burst Feed)
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.rxManifest?.name ?: "Receiver Peeling Decoder Engine",
                                    style = EditorialCardTitleStyle,
                                    color = if (state.rxManifest != null) OpticalCyan else TelemetryTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = state.rxManifest?.let {
                                    "ID #${it.transferId.toString(16).uppercase()} • ${it.size} B • " +
                                        "Chunk=${it.chunkSize}B • Gen=${it.generationSize}"
                                } ?: "Simplex Belief-Propagation • Out-of-Order Ripple Recovery"
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TelemetryTextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.resetReceiverSession() },
                                border = BorderStroke(1.dp, TelemetryBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("reset_receiver_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Decoder Graph",
                                    tint = TelemetryTextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelemetryTextSecondary
                                )
                            }
                        }

                        // Physical Sensor Controls: Optical CameraX vs Acoustic Mic
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (state.isCameraScannerActive) {
                                        viewModel.setCameraScannerActive(false)
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            viewModel.setCameraScannerActive(true)
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isCameraScannerActive) SignalCrimson else OpticalCyan,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_camera_scanner_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isCameraScannerActive) Icons.Default.Stop else Icons.Default.CameraAlt,
                                    contentDescription = "Optical Camera Scanner",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (state.isCameraScannerActive) "Stop Camera" else "Optical Scan",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = {
                                    if (state.isAcousticListenerActive) {
                                        viewModel.stopAcousticMicrophoneListener()
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            viewModel.toggleAcousticMicrophoneListener(true)
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isAcousticListenerActive) SignalCrimson else AcousticAmber,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_acoustic_listener_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isAcousticListenerActive) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Acoustic Microphone Listener",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (state.isAcousticListenerActive) "Stop Mic" else "Acoustic Mic",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        cameraPermissionDeniedMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = AcousticAmber
                            )
                        }
                        audioPermissionDeniedMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = AcousticAmber
                            )
                        }

                        if (state.isCameraScannerActive) {
                            OpticalCameraScannerHud(
                                onLuminanceFrame = { yBytes, w, h, stride ->
                                    viewModel.onCameraLuminanceFrame(yBytes, w, h, stride)
                                }
                            )
                        }

                        if (state.isAcousticListenerActive) {
                            AcousticOscilloscopeCanvas(
                                snapshot = state.rxAcousticSnapshot,
                                accentColor = AcousticAmber
                            )
                        }

                        // Compact Telemetry Counters Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryStatTile(
                                label = "Scanned Frames",
                                value = "${state.rxTotalFramesScanned} pkts",
                                accentColor = OpticalCyan,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Ripple Cascades",
                                value = "${state.rxRippleCascades} cascades",
                                accentColor = MatrixEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Last CRC32",
                                value = state.rxLastCrcHex,
                                accentColor = AcousticAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Single-Device Diagnostic Feed Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.injectSimulatedBurstIntoReceiver(
                                        packetCount = 10,
                                        injectCrcFault = false
                                    )
                                },
                                border = BorderStroke(1.dp, MatrixEmerald.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("inject_droplet_burst_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Inject 10 Fountain Droplets",
                                    tint = MatrixEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Burst +10 Droplets",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MatrixEmerald
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.injectSimulatedBurstIntoReceiver(
                                        packetCount = 1,
                                        injectCrcFault = true
                                    )
                                },
                                border = BorderStroke(1.dp, SignalCrimson.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("inject_crc_fault_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = "Test CRC32 Corruption Filter",
                                    tint = SignalCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "CRC Fault",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalCrimson
                                )
                            }
                        }
                    }
                }
            }

            // 3. AES-256-GCM Decryption Passphrase Prompt
            if (state.rxNeedsDecryptionPassphrase) {
                item {
                    LiquidGlassCard(
                        accentTint = AcousticAmber,
                        contentPadding = 11.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = "AES-256-GCM Unlock Required",
                                    tint = AcousticAmber
                                )
                                Text(
                                    text = "AES-256-GCM Authenticated Decryption Required",
                                    style = EditorialCardTitleStyle,
                                    color = AcousticAmber
                                )
                            }
                            Text(
                                text = "All fountain chunks are solved. Enter the PBKDF2 passphrase to decrypt and validate the canonical SHA-256 payload digest.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                            OutlinedTextField(
                                value = state.rxDecryptionPassphraseInput,
                                onValueChange = { viewModel.updateRxDecryptionPassphraseInput(it) },
                                label = { Text("Enter PBKDF2 Passphrase") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rx_decrypt_passphrase_input")
                            )
                            state.rxDecryptionError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalCrimson
                                )
                            }
                            Button(
                                onClick = { viewModel.submitRxDecryptionPassphrase() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AcousticAmber,
                                    contentColor = ObsidianVoid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rx_decrypt_submit_button")
                            ) {
                                Text(
                                    text = "Decrypt & Verify SHA-256",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 4. Verified Reconstructed Payload Inspection Card
            if (state.rxIsComplete && !state.rxNeedsDecryptionPassphrase && state.rxRecoveredBytes != null) {
                item {
                    LiquidGlassCard(
                        accentTint = if (state.rxSha256Verified) MatrixEmerald else SignalCrimson,
                        contentPadding = 11.dp,
                        modifier = Modifier.testTag("recovered_payload_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "SHA-256 Verified",
                                        tint = if (state.rxSha256Verified) MatrixEmerald else SignalCrimson
                                    )
                                    Column {
                                        Text(
                                            text = "Reconstructed: ${state.rxRecoveredFileName}",
                                            style = EditorialCardTitleStyle,
                                            color = MatrixEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (state.rxSha256Verified) {
                                                "Canonical SHA-256 Digest Verified Bit-Exact"
                                            } else {
                                                "SHA-256 Digest Mismatch"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TelemetryTextSecondary
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { showHexView = !showHexView },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (showHexView) "Text" else "Hex",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OpticalCyan
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val content = if (showHexView) state.rxRecoveredHexDump else state.rxRecoveredPreviewText
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Omnishare Payload", content))
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("copy_recovered_payload_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Reconstructed Payload",
                                            tint = MatrixEmerald,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.72f))
                                    .border(1.dp, TelemetryBorder, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (showHexView) state.rxRecoveredHexDump else state.rxRecoveredPreviewText,
                                    style = if (showHexView) MonoDigestTextStyle else MaterialTheme.typography.bodySmall,
                                    color = TelemetryTextPrimary
                                )
                            }

                            Button(
                                onClick = {
                                    val suggestedName = state.rxRecoveredFileName.ifBlank { "omnishare_recovered.bin" }
                                    saveFileLauncher.launch(suggestedName)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MatrixEmerald,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_recovered_file_button")
                            ) {
                                Text(
                                    text = "Save Reconstructed File to Device",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 5. Visual Chunk Peeling Matrix
            item {
                ChunkPeelingMatrixCanvas(
                    chunkStates = state.rxChunkStates.ifEmpty {
                        List(state.currentManifest?.totalChunks ?: 16) {
                            ChunkSolveState.UNRESOLVED
                        }
                    }
                )
            }

            // 6. Soliton Degree Distribution Histogram
            item {
                SolitonDegreeHistogramCard(histogram = state.rxDegreeHistogram)
            }

            // 7. Live Wire & Peeling Event Log Console
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Live Peeling & CRC32 Wire Telemetry Log",
                            style = EditorialCardTitleStyle,
                            color = OpticalCyan
                        )

                        if (state.rxEventLogs.isEmpty()) {
                            Text(
                                text = "No LL2 wire packets ingested yet. Tap 'Burst +10 Droplets' or enable RX Bridge in Transmit Mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                state.rxEventLogs.take(8).forEach { entry ->
                                    val badgeColor = when {
                                        entry.isWarning -> SignalCrimson
                                        entry.isSolvedHighlight -> MatrixEmerald
                                        else -> OpticalCyan
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ObsidianVoid.copy(alpha = 0.55f))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatusPillBadge(entry.tag, badgeColor)
                                        Text(
                                            text = entry.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TelemetryTextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OpticalCameraScannerHud(
    onLuminanceFrame: (ByteArray, Int, Int, Int) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid)
            .border(1.5.dp, OpticalCyan, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { analysis ->
                                analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                    try {
                                        val plane = imageProxy.planes.firstOrNull()
                                        if (plane != null) {
                                            val buf = plane.buffer
                                            val bytes = ByteArray(buf.remaining())
                                            buf.get(bytes)
                                            onLuminanceFrame(
                                                bytes,
                                                imageProxy.width,
                                                imageProxy.height,
                                                plane.rowStride
                                            )
                                        }
                                    } catch (_: Throwable) {
                                    } finally {
                                        imageProxy.close()
                                    }
                                }
                            }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analyzer
                        )
                    } catch (_: Throwable) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .size(140.dp)
                .border(2.dp, OpticalCyan.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
        )

        Surface(
            color = ObsidianVoid.copy(alpha = 0.78f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Text(
                text = "Align LL2 Optical QR Matrix Inside Reticle",
                style = MaterialTheme.typography.labelSmall,
                color = OpticalCyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
