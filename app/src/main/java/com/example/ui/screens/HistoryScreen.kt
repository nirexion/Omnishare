package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TransferRecordEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPillBadge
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
    val context = LocalContext.current
    var pendingDownloadRecord by remember { mutableStateOf<TransferRecordEntity?>(null) }

    val downloadFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        val recordToSave = pendingDownloadRecord
        if (targetUri != null && recordToSave != null) {
            viewModel.exportHistoryRecordToUri(context, recordToSave, targetUri)
        }
        pendingDownloadRecord = null
    }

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

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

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

            // 1. Friendly Transfer History Header & Search / Filter Controls
            item {
                LiquidGlassCard(
                    accentTint = OpticalCyan,
                    contentPadding = 12.dp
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
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Shared Files History",
                                    tint = OpticalCyan
                                )
                                Column {
                                    Text(
                                        text = "Shared & Received Files History",
                                        style = EditorialHeroTitleStyle,
                                        color = TelemetryTextPrimary
                                    )
                                    Text(
                                        text = "Tap any past transfer to view its contents or share it again",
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
                                        contentDescription = "Clear History",
                                        tint = SignalCrimson,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Clear All",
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
                                    contentDescription = "Search Files",
                                    tint = TelemetryTextSecondary
                                )
                            },
                            placeholder = { Text("Search by file name...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "ALL" to "All",
                                "RECEIVED" to "Received",
                                "SENT" to "Sent",
                                "OPTICAL" to "QR Loop",
                                "ACOUSTIC" to "Sound"
                            ).forEach { (filterKey, displayLabel) ->
                                FilterChip(
                                    selected = state.historyChannelFilter == filterKey,
                                    onClick = { viewModel.setHistoryChannelFilter(filterKey) },
                                    label = { Text(displayLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OpticalCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = OpticalCyan
                                    ),
                                    modifier = Modifier.testTag("history_filter_chip_$filterKey")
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
                                contentDescription = "No Transfers Yet",
                                tint = TelemetryTextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No Shared Files Yet",
                                style = EditorialCardTitleStyle,
                                color = TelemetryTextPrimary
                            )
                            Text(
                                text = "Files you send or receive via QR loop or sound will automatically appear here for easy re-sharing.",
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
                        contentPadding = 12.dp,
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
                                        StatusPillBadge("Password Locked", AcousticAmber)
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
                                        text = "${record.sizeBytes} Bytes • ${record.totalChunks} chunks • ${record.durationMs}ms • ${if (record.verifiedSha256) "SHA-256 Verified" else "Unverified"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TelemetryTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            pendingDownloadRecord = record
                                            downloadFileLauncher.launch(record.fileName.ifBlank { "lumen_transfer.bin" })
                                        },
                                        modifier = Modifier.testTag("download_history_record_${record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download File",
                                            tint = MatrixEmerald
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
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    // Friendly File Preview & Re-Share Modal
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
                        text = "${selected.direction} via ${selected.channel} • ${selected.sizeBytes} Bytes",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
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
                    Text(
                        text = "SHA-256 Checksum (${if (selected.verifiedSha256) "Verified" else "Mismatch"} • ${selected.durationMs}ms):\n${selected.sha256}",
                        style = MonoDigestTextStyle,
                        color = if (selected.verifiedSha256) MatrixEmerald else SignalCrimson
                    )
                    OutlinedButton(
                        onClick = {
                            pendingDownloadRecord = selected
                            downloadFileLauncher.launch(selected.fileName.ifBlank { "lumen_transfer.bin" })
                        },
                        border = BorderStroke(1.dp, MatrixEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modal_download_record_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download File to Device",
                            tint = MatrixEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Download File to Device",
                            style = MaterialTheme.typography.labelLarge,
                            color = MatrixEmerald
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
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Share Again",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share File Again",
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
