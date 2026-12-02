package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.protocol.ChunkSolveState
import com.example.ui.components.ChunkPeelingMatrixCanvas
import com.example.ui.components.LabConvergenceCurveCanvas
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SolitonDegreeHistogramCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryStatTile
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.ui.theme.VirtualViolet
import com.example.viewmodel.LumenUiState
import com.example.viewmodel.LumenViewModel
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProtocolLabScreen(
    state: LumenUiState,
    viewModel: LumenViewModel,
    modifier: Modifier = Modifier
) {
    val estimatedChunksK = max(1, (state.payloadBytes.size + state.labChunkSize - 1) / state.labChunkSize)
    var showAdvancedLabOptions by rememberSaveable { mutableStateOf(false) }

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

            // 1. Friendly Speed & Reliability Simulator Header
            item {
                LiquidGlassCard(
                    accentTint = VirtualViolet,
                    contentPadding = 12.dp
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
                                    imageVector = Icons.Default.Science,
                                    contentDescription = "Reliability & Speed Test Lab",
                                    tint = VirtualViolet
                                )
                                Column {
                                    Text(
                                        text = "Transfer Speed & Reliability Simulator",
                                        style = EditorialHeroTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "Test how fast Omnishare recovers your file even when camera frames are missed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                            }
                            StatusPillBadge(
                                text = "$estimatedChunksK Pieces",
                                color = VirtualViolet
                            )
                        }

                        // Missed Frames Slider (0% to 50%)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Simulated Missed QR Frames (Glare / Motion Blur)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                Text(
                                    text = "${state.labLossPercent}% Missed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcousticAmber
                                )
                            }
                            Slider(
                                value = state.labLossPercent.toFloat(),
                                onValueChange = { viewModel.setLabLossPercent(it.toInt()) },
                                valueRange = 0f..50f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AcousticAmber,
                                    activeTrackColor = AcousticAmber
                                ),
                                modifier = Modifier.testTag("lab_loss_slider")
                            )
                        }

                        // Collapsible Advanced Simulation Parameters
                        Surface(
                            onClick = { showAdvancedLabOptions = !showAdvancedLabOptions },
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianVoid.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, TelemetryBorder),
                            modifier = Modifier.fillMaxWidth()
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
                                        contentDescription = "More Test Options",
                                        tint = VirtualViolet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "More Simulation Options (Noise, Speed, Chunk Size)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TelemetryTextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (showAdvancedLabOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand Simulation Options",
                                    tint = VirtualViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showAdvancedLabOptions) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Corrupted Frames Slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Simulated Damaged Packets (Tests Checksum Filter)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        Text(
                                            text = "${state.labCorruptionPercent}% Damaged",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalCrimson
                                        )
                                    }
                                    Slider(
                                        value = state.labCorruptionPercent.toFloat(),
                                        onValueChange = { viewModel.setLabCorruptionPercent(it.toInt()) },
                                        valueRange = 0f..25f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = SignalCrimson,
                                            activeTrackColor = SignalCrimson
                                        ),
                                        modifier = Modifier.testTag("lab_corruption_slider")
                                    )
                                }

                                // Simulation Speed Slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Simulation Speed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        Text(
                                            text = "${state.labFps} fps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OpticalCyan
                                        )
                                    }
                                    Slider(
                                        value = state.labFps.toFloat(),
                                        onValueChange = { viewModel.setLabFps(it.toInt()) },
                                        valueRange = 10f..90f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = OpticalCyan,
                                            activeTrackColor = OpticalCyan
                                        ),
                                        modifier = Modifier.testTag("lab_fps_slider")
                                    )
                                }

                                // Chunk Size & Generation Block Size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Piece Size",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(64, 128, 256).forEach { sz ->
                                                FilterChip(
                                                    selected = state.labChunkSize == sz,
                                                    onClick = { viewModel.setLabChunkSize(sz) },
                                                    label = { Text("${sz}B") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = VirtualViolet.copy(alpha = 0.22f),
                                                        selectedLabelColor = VirtualViolet
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Group Size",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TelemetryTextSecondary
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(16, 32, 64).forEach { g ->
                                                FilterChip(
                                                    selected = state.labGenerationSize == g,
                                                    onClick = { viewModel.setLabGenerationSize(g) },
                                                    label = { Text("G=$g") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MatrixEmerald.copy(alpha = 0.22f),
                                                        selectedLabelColor = MatrixEmerald
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.runProtocolLabBenchmark() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isLabRunning) SignalCrimson else VirtualViolet,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("run_lab_benchmark_button")
                        ) {
                            Icon(
                                imageVector = if (state.isLabRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Run Speed & Reliability Test"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isLabRunning) {
                                    "Stop Test"
                                } else {
                                    "Run Speed & Reliability Test"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Friendly Test Results Card (when a run finishes)
            state.labLastBenchmark?.let { summary ->
                item {
                    LiquidGlassCard(
                        accentTint = MatrixEmerald,
                        contentPadding = 12.dp,
                        modifier = Modifier.testTag("lab_benchmark_summary_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Test Results Summary",
                                    style = EditorialCardTitleStyle,
                                    color = MatrixEmerald
                                )
                                StatusPillBadge(
                                    text = if (summary.sha256Verified) "100% Verified" else "Checksum Warning",
                                    color = if (summary.sha256Verified) MatrixEmerald else SignalCrimson
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TelemetryStatTile(
                                    label = "Extra Packets",
                                    value = "+${"%.1f".format(summary.overheadRatioPercent)}%",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Chain Solves",
                                    value = "${summary.rippleCascades} pieces",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Transfer Speed",
                                    value = "${"%.1f".format(summary.effectiveKbps)} kbps",
                                    accentColor = VirtualViolet,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TelemetryStatTile(
                                    label = "Sent / Needed",
                                    value = "${summary.packetsEmitted} / ${summary.sourceChunksK}",
                                    accentColor = TelemetryTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Missed Frames",
                                    value = "${summary.packetsDropped} frames",
                                    accentColor = AcousticAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Filtered Noise",
                                    value = "${summary.crcRejected} frames",
                                    accentColor = SignalCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Convergence Curve Chart
            item {
                LabConvergenceCurveCanvas(
                    points = state.labProgressPoints,
                    sourceChunksK = estimatedChunksK
                )
            }

            // 4. Visual Piece Recovery Grid
            item {
                ChunkPeelingMatrixCanvas(
                    chunkStates = state.labChunkStates.ifEmpty {
                        List(estimatedChunksK) { ChunkSolveState.UNRESOLVED }
                    }
                )
            }

            // 5. Packet Mix Chart
            item {
                SolitonDegreeHistogramCard(histogram = state.labDegreeHistogram)
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
