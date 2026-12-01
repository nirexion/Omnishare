package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TransferRecordEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryStatTile
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.MonoDigestTextStyle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    state: LumenUiState,
    records: List<TransferRecordEntity>,
    viewModel: LumenViewModel,
    modifier: Modifier = Modifier
) {
    val filteredRecords = remember(records, state.historySearchQuery, state.historyChannelFilter) {
        records.filter { rec ->
            val matchesChannel = state.historyChannelFilter == "ALL" ||
                rec.channel.contains(state.historyChannelFilter, ignoreCase = true) ||
                rec.direction.equals(state.historyChannelFilter, ignoreCase = true)
            val q = state.historySearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                rec.fileName.contains(q, ignoreCase = true) ||
                rec.sha256.contains(q, ignoreCase = true) ||
                rec.transferId.toString(16).contains(q, ignoreCase = true)
            matchesChannel && matchesQuery
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US) }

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

            // 1. Forensic Ledger Header & Search / Filter Controls
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 11.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Forensic Transfer Ledger",
                                    tint = OpticalCyan
                                )
                                Column {
                                    Text(
                                        text = "Local Forensic Transfer Ledger",
                                        style = EditorialCardTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "On-Device Room SQLite • Cached Payloads & SHA-256 Audits",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary
                                    )
                                }
                            }
                            if (records.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { viewModel.clearAllHistory() },
                                    border = BorderStroke(1.dp, SignalCrimson.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("clear_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Purge Ledger",
                                        tint = SignalCrimson,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Purge",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SignalCrimson
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.historySearchQuery,
                            onValueChange = { viewModel.setHistorySearchQuery(it) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search Filename or SHA-256",
                                    tint = TelemetryTextSecondary
                                )
                            },
                            placeholder = { Text("Search filename, transfer ID, or SHA-256 digest...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ALL", "OPTICAL", "ACOUSTIC", "VIRTUAL", "RECEIVED", "SENT").forEach { filter ->
                                FilterChip(
                                    selected = state.historyChannelFilter == filter,
                                    onClick = { viewModel.setHistoryChannelFilter(filter) },
                                    label = { Text(filter) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OpticalCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = OpticalCyan
                                    ),
                                    modifier = Modifier.testTag("history_filter_chip_$filter")
                                )
                            }
                        }
                    }
                }
            }

            // 2. Empty State or Transfer Record Cards
            if (filteredRecords.isEmpty()) {
                item {
                    LiquidGlassCard(
                        accentTint = TelemetryBorder,
                        contentPadding = 24.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Empty Ledger",
                                tint = TelemetryTextMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No Matching Transfer Records",
                                style = EditorialCardTitleStyle,
                                color = TelemetryTextPrimary
                            )
                            Text(
                                text = "Transmit a fountain stream, decode frames in Receive Mode, or run a Protocol Lab benchmark to log forensic records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredRecords, key = { it.id }) { record ->
                    val channelColor = when {
                        record.channel.contains("OPTICAL") -> OpticalCyan
                        record.channel.contains("ACOUSTIC") -> AcousticAmber
                        else -> VirtualViolet
                    }
                    val dirColor = when (record.direction) {
                        "RECEIVED" -> MatrixEmerald
                        "SENT" -> OpticalCyan
                        else -> VirtualViolet
                    }

                    LiquidGlassCard(
                        accentTint = channelColor,
                        contentPadding = 11.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectHistoryRecord(record) }
                            .testTag("history_record_card_${record.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPillBadge(record.direction, dirColor)
                                    StatusPillBadge(record.channel, channelColor)
                                    if (record.encrypted) {
                                        StatusPillBadge("AES-GCM", AcousticAmber)
                                    }
                                }
                                Text(
                                    text = dateFormatter.format(Date(record.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryTextMuted
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.fileName,
                                        style = EditorialCardTitleStyle,
                                        color = TelemetryTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "SHA-256: ${record.sha256.take(24)}... • #${record.transferId.toString(16).uppercase()}",
                                        style = MonoDigestTextStyle,
                                        color = TelemetryTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteHistoryRecord(record.id) },
                                    modifier = Modifier.testTag("delete_history_record_${record.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Record",
                                        tint = TelemetryTextMuted
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TelemetryStatTile(
                                    label = "Payload Size",
                                    value = "${record.sizeBytes} B (K=${record.totalChunks})",
                                    accentColor = TelemetryTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Overhead (ε)",
                                    value = "+${"%.1f".format(record.overheadPercent)}%",
                                    accentColor = MatrixEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatTile(
                                    label = "Speed",
                                    value = "${"%.1f".format(record.throughputBytesPerSec / 1024f)} KB/s",
                                    accentColor = OpticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Forensic Detail & Re-Transmit Modal
    state.selectedHistoryRecord?.let { selected ->
        AlertDialog(
            onDismissRequest = { viewModel.selectHistoryRecord(null) },
            containerColor = ObsidianCard,
            title = {
                Column {
                    Text(
                        text = selected.fileName,
                        style = EditorialHeroTitleStyle,
                        color = OpticalCyan
                    )
                    Text(
                        text = "Transfer #${selected.transferId.toString(16).uppercase()} • ${selected.channel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Canonical SHA-256:\n${selected.sha256}",
                        style = MonoDigestTextStyle,
                        color = MatrixEmerald
                    )
                    Text(
                        text = "Fountain Params: Chunk=${selected.chunkSize}B • K=${selected.totalChunks} • Gen=${selected.generationSize} • Packets=${selected.packetsProcessed} • Overhead=+${"%.1f".format(selected.overheadPercent)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, TelemetryBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selected.payloadPreviewText.take(420),
                            style = MaterialTheme.typography.bodySmall,
                            color = TelemetryTextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.reloadHistoryRecordIntoSendMode(selected) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OpticalCyan,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier.testTag("retransmit_record_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Reply,
                        contentDescription = "Load into Transmitter",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Load in QR Loop",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectHistoryRecord(null) }) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryTextSecondary
                    )
                }
            }
        )
    }
}
