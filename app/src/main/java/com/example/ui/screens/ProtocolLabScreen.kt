package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.SignalCrimson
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

            // 1. Protocol Lab Header & Simulation Controls in Liquid Glass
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = "Protocol Simulation Lab",
                                    tint = VirtualViolet
                                )
                                Column {
                                    Text(
                                        text = "VIRTUAL LOOPBACK & ERASURE LAB",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "Zero-Hardware Loss-Rate & Ripple Cascade Benchmark",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                            }
                            StatusPillBadge(
                                text = "K=$estimatedChunksK CHUNKS",
                                color = VirtualViolet
                            )
                        }

                        // Simulated Packet Drop Rate Slider (0% to 50%)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "CHANNEL PACKET DROP RATE (ERASURE LOSS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                Text(
                                    text = "${state.labLossPercent}% LOSS",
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

                        // Simulated Frame Bit-Flip Corruption Slider (0% to 25%)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "WIRE BIT-FLIP CORRUPTION (TEST CRC32 FILTER)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                Text(
                                    text = "${state.labCorruptionPercent}% BIT CORRUPTION",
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

                        // Simulated Clock Rate (10 to 90 FPS)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "SIMULATION CLOCK CADENCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextSecondary
                                )
                                Text(
                                    text = "${state.labFps} FPS",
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

                        // Lab Chunk Size & Generation Size Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHUNK SIZE (S)",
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
                                    text = "GEN BLOCK (G)",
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
                                contentDescription = "Run Protocol Lab Simulation"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isLabRunning) {
                                    "ABORT SIMULATION RUN"
                                } else {
                                    "EXECUTE FOUNTAIN LOOPBACK BENCHMARK"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Benchmark Results Card (when a run finishes)
            state.labLastBenchmark?.let { summary ->
                item {
                    LiquidGlassCard(
                        accentTint = MatrixEmerald,
                        contentPadding = 11.dp,
                        modifier = Modifier.testTag("lab_benchmark_summary_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BENCHMARK TELEMETRY REPORT",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MatrixEmerald
                                )
                                StatusPillBadge(
                                    text = if (summary.sha256Verified) "SHA-256 VERIFIED" else "DIGEST FAULT",
                                    color = if (summary.sha256Verified) MatrixEmerald else SignalCrimson
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TelemetryStatTile(
                                    label = "CODE OVERHEAD (ε)",
                                    value = "+${"%.1f".format(summary.overheadRatioPercent)}%",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "RIPPLE CASCADES",
                                    value = "${summary.rippleCascades} solves",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "THROUGHPUT",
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
                                    label = "EMITTED / K",
                                    value = "${summary.packetsEmitted} / ${summary.sourceChunksK}",
                                    accentColor = TelemetryTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "DROPPED (LOSS)",
                                    value = "${summary.packetsDropped} pkts",
                                    accentColor = AcousticAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "CRC32 REJECTED",
                                    value = "${summary.crcRejected} pkts",
                                    accentColor = SignalCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Convergence S-Curve Canvas Chart
            item {
                LabConvergenceCurveCanvas(
                    points = state.labProgressPoints,
                    sourceChunksK = estimatedChunksK
                )
            }

            // 4. Lab Chunk Peeling Matrix
            item {
                ChunkPeelingMatrixCanvas(
                    chunkStates = state.labChunkStates.ifEmpty {
                        List(estimatedChunksK) { ChunkSolveState.UNRESOLVED }
                    }
                )
            }

            // 5. Lab Soliton Degree Distribution Histogram
            item {
                SolitonDegreeHistogramCard(histogram = state.labDegreeHistogram)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
