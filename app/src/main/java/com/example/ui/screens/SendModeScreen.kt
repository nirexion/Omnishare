package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BuiltInPayloads
import com.example.protocol.AcousticProfile
import com.example.protocol.AdaptiveFeedbackSource
import com.example.protocol.LumenChannel
import com.example.ui.components.AcousticOscilloscopeCanvas
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.OpticalQrMatrixCanvas
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.SweetSpotFpsGaugeCanvas
import com.example.ui.components.TelemetryStatTile
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.MonoDigestTextStyle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.ui.theme.VirtualViolet
import com.example.viewmodel.LumenUiState
import com.example.viewmodel.LumenViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendModeScreen(
    state: LumenUiState,
    viewModel: LumenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showComposeDialog by rememberSaveable { mutableStateOf(false) }
    var customTitle by rememberSaveable { mutableStateOf("omnishare_dispatch.txt") }
    var customBody by rememberSaveable {
        mutableStateOf("OMNISHARE AIR-GAPPED DISPATCH // AUTH=ED25519-9F86D081\nCOORDINATES: 37.4220N, 122.0841W\nVERIFY SHA-256 DIGEST ON RECEIVER.")
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.loadFileFromUri(context, uri)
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

            // 1. Compact Liquid Glass Hero Header Banner with Prominent '+ Share File' Button
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_lumen_hero_banner_1796133272375),
                            contentDescription = "Omnishare Optical and Acoustic Fountain Code Telemetry Header",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianVoid.copy(alpha = 0.92f),
                                            ObsidianVoid.copy(alpha = 0.76f),
                                            ObsidianVoid.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPillBadge(
                                            text = if (state.isTransmitting) "QR Loop Pass #${state.txLoopCycleCount}" else "Standby",
                                            color = if (state.isTransmitting) MatrixEmerald else TelemetryTextMuted
                                        )
                                        StatusPillBadge("Sweet Spot ${state.sweetSpotFps} fps", OpticalCyan)
                                    }
                                    Column {
                                        Text(
                                            text = "Omnishare Optical Fountain Studio",
                                            style = EditorialHeroTitleStyle,
                                            color = TelemetryTextPrimary
                                        )
                                        Text(
                                            text = "Share any device file via continuous optical QR fountain loop",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TelemetryTextSecondary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = { viewModel.setAddFileHubOpen(true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OpticalCyan,
                                        contentColor = ObsidianVoid
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_share_any_file_hero_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Any File to Share",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Share File",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Live Continuous QR Fountain Loop & Acoustic Emitter Card
            item {
                LiquidGlassCard(
                    accentTint = if (state.sendChannel == LumenChannel.OPTICAL) OpticalCyan else AcousticAmber,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Channel Selector Row + Fullscreen Beacon Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelToggleButton(
                                selected = state.sendChannel == LumenChannel.OPTICAL,
                                label = "Optical QR Loop",
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = "Optical QR Channel",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                accentColor = OpticalCyan,
                                onClick = { viewModel.setSendChannel(LumenChannel.OPTICAL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("channel_optical_button")
                            )
                            ChannelToggleButton(
                                selected = state.sendChannel == LumenChannel.ACOUSTIC,
                                label = "Acoustic FSK",
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = "Acoustic FSK Channel",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                accentColor = AcousticAmber,
                                onClick = { viewModel.setSendChannel(LumenChannel.ACOUSTIC) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("channel_acoustic_button")
                            )
                            if (state.sendChannel == LumenChannel.OPTICAL) {
                                OutlinedButton(
                                    onClick = { viewModel.setFullscreenQrLoopOpen(true) },
                                    border = BorderStroke(1.dp, OpticalCyan.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("fullscreen_qr_loop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = "Open Fullscreen QR Loop",
                                        tint = OpticalCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Beacon",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OpticalCyan
                                    )
                                }
                            }
                        }

                        if (state.sendChannel == LumenChannel.OPTICAL) {
                            OpticalQrMatrixCanvas(
                                matrixFrame = state.currentOpticalMatrix,
                                isStreaming = state.isTransmitting,
                                frameSequenceNumber = state.txFramesEmitted,
                                passProgressFraction = state.txFrameProgressInPass,
                                maxSideDp = 224.dp,
                                modifier = Modifier.testTag("optical_qr_canvas")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AcousticProfile.entries.forEach { profile ->
                                        FilterChip(
                                            selected = state.acousticProfile == profile,
                                            onClick = { viewModel.setAcousticProfile(profile) },
                                            label = {
                                                Text(
                                                    text = profile.label,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AcousticAmber.copy(alpha = 0.2f),
                                                selectedLabelColor = AcousticAmber
                                            )
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleAudioMuteSpeaker() },
                                    modifier = Modifier.testTag("toggle_mute_speaker_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.audioMuteSpeaker) {
                                            Icons.Default.VolumeOff
                                        } else {
                                            Icons.Default.VolumeUp
                                        },
                                        contentDescription = "Toggle Acoustic Speaker Output",
                                        tint = if (state.audioMuteSpeaker) TelemetryTextMuted else AcousticAmber
                                    )
                                }
                            }

                            AcousticOscilloscopeCanvas(
                                snapshot = state.currentAcousticSnapshot,
                                accentColor = AcousticAmber
                            )
                        }

                        // Compact 2x3 Live Wire Frame Telemetry Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryStatTile(
                                label = "Gen / Symbol",
                                value = "G${state.txCurrentGeneration} #${state.txCurrentSymbolId}",
                                accentColor = OpticalCyan,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Soliton Degree",
                                value = if (state.txCurrentDegree == 0) "Manifest" else "d = ${state.txCurrentDegree}",
                                accentColor = MatrixEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "IEEE CRC32",
                                value = state.txCurrentCrc32Hex,
                                accentColor = AcousticAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryStatTile(
                                label = "Loop Pass / Frames",
                                value = "P#${state.txLoopCycleCount} (${state.txFramesEmitted})",
                                accentColor = TelemetryTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Sweet Spot FPS",
                                value = "${state.targetFps} fps (SS:${state.sweetSpotFps})",
                                accentColor = OpticalCyan,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Chunk / Rate",
                                value = "${state.chunkSize}B • ${"%.1f".format(state.txEffectiveBps / 1024f)}KB/s",
                                accentColor = MatrixEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Primary Pause / Resume Continuous QR Loop Button + Local Receiver Bridge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.toggleTransmission() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isTransmitting) SignalCrimson else OpticalCyan,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("toggle_fountain_stream_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isTransmitting) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isTransmitting) "Pause QR Loop" else "Resume QR Loop",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isTransmitting) "Pause QR Loop" else "Run QR as Loop",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianVoid.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, TelemetryBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RX Bridge",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TelemetryTextPrimary
                                    )
                                    Switch(
                                        checked = state.loopbackToReceiverEnabled,
                                        onCheckedChange = { viewModel.setLoopbackToReceiver(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianVoid,
                                            checkedTrackColor = MatrixEmerald
                                        ),
                                        modifier = Modifier.testTag("loopback_receiver_switch")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Hill-Climbing PID Sweet-Spot Frame-Rate Controller Card
            item {
                LiquidGlassCard(
                    accentTint = VirtualViolet,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Adaptive Frame-Rate Sweet-Spot Controller",
                                    tint = VirtualViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Adaptive Sweet-Spot Frame Controller",
                                        style = EditorialCardTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "PID hill-climber tracks processed receiver frames & locks optimal QR speed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = state.adaptiveModeEnabled,
                                onCheckedChange = { viewModel.setAdaptiveModeEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = VirtualViolet
                                ),
                                modifier = Modifier.testTag("adaptive_mode_switch")
                            )
                        }

                        // Live Sweet-Spot FPS Gauge Canvas
                        SweetSpotFpsGaugeCanvas(
                            currentFps = state.targetFps,
                            sweetSpotFps = state.sweetSpotFps,
                            rxProcessedFps = state.rxProcessedFps,
                            sweetSpotConfidencePercent = state.sweetSpotConfidencePercent,
                            pidP = state.pidProportional,
                            pidI = state.pidIntegral,
                            pidD = state.pidDerivative
                        )

                        // Feedback Source Chips (Acoustic + Loopback, Acoustic Chirp, Loopback)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AdaptiveFeedbackSource.entries.forEach { src ->
                                FilterChip(
                                    selected = state.adaptiveFeedbackSource == src,
                                    onClick = { viewModel.setAdaptiveFeedbackSource(src) },
                                    label = {
                                        Text(
                                            text = src.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VirtualViolet.copy(alpha = 0.22f),
                                        selectedLabelColor = VirtualViolet
                                    ),
                                    modifier = Modifier.testTag("adaptive_source_chip_${src.name}")
                                )
                            }
                        }

                        // Camera Frame-Buffer Load & Decode Yield Meter
                        val bufferColor = when {
                            state.cameraBufferLoadPercent >= 80 -> SignalCrimson
                            state.cameraBufferLoadPercent >= 62 -> AcousticAmber
                            else -> MatrixEmerald
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianVoid.copy(alpha = 0.58f))
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Camera Buffer Load: ${state.cameraBufferLoadPercent}% • Yield: ${"%.0f".format(state.adaptiveDecodeYieldPercent)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelemetryTextPrimary
                                )
                                StatusPillBadge(
                                    text = state.adaptiveRegimeBadge,
                                    color = bufferColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (state.cameraBufferLoadPercent / 100f).coerceIn(0.05f, 1f) },
                                color = bufferColor,
                                trackColor = TelemetryBorder.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = state.adaptiveDecisionLog,
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                        }

                        // Interactive Adaptive Simulation Triggers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.triggerAdaptiveCameraStressSimulation(stressHigh = true) },
                                border = BorderStroke(1.dp, AcousticAmber.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("simulate_buffer_overload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Simulate Camera Buffer Overload",
                                    tint = AcousticAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sim Buffer Load",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcousticAmber
                                )
                            }

                            OutlinedButton(
                                onClick = { viewModel.triggerAdaptiveCameraStressSimulation(stressHigh = false) },
                                border = BorderStroke(1.dp, MatrixEmerald.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("simulate_optimal_snr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = "Lock Optimal Sweet Spot",
                                    tint = MatrixEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Find Sweet Spot",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MatrixEmerald
                                )
                            }
                        }
                    }
                }
            }

            // 4. Universal Device-to-Device File Sharing & Manifest Card
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Universal Device-to-Device Payload",
                                style = EditorialCardTitleStyle,
                                color = TelemetryTextPrimary
                            )
                            val kChunks = state.currentManifest?.totalChunks ?: 1
                            StatusPillBadge(
                                text = "${state.payloadBytes.size} B • K=$kChunks",
                                color = OpticalCyan
                            )
                        }

                        // Active File & SHA-256 Digest Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianVoid.copy(alpha = 0.58f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = state.payloadFileName,
                                style = MaterialTheme.typography.labelLarge,
                                color = OpticalCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "SHA-256: ${state.payloadSha256}",
                                style = MonoDigestTextStyle,
                                color = TelemetryTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Prominent '+ Share Any File' Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.setAddFileHubOpen(true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OpticalCyan,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("pick_file_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Any File from Device",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+ Share Any File",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { showComposeDialog = true },
                                border = BorderStroke(1.dp, AcousticAmber.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("compose_payload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Compose Custom Payload",
                                    tint = AcousticAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Compose Text",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AcousticAmber
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BuiltInPayloads.presets.forEach { preset ->
                                val isSelected = state.selectedPresetId == preset.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) OpticalCyan.copy(alpha = 0.14f) else ObsidianVoid.copy(alpha = 0.52f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) OpticalCyan else TelemetryBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectDiagnosticPreset(preset) }
                                        .testTag("preset_card_${preset.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) OpticalCyan else TelemetryTextPrimary
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TelemetryTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPillBadge(preset.tag, if (isSelected) OpticalCyan else TelemetryTextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Fountain & AES-256-GCM Parameters Card
            item {
                LiquidGlassCard(
                    accentTint = MatrixEmerald,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(
                            text = "Fountain Encoder & AES-256-GCM Security",
                            style = EditorialCardTitleStyle,
                            color = TelemetryTextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1.1f)) {
                                Text(
                                    text = "Chunk Size (S=${state.chunkSize}B)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(64, 128, 256, 512).forEach { sizeOption ->
                                        FilterChip(
                                            selected = state.chunkSize == sizeOption,
                                            onClick = { viewModel.setChunkSize(sizeOption) },
                                            label = { Text("${sizeOption}B") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = OpticalCyan.copy(alpha = 0.2f),
                                                selectedLabelColor = OpticalCyan
                                            ),
                                            modifier = Modifier.testTag("chunk_size_chip_$sizeOption")
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(0.9f)) {
                                Text(
                                    text = "Generation Block (G=${state.generationSize})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(16, 32, 64).forEach { genOption ->
                                        FilterChip(
                                            selected = state.generationSize == genOption,
                                            onClick = { viewModel.setGenerationSize(genOption) },
                                            label = { Text("G=$genOption") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MatrixEmerald.copy(alpha = 0.2f),
                                                selectedLabelColor = MatrixEmerald
                                            ),
                                            modifier = Modifier.testTag("gen_size_chip_$genOption")
                                        )
                                    }
                                }
                            }
                        }

                        // Target FPS Slider (2 to 30 FPS)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "QR Loop Speed (Sweet Spot = ${state.sweetSpotFps} fps)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                Text(
                                    text = "${state.targetFps} fps • Manifest every ${state.manifestCadence} frames",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OpticalCyan
                                )
                            }
                            Slider(
                                value = state.targetFps.toFloat(),
                                onValueChange = { viewModel.setTargetFps(it.toInt()) },
                                valueRange = 2f..30f,
                                colors = SliderDefaults.colors(
                                    thumbColor = OpticalCyan,
                                    activeTrackColor = OpticalCyan
                                ),
                                modifier = Modifier.testTag("target_fps_slider")
                            )
                        }

                        // Client-Side AES-256-GCM Encryption Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianVoid.copy(alpha = 0.58f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "AES-256-GCM Encryption",
                                        tint = if (state.encryptionEnabled) AcousticAmber else TelemetryTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "AES-256-GCM Authenticated Encryption",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TelemetryTextPrimary
                                        )
                                        Text(
                                            text = "PBKDF2-HMAC-SHA256 (100K iterations, 16B salt, 12B IV)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TelemetryTextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.encryptionEnabled,
                                    onCheckedChange = { enabled ->
                                        val defaultPass = state.encryptionPassphrase.ifBlank { "OMNISHARE-KEY-9" }
                                        viewModel.setEncryptionConfig(enabled, defaultPass)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianVoid,
                                        checkedTrackColor = AcousticAmber
                                    ),
                                    modifier = Modifier.testTag("aes_encryption_switch")
                                )
                            }

                            if (state.encryptionEnabled) {
                                OutlinedTextField(
                                    value = state.encryptionPassphrase,
                                    onValueChange = { pass ->
                                        viewModel.setEncryptionConfig(true, pass)
                                    },
                                    label = { Text("PBKDF2 Shared Passphrase") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("aes_passphrase_input")
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    // Universal Device-to-Device File Hub Modal (triggered by '+' FAB or '+ Share Any File')
    if (state.isAddFileHubOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.setAddFileHubOpen(false) },
            containerColor = ObsidianCard,
            title = {
                Column {
                    Text(
                        text = "Omnishare Universal File Hub",
                        style = EditorialHeroTitleStyle,
                        color = OpticalCyan
                    )
                    Text(
                        text = "Select any file from your device to broadcast as a continuous QR loop",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileCategoryActionRow(
                        title = "Any Document, Archive, PDF or APK (*/*)",
                        subtitle = "Pick any file from device storage for QR fountain looping",
                        icon = Icons.Default.FolderOpen,
                        accent = OpticalCyan,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("*/*"))
                        },
                        testTag = "hub_pick_any_file"
                    )
                    FileCategoryActionRow(
                        title = "Photo or Image (PNG, JPG, WEBP)",
                        subtitle = "Air-gap share images & diagrams device-to-device",
                        icon = Icons.Default.Image,
                        accent = MatrixEmerald,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("image/*"))
                        },
                        testTag = "hub_pick_image"
                    )
                    FileCategoryActionRow(
                        title = "Audio or Voice Memo (MP3, WAV, M4A)",
                        subtitle = "Broadcast audio clips over rateless fountain symbols",
                        icon = Icons.Default.AudioFile,
                        accent = AcousticAmber,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("audio/*"))
                        },
                        testTag = "hub_pick_audio"
                    )
                    FileCategoryActionRow(
                        title = "Compact Video Clip or Binary Stream",
                        subtitle = "Multi-generation LT fountain chunking with SHA-256 check",
                        icon = Icons.Default.VideoFile,
                        accent = VirtualViolet,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        testTag = "hub_pick_video"
                    )
                    FileCategoryActionRow(
                        title = "Compose Text, Key or Clipboard Snippet",
                        subtitle = "Type or paste any text to stream immediately as QR loop",
                        icon = Icons.Default.Description,
                        accent = OpticalCyan,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            showComposeDialog = true
                        },
                        testTag = "hub_compose_text"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setAddFileHubOpen(false) }) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryTextSecondary
                    )
                }
            }
        )
    }

    // Expandable Fullscreen Optical QR Beacon Modal for External Camera Scanning
    if (state.isFullscreenQrLoopOpen) {
        Dialog(
            onDismissRequest = { viewModel.setFullscreenQrLoopOpen(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BackHandler {
                viewModel.setFullscreenQrLoopOpen(false)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Omnishare Fullscreen QR Beacon",
                                style = EditorialHeroTitleStyle,
                                color = OpticalCyan
                            )
                            Text(
                                text = "${state.payloadFileName} • Pass #${state.txLoopCycleCount} • Frame #${state.txFramesEmitted}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setFullscreenQrLoopOpen(false) },
                            modifier = Modifier.testTag("close_fullscreen_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Fullscreen QR Beacon",
                                tint = TelemetryTextPrimary
                            )
                        }
                    }

                    OpticalQrMatrixCanvas(
                        matrixFrame = state.currentOpticalMatrix,
                        isStreaming = state.isTransmitting,
                        frameSequenceNumber = state.txFramesEmitted,
                        passProgressFraction = state.txFrameProgressInPass,
                        maxSideDp = 380.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryStatTile(
                            label = "Gen / Symbol",
                            value = "G${state.txCurrentGeneration} #${state.txCurrentSymbolId}",
                            accentColor = OpticalCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatTile(
                            label = "Sweet Spot FPS",
                            value = "${state.sweetSpotFps} fps (${state.sweetSpotConfidencePercent}%)",
                            accentColor = MatrixEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatTile(
                            label = "Actual FPS",
                            value = "${"%.1f".format(state.txMeasuredFps)} fps",
                            accentColor = AcousticAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LiquidGlassCard(
                        accentTint = OpticalCyan,
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Loop Cadence (${state.targetFps} fps)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TelemetryTextPrimary
                            )
                            Text(
                                text = if (state.adaptiveModeEnabled) "PID Sweet-Spot Auto" else "Manual Lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = VirtualViolet
                            )
                        }
                        Slider(
                            value = state.targetFps.toFloat(),
                            onValueChange = { viewModel.setTargetFps(it.toInt()) },
                            valueRange = 2f..30f,
                            colors = SliderDefaults.colors(
                                thumbColor = OpticalCyan,
                                activeTrackColor = OpticalCyan
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleTransmission() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isTransmitting) SignalCrimson else MatrixEmerald,
                                    contentColor = ObsidianVoid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (state.isTransmitting) "Pause Loop" else "Resume Loop",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.setFullscreenQrLoopOpen(false) },
                                border = BorderStroke(1.dp, OpticalCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Exit Fullscreen",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OpticalCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposeDialog) {
        AlertDialog(
            onDismissRequest = { showComposeDialog = false },
            containerColor = ObsidianCard,
            title = {
                Text(
                    text = "Compose Omnishare Payload",
                    style = EditorialHeroTitleStyle,
                    color = OpticalCyan
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Manifest Filename") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customBody,
                        onValueChange = { customBody = it },
                        label = { Text("UTF-8 Payload Content") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setCustomTextPayload(customTitle, customBody)
                        showComposeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OpticalCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Text(
                        text = "Start QR Loop",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showComposeDialog = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryTextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun FileCategoryActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianVoid.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = OutfitFamily,
                    color = TelemetryTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ChannelToggleButton(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else ObsidianVoid.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) accentColor else TelemetryBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.padding(end = 5.dp)) {
                icon()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = OutfitFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else TelemetryTextSecondary,
                maxLines = 1
            )
        }
    }
}
