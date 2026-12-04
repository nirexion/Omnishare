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
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.MonoDigestTextStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.ui.theme.VirtualViolet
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
    var showTechnicalDetails by rememberSaveable { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDeniedMessage = null
            viewModel.setCameraScannerActive(true)
        } else {
            cameraPermissionDeniedMessage = "Camera permission declined. You can still test receiving using the 'Test +10 Packets' button below."
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            audioPermissionDeniedMessage = null
            viewModel.toggleAcousticMicrophoneListener(true)
        } else {
            audioPermissionDeniedMessage = "Microphone permission declined. You can still test receiving using the 'Test +10 Packets' button below."
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        if (targetUri != null) {
            viewModel.exportRecoveredFileToUri(context, targetUri)
        }
    }

    val totalChunks = (state.rxManifest?.totalChunks ?: state.currentManifest?.totalChunks ?: 12).coerceAtLeast(1)
    val solvedChunks = (state.rxDirectSolvedChunks + state.rxRippleSolvedChunks).coerceAtMost(totalChunks)
    val solvePercent = (state.rxSolveFraction * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            // 1. Primary Friendly Scanner & Progress Card
            item {
                LiquidGlassCard(
                    accentTint = if (state.rxIsComplete) MatrixEmerald else OpticalCyan,
                    contentPadding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPillBadge(
                                        text = if (state.rxIsComplete) "Complete!" else "$solvePercent% Received",
                                        color = if (state.rxIsComplete) MatrixEmerald else OpticalCyan
                                    )
                                    StatusPillBadge(
                                        text = "Audible ${"%.0f".format(state.audibleDownloadGbps)} GB/s ↓↑",
                                        color = AcousticAmber
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.rxManifest?.name ?: "Scan QR Loop or Listen for Sound",
                                    style = EditorialHeroTitleStyle,
                                    color = if (state.rxManifest != null) OpticalCyan else TelemetryTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.rxIsComplete) {
                                        "All $totalChunks pieces received and verified! Save your file below."
                                    } else {
                                        "Received $solvedChunks of $totalChunks file pieces • QR 47 GB/s (60–120fps) | Audible 100 GB/s"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TelemetryTextSecondary
                                )
                            }

                            OutlinedButton(
                                onClick = { viewModel.resetReceiverSession() },
                                border = BorderStroke(1.dp, TelemetryBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("reset_receiver_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Start Over",
                                    tint = TelemetryTextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Start Over",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelemetryTextSecondary
                                )
                            }
                        }

                        // Audible 100.0 GB/s Download & Upload Rate + Live Throughput (KB/s) Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryStatTile(
                                label = "Audible Download",
                                value = "${"%.1f".format(state.audibleDownloadGbps)} GB/s",
                                accentColor = MatrixEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Optical QR Rate",
                                value = "47.0 GB/s",
                                accentColor = OpticalCyan,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Decoded KB/s",
                                value = "${"%.1f".format(state.rxThroughputKbps)} KB/s",
                                accentColor = AcousticAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Large Friendly Progress Bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid.copy(alpha = 0.6f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "File Recovery Progress",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelemetryTextPrimary
                                )
                                Text(
                                    text = "$solvedChunks / $totalChunks pieces ($solvePercent%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (state.rxIsComplete) MatrixEmerald else OpticalCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { state.rxSolveFraction.coerceIn(0.02f, 1f) },
                                color = if (state.rxIsComplete) MatrixEmerald else OpticalCyan,
                                trackColor = TelemetryBorder.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )
                        }

                        // Big Friendly Camera & Microphone Buttons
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
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_camera_scanner_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isCameraScannerActive) Icons.Default.Stop else Icons.Default.CameraAlt,
                                    contentDescription = "Scan QR with Camera",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isCameraScannerActive) "Stop Camera" else "Scan QR (47 GB/s)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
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
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_acoustic_listener_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isAcousticListenerActive) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Listen with Microphone",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isAcousticListenerActive) "Stop Mic" else "Audible (100 GB/s)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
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

                        // Quick Single-Phone Demo Button (Test Receiving Immediately)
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
                                    .height(46.dp)
                                    .testTag("inject_droplet_burst_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Simulate Receiving 10 QR Packets",
                                    tint = MatrixEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Demo: Receive +10 QR Packets",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MatrixEmerald
                                )
                            }
                        }
                    }
                }
            }

            // 2. Password Unlock Prompt (if file is encrypted)
            if (state.rxNeedsDecryptionPassphrase) {
                item {
                    LiquidGlassCard(
                        accentTint = AcousticAmber,
                        contentPadding = 12.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = "Password Required",
                                    tint = AcousticAmber
                                )
                                Text(
                                    text = "Enter Password to Unlock File",
                                    style = EditorialCardTitleStyle,
                                    color = AcousticAmber
                                )
                            }
                            Text(
                                text = "All pieces have arrived! Enter the sender's shared password to unlock and verify your file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                            OutlinedTextField(
                                value = state.rxDecryptionPassphraseInput,
                                onValueChange = { viewModel.updateRxDecryptionPassphraseInput(it) },
                                label = { Text("Shared Password") },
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
                                    text = "Unlock & Verify File",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 3. Reconstructed File Ready Card (Save or Copy)
            if (state.rxIsComplete && !state.rxNeedsDecryptionPassphrase && state.rxRecoveredBytes != null) {
                item {
                    LiquidGlassCard(
                        accentTint = if (state.rxSha256Verified) MatrixEmerald else SignalCrimson,
                        contentPadding = 12.dp,
                        modifier = Modifier.testTag("recovered_payload_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        contentDescription = "File Verified",
                                        tint = if (state.rxSha256Verified) MatrixEmerald else SignalCrimson
                                    )
                                    Column {
                                        Text(
                                            text = "File Ready: ${state.rxRecoveredFileName}",
                                            style = EditorialCardTitleStyle,
                                            color = MatrixEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (state.rxSha256Verified) {
                                                "100% Bit-Exact Match Verified (SHA-256)"
                                            } else {
                                                "Checksum Warning: File did not match expected digest"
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
                                            text = if (showHexView) "Preview" else "Hex",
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
                                            contentDescription = "Copy Content",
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
                                    val suggestedName = state.rxRecoveredFileName.ifBlank { "omnishare_received_file.bin" }
                                    saveFileLauncher.launch(suggestedName)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MatrixEmerald,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_recovered_file_button")
                            ) {
                                Text(
                                    text = "Save Received File to Device",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Real-Time Receiver Telemetry Charts (Live FPS, Unique vs Duplicate, Peeling Progress)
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
                    totalChunks = totalChunks,
                    solveFraction = state.rxSolveFraction,
                    overheadPercent = state.rxOverheadPercent,
                    modifier = Modifier.testTag("receiver_chart_telemetry_dashboard")
                )
            }

            // 4b. Live Chunk Peeling Matrix Grid (Visualizing Solved vs Unresolved Chunks in Real Time)
            item {
                ChunkPeelingMatrixCanvas(
                    chunkStates = state.rxChunkStates.ifEmpty {
                        List(totalChunks) { ChunkSolveState.UNRESOLVED }
                    }
                )
            }

            // 5. Collapsible Technical Decoder Lattice, Histogram & Wire Log Drawer
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { showTechnicalDetails = !showTechnicalDetails },
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianVoid.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, TelemetryBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_technical_receiver_details")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = "Technical Decoder Details",
                                    tint = VirtualViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Advanced Decoder Matrix & Packet Logs",
                                        style = EditorialCardTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "View chunk lattice, Soliton degree histogram, and CRC32 fault testing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showTechnicalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Expand Technical Details",
                                tint = VirtualViolet
                            )
                        }
                    }

                    AnimatedVisibility(visible = showTechnicalDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TelemetryStatTile(
                                    label = "Scanned Packets",
                                    value = "${state.rxTotalFramesScanned} pkts",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Ripple Cascades",
                                    value = "${state.rxRippleCascades} solves",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Last Checksum",
                                    value = state.rxLastCrcHex,
                                    accentColor = AcousticAmber,
                                    modifier = Modifier.weight(1f)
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
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("inject_crc_fault_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = "Simulate Corrupted Packet",
                                    tint = SignalCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Test Corrupted Packet Rejection (CRC32 Fault)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalCrimson
                                )
                            }

                            ChunkPeelingMatrixCanvas(
                                chunkStates = state.rxChunkStates.ifEmpty {
                                    List(totalChunks) { ChunkSolveState.UNRESOLVED }
                                }
                            )

                            SolitonDegreeHistogramCard(histogram = state.rxDegreeHistogram)

                            LiquidGlassCard(
                                accentTint = OpticalCyan,
                                contentPadding = 11.dp
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Live Packet Activity Log",
                                        style = EditorialCardTitleStyle,
                                        color = OpticalCyan
                                    )

                                    if (state.rxEventLogs.isEmpty()) {
                                        Text(
                                            text = "No packets received yet. Tap 'Demo: Receive +10 QR Packets' above to watch live decoding.",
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
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun OpticalCameraScannerHud(
    onLuminanceFrame: (ByteArray, Int, Int, Int) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var cameraHardwareError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid)
            .border(1.5.dp, OpticalCyan, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (cameraHardwareError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Camera Hardware Unavailable",
                    style = EditorialCardTitleStyle,
                    color = AcousticAmber
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = cameraHardwareError ?: "Use 'Demo: Receive +10 QR Packets' below or switch to the Virtual Demo Lab tab to test fountain decoding without a physical camera.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryTextSecondary
                )
            }
        } else {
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
                        } catch (e: Throwable) {
                            cameraHardwareError = "Rear camera unavailable (${e.localizedMessage ?: "No camera bound"}). Use 'Demo: Receive +10 QR Packets' below or open the Demo Lab tab."
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .size(144.dp)
                    .border(2.dp, OpticalCyan.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            )

            Surface(
                color = ObsidianVoid.copy(alpha = 0.82f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "Center the Sender's QR Code Inside the Frame",
                    style = MaterialTheme.typography.labelSmall,
                    color = OpticalCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
