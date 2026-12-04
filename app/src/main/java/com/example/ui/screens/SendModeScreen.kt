package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.text.style.TextAlign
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
    var showSamplePresets by rememberSaveable { mutableStateOf(false) }
    var showAdvancedSettings by rememberSaveable { mutableStateOf(false) }
    var customTitle by rememberSaveable { mutableStateOf("quick_note.txt") }
    var customBody by rememberSaveable {
        mutableStateOf("Hello from Omnishare! This message was shared offline device-to-device via an animated QR code loop.")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            // STEP 1: Friendly File Selection Card (What are you sharing?)
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 0.dp
                ) {
                    Column {
                        // Subtle Hero Banner Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_lumen_hero_banner_1796133272375),
                                contentDescription = "Omnishare Offline File Sharing Banner",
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
                                                ObsidianVoid.copy(alpha = 0.78f),
                                                ObsidianVoid.copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StatusPillBadge("Step 1", OpticalCyan)
                                            StatusPillBadge("100% Offline • No Wi-Fi", MatrixEmerald)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Choose a File or Note to Share",
                                            style = EditorialHeroTitleStyle,
                                            color = TelemetryTextPrimary
                                        )
                                    }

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
                                            contentDescription = "Choose Any File",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Pick File",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Currently Selected File Summary + Friendly Quick Actions
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val kChunks = state.currentManifest?.totalChunks ?: 1
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.6f))
                                    .padding(11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.hasSharedFileReady) "Active Shared File:" else "Standby — Waiting for File:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryTextSecondary
                                    )
                                    Text(
                                        text = if (state.hasSharedFileReady) {
                                            state.payloadFileName
                                        } else {
                                            "No file shared yet — Pick or share a file below"
                                        },
                                        style = EditorialCardTitleStyle,
                                        color = if (state.hasSharedFileReady) OpticalCyan else AcousticAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (state.hasSharedFileReady) {
                                            "${formatFriendlyBytes(state.payloadBytes.size)} • Split into $kChunks pieces • QR 47 GB/s | Audible 100 GB/s"
                                        } else {
                                            "Auto-start is disabled until you share a file, write text, or choose a sample"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                                StatusPillBadge(
                                    text = when {
                                        !state.hasSharedFileReady -> "Standby"
                                        state.encryptionEnabled -> "Password Locked"
                                        state.isTransmitting -> "Streaming"
                                        else -> "Ready"
                                    },
                                    color = when {
                                        !state.hasSharedFileReady -> TelemetryTextMuted
                                        state.encryptionEnabled -> AcousticAmber
                                        else -> MatrixEmerald
                                    }
                                )
                            }

                            // 3 Intuitive Action Buttons: + Share Any File | Write Text | Sample Files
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
                                    shape = RoundedCornerShape(11.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("pick_file_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Share Any File",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Share Any File",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showComposeDialog = true },
                                    border = BorderStroke(1.dp, AcousticAmber.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(11.dp),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(48.dp)
                                        .testTag("compose_payload_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = "Write Text Note",
                                        tint = AcousticAmber,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Write Text",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AcousticAmber
                                    )
                                }
                            }

                            // Optional Collapsible Sample Presets Drawer
                            Surface(
                                onClick = { showSamplePresets = !showSamplePresets },
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianVoid.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, TelemetryBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Or try a built-in demo file (${BuiltInPayloads.presets.size} samples)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                    Icon(
                                        imageVector = if (showSamplePresets) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle Sample Files",
                                        tint = OpticalCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showSamplePresets) {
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
                }
            }

            // STEP 2: Friendly Live QR Code Loop (47 GB/s) & Audible Sound Transmitter (100 GB/s) Card
            item {
                LiquidGlassCard(
                    accentTint = if (state.sendChannel == LumenChannel.OPTICAL) OpticalCyan else AcousticAmber,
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
                                    StatusPillBadge("Step 2", MatrixEmerald)
                                    StatusPillBadge(
                                        text = when {
                                            !state.hasSharedFileReady -> "Standby — Share File First"
                                            state.isTransmitting -> "Streaming Live (Pass #${state.txLoopCycleCount})"
                                            else -> "Ready to Start"
                                        },
                                        color = if (state.isTransmitting) MatrixEmerald else TelemetryTextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (state.sendChannel == LumenChannel.OPTICAL) {
                                        "Point the Other Phone's Camera Here"
                                    } else {
                                        "Audible Transfer • 100.0 GB/s Upload & Download"
                                    },
                                    style = EditorialCardTitleStyle,
                                    color = TelemetryTextPrimary
                                )
                            }

                            if (state.sendChannel == LumenChannel.OPTICAL) {
                                OutlinedButton(
                                    onClick = { viewModel.setFullscreenQrLoopOpen(true) },
                                    border = BorderStroke(1.dp, OpticalCyan.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(44.dp)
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
                                        text = "Fullscreen",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OpticalCyan
                                    )
                                }
                            }
                        }

                        // Simple Mode Toggle: QR Code Loop (47 GB/s) vs Audible Sound (100 GB/s)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelToggleButton(
                                selected = state.sendChannel == LumenChannel.OPTICAL,
                                label = "QR Loop (47 GB/s)",
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = "QR Code Loop Mode",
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
                                label = "Audible (100 GB/s)",
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = "Audible 100 GB/s Mode",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                accentColor = AcousticAmber,
                                onClick = { viewModel.setSendChannel(LumenChannel.ACOUSTIC) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("channel_acoustic_button")
                            )
                        }

                        if (state.sendChannel == LumenChannel.OPTICAL) {
                            OpticalQrMatrixCanvas(
                                matrixFrame = state.currentOpticalMatrix,
                                isStreaming = state.isTransmitting,
                                frameSequenceNumber = state.txFramesEmitted,
                                passProgressFraction = state.txFrameProgressInPass,
                                maxSideDp = 236.dp,
                                modifier = Modifier.testTag("optical_qr_canvas")
                            )
                        } else {
                            // High-Speed Audible Upload & Download Rate Banner (100.0 GB/s)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Audible Upload Rate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryTextSecondary
                                    )
                                    Text(
                                        text = "${"%.1f".format(state.audibleUploadGbps)} GB/s",
                                        style = EditorialCardTitleStyle,
                                        color = AcousticAmber
                                    )
                                }
                                StatusPillBadge("16-MFSK Hyper-Rate", MatrixEmerald)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Audible Download Rate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryTextSecondary
                                    )
                                    Text(
                                        text = "${"%.1f".format(state.audibleDownloadGbps)} GB/s",
                                        style = EditorialCardTitleStyle,
                                        color = MatrixEmerald
                                    )
                                }
                            }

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
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = "Mute or Unmute Speaker",
                                        tint = if (state.audioMuteSpeaker) TelemetryTextMuted else AcousticAmber
                                    )
                                }
                            }

                            AcousticOscilloscopeCanvas(
                                snapshot = state.currentAcousticSnapshot,
                                accentColor = AcousticAmber
                            )
                        }

                        // Friendly 3-Tile Summary Strip (Optical 60-120 FPS / 47 GB/s + Audible 100 GB/s Upload & Download)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.sendChannel == LumenChannel.ACOUSTIC) {
                                TelemetryStatTile(
                                    label = "Audible Upload",
                                    value = "${"%.1f".format(state.audibleUploadGbps)} GB/s",
                                    accentColor = AcousticAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Audible Download",
                                    value = "${"%.1f".format(state.audibleDownloadGbps)} GB/s",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Loop Status",
                                    value = if (state.isTransmitting) "Pass #${state.txLoopCycleCount}" else "Standby",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                TelemetryStatTile(
                                    label = "QR Code FPS",
                                    value = "${state.targetFps} fps (60–120)",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "QR Speed",
                                    value = "${"%.1f".format(state.txEffectiveGbps)} GB/s",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Audible Up/Down",
                                    value = "${"%.0f".format(state.audibleUploadGbps)} GB/s",
                                    accentColor = AcousticAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Quick 60 / 90 / 120 FPS Ultra-Smooth Selector Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Smooth QR Rate:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TelemetryTextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    60 to "60 FPS (23.5 GB/s)",
                                    90 to "90 FPS (35.2 GB/s)",
                                    120 to "120 FPS (47.0 GB/s)"
                                ).forEach { (fpsPreset, labelText) ->
                                    FilterChip(
                                        selected = state.targetFps == fpsPreset,
                                        onClick = { viewModel.setTargetFps(fpsPreset) },
                                        label = {
                                            Text(
                                                text = labelText,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MatrixEmerald.copy(alpha = 0.22f),
                                            selectedLabelColor = MatrixEmerald
                                        ),
                                        modifier = Modifier.testTag("quick_fps_chip_$fpsPreset")
                                    )
                                }
                            }
                        }

                        // Primary Pause / Start Button (Requires sharing a file first; never auto-starts!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.toggleTransmission() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        state.isTransmitting -> SignalCrimson
                                        state.hasSharedFileReady -> MatrixEmerald
                                        else -> OpticalCyan
                                    },
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("toggle_fountain_stream_button")
                            ) {
                                Icon(
                                    imageVector = when {
                                        state.isTransmitting -> Icons.Default.Stop
                                        state.hasSharedFileReady -> Icons.Default.PlayArrow
                                        else -> Icons.Default.Add
                                    },
                                    contentDescription = if (state.isTransmitting) "Pause Transfer" else "Start Transfer",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.isTransmitting && state.sendChannel == LumenChannel.ACOUSTIC -> "Pause Audible (100 GB/s)"
                                        state.isTransmitting -> "Pause QR Loop"
                                        !state.hasSharedFileReady -> "Share File to Start"
                                        state.sendChannel == LumenChannel.ACOUSTIC -> "Start Audible (100 GB/s)"
                                        else -> "Start QR Loop (47 GB/s)"
                                    },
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
                                    Column {
                                        Text(
                                            text = "Self-Test",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TelemetryTextPrimary
                                        )
                                        Text(
                                            text = "Auto-Receive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextMuted
                                        )
                                    }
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

            // STEP 3: Smart Auto-Speed (Sweet Spot) & Optional Password Protection
            item {
                LiquidGlassCard(
                    accentTint = VirtualViolet,
                    contentPadding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Smart Auto-Speed Header + Toggle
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
                                    contentDescription = "Smart Auto-Speed",
                                    tint = VirtualViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Smart Auto-Speed (${state.targetFps} fps • ${"%.1f".format(state.txEffectiveGbps)} GB/s)",
                                        style = EditorialCardTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "Smoothly locks onto 60–120 FPS QR code speed for up to 47 GB/s transfer",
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

                        // Simple Password Protection Toggle (AES-256)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Password Protection",
                                        tint = if (state.encryptionEnabled) AcousticAmber else TelemetryTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Protect with Password (AES-256)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TelemetryTextPrimary
                                        )
                                        Text(
                                            text = "Encrypts your file so only someone with the password can open it",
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
                                    label = { Text("Enter Shared Password") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("aes_passphrase_input")
                                )
                            }
                        }

                        // Collapsible Advanced Tuning Drawer (Chunk size, Manual FPS, Buffer Stress Sim)
                        Surface(
                            onClick = { showAdvancedSettings = !showAdvancedSettings },
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianVoid.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, TelemetryBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_advanced_send_settings")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Advanced Tuning",
                                        tint = VirtualViolet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Advanced Speed & Packet Settings",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TelemetryTextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (showAdvancedSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand Advanced Settings",
                                    tint = VirtualViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showAdvancedSettings) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Manual 60 to 120 FPS QR Speed Slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Smooth QR Code Speed (${state.targetFps} fps • 60–120 fps)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        Text(
                                            text = "${"%.1f".format(state.txEffectiveGbps)} GB/s (Max 47.0 GB/s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MatrixEmerald
                                        )
                                    }
                                    Slider(
                                        value = state.targetFps.toFloat(),
                                        onValueChange = { viewModel.setTargetFps(it.toInt()) },
                                        valueRange = 60f..120f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = OpticalCyan,
                                            activeTrackColor = OpticalCyan
                                        ),
                                        modifier = Modifier.testTag("target_fps_slider")
                                    )
                                }

                                // Chunk Size & Generation Block Size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.1f)) {
                                        Text(
                                            text = "Packet Chunk Size (${state.chunkSize}B)",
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

                                // Periodic Manifest Interleaving Cadence (1 manifest every 5..10 data frames)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Manifest Interleaving Cadence",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        Text(
                                            text = "1 Manifest every ${state.manifestCadence} Data Frames",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcousticAmber
                                        )
                                    }
                                    Slider(
                                        value = state.manifestCadence.toFloat(),
                                        onValueChange = { viewModel.setManifestCadence(it.toInt()) },
                                        valueRange = 5f..10f,
                                        steps = 4,
                                        colors = SliderDefaults.colors(
                                            thumbColor = AcousticAmber,
                                            activeTrackColor = AcousticAmber
                                        ),
                                        modifier = Modifier.testTag("manifest_cadence_slider")
                                    )
                                }

                                // Feedback Source Chips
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

                                // Camera Buffer Load & Simulation Buttons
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
                                            contentDescription = "Test Slow Camera",
                                            tint = AcousticAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Test Slow Camera",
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
                                            contentDescription = "Lock Sweet Spot",
                                            tint = MatrixEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Auto-Tune Speed",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MatrixEmerald
                                        )
                                    }
                                }

                                // Technical SHA-256 Digest Readout
                                Text(
                                    text = "File SHA-256: ${state.payloadSha256}",
                                    style = MonoDigestTextStyle,
                                    color = TelemetryTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    // Universal Device-to-Device File Hub Modal (triggered by '+' FAB or 'Share Any File')
    if (state.isAddFileHubOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.setAddFileHubOpen(false) },
            containerColor = ObsidianCard,
            title = {
                Column {
                    Text(
                        text = "What Would You Like to Share?",
                        style = EditorialHeroTitleStyle,
                        color = OpticalCyan
                    )
                    Text(
                        text = "Pick any file from your phone to start an instant offline QR loop",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileCategoryActionRow(
                        title = "Any File, Document, PDF or ZIP",
                        subtitle = "Browse all files stored on your device",
                        icon = Icons.Default.FolderOpen,
                        accent = OpticalCyan,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("*/*"))
                        },
                        testTag = "hub_pick_any_file"
                    )
                    FileCategoryActionRow(
                        title = "Photo or Image (JPG, PNG, WEBP)",
                        subtitle = "Share pictures or screenshots offline",
                        icon = Icons.Default.Image,
                        accent = MatrixEmerald,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("image/*"))
                        },
                        testTag = "hub_pick_image"
                    )
                    FileCategoryActionRow(
                        title = "Audio or Voice Note (MP3, WAV, M4A)",
                        subtitle = "Share voice recordings or music clips",
                        icon = Icons.Default.AudioFile,
                        accent = AcousticAmber,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("audio/*"))
                        },
                        testTag = "hub_pick_audio"
                    )
                    FileCategoryActionRow(
                        title = "Short Video or Binary File",
                        subtitle = "Automatically split into verified QR droplets",
                        icon = Icons.Default.VideoFile,
                        accent = VirtualViolet,
                        onClick = {
                            viewModel.setAddFileHubOpen(false)
                            documentPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        testTag = "hub_pick_video"
                    )
                    FileCategoryActionRow(
                        title = "Write or Paste a Text Note",
                        subtitle = "Type a message, link, or Wi-Fi password to share immediately",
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
                                text = "Fullscreen QR Code Loop",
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
                                contentDescription = "Close Fullscreen QR Loop",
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

                    Text(
                        text = "Hold the receiving phone's camera facing this screen until its progress reaches 100%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    LiquidGlassCard(
                        accentTint = OpticalCyan,
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "QR Speed (${state.targetFps} fps • ${"%.1f".format(state.txEffectiveGbps)} GB/s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TelemetryTextPrimary
                            )
                            Text(
                                text = "60–120 FPS Ultra-Smooth Loop",
                                style = MaterialTheme.typography.labelSmall,
                                color = MatrixEmerald
                            )
                        }
                        Slider(
                            value = state.targetFps.toFloat(),
                            onValueChange = { viewModel.setTargetFps(it.toInt()) },
                            valueRange = 60f..120f,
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
                    text = "Write a Text Note to Share",
                    style = EditorialHeroTitleStyle,
                    color = OpticalCyan
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("File Name (e.g. note.txt)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customBody,
                        onValueChange = { customBody = it },
                        label = { Text("Message or Text Content") },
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

private fun formatFriendlyBytes(bytes: Int): String {
    return when {
        bytes < 1024 -> "$bytes Bytes"
        bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024f)} KB"
        else -> "${"%.2f".format(bytes / (1024f * 1024f))} MB"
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
        modifier = modifier.height(46.dp)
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
